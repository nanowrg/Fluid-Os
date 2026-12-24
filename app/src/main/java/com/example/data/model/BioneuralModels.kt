package com.example.data.model

enum class BioEnergyLevel(
    val raw: String,
    val labelEs: String,
    val hintEs: String,
    val idealMaxMinutes: Int
) {
    HIGH("HIGH", "Alta", "Ideal para tareas profundas o difíciles", 90),
    BALANCED("BALANCED", "Estable", "Ritmo equilibrado para avanzar constante", 40),
    LOW("LOW", "Ligera", "Pasos cortos y rápidos para mantener impulso", 20);

    companion object {
        fun fromRaw(raw: String?): BioEnergyLevel =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: BALANCED
    }
}

data class SynapseLink(
    val sourceId: String,
    val targetId: String,
    val sourceTitle: String,
    val targetTitle: String,
    val reason: String,
    val strength: Float = 0.6f,
    val isAiGenerated: Boolean = false
)

enum class ProactiveNudgeAction {
    START_FOCUS,
    TAG_UNTAGGED,
    OPEN_IDEA,
    OPEN_PROJECT,
    SYNC_AI
}

data class ProactiveNudge(
    val id: String,
    val badge: String,
    val title: String,
    val metric: String,
    val actionLabel: String,
    val actionType: ProactiveNudgeAction,
    val targetIdeaId: String = "",
    val targetProjectId: String = "",
    val suggestedMinutes: Int = 25,
    val isUrgent: Boolean = false
)

data class NeuralPulse(
    val headline: String,
    val insight: String,
    val recommendedIdeaId: String,
    val recommendedIdeaTitle: String,
    val suggestedEnergy: BioEnergyLevel,
    val suggestedFocusMinutes: Int,
    val synapseLinks: List<SynapseLink>,
    val generatedAtMillis: Long,
    val isAiGenerated: Boolean,
    val peakHourWindow: String = "",
    val isPeakHourNow: Boolean = false,
    val untaggedCount: Int = 0,
    val batchHint: String = "",
    val proactiveNudges: List<ProactiveNudge> = emptyList()
)

sealed interface NeuralUiState {
    data object Idle : NeuralUiState
    data object Loading : NeuralUiState
    data class Ready(val pulse: NeuralPulse) : NeuralUiState
    data class Error(val message: String) : NeuralUiState
}
