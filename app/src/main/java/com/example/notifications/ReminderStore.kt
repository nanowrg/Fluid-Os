package com.example.notifications

import android.content.Context
import org.json.JSONObject
import java.io.File

data class StoredReminder(
    val ideaId: String,
    val title: String,
    val body: String,
    val projectName: String,
    val projectId: String,
    val userId: String,
    val triggerAtMillis: Long,
    val isAutoScheduled: Boolean = false
)

/**
 * Persists scheduled local reminder metadata and recent delivery timestamps so alarms survive
 * device reboots and never spam duplicate notifications for the same idea.
 */
object ReminderStore {
    private const val FILE_NAME = "scheduled_reminders.json"
    private const val DELIVERED_FILE_NAME = "delivered_reminders.json"

    @Synchronized
    fun save(context: Context, reminder: StoredReminder) {
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        runCatching {
            val root = if (file.exists()) JSONObject(file.readText()) else JSONObject()
            root.put(
                reminder.ideaId,
                JSONObject()
                    .put("title", reminder.title.take(1200))
                    .put("body", reminder.body.take(2000))
                    .put("projectName", reminder.projectName.take(60))
                    .put("projectId", reminder.projectId.take(100))
                    .put("userId", reminder.userId.take(128))
                    .put("triggerAtMillis", reminder.triggerAtMillis)
                    .put("isAutoScheduled", reminder.isAutoScheduled)
            )
            file.writeText(root.toString())
        }
    }

    @Synchronized
    fun remove(context: Context, ideaId: String) {
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        if (!file.exists()) return
        runCatching {
            val root = JSONObject(file.readText())
            root.remove(ideaId)
            file.writeText(root.toString())
        }
    }

    @Synchronized
    fun getAll(context: Context): List<StoredReminder> {
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        if (!file.exists()) return emptyList()
        return runCatching {
            val root = JSONObject(file.readText())
            val keys = root.keys()
            buildList {
                while (keys.hasNext()) {
                    val ideaId = keys.next()
                    val obj = root.optJSONObject(ideaId) ?: continue
                    val trigger = obj.optLong("triggerAtMillis", 0L)
                    if (trigger > 0L) {
                        add(
                            StoredReminder(
                                ideaId = ideaId,
                                title = obj.optString("title", "Fluid OS"),
                                body = obj.optString("body", ""),
                                projectName = obj.optString("projectName", ""),
                                projectId = obj.optString("projectId", ""),
                                userId = obj.optString("userId", ""),
                                triggerAtMillis = trigger,
                                isAutoScheduled = obj.optBoolean("isAutoScheduled", false)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun wasRecentlyDelivered(context: Context, ideaId: String, windowMillis: Long): Boolean {
        if (ideaId.isBlank()) return false
        val file = File(context.applicationContext.filesDir, DELIVERED_FILE_NAME)
        if (!file.exists()) return false
        val now = System.currentTimeMillis()
        return runCatching {
            val root = JSONObject(file.readText())
            val lastMillis = root.optLong(ideaId, 0L)
            lastMillis > 0L && (now - lastMillis) < windowMillis
        }.getOrDefault(false)
    }

    @Synchronized
    fun recordDelivered(context: Context, ideaId: String, timestampMillis: Long = System.currentTimeMillis()) {
        if (ideaId.isBlank()) return
        val file = File(context.applicationContext.filesDir, DELIVERED_FILE_NAME)
        runCatching {
            val root = if (file.exists()) JSONObject(file.readText()) else JSONObject()
            val cutoff = timestampMillis - 7L * 24L * 60L * 60_000L
            val keys = root.keys().asSequence().toList()
            keys.forEach { key ->
                if (root.optLong(key, 0L) < cutoff) {
                    root.remove(key)
                }
            }
            root.put(ideaId, timestampMillis)
            file.writeText(root.toString())
        }
    }

    @Synchronized
    fun clearDelivered(context: Context, ideaId: String) {
        if (ideaId.isBlank()) return
        val file = File(context.applicationContext.filesDir, DELIVERED_FILE_NAME)
        if (!file.exists()) return
        runCatching {
            val root = JSONObject(file.readText())
            if (root.has(ideaId)) {
                root.remove(ideaId)
                file.writeText(root.toString())
            }
        }
    }
}
