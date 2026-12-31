package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Thread-safe reusable [SimpleDateFormat] instances to avoid per-call allocations
 * inside Compose recompositions, 365-day streak loops, and API parsers.
 */
object DateFormats {
    private val esLocale: Locale = Locale.forLanguageTag("es-ES")

    private class DateFormatHolder(
        private val syncLocalTimeZone: Boolean,
        private val factory: () -> SimpleDateFormat
    ) {
        private val local = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat = factory()
        }

        fun get(): SimpleDateFormat {
            val fmt = local.get() ?: factory().also { local.set(it) }
            if (syncLocalTimeZone) {
                val defaultTz = TimeZone.getDefault()
                if (fmt.timeZone.id != defaultTz.id) {
                    fmt.timeZone = defaultTz
                }
            }
            return fmt
        }
    }

    private val isoDate = DateFormatHolder(syncLocalTimeZone = true) {
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }

    private val shortWeekdayEs = DateFormatHolder(syncLocalTimeZone = true) {
        SimpleDateFormat("EE", esLocale)
    }

    private val monthYearEs = DateFormatHolder(syncLocalTimeZone = true) {
        SimpleDateFormat("MMMM yyyy", esLocale)
    }

    private val monthFullEs = DateFormatHolder(syncLocalTimeZone = true) {
        SimpleDateFormat("LLLL", esLocale)
    }

    private val dayMonthEs = DateFormatHolder(syncLocalTimeZone = true) {
        SimpleDateFormat("EEEE d 'de' MMMM", esLocale)
    }

    private val dayMonthCommaEs = DateFormatHolder(syncLocalTimeZone = true) {
        SimpleDateFormat("EEEE, d 'de' MMMM", esLocale)
    }

    private val rfc3339UtcSeconds = DateFormatHolder(syncLocalTimeZone = false) {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    private val rfc3339UtcMillis = DateFormatHolder(syncLocalTimeZone = false) {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    private val rfc3339WithOffset = DateFormatHolder(syncLocalTimeZone = true) {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US)
    }

    private val rfc3339Local = DateFormatHolder(syncLocalTimeZone = true) {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
    }

    fun formatIsoDate(timeMillis: Long): String = isoDate.get().format(Date(timeMillis))

    fun parseIsoDate(dateKey: String): Date? = runCatching { isoDate.get().parse(dateKey) }.getOrNull()

    fun formatShortWeekdayEs(date: Date): String = shortWeekdayEs.get().format(date)

    fun formatMonthYearEs(date: Date): String = monthYearEs.get().format(date)

    fun formatMonthFullEs(date: Date): String = monthFullEs.get().format(date)

    fun formatDayMonthEs(date: Date): String = dayMonthEs.get().format(date)

    fun formatDayMonthCommaEs(date: Date): String = dayMonthCommaEs.get().format(date)

    fun formatRfc3339UtcSeconds(millis: Long): String = rfc3339UtcSeconds.get().format(Date(millis))

    fun formatRfc3339UtcMillis(millis: Long): String = rfc3339UtcMillis.get().format(Date(millis))

    fun parseRfc3339UtcMillis(raw: String): Long? =
        runCatching { rfc3339UtcMillis.get().parse(raw)?.time }.getOrNull()

    fun parseRfc3339UtcSeconds(raw: String): Long? =
        runCatching { rfc3339UtcSeconds.get().parse(raw)?.time }.getOrNull()

    fun parseRfc3339WithOffset(raw: String): Long? =
        runCatching { rfc3339WithOffset.get().parse(raw)?.time }.getOrNull()

    fun parseRfc3339Local(raw: String): Long? =
        runCatching { rfc3339Local.get().parse(raw)?.time }.getOrNull()
}
