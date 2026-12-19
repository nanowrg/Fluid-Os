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

data class NeuralPulse(
    val headline: String,
    val insight: String,
    val recommendedIdeaId: String,
    val recommendedIdeaTitle: String,
    val suggestedEnergy: BioEnergyLevel,
    val suggestedFocusMinutes: Int,
    val synapseLinks: List<SynapseLink>,
    val generatedAtMillis: Long,
    val isAiGenerated: Boolean
)

sealed interface NeuralUiState {
    data object Idle : NeuralUiState
    data object Loading : NeuralUiState
    data class Ready(val pulse: NeuralPulse) : NeuralUiState
    data class Error(val message: String) : NeuralUiState
}
