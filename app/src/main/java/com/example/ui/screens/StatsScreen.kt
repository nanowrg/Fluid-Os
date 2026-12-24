package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.unit.sp
import com.example.data.model.AiInsightState
import com.example.data.model.BioEnergyLevel
import com.example.data.model.DashboardStats
import com.example.data.model.ExecutiveBrief
import com.example.data.model.ExecutiveGuidanceSignal
import com.example.data.model.IdeaItem
import com.example.data.model.NeuralPulse
import com.example.data.model.NeuralUiState
import com.example.data.model.PriorityLevel
import com.example.ui.components.BioneuralPulseCard
import com.example.ui.components.DonutSegment
import com.example.ui.components.ExecutiveGuidancePanel
import com.example.ui.components.FluidCard
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.components.SageCapsuleBarChart
import com.example.ui.components.SageChartDay
import com.example.ui.components.SageCircularProgressRing
import com.example.ui.components.SagePillSegmentRow
import com.example.ui.components.StatsActivityHeatmap
import com.example.ui.components.StatsCapsuleMeter
import com.example.ui.components.StatsDonutChart
import com.example.ui.components.StatsLegendList
import com.example.ui.components.StatsSmoothAreaChart
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ProjectAccentColors
import java.util.Calendar
import java.util.Locale

@Composable
fun StatsScreen(
    stats: DashboardStats,
    aiDigestState: AiInsightState,
    bioEnergyLevel: BioEnergyLevel = BioEnergyLevel.BALANCED,
    neuralUiState: NeuralUiState = NeuralUiState.Idle,
    neuralPulse: NeuralPulse? = null,
    executiveBrief: ExecutiveBrief = ExecutiveBrief(),
    allIdeas: List<IdeaItem> = emptyList(),
    onSelectEnergy: (BioEnergyLevel) -> Unit = {},
    onSyncNeuralPulse: () -> Unit = {},
    onStartFocusIdea: (IdeaItem) -> Unit = {},
    onOpenIdea: (IdeaItem) -> Unit = {},
    onGuidanceAction: (ExecutiveGuidanceSignal) -> Unit = {},
    onGenerateDigest: () -> Unit,
    onOpenProject: (String) -> Unit,
    onOpenSettings: () -> Unit = {},
    onAutoTagUntagged: () -> Unit = {}
) {
    val tokens = LocalFluidTokens.current
    val accent = tokens.accentSolid
    var selectedSegment by remember { mutableIntStateOf(0) }
    var chartMode by remember { mutableIntStateOf(0) } // 0 = Hechas (bars), 1 = Actividad (area curve)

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

    // 7-day completed counts + 28-day heatmap + active streak
    val (chartDays, sparkValues, counts28Days, currentStreak) = remember(allIdeas) {
        val dayLabels = arrayOf("Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb")
        val countsByDayKey = mutableMapOf<Int, Int>()
        val createdByDayKey = mutableMapOf<Int, Int>()
        val cal = Calendar.getInstance()

        allIdeas.forEach { idea ->
            idea.createdAt?.toDate()?.time?.let { ts ->
                cal.timeInMillis = ts
                val key = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
                createdByDayKey[key] = (createdByDayKey[key] ?: 0) + 1
            }
            if (idea.completed) {
                val ts = idea.completedAt?.toDate()?.time ?: idea.createdAt?.toDate()?.time
                if (ts != null) {
                    cal.timeInMillis = ts
                    val key = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
                    countsByDayKey[key] = (countsByDayKey[key] ?: 0) + 1
                }
            }
        }

        val raw7 = (6 downTo 0).map { offset ->
            val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR)
            val label = dayLabels[(c.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
            Triple(label, countsByDayKey[key] ?: 0, (countsByDayKey[key] ?: 0) + (createdByDayKey[key] ?: 0))
        }
        val peakVal = raw7.maxOfOrNull { it.second } ?: 0
        val peakIdx = if (peakVal > 0) raw7.indexOfLast { it.second == peakVal } else raw7.lastIndex
        val days7 = raw7.mapIndexed { idx, (label, doneCount, _) ->
            SageChartDay(label = label, value = doneCount, isHighlighted = idx == peakIdx)
        }
        val spark = raw7.map { it.third.toFloat() }

        val heatmap = (27 downTo 0).map { offset ->
            val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR)
            (countsByDayKey[key] ?: 0) + ((createdByDayKey[key] ?: 0).coerceAtMost(2))
        }

        var streak = 0
        for (offset in 0..365) {
            val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR)
            val active = (countsByDayKey[key] ?: 0) > 0
            if (active) streak++ else if (offset > 0) break
        }

        Quadruple(days7, spark, heatmap, streak)
    }

    val activeIdeas = remember(allIdeas) { allIdeas.filter { !it.completed } }
    val prioritySegments = remember(activeIdeas, tokens) {
        val urgent = activeIdeas.count { PriorityLevel.fromRaw(it.priorityLevel) == PriorityLevel.URGENT }
        val high = activeIdeas.count { PriorityLevel.fromRaw(it.priorityLevel) == PriorityLevel.HIGH }
        val medium = activeIdeas.count { PriorityLevel.fromRaw(it.priorityLevel) == PriorityLevel.MEDIUM }
        val low = activeIdeas.count { PriorityLevel.fromRaw(it.priorityLevel) == PriorityLevel.LOW }
        listOf(
            DonutSegment("Urgente", urgent.toFloat(), tokens.priorityUrgentColor),
            DonutSegment("Alta", high.toFloat(), tokens.priorityHighColor),
            DonutSegment("Media", medium.toFloat(), tokens.accentSolid),
            DonutSegment("Baja", low.toFloat(), tokens.priorityLowColor)
        )
    }

    val dailyVelocity = remember(completedThisWeek) {
        String.format(Locale.US, "%.1f", completedThisWeek.size / 7f)
    }
    val focusDurationLabel = remember(stats.totalFocusMinutes) {
        val mins = stats.totalFocusMinutes
        if (mins >= 60) "${mins / 60}h ${mins % 60}m" else "${mins}m"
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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "TELEMETRÍA · RENDIMIENTO",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp
                    ),
                    color = accent
                )
                Text(
                    text = "Estadísticas",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.8).sp
                    ),
                    color = tokens.heroTextColor
                )
            }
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
                    bottom = shellPadding.calculateBottomPadding() + 22.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (seg) {
                    0 -> {
                        // 1. Hero 7-Day Chart with inline Hechas / Ritmo toggle
                        item(key = "capsule_chart") {
                            FluidCard(
                                modifier = Modifier.fillMaxWidth(),
                                pulseAccent = true,
                                pulseColor = accent
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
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
                                                text = if (chartMode == 0) "${completedThisWeek.size}" else "${sparkValues.sumOf { it.toInt() }}",
                                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (chartMode == 0) "hechas · 7d" else "movimientos · 7d",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(bottom = 5.dp)
                                            )
                                        }

                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    if (tokens.isDark) Color.White.copy(alpha = 0.08f)
                                                    else accent.copy(alpha = 0.06f)
                                                )
                                                .padding(3.dp),
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            listOf("Hechas", "Ritmo").forEachIndexed { idx, label ->
                                                val active = chartMode == idx
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                                    ),
                                                    color = if (active) tokens.onAccentSolid else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(50))
                                                        .background(if (active) accent else Color.Transparent)
                                                        .clickable { chartMode = idx }
                                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (chartMode == 0) {
                                        SageCapsuleBarChart(days = chartDays, chartHeight = 138.dp)
                                    } else {
                                        StatsSmoothAreaChart(
                                            values = sparkValues,
                                            accentColor = accent,
                                            height = 138.dp
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            chartDays.forEach { d ->
                                                Text(
                                                    text = d.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 2. 2×2 Visual Bento KPIs
                        item(key = "bento_row_1") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FluidCard(modifier = Modifier.weight(1f)) {
                                    Column(
                                        modifier = Modifier.padding(15.dp),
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
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text("Cumplimiento", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                text = "${stats.completedIdeas}/${stats.totalIdeas}",
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                FluidCard(modifier = Modifier.weight(1f)) {
                                    Column(
                                        modifier = Modifier.padding(15.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Ritmo/día", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        StatsSmoothAreaChart(
                                            values = sparkValues,
                                            accentColor = accent,
                                            height = 40.dp
                                        )
                                        Text(
                                            text = "$dailyVelocity /d",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "bento_row_2") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FluidCard(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.padding(15.dp),
                                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(accent.copy(alpha = if (tokens.isDark) 0.22f else 0.11f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Schedule,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column {
                                            Text("Enfoque", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                text = focusDurationLabel,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                FluidCard(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.padding(15.dp),
                                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(tokens.ringAccentWarm.copy(alpha = if (tokens.isDark) 0.22f else 0.13f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = tokens.ringAccentWarm,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column {
                                            Text("Racha", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                text = "$currentStreak ${if (currentStreak == 1) "día" else "días"}",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Priority Distribution Donut
                        item(key = "priority_donut") {
                            FluidCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Prioridades activas",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatsDonutChart(
                                            segments = prioritySegments,
                                            centerValue = "${activeIdeas.size}",
                                            centerLabel = "activas",
                                            size = 104.dp,
                                            strokeWidth = 12.dp
                                        )
                                        StatsLegendList(
                                            segments = prioritySegments,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        // 4. 28-Day Consistency Heatmap
                        item(key = "activity_heatmap") {
                            FluidCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Constancia",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (inboxClear) "Bandeja 0" else "Hoy: ${stats.completedToday}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (inboxClear) Color.White else tokens.onAccentSolid,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(if (inboxClear) tokens.successColor else accent)
                                                .padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }
                                    StatsActivityHeatmap(
                                        countsLast28Days = counts28Days,
                                        accentColor = accent
                                    )
                                }
                            }
                        }

                        // 5. Compact Recent Wins (max 3 items, minimal copy)
                        if (completedThisWeek.isNotEmpty()) {
                            item(key = "weekly_wins") {
                                FluidCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(15.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Verified,
                                                contentDescription = null,
                                                tint = tokens.successColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Recientes",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        completedThisWeek.take(3).forEach { done ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onOpenIdea(done) },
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
                        // Project Effort Distribution Donut
                        if (stats.projectBreakdown.isNotEmpty()) {
                            item(key = "projects_donut") {
                                val topProjects = stats.projectBreakdown.take(5)
                                val useMinutes = topProjects.any { it.totalMinutes > 0L }
                                val donutSegs = topProjects.map { item ->
                                    val c = ProjectAccentColors[item.project.colorIndex.toInt().coerceIn(0, ProjectAccentColors.lastIndex)]
                                    val v = if (useMinutes) item.totalMinutes.toFloat() else item.totalIdeas.toFloat()
                                    DonutSegment(
                                        label = item.project.name,
                                        value = v,
                                        color = c,
                                        valueText = if (useMinutes) "${item.totalMinutes}m" else "${item.totalIdeas}"
                                    )
                                }
                                FluidCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    pulseAccent = true,
                                    pulseColor = accent
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = if (useMinutes) "Distribución de tiempo" else "Distribución de ideas",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatsDonutChart(
                                                segments = donutSegs,
                                                centerValue = "${stats.projectBreakdown.size}",
                                                centerLabel = "proyectos",
                                                size = 104.dp,
                                                strokeWidth = 12.dp
                                            )
                                            StatsLegendList(
                                                segments = donutSegs,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (stats.abandonedProjects.isNotEmpty()) {
                            item(key = "abandoned_header") {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = tokens.warningColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Fríos (${stats.abandonedProjects.size})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = tokens.heroTextColor
                                    )
                                }
                            }

                            items(items = stats.abandonedProjects, key = { "abandoned_${it.project.id}" }) { item ->
                                FluidCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(),
                                    accentBorderColor = tokens.warningColor.copy(alpha = 0.55f),
                                    onClick = { onOpenProject(item.project.id) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.project.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${item.daysSinceActivity}d · ${item.pendingIdeas} pend.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "Retomar",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = tokens.onAccentSolid,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(accent)
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (stats.projectBreakdown.isEmpty()) {
                            item(key = "empty_breakdown") {
                                FluidCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Sin proyectos aún.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(20.dp)
                                    )
                                }
                            }
                        } else {
                            val maxMins = stats.projectBreakdown.maxOfOrNull { it.totalMinutes }?.coerceAtLeast(1L) ?: 1L
                            items(items = stats.projectBreakdown, key = { "bar_${it.project.id}" }) { item ->
                                val swatch = ProjectAccentColors[item.project.colorIndex.toInt().coerceIn(0, ProjectAccentColors.lastIndex)]
                                val completionRatio = if (item.totalIdeas > 0) item.completedIdeas.toFloat() / item.totalIdeas.toFloat() else 0f
                                val timeRatio = (item.totalMinutes.toFloat() / maxMins.toFloat()).coerceIn(0.05f, 1f)

                                FluidCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(),
                                    onClick = { onOpenProject(item.project.id) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SageCircularProgressRing(
                                            progress = completionRatio,
                                            size = 44.dp,
                                            strokeWidth = 4.2.dp,
                                            accentColor = swatch
                                        ) {
                                            Text(
                                                text = "${(completionRatio * 100).toInt()}%",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = item.project.name,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "${item.totalMinutes}m",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            StatsCapsuleMeter(
                                                ratio = if (item.totalMinutes == 0L) 0.04f else timeRatio,
                                                color = swatch,
                                                height = 7.dp
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Text(
                                                    text = "${item.completedIdeas} ✓",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tokens.successColor
                                                )
                                                Text(
                                                    text = "${item.pendingIdeas} pend.",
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

                    else -> {
                        item(key = "executive_guidance") {
                            ExecutiveGuidancePanel(
                                brief = executiveBrief,
                                isAiFresh = neuralPulse?.isAiGenerated == true,
                                onAction = onGuidanceAction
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
                                    onOpenSettings = onOpenSettings,
                                    onAutoTagUntagged = onAutoTagUntagged
                                )
                            }
                        }

                        // Compact Gemini Strategic Insight Card
                        item(key = "gemini_digest") {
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
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoAwesome,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Text(
                                                text = "Estrategia IA",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Button(
                                            onClick = onGenerateDigest,
                                            enabled = aiDigestState !is AiInsightState.Loading,
                                            shape = tokens.chipShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = accent,
                                                contentColor = tokens.onAccentSolid
                                            ),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("generate_digest_button")
                                        ) {
                                            if (aiDigestState is AiInsightState.Loading) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(15.dp),
                                                    color = tokens.onAccentSolid,
                                                    strokeWidth = 2.dp
                                                )
                                            } else {
                                                Text("Analizar", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                                            }
                                        }
                                    }

                                    when (aiDigestState) {
                                        is AiInsightState.Idle -> {
                                            Text(
                                                text = "Prioridades y foco sugeridos con Gemini.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        is AiInsightState.Loading -> {
                                            Text(
                                                text = "Analizando…",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        is AiInsightState.Streaming -> {
                                            Text(
                                                text = aiDigestState.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        is AiInsightState.Success -> {
                                            Text(
                                                text = aiDigestState.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        is AiInsightState.Error -> {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = aiDigestState.message,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (aiDigestState.message.contains("Ajustes", ignoreCase = true)) {
                                                    Spacer(Modifier.width(8.dp))
                                                    OutlinedButton(
                                                        onClick = onOpenSettings,
                                                        shape = tokens.buttonShape,
                                                        modifier = Modifier.testTag("digest_open_settings_button")
                                                    ) {
                                                        Text("Ajustes", style = MaterialTheme.typography.labelSmall)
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

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
