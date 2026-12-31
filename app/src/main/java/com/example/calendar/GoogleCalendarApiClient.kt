package com.example.calendar

import com.example.network.SharedHttpClient
import com.example.util.DateFormats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.InputStream
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
import java.util.concurrent.TimeUnit

data class GoogleCalendarEvent(
    val id: String,
    val calendarId: String,
    val calendarName: String,
    val title: String,
    val description: String,
    val location: String,
    val htmlLink: String,
    val startMillis: Long,
    val endMillis: Long,
    val isAllDay: Boolean,
    val colorIndex: Int = 0
)

data class RemoteCalendarInfo(
    val id: String,
    val summary: String,
    val isPrimary: Boolean,
    val selected: Boolean
)

class GoogleCalendarUnauthorizedException : IOException("Sesión de Google Calendar expirada.")

/**
 * Lightweight HTTPS-only client for Google Calendar REST API v3.
 * Read-only access; access tokens are passed per call and never persisted or logged.
 */
class GoogleCalendarApiClient {
    private companion object {
        const val BASE_URL = "https://www.googleapis.com/calendar/v3"
        const val CONNECT_TIMEOUT_MS = 10_000
        const val READ_TIMEOUT_MS = 15_000
        const val MAX_SECONDARY_CALENDARS = 5
    }

    suspend fun fetchEventsForWindow(
        accessToken: String,
        timeMinMillis: Long,
        timeMaxMillis: Long
    ): Result<List<GoogleCalendarEvent>> = withContext(Dispatchers.IO) {
        runCatching {
            val calendars = listVisibleCalendarsInternal(accessToken)
                .ifEmpty {
                    listOf(
                        RemoteCalendarInfo(
                            id = "primary",
                            summary = "Principal",
                            isPrimary = true,
                            selected = true
                        )
                    )
                }

            val targets = calendars
                .filter { it.isPrimary || it.selected }
                .sortedByDescending { it.isPrimary }
                .take(1 + MAX_SECONDARY_CALENDARS)

            val seen = HashSet<String>()
            val merged = mutableListOf<GoogleCalendarEvent>()

            targets.forEachIndexed { index, cal ->
                val list = runCatching {
                    listEventsInternal(
                        accessToken = accessToken,
                        calendarId = cal.id,
                        calendarName = cal.summary,
                        timeMinMillis = timeMinMillis,
                        timeMaxMillis = timeMaxMillis,
                        colorIndex = index
                    )
                }.getOrElse { err ->
                    if (err is GoogleCalendarUnauthorizedException) throw err
                    emptyList()
                }
                for (ev in list) {
                    val key = "${ev.calendarId}:${ev.id}:${ev.startMillis}"
                    if (seen.add(key)) merged.add(ev)
                }
            }

            merged.sortedWith(compareBy<GoogleCalendarEvent> { it.startMillis }.thenBy { !it.isAllDay })
        }
    }

    private fun listVisibleCalendarsInternal(accessToken: String): List<RemoteCalendarInfo> {
        return runCatching {
            val json = executeGet(
                path = "/users/me/calendarList?maxResults=50&minAccessRole=reader",
                accessToken = accessToken
            )
            val items = json.optJSONArray("items") ?: JSONArray()
            buildList {
                for (i in 0 until items.length()) {
                    val obj = items.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    if (id.isBlank()) continue
                    val hidden = obj.optBoolean("hidden", false)
                    if (hidden) continue
                    val summary = obj.optString("summaryOverride")
                        .ifBlank { obj.optString("summary") }
                        .ifBlank { "Calendario" }
                    add(
                        RemoteCalendarInfo(
                            id = id,
                            summary = summary,
                            isPrimary = obj.optBoolean("primary", false),
                            selected = obj.optBoolean("selected", true)
                        )
                    )
                }
            }
        }.getOrElse { err ->
            if (err is GoogleCalendarUnauthorizedException) throw err
            emptyList()
        }
    }

    private fun listEventsInternal(
        accessToken: String,
        calendarId: String,
        calendarName: String,
        timeMinMillis: Long,
        timeMaxMillis: Long,
        colorIndex: Int
    ): List<GoogleCalendarEvent> {
        val encodedId = encodeSegment(calendarId)
        val timeMin = encodeQuery(formatRfc3339Utc(timeMinMillis))
        val timeMax = encodeQuery(formatRfc3339Utc(timeMaxMillis))
        val json = executeGet(
            path = "/calendars/$encodedId/events?singleEvents=true&orderBy=startTime&maxResults=250&timeMin=$timeMin&timeMax=$timeMax",
            accessToken = accessToken
        )
        val items = json.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                if (obj.optString("status") == "cancelled") continue
                val id = obj.optString("id").ifBlank { continue }
                val startObj = obj.optJSONObject("start") ?: continue
                val endObj = obj.optJSONObject("end")

                val startDateOnly = startObj.optString("date")
                val startDateTime = startObj.optString("dateTime")
                val isAllDay = startDateOnly.isNotBlank() && startDateTime.isBlank()

                val startMillis: Long
                val endMillis: Long
                if (isAllDay) {
                    startMillis = parseLocalDateMillis(startDateOnly)
                    val endDateOnly = endObj?.optString("date").orEmpty()
                    val exclusiveEnd = if (endDateOnly.isNotBlank()) {
                        parseLocalDateMillis(endDateOnly)
                    } else {
                        startMillis + DAY_MS
                    }
                    // Ensure at least 1 day span; keep end inclusive-friendly by storing exclusiveEnd
                    endMillis = maxOf(exclusiveEnd, startMillis + DAY_MS)
                } else {
                    startMillis = parseRfc3339Millis(startDateTime)
                    if (startMillis <= 0L) continue
                    val rawEnd = endObj?.optString("dateTime").orEmpty()
                    val parsedEnd = parseRfc3339Millis(rawEnd)
                    endMillis = if (parsedEnd > startMillis) parsedEnd else startMillis + HOUR_MS
                }
                if (startMillis <= 0L) continue

                val summary = obj.optString("summary").ifBlank { "(Sin título)" }
                val description = obj.optString("description")
                val location = obj.optString("location")
                val htmlLink = obj.optString("htmlLink")

                add(
                    GoogleCalendarEvent(
                        id = id,
                        calendarId = calendarId,
                        calendarName = calendarName,
                        title = summary,
                        description = description,
                        location = location,
                        htmlLink = htmlLink,
                        startMillis = startMillis,
                        endMillis = endMillis,
                        isAllDay = isAllDay,
                        colorIndex = colorIndex
                    )
                )
            }
        }
    }

    private val httpClient by lazy {
        SharedHttpClient.client.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(CONNECT_TIMEOUT_MS.toLong(), TimeUnit.MILLISECONDS)
            .readTimeout(READ_TIMEOUT_MS.toLong(), TimeUnit.MILLISECONDS)
            .build()
    }

    private fun executeGet(path: String, accessToken: String): JSONObject {
        val cleanToken = accessToken.trim()
        if (cleanToken.isEmpty() || cleanToken.any { it.code < 0x21 || it.code == 0x7F }) {
            throw GoogleCalendarUnauthorizedException()
        }
        val url = URL("$BASE_URL$path")
        check(url.protocol == "https" && url.host == "www.googleapis.com") {
            "Destino inválido para Google Calendar API."
        }
        val request = Request.Builder()
            .url(url)
            .get()
            .header("Authorization", "Bearer $cleanToken")
            .header("Accept", "application/json")
            .build()
        httpClient.newCall(request).execute().use { response ->
            val code = response.code
            if (code == 401) {
                throw GoogleCalendarUnauthorizedException()
            }
            if (!response.isSuccessful) {
                val errText = runCatching {
                    readStreamBounded(response.body?.byteStream(), maxBytes = 64 * 1024)
                }.getOrDefault("")
                val msg = runCatching {
                    JSONObject(errText).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                throw IOException(
                    msg.ifBlank { "Google Calendar API respondió HTTP $code." }
                )
            }
            val text = readStreamBounded(response.body?.byteStream(), maxBytes = 3 * 1024 * 1024)
            return if (text.isBlank()) JSONObject() else JSONObject(text)
        }
    }

    private fun encodeSegment(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun encodeQuery(value: String): String =
        URLEncoder.encode(value, "UTF-8")

    private fun readStreamBounded(stream: InputStream?, maxBytes: Int): String {
        if (stream == null) return ""
        return stream.use { input ->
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
            if (total == maxBytes && input.read() != -1) {
                throw IOException("La respuesta de Google Calendar excede el límite permitido.")
            }
            out.toString(Charsets.UTF_8.name())
        }
    }

    private fun formatRfc3339Utc(millis: Long): String = DateFormats.formatRfc3339UtcSeconds(millis)

    private fun parseLocalDateMillis(dateStr: String): Long {
        val parts = dateStr.split("-")
        if (parts.size != 3) return 0L
        val year = parts[0].toIntOrNull() ?: return 0L
        val month = (parts[1].toIntOrNull() ?: return 0L) - 1
        val day = parts[2].toIntOrNull() ?: return 0L
        return Calendar.getInstance().apply {
            set(year, month, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    internal fun parseRfc3339Millis(raw: String): Long {
        if (raw.isBlank()) return 0L
        // Normalize trailing offset (+HH:MM / -HH:MM) to +HHMM / -HHMM for Java SimpleDateFormat Z on API 24+
        val normalized = raw.trim().let { s ->
            when {
                s.endsWith("Z", ignoreCase = true) -> s.dropLast(1) + "+0000"
                s.length >= 6 && (s[s.length - 6] == '+' || s[s.length - 6] == '-') && s[s.length - 3] == ':' ->
                    s.substring(0, s.length - 3) + s.substring(s.length - 2)
                else -> s
            }
        }
        // Strip fractional seconds cleanly if present (e.g. .123 or .123456)
        val withoutFraction = normalized.replace(Regex("\\.\\d+"), "")
        return DateFormats.parseRfc3339WithOffset(withoutFraction)
            ?: DateFormats.parseRfc3339Local(withoutFraction)
            ?: 0L
    }
}

private const val HOUR_MS = 60L * 60_000L
private const val DAY_MS = 24L * HOUR_MS
