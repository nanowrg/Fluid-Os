package com.example.data.model

enum class GuidanceSeverity {
    CRITICAL,
    HIGH,
    OPTIMAL,
    INFO
}

enum class GuidanceActionType {
    START_FOCUS,
    OPEN_IDEA,
    OPEN_PROJECT,
    BREAKDOWN_IDEA,
    SYNC_OFFLINE_AI,
    OPEN_CALENDAR
}

data class CalendarGapWindow(
    val startMillis: Long,
    val endMillis: Long
) {
    val durationMinutes: Int
        get() = ((endMillis - startMillis) / 60_000L).toInt().coerceAtLeast(0)
}

data class ExecutiveGuidanceSignal(
    val id: String,
    val severity: GuidanceSeverity,
    val categoryLabel: String,
    val title: String,
    val detail: String,
    val actionLabel: String,
    val actionType: GuidanceActionType,
    val targetIdeaId: String = "",
    val targetProjectId: String = "",
    val suggestedMinutes: Int = 25
)

data class ExecutiveBrief(
    val healthScore: Int = 100,
    val healthLabel: String = "En orden",
    val loadMinutesToday: Int = 0,
    val overdueCount: Int = 0,
    val dueTodayCount: Int = 0,
    val staleProjectsCount: Int = 0,
    val nextFreeGap: CalendarGapWindow? = null,
    val nextBestIdeaId: String = "",
    val nextBestIdeaTitle: String = "",
    val nextBestMinutes: Int = 25,
    val signals: List<ExecutiveGuidanceSignal> = emptyList(),
    val generatedAtMillis: Long = 0L
)
