package com.example.data.repository

import android.content.Context
import com.example.data.model.DcaGoal
import com.example.data.model.DcaHolding
import com.example.data.model.DcaTransaction
import com.example.data.model.EcosystemCloudSettings
import com.example.data.model.FitFast
import com.example.data.model.FitRoutineLog
import com.example.data.model.FitSmokeConfig
import com.example.data.model.FitSmokeDay
import com.example.data.model.FitWaterEntry
import com.example.data.model.FitWaterLog
import com.example.data.model.FitWorkout
import com.example.data.model.HabitItem
import com.example.data.model.HabitLog
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Local SharedPreferences store for unauthenticated guest sessions, mirroring
 * EcosystemRepository so Fit, Hábitos, and DCA work immediately before Google Sign-In.
 * Automatically migrated to Firestore once the user signs in with Google.
 */
class EcosystemGuestStore(context: Context) : EcosystemDataSource {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _routineLogs = MutableStateFlow(loadRoutineLogs())
    private val _workouts = MutableStateFlow(loadWorkouts())
    private val _fasts = MutableStateFlow(loadFasts())
    private val _water = MutableStateFlow(loadWater())
    private val _waterEntries = MutableStateFlow(loadWaterEntries())
    private val _smokeConfig = MutableStateFlow(loadSmokeConfig())
    private val _smokeDays = MutableStateFlow(loadSmokeDays())
    private val _habits = MutableStateFlow(loadHabits())
    private val _habitLogs = MutableStateFlow(loadHabitLogs())
    private val _holdings = MutableStateFlow(loadHoldings())
    private val _transactions = MutableStateFlow(loadTransactions())
    private val _goals = MutableStateFlow(loadGoals())
    private val _settings = MutableStateFlow<EcosystemCloudSettings?>(null)

    override fun observeRoutineLogs(userId: String): Flow<List<FitRoutineLog>> = _routineLogs.asStateFlow()
    override fun observeWorkouts(userId: String): Flow<List<FitWorkout>> = _workouts.asStateFlow()
    override fun observeFasts(userId: String): Flow<List<FitFast>> = _fasts.asStateFlow()
    override fun observeWaterLogs(userId: String): Flow<List<FitWaterLog>> = _water.asStateFlow()
    override fun observeWaterEntries(userId: String): Flow<List<FitWaterEntry>> = _waterEntries.asStateFlow()
    override fun observeSmokeConfig(userId: String): Flow<FitSmokeConfig?> = _smokeConfig.asStateFlow()
    override fun observeSmokeDays(userId: String): Flow<List<FitSmokeDay>> = _smokeDays.asStateFlow()
    override fun observeHabits(userId: String): Flow<List<HabitItem>> = _habits.asStateFlow()
    override fun observeHabitLogs(userId: String): Flow<List<HabitLog>> = _habitLogs.asStateFlow()
    override fun observeDcaHoldings(userId: String): Flow<List<DcaHolding>> = _holdings.asStateFlow()
    override fun observeDcaTransactions(userId: String): Flow<List<DcaTransaction>> = _transactions.asStateFlow()
    override fun observeDcaGoals(userId: String): Flow<List<DcaGoal>> = _goals.asStateFlow()
    override fun observeEcosystemSettings(userId: String): Flow<EcosystemCloudSettings?> = _settings.asStateFlow()

    override suspend fun saveEcosystemSettings(userId: String, settings: EcosystemCloudSettings): Result<Unit> {
        _settings.value = settings
        return Result.success(Unit)
    }

    override suspend fun setRoutineSessionDone(
        userId: String,
        dateKey: String,
        routineId: String,
        morningDone: Boolean,
        afternoonDone: Boolean
    ): Result<Unit> {
        val existing = _routineLogs.value.firstOrNull { it.dateKey == dateKey }
        val item = FitRoutineLog(dateKey, userId, dateKey, routineId, morningDone, afternoonDone, existing?.createdAt ?: Timestamp.now(), Timestamp.now())
        val updated = _routineLogs.value.filterNot { it.dateKey == dateKey } + item
        _routineLogs.value = updated
        saveRoutineLogs(updated)
        return Result.success(Unit)
    }

    override suspend fun addWorkout(userId: String, name: String, muscleGroup: String, durationMinutes: Long, calories: Long, dateKey: String): Result<String> {
        val id = newId()
        val item = FitWorkout(id, userId, name.trim().take(80), muscleGroup.trim().take(40), durationMinutes, calories, dateKey, false, "", Timestamp.now(), Timestamp.now())
        val updated = _workouts.value + item
        _workouts.value = updated
        saveWorkouts(updated)
        return Result.success(id)
    }

    override suspend fun toggleWorkoutCompleted(userId: String, workoutId: String, completed: Boolean): Result<Unit> {
        val updated = _workouts.value.map { if (it.id == workoutId) it.copy(completed = completed, updatedAt = Timestamp.now()) else it }
        _workouts.value = updated
        saveWorkouts(updated)
        return Result.success(Unit)
    }

    override suspend fun deleteWorkout(userId: String, workoutId: String): Result<Unit> {
        val updated = _workouts.value.filterNot { it.id == workoutId }
        _workouts.value = updated
        saveWorkouts(updated)
        return Result.success(Unit)
    }

    override suspend fun startFast(userId: String, targetHours: Long, startMillis: Long, dateKey: String): Result<String> {
        val id = newId()
        val item = FitFast(id, userId, startMillis, 0L, targetHours, true, dateKey, Timestamp.now(), Timestamp.now())
        val updated = _fasts.value + item
        _fasts.value = updated
        saveFasts(updated)
        return Result.success(id)
    }

    override suspend fun updateFast(userId: String, fastId: String, startMillis: Long, endMillis: Long, targetHours: Long, active: Boolean, dateKey: String): Result<Unit> {
        val updated = _fasts.value.map {
            if (it.id == fastId) it.copy(startMillis = startMillis, endMillis = endMillis, targetHours = targetHours, active = active, dateKey = dateKey, updatedAt = Timestamp.now()) else it
        }
        _fasts.value = updated
        saveFasts(updated)
        return Result.success(Unit)
    }

    override suspend fun finishFast(userId: String, fastId: String, endMillis: Long): Result<Unit> {
        val updated = _fasts.value.map { if (it.id == fastId) it.copy(active = false, endMillis = endMillis, updatedAt = Timestamp.now()) else it }
        _fasts.value = updated
        saveFasts(updated)
        return Result.success(Unit)
    }

    override suspend fun deleteFast(userId: String, fastId: String): Result<Unit> {
        val updated = _fasts.value.filterNot { it.id == fastId }
        _fasts.value = updated
        saveFasts(updated)
        return Result.success(Unit)
    }

    override suspend fun setWaterLog(userId: String, dateKey: String, mlConsumed: Long, goalMl: Long): Result<Unit> {
        val existing = _water.value.firstOrNull { it.dateKey == dateKey }
        val entry = FitWaterLog(dateKey, userId, dateKey, mlConsumed.coerceIn(0L, 15000L), goalMl.coerceIn(500L, 10000L), existing?.createdAt ?: Timestamp.now(), Timestamp.now())
        val updated = _water.value.filterNot { it.dateKey == dateKey } + entry
        _water.value = updated
        saveWater(updated)
        return Result.success(Unit)
    }

    override suspend fun addWaterEntry(userId: String, dateKey: String, ml: Long, timeMillis: Long): Result<String> {
        val id = newId()
        val item = FitWaterEntry(id, userId, dateKey, ml.coerceIn(10L, 5000L), timeMillis, Timestamp.now(), Timestamp.now())
        val updated = _waterEntries.value + item
        _waterEntries.value = updated
        saveWaterEntries(updated)
        return Result.success(id)
    }

    override suspend fun updateWaterEntry(userId: String, entryId: String, ml: Long, timeMillis: Long): Result<Unit> {
        val updated = _waterEntries.value.map {
            if (it.id == entryId) it.copy(ml = ml.coerceIn(10L, 5000L), timeMillis = timeMillis, updatedAt = Timestamp.now()) else it
        }
        _waterEntries.value = updated
        saveWaterEntries(updated)
        return Result.success(Unit)
    }

    override suspend fun deleteWaterEntry(userId: String, entryId: String): Result<Unit> {
        val updated = _waterEntries.value.filterNot { it.id == entryId }
        _waterEntries.value = updated
        saveWaterEntries(updated)
        return Result.success(Unit)
    }

    override suspend fun saveSmokeConfig(userId: String, quitMillis: Long, cigsPerDay: Long, packPrice: Double, cigsPerPack: Long): Result<Unit> {
        val cfg = FitSmokeConfig("profile", userId, quitMillis, cigsPerDay, packPrice, cigsPerPack, _smokeConfig.value?.createdAt ?: Timestamp.now(), Timestamp.now())
        _smokeConfig.value = cfg
        saveSmokeCfg(cfg)
        return Result.success(Unit)
    }

    override suspend fun setSmokeDayStatus(userId: String, dateKey: String, status: String): Result<Unit> {
        val clean = if (status.equals("SMOKED", true)) "SMOKED" else "CLEAN"
        val existing = _smokeDays.value.firstOrNull { it.dateKey == dateKey }
        val item = FitSmokeDay(dateKey, userId, dateKey, clean, existing?.createdAt ?: Timestamp.now(), Timestamp.now())
        val updated = _smokeDays.value.filterNot { it.dateKey == dateKey } + item
        _smokeDays.value = updated
        saveSmokeDaysList(updated)
        return Result.success(Unit)
    }

    override suspend fun addHabit(userId: String, name: String, colorIndex: Int, iconKey: String, targetPerWeek: Int, timeOfDay: String): Result<String> {
        val id = newId()
        val item = HabitItem(id, userId, name.trim().take(60), colorIndex.toLong(), iconKey, targetPerWeek.toLong(), timeOfDay.uppercase(), false, Timestamp.now(), Timestamp.now())
        val updated = _habits.value + item
        _habits.value = updated
        saveHabits(updated)
        return Result.success(id)
    }

    override suspend fun updateHabit(userId: String, habitId: String, name: String, colorIndex: Int, targetPerWeek: Int, timeOfDay: String, archived: Boolean): Result<Unit> {
        val updated = _habits.value.map {
            if (it.id == habitId) it.copy(name = name.trim().take(60), colorIndex = colorIndex.toLong(), targetPerWeek = targetPerWeek.toLong(), timeOfDay = timeOfDay.uppercase(), archived = archived, updatedAt = Timestamp.now()) else it
        }
        _habits.value = updated
        saveHabits(updated)
        return Result.success(Unit)
    }

    override suspend fun deleteHabit(userId: String, habitId: String): Result<Unit> {
        val updated = _habits.value.filterNot { it.id == habitId }
        val updatedLogs = _habitLogs.value.filterNot { it.habitId == habitId }
        _habits.value = updated
        _habitLogs.value = updatedLogs
        saveHabits(updated)
        saveHabitLogs(updatedLogs)
        return Result.success(Unit)
    }

    override suspend fun toggleHabitLog(userId: String, habitId: String, dateKey: String, completed: Boolean): Result<Unit> {
        val logId = "${habitId}_${dateKey}"
        val existing = _habitLogs.value.firstOrNull { it.id == logId }
        val entry = HabitLog(logId, userId, habitId, dateKey, completed, existing?.createdAt ?: Timestamp.now(), Timestamp.now())
        val updated = _habitLogs.value.filterNot { it.id == logId } + entry
        _habitLogs.value = updated
        saveHabitLogs(updated)
        return Result.success(Unit)
    }

    override suspend fun saveDcaHolding(userId: String, existingId: String?, symbol: String, name: String, coingeckoId: String, quantity: Double, avgBuyPriceUsd: Double, colorHex: String, isSampleData: Boolean): Result<String> {
        val id = existingId?.takeIf { it.isNotBlank() } ?: newId()
        val item = DcaHolding(id, userId, symbol.uppercase(), name, coingeckoId.lowercase(), quantity, avgBuyPriceUsd, colorHex, isSampleData, Timestamp.now(), Timestamp.now())
        val updated = _holdings.value.filterNot { it.id == id } + item
        _holdings.value = updated
        saveHoldings(updated)
        return Result.success(id)
    }

    override suspend fun deleteDcaHolding(userId: String, holdingId: String): Result<Unit> {
        val updated = _holdings.value.filterNot { it.id == holdingId }
        _holdings.value = updated
        saveHoldings(updated)
        return Result.success(Unit)
    }

    override suspend fun saveDcaTransaction(userId: String, existingId: String?, symbol: String, name: String, coingeckoId: String, exchange: String, quantity: Double, priceUsd: Double, feeUsd: Double, timestampMillis: Long, isSampleData: Boolean): Result<String> {
        val id = existingId?.takeIf { it.isNotBlank() } ?: newId()
        val item = DcaTransaction(id, userId, symbol.uppercase(), name, coingeckoId.lowercase(), exchange, quantity, priceUsd, feeUsd, timestampMillis, isSampleData, Timestamp.now(), Timestamp.now())
        val updated = _transactions.value.filterNot { it.id == id } + item
        _transactions.value = updated
        saveTransactions(updated)
        return Result.success(id)
    }

    override suspend fun deleteDcaTransaction(userId: String, txId: String): Result<Unit> {
        val updated = _transactions.value.filterNot { it.id == txId }
        _transactions.value = updated
        saveTransactions(updated)
        return Result.success(Unit)
    }

    override suspend fun saveDcaGoal(userId: String, existingId: String?, title: String, period: String, targetUsd: Double, currentUsd: Double, achieved: Boolean, isSampleData: Boolean): Result<String> {
        val id = existingId?.takeIf { it.isNotBlank() } ?: newId()
        val item = DcaGoal(id, userId, title, period, targetUsd, currentUsd, achieved, isSampleData, Timestamp.now(), Timestamp.now())
        val updated = _goals.value.filterNot { it.id == id } + item
        _goals.value = updated
        saveGoals(updated)
        return Result.success(id)
    }

    override suspend fun deleteDcaGoal(userId: String, goalId: String): Result<Unit> {
        val updated = _goals.value.filterNot { it.id == goalId }
        _goals.value = updated
        saveGoals(updated)
        return Result.success(Unit)
    }

    override suspend fun clearAllSampleDcaData(userId: String, holdings: List<DcaHolding>, transactions: List<DcaTransaction>, goals: List<DcaGoal>): Result<Unit> {
        val newHoldings = _holdings.value.filterNot { it.isSampleData }
        val newTx = _transactions.value.filterNot { it.isSampleData }
        val newGoals = _goals.value.filterNot { it.isSampleData }
        _holdings.value = newHoldings
        _transactions.value = newTx
        _goals.value = newGoals
        saveHoldings(newHoldings)
        saveTransactions(newTx)
        saveGoals(newGoals)
        return Result.success(Unit)
    }

    suspend fun migrateToCloudAndClear(cloudRepo: EcosystemRepository, userId: String): Map<String, String> {
        val rs = _routineLogs.value
        val ws = _workouts.value
        val fs = _fasts.value
        val wls = _water.value
        val wes = _waterEntries.value
        val sc = _smokeConfig.value
        val sds = _smokeDays.value
        val hs = _habits.value
        val hls = _habitLogs.value
        val ds = _holdings.value.filterNot { it.isSampleData }
        val txs = _transactions.value.filterNot { it.isSampleData }
        val gs = _goals.value.filterNot { it.isSampleData }
        if (rs.isEmpty() && ws.isEmpty() && fs.isEmpty() && wls.isEmpty() && wes.isEmpty() &&
            sc == null && sds.isEmpty() && hs.isEmpty() && hls.isEmpty() &&
            ds.isEmpty() && txs.isEmpty() && gs.isEmpty()
        ) {
            return emptyMap()
        }

        var hadError = false
        rs.forEach { r ->
            if (cloudRepo.setRoutineSessionDone(userId, r.dateKey, r.routineId, r.morningDone, r.afternoonDone).isFailure) hadError = true
        }
        ws.forEach { w ->
            val res = cloudRepo.addWorkout(userId, w.name, w.muscleGroup, w.durationMinutes, w.calories, w.dateKey)
            if (res.isFailure) hadError = true
            res.getOrNull()?.let { id -> if (w.completed) cloudRepo.toggleWorkoutCompleted(userId, id, true) }
        }
        fs.forEach { f ->
            val res = cloudRepo.startFast(userId, f.targetHours, f.startMillis, f.dateKey)
            if (res.isFailure) hadError = true
            res.getOrNull()?.let { id -> if (!f.active && f.endMillis > 0L) cloudRepo.finishFast(userId, id, f.endMillis) }
        }
        wls.forEach { wl ->
            if (cloudRepo.setWaterLog(userId, wl.dateKey, wl.mlConsumed, wl.goalMl).isFailure) hadError = true
        }
        wes.forEach { we ->
            if (cloudRepo.addWaterEntry(userId, we.dateKey, we.ml, we.timeMillis).isFailure) hadError = true
        }
        sc?.let {
            if (cloudRepo.saveSmokeConfig(userId, it.quitMillis, it.cigsPerDay, it.packPrice, it.cigsPerPack).isFailure) hadError = true
        }
        sds.forEach { sd ->
            if (cloudRepo.setSmokeDayStatus(userId, sd.dateKey, sd.status).isFailure) hadError = true
        }
        val habitIdMap = mutableMapOf<String, String>()
        hs.forEach { h ->
            val res = cloudRepo.addHabit(userId, h.name, h.colorIndex.toInt(), h.iconKey, h.targetPerWeek.toInt(), h.timeOfDay)
            if (res.isFailure) hadError = true
            res.getOrNull()?.let { newId ->
                habitIdMap[h.id] = newId
                if (h.archived) cloudRepo.updateHabit(userId, newId, h.name, h.colorIndex.toInt(), h.targetPerWeek.toInt(), h.timeOfDay, true)
            }
        }
        hls.forEach { l ->
            val mappedId = habitIdMap[l.habitId] ?: return@forEach
            if (cloudRepo.toggleHabitLog(userId, mappedId, l.dateKey, l.completed).isFailure) hadError = true
        }
        ds.forEach { h ->
            if (cloudRepo.saveDcaHolding(userId, null, h.symbol, h.name, h.coingeckoId, h.quantity, h.avgBuyPriceUsd, h.colorHex, false).isFailure) hadError = true
        }
        txs.forEach { t ->
            if (cloudRepo.saveDcaTransaction(userId, null, t.symbol, t.name, t.coingeckoId, t.exchange, t.quantity, t.priceUsd, t.feeUsd, t.timestampMillis, false).isFailure) hadError = true
        }
        gs.forEach { g ->
            if (cloudRepo.saveDcaGoal(userId, null, g.title, g.period, g.targetUsd, g.currentUsd, g.achieved, false).isFailure) hadError = true
        }

        if (!hadError) {
            prefs.edit().clear().apply()
            _routineLogs.value = emptyList()
            _workouts.value = emptyList()
            _fasts.value = emptyList()
            _water.value = emptyList()
            _waterEntries.value = emptyList()
            _smokeConfig.value = null
            _smokeDays.value = emptyList()
            _habits.value = emptyList()
            _habitLogs.value = emptyList()
            _holdings.value = emptyList()
            _transactions.value = emptyList()
            _goals.value = emptyList()
        }
        return habitIdMap
    }

    private fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(20)

    // ==================== JSON SERIALIZATION ====================

    private fun saveRoutineLogs(list: List<FitRoutineLog>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply {
                put("dateKey", r.dateKey); put("routineId", r.routineId)
                put("morningDone", r.morningDone); put("afternoonDone", r.afternoonDone)
            })
        }
        prefs.edit().putString("routine_logs", arr.toString()).apply()
    }

    private fun loadRoutineLogs(): List<FitRoutineLog> = runCatching {
        val arr = JSONArray(prefs.getString("routine_logs", "[]"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val dk = o.optString("dateKey")
            FitRoutineLog(dk, "local_guest", dk, o.optString("routineId", "routine_a"), o.optBoolean("morningDone"), o.optBoolean("afternoonDone"))
        }
    }.getOrDefault(emptyList())

    private fun saveWorkouts(list: List<FitWorkout>) {
        val arr = JSONArray()
        list.forEach { w ->
            arr.put(JSONObject().apply {
                put("id", w.id); put("name", w.name); put("muscleGroup", w.muscleGroup)
                put("durationMinutes", w.durationMinutes); put("calories", w.calories)
                put("dateKey", w.dateKey); put("completed", w.completed)
            })
        }
        prefs.edit().putString("workouts", arr.toString()).apply()
    }

    private fun loadWorkouts(): List<FitWorkout> = runCatching {
        val arr = JSONArray(prefs.getString("workouts", "[]"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            FitWorkout(o.getString("id"), "local_guest", o.getString("name"), o.optString("muscleGroup", "Full Body"), o.optLong("durationMinutes", 30), o.optLong("calories", 200), o.optString("dateKey"), o.optBoolean("completed"))
        }
    }.getOrDefault(emptyList())

    private fun saveFasts(list: List<FitFast>) {
        val arr = JSONArray()
        list.forEach { f ->
            arr.put(JSONObject().apply {
                put("id", f.id); put("startMillis", f.startMillis); put("endMillis", f.endMillis)
                put("targetHours", f.targetHours); put("active", f.active); put("dateKey", f.dateKey)
            })
        }
        prefs.edit().putString("fasts", arr.toString()).apply()
    }

    private fun loadFasts(): List<FitFast> = runCatching {
        val arr = JSONArray(prefs.getString("fasts", "[]"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            FitFast(o.getString("id"), "local_guest", o.optLong("startMillis"), o.optLong("endMillis"), o.optLong("targetHours", 16), o.optBoolean("active"), o.optString("dateKey"))
        }
    }.getOrDefault(emptyList())

    private fun saveWater(list: List<FitWaterLog>) {
        val arr = JSONArray()
        list.forEach { w ->
            arr.put(JSONObject().apply { put("dateKey", w.dateKey); put("mlConsumed", w.mlConsumed); put("goalMl", w.goalMl) })
        }
        prefs.edit().putString("water", arr.toString()).apply()
    }

    private fun loadWater(): List<FitWaterLog> = runCatching {
        val arr = JSONArray(prefs.getString("water", "[]"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val dk = o.optString("dateKey")
            FitWaterLog(dk, "local_guest", dk, o.optLong("mlConsumed"), o.optLong("goalMl", 2500))
        }
    }.getOrDefault(emptyList())

    private fun saveWaterEntries(list: List<FitWaterEntry>) {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(JSONObject().apply { put("id", e.id); put("dateKey", e.dateKey); put("ml", e.ml); put("timeMillis", e.timeMillis) })
        }
        prefs.edit().putString("water_entries", arr.toString()).apply()
    }

    private fun loadWaterEntries(): List<FitWaterEntry> = runCatching {
        val arr = JSONArray(prefs.getString("water_entries", "[]"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            FitWaterEntry(o.getString("id"), "local_guest", o.optString("dateKey"), o.optLong("ml", 250), o.optLong("timeMillis"))
        }
    }.getOrDefault(emptyList())

    private fun saveSmokeCfg(cfg: FitSmokeConfig) {
        val o = JSONObject().apply {
            put("quitMillis", cfg.quitMillis); put("cigsPerDay", cfg.cigsPerDay)
            put("packPrice", cfg.packPrice); put("cigsPerPack", cfg.cigsPerPack)
        }
        prefs.edit().putString("smoke_config", o.toString()).apply()
    }

    private fun loadSmokeConfig(): FitSmokeConfig? = runCatching {
        val raw = prefs.getString("smoke_config", null) ?: return null
        val o = JSONObject(raw)
        FitSmokeConfig("profile", "local_guest", o.optLong("quitMillis"), o.optLong("cigsPerDay", 10), o.optDouble("packPrice", 5.0), o.optLong("cigsPerPack", 20))
    }.getOrNull()

    private fun saveSmokeDaysList(list: List<FitSmokeDay>) {
        val arr = JSONArray()
        list.forEach { d -> arr.put(JSONObject().apply { put("dateKey", d.dateKey); put("status", d.status) }) }
        prefs.edit().putString("smoke_days", arr.toString()).apply()
    }

    private fun loadSmokeDays(): List<FitSmokeDay> = runCatching {
        val arr = JSONArray(prefs.getString("smoke_days", "[]"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val dk = o.optString("dateKey")
            FitSmokeDay(dk, "local_guest", dk, o.optString("status", "CLEAN"))
        }
    }.getOrDefault(emptyList())

    private fun saveHabits(list: List<HabitItem>) {
        val arr = JSONArray()
        list.forEach { h ->
            arr.put(JSONObject().apply {
                put("id", h.id); put("name", h.name); put("colorIndex", h.colorIndex)
                put("iconKey", h.iconKey); put("targetPerWeek", h.targetPerWeek)
                put("timeOfDay", h.timeOfDay); put("archived", h.archived)
            })
        }
        prefs.edit().putString("habits", arr.toString()).apply()
    }

    private fun loadHabits(): List<HabitItem> = runCatching {
        val arr = JSONArray(prefs.getString("habits", "[]"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            HabitItem(o.getString("id"), "local_guest", o.getString("name"), o.optLong("colorIndex"), o.optString("iconKey", "check"), o.optLong("targetPerWeek", 7), o.optString("timeOfDay", "ANY"), o.optBoolean("archived"))
        }
    }.getOrDefault(emptyList())

    private fun saveHabitLogs(list: List<HabitLog>) {
        val arr = JSONArray()
        list.forEach { l -> arr.put(JSONObject().apply { put("id", l.id); put("habitId", l.habitId); put("dateKey", l.dateKey); put("completed", l.completed) }) }
        prefs.edit().putString("habit_logs", arr.toString()).apply()
    }

    private fun loadHabitLogs(): List<HabitLog> = runCatching {
        val arr = JSONArray(prefs.getString("habit_logs", "[]"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            HabitLog(o.getString("id"), "local_guest", o.getString("habitId"), o.getString("dateKey"), o.optBoolean("completed"))
        }
    }.getOrDefault(emptyList())

    private fun saveHoldings(list: List<DcaHolding>) {
        val arr = JSONArray()
        list.forEach { h ->
            arr.put(JSONObject().apply {
                put("id", h.id); put("symbol", h.symbol); put("name", h.name)
                put("coingeckoId", h.coingeckoId); put("quantity", h.quantity)
                put("avgBuyPriceUsd", h.avgBuyPriceUsd); put("colorHex", h.colorHex); put("isSampleData", h.isSampleData)
            })
        }
        prefs.edit().putString("dca_holdings", arr.toString()).apply()
    }

    private fun loadHoldings(): List<DcaHolding> = runCatching {
        val arr = JSONArray(prefs.getString("dca_holdings", "[]"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            DcaHolding(o.getString("id"), "local_guest", o.optString("symbol", "BTC"), o.optString("name", "Bitcoin"), o.optString("coingeckoId", "bitcoin"), o.optDouble("quantity", 0.0), o.optDouble("avgBuyPriceUsd", 0.0), o.optString("colorHex", "#F7931A"), o.optBoolean("isSampleData"))
        }
    }.getOrDefault(emptyList())

    private fun saveTransactions(list: List<DcaTransaction>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id); put("symbol", t.symbol); put("name", t.name); put("coingeckoId", t.coingeckoId)
                put("exchange", t.exchange); put("quantity", t.quantity); put("priceUsd", t.priceUsd)
                put("feeUsd", t.feeUsd); put("timestampMillis", t.timestampMillis); put("isSampleData", t.isSampleData)
            })
        }
        prefs.edit().putString("dca_transactions", arr.toString()).apply()
    }

    private fun loadTransactions(): List<DcaTransaction> = runCatching {
        val arr = JSONArray(prefs.getString("dca_transactions", "[]"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            DcaTransaction(o.getString("id"), "local_guest", o.optString("symbol", "BTC"), o.optString("name", "Bitcoin"), o.optString("coingeckoId", "bitcoin"), o.optString("exchange", "Bitget"), o.optDouble("quantity", 0.0), o.optDouble("priceUsd", 0.0), o.optDouble("feeUsd", 0.0), o.optLong("timestampMillis"), o.optBoolean("isSampleData"))
        }
    }.getOrDefault(emptyList())

    private fun saveGoals(list: List<DcaGoal>) {
        val arr = JSONArray()
        list.forEach { g ->
            arr.put(JSONObject().apply {
                put("id", g.id); put("title", g.title); put("period", g.period)
                put("targetUsd", g.targetUsd); put("currentUsd", g.currentUsd); put("achieved", g.achieved); put("isSampleData", g.isSampleData)
            })
        }
        prefs.edit().putString("dca_goals", arr.toString()).apply()
    }

    private fun loadGoals(): List<DcaGoal> = runCatching {
        val arr = JSONArray(prefs.getString("dca_goals", "[]"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            DcaGoal(o.getString("id"), "local_guest", o.optString("title"), o.optString("period", "WEEKLY"), o.optDouble("targetUsd", 0.0), o.optDouble("currentUsd", 0.0), o.optBoolean("achieved"), o.optBoolean("isSampleData"))
        }
    }.getOrDefault(emptyList())

    companion object {
        private const val PREFS_NAME = "ecosystem_guest_store"
    }
}
