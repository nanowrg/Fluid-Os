package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PriorityLevel(
    val raw: String,
    val labelEs: String,
    val defaultScore: Int
) {
    URGENT("URGENT", "Crítica", 95),
    HIGH("HIGH", "Alta", 75),
    MEDIUM("MEDIUM", "Media", 50),
    LOW("LOW", "Baja", 25);

    companion object {
        fun fromRaw(raw: String?): PriorityLevel =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: MEDIUM

        fun fromScore(score: Int): PriorityLevel = when {
            score >= 88 -> URGENT
            score >= 68 -> HIGH
            score >= 40 -> MEDIUM
            else -> LOW
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ProjectCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val colorIndex: Long = 0L,
    val iconKey: String = "spark",
    val totalMinutesSpent: Long = 0L,
    @ServerTimestamp val lastActivityAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class IdeaItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val rawText: String = "",
    val aiSummary: String = "",
    val projectId: String = "",
    val projectName: String = "",
    val priorityLevel: String = PriorityLevel.MEDIUM.raw,
    val priorityScore: Long = 50L,
    val estimatedMinutes: Long = 15L,
    val focusMinutesLogged: Long = 0L,
    val completed: Boolean = false,
    val aiPending: Boolean = false,
    val tags: List<String> = emptyList(),
    val reminderText: String = "",
    val reminderAtMillis: Long = 0L,
    val reminderEnabled: Boolean = false,
    val subtasks: List<String> = emptyList(),
    val dueAtMillis: Long = 0L,
    val completedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val priority: PriorityLevel
        get() = PriorityLevel.fromRaw(priorityLevel)

    val parsedSubtasks: List<SubtaskItem>
        get() = subtasks.mapNotNull { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) null
            else when {
                trimmed.startsWith("[x] ", ignoreCase = true) -> SubtaskItem(trimmed.substring(4), true)
                trimmed.startsWith("[ ] ") -> SubtaskItem(trimmed.substring(4), false)
                else -> SubtaskItem(trimmed, false)
            }
        }

    fun isCompletedOlderThan(nowMillis: Long, days: Int = COMPLETED_VISIBILITY_DAYS): Boolean {
        if (!completed) return false
        val completedMillis = completedAt?.toDate()?.time
            ?: updatedAt?.toDate()?.time
            ?: createdAt?.toDate()?.time
            ?: nowMillis
        val windowMs = days.toLong() * 24L * 60L * 60_000L
        return (nowMillis - completedMillis) > windowMs
    }

    companion object {
        const val COMPLETED_VISIBILITY_DAYS = 3
    }
}

data class SubtaskItem(
    val text: String,
    val done: Boolean = false
) {
    fun encode(): String = "${if (done) "[x]" else "[ ]"} ${text.trim().take(120)}"
}

data class SuggestedProject(
    val name: String,
    val description: String,
    val colorIndex: Int
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiInsightState {
    data object Idle : AiInsightState
    data object Loading : AiInsightState
    data class Streaming(val text: String) : AiInsightState
    data class Success(val text: String) : AiInsightState
    data class Error(val message: String) : AiInsightState
}

data class AiClassificationResult(
    val title: String,
    val aiSummary: String,
    val matchedProjectId: String,
    val matchedProjectName: String,
    val priorityLevel: PriorityLevel,
    val priorityScore: Int,
    val estimatedMinutes: Int,
    val tags: List<String>,
    val reminderText: String,
    val suggestedDelayMinutes: Int,
    val isOfflineFallback: Boolean
)

data class ProjectAnalyticsItem(
    val project: ProjectCategory,
    val totalIdeas: Int,
    val completedIdeas: Int,
    val pendingIdeas: Int,
    val totalMinutes: Long,
    val daysSinceActivity: Long,
    val isAbandoned: Boolean
)

data class DashboardStats(
    val totalIdeas: Int = 0,
    val pendingIdeas: Int = 0,
    val completedIdeas: Int = 0,
    val completedToday: Int = 0,
    val completionRatePercent: Int = 0,
    val totalFocusMinutes: Long = 0L,
    val topTimeProject: ProjectAnalyticsItem? = null,
    val topVolumeProject: ProjectAnalyticsItem? = null,
    val abandonedProjects: List<ProjectAnalyticsItem> = emptyList(),
    val projectBreakdown: List<ProjectAnalyticsItem> = emptyList(),
    val urgentCount: Int = 0,
    val highCount: Int = 0,
    val mediumCount: Int = 0,
    val lowCount: Int = 0
)

enum class IdeaFilterMode(val label: String) {
    TODAY("Hoy"),
    PENDING("Pendientes"),
    ALL("Todas"),
    COMPLETED("Hechas")
}

enum class IdeaSortMode(val label: String) {
    PRIORITY("Prioridad"),
    DUE_DATE("Fecha límite"),
    RECENT("Recientes"),
    DURATION("Duración")
}
