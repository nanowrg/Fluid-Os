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
import com.example.data.model.IdeaItem
import java.util.Calendar
import java.util.TimeZone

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

        // Always cancel any prior alarm for the same idea before replacing it
        val existingIntent = buildPendingIntent(ideaId, "", "", "", "", "")
        alarmManager.cancel(existingIntent)

        // Manual reminders fire at the exact user-chosen timestamp (never shifted).
        // Automatic reminders are strictly clamped to the two daily slots: 08:00 AM or 03:00 PM.
        val adjustedTrigger = if (isAutoScheduled) {
            computeNextAutoSlotMillis(now)
        } else {
            if (triggerAtMillis <= now) return
            // Explicit reminders reset recent-delivery dedup so the user's chosen alert fires as requested
            ReminderStore.clearDelivered(appContext, ideaId)
            triggerAtMillis
        }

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
        setAlarmSmart(adjustedTrigger, pendingIntent)
    }

    /**
     * Consolidates ALL pending ideas that have NO manual reminder/hour into at most TWO
     * automatic notifications per day: strictly at 08:00 AM and 03:00 PM.
     * Also cancels any legacy per-idea auto-scheduled alarms so nothing fires every 45–120 min.
     */
    fun syncDailyAutoDigest(
        ideas: List<IdeaItem>,
        enabled: Boolean,
        userId: String = ""
    ) {
        val now = System.currentTimeMillis()

        // Purge any legacy per-idea auto-scheduled alarms
        ReminderStore.getAll(appContext)
            .filter { it.isAutoScheduled && !isAutoDigestId(it.ideaId) }
            .forEach { cancelReminder(it.ideaId) }

        // Always clear previous digest slots before re-scheduling the single next slot
        clearDigestSlot(AUTO_DIGEST_MORNING_ID)
        clearDigestSlot(AUTO_DIGEST_AFTERNOON_ID)

        if (!enabled || !hasNotificationPermission()) return

        val pendingUntimed = ideas
            .filter { !it.completed && !it.reminderEnabled }
            .sortedByDescending { it.priorityScore }

        if (pendingUntimed.isEmpty()) return

        val nextSlot = computeNextAutoSlotMillis(now)
        val slotId = autoDigestSlotId(nextSlot)
        val titles = pendingUntimed.map { it.title.ifBlank { it.rawText }.trim() }.filter { it.isNotEmpty() }
        if (titles.isEmpty()) return

        val (digestTitle, digestBody) = buildAutoDigestContent(titles, nextSlot)
        scheduleDigestInternal(
            slotId = slotId,
            title = digestTitle,
            body = digestBody,
            triggerAtMillis = nextSlot,
            userId = userId
        )
    }

    /**
     * Schedules the next 08:00 AM or 03:00 PM digest slot right after the current digest fires,
     * keeping the 2x/day rhythm working even if the user doesn't reopen the app in between.
     */
    fun scheduleNextAutoDigestCarryOver(
        title: String,
        body: String,
        userId: String,
        referenceMillis: Long = System.currentTimeMillis()
    ) {
        if (!hasNotificationPermission() || body.isBlank()) return
        val nextSlot = computeNextAutoSlotMillis(referenceMillis)
        val slotId = autoDigestSlotId(nextSlot)
        clearDigestSlot(if (slotId == AUTO_DIGEST_MORNING_ID) AUTO_DIGEST_AFTERNOON_ID else AUTO_DIGEST_MORNING_ID)
        scheduleDigestInternal(
            slotId = slotId,
            title = formatDigestTitleForSlot(title, nextSlot),
            body = body,
            triggerAtMillis = nextSlot,
            userId = userId
        )
    }

    private fun scheduleDigestInternal(
        slotId: String,
        title: String,
        body: String,
        triggerAtMillis: Long,
        userId: String
    ) {
        ReminderStore.save(
            appContext,
            StoredReminder(
                ideaId = slotId,
                title = title,
                body = body,
                projectName = "",
                projectId = "",
                userId = userId,
                triggerAtMillis = triggerAtMillis,
                isAutoScheduled = true
            )
        )
        val pendingIntent = buildPendingIntent(
            ideaId = slotId,
            title = title,
            body = body,
            projectName = "",
            projectId = "",
            userId = userId
        )
        setAlarmSmart(triggerAtMillis, pendingIntent)
    }

    private fun clearDigestSlot(slotId: String) {
        ReminderStore.remove(appContext, slotId)
        val pendingIntent = buildPendingIntent(slotId, "", "", "", "", "")
        alarmManager.cancel(pendingIntent)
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
        val activeDigests = mutableListOf<StoredReminder>()

        deduped.forEach { stored ->
            when {
                stored.isAutoScheduled && !isAutoDigestId(stored.ideaId) -> {
                    // Drop legacy hourly / 45-min per-idea auto alarms
                    cancelReminder(stored.ideaId)
                }
                isAutoDigestId(stored.ideaId) -> {
                    alarmManager.cancel(buildPendingIntent(stored.ideaId, "", "", "", "", ""))
                    ReminderStore.remove(appContext, stored.ideaId)
                    activeDigests.add(stored)
                }
                stored.triggerAtMillis > now -> {
                    // Manual reminder: keep its exact user-chosen timestamp untouched
                    val pendingIntent = buildPendingIntent(
                        ideaId = stored.ideaId,
                        title = stored.title,
                        body = stored.body,
                        projectName = stored.projectName,
                        projectId = stored.projectId,
                        userId = stored.userId
                    )
                    alarmManager.cancel(pendingIntent)
                    setAlarmSmart(stored.triggerAtMillis, pendingIntent)
                }
                else -> {
                    ReminderStore.remove(appContext, stored.ideaId)
                }
            }
        }

        val latestDigest = activeDigests.maxByOrNull { it.triggerAtMillis }
        if (latestDigest != null && hasNotificationPermission()) {
            scheduleNextAutoDigestCarryOver(
                title = latestDigest.title,
                body = latestDigest.body,
                userId = latestDigest.userId,
                referenceMillis = now
            )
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

    private fun setAlarmSmart(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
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
        const val AUTO_DIGEST_PREFIX = "auto_digest_"
        const val AUTO_DIGEST_MORNING_ID = "auto_digest_08"
        const val AUTO_DIGEST_AFTERNOON_ID = "auto_digest_15"
        const val AUTO_SLOT_MORNING_HOUR = 8
        const val AUTO_SLOT_AFTERNOON_HOUR = 15

        fun isAutoDigestId(ideaId: String): Boolean = ideaId.startsWith(AUTO_DIGEST_PREFIX)

        /**
         * Returns strictly the next allowed automatic alert timestamp:
         * either today at 08:00:00, today at 15:00:00, or tomorrow at 08:00:00.
         */
        fun computeNextAutoSlotMillis(
            referenceMillis: Long,
            timeZone: TimeZone = TimeZone.getDefault()
        ): Long {
            val morningToday = Calendar.getInstance(timeZone).apply {
                timeInMillis = referenceMillis
                set(Calendar.HOUR_OF_DAY, AUTO_SLOT_MORNING_HOUR)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            if (referenceMillis < morningToday) return morningToday

            val afternoonToday = Calendar.getInstance(timeZone).apply {
                timeInMillis = referenceMillis
                set(Calendar.HOUR_OF_DAY, AUTO_SLOT_AFTERNOON_HOUR)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            if (referenceMillis < afternoonToday) return afternoonToday

            return Calendar.getInstance(timeZone).apply {
                timeInMillis = referenceMillis
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, AUTO_SLOT_MORNING_HOUR)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        fun autoDigestSlotId(
            triggerAtMillis: Long,
            timeZone: TimeZone = TimeZone.getDefault()
        ): String {
            val hour = Calendar.getInstance(timeZone).apply { timeInMillis = triggerAtMillis }
                .get(Calendar.HOUR_OF_DAY)
            return if (hour == AUTO_SLOT_AFTERNOON_HOUR) AUTO_DIGEST_AFTERNOON_ID else AUTO_DIGEST_MORNING_ID
        }

        fun isWithinAutoDeliveryWindow(
            nowMillis: Long,
            timeZone: TimeZone = TimeZone.getDefault()
        ): Boolean {
            val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val minute = cal.get(Calendar.MINUTE)
            return hour == AUTO_SLOT_MORNING_HOUR ||
                hour == AUTO_SLOT_AFTERNOON_HOUR ||
                (hour == AUTO_SLOT_AFTERNOON_HOUR + 1 && minute <= 15)
        }

        fun buildAutoDigestContent(
            pendingTitles: List<String>,
            triggerAtMillis: Long,
            timeZone: TimeZone = TimeZone.getDefault()
        ): Pair<String, String> {
            val slotLabel = slotLabel(triggerAtMillis, timeZone)
            val count = pendingTitles.size
            val title = if (count == 1) {
                "1 idea pendiente · $slotLabel"
            } else {
                "$count ideas pendientes · $slotLabel"
            }
            val visible = pendingTitles.take(6)
            val extra = count - visible.size
            val body = buildString {
                visible.forEachIndexed { idx, itemTitle ->
                    if (idx > 0) append('\n')
                    append("• ")
                    append(itemTitle)
                }
                if (extra > 0) {
                    append("\n+ $extra más en tu bandeja")
                }
            }
            return title to body
        }

        private fun formatDigestTitleForSlot(
            existingTitle: String,
            nextSlotMillis: Long,
            timeZone: TimeZone = TimeZone.getDefault()
        ): String {
            val base = existingTitle.substringBefore(" · ").ifBlank { "Ideas pendientes" }
            return "$base · ${slotLabel(nextSlotMillis, timeZone)}"
        }

        private fun slotLabel(
            triggerAtMillis: Long,
            timeZone: TimeZone = TimeZone.getDefault()
        ): String {
            val hour = Calendar.getInstance(timeZone).apply { timeInMillis = triggerAtMillis }
                .get(Calendar.HOUR_OF_DAY)
            return if (hour == AUTO_SLOT_AFTERNOON_HOUR) "3:00 PM" else "8:00 AM"
        }
    }
}
