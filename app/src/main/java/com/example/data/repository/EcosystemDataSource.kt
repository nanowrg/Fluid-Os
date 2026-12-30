package com.example.data.repository

import com.example.data.model.DcaGoal
import com.example.data.model.DcaHolding
import com.example.data.model.DcaTransaction
import com.example.data.model.FitFast
import com.example.data.model.FitRoutineLog
import com.example.data.model.FitSmokeConfig
import com.example.data.model.FitSmokeDay
import com.example.data.model.FitWaterEntry
import com.example.data.model.FitWaterLog
import com.example.data.model.FitWorkout
import com.example.data.model.HabitItem
import com.example.data.model.HabitLog
import kotlinx.coroutines.flow.Flow

interface EcosystemDataSource {
    // FIT - Fixed Routines (Mañana / Tarde)
    fun observeRoutineLogs(userId: String): Flow<List<FitRoutineLog>>
    suspend fun setRoutineSessionDone(
        userId: String,
        dateKey: String,
        routineId: String,
        morningDone: Boolean,
        afternoonDone: Boolean
    ): Result<Unit>

    // Legacy workouts kept for interface stability
    fun observeWorkouts(userId: String): Flow<List<FitWorkout>>
    suspend fun addWorkout(userId: String, name: String, muscleGroup: String, durationMinutes: Long, calories: Long, dateKey: String): Result<String>
    suspend fun toggleWorkoutCompleted(userId: String, workoutId: String, completed: Boolean): Result<Unit>
    suspend fun deleteWorkout(userId: String, workoutId: String): Result<Unit>

    // FIT - Fasting
    fun observeFasts(userId: String): Flow<List<FitFast>>
    suspend fun startFast(userId: String, targetHours: Long, startMillis: Long, dateKey: String): Result<String>
    suspend fun updateFast(userId: String, fastId: String, startMillis: Long, endMillis: Long, targetHours: Long, active: Boolean, dateKey: String): Result<Unit>
    suspend fun finishFast(userId: String, fastId: String, endMillis: Long): Result<Unit>
    suspend fun deleteFast(userId: String, fastId: String): Result<Unit>

    // FIT - Hydration (daily summary + editable individual entries)
    fun observeWaterLogs(userId: String): Flow<List<FitWaterLog>>
    fun observeWaterEntries(userId: String): Flow<List<FitWaterEntry>>
    suspend fun setWaterLog(userId: String, dateKey: String, mlConsumed: Long, goalMl: Long): Result<Unit>
    suspend fun addWaterEntry(userId: String, dateKey: String, ml: Long, timeMillis: Long): Result<String>
    suspend fun updateWaterEntry(userId: String, entryId: String, ml: Long, timeMillis: Long): Result<Unit>
    suspend fun deleteWaterEntry(userId: String, entryId: String): Result<Unit>

    // FIT - Smoke-Free (simple clean/smoked calendar + config)
    fun observeSmokeConfig(userId: String): Flow<FitSmokeConfig?>
    fun observeSmokeDays(userId: String): Flow<List<FitSmokeDay>>
    suspend fun saveSmokeConfig(userId: String, quitMillis: Long, cigsPerDay: Long, packPrice: Double, cigsPerPack: Long): Result<Unit>
    suspend fun setSmokeDayStatus(userId: String, dateKey: String, status: String): Result<Unit>

    // HÁBITOS
    fun observeHabits(userId: String): Flow<List<HabitItem>>
    fun observeHabitLogs(userId: String): Flow<List<HabitLog>>
    suspend fun addHabit(userId: String, name: String, colorIndex: Int, iconKey: String, targetPerWeek: Int, timeOfDay: String = "ANY"): Result<String>
    suspend fun updateHabit(userId: String, habitId: String, name: String, colorIndex: Int, targetPerWeek: Int, timeOfDay: String, archived: Boolean): Result<Unit>
    suspend fun deleteHabit(userId: String, habitId: String): Result<Unit>
    suspend fun toggleHabitLog(userId: String, habitId: String, dateKey: String, completed: Boolean): Result<Unit>

    // DCA
    fun observeDcaHoldings(userId: String): Flow<List<DcaHolding>>
    fun observeDcaTransactions(userId: String): Flow<List<DcaTransaction>>
    fun observeDcaGoals(userId: String): Flow<List<DcaGoal>>
    suspend fun saveDcaHolding(
        userId: String,
        existingId: String?,
        symbol: String,
        name: String,
        coingeckoId: String,
        quantity: Double,
        avgBuyPriceUsd: Double,
        colorHex: String,
        isSampleData: Boolean = false
    ): Result<String>
    suspend fun deleteDcaHolding(userId: String, holdingId: String): Result<Unit>
    suspend fun saveDcaTransaction(
        userId: String,
        existingId: String?,
        symbol: String,
        name: String,
        coingeckoId: String,
        exchange: String,
        quantity: Double,
        priceUsd: Double,
        feeUsd: Double,
        timestampMillis: Long,
        isSampleData: Boolean = false
    ): Result<String>
    suspend fun deleteDcaTransaction(userId: String, txId: String): Result<Unit>
    suspend fun saveDcaGoal(
        userId: String,
        existingId: String?,
        title: String,
        period: String,
        targetUsd: Double,
        currentUsd: Double,
        achieved: Boolean,
        isSampleData: Boolean = false
    ): Result<String>
    suspend fun deleteDcaGoal(userId: String, goalId: String): Result<Unit>
    suspend fun clearAllSampleDcaData(
        userId: String,
        holdings: List<DcaHolding>,
        transactions: List<DcaTransaction>,
        goals: List<DcaGoal>
    ): Result<Unit>

    // CROSS-DEVICE SETTINGS SYNC
    fun observeEcosystemSettings(userId: String): Flow<com.example.data.model.EcosystemCloudSettings?>
    suspend fun saveEcosystemSettings(
        userId: String,
        settings: com.example.data.model.EcosystemCloudSettings
    ): Result<Unit>
}
