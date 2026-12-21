package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Psychology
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.components.SageCapsuleBarChart
import com.example.ui.components.SageChartDay
import com.example.ui.components.SageCircularProgressRing
import com.example.ui.components.SagePillSegmentRow
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ProjectAccentColors
import java.util.Calendar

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
    var selectedSegment by remember { mutableIntStateOf(0) }
    val segments = remember {
        listOf(
            "Resumen" to Icons.Outlined.BarChart,
            "Proyectos" to Icons.Outlined.Folder,
            "Bioneural" to Icons.Outlined.Psychology
        )
    }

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

    val chartDays = remember(allIdeas) {
        val dayLabels = arrayOf("Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb")
        val countsByDayKey = mutableMapOf<Int, Int>()
        val cal = Calendar.getInstance()
        allIdeas.forEach { idea ->
            if (idea.completed) {
                val ts = idea.completedAt?.toDate()?.time ?: idea.createdAt?.toDate()?.time
                if (ts != null) {
                    cal.timeInMillis = ts
                    val key = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
                    countsByDayKey[key] = (countsByDayKey[key] ?: 0) + 1
                }
            }
        }
        val rawDays = (6 downTo 0).map { offset ->
            val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR)
            val label = dayLabels[(c.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
            label to (countsByDayKey[key] ?: 0)
        }
        val peakVal = rawDays.maxOfOrNull { it.second } ?: 0
        val peakIndex = if (peakVal > 0) {
            rawDays.indexOfLast { it.second == peakVal }
        } else {
            rawDays.lastIndex
        }
        rawDays.mapIndexed { idx, (label, value) ->
            SageChartDay(
                label = label,
                value = value,
                isHighlighted = idx == peakIndex
            )
        }
    }

    val shellPadding = LocalFluidContentPadding.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = shellPadding.calculateTopPadding() + 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Estadísticas",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.heroTextColor
            )
            SagePillSegmentRow(
                items = segments,
                selectedIndex = selectedSegment,
                onSelect = { selectedSegment = it },
                testTagPrefix = "stats_segment"
            )
        }

        AnimatedContent(
            targetState = selectedSegment,
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
            },
            label = "statsSegmentContent",
            modifier = Modifier.weight(1f)
        ) { seg ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 14.dp,
                    bottom = shellPadding.calculateBottomPadding() + 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (seg) {
                    0 -> {
                        // Capsule Bar Chart Card (mirrors reference Phone #2)
                        item(key = "capsule_chart") {
                            FluidCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.Bottom
                                        ) {
                                            Text(
                                                text = "${completedThisWeek.size}",
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "ideas completadas",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(bottom = 3.dp)
                                            )
                                        }
                                        Text(
                                            text = "Últimos 7 días",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    if (tokens.isDark) Color.White.copy(alpha = 0.12f)
                                                    else Color(0xFF04292E).copy(alpha = 0.065f)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }

                                    SageCapsuleBarChart(days = chartDays)
                                }
                            }
                        }

                        // Bento Row 1: Daily Ring & Focus Time (mirrors Phone #2 bottom grid)
                        item(key = "bento_row_1") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FluidCard(modifier = Modifier.weight(1f)) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        SageCircularProgressRing(
                                            progress = stats.completionRatePercent / 100f,
                                            size = 46.dp,
                                            strokeWidth = 4.8.dp,
                                            accentColor = tokens.ringAccentWarm
                                        ) {
                                            Text(
                                                text = "${stats.completionRatePercent}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "Cumplimiento",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${stats.completedIdeas}/${stats.totalIdeas}",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                FluidCard(modifier = Modifier.weight(1f)) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (tokens.isDark) Color.White.copy(alpha = 0.10f)
                                                    else tokens.accentSolid.copy(alpha = 0.065f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Schedule,
                                                contentDescription = null,
                                                tint = tokens.accentSolid,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "Enfoque total",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${stats.totalFocusMinutes} min",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Bento Row 2: Top Time & Top Volume
                        item(key = "bento_row_2") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FluidCard(modifier = Modifier.weight(1f)) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Más tiempo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = stats.topTimeProject?.project?.name ?: "Sin registros",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stats.topTimeProject?.let { "${it.totalMinutes} min" } ?: "Inicia focus",
                                            style = MaterialTheme.typography.bodySmall,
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
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Más ideas",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = stats.topVolumeProject?.project?.name ?: "Sin ideas",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stats.topVolumeProject?.let { "${it.totalIdeas} ideas" } ?: "Captura ideas",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Weekly Wins Card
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
                                            text = if (inboxClear) "Bandeja en cero" else "Hoy: ${stats.completedToday}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (inboxClear) Color.White else if (tokens.isDark) Color.White else tokens.onAccentSolid,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    when {
                                                        inboxClear -> tokens.successColor
                                                        tokens.isDark -> Color.White.copy(alpha = 0.14f)
                                                        else -> tokens.accentSolid
                                                    }
                                                )
                                                .padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }

                                    if (completedThisWeek.isEmpty()) {
                                        Text(
                                            text = "Aún sin logros esta semana. Completa una idea para ver tu progreso aquí.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        completedThisWeek.take(4).forEach { done ->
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
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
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
                                        text = "Proyectos fríos (${stats.abandonedProjects.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.heroTextColor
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
                                                style = MaterialTheme.typography.bodySmall,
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

                        if (stats.projectBreakdown.isEmpty()) {
                            item(key = "empty_breakdown") {
                                FluidCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Aún no tienes proyectos. Crea uno en la pestaña Proyectos para ver tu dedicación.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(20.dp)
                                    )
                                }
                            }
                        } else {
                            item(key = "breakdown_header") {
                                Text(
                                    text = "Dedicación por proyecto",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.heroTextColor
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
                                                .background(
                                                    if (tokens.isDark) Color.White.copy(alpha = 0.12f)
                                                    else Color(0xFF04292E).copy(alpha = 0.08f)
                                                )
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

                    else -> {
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

                        // Gemini Executive Digest
                        item(key = "gemini_digest") {
                            FluidCard(
                                modifier = Modifier.fillMaxWidth(),
                                accentBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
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
                    }
                }
            }
        }
    }
}
