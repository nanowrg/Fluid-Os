package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BioEnergyLevel
import com.example.data.model.IdeaItem
import com.example.data.model.NeuralPulse
import com.example.data.model.NeuralUiState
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

@OptIn(ExperimentalLayoutApi::class)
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
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val isSyncing = neuralUiState is NeuralUiState.Loading

    var selectedLink by remember(pulse.generatedAtMillis, pulse.synapseLinks) {
        mutableStateOf(pulse.synapseLinks.firstOrNull())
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
    val flowBalancePct = remember(uncategorizedCount, categorizedActiveCount) {
        val total = uncategorizedCount + categorizedActiveCount
        if (total == 0) 100 else (categorizedActiveCount * 100) / total
    }

    val nodeDraws = remember(projectBreakdown, uncategorizedCount, primary, tertiary) {
        val list = mutableListOf<NeuralNodeDraw>()
        val count = projectBreakdown.size + if (uncategorizedCount > 0) 1 else 0
        if (count == 0) {
            list.add(
                NeuralNodeDraw(
                    id = "inbox",
                    label = "Ideas",
                    isInbox = true,
                    color = primary,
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
                        label = "Ideas ($uncategorizedCount)",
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

    FluidCard(
        modifier = modifier.fillMaxWidth(),
        accentBorderColor = if (pulse.isAiGenerated) primary.copy(alpha = 0.55f) else null
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Hub,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Pulso bioneural",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (pulse.isAiGenerated) "Simbiosis Gemini activa" else "Red local · sincroniza con Gemini",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (pulse.isAiGenerated) tokens.successColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSyncNeuralPulse()
                    },
                    enabled = !isSyncing,
                    shape = tokens.buttonShape,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("sync_bioneural_button")
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Sincronizar", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Bio Energy Rhythm Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Tu energía actual",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BioEnergyLevel.entries.forEach { level ->
                        val selected = energyLevel == level
                        val icon = when (level) {
                            BioEnergyLevel.HIGH -> Icons.Outlined.Bolt
                            BioEnergyLevel.BALANCED -> Icons.Outlined.Waves
                            BioEnergyLevel.LOW -> Icons.Outlined.Spa
                        }
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectEnergy(level)
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(level.labelEs, style = MaterialTheme.typography.labelSmall) },
                            shape = tokens.chipShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("bio_energy_${level.raw.lowercase()}")
                        )
                    }
                }
            }

            // Subtle ecosystem balance / neutrality indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.4f else 0.55f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Equilibrio del ecosistema",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Bandeja: $uncategorizedCount · Proyectos: $categorizedActiveCount · $flowBalancePct% en flujo",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (uncategorizedCount == 0) tokens.successColor else MaterialTheme.colorScheme.onSurface
                )
            }

            // Living Neural Constellation Canvas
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

            // Synthesis headline + insight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.5f else 0.72f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = pulse.headline,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = pulse.insight,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (recommendedIdea != null) {
                    Spacer(Modifier.height(2.dp))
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
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("bioneural_start_focus_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayArrow,
                                    contentDescription = "Iniciar foco recomendado",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Foco ${pulse.suggestedFocusMinutes}m · ${recommendedIdea.title}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { onOpenIdea(recommendedIdea) },
                            shape = tokens.chipShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("bioneural_open_idea_button")
                        ) {
                            Text("Ver")
                        }
                    }
                }
            }

            // Interactive Error Prompt (e.g. missing Gemini key)
            AnimatedVisibility(visible = neuralUiState is NeuralUiState.Error) {
                val msg = (neuralUiState as? NeuralUiState.Error)?.message.orEmpty()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    if (msg.contains("Ajustes", ignoreCase = true)) {
                        OutlinedButton(
                            onClick = onOpenSettings,
                            shape = tokens.buttonShape,
                            modifier = Modifier.testTag("bioneural_open_settings_button")
                        ) {
                            Text("Ir a Ajustes")
                        }
                    }
                }
            }

            // Discovered Synapses Chips
            if (pulse.synapseLinks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Sinapsis detectadas (${pulse.synapseLinks.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pulse.synapseLinks.take(5).forEach { link ->
                            val isSelected = selectedLink == link
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(tokens.chipShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = tokens.chipShape
                                    )
                                    .clickable { selectedLink = link }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${link.sourceTitle.take(14)} ↔ ${link.targetTitle.take(14)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    selectedLink?.let { link ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${link.sourceTitle} ↔ ${link.targetTitle}: ${link.reason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val srcIdea = ideasById[link.sourceId]
                            val tgtIdea = ideasById[link.targetId]
                            if (srcIdea != null || tgtIdea != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    srcIdea?.let { s ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { onOpenIdea(s) },
                                            label = { Text("Abrir: ${s.title.take(18)}", maxLines = 1) },
                                            shape = tokens.chipShape
                                        )
                                    }
                                    tgtIdea?.let { t ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { onOpenIdea(t) },
                                            label = { Text("Abrir: ${t.title.take(18)}", maxLines = 1) },
                                            shape = tokens.chipShape
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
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
    val primary = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurface
    val warningColor = tokens.warningColor
    val textMeasurer = rememberTextMeasurer()

    val transition = rememberInfiniteTransition(label = "neuralPulse")
    val pulsePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "impulsePhase"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "nodeBreathe"
    )

    val resolvedEdges = remember(synapses, ideasById, nodes) {
        val nodeIds = nodes.map { it.id }.toSet()
        synapses.mapNotNull { link ->
            val srcGroup = ideasById[link.sourceId]?.projectId?.ifBlank { "inbox" } ?: return@mapNotNull null
            val tgtGroup = ideasById[link.targetId]?.projectId?.ifBlank { "inbox" } ?: return@mapNotNull null
            if (srcGroup !in nodeIds || tgtGroup !in nodeIds) null
            else Triple(srcGroup, tgtGroup, link.strength)
        }.distinctBy { (a, b, _) -> if (a < b) "$a|$b" else "$b|$a" }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (tokens.isAmoled) Color(0xFF0A0A0D)
                else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
            )
            .border(
                width = 0.8.dp,
                color = outlineColor.copy(alpha = 0.55f),
                shape = RoundedCornerShape(20.dp)
            )
            .pointerInput(nodes) {
                detectTapGestures { tapOffset ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val center = Offset(w / 2f, h / 2f)
                    val orbit = minOf(w, h) * 0.42f
                    val hit = nodes.firstOrNull { node ->
                        val pos = Offset(
                            center.x + cos(node.angleRad) * orbit * node.distanceFactor,
                            center.y + sin(node.angleRad) * orbit * node.distanceFactor
                        )
                        hypot(tapOffset.x - pos.x, tapOffset.y - pos.y) <= 68f
                    }
                    if (hit != null) onNodeTap(hit)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val orbit = minOf(size.width, size.height) * 0.42f
            val positions = nodes.associate { node ->
                node.id to Offset(
                    center.x + cos(node.angleRad) * orbit * node.distanceFactor,
                    center.y + sin(node.angleRad) * orbit * node.distanceFactor
                )
            }

            // Central subtle cortical core ring
            drawCircle(
                color = primary.copy(alpha = 0.14f),
                radius = orbit * 0.34f * breathe,
                center = center
            )
            drawCircle(
                color = primary.copy(alpha = 0.35f),
                radius = 5.dp.toPx(),
                center = center
            )

            // Connect every node gently to the core
            nodes.forEach { node ->
                val p = positions[node.id] ?: return@forEach
                drawLine(
                    color = node.color.copy(alpha = if (node.isCooling) 0.18f else 0.30f),
                    start = center,
                    end = p,
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Semantic synapses between nodes with traveling pulse dot
            resolvedEdges.forEachIndexed { idx, (srcId, tgtId, strength) ->
                val p1 = positions[srcId] ?: return@forEachIndexed
                val p2 = positions[tgtId] ?: return@forEachIndexed
                if (srcId == tgtId) return@forEachIndexed

                drawLine(
                    color = primary.copy(alpha = (0.28f + 0.42f * strength)),
                    start = p1,
                    end = p2,
                    strokeWidth = (1.5f + strength * 1.5f).dp.toPx(),
                    cap = StrokeCap.Round
                )
                val t = (pulsePhase + idx * 0.27f) % 1f
                val pulsePos = Offset(
                    p1.x + (p2.x - p1.x) * t,
                    p1.y + (p2.y - p1.y) * t
                )
                drawCircle(
                    color = primary,
                    radius = 3.2.dp.toPx(),
                    center = pulsePos
                )
            }

            // Render project & inbox nodes
            nodes.forEach { node ->
                val p = positions[node.id] ?: return@forEach
                val baseR = (11.dp.toPx()) * node.radiusFraction
                val isSelected = selectedNodeId == node.id

                drawCircle(
                    color = (if (node.isCooling) warningColor else node.color).copy(
                        alpha = if (isSelected) 0.34f else 0.20f
                    ),
                    radius = baseR * if (node.isCooling) 1.35f else 1.5f * breathe,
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
                val shortLabel = node.label.take(11)
                val measured = textMeasurer.measure(
                    text = shortLabel,
                    style = TextStyle(
                        color = labelColor.copy(alpha = 0.88f),
                        fontSize = 9.sp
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

        // Crisp legend badge in corner
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(primary, CircleShape)
            )
            Text(
                text = "Toca un nodo para abrir",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
