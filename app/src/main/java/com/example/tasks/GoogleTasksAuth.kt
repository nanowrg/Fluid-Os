package com.example.tasks

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

const val GOOGLE_TASKS_SCOPE = "https://www.googleapis.com/auth/tasks"

sealed interface TasksAuthOutcome {
    data class Authorized(val accessToken: String) : TasksAuthOutcome
    data class NeedsConsent(val intentSenderRequest: IntentSenderRequest) : TasksAuthOutcome
    data class Failed(val message: String) : TasksAuthOutcome
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Uses Google Identity Services AuthorizationClient to request an OAuth 2.0
 * access token scoped strictly to Google Tasks. Tokens are held in memory only.
 */
object GoogleTasksAuth {
    private fun client(activity: Activity): AuthorizationClient =
        Identity.getAuthorizationClient(activity)

    suspend fun requestAccessToken(context: Context): TasksAuthOutcome {
        val activity = context.findActivity()
            ?: return TasksAuthOutcome.Failed("No se pudo abrir la autorización de Google sin una Activity.")
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(GOOGLE_TASKS_SCOPE)))
            .build()
        return try {
            val result: AuthorizationResult = client(activity).authorize(request).await()
            if (result.hasResolution()) {
                val pendingIntent = result.pendingIntent
                    ?: return TasksAuthOutcome.Failed("Google no devolvió pantalla de consentimiento.")
                TasksAuthOutcome.NeedsConsent(
                    IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                )
            } else {
                val token = result.accessToken
                if (token.isNullOrBlank()) {
                    TasksAuthOutcome.Failed("No se recibió token de acceso para Google Tasks.")
                } else {
                    TasksAuthOutcome.Authorized(token)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Error desconocido"
            TasksAuthOutcome.Failed(
                "No se pudo autorizar Google Tasks ($detail). Verifica que el SHA-1 de esta compilación esté registrado en Google Cloud."
            )
        }
    }

    fun extractTokenFromConsentResult(context: Context, data: Intent?): Result<String> {
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Contexto inválido tras autorización."))
        if (data == null) {
            return Result.failure(IllegalStateException("Autorización cancelada."))
        }
        return try {
            val result = client(activity).getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (token.isNullOrBlank()) {
                Result.failure(IllegalStateException("No se obtuvo permiso para Google Tasks."))
            } else {
                Result.success(token)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
