package com.example.data.ecosystem

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.util.Calendar
import java.util.Currency
import java.util.Locale
import java.util.UUID

enum class DcaDisplayCurrency(val code: String, val symbol: String, val label: String) {
    USD("USD", "$", "USD"),
    EUR("EUR", "€", "EUR"),
    MXN("MXN", "MX$", "MXN");

    companion object {
        fun fromCode(code: String?): DcaDisplayCurrency =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: USD
    }
}

data class WaterReminderConfig(
    val enabled: Boolean = false,
    val intervalHours: Int = 2,
    val startHour: Int = 8,
    val endHour: Int = 22
)

data class RoutineReminderConfig(
    val enabled: Boolean = false,
    val morningHour: Int = 7,
    val morningMinute: Int = 30,
    val afternoonHour: Int = 17,
    val afternoonMinute: Int = 30
)

data class HabitSchedulePref(
    val daysOfWeek: Set<Int> = ALL_WEEK_DAYS, // Calendar.MONDAY..Calendar.SUNDAY
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0
) {
    fun isScheduledOn(calendarDayOfWeek: Int): Boolean =
        daysOfWeek.isEmpty() || calendarDayOfWeek in daysOfWeek

    companion object {
        val ALL_WEEK_DAYS: Set<Int> = setOf(
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY,
            Calendar.SATURDAY,
            Calendar.SUNDAY
        )
    }
}

data class DcaPriceAlert(
    val id: String = UUID.randomUUID().toString(),
    val symbol: String,
    val targetPriceUsd: Double,
    val above: Boolean = true,
    val enabled: Boolean = true,
    val triggered: Boolean = false
)

data class EcosystemPrefsState(
    val waterReminder: WaterReminderConfig = WaterReminderConfig(),
    val routineReminder: RoutineReminderConfig = RoutineReminderConfig(),
    val habitSchedules: Map<String, HabitSchedulePref> = emptyMap(),
    val habitNotes: Map<String, String> = emptyMap(),
    val dcaCurrency: DcaDisplayCurrency = DcaDisplayCurrency.USD,
    val fxRatesFromUsd: Map<String, Double> = mapOf("USD" to 1.0, "EUR" to 0.92, "MXN" to 18.0),
    val fxLastUpdatedMillis: Long = 0L,
    val dcaPriceAlerts: List<DcaPriceAlert> = emptyList(),
    val bitgetAutoSyncMinutes: Int = 0
) {
    fun rateFor(currency: DcaDisplayCurrency): Double =
        if (currency == DcaDisplayCurrency.USD) 1.0 else (fxRatesFromUsd[currency.code] ?: 1.0)

    fun formatMoney(amountUsd: Double, maximumFractionDigits: Int = 2): String {
        val converted = amountUsd * rateFor(dcaCurrency)
        return NumberFormat.getCurrencyInstance(
            when (dcaCurrency) {
                DcaDisplayCurrency.USD -> Locale.US
                DcaDisplayCurrency.EUR -> Locale.GERMANY
                DcaDisplayCurrency.MXN -> Locale.forLanguageTag("es-MX")
            }
        ).apply {
            this.currency = Currency.getInstance(dcaCurrency.code)
            this.maximumFractionDigits = maximumFractionDigits
            this.minimumFractionDigits = if (maximumFractionDigits == 0) 0 else 2
        }.format(converted)
    }

    fun habitSchedule(habitId: String): HabitSchedulePref =
        habitSchedules[habitId] ?: HabitSchedulePref()

    fun habitNote(habitId: String, dateKey: String): String =
        habitNotes["${habitId}_$dateKey"].orEmpty()
}

/**
 * Device-local preferences store for ecosystem reminders, custom habit schedules/notes,
 * DCA base currency + FX rates, price alerts, and Bitget auto-sync interval.
 * Kept intentionally separate from Firestore so existing cloud schemas and security rules remain untouched.
 */
class EcosystemPrefsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<EcosystemPrefsState> = _state.asStateFlow()

    fun updateWaterReminder(config: WaterReminderConfig) {
        val safe = config.copy(
            intervalHours = config.intervalHours.coerceIn(1, 6),
            startHour = config.startHour.coerceIn(5, 20),
            endHour = config.endHour.coerceIn(config.startHour + 2, 23)
        )
        prefs.edit()
            .putBoolean(KEY_WATER_ENABLED, safe.enabled)
            .putInt(KEY_WATER_INTERVAL, safe.intervalHours)
            .putInt(KEY_WATER_START, safe.startHour)
            .putInt(KEY_WATER_END, safe.endHour)
            .apply()
        _state.value = _state.value.copy(waterReminder = safe)
    }

    fun updateRoutineReminder(config: RoutineReminderConfig) {
        val safe = config.copy(
            morningHour = config.morningHour.coerceIn(0, 23),
            morningMinute = config.morningMinute.coerceIn(0, 59),
            afternoonHour = config.afternoonHour.coerceIn(0, 23),
            afternoonMinute = config.afternoonMinute.coerceIn(0, 59)
        )
        prefs.edit()
            .putBoolean(KEY_ROUTINE_ENABLED, safe.enabled)
            .putInt(KEY_ROUTINE_M_H, safe.morningHour)
            .putInt(KEY_ROUTINE_M_M, safe.morningMinute)
            .putInt(KEY_ROUTINE_A_H, safe.afternoonHour)
            .putInt(KEY_ROUTINE_A_M, safe.afternoonMinute)
            .apply()
        _state.value = _state.value.copy(routineReminder = safe)
    }

    fun saveHabitSchedule(habitId: String, pref: HabitSchedulePref) {
        if (habitId.isBlank()) return
        val updated = _state.value.habitSchedules.toMutableMap().apply {
            put(
                habitId,
                pref.copy(
                    daysOfWeek = pref.daysOfWeek.ifEmpty { HabitSchedulePref.ALL_WEEK_DAYS },
                    reminderHour = pref.reminderHour.coerceIn(0, 23),
                    reminderMinute = pref.reminderMinute.coerceIn(0, 59)
                )
            )
        }
        val obj = JSONObject()
        updated.forEach { (id, sp) ->
            val daysArr = JSONArray().apply { sp.daysOfWeek.sorted().forEach { put(it) } }
            obj.put(
                id,
                JSONObject()
                    .put("days", daysArr)
                    .put("rem", sp.reminderEnabled)
                    .put("h", sp.reminderHour)
                    .put("m", sp.reminderMinute)
            )
        }
        prefs.edit().putString(KEY_HABIT_SCHEDULES, obj.toString()).apply()
        _state.value = _state.value.copy(habitSchedules = updated)
    }

    fun removeHabitData(habitId: String) {
        if (habitId.isBlank()) return
        val schedules = _state.value.habitSchedules.toMutableMap().apply { remove(habitId) }
        val notes = _state.value.habitNotes.filterKeys { !it.startsWith("${habitId}_") }
        persistHabitSchedules(schedules)
        persistHabitNotes(notes)
        _state.value = _state.value.copy(habitSchedules = schedules, habitNotes = notes)
    }

    fun saveHabitNote(habitId: String, dateKey: String, note: String) {
        if (habitId.isBlank() || dateKey.isBlank()) return
        val key = "${habitId}_$dateKey"
        val clean = note.trim().take(240)
        val notes = _state.value.habitNotes.toMutableMap()
        if (clean.isEmpty()) notes.remove(key) else notes[key] = clean
        persistHabitNotes(notes)
        _state.value = _state.value.copy(habitNotes = notes)
    }

    fun setDcaCurrency(currency: DcaDisplayCurrency) {
        prefs.edit().putString(KEY_DCA_CURRENCY, currency.code).apply()
        _state.value = _state.value.copy(dcaCurrency = currency)
    }

    fun setBitgetAutoSyncMinutes(minutes: Int) {
        val allowed = if (minutes in listOf(0, 15, 30, 60)) minutes else 0
        prefs.edit().putInt(KEY_BITGET_AUTO_SYNC_MIN, allowed).apply()
        _state.value = _state.value.copy(bitgetAutoSyncMinutes = allowed)
    }

    fun addOrUpdatePriceAlert(alert: DcaPriceAlert) {
        if (alert.symbol.isBlank() || alert.targetPriceUsd <= 0.0) return
        val normalized = alert.copy(symbol = alert.symbol.trim().uppercase())
        val updated = _state.value.dcaPriceAlerts.filterNot { it.id == normalized.id } + normalized
        persistPriceAlerts(updated)
        _state.value = _state.value.copy(dcaPriceAlerts = updated)
    }

    fun deletePriceAlert(alertId: String) {
        val updated = _state.value.dcaPriceAlerts.filterNot { it.id == alertId }
        persistPriceAlerts(updated)
        _state.value = _state.value.copy(dcaPriceAlerts = updated)
    }

    fun evaluatePriceAlerts(quotesUsd: Map<String, Double>): List<DcaPriceAlert> {
        if (quotesUsd.isEmpty()) return emptyList()
        val fired = mutableListOf<DcaPriceAlert>()
        var changed = false
        val updated = _state.value.dcaPriceAlerts.map { alert ->
            if (!alert.enabled) return@map alert
            val price = quotesUsd[alert.symbol.uppercase()] ?: return@map alert
            val crossed = if (alert.above) price >= alert.targetPriceUsd else price <= alert.targetPriceUsd
            if (crossed && !alert.triggered) {
                changed = true
                val hit = alert.copy(triggered = true)
                fired.add(hit)
                hit
            } else if (!crossed && alert.triggered) {
                // Re-arm automatically if price crosses back away from target
                changed = true
                alert.copy(triggered = false)
            } else {
                alert
            }
        }
        if (changed) {
            persistPriceAlerts(updated)
            _state.value = _state.value.copy(dcaPriceAlerts = updated)
        }
        return fired
    }

    suspend fun refreshFxRatesIfStale(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - _state.value.fxLastUpdatedMillis < FX_TTL_MS) return
        val fetched = withContext(Dispatchers.IO) {
            runCatching {
                val url = URL("https://api.frankfurter.app/latest?from=USD&to=EUR,MXN")
                require(url.protocol.equals("https", ignoreCase = true))
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6000
                    readTimeout = 6000
                }
                try {
                    if (conn.responseCode !in 200..299) return@runCatching null
                    val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8))
                        .use { it.readText().take(8_000) }
                    val rates = JSONObject(body).optJSONObject("rates") ?: return@runCatching null
                    val eur = rates.optDouble("EUR", 0.0)
                    val mxn = rates.optDouble("MXN", 0.0)
                    if (eur > 0.1 && mxn > 1.0) {
                        mapOf("USD" to 1.0, "EUR" to eur, "MXN" to mxn)
                    } else null
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }
        if (fetched != null) {
            prefs.edit()
                .putString(KEY_FX_RATES, JSONObject(fetched).toString())
                .putLong(KEY_FX_TS, now)
                .apply()
            _state.value = _state.value.copy(fxRatesFromUsd = fetched, fxLastUpdatedMillis = now)
        }
    }

    fun exportHabitSchedulesJson(): String = serializeHabitSchedules(_state.value.habitSchedules)

    fun exportHabitNotesJson(): String = serializeHabitNotes(_state.value.habitNotes)

    fun exportPriceAlertsJson(): String = serializePriceAlerts(_state.value.dcaPriceAlerts)

    fun remapHabitIds(idMap: Map<String, String>) {
        if (idMap.isEmpty()) return
        val current = _state.value
        val remappedSchedules = buildMap<String, HabitSchedulePref> {
            current.habitSchedules.forEach { (oldId, sched) ->
                put(idMap[oldId] ?: oldId, sched)
            }
        }
        val remappedNotes = buildMap<String, String> {
            current.habitNotes.forEach { (key, value) ->
                val matchedOldId = idMap.keys.firstOrNull { key.startsWith("${it}_") }
                if (matchedOldId != null) {
                    val datePart = key.removePrefix("${matchedOldId}_")
                    put("${idMap[matchedOldId]}_$datePart", value)
                } else {
                    put(key, value)
                }
            }
        }
        persistHabitSchedules(remappedSchedules)
        persistHabitNotes(remappedNotes)
        _state.value = current.copy(habitSchedules = remappedSchedules, habitNotes = remappedNotes)
    }

    fun applyFromCloud(
        waterReminder: WaterReminderConfig,
        routineReminder: RoutineReminderConfig,
        habitSchedulesJson: String,
        habitNotesJson: String,
        dcaCurrency: DcaDisplayCurrency,
        dcaPriceAlertsJson: String
    ) {
        val safeWater = waterReminder.copy(
            intervalHours = waterReminder.intervalHours.coerceIn(1, 6),
            startHour = waterReminder.startHour.coerceIn(5, 20),
            endHour = waterReminder.endHour.coerceIn(waterReminder.startHour.coerceIn(5, 20) + 2, 23)
        )
        val safeRoutine = routineReminder.copy(
            morningHour = routineReminder.morningHour.coerceIn(0, 23),
            morningMinute = routineReminder.morningMinute.coerceIn(0, 59),
            afternoonHour = routineReminder.afternoonHour.coerceIn(0, 23),
            afternoonMinute = routineReminder.afternoonMinute.coerceIn(0, 59)
        )
        val schedules = parseHabitSchedules(habitSchedulesJson)
        val notes = parseHabitNotes(habitNotesJson)
        val alerts = parsePriceAlerts(dcaPriceAlertsJson)

        prefs.edit()
            .putBoolean(KEY_WATER_ENABLED, safeWater.enabled)
            .putInt(KEY_WATER_INTERVAL, safeWater.intervalHours)
            .putInt(KEY_WATER_START, safeWater.startHour)
            .putInt(KEY_WATER_END, safeWater.endHour)
            .putBoolean(KEY_ROUTINE_ENABLED, safeRoutine.enabled)
            .putInt(KEY_ROUTINE_M_H, safeRoutine.morningHour)
            .putInt(KEY_ROUTINE_M_M, safeRoutine.morningMinute)
            .putInt(KEY_ROUTINE_A_H, safeRoutine.afternoonHour)
            .putInt(KEY_ROUTINE_A_M, safeRoutine.afternoonMinute)
            .putString(KEY_HABIT_SCHEDULES, serializeHabitSchedules(schedules))
            .putString(KEY_HABIT_NOTES, serializeHabitNotes(notes))
            .putString(KEY_DCA_CURRENCY, dcaCurrency.code)
            .putString(KEY_DCA_ALERTS, serializePriceAlerts(alerts))
            .apply()

        _state.value = _state.value.copy(
            waterReminder = safeWater,
            routineReminder = safeRoutine,
            habitSchedules = schedules,
            habitNotes = notes,
            dcaCurrency = dcaCurrency,
            dcaPriceAlerts = alerts
        )
    }

    private fun serializeHabitSchedules(map: Map<String, HabitSchedulePref>): String {
        val obj = JSONObject()
        map.forEach { (id, sp) ->
            val daysArr = JSONArray().apply { sp.daysOfWeek.sorted().forEach { put(it) } }
            obj.put(
                id,
                JSONObject()
                    .put("days", daysArr)
                    .put("rem", sp.reminderEnabled)
                    .put("h", sp.reminderHour)
                    .put("m", sp.reminderMinute)
            )
        }
        return obj.toString().take(30_000)
    }

    private fun serializeHabitNotes(map: Map<String, String>): String {
        val trimmed = map.entries.toList().takeLast(400).associate { it.key to it.value }
        return JSONObject(trimmed).toString().take(120_000)
    }

    private fun serializePriceAlerts(list: List<DcaPriceAlert>): String {
        val arr = JSONArray()
        list.take(50).forEach { a ->
            arr.put(
                JSONObject()
                    .put("id", a.id)
                    .put("symbol", a.symbol)
                    .put("target", a.targetPriceUsd)
                    .put("above", a.above)
                    .put("enabled", a.enabled)
                    .put("triggered", a.triggered)
            )
        }
        return arr.toString().take(30_000)
    }

    private fun parseHabitSchedules(raw: String?): Map<String, HabitSchedulePref> = runCatching {
        if (raw.isNullOrBlank()) return@runCatching emptyMap()
        val obj = JSONObject(raw)
        buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val item = obj.optJSONObject(id) ?: continue
                val arr = item.optJSONArray("days")
                val days = if (arr != null && arr.length() > 0) {
                    (0 until arr.length()).mapNotNull { arr.optInt(it, -1).takeIf { d -> d in 1..7 } }.toSet()
                } else HabitSchedulePref.ALL_WEEK_DAYS
                put(
                    id,
                    HabitSchedulePref(
                        daysOfWeek = days.ifEmpty { HabitSchedulePref.ALL_WEEK_DAYS },
                        reminderEnabled = item.optBoolean("rem", false),
                        reminderHour = item.optInt("h", 9).coerceIn(0, 23),
                        reminderMinute = item.optInt("m", 0).coerceIn(0, 59)
                    )
                )
            }
        }
    }.getOrDefault(emptyMap())

    private fun parseHabitNotes(raw: String?): Map<String, String> = runCatching {
        if (raw.isNullOrBlank()) return@runCatching emptyMap()
        val obj = JSONObject(raw)
        buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                put(k, obj.optString(k, ""))
            }
        }
    }.getOrDefault(emptyMap())

    private fun parsePriceAlerts(raw: String?): List<DcaPriceAlert> = runCatching {
        if (raw.isNullOrBlank()) return@runCatching emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val sym = obj.optString("symbol").trim().uppercase()
            val target = obj.optDouble("target", 0.0)
            if (sym.isEmpty() || target <= 0.0) null
            else DcaPriceAlert(
                id = obj.optString("id", UUID.randomUUID().toString()),
                symbol = sym,
                targetPriceUsd = target,
                above = obj.optBoolean("above", true),
                enabled = obj.optBoolean("enabled", true),
                triggered = obj.optBoolean("triggered", false)
            )
        }
    }.getOrDefault(emptyList())

    private fun persistHabitSchedules(map: Map<String, HabitSchedulePref>) {
        val obj = JSONObject()
        map.forEach { (id, sp) ->
            val daysArr = JSONArray().apply { sp.daysOfWeek.sorted().forEach { put(it) } }
            obj.put(
                id,
                JSONObject()
                    .put("days", daysArr)
                    .put("rem", sp.reminderEnabled)
                    .put("h", sp.reminderHour)
                    .put("m", sp.reminderMinute)
            )
        }
        prefs.edit().putString(KEY_HABIT_SCHEDULES, obj.toString()).apply()
    }

    private fun persistHabitNotes(map: Map<String, String>) {
        // Keep last 400 notes to bound local prefs size
        val trimmed = map.entries.toList().takeLast(400).associate { it.key to it.value }
        prefs.edit().putString(KEY_HABIT_NOTES, JSONObject(trimmed).toString()).apply()
    }

    private fun persistPriceAlerts(list: List<DcaPriceAlert>) {
        val arr = JSONArray()
        list.take(50).forEach { a ->
            arr.put(
                JSONObject()
                    .put("id", a.id)
                    .put("symbol", a.symbol)
                    .put("target", a.targetPriceUsd)
                    .put("above", a.above)
                    .put("enabled", a.enabled)
                    .put("triggered", a.triggered)
            )
        }
        prefs.edit().putString(KEY_DCA_ALERTS, arr.toString()).apply()
    }

    private fun loadState(): EcosystemPrefsState {
        val water = WaterReminderConfig(
            enabled = prefs.getBoolean(KEY_WATER_ENABLED, false),
            intervalHours = prefs.getInt(KEY_WATER_INTERVAL, 2).coerceIn(1, 6),
            startHour = prefs.getInt(KEY_WATER_START, 8).coerceIn(5, 20),
            endHour = prefs.getInt(KEY_WATER_END, 22).coerceIn(8, 23)
        )
        val routine = RoutineReminderConfig(
            enabled = prefs.getBoolean(KEY_ROUTINE_ENABLED, false),
            morningHour = prefs.getInt(KEY_ROUTINE_M_H, 7).coerceIn(0, 23),
            morningMinute = prefs.getInt(KEY_ROUTINE_M_M, 30).coerceIn(0, 59),
            afternoonHour = prefs.getInt(KEY_ROUTINE_A_H, 17).coerceIn(0, 23),
            afternoonMinute = prefs.getInt(KEY_ROUTINE_A_M, 30).coerceIn(0, 59)
        )
        val schedules = runCatching {
            val raw = prefs.getString(KEY_HABIT_SCHEDULES, null) ?: return@runCatching emptyMap()
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    val item = obj.optJSONObject(id) ?: continue
                    val arr = item.optJSONArray("days")
                    val days = if (arr != null && arr.length() > 0) {
                        (0 until arr.length()).mapNotNull { arr.optInt(it, -1).takeIf { d -> d in 1..7 } }.toSet()
                    } else HabitSchedulePref.ALL_WEEK_DAYS
                    put(
                        id,
                        HabitSchedulePref(
                            daysOfWeek = days.ifEmpty { HabitSchedulePref.ALL_WEEK_DAYS },
                            reminderEnabled = item.optBoolean("rem", false),
                            reminderHour = item.optInt("h", 9).coerceIn(0, 23),
                            reminderMinute = item.optInt("m", 0).coerceIn(0, 59)
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())

        val notes = runCatching {
            val raw = prefs.getString(KEY_HABIT_NOTES, null) ?: return@runCatching emptyMap()
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, obj.optString(k, ""))
                }
            }
        }.getOrDefault(emptyMap())

        val currency = DcaDisplayCurrency.fromCode(prefs.getString(KEY_DCA_CURRENCY, "USD"))
        val fxRates = runCatching {
            val raw = prefs.getString(KEY_FX_RATES, null) ?: return@runCatching mapOf("USD" to 1.0, "EUR" to 0.92, "MXN" to 18.0)
            val obj = JSONObject(raw)
            mapOf(
                "USD" to 1.0,
                "EUR" to (obj.optDouble("EUR", 0.92).takeIf { it > 0.1 } ?: 0.92),
                "MXN" to (obj.optDouble("MXN", 18.0).takeIf { it > 1.0 } ?: 18.0)
            )
        }.getOrDefault(mapOf("USD" to 1.0, "EUR" to 0.92, "MXN" to 18.0))

        val alerts = runCatching {
            val raw = prefs.getString(KEY_DCA_ALERTS, null) ?: return@runCatching emptyList()
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val sym = obj.optString("symbol").trim().uppercase()
                val target = obj.optDouble("target", 0.0)
                if (sym.isEmpty() || target <= 0.0) null
                else DcaPriceAlert(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    symbol = sym,
                    targetPriceUsd = target,
                    above = obj.optBoolean("above", true),
                    enabled = obj.optBoolean("enabled", true),
                    triggered = obj.optBoolean("triggered", false)
                )
            }
        }.getOrDefault(emptyList())

        return EcosystemPrefsState(
            waterReminder = water,
            routineReminder = routine,
            habitSchedules = schedules,
            habitNotes = notes,
            dcaCurrency = currency,
            fxRatesFromUsd = fxRates,
            fxLastUpdatedMillis = prefs.getLong(KEY_FX_TS, 0L),
            dcaPriceAlerts = alerts,
            bitgetAutoSyncMinutes = prefs.getInt(KEY_BITGET_AUTO_SYNC_MIN, 0)
        )
    }

    companion object {
        private const val PREFS_NAME = "fluid_ecosystem_prefs"
        private const val KEY_WATER_ENABLED = "water_rem_enabled"
        private const val KEY_WATER_INTERVAL = "water_rem_interval"
        private const val KEY_WATER_START = "water_rem_start"
        private const val KEY_WATER_END = "water_rem_end"
        private const val KEY_ROUTINE_ENABLED = "routine_rem_enabled"
        private const val KEY_ROUTINE_M_H = "routine_rem_mh"
        private const val KEY_ROUTINE_M_M = "routine_rem_mm"
        private const val KEY_ROUTINE_A_H = "routine_rem_ah"
        private const val KEY_ROUTINE_A_M = "routine_rem_am"
        private const val KEY_HABIT_SCHEDULES = "habit_schedules_json"
        private const val KEY_HABIT_NOTES = "habit_notes_json"
        private const val KEY_DCA_CURRENCY = "dca_display_currency"
        private const val KEY_FX_RATES = "dca_fx_rates_json"
        private const val KEY_FX_TS = "dca_fx_rates_ts"
        private const val KEY_DCA_ALERTS = "dca_price_alerts_json"
        private const val KEY_BITGET_AUTO_SYNC_MIN = "bitget_auto_sync_min"
        private const val FX_TTL_MS = 6L * 3_600_000L
    }
}
