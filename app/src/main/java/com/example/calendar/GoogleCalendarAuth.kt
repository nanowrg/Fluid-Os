package com.example.calendar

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

const val GOOGLE_CALENDAR_READONLY_SCOPE = "https://www.googleapis.com/auth/calendar.readonly"

sealed interface CalendarAuthOutcome {
    data class Authorized(val accessToken: String) : CalendarAuthOutcome
    data class NeedsConsent(val intentSenderRequest: IntentSenderRequest) : CalendarAuthOutcome
    data class Failed(val message: String) : CalendarAuthOutcome
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Uses Google Identity Services AuthorizationClient to request a read-only OAuth 2.0
 * access token scoped strictly to Google Calendar. Tokens are held in memory only.
 */
object GoogleCalendarAuth {
    private fun client(activity: Activity): AuthorizationClient =
        Identity.getAuthorizationClient(activity)

    suspend fun requestAccessToken(context: Context): CalendarAuthOutcome {
        val activity = context.findActivity()
            ?: return CalendarAuthOutcome.Failed("No se pudo abrir la autorización de Google sin una Activity.")
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(GOOGLE_CALENDAR_READONLY_SCOPE)))
            .build()
        return try {
            val result: AuthorizationResult = client(activity).authorize(request).await()
            if (result.hasResolution()) {
                val pendingIntent = result.pendingIntent
                    ?: return CalendarAuthOutcome.Failed("Google no devolvió pantalla de consentimiento.")
                CalendarAuthOutcome.NeedsConsent(
                    IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                )
            } else {
                val token = result.accessToken
                if (token.isNullOrBlank()) {
                    CalendarAuthOutcome.Failed("No se recibió token de acceso para Google Calendar.")
                } else {
                    CalendarAuthOutcome.Authorized(token)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Error desconocido"
            CalendarAuthOutcome.Failed(
                "No se pudo autorizar Google Calendar ($detail). Verifica que el SHA-1 esté registrado en Google Cloud."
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
                Result.failure(IllegalStateException("No se obtuvo permiso para Google Calendar."))
            } else {
                Result.success(token)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
