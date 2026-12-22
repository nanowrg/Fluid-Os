package com.example.tasks

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class RemoteTaskList(
    val id: String,
    val title: String
)

data class RemoteTask(
    val id: String,
    val taskListId: String,
    val title: String,
    val notes: String,
    val completed: Boolean,
    val deleted: Boolean,
    val dueMillis: Long,
    val updatedMillis: Long
)

class GoogleTasksUnauthorizedException : IOException("Sesión de Google Tasks expirada.")

/**
 * Lightweight HTTPS-only client for Google Tasks REST API v1.
 * Access tokens are passed per call and never persisted or logged.
 */
class GoogleTasksApiClient {
    private companion object {
        const val BASE_URL = "https://tasks.googleapis.com/tasks/v1"
        const val CONNECT_TIMEOUT_MS = 10_000
        const val READ_TIMEOUT_MS = 15_000
    }

    suspend fun listTaskLists(accessToken: String): Result<List<RemoteTaskList>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = executeRequest(
                    method = "GET",
                    path = "/users/@me/lists?maxResults=100",
                    accessToken = accessToken
                )
                val items = json.optJSONArray("items") ?: JSONArray()
                buildList {
                    for (i in 0 until items.length()) {
                        val obj = items.optJSONObject(i) ?: continue
                        val id = obj.optString("id")
                        val title = obj.optString("title")
                        if (id.isNotBlank() && title.isNotBlank()) {
                            add(RemoteTaskList(id = id, title = title))
                        }
                    }
                }
            }
        }

    suspend fun createTaskList(accessToken: String, title: String): Result<RemoteTaskList> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject().put("title", title.trim().take(60))
                val json = executeRequest(
                    method = "POST",
                    path = "/users/@me/lists",
                    accessToken = accessToken,
                    body = body
                )
                RemoteTaskList(
                    id = json.getString("id"),
                    title = json.optString("title", title)
                )
            }
        }

    suspend fun listTasks(accessToken: String, taskListId: String): Result<List<RemoteTask>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val encodedListId = encodeSegment(taskListId)
                val json = executeRequest(
                    method = "GET",
                    path = "/lists/$encodedListId/tasks?showCompleted=true&showHidden=true&maxResults=100",
                    accessToken = accessToken
                )
                val items = json.optJSONArray("items") ?: JSONArray()
                buildList {
                    for (i in 0 until items.length()) {
                        val obj = items.optJSONObject(i) ?: continue
                        val id = obj.optString("id")
                        val title = obj.optString("title")
                        if (id.isBlank() || title.isBlank()) continue
                        add(
                            RemoteTask(
                                id = id,
                                taskListId = taskListId,
                                title = title,
                                notes = obj.optString("notes", ""),
                                completed = obj.optString("status") == "completed",
                                deleted = obj.optBoolean("deleted", false),
                                dueMillis = parseRfc3339Millis(obj.optString("due", "")),
                                updatedMillis = parseRfc3339Millis(obj.optString("updated", ""))
                            )
                        )
                    }
                }
            }
        }

    suspend fun createTask(
        accessToken: String,
        taskListId: String,
        title: String,
        notes: String,
        completed: Boolean,
        dueMillis: Long
    ): Result<RemoteTask> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedListId = encodeSegment(taskListId)
            val body = JSONObject().apply {
                put("title", title.trim().take(1024))
                if (notes.isNotBlank()) put("notes", notes.take(2000))
                put("status", if (completed) "completed" else "needsAction")
                if (dueMillis > 0L) put("due", formatRfc3339(dueMillis))
            }
            val json = executeRequest(
                method = "POST",
                path = "/lists/$encodedListId/tasks",
                accessToken = accessToken,
                body = body
            )
            RemoteTask(
                id = json.getString("id"),
                taskListId = taskListId,
                title = json.optString("title", title),
                notes = json.optString("notes", notes),
                completed = json.optString("status") == "completed",
                deleted = false,
                dueMillis = dueMillis,
                updatedMillis = System.currentTimeMillis()
            )
        }
    }

    suspend fun updateTask(
        accessToken: String,
        taskListId: String,
        taskId: String,
        title: String,
        notes: String,
        completed: Boolean,
        dueMillis: Long
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedListId = encodeSegment(taskListId)
            val encodedTaskId = encodeSegment(taskId)
            val body = JSONObject().apply {
                put("id", taskId)
                put("title", title.trim().take(1024))
                put("notes", notes.take(2000))
                put("status", if (completed) "completed" else "needsAction")
                if (dueMillis > 0L) put("due", formatRfc3339(dueMillis))
            }
            executeRequest(
                method = "PATCH",
                path = "/lists/$encodedListId/tasks/$encodedTaskId",
                accessToken = accessToken,
                body = body
            )
            Unit
        }
    }

    private fun executeRequest(
        method: String,
        path: String,
        accessToken: String,
        body: JSONObject? = null
    ): JSONObject {
        val cleanToken = accessToken.trim()
        if (cleanToken.isEmpty() || cleanToken.any { it.code < 0x21 || it.code == 0x7F }) {
            throw GoogleTasksUnauthorizedException()
        }
        val url = URL("$BASE_URL$path")
        check(url.protocol == "https" && url.host == "tasks.googleapis.com") {
            "Destino inválido para Google Tasks API."
        }
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $cleanToken")
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
        }
        try {
            if (body != null) {
                conn.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(body.toString())
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = readStreamBounded(stream, maxBytes = 2 * 1024 * 1024)
            if (code == HttpURLConnection.HTTP_UNAUTHORIZED) {
                throw GoogleTasksUnauthorizedException()
            }
            if (code !in 200..299) {
                val msg = runCatching {
                    JSONObject(text).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                throw IOException(
                    msg.ifBlank { "Google Tasks API respondió HTTP $code." }
                )
            }
            return if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    private fun encodeSegment(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun readStreamBounded(stream: java.io.InputStream?, maxBytes: Int): String {
        if (stream == null) return ""
        return runCatching {
            stream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (total < maxBytes) {
                    val toRead = minOf(buf.size, maxBytes - total)
                    val read = input.read(buf, 0, toRead)
                    if (read <= 0) break
                    out.write(buf, 0, read)
                    total += read
                }
                out.toString(Charsets.UTF_8.name())
            }
        }.getOrDefault("")
    }

    private fun formatRfc3339(millis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date(millis))
    }

    private fun parseRfc3339Millis(raw: String): Long {
        if (raw.isBlank()) return 0L
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(raw)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return 0L
    }
}
