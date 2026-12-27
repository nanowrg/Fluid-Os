package com.example.notifications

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
import com.example.data.repository.FluidRepository
import com.example.data.repository.LocalGuestRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val ideaId = intent.getStringExtra(EXTRA_IDEA_ID).orEmpty()
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Fluid OS · Recordatorio"
        val body = intent.getStringExtra(EXTRA_BODY) ?: "Tienes una idea prioritaria esperando acción."
        val projectName = intent.getStringExtra(EXTRA_PROJECT).orEmpty()
        val projectId = intent.getStringExtra(EXTRA_PROJECT_ID).orEmpty()
        val userId = intent.getStringExtra(EXTRA_USER_ID).orEmpty()

        when (intent.action) {
            ACTION_SNOOZE -> {
                NotificationManagerCompat.from(context).cancel(ideaId.hashCode())
                if (ideaId.isNotBlank() && !ideaId.startsWith("preview_") && !ReminderScheduler.isAutoDigestId(ideaId)) {
                    val scheduler = ReminderScheduler(context)
                    scheduler.scheduleReminder(
                        ideaId = ideaId,
                        title = title,
                        body = body,
                        projectName = projectName,
                        triggerAtMillis = System.currentTimeMillis() + 60L * 60_000L,
                        projectId = projectId,
                        userId = userId,
                        isAutoScheduled = false
                    )
                }
                return
            }

            ACTION_COMPLETE -> {
                NotificationManagerCompat.from(context).cancel(ideaId.hashCode())
                if (ideaId.isBlank() || ideaId.startsWith("preview_") || ReminderScheduler.isAutoDigestId(ideaId)) return
                ReminderScheduler(context).cancelReminder(ideaId)
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        runCatching {
                            if (userId == "local_guest" || userId.isBlank()) {
                                LocalGuestRepository(context).toggleIdeaCompletion(
                                    userId = "local_guest",
                                    ideaId = ideaId,
                                    completed = true,
                                    projectId = projectId
                                )
                            } else if (FirebaseApp.getApps(context).isNotEmpty()) {
                                val currentUid = FirebaseAuth.getInstance().currentUser?.uid
                                if (currentUid == userId) {
                                    val dbId = context.getString(R.string.firestore_database_id)
                                    val repo = FluidRepository(FirebaseFirestore.getInstance(dbId))
                                    repo.toggleIdeaCompletion(userId, ideaId, true, projectId)
                                }
                            }
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
                return
            }
        }

        ensureChannel(context)
        val isPreview = ideaId.startsWith("preview_")
        val isAutoDigest = ReminderScheduler.isAutoDigestId(ideaId)
        val nowMillis = System.currentTimeMillis()

        if (isAutoDigest) {
            ReminderStore.remove(context, ideaId)
            // Always schedule the next 08:00 AM / 03:00 PM slot so the 2x/day rhythm stays alive
            ReminderScheduler(context).scheduleNextAutoDigestCarryOver(
                title = title,
                body = body,
                userId = userId,
                referenceMillis = nowMillis + 60_000L
            )
            // Strictly enforce that automatic alerts only show in the 8:00 AM or 3:00 PM windows
            if (!ReminderScheduler.isWithinAutoDeliveryWindow(nowMillis)) {
                return
            }
            if (ReminderStore.wasRecentlyDelivered(context, ideaId, DEDUP_WINDOW_MILLIS)) {
                return
            }
            ReminderStore.recordDelivered(context, ideaId, nowMillis)
        } else if (!isPreview) {
            if (ReminderStore.wasRecentlyDelivered(context, ideaId, DEDUP_WINDOW_MILLIS)) {
                ReminderStore.remove(context, ideaId)
                return
            }
            ReminderStore.recordDelivered(context, ideaId, nowMillis)
            ReminderStore.remove(context, ideaId)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (ideaId.isNotBlank() && !isPreview && !isAutoDigest) {
                putExtra(MainActivity.EXTRA_OPEN_IDEA_ID, ideaId)
                if (projectId.isNotBlank()) {
                    putExtra(MainActivity.EXTRA_OPEN_PROJECT_ID, projectId)
                }
            }
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            ideaId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val displayTitle = if (projectName.isNotBlank()) "[$projectName] $title" else title

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.img_fluid_os_monochrome_fg)
            .setContentTitle(displayTitle)
            .setContentText(body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(displayTitle)
                    .bigText(body)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setGroup(NOTIFICATION_GROUP_KEY)
            .setContentIntent(contentPendingIntent)

        if (!isPreview && !isAutoDigest && ideaId.isNotBlank()) {
            val completeIntent = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_COMPLETE
                putExtra(EXTRA_IDEA_ID, ideaId)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
                putExtra(EXTRA_PROJECT, projectName)
                putExtra(EXTRA_PROJECT_ID, projectId)
                putExtra(EXTRA_USER_ID, userId)
            }
            val completePending = PendingIntent.getBroadcast(
                context,
                (ideaId + "_done").hashCode(),
                completeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_SNOOZE
                putExtra(EXTRA_IDEA_ID, ideaId)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
                putExtra(EXTRA_PROJECT, projectName)
                putExtra(EXTRA_PROJECT_ID, projectId)
                putExtra(EXTRA_USER_ID, userId)
            }
            val snoozePending = PendingIntent.getBroadcast(
                context,
                (ideaId + "_snooze").hashCode(),
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            builder.addAction(0, "Completar", completePending)
            builder.addAction(0, "Posponer 1h", snoozePending)
        }

        try {
            NotificationManagerCompat.from(context).notify(ideaId.hashCode(), builder.build())
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS permission not granted on Android 13+
        }
    }

    companion object {
        const val CHANNEL_ID = "fluid_os_reminders"
        private const val NOTIFICATION_GROUP_KEY = "fluid_os_reminders_group"
        private const val DEDUP_WINDOW_MILLIS = 60L * 60_000L
        const val ACTION_SHOW = "com.example.fluidos.ACTION_REMINDER_SHOW"
        const val ACTION_COMPLETE = "com.example.fluidos.ACTION_REMINDER_COMPLETE"
        const val ACTION_SNOOZE = "com.example.fluidos.ACTION_REMINDER_SNOOZE"
        const val EXTRA_IDEA_ID = "extra_idea_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_PROJECT = "extra_project"
        const val EXTRA_PROJECT_ID = "extra_project_id"
        const val EXTRA_USER_ID = "extra_user_id"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.reminder_channel_name),
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = context.getString(R.string.reminder_channel_desc)
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }
    }
}
