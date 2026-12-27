package com.example.data.repository

import android.content.Context
import com.example.data.model.DcaGoal
import com.example.data.model.DcaHolding
import com.example.data.model.FitFast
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

    private val _workouts = MutableStateFlow(loadWorkouts())
    private val _fasts = MutableStateFlow(loadFasts())
    private val _water = MutableStateFlow(loadWater())
    private val _habits = MutableStateFlow(loadHabits())
    private val _habitLogs = MutableStateFlow(loadHabitLogs())
    private val _holdings = MutableStateFlow(loadHoldings())
    private val _goals = MutableStateFlow(loadGoals())

    override fun observeWorkouts(userId: String): Flow<List<FitWorkout>> = _workouts.asStateFlow()
    override fun observeFasts(userId: String): Flow<List<FitFast>> = _fasts.asStateFlow()
    override fun observeWaterLogs(userId: String): Flow<List<FitWaterLog>> = _water.asStateFlow()
    override fun observeHabits(userId: String): Flow<List<HabitItem>> = _habits.asStateFlow()
    override fun observeHabitLogs(userId: String): Flow<List<HabitLog>> = _habitLogs.asStateFlow()
    override fun observeDcaHoldings(userId: String): Flow<List<DcaHolding>> = _holdings.asStateFlow()
    override fun observeDcaGoals(userId: String): Flow<List<DcaGoal>> = _goals.asStateFlow()

    override suspend fun addWorkout(
        userId: String,
        name: String,
        muscleGroup: String,
        durationMinutes: Long,
        calories: Long,
        dateKey: String
    ): Result<String> {
        val id = UUID.randomUUID().toString().replace("-", "").take(20)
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
        val id = UUID.randomUUID().toString().replace("-", "").take(20)
        val item = FitFast(id, userId, startMillis, 0L, targetHours, true, dateKey, Timestamp.now(), Timestamp.now())
        val updated = _fasts.value + item
        _fasts.value = updated
        saveFasts(updated)
        return Result.success(id)
    }

    override suspend fun finishFast(userId: String, fastId: String, endMillis: Long): Result<Unit> {
        val updated = _fasts.value.map { if (it.id == fastId) it.copy(active = false, endMillis = endMillis, updatedAt = Timestamp.now()) else it }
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

    override suspend fun addHabit(userId: String, name: String, colorIndex: Int, iconKey: String, targetPerWeek: Int): Result<String> {
        val id = UUID.randomUUID().toString().replace("-", "").take(20)
        val item = HabitItem(id, userId, name.trim().take(60), colorIndex.toLong(), iconKey, targetPerWeek.toLong(), false, Timestamp.now(), Timestamp.now())
        val updated = _habits.value + item
        _habits.value = updated
        saveHabits(updated)
        return Result.success(id)
    }

    override suspend fun deleteHabit(userId: String, habitId: String): Result<Unit> {
        val updated = _habits.value.filterNot { it.id == habitId }
        _habits.value = updated
        saveHabits(updated)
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

    override suspend fun saveDcaHolding(
        userId: String,
        existingId: String?,
        symbol: String,
        name: String,
        coingeckoId: String,
        quantity: Double,
        avgBuyPriceUsd: Double,
        colorHex: String,
        isSampleData: Boolean
    ): Result<String> {
        val id = existingId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString().replace("-", "").take(20)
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

    override suspend fun saveDcaGoal(
        userId: String,
        existingId: String?,
        title: String,
        period: String,
        targetUsd: Double,
        currentUsd: Double,
        achieved: Boolean,
        isSampleData: Boolean
    ): Result<String> {
        val id = existingId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString().replace("-", "").take(20)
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

    override suspend fun clearAllSampleDcaData(userId: String, holdings: List<DcaHolding>, goals: List<DcaGoal>): Result<Unit> {
        val newHoldings = _holdings.value.filterNot { it.isSampleData }
        val newGoals = _goals.value.filterNot { it.isSampleData }
        _holdings.value = newHoldings
        _goals.value = newGoals
        saveHoldings(newHoldings)
        saveGoals(newGoals)
        return Result.success(Unit)
    }

    suspend fun migrateToCloudAndClear(cloudRepo: EcosystemRepository, userId: String) {
        val ws = _workouts.value
        val fs = _fasts.value
        val wls = _water.value
        val hs = _habits.value
        val hls = _habitLogs.value
        val ds = _holdings.value.filterNot { it.isSampleData }
        val gs = _goals.value.filterNot { it.isSampleData }
        if (ws.isEmpty() && fs.isEmpty() && wls.isEmpty() && hs.isEmpty() && ds.isEmpty() && gs.isEmpty()) return

        ws.forEach { w ->
            val created = cloudRepo.addWorkout(userId, w.name, w.muscleGroup, w.durationMinutes, w.calories, w.dateKey)
            created.getOrNull()?.let { id ->
                if (w.completed) cloudRepo.toggleWorkoutCompleted(userId, id, true)
            }
        }
        fs.forEach { f ->
            val created = cloudRepo.startFast(userId, f.targetHours, f.startMillis, f.dateKey)
            created.getOrNull()?.let { id ->
                if (!f.active && f.endMillis > 0L) cloudRepo.finishFast(userId, id, f.endMillis)
            }
        }
        wls.forEach { wl -> cloudRepo.setWaterLog(userId, wl.dateKey, wl.mlConsumed, wl.goalMl) }
        val habitIdMap = mutableMapOf<String, String>()
        hs.forEach { h ->
            cloudRepo.addHabit(userId, h.name, h.colorIndex.toInt(), h.iconKey, h.targetPerWeek.toInt())
                .getOrNull()?.let { newId -> habitIdMap[h.id] = newId }
        }
        hls.forEach { l ->
            val mappedId = habitIdMap[l.habitId] ?: return@forEach
            cloudRepo.toggleHabitLog(userId, mappedId, l.dateKey, l.completed)
        }
        ds.forEach { h ->
            cloudRepo.saveDcaHolding(userId, null, h.symbol, h.name, h.coingeckoId, h.quantity, h.avgBuyPriceUsd, h.colorHex, false)
        }
        gs.forEach { g ->
            cloudRepo.saveDcaGoal(userId, null, g.title, g.period, g.targetUsd, g.currentUsd, g.achieved, false)
        }
        prefs.edit().clear().apply()
        _workouts.value = emptyList()
        _fasts.value = emptyList()
        _water.value = emptyList()
        _habits.value = emptyList()
        _habitLogs.value = emptyList()
        _holdings.value = emptyList()
        _goals.value = emptyList()
    }

    // ==================== JSON SERIALIZATION ====================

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
            arr.put(JSONObject().apply {
                put("dateKey", w.dateKey); put("mlConsumed", w.mlConsumed); put("goalMl", w.goalMl)
            })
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

    private fun saveHabits(list: List<HabitItem>) {
        val arr = JSONArray()
        list.forEach { h ->
            arr.put(JSONObject().apply {
                put("id", h.id); put("name", h.name); put("colorIndex", h.colorIndex)
                put("iconKey", h.iconKey); put("targetPerWeek", h.targetPerWeek)
            })
        }
        prefs.edit().putString("habits", arr.toString()).apply()
    }

    private fun loadHabits(): List<HabitItem> = runCatching {
        val arr = JSONArray(prefs.getString("habits", "[]"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            HabitItem(o.getString("id"), "local_guest", o.getString("name"), o.optLong("colorIndex"), o.optString("iconKey", "check"), o.optLong("targetPerWeek", 7))
        }
    }.getOrDefault(emptyList())

    private fun saveHabitLogs(list: List<HabitLog>) {
        val arr = JSONArray()
        list.forEach { l ->
            arr.put(JSONObject().apply {
                put("id", l.id); put("habitId", l.habitId); put("dateKey", l.dateKey); put("completed", l.completed)
            })
        }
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
                put("avgBuyPriceUsd", h.avgBuyPriceUsd); put("colorHex", h.colorHex)
                put("isSampleData", h.isSampleData)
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

    private fun saveGoals(list: List<DcaGoal>) {
        val arr = JSONArray()
        list.forEach { g ->
            arr.put(JSONObject().apply {
                put("id", g.id); put("title", g.title); put("period", g.period)
                put("targetUsd", g.targetUsd); put("currentUsd", g.currentUsd)
                put("achieved", g.achieved); put("isSampleData", g.isSampleData)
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
