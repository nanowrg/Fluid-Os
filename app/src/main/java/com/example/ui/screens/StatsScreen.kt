package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AiInsightState
import com.example.data.model.DashboardStats
import com.example.ui.components.FluidCard
import com.example.ui.components.FluidSectionDivider
import com.example.ui.theme.FluidThemeStyle
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ProjectAccentColors
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun StatsScreen(
    stats: DashboardStats,
    aiDigestState: AiInsightState,
    onGenerateDigest: () -> Unit,
    onOpenProject: (String) -> Unit
) {
    val tokens = LocalFluidTokens.current
    val animatedCompletion by animateFloatAsState(
        targetValue = stats.completionRatePercent / 100f,
        animationSpec = tween(700),
        label = "completionGauge"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "stats_header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = when (tokens.style) {
                        FluidThemeStyle.BRUTALIST -> "TELEMETRÍA // PROYECTOS"
                        FluidThemeStyle.MINIMALIST -> "Telemetría y proyectos"
                        FluidThemeStyle.CYBERPUNK -> "DIAGNOSTICS // HUD_DATA"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (tokens.style != FluidThemeStyle.MINIMALIST) {
                    FluidSectionDivider()
                }
            }
        }

        // Top Overview Card with 3 Distinct Theme Visualizations
        item(key = "overview_gauge") {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                when (tokens.style) {
                    FluidThemeStyle.BRUTALIST -> {
                        // Stark Brutalist Block Matrix Gauge
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = "CONTROL DIARIO // INDEX",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${stats.completionRatePercent}%",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            val filledBlocks = (animatedCompletion * 10f).roundToInt().coerceIn(0, 10)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (block in 1..10) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(18.dp)
                                            .background(
                                                if (block <= filledBlocks) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceContainerHighest
                                            )
                                            .border(1.8.dp, tokens.borderColor)
                                    )
                                }
                            }

                            FluidSectionDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StatMiniMetric("HOY", "${stats.completedToday}")
                                StatMiniMetric("HECHAS", "${stats.completedIdeas}/${stats.totalIdeas}")
                                StatMiniMetric("ENFOQUE", "${stats.totalFocusMinutes}M")
                                StatMiniMetric("CRÍTICAS", "${stats.urgentCount}")
                            }
                        }
                    }

                    FluidThemeStyle.MINIMALIST -> {
                        // Smooth Apple-Expressive Rounded Arc Ring
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Control diario",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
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
                                modifier = Modifier.size(86.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 9.dp.toPx()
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

                    FluidThemeStyle.CYBERPUNK -> {
                        // Segmented HUD Reactor Ring + Dual Neon Arc
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "REACTOR // COMPLETION",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    StatMiniMetric("TODAY", "${stats.completedToday}")
                                    StatMiniMetric("CLEAR", "${stats.completedIdeas}/${stats.totalIdeas}")
                                    StatMiniMetric("SYNC_T", "${stats.totalFocusMinutes}M")
                                }
                                Text(
                                    text = "ALERT_URG:${stats.urgentCount} // HIGH:${stats.highCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }

                            val ringPrimary = MaterialTheme.colorScheme.primary
                            val ringSecondary = MaterialTheme.colorScheme.secondary
                            val ringTrack = MaterialTheme.colorScheme.surfaceContainerHighest
                            Box(
                                modifier = Modifier.size(92.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 8.dp.toPx()
                                    val inset = strokeWidth / 2f + 6.dp.toPx()
                                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val outerR = size.minDimension / 2f - 1.dp.toPx()
                                    val innerTickR = outerR - 4.dp.toPx()

                                    // HUD perimeter tick marks
                                    for (i in 0 until 24) {
                                        val angleRad = Math.toRadians(i * 15.0)
                                        val start = Offset(
                                            center.x + (innerTickR * cos(angleRad)).toFloat(),
                                            center.y + (innerTickR * sin(angleRad)).toFloat()
                                        )
                                        val end = Offset(
                                            center.x + (outerR * cos(angleRad)).toFloat(),
                                            center.y + (outerR * sin(angleRad)).toFloat()
                                        )
                                        drawLine(
                                            color = if (i % 6 == 0) ringSecondary else ringPrimary.copy(alpha = 0.45f),
                                            start = start,
                                            end = end,
                                            strokeWidth = if (i % 6 == 0) 2.dp.toPx() else 1.dp.toPx()
                                        )
                                    }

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
                                        brush = Brush.sweepGradient(listOf(ringPrimary, ringSecondary, ringPrimary)),
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedCompletion,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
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
            }
        }

        // Gemini Executive Digest
        item(key = "gemini_digest") {
            FluidCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorderColor = MaterialTheme.colorScheme.primary
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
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
                                text = when (tokens.style) {
                                    FluidThemeStyle.BRUTALIST -> "ANÁLISIS GEMINI // CORE"
                                    FluidThemeStyle.MINIMALIST -> "Análisis estratégico Gemini"
                                    FluidThemeStyle.CYBERPUNK -> "AI_STRATEGIC_BRIEF"
                                },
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
                                Text(
                                    text = if (tokens.uppercaseHeaders) "ANALIZAR" else "Analizar",
                                    style = MaterialTheme.typography.labelLarge
                                )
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
                            Text(
                                text = aiDigestState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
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
                        modifier = Modifier.padding(14.dp),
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
                            Text(
                                text = if (tokens.uppercaseHeaders) "MÁS TIEMPO" else "Más tiempo",
                                style = MaterialTheme.typography.labelLarge
                            )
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
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.TrendingUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (tokens.uppercaseHeaders) "MÁS IDEAS" else "Más ideas",
                                style = MaterialTheme.typography.labelLarge
                            )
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
                        text = if (tokens.uppercaseHeaders) {
                            "PROYECTOS INACTIVOS (${stats.abandonedProjects.size})"
                        } else {
                            "Proyectos abandonados o fríos (${stats.abandonedProjects.size})"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            items(items = stats.abandonedProjects, key = { "abandoned_${it.project.id}" }) { item ->
                FluidCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorderColor = tokens.warningColor
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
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
                            Text(if (tokens.uppercaseHeaders) "RETOMAR" else "Retomar")
                        }
                    }
                }
            }
        }

        // Project Dedication Breakdown
        if (stats.projectBreakdown.isNotEmpty()) {
            item(key = "breakdown_header") {
                Text(
                    text = if (tokens.uppercaseHeaders) "DEDICACIÓN POR PROYECTO" else "Dedicación por proyecto",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            val maxMins = stats.projectBreakdown.maxOfOrNull { it.totalMinutes }?.coerceAtLeast(1L) ?: 1L
            items(items = stats.projectBreakdown, key = { "bar_${it.project.id}" }) { item ->
                val swatch = ProjectAccentColors[item.project.colorIndex.toInt().coerceIn(0, ProjectAccentColors.lastIndex)]
                val ratio = (item.totalMinutes.toFloat() / maxMins.toFloat()).coerceIn(0.06f, 1f)
                FluidCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (tokens.uppercaseHeaders) item.project.name.uppercase() else item.project.name,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${item.totalMinutes} min · ${item.totalIdeas} ideas",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Theme-specific progress bar
                        when (tokens.style) {
                            FluidThemeStyle.BRUTALIST -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                        .border(1.8.dp, tokens.borderColor)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(if (item.totalMinutes == 0L) 0.05f else ratio)
                                            .height(14.dp)
                                            .background(swatch)
                                    )
                                }
                            }
                            FluidThemeStyle.MINIMALIST -> {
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
                            }
                            FluidThemeStyle.CYBERPUNK -> {
                                val litCells = if (item.totalMinutes == 0L) 1 else (ratio * 12f).roundToInt().coerceIn(1, 12)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    for (cell in 1..12) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(10.dp)
                                                .background(
                                                    if (cell <= litCells) swatch
                                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                                )
                                        )
                                    }
                                }
                            }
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
