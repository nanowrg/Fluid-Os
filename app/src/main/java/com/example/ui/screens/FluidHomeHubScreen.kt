package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ecosystem.DcaPriceAlert
import com.example.data.model.FitFast
import com.example.data.model.HabitItem
import com.example.data.model.IdeaItem
import com.example.data.model.PriorityLevel
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.components.PulsingHaloDot
import com.example.ui.components.rememberSubtlePulse
import com.example.ui.theme.FitTab
import com.example.ui.theme.FluidMiniApp
import com.example.ui.theme.HabitsTab
import com.example.ui.theme.LocalFluidTokens
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@androidx.compose.runtime.Immutable
data class FluidHomeHubData(
    val ideasPendingCount: Int,
    val ideasUrgentCount: Int,
    val priorityIdeas: List<IdeaItem>,
    val activeFast: FitFast?,
    val routineMorningDone: Boolean,
    val routineAfternoonDone: Boolean,
    val waterMl: Long,
    val waterGoalMl: Long,
    val quickWaterPresetMl: Long,
    val habitsDoneToday: Int,
    val habitsScheduledToday: Int,
    val pendingHabitsToday: List<HabitItem>,
    val dcaTotalFormatted: String,
    val dcaPnlFormatted: String,
    val dcaIsProfit: Boolean,
    val dcaHasSampleData: Boolean,
    val triggeredAlerts: List<DcaPriceAlert>,
    val todayDateKey: String
)

/**
 * AMOLED Material Expressive Home Hub displayed when launching Fluid OS.
 * Top: minimalist 2x2 launcher cards for the 4 spaces (DCA last).
 * Bottom: only active/pending essentials right now with quick actions.
 */
@Composable
fun FluidHomeHubScreen(
    data: FluidHomeHubData,
    onOpenMiniApp: (FluidMiniApp, FitTab?, HabitsTab?) -> Unit,
    onOpenIdea: (IdeaItem) -> Unit,
    onToggleHabit: (HabitItem) -> Unit,
    onQuickAddWater: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    val contentPadding = LocalFluidContentPadding.current
    val haptic = LocalHapticFeedback.current
    val dateFmt = remember { SimpleDateFormat("EEEE · d MMM", Locale.forLanguageTag("es-ES")) }
    val dateLabel = remember(data.todayDateKey) { dateFmt.format(Date()).uppercase(Locale.getDefault()) }

    val fitAccent = FluidMiniApp.FIT.accentForTheme(tokens.isDark, tokens.accentSolid)
    val habitsAccent = FluidMiniApp.HABITS.accentForTheme(tokens.isDark, tokens.accentSolid)
    val dcaAccent = FluidMiniApp.DCA.accentForTheme(tokens.isDark, tokens.accentSolid)
    val ideasAccent = FluidMiniApp.IDEAS.accentForTheme(tokens.isDark, tokens.accentSolid)

    val routinePending = !data.routineMorningDone || !data.routineAfternoonDone
    val waterPending = data.waterMl < data.waterGoalMl && data.waterGoalMl > 0L
    val totalImportantCount = remember(data, routinePending, waterPending) {
        (if (data.activeFast != null) 1 else 0) +
            (if (routinePending) 1 else 0) +
            (if (waterPending) 1 else 0) +
            data.pendingHabitsToday.size +
            data.priorityIdeas.size
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("fluid_home_hub_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Minimal Header
        item(key = "hub_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.labelSecondary,
                    letterSpacing = 1.1.sp
                )
                Text(
                    text = "Tus espacios",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.heroTextColor
                )
            }
        }

        // Top 2x2 Minimalist Launcher Grid (DCA strictly last)
        item(key = "hub_app_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HubSpaceCard(
                        app = FluidMiniApp.IDEAS,
                        accent = ideasAccent,
                        metric = "${data.ideasPendingCount} pendientes",
                        secondaryMetric = if (data.ideasUrgentCount > 0) "${data.ideasUrgentCount} prioridad" else "Todo en orden",
                        showPulse = data.ideasUrgentCount > 0,
                        onClick = { onOpenMiniApp(FluidMiniApp.IDEAS, null, null) },
                        modifier = Modifier.weight(1f)
                    )
                    val litersStr = String.format(Locale.US, "%.1fL", data.waterMl / 1000.0)
                    val rDone = (if (data.routineMorningDone) 1 else 0) + (if (data.routineAfternoonDone) 1 else 0)
                    HubSpaceCard(
                        app = FluidMiniApp.FIT,
                        accent = fitAccent,
                        metric = if (data.activeFast != null) "Ayuno activo" else "Rutina $rDone/2",
                        secondaryMetric = "$litersStr · ${String.format(Locale.US, "%.1fL", data.waterGoalMl / 1000.0)}",
                        showPulse = data.activeFast != null,
                        onClick = { onOpenMiniApp(FluidMiniApp.FIT, if (data.activeFast != null) FitTab.FASTING else FitTab.WORKOUT, null) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HubSpaceCard(
                        app = FluidMiniApp.HABITS,
                        accent = habitsAccent,
                        metric = if (data.habitsScheduledToday > 0) {
                            "${data.habitsDoneToday}/${data.habitsScheduledToday} hoy"
                        } else {
                            "Sin hábitos hoy"
                        },
                        secondaryMetric = if (data.pendingHabitsToday.isNotEmpty()) {
                            "${data.pendingHabitsToday.size} por completar"
                        } else if (data.habitsScheduledToday > 0) {
                            "Completados ✓"
                        } else {
                            "Crea un hábito"
                        },
                        showPulse = data.pendingHabitsToday.isNotEmpty(),
                        onClick = { onOpenMiniApp(FluidMiniApp.HABITS, null, HabitsTab.TODAY) },
                        modifier = Modifier.weight(1f)
                    )
                    HubSpaceCard(
                        app = FluidMiniApp.DCA,
                        accent = dcaAccent,
                        metric = data.dcaTotalFormatted,
                        secondaryMetric = buildString {
                            append(data.dcaPnlFormatted)
                            if (data.dcaHasSampleData) append(" · Demo")
                        },
                        showPulse = false,
                        onClick = { onOpenMiniApp(FluidMiniApp.DCA, null, null) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Section Divider Header: Important Items Only
        item(key = "hub_important_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 4.dp, top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Importante ahora",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.heroTextColor
                    )
                    if (totalImportantCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (tokens.isDark) Color.White.copy(alpha = 0.09f)
                                    else Color.Black.copy(alpha = 0.06f)
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "$totalImportantCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.heroTextColor
                            )
                        }
                    }
                }
                if (totalImportantCount > 0) {
                    PulsingHaloDot(color = ideasAccent, dotSize = 6.dp, haloSize = 14.dp)
                }
            }
        }

        if (totalImportantCount == 0) {
            item(key = "hub_all_clear") {
                HubObsidianCard(accent = fitAccent) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(fitAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "Todo al día",
                                tint = fitAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Todo al día por ahora",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.heroTextColor
                            )
                            Text(
                                text = "No tienes ayunos activos ni pendientes urgentes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.labelSecondary
                            )
                        }
                    }
                }
            }
        }

        // 1. Active Fast (Live pulsing timer)
        data.activeFast?.let { fast ->
            item(key = "hub_active_fast_${fast.id}") {
                ActiveFastHubCard(
                    fast = fast,
                    accent = fitAccent,
                    onClick = { onOpenMiniApp(FluidMiniApp.FIT, FitTab.FASTING, null) }
                )
            }
        }

        // 2. Pending Fit Routine (if morning or afternoon not done)
        if (routinePending) {
            item(key = "hub_pending_routine") {
                HubObsidianCard(
                    accent = fitAccent,
                    onClick = { onOpenMiniApp(FluidMiniApp.FIT, FitTab.WORKOUT, null) },
                    testTag = "hub_fit_routine_card"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(fitAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FitnessCenter,
                                contentDescription = "Rutina Fit",
                                tint = fitAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Rutina Fit de hoy",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.heroTextColor
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SessionStatusChip(
                                    label = "Mañana",
                                    done = data.routineMorningDone,
                                    accent = fitAccent
                                )
                                SessionStatusChip(
                                    label = "Tarde",
                                    done = data.routineAfternoonDone,
                                    accent = fitAccent
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Abrir rutina",
                            tint = tokens.labelSecondary
                        )
                    }
                }
            }
        }

        // 4. Water Progress (only while below goal) with 1-tap quick log
        if (waterPending) {
            item(key = "hub_pending_water") {
                val waterProgress = (data.waterMl.toFloat() / data.waterGoalMl.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                val remainingL = String.format(Locale.US, "%.2f L", (data.waterGoalMl - data.waterMl).coerceAtLeast(0L) / 1000.0)
                val presetL = String.format(Locale.US, "+%.2fL", data.quickWaterPresetMl / 1000.0).replace(".00L", "L")
                val waterAccent = if (tokens.isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)

                HubObsidianCard(
                    accent = waterAccent,
                    onClick = { onOpenMiniApp(FluidMiniApp.FIT, FitTab.WATER, null) },
                    testTag = "hub_water_card"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(waterAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WaterDrop,
                                contentDescription = "Hidratación",
                                tint = waterAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Faltan $remainingL de agua",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.heroTextColor
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(waterAccent.copy(alpha = 0.16f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(waterProgress.coerceAtLeast(0.03f))
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(waterAccent)
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onQuickAddWater(data.quickWaterPresetMl)
                            },
                            shape = RoundedCornerShape(50),
                            color = waterAccent.copy(alpha = if (tokens.isDark) 0.22f else 0.14f),
                            border = BorderStroke(0.8.dp, waterAccent.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("hub_quick_water_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "Registrar agua",
                                    tint = waterAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = presetL,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = waterAccent
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Pending Habits Today (direct check-off)
        if (data.pendingHabitsToday.isNotEmpty()) {
            items(data.pendingHabitsToday.take(4), key = { "hub_habit_${it.id}" }) { habit ->
                HubObsidianCard(
                    accent = habitsAccent,
                    onClick = { onOpenMiniApp(FluidMiniApp.HABITS, null, HabitsTab.TODAY) },
                    testTag = "hub_habit_card_${habit.id}"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onToggleHabit(habit)
                                }
                                .testTag("hub_habit_check_${habit.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = "Completar ${habit.name}",
                                tint = habitsAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = habit.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.heroTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Hábito pendiente hoy",
                                style = MaterialTheme.typography.labelSmall,
                                color = habitsAccent.copy(alpha = 0.85f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Abrir hábitos",
                            tint = tokens.labelSecondary
                        )
                    }
                }
            }
            if (data.pendingHabitsToday.size > 4) {
                item(key = "hub_habits_more") {
                    Text(
                        text = "+${data.pendingHabitsToday.size - 4} hábitos más en Hábitos →",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = habitsAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenMiniApp(FluidMiniApp.HABITS, null, HabitsTab.TODAY) }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // 6. High-priority / urgent Ideas
        if (data.priorityIdeas.isNotEmpty()) {
            items(data.priorityIdeas.take(3), key = { "hub_idea_${it.id}" }) { idea ->
                val priColor = when (idea.priority) {
                    PriorityLevel.URGENT -> tokens.priorityUrgentColor
                    PriorityLevel.HIGH -> tokens.priorityHighColor
                    else -> ideasAccent
                }
                HubObsidianCard(
                    accent = priColor,
                    onClick = { onOpenIdea(idea) },
                    testTag = "hub_idea_card_${idea.id}"
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(priColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lightbulb,
                                contentDescription = "Idea prioritaria",
                                tint = priColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = idea.title.ifBlank { idea.rawText },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.heroTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(if (idea.priority == PriorityLevel.URGENT) "Urgente" else "Alta prioridad")
                                    if (idea.projectName.isNotBlank()) append(" · ${idea.projectName}")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = priColor.copy(alpha = 0.90f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Ver idea",
                            tint = tokens.labelSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HubSpaceCard(
    app: FluidMiniApp,
    accent: Color,
    metric: String,
    secondaryMetric: String,
    showPulse: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "hubCardScale_${app.id}"
    )
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                if (tokens.isDark) Color(0xFF0A0A0E) else Color.White.copy(alpha = 0.92f)
            )
            .drawWithCache {
                val aura = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = if (tokens.isDark) 0.24f else 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.90f, size.height * 0.10f),
                    radius = size.maxDimension * 0.85f
                )
                onDrawBehind {
                    drawRect(brush = aura)
                }
            }
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = if (tokens.isDark) 0.42f else 0.28f),
                        if (tokens.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(14.dp)
            .testTag("hub_space_card_${app.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(accent.copy(alpha = if (tokens.isDark) 0.18f else 0.14f))
                        .border(0.8.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = app.icon,
                        contentDescription = app.displayName,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (showPulse) {
                    PulsingHaloDot(color = accent, dotSize = 7.dp, haloSize = 16.dp)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = app.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.heroTextColor
                )
                Text(
                    text = metric,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = secondaryMetric,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.labelSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ActiveFastHubCard(
    fast: FitFast,
    accent: Color,
    onClick: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(fast.id, fast.active) {
        while (fast.active) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val elapsedMs = (nowMillis - fast.startMillis).coerceAtLeast(0L)
    val totalSec = elapsedMs / 1000L
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    val targetMs = (fast.targetHours.coerceAtLeast(1L) * 3_600_000L).toFloat()
    val progress = (elapsedMs.toFloat() / targetMs).coerceIn(0f, 1f)
    val pulse = rememberSubtlePulse(minScale = 0.85f, maxScale = 1.0f, durationMillis = 1900, label = "fastHubPulse")
    val phaseLabel = when {
        h < 4 -> "Digestión"
        h < 12 -> "Quema glucógeno"
        h < 16 -> "Cetosis inicial"
        h < 24 -> "Autofagia activa"
        else -> "Cetosis profunda"
    }

    HubObsidianCard(
        accent = accent,
        borderAlpha = if (tokens.isDark) 0.45f * pulse + 0.12f else 0.35f,
        onClick = onClick,
        testTag = "hub_active_fast_card"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = "Ayuno en curso",
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ayuno en curso",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.heroTextColor
                            )
                            PulsingHaloDot(color = accent, dotSize = 6.dp, haloSize = 13.dp)
                        }
                        Text(
                            text = "$phaseLabel · Meta ${fast.targetHours}h",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                }
                Text(
                    text = String.format(Locale.US, "%02d:%02d:%02d", h, m, s),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.heroTextColor
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceAtLeast(0.03f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(accent.copy(alpha = 0.72f), accent)
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun SessionStatusChip(
    label: String,
    done: Boolean,
    accent: Color
) {
    val tokens = LocalFluidTokens.current
    val bg by animateColorAsState(
        targetValue = if (done) accent.copy(alpha = 0.22f)
        else if (tokens.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f),
        animationSpec = tween(180),
        label = "sessionChipBg"
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(
                width = 0.7.dp,
                color = if (done) accent.copy(alpha = 0.55f) else Color.Transparent,
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = if (done) "$label ✓" else "$label · Pendiente",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (done) accent else tokens.labelSecondary
        )
    }
}

@Composable
private fun HubObsidianCard(
    accent: Color,
    borderAlpha: Float? = null,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    content: @Composable () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val shape = RoundedCornerShape(22.dp)
    val resolvedBorderAlpha = borderAlpha ?: if (tokens.isDark) 0.24f else 0.18f

    Surface(
        shape = shape,
        color = if (tokens.isDark) Color(0xFF0A0A0E) else Color.White.copy(alpha = 0.92f),
        border = BorderStroke(0.85.dp, accent.copy(alpha = resolvedBorderAlpha)),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .then(
                if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier
            )
    ) {
        content()
    }
}
