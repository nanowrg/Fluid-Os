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
        triggerAtMillis: Long
    ) {
        if (ideaId.isBlank() || triggerAtMillis <= System.currentTimeMillis()) return
        val pendingIntent = buildPendingIntent(ideaId, title, body, projectName)
        alarmManager.set(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    fun cancelReminder(ideaId: String) {
        if (ideaId.isBlank()) return
        val pendingIntent = buildPendingIntent(ideaId, "", "", "")
        alarmManager.cancel(pendingIntent)
    }

    fun triggerImmediatePreviewNotification(
        title: String,
        body: String,
        projectName: String
    ) {
        val intent = Intent(appContext, ReminderReceiver::class.java).apply {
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
        projectName: String
    ): PendingIntent {
        val intent = Intent(appContext, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_IDEA_ID, ideaId)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_BODY, body)
            putExtra(ReminderReceiver.EXTRA_PROJECT, projectName)
        }
        return PendingIntent.getBroadcast(
            appContext,
            ideaId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
