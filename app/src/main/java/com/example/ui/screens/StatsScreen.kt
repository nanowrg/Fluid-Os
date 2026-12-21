package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AiInsightState
import com.example.data.model.BioEnergyLevel
import com.example.data.model.DashboardStats
import com.example.data.model.IdeaItem
import com.example.data.model.NeuralPulse
import com.example.data.model.NeuralUiState
import com.example.ui.components.BioneuralPulseCard
import com.example.ui.components.FluidCard
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ProjectAccentColors

@Composable
fun StatsScreen(
    stats: DashboardStats,
    aiDigestState: AiInsightState,
    bioEnergyLevel: BioEnergyLevel = BioEnergyLevel.BALANCED,
    neuralUiState: NeuralUiState = NeuralUiState.Idle,
    neuralPulse: NeuralPulse? = null,
    allIdeas: List<IdeaItem> = emptyList(),
    onSelectEnergy: (BioEnergyLevel) -> Unit = {},
    onSyncNeuralPulse: () -> Unit = {},
    onStartFocusIdea: (IdeaItem) -> Unit = {},
    onOpenIdea: (IdeaItem) -> Unit = {},
    onGenerateDigest: () -> Unit,
    onOpenProject: (String) -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val tokens = LocalFluidTokens.current
    val animatedCompletion by animateFloatAsState(
        targetValue = stats.completionRatePercent / 100f,
        animationSpec = tween(700),
        label = "completionGauge"
    )
    val weekCutoff = remember(allIdeas.size) {
        System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
    }
    val completedThisWeek = remember(allIdeas, weekCutoff) {
        allIdeas.filter { it.completed && (it.completedAt?.toDate()?.time ?: 0L) >= weekCutoff }
            .sortedByDescending { it.completedAt?.toDate()?.time ?: 0L }
    }
    val inboxClear = remember(allIdeas) {
        allIdeas.none { it.projectId.isBlank() && !it.completed }
    }

    val shellPadding = LocalFluidContentPadding.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = shellPadding.calculateTopPadding() + 8.dp,
            bottom = shellPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "stats_header") {
            Text(
                text = "Estadísticas y red bioneural",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (neuralPulse != null) {
            item(key = "bioneural_pulse") {
                BioneuralPulseCard(
                    energyLevel = bioEnergyLevel,
                    neuralUiState = neuralUiState,
                    pulse = neuralPulse,
                    projectBreakdown = stats.projectBreakdown,
                    allIdeas = allIdeas,
                    onSelectEnergy = onSelectEnergy,
                    onSyncNeuralPulse = onSyncNeuralPulse,
                    onStartFocusIdea = onStartFocusIdea,
                    onOpenIdea = onOpenIdea,
                    onOpenProject = onOpenProject,
                    onOpenSettings = onOpenSettings
                )
            }
        }

        // Expressive Ring Gauge Overview
        item(key = "overview_gauge") {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Control diario",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            StatMiniMetric("Hoy", "${stats.completedToday}")
                            StatMiniMetric("Hechas", "${stats.completedIdeas}/${stats.totalIdeas}")
                            StatMiniMetric("Enfoque", "${stats.totalFocusMinutes}m")
                        }
                        Text(
                            text = "Urgentes activas: ${stats.urgentCount} · Altas: ${stats.highCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val ringPrimary = MaterialTheme.colorScheme.primary
                    val ringTrack = MaterialTheme.colorScheme.surfaceContainerHighest
                    Box(
                        modifier = Modifier.size(92.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 10.dp.toPx()
                            val inset = strokeWidth / 2f
                            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                            drawArc(
                                color = ringTrack,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth)
                            )
                            drawArc(
                                color = ringPrimary,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedCompletion,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "${stats.completionRatePercent}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Weekly Achievements Capsule
        item(key = "weekly_wins") {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Verified,
                                contentDescription = null,
                                tint = tokens.successColor,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "Logros semanales",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = if (inboxClear) "Bandeja en cero" else "${completedThisWeek.size} hechas (7d)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (inboxClear) tokens.successColor else MaterialTheme.colorScheme.primary
                        )
                    }

                    if (completedThisWeek.isEmpty()) {
                        Text(
                            text = "Aún sin logros esta semana. Completa una idea para ver tu progreso aquí.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        completedThisWeek.take(3).forEach { done ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = tokens.successColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = done.title.ifBlank { done.rawText },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Gemini Executive Digest
        item(key = "gemini_digest") {
            FluidCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Análisis estratégico Gemini",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Button(
                            onClick = onGenerateDigest,
                            enabled = aiDigestState !is AiInsightState.Loading,
                            shape = tokens.buttonShape,
                            modifier = Modifier.testTag("generate_digest_button")
                        ) {
                            if (aiDigestState is AiInsightState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Analizar", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    when (aiDigestState) {
                        is AiInsightState.Idle -> {
                            Text(
                                text = "Pulsa «Analizar» para que Gemini evalúe qué proyecto priorizar hoy, qué ideas atacar primero y qué proyectos necesitan atención.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        is AiInsightState.Loading -> {
                            Text(
                                text = "Analizando tus proyectos, prioridades y tiempos…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        is AiInsightState.Streaming -> {
                            Text(
                                text = aiDigestState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        is AiInsightState.Success -> {
                            Text(
                                text = aiDigestState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        is AiInsightState.Error -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = aiDigestState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                                if (aiDigestState.message.contains("Ajustes", ignoreCase = true)) {
                                    OutlinedButton(
                                        onClick = onOpenSettings,
                                        shape = tokens.buttonShape,
                                        modifier = Modifier.testTag("digest_open_settings_button")
                                    ) {
                                        Text("Ir a Ajustes")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Highlights: Top Time & Top Volume
        item(key = "highlights") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FluidCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Más tiempo", style = MaterialTheme.typography.labelLarge)
                        }
                        Text(
                            text = stats.topTimeProject?.project?.name ?: "Sin registros",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stats.topTimeProject?.let { "${it.totalMinutes} min" } ?: "Inicia un temporizador",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FluidCard(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Más ideas", style = MaterialTheme.typography.labelLarge)
                        }
                        Text(
                            text = stats.topVolumeProject?.project?.name ?: "Sin ideas",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stats.topVolumeProject?.let { "${it.totalIdeas} ideas totales" } ?: "Captura tu primera idea",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Abandoned Projects Alert
        if (stats.abandonedProjects.isNotEmpty()) {
            item(key = "abandoned_header") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = tokens.warningColor
                    )
                    Text(
                        text = "Proyectos abandonados o fríos (${stats.abandonedProjects.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            items(items = stats.abandonedProjects, key = { "abandoned_${it.project.id}" }) { item ->
                FluidCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    accentBorderColor = tokens.warningColor.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(item.project.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${item.daysSinceActivity} días sin actividad · ${item.pendingIdeas} pendientes",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { onOpenProject(item.project.id) },
                            shape = tokens.buttonShape
                        ) {
                            Text("Retomar")
                        }
                    }
                }
            }
        }

        // Project Dedication Breakdown
        if (stats.projectBreakdown.isNotEmpty()) {
            item(key = "breakdown_header") {
                Text(
                    text = "Dedicación por proyecto",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            val maxMins = stats.projectBreakdown.maxOfOrNull { it.totalMinutes }?.coerceAtLeast(1L) ?: 1L
            items(items = stats.projectBreakdown, key = { "bar_${it.project.id}" }) { item ->
                val swatch = ProjectAccentColors[item.project.colorIndex.toInt().coerceIn(0, ProjectAccentColors.lastIndex)]
                val ratio = (item.totalMinutes.toFloat() / maxMins.toFloat()).coerceIn(0.06f, 1f)
                FluidCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    onClick = { onOpenProject(item.project.id) }
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(item.project.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${item.totalMinutes} min · ${item.totalIdeas} ideas",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(if (item.totalMinutes == 0L) 0.05f else ratio)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(swatch)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Completadas: ${item.completedIdeas}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.successColor
                            )
                            Text(
                                text = "Pendientes: ${item.pendingIdeas}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniMetric(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
