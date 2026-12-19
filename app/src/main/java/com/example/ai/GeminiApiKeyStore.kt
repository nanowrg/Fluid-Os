package com.example.ai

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

data class GeminiConfigState(
    val isConfigured: Boolean = false,
    val modelName: String = GeminiApiKeyStore.DEFAULT_MODEL
)

/**
 * Stores the user's Gemini API Key locally on-device encrypted with Android Keystore
 * (AES/GCM/NoPadding). The preferences file is excluded from Android Auto Backup
 * and device transfer. Raw keys are never logged or exposed in UI state flows.
 */
class GeminiApiKeyStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    @Volatile
    private var cachedApiKey: String? = null

    @Volatile
    private var keyLoaded: Boolean = false

    private val lock = Any()

    private val _configState = MutableStateFlow(
        GeminiConfigState(
            isConfigured = hasStoredCiphertext(),
            modelName = getModelName()
        )
    )
    val configState: StateFlow<GeminiConfigState> = _configState.asStateFlow()

    fun hasApiKey(): Boolean = !getApiKey().isNullOrBlank()

    fun getModelName(): String {
        val stored = prefs.getString(KEY_MODEL_NAME, DEFAULT_MODEL)?.trim().orEmpty()
        return if (MODEL_NAME_REGEX.matches(stored)) stored else DEFAULT_MODEL
    }

    fun saveModelName(model: String): String {
        val clean = model.trim().ifBlank { DEFAULT_MODEL }
        val safe = if (MODEL_NAME_REGEX.matches(clean)) clean else DEFAULT_MODEL
        prefs.edit().putString(KEY_MODEL_NAME, safe).apply()
        refreshState()
        return safe
    }

    fun saveApiKey(rawKey: String): Boolean {
        val cleanKey = rawKey.trim()
        if (cleanKey.isEmpty()) {
            clearApiKey()
            return false
        }
        // Reject control characters/newlines to prevent malformed HTTP headers.
        if (cleanKey.any { it.code < 0x21 || it.code == 0x7F }) {
            return false
        }
        return synchronized(lock) {
            try {
                val secretKey = getOrCreateSecretKey()
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, secretKey)
                val iv = cipher.iv
                val cipherBytes = cipher.doFinal(cleanKey.toByteArray(Charsets.UTF_8))

                prefs.edit()
                    .putString(KEY_API_KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                    .putString(KEY_API_KEY_CIPHER, Base64.encodeToString(cipherBytes, Base64.NO_WRAP))
                    .apply()
                cachedApiKey = cleanKey
                keyLoaded = true
                refreshState()
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun getApiKey(): String? {
        if (keyLoaded) return cachedApiKey
        return synchronized(lock) {
            if (keyLoaded) return@synchronized cachedApiKey
            val ivEncoded = prefs.getString(KEY_API_KEY_IV, null)
            val cipherEncoded = prefs.getString(KEY_API_KEY_CIPHER, null)
            if (ivEncoded == null || cipherEncoded == null) {
                cachedApiKey = null
                keyLoaded = true
                return@synchronized null
            }
            val decrypted = try {
                val secretKey = getExistingSecretKey()
                if (secretKey == null) {
                    null
                } else {
                    val iv = Base64.decode(ivEncoded, Base64.NO_WRAP)
                    val cipherBytes = Base64.decode(cipherEncoded, Base64.NO_WRAP)
                    val cipher = Cipher.getInstance(TRANSFORMATION)
                    cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
                    String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
                        .trim()
                        .takeIf { key -> key.isNotEmpty() && key.none { it.code < 0x21 || it.code == 0x7F } }
                }
            } catch (_: Exception) {
                // If Keystore key was invalidated/corrupted, remove unreadable ciphertext safely.
                prefs.edit()
                    .remove(KEY_API_KEY_IV)
                    .remove(KEY_API_KEY_CIPHER)
                    .apply()
                null
            }
            cachedApiKey = decrypted
            keyLoaded = true
            _configState.value = GeminiConfigState(
                isConfigured = !decrypted.isNullOrBlank(),
                modelName = getModelName()
            )
            decrypted
        }
    }

    fun clearApiKey() {
        synchronized(lock) {
            prefs.edit()
                .remove(KEY_API_KEY_IV)
                .remove(KEY_API_KEY_CIPHER)
                .apply()
            cachedApiKey = null
            keyLoaded = true
            refreshState()
        }
    }

    private fun hasStoredCiphertext(): Boolean =
        !prefs.getString(KEY_API_KEY_IV, null).isNullOrBlank() &&
            !prefs.getString(KEY_API_KEY_CIPHER, null).isNullOrBlank()

    private fun refreshState() {
        val configured = if (keyLoaded) !cachedApiKey.isNullOrBlank() else hasStoredCiphertext()
        _configState.value = GeminiConfigState(
            isConfigured = configured,
            modelName = getModelName()
        )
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
        const val PREFS_NAME = "gemini_secure_prefs"
        const val DEFAULT_MODEL = "gemini-4-hydrogen"
        const val FALLBACK_MODEL = "gemini-3.5-flash-lite"

        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "fluid_os_gemini_api_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128

        private const val KEY_API_KEY_IV = "enc_api_key_iv"
        private const val KEY_API_KEY_CIPHER = "enc_api_key_data"
        private const val KEY_MODEL_NAME = "gemini_model_name"

        val MODEL_NAME_REGEX = Regex("^[a-zA-Z0-9._-]{2,80}$")
    }
}
