package com.example.data.repository

import com.example.data.model.DcaGoal
import com.example.data.model.DcaHolding
import com.example.data.model.FitFast
import com.example.data.model.FitWaterLog
import com.example.data.model.FitWorkout
import com.example.data.model.HabitItem
import com.example.data.model.HabitLog
import kotlinx.coroutines.flow.Flow

interface EcosystemDataSource {
    // FIT
    fun observeWorkouts(userId: String): Flow<List<FitWorkout>>
    fun observeFasts(userId: String): Flow<List<FitFast>>
    fun observeWaterLogs(userId: String): Flow<List<FitWaterLog>>
    suspend fun addWorkout(userId: String, name: String, muscleGroup: String, durationMinutes: Long, calories: Long, dateKey: String): Result<String>
    suspend fun toggleWorkoutCompleted(userId: String, workoutId: String, completed: Boolean): Result<Unit>
    suspend fun deleteWorkout(userId: String, workoutId: String): Result<Unit>
    suspend fun startFast(userId: String, targetHours: Long, startMillis: Long, dateKey: String): Result<String>
    suspend fun finishFast(userId: String, fastId: String, endMillis: Long): Result<Unit>
    suspend fun setWaterLog(userId: String, dateKey: String, mlConsumed: Long, goalMl: Long): Result<Unit>

    // HÁBITOS
    fun observeHabits(userId: String): Flow<List<HabitItem>>
    fun observeHabitLogs(userId: String): Flow<List<HabitLog>>
    suspend fun addHabit(userId: String, name: String, colorIndex: Int, iconKey: String, targetPerWeek: Int): Result<String>
    suspend fun deleteHabit(userId: String, habitId: String): Result<Unit>
    suspend fun toggleHabitLog(userId: String, habitId: String, dateKey: String, completed: Boolean): Result<Unit>

    // DCA
    fun observeDcaHoldings(userId: String): Flow<List<DcaHolding>>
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
    suspend fun clearAllSampleDcaData(userId: String, holdings: List<DcaHolding>, goals: List<DcaGoal>): Result<Unit>
}
