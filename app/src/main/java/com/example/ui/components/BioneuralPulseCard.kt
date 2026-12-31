package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BioEnergyLevel
import com.example.data.model.IdeaItem
import com.example.data.model.NeuralPulse
import com.example.data.model.NeuralUiState
import com.example.data.model.ProactiveNudge
import com.example.data.model.ProactiveNudgeAction
import com.example.data.model.ProjectAnalyticsItem
import com.example.data.model.SynapseLink
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ProjectAccentColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class NeuralNodeDraw(
    val id: String,
    val label: String,
    val isInbox: Boolean,
    val color: Color,
    val radiusFraction: Float,
    val isCooling: Boolean,
    val angleRad: Float,
    val distanceFactor: Float
)

@Composable
fun BioneuralPulseCard(
    energyLevel: BioEnergyLevel,
    neuralUiState: NeuralUiState,
    pulse: NeuralPulse,
    projectBreakdown: List<ProjectAnalyticsItem>,
    allIdeas: List<IdeaItem>,
    onSelectEnergy: (BioEnergyLevel) -> Unit,
    onSyncNeuralPulse: () -> Unit,
    onStartFocusIdea: (IdeaItem) -> Unit,
    onOpenIdea: (IdeaItem) -> Unit = {},
    onOpenProject: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onAutoTagUntagged: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val accent = tokens.accentSolid
    val tertiary = MaterialTheme.colorScheme.tertiary
    val isSyncing = neuralUiState is NeuralUiState.Loading

    var selectedLink by remember(pulse.generatedAtMillis, pulse.synapseLinks) {
        mutableStateOf<SynapseLink?>(null)
    }
    var selectedNodeId by remember { mutableStateOf<String?>(null) }

    val recommendedIdea = remember(pulse.recommendedIdeaId, allIdeas) {
        allIdeas.firstOrNull { it.id == pulse.recommendedIdeaId && !it.completed }
    }

    val uncategorizedCount = remember(allIdeas) {
        allIdeas.count { it.projectId.isBlank() && !it.completed }
    }
    val categorizedActiveCount = remember(allIdeas) {
        allIdeas.count { it.projectId.isNotBlank() && !it.completed }
    }
    val completedCount = remember(allIdeas) {
        allIdeas.count { it.completed }
    }
    val activeTotal = uncategorizedCount + categorizedActiveCount
    val flowBalancePct = remember(uncategorizedCount, categorizedActiveCount, completedCount) {
        val total = uncategorizedCount + categorizedActiveCount + completedCount
        if (total == 0) 100
        else (((categorizedActiveCount + completedCount).toFloat() / total.toFloat()) * 100f).toInt().coerceIn(0, 100)
    }
    val flowStatusLabel = when {
        flowBalancePct >= 75 -> "Óptimo"
        flowBalancePct >= 45 -> "Activo"
        else -> "Saturado"
    }

    val balanceSegments = remember(categorizedActiveCount, uncategorizedCount, completedCount, accent, tokens.ringAccentWarm, tokens.successColor) {
        listOf(
            DonutSegment("Proyectos", categorizedActiveCount.toFloat(), accent),
            DonutSegment("Bandeja", uncategorizedCount.toFloat(), tokens.ringAccentWarm),
            DonutSegment("Hechas", completedCount.toFloat(), tokens.successColor)
        )
    }

    val energySegments = remember {
        listOf(
            BioEnergyLevel.HIGH to Icons.Outlined.Bolt,
            BioEnergyLevel.BALANCED to Icons.Outlined.Waves,
            BioEnergyLevel.LOW to Icons.Outlined.Spa
        )
    }

    val nodeDraws = remember(projectBreakdown, uncategorizedCount, accent, tertiary) {
        val list = mutableListOf<NeuralNodeDraw>()
        val count = projectBreakdown.size + if (uncategorizedCount > 0) 1 else 0
        if (count == 0) {
            list.add(
                NeuralNodeDraw(
                    id = "inbox",
                    label = "Ideas",
                    isInbox = true,
                    color = accent,
                    radiusFraction = 1f,
                    isCooling = false,
                    angleRad = -PI.toFloat() / 2f,
                    distanceFactor = 0.0f
                )
            )
        } else {
            val maxItems = projectBreakdown.maxOfOrNull { it.totalIdeas }?.coerceAtLeast(1) ?: 1
            var idx = 0
            projectBreakdown.take(7).forEach { item ->
                val angle = (-PI / 2.0 + (2.0 * PI * idx / count)).toFloat()
                val color = ProjectAccentColors[item.project.colorIndex.toInt().coerceIn(0, ProjectAccentColors.lastIndex)]
                val sizeNorm = 0.65f + 0.35f * (item.totalIdeas.toFloat() / maxItems.toFloat())
                list.add(
                    NeuralNodeDraw(
                        id = item.project.id,
                        label = item.project.name,
                        isInbox = false,
                        color = color,
                        radiusFraction = sizeNorm,
                        isCooling = item.isAbandoned,
                        angleRad = angle,
                        distanceFactor = if (count == 1) 0f else 0.72f
                    )
                )
                idx++
            }
            if (uncategorizedCount > 0) {
                val angle = (-PI / 2.0 + (2.0 * PI * idx / count)).toFloat()
                list.add(
                    NeuralNodeDraw(
                        id = "inbox",
                        label = "Bandeja",
                        isInbox = true,
                        color = tertiary,
                        radiusFraction = 0.75f,
                        isCooling = false,
                        angleRad = angle,
                        distanceFactor = if (count == 1) 0f else 0.68f
                    )
                )
            }
        }
        list
    }

    val ideasById = remember(allIdeas) { allIdeas.associateBy { it.id } }
    val activeNodeCount = projectBreakdown.count { !it.isAbandoned }
    val coolingNodeCount = projectBreakdown.count { it.isAbandoned }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Minimal header + Energy pill bar
        FluidCard(
            modifier = Modifier.fillMaxWidth(),
            pulseAccent = true,
            pulseColor = accent
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = if (tokens.isDark) 0.24f else 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Hub,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Bioneural",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (pulse.isAiGenerated) tokens.successColor else tokens.heroSubTextColor)
                                )
                                Text(
                                    text = if (pulse.isAiGenerated) "Gemini activo" else "Modo local",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pulse.isAiGenerated) tokens.successColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSyncNeuralPulse()
                        },
                        enabled = !isSyncing,
                        shape = tokens.chipShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = tokens.onAccentSolid
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sync_bioneural_button")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = tokens.onAccentSolid,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Sync,
                                contentDescription = "Sincronizar Bioneural",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("Sync", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                        }
                    }
                }

                // Visual 3-pill segmented Energy Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (tokens.isDark) Color.White.copy(alpha = 0.06f)
                            else accent.copy(alpha = 0.055f)
                        )
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    energySegments.forEach { (level, icon) ->
                        val selected = energyLevel == level
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) accent else Color.Transparent)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectEnergy(level)
                                }
                                .padding(vertical = 10.dp)
                                .testTag("bio_energy_${level.raw.lowercase()}"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) tokens.onAccentSolid else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = level.labelEs,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) tokens.onAccentSolid else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 2. Hero Instrument Gauges Row: Flow Arc + Ecosystem Donut (instant visual scan)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FluidCard(modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Flujo",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StatsGaugeArc(
                        scorePercent = flowBalancePct,
                        statusLabel = flowStatusLabel,
                        accentColor = accent,
                        size = 112.dp
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniDotStat(color = tokens.successColor, text = "$activeNodeCount act.")
                        if (coolingNodeCount > 0) {
                            MiniDotStat(color = tokens.warningColor, text = "$coolingNodeCount fríos")
                        }
                    }
                }
            }

            FluidCard(modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Equilibrio",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StatsDonutChart(
                        segments = balanceSegments,
                        centerValue = "$activeTotal",
                        centerLabel = "activas",
                        size = 86.dp,
                        strokeWidth = 10.dp
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniDotStat(color = accent, text = "$categorizedActiveCount")
                        MiniDotStat(color = tokens.ringAccentWarm, text = "$uncategorizedCount")
                        MiniDotStat(color = tokens.successColor, text = "$completedCount")
                    }
                }
            }
        }

        // 2b. Rhythm & Signals pill strip (peak hour, untagged radar, batch synergy)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (pulse.peakHourWindow.isNotBlank()) {
                val activePeak = pulse.isPeakHourNow
                Surface(
                    shape = tokens.chipShape,
                    color = if (activePeak) {
                        accent.copy(alpha = if (tokens.isDark) 0.24f else 0.14f)
                    } else {
                        if (tokens.isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.75f)
                    },
                    border = BorderStroke(
                        width = 0.8.dp,
                        color = if (activePeak) accent.copy(alpha = 0.55f) else tokens.borderColor
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = if (activePeak) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (activePeak) "Pico activo · ${pulse.peakHourWindow}" else "Pico: ${pulse.peakHourWindow}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (activePeak) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (activePeak) accent else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }

            val hasUntagged = pulse.untaggedCount > 0
            Surface(
                onClick = {
                    if (hasUntagged) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAutoTagUntagged()
                    }
                },
                enabled = hasUntagged,
                shape = tokens.chipShape,
                color = if (hasUntagged) {
                    tokens.warningColor.copy(alpha = if (tokens.isDark) 0.18f else 0.12f)
                } else {
                    tokens.successColor.copy(alpha = if (tokens.isDark) 0.16f else 0.10f)
                },
                border = BorderStroke(
                    width = 0.8.dp,
                    color = if (hasUntagged) tokens.warningColor.copy(alpha = 0.45f) else tokens.successColor.copy(alpha = 0.40f)
                ),
                modifier = if (hasUntagged) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("bioneural_untagged_pill")
                } else {
                    Modifier
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Label,
                        contentDescription = null,
                        tint = if (hasUntagged) tokens.warningColor else tokens.successColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (hasUntagged) "${pulse.untaggedCount} sin etiq." else "Etiquetas OK",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = if (hasUntagged) tokens.warningColor else tokens.successColor,
                        maxLines = 1
                    )
                }
            }

            if (pulse.batchHint.isNotBlank()) {
                Surface(
                    shape = tokens.chipShape,
                    color = if (tokens.isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.75f),
                    border = BorderStroke(0.8.dp, tokens.borderColor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Layers,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = pulse.batchHint,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 2c. Radar proactivo (max 3 concise 1-tap nudges)
        if (pulse.proactiveNudges.isNotEmpty()) {
            FluidCard(
                modifier = Modifier.fillMaxWidth(),
                pulseAccent = true,
                pulseColor = accent
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Radar proactivo",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Solo etiq. vacías",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    pulse.proactiveNudges.take(3).forEachIndexed { idx, nudge ->
                        if (idx > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(0.5.dp)
                                    .background(tokens.borderColor.copy(alpha = 0.6f))
                            )
                        }
                        ProactiveNudgeRow(
                            nudge = nudge,
                            accent = accent,
                            onAction = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                when (nudge.actionType) {
                                    ProactiveNudgeAction.START_FOCUS -> {
                                        val target = ideasById[nudge.targetIdeaId]
                                            ?.takeIf { !it.completed }
                                            ?: recommendedIdea
                                        if (target != null) {
                                            onStartFocusIdea(target)
                                        }
                                    }
                                    ProactiveNudgeAction.TAG_UNTAGGED -> onAutoTagUntagged()
                                    ProactiveNudgeAction.OPEN_IDEA -> {
                                        ideasById[nudge.targetIdeaId]?.let(onOpenIdea)
                                    }
                                    ProactiveNudgeAction.OPEN_PROJECT -> {
                                        if (nudge.targetProjectId.isNotBlank()) {
                                            onOpenProject(nudge.targetProjectId)
                                        }
                                    }
                                    ProactiveNudgeAction.SYNC_AI -> onSyncNeuralPulse()
                                }
                            }
                        )
                    }
                }
            }
        }

        // 3. Living Neural Constellation Canvas (visual-first, zero text clutter)
        FluidCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeuralConstellationCanvas(
                    nodes = nodeDraws,
                    synapses = pulse.synapseLinks,
                    ideasById = ideasById,
                    selectedNodeId = selectedNodeId,
                    onNodeTap = { node ->
                        selectedNodeId = node.id
                        if (!node.isInbox) {
                            onOpenProject(node.id)
                        }
                    }
                )

                // Ultra-clean legend dots
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MiniDotStat(color = accent, text = "Activo")
                        MiniDotStat(color = tokens.warningColor, text = "Frío")
                        MiniDotStat(color = tertiary, text = "Bandeja")
                    }
                    Text(
                        text = "${pulse.synapseLinks.size} sinapsis",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4. Crisp Recommended Focus Action (1 short headline + direct play button)
        if (recommendedIdea != null || pulse.headline.isNotBlank()) {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = pulse.headline,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (recommendedIdea != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onStartFocusIdea(recommendedIdea)
                                },
                                shape = tokens.chipShape,
                                color = accent,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("bioneural_start_focus_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayArrow,
                                        contentDescription = "Iniciar foco recomendado",
                                        tint = tokens.onAccentSolid,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${pulse.suggestedFocusMinutes}m · ${recommendedIdea.title}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = tokens.onAccentSolid
                                    )
                                }
                            }

                            SageGlassCircleButton(
                                icon = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = "Ver idea",
                                visualSize = 44.dp,
                                iconSize = 18.dp,
                                onClick = { onOpenIdea(recommendedIdea) },
                                testTag = "bioneural_open_idea_button"
                            )
                        }
                    }
                }
            }
        }

        // 5. Compact Horizontal Synapse Pills (tap to peek 1-line link)
        if (pulse.synapseLinks.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pulse.synapseLinks.take(6).forEach { link ->
                        val isSelected = selectedLink == link
                        Surface(
                            onClick = {
                                selectedLink = if (isSelected) null else link
                            },
                            shape = tokens.chipShape,
                            color = if (isSelected) accent else if (tokens.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.78f),
                            border = BorderStroke(0.8.dp, if (isSelected) Color.Transparent else tokens.borderColor),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) tokens.onAccentSolid else accent)
                                )
                                Text(
                                    text = "${link.sourceTitle.take(12)} ↔ ${link.targetTitle.take(12)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = if (isSelected) tokens.onAccentSolid else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = selectedLink != null) {
                    selectedLink?.let { link ->
                        FluidCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = link.reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val srcIdea = ideasById[link.sourceId]
                                val tgtIdea = ideasById[link.targetId]
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    srcIdea?.let { s ->
                                        OutlinedButton(
                                            onClick = { onOpenIdea(s) },
                                            shape = tokens.chipShape,
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text(s.title.take(14), maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    tgtIdea?.let { t ->
                                        OutlinedButton(
                                            onClick = { onOpenIdea(t) },
                                            shape = tokens.chipShape,
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text(t.title.take(14), maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive Error Prompt (e.g. missing Gemini key)
        AnimatedVisibility(visible = neuralUiState is NeuralUiState.Error) {
            val msg = (neuralUiState as? NeuralUiState.Error)?.message.orEmpty()
            FluidCard(modifier = Modifier.fillMaxWidth(), accentBorderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 2,
                        modifier = Modifier.weight(1f)
                    )
                    if (msg.contains("Ajustes", ignoreCase = true)) {
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onOpenSettings,
                            shape = tokens.buttonShape,
                            modifier = Modifier.testTag("bioneural_open_settings_button")
                        ) {
                            Text("Ajustes", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniDotStat(color: Color, text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun ProactiveNudgeRow(
    nudge: ProactiveNudge,
    accent: Color,
    onAction: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val tint = if (nudge.isUrgent) tokens.warningColor else accent
    val icon = when (nudge.actionType) {
        ProactiveNudgeAction.START_FOCUS -> Icons.Outlined.Bolt
        ProactiveNudgeAction.TAG_UNTAGGED -> Icons.AutoMirrored.Outlined.Label
        ProactiveNudgeAction.OPEN_IDEA -> Icons.AutoMirrored.Outlined.OpenInNew
        ProactiveNudgeAction.OPEN_PROJECT -> Icons.Outlined.Hub
        ProactiveNudgeAction.SYNC_AI -> Icons.Outlined.Sync
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = if (tokens.isDark) 0.20f else 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (nudge.badge.isNotBlank()) {
                    Text(
                        text = nudge.badge.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = tint,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = nudge.title,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (nudge.metric.isNotBlank()) {
                Text(
                    text = nudge.metric,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Surface(
            onClick = onAction,
            shape = tokens.chipShape,
            color = tint.copy(alpha = if (tokens.isDark) 0.22f else 0.12f),
            border = BorderStroke(0.8.dp, tint.copy(alpha = 0.45f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("proactive_nudge_${nudge.id}")
        ) {
            Text(
                text = nudge.actionLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = tint,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)
            )
        }
    }
}

@Composable
private fun NeuralConstellationCanvas(
    nodes: List<NeuralNodeDraw>,
    synapses: List<SynapseLink>,
    ideasById: Map<String, IdeaItem>,
    selectedNodeId: String?,
    onNodeTap: (NeuralNodeDraw) -> Unit
) {
    val tokens = LocalFluidTokens.current
    val accent = tokens.accentSolid
    val outlineColor = tokens.borderColor
    val labelColor = MaterialTheme.colorScheme.onSurface
    val warningColor = tokens.warningColor
    val textMeasurer = rememberTextMeasurer()

    val isResumed by rememberIsAppResumed()
    val animEnabled = rememberAnimationsEnabled()
    val pulsePhase: Float
    val breathe: Float
    if (isResumed && animEnabled) {
        val transition = rememberInfiniteTransition(label = "neuralPulse")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "impulsePhase"
        )
        val b by transition.animateFloat(
            initialValue = 0.90f,
            targetValue = 1.10f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "nodeBreathe"
        )
        pulsePhase = p
        breathe = b
    } else {
        pulsePhase = 0f
        breathe = 1f
    }

    val resolvedEdges = remember(synapses, ideasById, nodes) {
        val nodeIds = nodes.map { it.id }.toSet()
        synapses.mapNotNull { link ->
            val srcGroup = ideasById[link.sourceId]?.projectId?.ifBlank { "inbox" } ?: return@mapNotNull null
            val tgtGroup = ideasById[link.targetId]?.projectId?.ifBlank { "inbox" } ?: return@mapNotNull null
            if (srcGroup !in nodeIds || tgtGroup !in nodeIds) null
            else Triple(srcGroup, tgtGroup, link.strength)
        }.distinctBy { (a, b, _) -> if (a < b) "$a|$b" else "$b|$a" }
    }

    val canvasBg = remember(tokens.isDark, accent) {
        if (tokens.isDark) {
            Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.16f), Color.Transparent)
            )
        } else {
            Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.08f), Color.Transparent)
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(194.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (tokens.isDark) Color.Black.copy(alpha = 0.22f)
                else Color.White.copy(alpha = 0.55f)
            )
            .background(canvasBg)
            .border(width = 0.8.dp, color = outlineColor, shape = RoundedCornerShape(20.dp))
            .pointerInput(nodes) {
                detectTapGestures { tapOffset ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val center = Offset(w / 2f, h / 2f)
                    val orbit = minOf(w, h) * 0.40f
                    val hit = nodes.firstOrNull { node ->
                        val pos = Offset(
                            center.x + cos(node.angleRad) * orbit * node.distanceFactor,
                            center.y + sin(node.angleRad) * orbit * node.distanceFactor
                        )
                        hypot(tapOffset.x - pos.x, tapOffset.y - pos.y) <= 72f
                    }
                    if (hit != null) onNodeTap(hit)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val orbit = minOf(size.width, size.height) * 0.40f
            val positions = nodes.associate { node ->
                node.id to Offset(
                    center.x + cos(node.angleRad) * orbit * node.distanceFactor,
                    center.y + sin(node.angleRad) * orbit * node.distanceFactor
                )
            }

            // Concentric orbital radar rings
            drawCircle(
                color = accent.copy(alpha = if (tokens.isDark) 0.14f else 0.10f),
                radius = orbit * 0.72f,
                center = center,
                style = Stroke(width = 0.8.dp.toPx())
            )
            drawCircle(
                color = accent.copy(alpha = if (tokens.isDark) 0.20f else 0.13f),
                radius = orbit * 0.36f * breathe,
                center = center
            )
            drawCircle(
                color = accent,
                radius = 4.5.dp.toPx(),
                center = center
            )

            // Connect every node to cortical center
            nodes.forEach { node ->
                val p = positions[node.id] ?: return@forEach
                drawLine(
                    color = node.color.copy(alpha = if (node.isCooling) 0.20f else 0.32f),
                    start = center,
                    end = p,
                    strokeWidth = 1.1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Semantic synapses with traveling pulse dots
            resolvedEdges.forEachIndexed { idx, (srcId, tgtId, strength) ->
                val p1 = positions[srcId] ?: return@forEachIndexed
                val p2 = positions[tgtId] ?: return@forEachIndexed
                if (srcId == tgtId) return@forEachIndexed

                drawLine(
                    color = accent.copy(alpha = 0.30f + 0.45f * strength),
                    start = p1,
                    end = p2,
                    strokeWidth = (1.6f + strength * 1.4f).dp.toPx(),
                    cap = StrokeCap.Round
                )
                val t = (pulsePhase + idx * 0.29f) % 1f
                val pulsePos = Offset(
                    p1.x + (p2.x - p1.x) * t,
                    p1.y + (p2.y - p1.y) * t
                )
                drawCircle(
                    color = accent,
                    radius = 3.2.dp.toPx(),
                    center = pulsePos
                )
            }

            // Render project & inbox nodes
            nodes.forEach { node ->
                val p = positions[node.id] ?: return@forEach
                val baseR = 11.5.dp.toPx() * node.radiusFraction
                val isSelected = selectedNodeId == node.id

                drawCircle(
                    color = (if (node.isCooling) warningColor else node.color).copy(
                        alpha = if (isSelected) 0.36f else 0.22f
                    ),
                    radius = baseR * if (node.isCooling) 1.38f else 1.55f * breathe,
                    center = p
                )
                drawCircle(
                    color = node.color,
                    radius = baseR,
                    center = p
                )
                if (node.isCooling || isSelected) {
                    drawCircle(
                        color = if (node.isCooling) warningColor else Color.White,
                        radius = baseR + 2.dp.toPx(),
                        center = p,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
                val shortLabel = node.label.take(10)
                val measured = textMeasurer.measure(
                    text = shortLabel,
                    style = TextStyle(
                        color = labelColor.copy(alpha = 0.86f),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                val textX = (p.x - measured.size.width / 2f)
                    .coerceIn(4.dp.toPx(), (size.width - measured.size.width - 4.dp.toPx()).coerceAtLeast(4.dp.toPx()))
                val textY = if (p.y > center.y) {
                    (p.y + baseR + 3.dp.toPx()).coerceAtMost(size.height - measured.size.height - 2.dp.toPx())
                } else {
                    (p.y - baseR - measured.size.height - 3.dp.toPx()).coerceAtLeast(2.dp.toPx())
                }
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(textX, textY)
                )
            }
        }
    }
}
