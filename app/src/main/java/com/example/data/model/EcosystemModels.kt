package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun todayDateKey(timeMillis: Long = System.currentTimeMillis()): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(Date(timeMillis))
}

// ============================================================================
// FIT MINI-APP MODELS
// ============================================================================

/**
 * Daily completion record for one of the 3 fixed hybrid routines.
 * Stored at users/{uid}/fit_routine_logs/{dateKey}.
 */
data class FitRoutineLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = todayDateKey(),
    val routineId: String = "routine_a",
    val morningDone: Boolean = false,
    val afternoonDone: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class FitFast(
    @DocumentId val id: String = "",
    val userId: String = "",
    val startMillis: Long = 0L,
    val endMillis: Long = 0L,
    val targetHours: Long = 16L,
    val active: Boolean = false,
    val dateKey: String = todayDateKey(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

/**
 * Daily water total summary kept in sync with fit_water_entries for fast heatmaps.
 */
data class FitWaterLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = todayDateKey(),
    val mlConsumed: Long = 0L,
    val goalMl: Long = 2500L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

/**
 * Individual water intake entry — fully editable and deletable.
 */
data class FitWaterEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = todayDateKey(),
    val ml: Long = 250L,
    val timeMillis: Long = System.currentTimeMillis(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

/**
 * Smoke-free profile config stored at users/{uid}/fit_smoke_config/profile.
 */
data class FitSmokeConfig(
    @DocumentId val id: String = "profile",
    val userId: String = "",
    val quitMillis: Long = System.currentTimeMillis(),
    val cigsPerDay: Long = 10L,
    val packPrice: Double = 5.0,
    val cigsPerPack: Long = 20L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

/**
 * Smoke-free daily status log stored at users/{uid}/fit_smoke_days/{dateKey}.
 * status is "CLEAN" or "SMOKED".
 */
data class FitSmokeDay(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = todayDateKey(),
    val status: String = "CLEAN",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

// Keep legacy FitWorkout class so existing imports/rules stay compatible if referenced
data class FitWorkout(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val muscleGroup: String = "Full Body",
    val durationMinutes: Long = 30L,
    val calories: Long = 220L,
    val dateKey: String = todayDateKey(),
    val completed: Boolean = false,
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

// ============================================================================
// HÁBITOS MINI-APP MODELS
// ============================================================================

data class HabitItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorIndex: Long = 0L,
    val iconKey: String = "check",
    val targetPerWeek: Long = 7L,
    val timeOfDay: String = "ANY", // ANY, MORNING, AFTERNOON, NIGHT
    val archived: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class HabitLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val habitId: String = "",
    val dateKey: String = todayDateKey(),
    val completed: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

// ============================================================================
// DCA CRYPTO LEDGER MINI-APP MODELS
// ============================================================================

data class DcaHolding(
    @DocumentId val id: String = "",
    val userId: String = "",
    val symbol: String = "BTC",
    val name: String = "Bitcoin",
    val coingeckoId: String = "bitcoin",
    val quantity: Double = 0.0,
    val avgBuyPriceUsd: Double = 0.0,
    val colorHex: String = "#F7931A",
    val isSampleData: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

/**
 * Individual spot buy recorded from any exchange or broker.
 * Adding/editing/deleting transactions automatically recomputes weighted avgBuyPriceUsd.
 */
data class DcaTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val symbol: String = "BTC",
    val name: String = "Bitcoin",
    val coingeckoId: String = "bitcoin",
    val exchange: String = "Bitget",
    val quantity: Double = 0.0,
    val priceUsd: Double = 0.0,
    val feeUsd: Double = 0.0,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isSampleData: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class DcaGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val period: String = "WEEKLY",
    val targetUsd: Double = 0.0,
    val currentUsd: Double = 0.0,
    val achieved: Boolean = false,
    val isSampleData: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

// ============================================================================
// REAL-TIME MARKET MODELS (NOT STORED IN FIRESTORE)
// ============================================================================

enum class CryptoTimeframe(val label: String, val daysParam: String) {
    H1("1H", "0.05"),
    D1("1D", "1"),
    W1("1W", "7"),
    M1("1M", "30"),
    Y1("1Y", "365")
}

data class CryptoMarketQuote(
    val coingeckoId: String,
    val symbol: String,
    val priceUsd: Double,
    val change24hPct: Double,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class CryptoChartPoint(
    val timestampMillis: Long,
    val priceUsd: Double
)

enum class EquityTimeframe(val label: String, val cryptoTimeframe: CryptoTimeframe) {
    LIVE("LIVE", CryptoTimeframe.H1),
    D1("1D", CryptoTimeframe.D1),
    W1("1W", CryptoTimeframe.W1),
    M1("1M", CryptoTimeframe.M1),
    ALL("TODO", CryptoTimeframe.Y1)
}

data class DcaEquityPoint(
    val timestampMillis: Long,
    val equityUsd: Double,
    val costBasisUsd: Double
)

data class EcosystemSummary(
    val ideasPending: Int = 0,
    val fitFastingActive: Boolean = false,
    val fitWaterMl: Long = 0L,
    val fitRoutineMorningDone: Boolean = false,
    val fitRoutineAfternoonDone: Boolean = false,
    val fitWorkoutsTodayDone: Int = 0,
    val dcaTotalUsd: Double = 0.0,
    val dcaHasSampleData: Boolean = false,
    val habitsDoneToday: Int = 0,
    val habitsTotal: Int = 0
)

/**
 * Non-secret ecosystem settings synced in real time across devices at
 * users/{uid}/user_settings/ecosystem. Exchange/AI API keys remain strictly device-local.
 */
@androidx.annotation.Keep
@com.google.firebase.firestore.IgnoreExtraProperties
data class EcosystemCloudSettings(
    @DocumentId val id: String = "ecosystem",
    val userId: String = "",
    val defaultWaterGoalMl: Long = 2500L,
    val waterQuickPresetsMl: List<Long> = listOf(250L, 500L, 750L),
    val waterReminderEnabled: Boolean = false,
    val waterReminderIntervalHours: Long = 2L,
    val waterReminderStartHour: Long = 8L,
    val waterReminderEndHour: Long = 22L,
    val routineReminderEnabled: Boolean = false,
    val routineMorningHour: Long = 7L,
    val routineMorningMinute: Long = 30L,
    val routineAfternoonHour: Long = 17L,
    val routineAfternoonMinute: Long = 30L,
    val habitSchedulesJson: String = "{}",
    val habitNotesJson: String = "{}",
    val dcaCurrency: String = "USD",
    val dcaPriceAlertsJson: String = "[]",
    val dcaDemoDataDismissed: Boolean = false,
    val appearanceMode: String = "auto",
    val smartRemindersAutoSchedule: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)
