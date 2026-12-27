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
import com.example.data.ecosystem.DcaPriceAlert
import com.example.data.ecosystem.EcosystemPrefsStore
import com.example.data.ecosystem.HabitSchedulePref
import java.util.Calendar
import java.util.Locale

/**
 * Native Doze-friendly reminders for Fit (Hydration, Routine morning/afternoon),
 * Habits (per-habit weekday-aware daily alerts), and DCA price alerts.
 * Strictly avoids restricted SCHEDULE_EXACT_ALARM permissions and uses FLAG_IMMUTABLE everywhere.
 */
class EcosystemReminderScheduler(context: Context) {

    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    init {
        ensureChannels(appContext)
    }

    fun syncAllFromPrefs(habitNames: Map<String, String> = emptyMap()) {
        val state = EcosystemPrefsStore(appContext).state.value
        if (state.waterReminder.enabled) {
            scheduleNextWaterReminder(
                intervalHours = state.waterReminder.intervalHours,
                startHour = state.waterReminder.startHour,
                endHour = state.waterReminder.endHour
            )
        } else {
            cancelByReqCode(REQ_WATER, ACTION_WATER)
        }

        if (state.routineReminder.enabled) {
            scheduleDailyTime(
                reqCode = REQ_ROUTINE_MORNING,
                action = ACTION_ROUTINE_MORNING,
                hour = state.routineReminder.morningHour,
                minute = state.routineReminder.morningMinute,
                title = "Rutina de mañana · Fluid Fit",
                body = "Es buen momento para completar tu sesión de la mañana."
            )
            scheduleDailyTime(
                reqCode = REQ_ROUTINE_AFTERNOON,
                action = ACTION_ROUTINE_AFTERNOON,
                hour = state.routineReminder.afternoonHour,
                minute = state.routineReminder.afternoonMinute,
                title = "Rutina de tarde · Fluid Fit",
                body = "Cierra el día completando tu bloque de tarde."
            )
        } else {
            cancelByReqCode(REQ_ROUTINE_MORNING, ACTION_ROUTINE_MORNING)
            cancelByReqCode(REQ_ROUTINE_AFTERNOON, ACTION_ROUTINE_AFTERNOON)
        }

        state.habitSchedules.forEach { (habitId, pref) ->
            if (pref.reminderEnabled) {
                scheduleHabitReminder(habitId, habitNames[habitId] ?: "Hábito diario", pref)
            } else {
                cancelHabitReminder(habitId)
            }
        }
    }

    fun scheduleNextWaterReminder(intervalHours: Int, startHour: Int, endHour: Int) {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.HOUR_OF_DAY, intervalHours.coerceIn(1, 6))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        if (hour > endHour || hour < startHour) {
            if (hour > endHour) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            cal.set(Calendar.HOUR_OF_DAY, startHour)
            cal.set(Calendar.MINUTE, 0)
        }
        val intent = Intent(appContext, EcosystemReminderReceiver::class.java).apply {
            action = ACTION_WATER
        }
        val pending = PendingIntent.getBroadcast(
            appContext,
            REQ_WATER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleSmart(cal.timeInMillis, pending)
    }

    fun scheduleHabitReminder(habitId: String, habitName: String, pref: HabitSchedulePref) {
        cancelHabitReminder(habitId)
        if (!pref.reminderEnabled || habitId.isBlank()) return
        val nextMillis = nextScheduledMillis(pref.daysOfWeek, pref.reminderHour, pref.reminderMinute) ?: return
        val intent = Intent(appContext, EcosystemReminderReceiver::class.java).apply {
            action = ACTION_HABIT
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_TITLE, "Hábito: $habitName")
            putExtra(EXTRA_BODY, "Recuerda completar «$habitName» hoy para mantener tu racha.")
        }
        val pending = PendingIntent.getBroadcast(
            appContext,
            habitReqCode(habitId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleSmart(nextMillis, pending)
    }

    fun cancelHabitReminder(habitId: String) {
        cancelByReqCode(habitReqCode(habitId), ACTION_HABIT)
    }

    fun notifyDcaPriceAlert(alert: DcaPriceAlert, currentPriceUsd: Double, formattedCurrent: String, formattedTarget: String) {
        if (!NotificationPermissionHelper.canPostNotifications(appContext)) return
        ensureChannels(appContext)
        val direction = if (alert.above) "superó" else "bajó de"
        val title = "Alerta DCA · ${alert.symbol}"
        val body = "${alert.symbol} $direction $formattedTarget (actual: $formattedCurrent)."
        val openPending = buildDeepLinkPendingIntent(
            reqCode = alert.id.hashCode(),
            miniApp = "dca",
            miniTab = ""
        )
        val notification = NotificationCompat.Builder(appContext, CHANNEL_DCA_ALERTS)
            .setSmallIcon(R.drawable.img_fluid_os_monochrome_fg)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()
        notifySafe(alert.id.hashCode(), notification)
    }

    private fun scheduleDailyTime(
        reqCode: Int,
        action: String,
        hour: Int,
        minute: Int,
        title: String,
        body: String
    ) {
        val nextMillis = nextScheduledMillis(HabitSchedulePref.ALL_WEEK_DAYS, hour, minute) ?: return
        val intent = Intent(appContext, EcosystemReminderReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
        }
        val pending = PendingIntent.getBroadcast(
            appContext,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleSmart(nextMillis, pending)
    }

    private fun cancelByReqCode(reqCode: Int, action: String) {
        val intent = Intent(appContext, EcosystemReminderReceiver::class.java).apply {
            this.action = action
        }
        val pending = PendingIntent.getBroadcast(
            appContext,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
    }

    private fun scheduleSmart(triggerAtMillis: Long, pending: PendingIntent) {
        if (triggerAtMillis <= System.currentTimeMillis() + 5_000L) return
        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }

    private fun nextScheduledMillis(days: Set<Int>, hour: Int, minute: Int): Long? {
        val targetDays = days.ifEmpty { HabitSchedulePref.ALL_WEEK_DAYS }
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        for (i in 0..7) {
            if (cal.timeInMillis > now + 10_000L && cal.get(Calendar.DAY_OF_WEEK) in targetDays) {
                return cal.timeInMillis
            }
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return null
    }

    private fun habitReqCode(habitId: String): Int = 52_000 + (habitId.hashCode() and 0x7FFF)

    private fun buildDeepLinkPendingIntent(reqCode: Int, miniApp: String, miniTab: String): PendingIntent {
        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_MINI_APP, miniApp)
            if (miniTab.isNotBlank()) {
                putExtra(MainActivity.EXTRA_OPEN_MINI_TAB, miniTab)
            }
        }
        return PendingIntent.getActivity(
            appContext,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun notifySafe(id: Int, notification: Notification) {
        try {
            NotificationManagerCompat.from(appContext).notify(id, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted
        }
    }

    companion object {
        const val CHANNEL_FIT_REMINDERS = "fluid_fit_reminders"
        const val CHANNEL_HABITS_REMINDERS = "fluid_habits_reminders"
        const val CHANNEL_DCA_ALERTS = "fluid_dca_alerts"

        const val ACTION_WATER = "com.example.fluidos.ACTION_WATER_REMINDER"
        const val ACTION_ROUTINE_MORNING = "com.example.fluidos.ACTION_ROUTINE_MORNING"
        const val ACTION_ROUTINE_AFTERNOON = "com.example.fluidos.ACTION_ROUTINE_AFTERNOON"
        const val ACTION_HABIT = "com.example.fluidos.ACTION_HABIT_REMINDER"

        const val EXTRA_HABIT_ID = "extra_habit_id"
        const val EXTRA_TITLE = "extra_eco_title"
        const val EXTRA_BODY = "extra_eco_body"

        private const val REQ_WATER = 51001
        private const val REQ_ROUTINE_MORNING = 51002
        private const val REQ_ROUTINE_AFTERNOON = 51003
        internal const val NOTIF_WATER_ID = 51101
        internal const val NOTIF_ROUTINE_ID = 51102

        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_FIT_REMINDERS) == null) {
                    manager.createNotificationChannel(
                        NotificationChannel(
                            CHANNEL_FIT_REMINDERS,
                            "Fit · Agua y rutina",
                            NotificationManager.IMPORTANCE_DEFAULT
                        ).apply {
                            description = "Recordatorios de hidratación y rutinas de mañana y tarde."
                        }
                    )
                }
                if (manager.getNotificationChannel(CHANNEL_HABITS_REMINDERS) == null) {
                    manager.createNotificationChannel(
                        NotificationChannel(
                            CHANNEL_HABITS_REMINDERS,
                            "Hábitos diarios",
                            NotificationManager.IMPORTANCE_HIGH
                        ).apply {
                            description = "Avisos en los días y horas configurados para cada hábito."
                        }
                    )
                }
                if (manager.getNotificationChannel(CHANNEL_DCA_ALERTS) == null) {
                    manager.createNotificationChannel(
                        NotificationChannel(
                            CHANNEL_DCA_ALERTS,
                            "Alertas de precio DCA",
                            NotificationManager.IMPORTANCE_HIGH
                        ).apply {
                            description = "Avisos cuando tus activos Spot alcanzan el precio objetivo."
                            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                        }
                    )
                }
            }
        }
    }
}

class EcosystemReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        EcosystemReminderScheduler.ensureChannels(context)
        val scheduler = EcosystemReminderScheduler(context)
        val prefs = EcosystemPrefsStore(context).state.value

        when (intent.action) {
            EcosystemReminderScheduler.ACTION_WATER -> {
                if (prefs.waterReminder.enabled) {
                    val cal = Calendar.getInstance()
                    val h = cal.get(Calendar.HOUR_OF_DAY)
                    if (h in prefs.waterReminder.startHour..prefs.waterReminder.endHour) {
                        postNotification(
                            context = context,
                            channelId = EcosystemReminderScheduler.CHANNEL_FIT_REMINDERS,
                            notifId = EcosystemReminderScheduler.NOTIF_WATER_ID,
                            title = "Hidratación · Fluid Fit",
                            body = "Toma un vaso de agua para mantener tu meta de hoy.",
                            miniApp = "fit",
                            miniTab = "WATER"
                        )
                    }
                    scheduler.scheduleNextWaterReminder(
                        intervalHours = prefs.waterReminder.intervalHours,
                        startHour = prefs.waterReminder.startHour,
                        endHour = prefs.waterReminder.endHour
                    )
                }
            }
            EcosystemReminderScheduler.ACTION_ROUTINE_MORNING,
            EcosystemReminderScheduler.ACTION_ROUTINE_AFTERNOON -> {
                val isMorning = intent.action == EcosystemReminderScheduler.ACTION_ROUTINE_MORNING
                if (prefs.routineReminder.enabled) {
                    postNotification(
                        context = context,
                        channelId = EcosystemReminderScheduler.CHANNEL_FIT_REMINDERS,
                        notifId = EcosystemReminderScheduler.NOTIF_ROUTINE_ID,
                        title = intent.getStringExtra(EcosystemReminderScheduler.EXTRA_TITLE)
                            ?: if (isMorning) "Rutina de mañana · Fluid Fit" else "Rutina de tarde · Fluid Fit",
                        body = intent.getStringExtra(EcosystemReminderScheduler.EXTRA_BODY)
                            ?: "Abre Fluid Fit para completar tu rutina.",
                        miniApp = "fit",
                        miniTab = "WORKOUT"
                    )
                    scheduler.syncAllFromPrefs()
                }
            }
            EcosystemReminderScheduler.ACTION_HABIT -> {
                val habitId = intent.getStringExtra(EcosystemReminderScheduler.EXTRA_HABIT_ID).orEmpty()
                val title = intent.getStringExtra(EcosystemReminderScheduler.EXTRA_TITLE) ?: "Hábito · Fluid OS"
                val body = intent.getStringExtra(EcosystemReminderScheduler.EXTRA_BODY) ?: "Hora de completar tu hábito."
                val pref = prefs.habitSchedules[habitId]
                if (habitId.isNotBlank() && pref?.reminderEnabled == true) {
                    postNotification(
                        context = context,
                        channelId = EcosystemReminderScheduler.CHANNEL_HABITS_REMINDERS,
                        notifId = 53_000 + (habitId.hashCode() and 0x7FFF),
                        title = title,
                        body = body,
                        miniApp = "habits",
                        miniTab = "TODAY"
                    )
                    scheduler.scheduleHabitReminder(habitId, title.removePrefix("Hábito: "), pref)
                }
            }
        }
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notifId: Int,
        title: String,
        body: String,
        miniApp: String,
        miniTab: String
    ) {
        if (!NotificationPermissionHelper.canPostNotifications(context)) return
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_MINI_APP, miniApp)
            putExtra(MainActivity.EXTRA_OPEN_MINI_TAB, miniTab)
        }
        val pending = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.img_fluid_os_monochrome_fg)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (_: SecurityException) {
            // Permission revoked
        }
    }
}
