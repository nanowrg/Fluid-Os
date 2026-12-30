package com.example.data.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SimpleFxConfigState(
    val isConfigured: Boolean = false,
    val maskedKeyHint: String = ""
)

data class SimpleFxCredentials(
    val clientId: String,
    val clientSecret: String
)

/**
 * Stores optional Read-Only SimpleFX REST API v3 credentials locally on-device,
 * encrypted via Android Keystore (AES/GCM/NoPadding).
 * Never uploaded to Firestore or logged.
 */
class SimpleFxApiKeyStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )
    private val lock = Any()

    private val _configState = MutableStateFlow(buildState())
    val configState: StateFlow<SimpleFxConfigState> = _configState.asStateFlow()

    fun hasCredentials(): Boolean =
        !prefs.getString(KEY_CLIENT_ID_CIPHER, null).isNullOrBlank() &&
            !prefs.getString(KEY_CLIENT_SECRET_CIPHER, null).isNullOrBlank()

    fun saveCredentials(clientId: String, clientSecret: String): Boolean {
        val cleanId = clientId.trim()
        val cleanSecret = clientSecret.trim()
        if (cleanId.isEmpty() || cleanSecret.isEmpty()) return false
        val valid = listOf(cleanId, cleanSecret).all { value ->
            value.length in 4..256 && value.none { it.code < 0x21 || it.code == 0x7F }
        }
        if (!valid) return false

        return synchronized(lock) {
            try {
                val (idIv, idCipher) = encrypt(cleanId)
                val (secIv, secCipher) = encrypt(cleanSecret)
                val hint = if (cleanId.length >= 6) {
                    "${cleanId.take(3)}•••${cleanId.takeLast(3)}"
                } else {
                    "•••"
                }
                prefs.edit()
                    .putString(KEY_CLIENT_ID_IV, idIv)
                    .putString(KEY_CLIENT_ID_CIPHER, idCipher)
                    .putString(KEY_CLIENT_SECRET_IV, secIv)
                    .putString(KEY_CLIENT_SECRET_CIPHER, secCipher)
                    .putString(KEY_MASKED_HINT, hint)
                    .apply()
                _configState.value = buildState()
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun readCredentials(): SimpleFxCredentials? = synchronized(lock) {
        val idIv = prefs.getString(KEY_CLIENT_ID_IV, null) ?: return null
        val idCipher = prefs.getString(KEY_CLIENT_ID_CIPHER, null) ?: return null
        val secIv = prefs.getString(KEY_CLIENT_SECRET_IV, null) ?: return null
        val secCipher = prefs.getString(KEY_CLIENT_SECRET_CIPHER, null) ?: return null
        return try {
            SimpleFxCredentials(
                clientId = decrypt(idIv, idCipher),
                clientSecret = decrypt(secIv, secCipher)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clearCredentials() {
        synchronized(lock) {
            prefs.edit()
                .remove(KEY_CLIENT_ID_IV)
                .remove(KEY_CLIENT_ID_CIPHER)
                .remove(KEY_CLIENT_SECRET_IV)
                .remove(KEY_CLIENT_SECRET_CIPHER)
                .remove(KEY_MASKED_HINT)
                .apply()
            _configState.value = buildState()
        }
    }

    private fun buildState(): SimpleFxConfigState = SimpleFxConfigState(
        isConfigured = hasCredentials(),
        maskedKeyHint = prefs.getString(KEY_MASKED_HINT, "").orEmpty()
    )

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: String): Pair<String, String> {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val ct = Base64.encodeToString(cipher.doFinal(plain.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        return iv to ct
    }

    private fun decrypt(ivBase64: String, cipherBase64: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(128, Base64.decode(ivBase64, Base64.NO_WRAP))
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), spec)
        val plain = cipher.doFinal(Base64.decode(cipherBase64, Base64.NO_WRAP))
        return String(plain, Charsets.UTF_8)
    }

    companion object {
        private const val PREFS_NAME = "simplefx_api_keys_secure"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "fluidos_simplefx_api_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"

        private const val KEY_CLIENT_ID_IV = "client_id_iv"
        private const val KEY_CLIENT_ID_CIPHER = "client_id_cipher"
        private const val KEY_CLIENT_SECRET_IV = "client_secret_iv"
        private const val KEY_CLIENT_SECRET_CIPHER = "client_secret_cipher"
        private const val KEY_MASKED_HINT = "masked_hint"
    }
}
