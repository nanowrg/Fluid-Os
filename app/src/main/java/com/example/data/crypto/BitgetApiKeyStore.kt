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

data class BitgetConfigState(
    val isConfigured: Boolean = false,
    val demoDataDismissed: Boolean = false,
    val maskedKeyHint: String = ""
)

data class BitgetCredentials(
    val apiKey: String,
    val secretKey: String,
    val passphrase: String
)

/**
 * Stores optional Read-Only Bitget API credentials locally on-device, encrypted
 * via Android Keystore (AES/GCM/NoPadding). Never uploaded to Firestore or logged.
 * Excluded from Android Auto Backup via backup_rules.xml / data_extraction_rules.xml.
 */
class BitgetApiKeyStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val lock = Any()

    private val _configState = MutableStateFlow(buildState())
    val configState: StateFlow<BitgetConfigState> = _configState.asStateFlow()

    fun isDemoDataDismissed(): Boolean = prefs.getBoolean(KEY_DEMO_DISMISSED, false)

    fun setDemoDataDismissed(dismissed: Boolean) {
        prefs.edit().putBoolean(KEY_DEMO_DISMISSED, dismissed).apply()
        _configState.value = buildState()
    }

    fun hasCredentials(): Boolean =
        !prefs.getString(KEY_API_KEY_CIPHER, null).isNullOrBlank() &&
            !prefs.getString(KEY_SECRET_CIPHER, null).isNullOrBlank() &&
            !prefs.getString(KEY_PASSPHRASE_CIPHER, null).isNullOrBlank()

    fun saveCredentials(apiKey: String, secretKey: String, passphrase: String): Boolean {
        val cleanKey = apiKey.trim()
        val cleanSecret = secretKey.trim()
        val cleanPass = passphrase.trim()
        if (cleanKey.isEmpty() || cleanSecret.isEmpty() || cleanPass.isEmpty()) {
            return false
        }
        val allValid = listOf(cleanKey, cleanSecret, cleanPass).all { value ->
            value.length in 4..256 && value.none { it.code < 0x21 || it.code == 0x7F }
        }
        if (!allValid) return false

        return synchronized(lock) {
            try {
                val (kIv, kCipher) = encrypt(cleanKey)
                val (sIv, sCipher) = encrypt(cleanSecret)
                val (pIv, pCipher) = encrypt(cleanPass)
                val hint = if (cleanKey.length >= 6) {
                    "${cleanKey.take(3)}•••${cleanKey.takeLast(3)}"
                } else {
                    "•••"
                }
                prefs.edit()
                    .putString(KEY_API_KEY_IV, kIv)
                    .putString(KEY_API_KEY_CIPHER, kCipher)
                    .putString(KEY_SECRET_IV, sIv)
                    .putString(KEY_SECRET_CIPHER, sCipher)
                    .putString(KEY_PASSPHRASE_IV, pIv)
                    .putString(KEY_PASSPHRASE_CIPHER, pCipher)
                    .putString(KEY_MASKED_HINT, hint)
                    .apply()
                _configState.value = buildState()
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun clearCredentials() {
        synchronized(lock) {
            prefs.edit()
                .remove(KEY_API_KEY_IV)
                .remove(KEY_API_KEY_CIPHER)
                .remove(KEY_SECRET_IV)
                .remove(KEY_SECRET_CIPHER)
                .remove(KEY_PASSPHRASE_IV)
                .remove(KEY_PASSPHRASE_CIPHER)
                .remove(KEY_MASKED_HINT)
                .apply()
            _configState.value = buildState()
        }
    }

    private fun buildState(): BitgetConfigState = BitgetConfigState(
        isConfigured = hasCredentials(),
        demoDataDismissed = isDemoDataDismissed(),
        maskedKeyHint = prefs.getString(KEY_MASKED_HINT, "").orEmpty()
    )

    fun readCredentials(): BitgetCredentials? = synchronized(lock) {
        val kIv = prefs.getString(KEY_API_KEY_IV, null) ?: return null
        val kCipher = prefs.getString(KEY_API_KEY_CIPHER, null) ?: return null
        val sIv = prefs.getString(KEY_SECRET_IV, null) ?: return null
        val sCipher = prefs.getString(KEY_SECRET_CIPHER, null) ?: return null
        val pIv = prefs.getString(KEY_PASSPHRASE_IV, null) ?: return null
        val pCipher = prefs.getString(KEY_PASSPHRASE_CIPHER, null) ?: return null
        return runCatching {
            BitgetCredentials(
                apiKey = decrypt(kIv, kCipher),
                secretKey = decrypt(sIv, sCipher),
                passphrase = decrypt(pIv, pCipher)
            )
        }.getOrNull()
    }

    private fun encrypt(plainText: String): Pair<String, String> {
        val secretKey = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val bytes = Base64.encodeToString(cipher.doFinal(plainText.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        return iv to bytes
    }

    private fun decrypt(ivBase64: String, cipherBase64: String): String {
        val secretKey = getExistingSecretKey() ?: throw IllegalStateException("Keystore key missing")
        val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
        val cipherBytes = Base64.decode(cipherBase64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        return String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }

    private fun getExistingSecretKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
    }

    private fun getOrCreateSecretKey(): SecretKey {
        getExistingSecretKey()?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        const val PREFS_NAME = "bitget_secure_prefs"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "fluid_os_bitget_api_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"

        private const val KEY_API_KEY_IV = "bg_key_iv"
        private const val KEY_API_KEY_CIPHER = "bg_key_cipher"
        private const val KEY_SECRET_IV = "bg_sec_iv"
        private const val KEY_SECRET_CIPHER = "bg_sec_cipher"
        private const val KEY_PASSPHRASE_IV = "bg_pass_iv"
        private const val KEY_PASSPHRASE_CIPHER = "bg_pass_cipher"
        private const val KEY_MASKED_HINT = "bg_key_hint"
        private const val KEY_DEMO_DISMISSED = "dca_demo_dismissed"
    }
}
