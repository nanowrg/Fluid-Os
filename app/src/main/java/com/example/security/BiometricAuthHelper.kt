package com.example.security

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Helper around AndroidX BiometricPrompt supporting fingerprint, face unlock,
 * and device PIN/pattern/password fallback across API 24–37+.
 */
object BiometricAuthHelper {

    fun allowedAuthenticators(context: Context): Int {
        val manager = BiometricManager.from(context)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BIOMETRIC_STRONG or BIOMETRIC_WEAK or DEVICE_CREDENTIAL
        } else {
            val bioStatus = manager.canAuthenticate(BIOMETRIC_STRONG or BIOMETRIC_WEAK)
            if (bioStatus == BiometricManager.BIOMETRIC_SUCCESS) {
                BIOMETRIC_STRONG or BIOMETRIC_WEAK
            } else {
                DEVICE_CREDENTIAL
            }
        }
    }

    fun canAuthenticate(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            manager.canAuthenticate(BIOMETRIC_STRONG or BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
        } else {
            val bio = manager.canAuthenticate(BIOMETRIC_STRONG or BIOMETRIC_WEAK)
            if (bio == BiometricManager.BIOMETRIC_SUCCESS) bio
            else manager.canAuthenticate(DEVICE_CREDENTIAL)
        }
        return result == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun availabilityMessage(context: Context): String {
        val manager = BiometricManager.from(context)
        val query = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BIOMETRIC_STRONG or BIOMETRIC_WEAK or DEVICE_CREDENTIAL
        } else {
            BIOMETRIC_STRONG or BIOMETRIC_WEAK
        }
        return when (manager.canAuthenticate(query)) {
            BiometricManager.BIOMETRIC_SUCCESS -> "Biometría o bloqueo del dispositivo disponible."
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "Este dispositivo no tiene sensor biométrico."
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> "El sensor biométrico no está disponible ahora."
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "Configura huella, rostro o PIN en los ajustes de Android primero."
            else -> "No se pudo verificar la seguridad del dispositivo."
        }
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String = "Desbloquear Fluid OS",
        subtitle: String = "Confirma tu identidad para continuar",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    val friendly = when (errorCode) {
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_CANCELED -> "Autenticación cancelada."
                        BiometricPrompt.ERROR_LOCKOUT,
                        BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> "Demasiados intentos. Usa el bloqueo del teléfono en unos instantes."
                        else -> errString.toString().ifBlank { "No se pudo verificar tu identidad." }
                    }
                    onError(friendly)
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("No reconocido. Intenta nuevamente.")
                }
            }
        )

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(BIOMETRIC_STRONG or BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
        } else {
            val manager = BiometricManager.from(activity)
            if (manager.canAuthenticate(BIOMETRIC_STRONG or BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS) {
                builder.setAllowedAuthenticators(BIOMETRIC_STRONG or BIOMETRIC_WEAK)
                builder.setNegativeButtonText("Cancelar")
            } else {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            }
        }

        runCatching {
            prompt.authenticate(builder.build())
        }.onFailure { err ->
            onError(err.localizedMessage ?: "No se pudo abrir la biometría del sistema.")
        }
    }
}
