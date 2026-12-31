package com.example.ui.screens.habits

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ecosystem.HabitSchedulePref
import com.example.data.model.HabitItem
import com.example.data.model.HabitLog
import com.example.data.model.todayDateKey
import com.example.ui.components.CalendarHeatmapCard
import com.example.ui.components.FluidCard
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.theme.FluidMiniApp
import com.example.ui.theme.HabitsTab
import com.example.ui.theme.LocalFluidTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val HABIT_COLORS = listOf(
    Color(0xFF5856D6), Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEC4899),
    Color(0xFF3B82F6), Color(0xFF8B5CF6), Color(0xFF14B8A6), Color(0xFFEF4444)
)

private val WEEKDAY_OPTIONS = listOf(
    Calendar.MONDAY to "L",
    Calendar.TUESDAY to "M",
    Calendar.WEDNESDAY to "X",
    Calendar.THURSDAY to "J",
    Calendar.FRIDAY to "V",
    Calendar.SATURDAY to "S",
    Calendar.SUNDAY to "D"
)

@Composable
fun HabitsScreen(
    selectedTab: HabitsTab,
    habits: List<HabitItem>,
    logs: List<HabitLog>,
    habitSchedules: Map<String, HabitSchedulePref> = emptyMap(),
    habitNotes: Map<String, String> = emptyMap(),
    onSaveHabitNote: (habitId: String, dateKey: String, note: String) -> Unit = { _, _, _ -> },
    onAddHabit: (name: String, colorIndex: Int, targetPerWeek: Int, timeOfDay: String) -> Unit,
    onUpdateHabit: (HabitItem, name: String, colorIndex: Int, targetPerWeek: Int, timeOfDay: String, archived: Boolean) -> Unit,
    onDeleteHabit: (HabitItem) -> Unit,
    onToggleHabitForDate: (habitId: String, dateKey: String) -> Unit
) {
    val accent = FluidMiniApp.HABITS.resolvedAccent()
    val contentPadding = LocalFluidContentPadding.current
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val todayKey = com.example.ui.components.rememberTodayDateKey()
    val todayDayOfWeek = remember(todayKey) {
        val cal = Calendar.getInstance()
        com.example.util.DateFormats.parseIsoDate(todayKey)?.let { cal.time = it }
        cal.get(Calendar.DAY_OF_WEEK)
    }

    var lastTodayKey by remember { mutableStateOf(todayKey) }
    var showHabitDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitItem?>(null) }
    var noteDialogTarget by remember { mutableStateOf<Pair<HabitItem, String>?>(null) }
    var selectedStatusFilter by remember { mutableStateOf("ALL") } // PENDING | DONE | ALL
    var selectedDateKey by remember { mutableStateOf(todayKey) }
    LaunchedEffect(todayKey) {
        if (selectedDateKey == lastTodayKey) {
            selectedDateKey = todayKey
        }
        lastTodayKey = todayKey
    }
    var heatmapHabitId by remember { mutableStateOf<String?>(null) }
    var statsRangeDays by remember { mutableIntStateOf(7) }

    val activeHabits = remember(habits) { habits.filter { !it.archived } }
    val doneKeysByHabit = remember(logs) {
        logs.asSequence()
            .filter { it.completed }
            .groupBy({ it.habitId }, { it.dateKey })
            .mapValues { it.value.toSet() }
    }
    val streaksByHabitId = remember(activeHabits, doneKeysByHabit, habitSchedules, todayKey) {
        activeHabits.associate { h ->
            val sched = habitSchedules[h.id] ?: HabitSchedulePref()
            val done = doneKeysByHabit[h.id].orEmpty()
            h.id to (computeHabitStreakFromSet(done, sched) to computeBestHabitStreakFromSet(done, sched))
        }
    }

    when (selectedTab) {
        HabitsTab.TODAY -> {
            val scheduledToday = remember(activeHabits, habitSchedules, todayDayOfWeek) {
                activeHabits.filter { (habitSchedules[it.id] ?: HabitSchedulePref()).isScheduledOn(todayDayOfWeek) }
            }
            val doneTodayCount = remember(scheduledToday, doneKeysByHabit, todayKey) {
                scheduledToday.count { h -> doneKeysByHabit[h.id]?.contains(todayKey) == true }
            }
            val totalScheduled = scheduledToday.size
            val todayPct = if (totalScheduled == 0) 0f else (doneTodayCount.toFloat() / totalScheduled.toFloat()).coerceIn(0f, 1f)
            val pendingTodayCount = (totalScheduled - doneTodayCount).coerceAtLeast(0)

            val filtered = remember(activeHabits, selectedStatusFilter, doneKeysByHabit, todayKey) {
                when (selectedStatusFilter) {
                    "PENDING" -> activeHabits.filter { doneKeysByHabit[it.id]?.contains(todayKey) != true }
                    "DONE" -> activeHabits.filter { doneKeysByHabit[it.id]?.contains(todayKey) == true }
                    else -> activeHabits
                }
            }
            val groupedSections = remember(filtered) {
                val morning = filtered.filter { it.timeOfDay == "MORNING" }
                val afternoonNight = filtered.filter { it.timeOfDay == "AFTERNOON" || it.timeOfDay == "NIGHT" || it.timeOfDay == "EVENING" }
                val anyTime = filtered.filter { it.timeOfDay != "MORNING" && it.timeOfDay != "AFTERNOON" && it.timeOfDay != "NIGHT" && it.timeOfDay != "EVENING" }
                buildList {
                    if (morning.isNotEmpty()) add("Mañana" to morning)
                    if (afternoonNight.isNotEmpty()) add("Tarde / Noche" to afternoonNight)
                    if (anyTime.isNotEmpty()) add("Cualquier hora" to anyTime)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Progress Ring Header Card
                item(key = "habits_today_hero") {
                    FluidCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = accent.copy(alpha = if (tokens.isDark) 0.34f else 0.22f),
                                shape = RoundedCornerShape(24.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = 7.dp.toPx()
                                    drawArc(
                                        color = accent.copy(alpha = 0.16f),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(stroke, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = accent,
                                        startAngle = -90f,
                                        sweepAngle = 360f * todayPct,
                                        useCenter = false,
                                        style = Stroke(stroke, cap = StrokeCap.Round)
                                    )
                                }
                                Text(
                                    text = "${(todayPct * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accent
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Hábitos de hoy",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.heroTextColor
                                )
                                Text(
                                    text = when {
                                        totalScheduled == 0 -> "Sin hábitos programados hoy"
                                        pendingTodayCount == 0 -> "¡Todos completados! ($doneTodayCount/$totalScheduled)"
                                        else -> "$doneTodayCount/$totalScheduled hechos · $pendingTodayCount pendientes"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (pendingTodayCount == 0 && totalScheduled > 0) accent else tokens.labelSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Button(
                                onClick = { editingHabit = null; showHabitDialog = true },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF00141A)),
                                modifier = Modifier.height(48.dp).testTag("habits_add_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Nuevo hábito", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Nuevo", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Status Filter Chips (Pendientes / Completados / Todos)
                item(key = "habits_status_filters") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "PENDING" to "Pendientes",
                            "DONE" to "Completados",
                            "ALL" to "Todos"
                        ).forEach { (key, label) ->
                            val selected = selectedStatusFilter == key
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedStatusFilter = key }
                                    .testTag("habits_filter_${key.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (selected) accent else accent.copy(alpha = if (tokens.isDark) 0.14f else 0.10f))
                                        .border(
                                            width = 0.8.dp,
                                            color = if (selected) accent else accent.copy(alpha = 0.28f),
                                            shape = RoundedCornerShape(50)
                                        )
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) Color(0xFF00141A) else accent
                                    )
                                }
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item(key = "habits_empty") {
                        FluidCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = when (selectedStatusFilter) {
                                    "PENDING" -> if (activeHabits.isEmpty()) "Crea tu primer hábito para construir consistencia diaria." else "No quedan hábitos pendientes hoy. ¡Excelente trabajo!"
                                    "DONE" -> "Aún no has completado hábitos hoy."
                                    else -> "Crea tu primer hábito para construir consistencia diaria."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.labelSecondary,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    groupedSections.forEach { (sectionTitle, sectionHabits) ->
                        item(key = "habits_section_$sectionTitle") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = sectionTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                val doneInSection = sectionHabits.count { doneKeysByHabit[it.id]?.contains(todayKey) == true }
                                Text(
                                    text = "$doneInSection/${sectionHabits.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.labelSecondary
                                )
                            }
                        }
                        items(sectionHabits, key = { it.id }) { habit ->
                            val hColor = HABIT_COLORS.getOrElse(habit.colorIndex.toInt()) { accent }
                            val schedule = habitSchedules[habit.id] ?: HabitSchedulePref()
                            val isScheduledToday = schedule.isScheduledOn(todayDayOfWeek)
                            val isDone = doneKeysByHabit[habit.id]?.contains(todayKey) == true
                            val noteToday = habitNotes["${habit.id}_$todayKey"].orEmpty()
                            val streak = streaksByHabitId[habit.id]?.first ?: 0
                            val daysLabel = formatDaysSummary(schedule.daysOfWeek)
                            val hasNeonStreak = streak >= 3
                            FluidCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        when {
                                            hasNeonStreak -> Modifier.border(
                                                width = if (isDone) 1.4.dp else 1.1.dp,
                                                color = accent.copy(alpha = if (tokens.isDark) 0.65f else 0.45f),
                                                shape = RoundedCornerShape(22.dp)
                                            )
                                            isDone -> Modifier.border(
                                                width = 1.dp,
                                                color = hColor.copy(alpha = 0.45f),
                                                shape = RoundedCornerShape(22.dp)
                                            )
                                            else -> Modifier
                                        }
                                    )
                                    .clickable { editingHabit = habit; showHabitDialog = true }
                                    .testTag("habit_card_${habit.id}")
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onToggleHabitForDate(habit.id, todayKey)
                                            },
                                            modifier = Modifier.size(48.dp).testTag("habit_check_${habit.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                                contentDescription = if (isDone) "Completado" else "Marcar completado",
                                                tint = if (isDone) hColor else tokens.labelSecondary,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = habit.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isScheduledToday || isDone) MaterialTheme.colorScheme.onSurface else tokens.labelSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = daysLabel + if (!isScheduledToday) " · Descanso" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tokens.labelSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (streak > 0) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(50))
                                                            .background(
                                                                if (hasNeonStreak) accent.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)
                                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                                            )
                                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = "🔥 $streak d",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (hasNeonStreak) accent else tokens.labelSecondary
                                                        )
                                                    }
                                                }
                                                if (schedule.reminderEnabled) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.NotificationsActive,
                                                        contentDescription = "Recordatorio activo",
                                                        tint = hColor,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = { noteDialogTarget = habit to todayKey },
                                            modifier = Modifier.size(48.dp).testTag("habit_note_btn_${habit.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.StickyNote2,
                                                contentDescription = "Nota diaria",
                                                tint = if (noteToday.isNotBlank()) hColor else tokens.labelSecondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { editingHabit = habit; showHabitDialog = true },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Editar hábito", tint = tokens.labelSecondary, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    if (noteToday.isNotBlank()) {
                                        Text(
                                            text = "“$noteToday”",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.labelSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(start = 54.dp, end = 12.dp, bottom = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        HabitsTab.CALENDAR -> {
            val intensityMap = remember(activeHabits, logs, heatmapHabitId) {
                val keys = logs.map { it.dateKey }.toSet()
                keys.associateWith { dk ->
                    if (heatmapHabitId != null) {
                        if (logs.any { it.habitId == heatmapHabitId && it.dateKey == dk && it.completed }) 1f else 0f
                    } else {
                        val total = activeHabits.size.coerceAtLeast(1)
                        val done = activeHabits.count { h -> logs.any { it.habitId == h.id && it.dateKey == dk && it.completed } }
                        (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    }
                }
            }
            val mapAccent = heatmapHabitId?.let { id ->
                activeHabits.firstOrNull { it.id == id }?.let { HABIT_COLORS.getOrElse(it.colorIndex.toInt()) { accent } }
            } ?: accent

            val selectedDayDone = remember(activeHabits, doneKeysByHabit, selectedDateKey) {
                activeHabits.count { h -> doneKeysByHabit[h.id]?.contains(selectedDateKey) == true }
            }
            val selectedDayPct = if (activeHabits.isEmpty()) 0f else (selectedDayDone.toFloat() / activeHabits.size.toFloat()).coerceIn(0f, 1f)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "habits_cal_filter_carousel") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            val selected = heatmapHabitId == null
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { heatmapHabitId = null },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (selected) accent else accent.copy(alpha = 0.14f))
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "Todos",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color(0xFF00141A) else accent
                                    )
                                }
                            }
                        }
                        items(activeHabits, key = { it.id }) { h ->
                            val hc = HABIT_COLORS.getOrElse(h.colorIndex.toInt()) { accent }
                            val selected = heatmapHabitId == h.id
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { heatmapHabitId = h.id },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (selected) hc else hc.copy(alpha = 0.14f))
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = h.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) Color.White else hc
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "habits_cal_heatmap") {
                    CalendarHeatmapCard(
                        title = heatmapHabitId?.let { id ->
                            activeHabits.firstOrNull { it.id == id }?.name ?: "Calendario de hábitos"
                        } ?: "Calendario de hábitos",
                        intensityByDateKey = intensityMap,
                        accentColor = mapAccent,
                        selectedDateKey = selectedDateKey,
                        onSelectDate = { selectedDateKey = it },
                        testTagPrefix = "habits_heatmap"
                    )
                }

                // Selected Day Summary Card
                item(key = "habits_cal_day_summary") {
                    FluidCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.9.dp, mapAccent.copy(alpha = 0.30f), RoundedCornerShape(20.dp))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Resumen · $selectedDateKey",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.heroTextColor
                                )
                                Text(
                                    text = "$selectedDayDone/${activeHabits.size} (${(selectedDayPct * 100).toInt()}%)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = mapAccent
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(mapAccent.copy(alpha = 0.14f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(selectedDayPct.coerceAtLeast(if (selectedDayDone > 0) 0.04f else 0f))
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(mapAccent)
                                )
                            }
                        }
                    }
                }

                items(activeHabits, key = { it.id }) { habit ->
                    val hc = HABIT_COLORS.getOrElse(habit.colorIndex.toInt()) { accent }
                    val done = doneKeysByHabit[habit.id]?.contains(selectedDateKey) == true
                    val dayNote = habitNotes["${habit.id}_$selectedDateKey"].orEmpty()
                    FluidCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleHabitForDate(habit.id, selectedDateKey)
                            }
                    ) {
                        Column(modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (done) hc else tokens.labelSecondary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = habit.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (done) "Hecho" else "Pendiente",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (done) hc else tokens.labelSecondary
                                )
                                IconButton(
                                    onClick = { noteDialogTarget = habit to selectedDateKey },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.StickyNote2,
                                        contentDescription = "Nota del día",
                                        tint = if (dayNote.isNotBlank()) hc else tokens.labelSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            if (dayNote.isNotBlank()) {
                                Text(
                                    text = "“$dayNote”",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.labelSecondary,
                                    modifier = Modifier.padding(start = 32.dp, end = 8.dp, bottom = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        HabitsTab.STATS -> {
            val dateKeysRange = remember(statsRangeDays) {
                val cal = Calendar.getInstance()
                (statsRangeDays - 1 downTo 0).map { ago ->
                    val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -ago) }
                    todayDateKey(c.timeInMillis)
                }
            }
            val prevDateKeysRange = remember(statsRangeDays) {
                val cal = Calendar.getInstance()
                ((statsRangeDays * 2 - 1) downTo statsRangeDays).map { ago ->
                    val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -ago) }
                    todayDateKey(c.timeInMillis)
                }
            }
            val expectedTotal = (activeHabits.size * statsRangeDays).coerceAtLeast(1)
            val completedTotal = remember(activeHabits, logs, dateKeysRange) {
                val keySet = dateKeysRange.toSet()
                logs.count { it.completed && keySet.contains(it.dateKey) && activeHabits.any { h -> h.id == it.habitId } }
            }
            val prevCompletedTotal = remember(activeHabits, logs, prevDateKeysRange) {
                val keySet = prevDateKeysRange.toSet()
                logs.count { it.completed && keySet.contains(it.dateKey) && activeHabits.any { h -> h.id == it.habitId } }
            }
            val completionPct = (completedTotal.toFloat() / expectedTotal.toFloat()).coerceIn(0f, 1f)
            val prevCompletionPct = (prevCompletedTotal.toFloat() / expectedTotal.toFloat()).coerceIn(0f, 1f)
            val deltaPctPoints = ((completionPct - prevCompletionPct) * 100f).toInt()

            val streakRows = remember(activeHabits, streaksByHabitId) {
                activeHabits.map { h ->
                    val pair = streaksByHabitId[h.id] ?: (0 to 0)
                    Triple(h, pair.first, pair.second)
                }.sortedByDescending { it.second }
            }
            val bestOverall = streakRows.maxOfOrNull { it.third } ?: 0
            val currentBest = streakRows.maxOfOrNull { it.second } ?: 0

            val ranking = remember(activeHabits, logs, dateKeysRange) {
                val keySet = dateKeysRange.toSet()
                activeHabits.map { h ->
                    val done = logs.count { it.habitId == h.id && it.completed && keySet.contains(it.dateKey) }
                    Triple(h, done, (done.toFloat() / statsRangeDays.toFloat()).coerceIn(0f, 1f))
                }.sortedByDescending { it.third }
            }
            val bestHabit = ranking.firstOrNull()
            val needsAttentionHabit = ranking.lastOrNull()?.takeIf { ranking.size > 1 && it.third < (bestHabit?.third ?: 1f) }

            val weekdayRates = remember(activeHabits, doneKeysByHabit, dateKeysRange) {
                val orderedDays = listOf(
                    Calendar.MONDAY to "L",
                    Calendar.TUESDAY to "M",
                    Calendar.WEDNESDAY to "X",
                    Calendar.THURSDAY to "J",
                    Calendar.FRIDAY to "V",
                    Calendar.SATURDAY to "S",
                    Calendar.SUNDAY to "D"
                )
                val byDow = mutableMapOf<Int, MutableList<Float>>()
                dateKeysRange.forEach { dk ->
                    val d = com.example.util.DateFormats.parseIsoDate(dk) ?: return@forEach
                    val c = Calendar.getInstance().apply { time = d }
                    val dow = c.get(Calendar.DAY_OF_WEEK)
                    val total = activeHabits.size.coerceAtLeast(1)
                    val done = activeHabits.count { h -> doneKeysByHabit[h.id]?.contains(dk) == true }
                    byDow.getOrPut(dow) { mutableListOf() }.add(done.toFloat() / total.toFloat())
                }
                orderedDays.map { (dow, label) ->
                    val vals = byDow[dow].orEmpty()
                    val avg = if (vals.isEmpty()) 0f else vals.average().toFloat().coerceIn(0f, 1f)
                    label to avg
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "habits_stats_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Estadísticas", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = tokens.heroTextColor)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(7, 30).forEach { d ->
                                val sel = statsRangeDays == d
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable { statsRangeDays = d },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (sel) accent else accent.copy(alpha = 0.14f))
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        Text("${d}d", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (sel) Color(0xFF00141A) else accent)
                                    }
                                }
                            }
                        }
                    }
                }

                // Donut Completion Card with vs previous period delta
                item(key = "habits_stats_donut") {
                    FluidCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.9.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = 12.dp.toPx()
                                    drawArc(accent.copy(alpha = 0.14f), 0f, 360f, false, style = Stroke(stroke, cap = StrokeCap.Round))
                                    drawArc(accent, -90f, 360f * completionPct, false, style = Stroke(stroke, cap = StrokeCap.Round))
                                }
                                Text("${(completionPct * 100).toInt()}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = accent)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Cumplimiento ${statsRangeDays} días", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("$completedTotal de $expectedTotal registros", style = MaterialTheme.typography.bodySmall, color = tokens.labelSecondary)
                                val deltaColor = if (deltaPctPoints >= 0) Color(0xFF00E676) else Color(0xFFFF5252)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(deltaColor.copy(alpha = 0.16f))
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "${if (deltaPctPoints >= 0) "+" else ""}${deltaPctPoints}% vs ${statsRangeDays}d ant.",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = deltaColor
                                    )
                                }
                                Text("Racha actual: $currentBest d · Récord: $bestOverall d", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Highlight Cards: Mejor hábito & Necesita atención
                if (bestHabit != null) {
                    item(key = "habits_stats_highlights") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FluidCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .border(0.8.dp, Color(0xFF00E676).copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("MEJOR HÁBITO", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF00E676))
                                    Text(bestHabit.first.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${(bestHabit.third * 100).toInt()}% (${bestHabit.second}/${statsRangeDays})", style = MaterialTheme.typography.labelMedium, color = tokens.labelSecondary)
                                }
                            }
                            if (needsAttentionHabit != null) {
                                FluidCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(0.8.dp, Color(0xFFF59E0B).copy(alpha = 0.38f), RoundedCornerShape(20.dp))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("ATENCIÓN", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B))
                                        Text(needsAttentionHabit.first.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${(needsAttentionHabit.third * 100).toInt()}% (${needsAttentionHabit.second}/${statsRangeDays})", style = MaterialTheme.typography.labelMedium, color = tokens.labelSecondary)
                                    }
                                }
                            }
                        }
                    }
                }

                // Weekday Completion Bar Chart (Mon-Sun)
                item(key = "habits_stats_weekdays") {
                    FluidCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Rendimiento por día de semana", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth().height(98.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                weekdayRates.forEach { (label, rate) ->
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${(rate * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (rate >= 0.7f) accent else tokens.labelSecondary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height((60f * rate.coerceAtLeast(0.08f)).dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (rate > 0f) accent.copy(alpha = (0.30f + 0.70f * rate).coerceIn(0f, 1f))
                                                    else if (tokens.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                                                )
                                        )
                                        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = tokens.heroTextColor)
                                    }
                                }
                            }
                        }
                    }
                }

                // 7/30-day Consistency Bar Chart
                item(key = "habits_stats_consistency") {
                    FluidCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Consistencia diaria (${statsRangeDays}d)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth().height(84.dp),
                                horizontalArrangement = Arrangement.spacedBy(if (statsRangeDays == 7) 8.dp else 2.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                val total = activeHabits.size.coerceAtLeast(1)
                                dateKeysRange.forEach { dk ->
                                    val count = activeHabits.count { h -> doneKeysByHabit[h.id]?.contains(dk) == true }
                                    val frac = (count.toFloat() / total.toFloat()).coerceIn(0.06f, 1f)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height((74f * frac).dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (count > 0) accent.copy(alpha = (0.35f + 0.65f * frac).coerceIn(0f, 1f)) else if (tokens.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                                    )
                                }
                            }
                        }
                    }
                }

                // Ranking of habits
                item(key = "habits_stats_ranking_hdr") {
                    Text("Ranking de constancia", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(ranking, key = { it.first.id }) { (h, done, pct) ->
                    val hc = HABIT_COLORS.getOrElse(h.colorIndex.toInt()) { accent }
                    FluidCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(h.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Text("$done/${statsRangeDays} (${(pct * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = hc)
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)).background(hc.copy(alpha = 0.14f))) {
                                Box(modifier = Modifier.fillMaxWidth(pct).height(7.dp).clip(RoundedCornerShape(50)).background(hc))
                            }
                        }
                    }
                }

                // Current vs Best Streaks Table
                if (streakRows.isNotEmpty()) {
                    item(key = "habits_stats_streaks_table") {
                        FluidCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Rachas (actual vs. récord)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Actual · Récord", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                                }
                                streakRows.forEach { (h, curr, best) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = h.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Text(
                                                text = "🔥 $curr d",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (curr >= 3) accent else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "$best d",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = tokens.labelSecondary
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

    if (showHabitDialog) {
        HabitEditorDialog(
            accent = accent,
            existing = editingHabit,
            onSave = { name, colorIdx, target, time ->
                val targetHabit = editingHabit
                if (targetHabit == null) {
                    onAddHabit(name, colorIdx, target, time)
                } else {
                    onUpdateHabit(targetHabit, name, colorIdx, targetHabit.targetPerWeek.toInt(), time, targetHabit.archived)
                }
                showHabitDialog = false
                editingHabit = null
            },
            onArchive = editingHabit?.let { h ->
                {
                    onUpdateHabit(h, h.name, h.colorIndex.toInt(), h.targetPerWeek.toInt(), h.timeOfDay, true)
                    showHabitDialog = false
                    editingHabit = null
                }
            },
            onDelete = editingHabit?.let { h ->
                {
                    onDeleteHabit(h)
                    showHabitDialog = false
                    editingHabit = null
                }
            },
            onDismiss = { showHabitDialog = false; editingHabit = null }
        )
    }

    noteDialogTarget?.let { (habit, dk) ->
        HabitNoteDialog(
            habitName = habit.name,
            dateKey = dk,
            initialNote = habitNotes["${habit.id}_$dk"].orEmpty(),
            onSave = { text ->
                onSaveHabitNote(habit.id, dk, text)
                noteDialogTarget = null
            },
            onDismiss = { noteDialogTarget = null }
        )
    }
}

@Composable
private fun HabitEditorDialog(
    accent: Color,
    existing: HabitItem?,
    onSave: (name: String, colorIndex: Int, targetPerWeek: Int, timeOfDay: String) -> Unit,
    onArchive: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var colorIdx by remember(existing?.id) { mutableIntStateOf(existing?.colorIndex?.toInt() ?: 0) }
    var target by remember(existing?.id) { mutableIntStateOf(existing?.targetPerWeek?.toInt() ?: 7) }
    var timeOfDay by remember(existing?.id) { mutableStateOf(existing?.timeOfDay ?: "ANY") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nuevo hábito" else "Editar hábito") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Momento del día", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(
                        items = listOf("ANY" to "Cualquiera", "MORNING" to "Mañana", "AFTERNOON" to "Tarde", "NIGHT" to "Noche"),
                        key = { it.first }
                    ) { (k, l) ->
                        val sel = timeOfDay == k
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) accent else accent.copy(alpha = 0.14f))
                                .clickable { timeOfDay = k }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) { Text(l, style = MaterialTheme.typography.labelSmall, color = if (sel) Color(0xFF00141A) else accent, fontWeight = FontWeight.SemiBold) }
                    }
                }
                Text("Color", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HABIT_COLORS.take(6).forEachIndexed { idx, col ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(col)
                                .then(if (colorIdx == idx) Modifier.border(2.5.dp, Color.White, CircleShape) else Modifier)
                                .clickable { colorIdx = idx }
                        )
                    }
                }
                if (existing == null) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Meta semanal: $target días", style = MaterialTheme.typography.labelMedium)
                        Row {
                            TextButton(onClick = { if (target > 1) target-- }) { Text("−") }
                            TextButton(onClick = { if (target < 7) target++ }) { Text("+") }
                        }
                    }
                } else {
                    Text(
                        text = "Días programados y recordatorios se ajustan en Ajustes → Hábitos.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onArchive != null || onDelete != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        onArchive?.let { act ->
                            TextButton(onClick = act) {
                                Icon(Icons.Outlined.Archive, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Archivar")
                            }
                        }
                        onDelete?.let { act ->
                            TextButton(onClick = act) {
                                Icon(Icons.Outlined.Delete, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(4.dp))
                                Text("Eliminar", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) {
                    onSave(
                        name.trim(),
                        colorIdx,
                        target,
                        timeOfDay
                    )
                }
            }) {
                Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun HabitNoteDialog(
    habitName: String,
    dateKey: String,
    initialNote: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(habitName, dateKey) { mutableStateOf(initialNote) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nota · $habitName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(dateKey, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(240) },
                    label = { Text("¿Cómo te sentiste o qué lograste?") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.trim()) }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

private fun formatDaysSummary(days: Set<Int>): String {
    if (days.isEmpty() || days.size >= 7) return "Diario"
    return WEEKDAY_OPTIONS.filter { it.first in days }.joinToString("·") { it.second }
}

private fun computeHabitStreakFromSet(
    done: Set<String>,
    schedule: HabitSchedulePref = HabitSchedulePref()
): Int {
    if (done.isEmpty()) return 0
    val cal = Calendar.getInstance()
    var streak = 0
    for (i in 0 until 365) {
        val dk = todayDateKey(cal.timeInMillis)
        val scheduled = schedule.isScheduledOn(cal.get(Calendar.DAY_OF_WEEK))
        if (done.contains(dk)) {
            streak++
        } else if (i > 0 && scheduled) {
            break
        }
        cal.add(Calendar.DAY_OF_YEAR, -1)
    }
    return streak
}

private fun computeBestHabitStreakFromSet(
    done: Set<String>,
    schedule: HabitSchedulePref = HabitSchedulePref()
): Int {
    if (done.isEmpty()) return 0
    val cal = Calendar.getInstance()
    var best = 0
    var run = 0
    for (i in 0 until 365) {
        val dk = todayDateKey(cal.timeInMillis)
        val scheduled = schedule.isScheduledOn(cal.get(Calendar.DAY_OF_WEEK))
        if (done.contains(dk)) {
            run++
            if (run > best) best = run
        } else if (scheduled && run > 0) {
            run = 0
        }
        cal.add(Calendar.DAY_OF_YEAR, -1)
    }
    return best
}
