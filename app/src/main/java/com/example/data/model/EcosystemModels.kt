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

data class FitWaterLog(
    @DocumentId val id: String = "", // same as dateKey e.g. "2026-12-27"
    val userId: String = "",
    val dateKey: String = todayDateKey(),
    val mlConsumed: Long = 0L,
    val goalMl: Long = 2500L,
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
    val archived: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class HabitLog(
    @DocumentId val id: String = "", // "${habitId}_${dateKey}"
    val userId: String = "",
    val habitId: String = "",
    val dateKey: String = todayDateKey(),
    val completed: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

// ============================================================================
// DCA CRYPTO MINI-APP MODELS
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

data class DcaGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val period: String = "WEEKLY", // WEEKLY or MONTHLY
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

data class EcosystemSummary(
    val ideasPending: Int = 0,
    val fitFastingActive: Boolean = false,
    val fitWaterMl: Long = 0L,
    val fitWorkoutsTodayDone: Int = 0,
    val dcaTotalUsd: Double = 0.0,
    val dcaHasSampleData: Boolean = false,
    val habitsDoneToday: Int = 0,
    val habitsTotal: Int = 0
)
