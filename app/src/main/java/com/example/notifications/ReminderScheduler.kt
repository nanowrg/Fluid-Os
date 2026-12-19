package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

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
        userId: String = ""
    ) {
        if (ideaId.isBlank() || triggerAtMillis <= System.currentTimeMillis()) return
        ReminderStore.save(
            appContext,
            StoredReminder(
                ideaId = ideaId,
                title = title,
                body = body,
                projectName = projectName,
                projectId = projectId,
                userId = userId,
                triggerAtMillis = triggerAtMillis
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
            triggerAtMillis,
            pendingIntent
        )
    }

    fun cancelReminder(ideaId: String) {
        if (ideaId.isBlank()) return
        ReminderStore.remove(appContext, ideaId)
        val pendingIntent = buildPendingIntent(ideaId, "", "", "", "", "")
        alarmManager.cancel(pendingIntent)
    }

    fun rescheduleAllFromStore() {
        val now = System.currentTimeMillis()
        ReminderStore.getAll(appContext).forEach { stored ->
            if (stored.triggerAtMillis > now) {
                val pendingIntent = buildPendingIntent(
                    ideaId = stored.ideaId,
                    title = stored.title,
                    body = stored.body,
                    projectName = stored.projectName,
                    projectId = stored.projectId,
                    userId = stored.userId
                )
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
}
