package com.example.ui.screens.habits

import android.app.TimePickerDialog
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
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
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

private val TIME_FILTERS = listOf(
    "ALL" to "Todos",
    "MORNING" to "Mañana",
    "AFTERNOON" to "Tarde",
    "NIGHT" to "Noche"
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
    onSaveHabitSchedule: (habitId: String, HabitSchedulePref) -> Unit = { _, _ -> },
    onSaveHabitNote: (habitId: String, dateKey: String, note: String) -> Unit = { _, _, _ -> },
    onRequestNotificationPermission: () -> Unit = {},
    onAddHabit: (name: String, colorIndex: Int, targetPerWeek: Int, timeOfDay: String) -> Unit,
    onUpdateHabit: (HabitItem, name: String, colorIndex: Int, targetPerWeek: Int, timeOfDay: String, archived: Boolean) -> Unit,
    onDeleteHabit: (HabitItem) -> Unit,
    onToggleHabitForDate: (habitId: String, dateKey: String) -> Unit
) {
    val accent = FluidMiniApp.HABITS.resolvedAccent()
    val contentPadding = LocalFluidContentPadding.current
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val todayKey = remember { todayDateKey() }
    val todayDayOfWeek = remember { Calendar.getInstance().get(Calendar.DAY_OF_WEEK) }

    var showHabitDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitItem?>(null) }
    var noteDialogTarget by remember { mutableStateOf<Pair<HabitItem, String>?>(null) }
    var selectedTimeFilter by remember { mutableStateOf("ALL") }
    var selectedDateKey by remember { mutableStateOf(todayKey) }
    var heatmapHabitId by remember { mutableStateOf<String?>(null) }
    var showArchived by remember { mutableStateOf(false) }
    var statsRangeDays by remember { mutableIntStateOf(7) }

    val activeHabits = remember(habits) { habits.filter { !it.archived } }
    val archivedHabits = remember(habits) { habits.filter { it.archived } }

    when (selectedTab) {
        HabitsTab.TODAY -> {
            val filtered = remember(activeHabits, selectedTimeFilter) {
                if (selectedTimeFilter == "ALL") activeHabits
                else activeHabits.filter { it.timeOfDay == selectedTimeFilter || it.timeOfDay == "ANY" }
            }
            val doneToday = activeHabits.count { h -> logs.any { it.habitId == h.id && it.dateKey == todayKey && it.completed } }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Hábitos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = tokens.heroTextColor)
                            Text("Progreso de hoy: $doneToday/${activeHabits.size}", style = MaterialTheme.typography.bodyMedium, color = accent, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { editingHabit = null; showHabitDialog = true },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier.height(48.dp).testTag("habits_add_button")
                        ) {
                            Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Nuevo")
                        }
                    }
                }

                // Time of day filter chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TIME_FILTERS) { (key, label) ->
                            val selected = selectedTimeFilter == key
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) accent else accent.copy(alpha = 0.12f))
                                    .clickable { selectedTimeFilter = key }
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = if (selected) Color.White else accent)
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        FluidCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Crea tu primer hábito para construir consistencia diaria.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.labelSecondary,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { habit ->
                        val hColor = HABIT_COLORS.getOrElse(habit.colorIndex.toInt()) { accent }
                        val schedule = habitSchedules[habit.id] ?: HabitSchedulePref()
                        val isScheduledToday = schedule.isScheduledOn(todayDayOfWeek)
                        val isDone = logs.any { it.habitId == habit.id && it.dateKey == todayKey && it.completed }
                        val noteToday = habitNotes["${habit.id}_$todayKey"].orEmpty()
                        val streak = computeHabitStreak(habit.id, logs, schedule)
                        val daysLabel = formatDaysSummary(schedule.daysOfWeek)
                        FluidCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isDone) Modifier.border(1.dp, hColor.copy(alpha = 0.45f), RoundedCornerShape(22.dp)) else Modifier)
                                .clickable { editingHabit = habit; showHabitDialog = true }
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconButton(onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleHabitForDate(habit.id, todayKey)
                                    }) {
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
                                            color = if (isScheduledToday || isDone) MaterialTheme.colorScheme.onSurface else tokens.labelSecondary
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "$daysLabel · 🔥 $streak d" + if (!isScheduledToday) " · Descanso" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.labelSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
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
                                        modifier = Modifier.testTag("habit_note_btn_${habit.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.StickyNote2,
                                            contentDescription = "Nota diaria",
                                            tint = if (noteToday.isNotBlank()) hColor else tokens.labelSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { editingHabit = habit; showHabitDialog = true }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Editar hábito", tint = tokens.labelSecondary)
                                    }
                                }
                                if (noteToday.isNotBlank()) {
                                    Text(
                                        text = "“$noteToday”",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.labelSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(start = 52.dp, end = 12.dp, bottom = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (archivedHabits.isNotEmpty()) {
                    item {
                        Text(
                            text = if (showArchived) "Ocultar archivados (${archivedHabits.size})" else "Ver archivados (${archivedHabits.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.labelSecondary,
                            modifier = Modifier.clickable { showArchived = !showArchived }.padding(vertical = 4.dp)
                        )
                    }
                    if (showArchived) {
                        items(archivedHabits, key = { it.id }) { arch ->
                            FluidCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(arch.name, style = MaterialTheme.typography.bodyMedium, color = tokens.labelSecondary, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onUpdateHabit(arch, arch.name, arch.colorIndex.toInt(), arch.targetPerWeek.toInt(), arch.timeOfDay, false) }) {
                                        Icon(Icons.Outlined.Unarchive, contentDescription = "Restaurar", tint = accent)
                                    }
                                    IconButton(onClick = { onDeleteHabit(arch) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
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

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            val selected = heatmapHabitId == null
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) accent else accent.copy(alpha = 0.12f))
                                    .clickable { heatmapHabitId = null }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Todos", style = MaterialTheme.typography.labelLarge, color = if (selected) Color.White else accent)
                            }
                        }
                        items(activeHabits, key = { it.id }) { h ->
                            val hc = HABIT_COLORS.getOrElse(h.colorIndex.toInt()) { accent }
                            val selected = heatmapHabitId == h.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) hc else hc.copy(alpha = 0.14f))
                                    .clickable { heatmapHabitId = h.id }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(h.name, style = MaterialTheme.typography.labelLarge, color = if (selected) Color.White else hc)
                            }
                        }
                    }
                }

                item {
                    CalendarHeatmapCard(
                        title = "Calendario de hábitos",
                        intensityByDateKey = intensityMap,
                        accentColor = mapAccent,
                        selectedDateKey = selectedDateKey,
                        onSelectDate = { selectedDateKey = it },
                        testTagPrefix = "habits_heatmap"
                    )
                }

                item {
                    Text(
                        text = "Registro del día ($selectedDateKey)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(activeHabits, key = { it.id }) { habit ->
                    val hc = HABIT_COLORS.getOrElse(habit.colorIndex.toInt()) { accent }
                    val done = logs.any { it.habitId == habit.id && it.dateKey == selectedDateKey && it.completed }
                    val dayNote = habitNotes["${habit.id}_$selectedDateKey"].orEmpty()
                    FluidCard(modifier = Modifier.fillMaxWidth().clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleHabitForDate(habit.id, selectedDateKey)
                    }) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (done) hc else tokens.labelSecondary
                                )
                                Text(habit.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                IconButton(onClick = { noteDialogTarget = habit to selectedDateKey }) {
                                    Icon(
                                        Icons.Outlined.StickyNote2,
                                        contentDescription = "Nota del día",
                                        tint = if (dayNote.isNotBlank()) hc else tokens.labelSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Text(if (done) "Hecho" else "Pendiente", style = MaterialTheme.typography.labelSmall, color = if (done) hc else tokens.labelSecondary)
                            }
                            if (dayNote.isNotBlank()) {
                                Text(
                                    text = "“$dayNote”",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.labelSecondary,
                                    modifier = Modifier.padding(start = 34.dp, top = 2.dp)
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
            val expectedTotal = (activeHabits.size * statsRangeDays).coerceAtLeast(1)
            val completedTotal = remember(activeHabits, logs, dateKeysRange) {
                val keySet = dateKeysRange.toSet()
                logs.count { it.completed && keySet.contains(it.dateKey) && activeHabits.any { h -> h.id == it.habitId } }
            }
            val completionPct = (completedTotal.toFloat() / expectedTotal.toFloat()).coerceIn(0f, 1f)
            val bestOverall = remember(activeHabits, logs, habitSchedules) {
                activeHabits.maxOfOrNull { computeBestHabitStreak(it.id, logs, habitSchedules[it.id] ?: HabitSchedulePref()) } ?: 0
            }
            val currentBest = remember(activeHabits, logs, habitSchedules) {
                activeHabits.maxOfOrNull { computeHabitStreak(it.id, logs, habitSchedules[it.id] ?: HabitSchedulePref()) } ?: 0
            }
            val ranking = remember(activeHabits, logs, dateKeysRange) {
                val keySet = dateKeysRange.toSet()
                activeHabits.map { h ->
                    val done = logs.count { it.habitId == h.id && it.completed && keySet.contains(it.dateKey) }
                    Triple(h, done, (done.toFloat() / statsRangeDays.toFloat()).coerceIn(0f, 1f))
                }.sortedByDescending { it.third }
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Estadísticas", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = tokens.heroTextColor)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(7, 30).forEach { d ->
                                val sel = statsRangeDays == d
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (sel) accent else accent.copy(alpha = 0.12f))
                                        .clickable { statsRangeDays = d }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("${d}d", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (sel) Color.White else accent)
                                }
                            }
                        }
                    }
                }

                // Donut Completion Card
                item {
                    FluidCard(modifier = Modifier.fillMaxWidth()) {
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
                                Text("Racha actual: $currentBest d · Récord: $bestOverall d", style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // 7/30-day Consistency Bar Chart
                item {
                    FluidCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Consistencia diaria (${statsRangeDays}d)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Row(
                                modifier = Modifier.fillMaxWidth().height(92.dp),
                                horizontalArrangement = Arrangement.spacedBy(if (statsRangeDays == 7) 8.dp else 2.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                val total = activeHabits.size.coerceAtLeast(1)
                                dateKeysRange.forEach { dk ->
                                    val count = activeHabits.count { h -> logs.any { it.habitId == h.id && it.dateKey == dk && it.completed } }
                                    val frac = (count.toFloat() / total.toFloat()).coerceIn(0.06f, 1f)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height((76f * frac).dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (count > 0) accent.copy(alpha = (0.35f + 0.65f * frac).coerceIn(0f, 1f)) else if (tokens.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                                    )
                                }
                            }
                        }
                    }
                }

                // Ranking of habits
                item {
                    Text("Ranking de constancia", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(ranking, key = { it.first.id }) { (h, done, pct) ->
                    val hc = HABIT_COLORS.getOrElse(h.colorIndex.toInt()) { accent }
                    FluidCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(h.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("$done/${statsRangeDays} (${(pct * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = hc)
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)).background(hc.copy(alpha = 0.14f))) {
                                Box(modifier = Modifier.fillMaxWidth(pct).height(7.dp).clip(RoundedCornerShape(50)).background(hc))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHabitDialog) {
        HabitEditorDialog(
            existing = editingHabit,
            existingSchedule = editingHabit?.let { habitSchedules[it.id] } ?: HabitSchedulePref(),
            onSave = { name, colorIdx, target, time, schedulePref ->
                if (editingHabit == null) {
                    onAddHabit(name, colorIdx, target, time)
                } else {
                    val targetHabit = editingHabit!!
                    onUpdateHabit(targetHabit, name, colorIdx, schedulePref.daysOfWeek.size.coerceIn(1, 7), time, targetHabit.archived)
                    if (schedulePref.reminderEnabled) onRequestNotificationPermission()
                    onSaveHabitSchedule(targetHabit.id, schedulePref)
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
    existing: HabitItem?,
    existingSchedule: HabitSchedulePref,
    onSave: (name: String, colorIndex: Int, targetPerWeek: Int, timeOfDay: String, schedule: HabitSchedulePref) -> Unit,
    onArchive: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var colorIdx by remember(existing?.id) { mutableIntStateOf(existing?.colorIndex?.toInt() ?: 0) }
    var target by remember(existing?.id) { mutableIntStateOf(existing?.targetPerWeek?.toInt() ?: 7) }
    var timeOfDay by remember(existing?.id) { mutableStateOf(existing?.timeOfDay ?: "ANY") }
    var selectedDays by remember(existing?.id) { mutableStateOf(existingSchedule.daysOfWeek.ifEmpty { HabitSchedulePref.ALL_WEEK_DAYS }) }
    var reminderEnabled by remember(existing?.id) { mutableStateOf(existingSchedule.reminderEnabled) }
    var reminderHour by remember(existing?.id) { mutableIntStateOf(existingSchedule.reminderHour) }
    var reminderMinute by remember(existing?.id) { mutableIntStateOf(existingSchedule.reminderMinute) }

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
                    items(listOf("ANY" to "Cualquiera", "MORNING" to "Mañana", "AFTERNOON" to "Tarde", "NIGHT" to "Noche")) { (k, l) ->
                        val sel = timeOfDay == k
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) Color(0xFF5856D6) else Color(0xFF5856D6).copy(alpha = 0.12f))
                                .clickable { timeOfDay = k }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) { Text(l, style = MaterialTheme.typography.labelSmall, color = if (sel) Color.White else Color(0xFF5856D6)) }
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
                if (existing != null) {
                    Text("Días programados (la racha respeta descansos)", style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        WEEKDAY_OPTIONS.forEach { (calDay, label) ->
                            val sel = calDay in selectedDays
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (sel) Color(0xFF5856D6) else Color(0xFF5856D6).copy(alpha = 0.12f))
                                    .clickable {
                                        val next = if (sel && selectedDays.size > 1) selectedDays - calDay else selectedDays + calDay
                                        selectedDays = next
                                        target = next.size
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sel) Color.White else Color(0xFF5856D6)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recordatorio diario", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    }
                    if (reminderEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .clickable {
                                    TimePickerDialog(
                                        context,
                                        { _, h, min -> reminderHour = h; reminderMinute = min },
                                        reminderHour,
                                        reminderMinute,
                                        true
                                    ).show()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Hora del aviso", style = MaterialTheme.typography.bodySmall)
                            Text(
                                String.format(Locale.US, "%02d:%02d", reminderHour, reminderMinute),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF5856D6)
                            )
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Meta semanal: $target días", style = MaterialTheme.typography.labelMedium)
                        Row {
                            TextButton(onClick = { if (target > 1) target-- }) { Text("−") }
                            TextButton(onClick = { if (target < 7) target++ }) { Text("+") }
                        }
                    }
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
                        timeOfDay,
                        HabitSchedulePref(
                            daysOfWeek = selectedDays,
                            reminderEnabled = reminderEnabled,
                            reminderHour = reminderHour,
                            reminderMinute = reminderMinute
                        )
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

private fun computeHabitStreak(
    habitId: String,
    logs: List<HabitLog>,
    schedule: HabitSchedulePref = HabitSchedulePref()
): Int {
    val done = logs.filter { it.habitId == habitId && it.completed }.map { it.dateKey }.toSet()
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

private fun computeBestHabitStreak(
    habitId: String,
    logs: List<HabitLog>,
    schedule: HabitSchedulePref = HabitSchedulePref()
): Int {
    val done = logs.filter { it.habitId == habitId && it.completed }.map { it.dateKey }.toSet()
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
