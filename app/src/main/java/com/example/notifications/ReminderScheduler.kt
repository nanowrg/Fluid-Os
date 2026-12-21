package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.util.Calendar
import kotlin.math.abs

class ReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    init {
        ReminderReceiver.ensureChannel(appContext)
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleReminder(
        ideaId: String,
        title: String,
        body: String,
        projectName: String,
        triggerAtMillis: Long,
        projectId: String = "",
        userId: String = "",
        isAutoScheduled: Boolean = false
    ) {
        if (ideaId.isBlank()) return
        val now = System.currentTimeMillis()
        if (triggerAtMillis <= now) return

        // Always cancel any prior alarm for the same idea before replacing it
        val existingIntent = buildPendingIntent(ideaId, "", "", "", "", "")
        alarmManager.cancel(existingIntent)

        // Apply smart quiet hours + anti-burst spacing so automatic reminders never spam or duplicate
        val adjustedTrigger = if (isAutoScheduled) {
            computeSmartAutoTrigger(ideaId = ideaId, requestedMillis = triggerAtMillis, nowMillis = now)
        } else {
            // Explicit reminders reset recent-delivery dedup so the user's chosen alert fires as requested
            ReminderStore.clearDelivered(appContext, ideaId)
            shiftOutOfQuietHours(triggerAtMillis)
        }

        // Keep at most 1 pending auto-reminder per idea; cap burst of auto-reminders per day cleanly
        ReminderStore.save(
            appContext,
            StoredReminder(
                ideaId = ideaId,
                title = title,
                body = body,
                projectName = projectName,
                projectId = projectId,
                userId = userId,
                triggerAtMillis = adjustedTrigger,
                isAutoScheduled = isAutoScheduled
            )
        )
        val pendingIntent = buildPendingIntent(
            ideaId = ideaId,
            title = title,
            body = body,
            projectName = projectName,
            projectId = projectId,
            userId = userId
        )
        alarmManager.set(
            AlarmManager.RTC_WAKEUP,
            adjustedTrigger,
            pendingIntent
        )
    }

    fun cancelReminder(ideaId: String) {
        if (ideaId.isBlank()) return
        ReminderStore.remove(appContext, ideaId)
        val pendingIntent = buildPendingIntent(ideaId, "", "", "", "", "")
        alarmManager.cancel(pendingIntent)
        NotificationManagerCompat.from(appContext).cancel(ideaId.hashCode())
    }

    fun rescheduleAllFromStore() {
        val now = System.currentTimeMillis()
        val deduped = ReminderStore.getAll(appContext).distinctBy { it.ideaId }
        deduped.forEach { stored ->
            if (stored.triggerAtMillis > now) {
                val pendingIntent = buildPendingIntent(
                    ideaId = stored.ideaId,
                    title = stored.title,
                    body = stored.body,
                    projectName = stored.projectName,
                    projectId = stored.projectId,
                    userId = stored.userId
                )
                alarmManager.cancel(pendingIntent)
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    stored.triggerAtMillis,
                    pendingIntent
                )
            } else {
                ReminderStore.remove(appContext, stored.ideaId)
            }
        }
    }

    fun triggerImmediatePreviewNotification(
        title: String,
        body: String,
        projectName: String
    ) {
        val intent = Intent(appContext, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_SHOW
            putExtra(ReminderReceiver.EXTRA_IDEA_ID, "preview_${System.currentTimeMillis()}")
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_BODY, body)
            putExtra(ReminderReceiver.EXTRA_PROJECT, projectName)
        }
        appContext.sendBroadcast(intent)
    }

    /**
     * Prevents automatic reminders from clustering at the same minute or firing during quiet hours
     * (22:00–08:29). Keeps each auto-reminder at least 45 minutes apart from any other active alarm.
     */
    private fun computeSmartAutoTrigger(ideaId: String, requestedMillis: Long, nowMillis: Long): Long {
        var candidate = shiftOutOfQuietHours(requestedMillis.coerceAtLeast(nowMillis + 15L * 60_000L))
        val otherTimes = ReminderStore.getAll(appContext)
            .filter { it.ideaId != ideaId && it.triggerAtMillis > nowMillis }
            .map { it.triggerAtMillis }
            .sorted()

        var iterations = 0
        while (iterations < 12 && otherTimes.any { abs(it - candidate) < AUTO_SPACING_MILLIS }) {
            candidate = shiftOutOfQuietHours(candidate + AUTO_SPACING_MILLIS)
            iterations++
        }
        return candidate
    }

    private fun shiftOutOfQuietHours(millis: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        return when {
            hour >= 22 -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                cal.set(Calendar.HOUR_OF_DAY, 8)
                cal.set(Calendar.MINUTE, 30)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            hour < 8 || (hour == 8 && minute < 30) -> {
                cal.set(Calendar.HOUR_OF_DAY, 8)
                cal.set(Calendar.MINUTE, 30)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            else -> millis
        }
    }

    private fun buildPendingIntent(
        ideaId: String,
        title: String,
        body: String,
        projectName: String,
        projectId: String,
        userId: String
    ): PendingIntent {
        val intent = Intent(appContext, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_SHOW
            putExtra(ReminderReceiver.EXTRA_IDEA_ID, ideaId)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_BODY, body)
            putExtra(ReminderReceiver.EXTRA_PROJECT, projectName)
            putExtra(ReminderReceiver.EXTRA_PROJECT_ID, projectId)
            putExtra(ReminderReceiver.EXTRA_USER_ID, userId)
        }
        return PendingIntent.getBroadcast(
            appContext,
            ideaId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val AUTO_SPACING_MILLIS = 45L * 60_000L
    }
}
