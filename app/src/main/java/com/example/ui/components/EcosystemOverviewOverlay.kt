package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.SmokeFree
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.FitTab
import com.example.ui.theme.FluidMiniApp
import com.example.ui.theme.LocalFluidTokens
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@androidx.compose.runtime.Immutable
data class DailyCrossMetricDay(
    val label: String,
    val ideasRatio: Float,
    val fitRatio: Float,
    val habitsRatio: Float
)

@androidx.compose.runtime.Immutable
data class EcosystemDashboardData(
    val ideasPending: Int = 0,
    val ideasUrgent: Int = 0,
    val topIdeaTitle: String? = null,
    val fastingActive: Boolean = false,
    val fastingStartMillis: Long = 0L,
    val fastingTargetHours: Long = 16L,
    val waterMl: Long = 0L,
    val waterGoalMl: Long = 2500L,
    val routineMorningDone: Boolean = false,
    val routineAfternoonDone: Boolean = false,
    val smokeFreeDays: Int = 0,
    val habitsDoneToday: Int = 0,
    val habitsScheduledToday: Int = 0,
    val habitsBestStreak: Int = 0,
    val dcaTotalFormatted: String = "$0",
    val dcaPnlFormatted: String = "+$0",
    val dcaIsProfit: Boolean = true,
    val dcaActiveAlertsCount: Int = 0,
    val dcaHasSampleData: Boolean = false,
    val overallScorePercent: Int = 0,
    val weekSeries: List<DailyCrossMetricDay> = emptyList()
)

/**
 * Full-screen cross-ecosystem overview panel shown on app launch (replacing the old energy check-in modal)
 * and re-openable anytime from the Fluid OS app switcher.
 */
@Composable
fun EcosystemOverviewOverlay(
    data: EcosystemDashboardData,
    onJumpToMiniApp: (FluidMiniApp, FitTab?) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(data.fastingActive) {
        while (data.fastingActive) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Buenos días"
            in 12..18 -> "Buenas tardes"
            else -> "Buenas noches"
        }
    }
    val dateLabel = remember {
        com.example.util.DateFormats.formatDayMonthEs(Date())
            .replaceFirstChar { it.uppercase() }
    }

    val ideasAccent = FluidMiniApp.IDEAS.accentForTheme(tokens.isDark, tokens.accentSolid)
    val fitAccent = FluidMiniApp.FIT.accentForTheme(tokens.isDark, tokens.accentSolid)
    val habitsAccent = FluidMiniApp.HABITS.accentForTheme(tokens.isDark, tokens.accentSolid)
    val dcaAccent = FluidMiniApp.DCA.accentForTheme(tokens.isDark, tokens.accentSolid)

    val animatedScore by animateFloatAsState(
        targetValue = (data.overallScorePercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "ecoScoreAnim"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (tokens.isDark) {
                            listOf(
                                Color(0xFF0E121B),
                                Color(0xFF0A0D14),
                                Color(0xFF130F21)
                            )
                        } else {
                            listOf(
                                Color(0xFFF3F6FC),
                                Color(0xFFF8F9FD),
                                Color(0xFFF3EEFF)
                            )
                        }
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("ecosystem_overview_overlay")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FLUID OS · RESUMEN DEL DÍA",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                            color = tokens.labelSecondary
                        )
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.labelSecondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("ecosystem_overview_close")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Cerrar panel",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Global Ecosystem Score Card
                    item(key = "eco_score_hero") {
                        FluidCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(86.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val stroke = 9.dp.toPx()
                                        drawArc(
                                            color = Color.Gray.copy(alpha = 0.18f),
                                            startAngle = 0f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                                        )
                                        drawArc(
                                            brush = Brush.sweepGradient(
                                                listOf(ideasAccent, fitAccent, habitsAccent, dcaAccent, ideasAccent)
                                            ),
                                            startAngle = -90f,
                                            sweepAngle = 360f * animatedScore,
                                            useCenter = false,
                                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "${data.overallScorePercent}%",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Hoy",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.labelSecondary
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Pulso del ecosistema",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when {
                                            data.overallScorePercent >= 80 -> "Día sobresaliente en todas tus áreas."
                                            data.overallScorePercent >= 50 -> "Buen ritmo. Mantén el enfoque en lo pendiente."
                                            else -> "Un paso en cada mini-app impulsa tu día."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.labelSecondary
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MiniLegendChip("Ideas", ideasAccent)
                                        MiniLegendChip("Fit", fitAccent)
                                        MiniLegendChip("Hábitos", habitsAccent)
                                    }
                                }
                            }
                        }
                    }

                    // 2x2 Mini-App Live Cards
                    item(key = "eco_grid_top") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OverviewAppTile(
                                icon = Icons.Outlined.Lightbulb,
                                title = "Ideas",
                                accent = ideasAccent,
                                primaryStat = "${data.ideasPending}",
                                secondaryStat = if (data.ideasUrgent > 0) "${data.ideasUrgent} urgentes" else "pendientes",
                                footer = data.topIdeaTitle ?: "Bandeja despejada",
                                modifier = Modifier.weight(1f),
                                testTag = "eco_tile_ideas",
                                onClick = { onJumpToMiniApp(FluidMiniApp.IDEAS, null) }
                            )
                            OverviewAppTile(
                                icon = Icons.Outlined.Loop,
                                title = "Hábitos",
                                accent = habitsAccent,
                                primaryStat = "${data.habitsDoneToday}/${data.habitsScheduledToday}",
                                secondaryStat = "hoy · 🔥 ${data.habitsBestStreak}d",
                                footer = if (data.habitsScheduledToday > 0 && data.habitsDoneToday >= data.habitsScheduledToday) {
                                    "¡Todos cumplidos!"
                                } else {
                                    "Racha activa"
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "eco_tile_habits",
                                onClick = { onJumpToMiniApp(FluidMiniApp.HABITS, null) }
                            )
                        }
                    }

                    // Fit Unified Status Card
                    item(key = "eco_fit_card") {
                        val waterPct = if (data.waterGoalMl > 0L) {
                            (data.waterMl.toFloat() / data.waterGoalMl.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        val fastingText = if (data.fastingActive && data.fastingStartMillis > 0L) {
                            val elapsed = (nowMillis - data.fastingStartMillis).coerceAtLeast(0L)
                            val h = elapsed / 3_600_000L
                            val m = (elapsed % 3_600_000L) / 60_000L
                            "${h}h ${m}m / ${data.fastingTargetHours}h"
                        } else {
                            "Sin ayuno"
                        }
                        val routineCount = (if (data.routineMorningDone) 1 else 0) + (if (data.routineAfternoonDone) 1 else 0)

                        FluidCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onJumpToMiniApp(FluidMiniApp.FIT, FitTab.WORKOUT) }
                                .testTag("eco_tile_fit")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(fitAccent.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Outlined.FitnessCenter, null, tint = fitAccent, modifier = Modifier.size(18.dp))
                                        }
                                        Text(
                                            text = "Fit",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                        contentDescription = "Abrir Fit",
                                        tint = fitAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FitQuickChip(
                                        icon = Icons.Outlined.Timer,
                                        label = "Ayuno",
                                        value = fastingText,
                                        accent = fitAccent,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onJumpToMiniApp(FluidMiniApp.FIT, FitTab.FASTING) }
                                    )
                                    FitQuickChip(
                                        icon = Icons.Outlined.CheckCircle,
                                        label = "Rutina",
                                        value = "$routineCount/2 hoy",
                                        accent = fitAccent,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onJumpToMiniApp(FluidMiniApp.FIT, FitTab.WORKOUT) }
                                    )
                                    FitQuickChip(
                                        icon = Icons.Outlined.SmokeFree,
                                        label = "Sin humo",
                                        value = "${data.smokeFreeDays} d",
                                        accent = fitAccent,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onJumpToMiniApp(FluidMiniApp.FIT, FitTab.SMOKE_FREE) }
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onJumpToMiniApp(FluidMiniApp.FIT, FitTab.WATER) },
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.WaterDrop, null, tint = Color(0xFF38BDF8), modifier = Modifier.size(15.dp))
                                            Text("Hidratación", style = MaterialTheme.typography.labelMedium, color = tokens.labelSecondary)
                                        }
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "%.2fL / %.1fL",
                                                data.waterMl / 1000.0,
                                                data.waterGoalMl / 1000.0
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { waterPct },
                                        color = Color(0xFF38BDF8),
                                        trackColor = Color(0xFF38BDF8).copy(alpha = 0.16f),
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier.fillMaxWidth().height(7.dp)
                                    )
                                }
                            }
                        }
                    }

                    // DCA Live Card
                    item(key = "eco_dca_card") {
                        val pnlColor = if (data.dcaIsProfit) Color(0xFF22C55E) else Color(0xFFEF4444)
                        Surface(
                            onClick = { onJumpToMiniApp(FluidMiniApp.DCA, null) },
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        if (tokens.isDark) {
                                            listOf(Color(0xFF2D165E), Color(0xFF16102A))
                                        } else {
                                            listOf(Color(0xFFEDE9FE), Color(0xFFF5F3FF))
                                        }
                                    )
                                )
                                .border(1.dp, dcaAccent.copy(alpha = 0.32f), RoundedCornerShape(24.dp))
                                .testTag("eco_tile_dca")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(dcaAccent.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.AccountBalanceWallet, null, tint = dcaAccent, modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (data.dcaHasSampleData) "DCA Ledger · Demo" else "DCA Ledger",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tokens.labelSecondary
                                    )
                                    Text(
                                        text = data.dcaTotalFormatted,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = data.dcaPnlFormatted,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = pnlColor
                                    )
                                    if (data.dcaActiveAlertsCount > 0) {
                                        Text(
                                            text = "${data.dcaActiveAlertsCount} alerta(s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = dcaAccent
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 7-Day Cross-Ecosystem Comparison Chart
                    item(key = "eco_week_chart") {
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
                                        text = "Últimos 7 días comparados",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MiniLegendChip("I", ideasAccent)
                                        MiniLegendChip("F", fitAccent)
                                        MiniLegendChip("H", habitsAccent)
                                    }
                                }
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(104.dp)
                                ) {
                                    val days = data.weekSeries
                                    if (days.isEmpty()) return@Canvas
                                    val groupWidth = size.width / days.size
                                    val barW = (groupWidth * 0.2f).coerceAtLeast(5.dp.toPx())
                                    val gap = 2.5.dp.toPx()
                                    val maxBarH = size.height - 8.dp.toPx()

                                    days.forEachIndexed { i, day ->
                                        val cx = groupWidth * i + groupWidth / 2f
                                        val ratios = listOf(
                                            day.ideasRatio to ideasAccent,
                                            day.fitRatio to fitAccent,
                                            day.habitsRatio to habitsAccent
                                        )
                                        ratios.forEachIndexed { j, (ratio, col) ->
                                            val left = cx + (j - 1) * (barW + gap) - barW / 2f
                                            drawRoundRect(
                                                color = col.copy(alpha = 0.12f),
                                                topLeft = Offset(left, 0f),
                                                size = Size(barW, maxBarH),
                                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                            )
                                            val h = (maxBarH * ratio.coerceIn(0f, 1f)).coerceAtLeast(if (ratio > 0f) 5.dp.toPx() else 0f)
                                            if (h > 0f) {
                                                drawRoundRect(
                                                    color = col,
                                                    topLeft = Offset(left, maxBarH - h),
                                                    size = Size(barW, h),
                                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    data.weekSeries.forEach { d ->
                                        Text(
                                            text = d.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.labelSecondary,
                                            modifier = Modifier.weight(1f),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Primary CTA
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accentSolid),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("ecosystem_overview_enter_button")
                    ) {
                        Text(
                            text = "Entrar a Fluid OS",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.onAccentSolid
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = tokens.onAccentSolid,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewAppTile(
    icon: ImageVector,
    title: String,
    accent: Color,
    primaryStat: String,
    secondaryStat: String,
    footer: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    FluidCard(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Text(
                text = primaryStat,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = secondaryStat,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.labelSecondary
            )
            Text(
                text = footer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FitQuickChip(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = if (tokens.isDark) 0.13f else 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.labelSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniLegendChip(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalFluidTokens.current.labelSecondary
        )
    }
}
