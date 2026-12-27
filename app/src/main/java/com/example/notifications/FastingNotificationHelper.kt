package com.example.notifications

import android.app.AlarmManager
import android.app.Notification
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

data class PersistedFastState(
    val fastId: String,
    val startMillis: Long,
    val targetHours: Long
)

/**
 * Manages truly persistent fasting notifications in the status bar:
 * - While a fast is running: backed by [FastingForegroundService] with live chronometer,
 *   progress bar, metabolic phase, remaining time, and repost-on-dismiss safeguard.
 * - When target duration is reached: triggers a high-priority persistent completion alert
 *   AND updates the ongoing status-bar notification until the user ends the fast.
 * - When a fast is manually ended: posts a concise summary notification of the completed fast.
 */
class FastingNotificationHelper(private val context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isFastPersistedActive(): Boolean = prefs.getBoolean(KEY_ACTIVE, false)

    fun readPersistedFast(): PersistedFastState? {
        if (!prefs.getBoolean(KEY_ACTIVE, false)) return null
        val fastId = prefs.getString(KEY_FAST_ID, null) ?: return null
        val startMs = prefs.getLong(KEY_START_MS, 0L)
        val targetHrs = prefs.getLong(KEY_TARGET_HRS, 16L)
        return if (startMs > 0L && targetHrs > 0L) {
            PersistedFastState(fastId, startMs, targetHrs)
        } else null
    }

    fun syncOngoingFastNotification(
        fastId: String,
        startMillis: Long,
        targetHours: Long
    ) {
        ensureChannels(appContext)
        val wasSameFast = prefs.getString(KEY_FAST_ID, null) == fastId &&
            prefs.getBoolean(KEY_ACTIVE, false)
        val alreadyNotifiedDone = wasSameFast && prefs.getBoolean(KEY_DONE_NOTIFIED, false)

        prefs.edit()
            .putBoolean(KEY_ACTIVE, true)
            .putString(KEY_FAST_ID, fastId)
            .putLong(KEY_START_MS, startMillis)
            .putLong(KEY_TARGET_HRS, targetHours)
            .putBoolean(KEY_DONE_NOTIFIED, alreadyNotifiedDone)
            .apply()

        val startedFgs = FastingForegroundService.startOrUpdate(
            context = appContext,
            fastId = fastId,
            startMillis = startMillis,
            targetHours = targetHours
        )
        if (!startedFgs) {
            notifyOngoingSafe(buildOngoingNotification(fastId, startMillis, targetHours))
        }

        val targetMillis = startMillis + targetHours * 3_600_000L
        if (System.currentTimeMillis() >= targetMillis && !alreadyNotifiedDone) {
            prefs.edit().putBoolean(KEY_DONE_NOTIFIED, true).apply()
            notifyGoalReached(targetHours)
        } else if (targetMillis > System.currentTimeMillis() + 2_000L) {
            prefs.edit().putBoolean(KEY_DONE_NOTIFIED, false).apply()
            scheduleCompletionAlarm(fastId, startMillis, targetHours, targetMillis)
        }
    }

    fun notifyFastEndedSummary(startMillis: Long, endMillis: Long, targetHours: Long) {
        ensureChannels(appContext)
        val elapsedMs = (endMillis - startMillis).coerceAtLeast(0L)
        val h = elapsedMs / 3_600_000L
        val m = (elapsedMs % 3_600_000L) / 60_000L
        val reached = elapsedMs >= targetHours * 3_600_000L
        val title = if (reached) {
            "Ayuno completado (${h}h ${m}m) ✓"
        } else {
            "Ayuno finalizado (${h}h ${m}m)"
        }
        val body = if (reached) {
            "Cumpliste tu meta de ${targetHours}h. ¡Excelente consistencia!"
        } else {
            "Progreso guardado frente a tu meta de ${targetHours}h."
        }

        val openPending = buildOpenFastingPendingIntent(DONE_NOTIFICATION_ID + 1)
        val notification = NotificationCompat.Builder(appContext, CHANNEL_DONE_ID)
            .setSmallIcon(R.drawable.img_fluid_os_monochrome_fg)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()

        notifySafe(DONE_NOTIFICATION_ID, notification)
    }

    fun notifyGoalReached(targetHours: Long) {
        ensureChannels(appContext)
        val openPending = buildOpenFastingPendingIntent(DONE_NOTIFICATION_ID)
        val notification = NotificationCompat.Builder(appContext, CHANNEL_DONE_ID)
            .setSmallIcon(R.drawable.img_fluid_os_monochrome_fg)
            .setContentTitle("¡Meta de ayuno alcanzada! (${targetHours}h)")
            .setContentText("Has cumplido tu objetivo. Tu cronómetro sigue activo hasta que lo finalices.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Has cumplido tu objetivo de ${targetHours}h. Abre Fluid OS Fit cuando decidas romper el ayuno."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(false)
            .setAutoCancel(true)
            .addAction(0, "Ver ayuno", openPending)
            .setContentIntent(openPending)
            .build()

        notifySafe(DONE_NOTIFICATION_ID, notification)
    }

    fun buildOngoingNotification(
        fastId: String,
        startMillis: Long,
        targetHours: Long
    ): Notification {
        val now = System.currentTimeMillis()
        val elapsedMs = (now - startMillis).coerceAtLeast(0L)
        val elapsedHours = elapsedMs / 3_600_000.0
        val phase = FastingMetabolicPhases.phaseAtHours(elapsedHours)
        val targetMs = (targetHours.coerceAtLeast(1L)) * 3_600_000L
        val remainingMs = (targetMs - elapsedMs).coerceAtLeast(0L)
        val reachedGoal = elapsedMs >= targetMs

        val remH = remainingMs / 3_600_000L
        val remM = (remainingMs % 3_600_000L) / 60_000L
        val extraMs = (elapsedMs - targetMs).coerceAtLeast(0L)
        val extraH = extraMs / 3_600_000L
        val extraM = (extraMs % 3_600_000L) / 60_000L

        val title = if (reachedGoal) {
            "Meta ${targetHours}h cumplida · ${phase.shortTag}"
        } else {
            "Ayuno en curso · ${phase.shortTag}"
        }
        val statusText = if (!reachedGoal) {
            "Meta ${targetHours}h · Faltan ${remH}h ${remM}m · ${phase.title}"
        } else {
            "Meta ${targetHours}h lograda (+${extraH}h ${extraM}m) · ${phase.title}"
        }

        val maxMinutes = (targetHours.coerceAtLeast(1L) * 60L).toInt()
        val elapsedMinutes = (elapsedMs / 60_000L).toInt().coerceIn(0, maxMinutes)

        val openPending = buildOpenFastingPendingIntent(ONGOING_NOTIFICATION_ID, confirmEnd = false)
        val endConfirmPending = buildOpenFastingPendingIntent(END_CONFIRM_REQ_CODE, confirmEnd = true)
        val deletePending = PendingIntent.getBroadcast(
            appContext,
            REPOST_REQ_CODE,
            Intent(appContext, FastingAlarmReceiver::class.java).apply {
                action = ACTION_FASTING_REPOST
                putExtra(EXTRA_FAST_ID, fastId)
                putExtra(EXTRA_START_MS, startMillis)
                putExtra(EXTRA_TARGET_HOURS, targetHours)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(appContext, CHANNEL_ONGOING_ID)
            .setSmallIcon(R.drawable.img_fluid_os_monochrome_fg)
            .setContentTitle(title)
            .setContentText(statusText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(statusText))
            .setProgress(maxMinutes, elapsedMinutes, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setUsesChronometer(true)
            .setWhen(startMillis)
            .setShowWhen(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, "Finalizar ayuno", endConfirmPending)
            .setDeleteIntent(deletePending)
            .setContentIntent(openPending)
            .build()
    }

    fun notifyOngoingSafe(notification: Notification) {
        notifySafe(ONGOING_NOTIFICATION_ID, notification)
    }

    private fun notifySafe(id: Int, notification: Notification) {
        try {
            NotificationManagerCompat.from(appContext).notify(id, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted yet on Android 13+
        }
    }

    fun cancelFastingNotifications() {
        prefs.edit().clear().apply()
        FastingForegroundService.stop(appContext)
        NotificationManagerCompat.from(appContext).cancel(ONGOING_NOTIFICATION_ID)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = PendingIntent.getBroadcast(
            appContext,
            COMPLETION_ALARM_REQ_CODE,
            Intent(appContext, FastingAlarmReceiver::class.java).apply {
                action = ACTION_FASTING_COMPLETE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
    }

    private fun scheduleCompletionAlarm(
        fastId: String,
        startMillis: Long,
        targetHours: Long,
        triggerAtMillis: Long
    ) {
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(appContext, FastingAlarmReceiver::class.java).apply {
            action = ACTION_FASTING_COMPLETE
            putExtra(EXTRA_FAST_ID, fastId)
            putExtra(EXTRA_START_MS, startMillis)
            putExtra(EXTRA_TARGET_HOURS, targetHours)
        }
        val pending = PendingIntent.getBroadcast(
            appContext,
            COMPLETION_ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
        if (triggerAtMillis > System.currentTimeMillis() + 2_000L) {
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } catch (_: SecurityException) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }
    }

    fun restoreFromPersistedState() {
        val saved = readPersistedFast() ?: return
        syncOngoingFastNotification(saved.fastId, saved.startMillis, saved.targetHours)
    }

    private fun buildOpenFastingPendingIntent(reqCode: Int, confirmEnd: Boolean = false): PendingIntent {
        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_FASTING, true)
            if (confirmEnd) {
                putExtra(MainActivity.EXTRA_CONFIRM_END_FAST, true)
            }
        }
        return PendingIntent.getActivity(
            appContext,
            reqCode,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val PREFS_NAME = "fluid_fasting_alarm_state"
        private const val KEY_ACTIVE = "active"
        private const val KEY_FAST_ID = "fast_id"
        private const val KEY_START_MS = "start_ms"
        private const val KEY_TARGET_HRS = "target_hrs"
        private const val KEY_DONE_NOTIFIED = "done_notified"

        const val CHANNEL_ONGOING_ID = "fluid_fasting_active"
        const val CHANNEL_DONE_ID = "fluid_fasting_done"
        const val ACTION_FASTING_COMPLETE = "com.example.fluidos.ACTION_FASTING_COMPLETE"
        const val ACTION_FASTING_REPOST = "com.example.fluidos.ACTION_FASTING_REPOST"
        const val EXTRA_FAST_ID = "extra_fast_id"
        const val EXTRA_START_MS = "extra_start_ms"
        const val EXTRA_TARGET_HOURS = "extra_target_hours"

        const val ONGOING_NOTIFICATION_ID = 44010
        const val DONE_NOTIFICATION_ID = 44011
        private const val COMPLETION_ALARM_REQ_CODE = 44012
        private const val REPOST_REQ_CODE = 44013
        private const val END_CONFIRM_REQ_CODE = 44014

        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_ONGOING_ID) == null) {
                    manager.createNotificationChannel(
                        NotificationChannel(
                            CHANNEL_ONGOING_ID,
                            "Ayuno en curso (persistente)",
                            NotificationManager.IMPORTANCE_LOW
                        ).apply {
                            description = "Cronómetro y progreso persistentes en la barra de estado mientras llevas un ayuno."
                            setShowBadge(false)
                            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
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
                            description = "Aviso prioritario cuando alcanzas o finalizas tu ayuno."
                            enableVibration(true)
                            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                        }
                    )
                }
            }
        }
    }
}

class FastingAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val helper = FastingNotificationHelper(context)
        when (intent.action) {
            FastingNotificationHelper.ACTION_FASTING_COMPLETE -> {
                val saved = helper.readPersistedFast()
                val hours = intent.getLongExtra(
                    FastingNotificationHelper.EXTRA_TARGET_HOURS,
                    saved?.targetHours ?: 16L
                )
                helper.notifyGoalReached(hours)
                if (saved != null) {
                    helper.notifyOngoingSafe(
                        helper.buildOngoingNotification(saved.fastId, saved.startMillis, saved.targetHours)
                    )
                }
            }
            FastingNotificationHelper.ACTION_FASTING_REPOST -> {
                val saved = helper.readPersistedFast() ?: return
                helper.notifyOngoingSafe(
                    helper.buildOngoingNotification(saved.fastId, saved.startMillis, saved.targetHours)
                )
            }
        }
    }
}
