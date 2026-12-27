package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.security.BiometricAuthHelper

data class SystemPermissionSnapshot(
    val postNotificationGranted: Boolean,
    val notificationsEnabledInSystem: Boolean,
    val fastingOngoingChannelEnabled: Boolean,
    val fastingDoneChannelEnabled: Boolean,
    val remindersChannelEnabled: Boolean,
    val biometricAvailable: Boolean,
    val voiceRecognizerAvailable: Boolean,
    val exactAlarmsAllowed: Boolean
) {
    val allNotificationsHealthy: Boolean
        get() = postNotificationGranted &&
            notificationsEnabledInSystem &&
            fastingOngoingChannelEnabled &&
            fastingDoneChannelEnabled &&
            remindersChannelEnabled
}

/**
 * Centralized native permission and notification-channel health helper.
 * Strictly avoids restricted permissions (no QUERY_ALL_PACKAGES, no SCHEDULE_EXACT_ALARM,
 * no broad storage permissions) while giving users transparent one-tap recovery to OS settings.
 */
object NotificationPermissionHelper {

    fun hasRuntimePostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        return hasRuntimePostNotifications(context) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun isChannelEnabled(context: Context, channelId: String): Boolean {
        if (!canPostNotifications(context)) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return false
            val channel = manager.getNotificationChannel(channelId) ?: return true
            return channel.importance != NotificationManager.IMPORTANCE_NONE
        }
        return true
    }

    fun readSnapshot(context: Context): SystemPermissionSnapshot {
        ReminderReceiver.ensureChannel(context)
        FastingNotificationHelper.ensureChannels(context)
        EcosystemReminderScheduler.ensureChannels(context)
        val postGranted = hasRuntimePostNotifications(context)
        val sysEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val voiceAvailable = runCatching {
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .resolveActivity(context.packageManager) != null
        }.getOrDefault(false)
        val exactAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            am?.canScheduleExactAlarms() ?: false
        } else {
            true
        }
        return SystemPermissionSnapshot(
            postNotificationGranted = postGranted,
            notificationsEnabledInSystem = sysEnabled,
            fastingOngoingChannelEnabled = isChannelEnabled(context, FastingNotificationHelper.CHANNEL_ONGOING_ID),
            fastingDoneChannelEnabled = isChannelEnabled(context, FastingNotificationHelper.CHANNEL_DONE_ID),
            remindersChannelEnabled = isChannelEnabled(context, ReminderReceiver.CHANNEL_ID),
            biometricAvailable = BiometricAuthHelper.canAuthenticate(context),
            voiceRecognizerAvailable = voiceAvailable,
            exactAlarmsAllowed = exactAllowed
        )
    }

    fun openNotificationSettings(context: Context, channelId: String? = null) {
        val candidates = buildList {
            if (!channelId.isNullOrBlank() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                add(
                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
                    }
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                add(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    }
                )
            }
            add(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
            )
        }
        launchFirstResolvable(context, candidates)
    }

    fun openSecuritySettings(context: Context) {
        val candidates = listOf(
            Intent(Settings.ACTION_BIOMETRIC_ENROLL),
            Intent(Settings.ACTION_SECURITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        launchFirstResolvable(context, candidates)
    }

    private fun launchFirstResolvable(context: Context, intents: List<Intent>) {
        for (intent in intents) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val launched = runCatching {
                context.startActivity(intent)
            }.isSuccess
            if (launched) return
        }
    }
}
