package com.example.ui.screens.fit

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.fit.FitRoutinePresets
import com.example.data.fit.FixedRoutinePreset
import com.example.data.fit.RoutineSession
import com.example.data.model.FitRoutineLog
import com.example.data.model.todayDateKey
import com.example.ui.components.CalendarHeatmapCard
import com.example.ui.components.FluidCard
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.theme.LocalFluidTokens
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

@Composable
fun FitRoutineTab(
    routineLogs: List<FitRoutineLog>,
    accentColor: Color,
    onToggleSession: (dateKey: String, routineId: String, isMorning: Boolean) -> Unit
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val contentPadding = LocalFluidContentPadding.current
    val todayKey = remember { todayDateKey() }

    var selectedDateKey by remember { mutableStateOf(todayKey) }
    var readerRoutinePair by remember { mutableStateOf<Pair<FixedRoutinePreset, Boolean>?>(null) }

    val scheduledRoutine = remember(selectedDateKey) { FitRoutinePresets.scheduledForDateKey(selectedDateKey) }
    val dayName = remember(selectedDateKey) { FitRoutinePresets.dayNameSpanish(selectedDateKey) }
    val dayLog = remember(routineLogs, selectedDateKey) { routineLogs.firstOrNull { it.dateKey == selectedDateKey } }

    val intensityMap = remember(routineLogs) {
        routineLogs.associate { log ->
            val score = when {
                log.morningDone && log.afternoonDone -> 1f
                log.morningDone || log.afternoonDone -> 0.5f
                else -> 0f
            }
            log.dateKey to score
        }
    }

    val totalSessionsDone = remember(routineLogs) {
        routineLogs.sumOf { (if (it.morningDone) 1 else 0) + (if (it.afternoonDone) 1 else 0) }
    }
    val morningDoneTotal = remember(routineLogs) { routineLogs.count { it.morningDone } }
    val afternoonDoneTotal = remember(routineLogs) { routineLogs.count { it.afternoonDone } }
    val fullDaysCount = remember(routineLogs) { routineLogs.count { it.morningDone && it.afternoonDone } }
    val currentStreak = remember(routineLogs) { computeRoutineStreak(routineLogs) }
    val thisMonthPrefix = remember(todayKey) { todayKey.take(7) }
    val monthCompletedDays = remember(routineLogs, thisMonthPrefix) {
        routineLogs.count { it.dateKey.startsWith(thisMonthPrefix) && (it.morningDone || it.afternoonDone) }
    }
    val bestStreak = remember(routineLogs) {
        val doneKeys = routineLogs.filter { it.morningDone || it.afternoonDone }.map { it.dateKey }.sorted()
        var best = 0
        var run = 0
        var prevCal: Calendar? = null
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
        doneKeys.forEach { dk ->
            val d = runCatching { fmt.parse(dk) }.getOrNull() ?: return@forEach
            val c = Calendar.getInstance().apply { time = d }
            val isNextDay = prevCal != null && ((c.timeInMillis - prevCal!!.timeInMillis) in 70_000_000L..100_000_000L)
            run = if (isNextDay) run + 1 else 1
            if (run > best) best = run
            prevCal = c
        }
        best.coerceAtLeast(currentStreak)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Rutina híbrida",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.heroTextColor
                )
                Text(
                    text = if (scheduledRoutine != null) {
                        "$dayName ($selectedDateKey) · ${scheduledRoutine.shortLabel}"
                    } else {
                        "$dayName ($selectedDateKey) · Descanso activo"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.labelSecondary
                )
            }
        }

        // Compact Neon Hero Card: 0/2 · 1/2 · 2/2 + Side-by-side Mañana & Tarde buttons
        item {
            if (scheduledRoutine != null) {
                val mDone = dayLog?.morningDone == true
                val aDone = dayLog?.afternoonDone == true
                val doneCount = (if (mDone) 1 else 0) + (if (aDone) 1 else 0)
                val prog by animateFloatAsState(targetValue = doneCount / 2f, label = "routineHeroProg")
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FluidCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 0.9.dp,
                                color = accentColor.copy(alpha = if (doneCount == 2) 0.55f else 0.28f),
                                shape = RoundedCornerShape(24.dp)
                            )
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = scheduledRoutine.shortLabel.uppercase(Locale.getDefault()),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor
                                    )
                                    Text(
                                        text = scheduledRoutine.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(accentColor.copy(alpha = 0.16f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "$doneCount/2",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { prog },
                                color = accentColor,
                                trackColor = accentColor.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleSession(selectedDateKey, scheduledRoutine.id, true)
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (mDone) accentColor else accentColor.copy(alpha = 0.14f),
                                        contentColor = if (mDone) Color.Black else accentColor
                                    ),
                                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 10.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("fit_routine_quick_morning")
                                ) {
                                    Icon(Icons.Outlined.WbSunny, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (mDone) "Mañana ✓" else "Mañana", fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleSession(selectedDateKey, scheduledRoutine.id, false)
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (aDone) accentColor else accentColor.copy(alpha = 0.14f),
                                        contentColor = if (aDone) Color.Black else accentColor
                                    ),
                                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 10.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("fit_routine_quick_afternoon")
                                ) {
                                    Icon(Icons.Outlined.WbTwilight, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (aDone) "Tarde ✓" else "Tarde", fontWeight = FontWeight.Bold)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TextButton(
                                    onClick = { readerRoutinePair = scheduledRoutine to true },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Outlined.MenuBook, null, Modifier.size(16.dp), tint = accentColor)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Leer Mañana", color = accentColor, style = MaterialTheme.typography.labelMedium)
                                }
                                TextButton(
                                    onClick = { readerRoutinePair = scheduledRoutine to false },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Outlined.MenuBook, null, Modifier.size(16.dp), tint = accentColor)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Leer Tarde", color = accentColor, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            } else {
                FluidCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Domingo · Recuperación activa",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        Text(
                            text = "Caminata ligera, movilidad suave e hidratación. Puedes consultar tus 3 rutinas abajo en cualquier momento.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.labelSecondary
                        )
                    }
                }
            }
        }

        // 3-KPI Quick Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RoutineStatChip("Racha actual", "$currentStreak d", accentColor, Modifier.weight(1f))
                RoutineStatChip("Este mes", "$monthCompletedDays d", accentColor, Modifier.weight(1f))
                RoutineStatChip("Mejor racha", "$bestStreak d", accentColor, Modifier.weight(1f))
            }
        }

        // Own Calendar Heatmap
        item {
            CalendarHeatmapCard(
                title = "Calendario de rutinas",
                intensityByDateKey = intensityMap,
                accentColor = accentColor,
                selectedDateKey = selectedDateKey,
                onSelectDate = { selectedDateKey = it },
                testTagPrefix = "fit_routine_heatmap"
            )
        }

        // Quick library to read all 3 fixed routines full-screen
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Tus 3 rutinas fijas",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(FitRoutinePresets.allRoutines, key = { it.id }) { preset ->
                        val isTodayPreset = scheduledRoutine?.id == preset.id
                        FluidCard(
                            modifier = Modifier
                                .width(220.dp)
                                .clickable { readerRoutinePair = preset to true }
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
                                    Text(
                                        text = preset.shortLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isTodayPreset) accentColor else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isTodayPreset) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(accentColor.copy(alpha = 0.16f))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "Hoy",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accentColor,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = preset.daysLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.labelSecondary
                                )
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Summary breakdown
        item {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sesiones: $totalSessionsDone · Días 2/2: $fullDaysCount",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "AM $morningDoneTotal · PM $afternoonDoneTotal",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    readerRoutinePair?.let { (preset, startWithMorning) ->
        val isScheduledForSelectedDay = scheduledRoutine?.id == preset.id
        FullScreenRoutineReaderDialog(
            preset = preset,
            initialMorning = startWithMorning,
            accentColor = accentColor,
            morningDone = dayLog?.morningDone == true && isScheduledForSelectedDay,
            afternoonDone = dayLog?.afternoonDone == true && isScheduledForSelectedDay,
            canToggleCompletion = isScheduledForSelectedDay,
            onToggleComplete = { isMorning ->
                if (isScheduledForSelectedDay) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleSession(selectedDateKey, preset.id, isMorning)
                }
            },
            onDismiss = { readerRoutinePair = null }
        )
    }
}

@Composable
private fun SessionCompletionCard(
    badge: String,
    title: String,
    subtitle: String,
    completed: Boolean,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onToggle: () -> Unit,
    onRead: () -> Unit,
    testTag: String
) {
    val tokens = LocalFluidTokens.current
    FluidCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (completed) Modifier.border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                else Modifier
            )
            .testTag(testTag)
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
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = if (completed) 0.22f else 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, null, tint = accentColor, modifier = Modifier.size(18.dp))
                    }
                    Column {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2
                        )
                    }
                }
                IconButton(onClick = onToggle) {
                    Icon(
                        imageVector = if (completed) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = if (completed) "Completada" else "Marcar completada",
                        tint = if (completed) accentColor else tokens.labelSecondary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.labelSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onRead,
                    shape = RoundedCornerShape(50),
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.MenuBook, null, tint = accentColor, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Ver completa",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor
                        )
                    }
                }
                Button(
                    onClick = onToggle,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (completed) accentColor.copy(alpha = 0.2f) else accentColor,
                        contentColor = if (completed) accentColor else Color.White
                    ),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(if (completed) "Hecha ✓" else "Completar")
                }
            }
        }
    }
}

@Composable
private fun RoutineStatChip(label: String, value: String, accentColor: Color, modifier: Modifier = Modifier) {
    val tokens = LocalFluidTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(accentColor.copy(alpha = if (tokens.isDark) 0.14f else 0.08f))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.labelSecondary
        )
    }
}

@Composable
private fun FullScreenRoutineReaderDialog(
    preset: FixedRoutinePreset,
    initialMorning: Boolean,
    accentColor: Color,
    morningDone: Boolean,
    afternoonDone: Boolean,
    canToggleCompletion: Boolean,
    onToggleComplete: (isMorning: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    var showMorning by remember(preset.id, initialMorning) { mutableStateOf(initialMorning) }
    val session: RoutineSession = if (showMorning) preset.morning else preset.afternoon
    val isDone = if (showMorning) morningDone else afternoonDone

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${preset.shortLabel} · ${preset.daysLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = preset.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Cerrar")
                    }
                }

                // Segmented Mañana / Tarde switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (tokens.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(true to "Mañana", false to "Tarde").forEach { (isM, label) ->
                        val selected = showMorning == isM
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) accentColor else Color.Transparent)
                                .clickable { showMorning = isM },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Integrated rest / stopwatch timer bar
                RoutineTimerBar(
                    accentColor = accentColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = session.subtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.labelSecondary
                        )
                    }

                    items(session.exercises) { ex ->
                        FluidCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = ex.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(accentColor.copy(alpha = 0.16f))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = ex.volume,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = accentColor
                                        )
                                    }
                                }
                                Text(
                                    text = ex.instruction,
                                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }

                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(accentColor.copy(alpha = 0.12f))
                                .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                                .padding(16.dp)
                        ) {
                            Text(
                                text = session.closingNote,
                                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    if (canToggleCompletion) {
                        Button(
                            onClick = { onToggleComplete(showMorning) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            Text(
                                text = if (isDone) "Completada ✓ (tocar para desmarcar)" else "Marcar ${if (showMorning) "Mañana" else "Tarde"} completada",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(accentColor.copy(alpha = 0.12f))
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Solo lectura · Programada para ${preset.daysLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineTimerBar(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val presets = remember { listOf(30, 45, 60, 90, 120) }

    var isStopwatch by remember { mutableStateOf(false) }
    var presetSeconds by remember { mutableIntStateOf(60) }
    var remainingSeconds by remember { mutableIntStateOf(60) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    var isRunning by remember { mutableStateOf(false) }
    var finishedPulse by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning, isStopwatch, presetSeconds) {
        while (isRunning) {
            delay(1000L)
            if (isStopwatch) {
                elapsedSeconds++
            } else {
                if (remainingSeconds > 1) {
                    remainingSeconds--
                } else {
                    remainingSeconds = 0
                    isRunning = false
                    finishedPulse = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (isStopwatch) {
            ((elapsedSeconds % 60L) / 60f).coerceIn(0f, 1f)
        } else {
            (remainingSeconds.toFloat() / presetSeconds.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        },
        label = "routineTimerProgress"
    )

    val displayTime = if (isStopwatch) {
        String.format(Locale.US, "%02d:%02d", elapsedSeconds / 60L, elapsedSeconds % 60L)
    } else {
        String.format(Locale.US, "%02d:%02d", remainingSeconds / 60, remainingSeconds % 60)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (finishedPulse) accentColor.copy(alpha = 0.24f)
                else if (tokens.isDark) Color.White.copy(alpha = 0.06f)
                else accentColor.copy(alpha = 0.08f)
            )
            .border(
                1.dp,
                if (isRunning || finishedPulse) accentColor.copy(alpha = 0.55f) else accentColor.copy(alpha = 0.18f),
                RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("fit_routine_timer_bar"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.Timer, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                Column {
                    Text(
                        text = if (isStopwatch) "CRONÓMETRO" else if (finishedPulse) "¡TIEMPO!" else "DESCANSO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Text(
                        text = displayTime,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            isRunning = false
                            finishedPulse = false
                            isStopwatch = !isStopwatch
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isStopwatch) "Descanso" else "Crono",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )
                }
                IconButton(
                    onClick = {
                        isRunning = false
                        finishedPulse = false
                        if (isStopwatch) elapsedSeconds = 0L else remainingSeconds = presetSeconds
                    },
                    modifier = Modifier.testTag("fit_routine_timer_reset")
                ) {
                    Icon(Icons.Outlined.Replay, contentDescription = "Reiniciar temporizador", tint = tokens.labelSecondary)
                }
                Surface(
                    onClick = {
                        finishedPulse = false
                        if (!isStopwatch && remainingSeconds <= 0) remainingSeconds = presetSeconds
                        isRunning = !isRunning
                    },
                    shape = CircleShape,
                    color = accentColor,
                    modifier = Modifier.size(48.dp).testTag("fit_routine_timer_play_pause")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = if (isRunning) "Pausar" else "Iniciar",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            color = accentColor,
            trackColor = accentColor.copy(alpha = 0.16f),
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50))
        )

        if (!isStopwatch) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(presets) { secs ->
                    val selected = presetSeconds == secs
                    Box(
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) accentColor else accentColor.copy(alpha = 0.12f))
                            .clickable {
                                isRunning = false
                                finishedPulse = false
                                presetSeconds = secs
                                remainingSeconds = secs
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${secs}s",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else accentColor
                        )
                    }
                }
            }
        }
    }
}

private fun computeRoutineStreak(logs: List<FitRoutineLog>): Int {
    val activeDates = logs.filter { it.morningDone || it.afternoonDone }.map { it.dateKey }.toSet()
    val cal = Calendar.getInstance()
    var streak = 0
    for (i in 0 until 365) {
        val key = todayDateKey(cal.timeInMillis)
        if (activeDates.contains(key)) {
            streak++
        } else if (i > 0 && cal.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY) {
            break
        }
        cal.add(Calendar.DAY_OF_YEAR, -1)
    }
    return streak
}
