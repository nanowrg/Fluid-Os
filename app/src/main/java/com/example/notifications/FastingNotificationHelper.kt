package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.fit.FastingMetabolicPhases

/**
 * Manages the ongoing persistent status-bar notification while an intermittent fast is active
 * plus an AlarmManager completion alert fired when the target duration is reached.
 */
class FastingNotificationHelper(private val context: Context) {

    fun syncOngoingFastNotification(
        fastId: String,
        startMillis: Long,
        targetHours: Long
    ) {
        ensureChannels(context)
        val now = System.currentTimeMillis()
        val elapsedHours = ((now - startMillis).coerceAtLeast(0L)) / 3_600_000.0
        val phase = FastingMetabolicPhases.phaseAtHours(elapsedHours)
        val targetMillis = startMillis + targetHours * 3_600_000L
        val remainingMs = (targetMillis - now).coerceAtLeast(0L)
        val remH = remainingMs / 3_600_000L
        val remM = (remainingMs % 3_600_000L) / 60_000L

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            ONGOING_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusText = if (remainingMs > 0L) {
            "Meta ${targetHours}h · Faltan ${remH}h ${remM}m · ${phase.title}"
        } else {
            "Meta ${targetHours}h completada · ${phase.title}"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ONGOING_ID)
            .setSmallIcon(R.drawable.img_fluid_os_icon)
            .setContentTitle("Ayuno en curso · ${phase.shortTag}")
            .setContentText(statusText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(statusText))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setUsesChronometer(true)
            .setWhen(startMillis)
            .setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(contentPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(ONGOING_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted yet on Android 13+
        }

        scheduleCompletionAlarm(fastId, targetHours, targetMillis)
    }

    fun cancelFastingNotifications() {
        NotificationManagerCompat.from(context).cancel(ONGOING_NOTIFICATION_ID)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = PendingIntent.getBroadcast(
            context,
            COMPLETION_ALARM_REQ_CODE,
            Intent(context, FastingAlarmReceiver::class.java).apply {
                action = ACTION_FASTING_COMPLETE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
    }

    private fun scheduleCompletionAlarm(fastId: String, targetHours: Long, triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, FastingAlarmReceiver::class.java).apply {
            action = ACTION_FASTING_COMPLETE
            putExtra(EXTRA_FAST_ID, fastId)
            putExtra(EXTRA_TARGET_HOURS, targetHours)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            COMPLETION_ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
        if (triggerAtMillis > System.currentTimeMillis() + 5_000L) {
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } catch (_: SecurityException) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }
    }

    companion object {
        const val CHANNEL_ONGOING_ID = "fluid_fasting_active"
        const val CHANNEL_DONE_ID = "fluid_fasting_done"
        const val ACTION_FASTING_COMPLETE = "com.example.fluidos.ACTION_FASTING_COMPLETE"
        const val EXTRA_FAST_ID = "extra_fast_id"
        const val EXTRA_TARGET_HOURS = "extra_target_hours"
        private const val ONGOING_NOTIFICATION_ID = 44010
        const val DONE_NOTIFICATION_ID = 44011
        private const val COMPLETION_ALARM_REQ_CODE = 44012

        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_ONGOING_ID) == null) {
                    manager.createNotificationChannel(
                        NotificationChannel(
                            CHANNEL_ONGOING_ID,
                            "Ayuno activo",
                            NotificationManager.IMPORTANCE_LOW
                        ).apply {
                            description = "Cronómetro persistente mientras llevas un ayuno intermitente."
                            setShowBadge(false)
                        }
                    )
                }
                if (manager.getNotificationChannel(CHANNEL_DONE_ID) == null) {
                    manager.createNotificationChannel(
                        NotificationChannel(
                            CHANNEL_DONE_ID,
                            "Ayuno completado",
                            NotificationManager.IMPORTANCE_HIGH
                        ).apply {
                            description = "Aviso cuando alcanzas tu meta de horas de ayuno."
                        }
                    )
                }
            }
        }
    }
}

class FastingAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != FastingNotificationHelper.ACTION_FASTING_COMPLETE) return
        FastingNotificationHelper.ensureChannels(context)
        val hours = intent.getLongExtra(FastingNotificationHelper.EXTRA_TARGET_HOURS, 16L)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            FastingNotificationHelper.DONE_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, FastingNotificationHelper.CHANNEL_DONE_ID)
            .setSmallIcon(R.drawable.img_fluid_os_icon)
            .setContentTitle("¡Meta de ayuno alcanzada! (${hours}h)")
            .setContentText("Has completado tu objetivo de ayuno intermitente en Fluid OS Fit.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(
                FastingNotificationHelper.DONE_NOTIFICATION_ID,
                notification
            )
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted
        }
    }
}
