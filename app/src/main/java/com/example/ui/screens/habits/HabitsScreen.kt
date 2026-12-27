package com.example.ui.screens.habits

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.HabitItem
import com.example.data.model.HabitLog
import com.example.data.model.todayDateKey
import com.example.ui.components.CalendarHeatmapCard
import com.example.ui.components.DonutSegment
import com.example.ui.components.FluidCard
import com.example.ui.components.IosSheetGrabber
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.components.StatsDonutChart
import com.example.ui.components.StatsLegendList
import com.example.ui.theme.FluidMiniApp
import com.example.ui.theme.HabitsTab
import com.example.ui.theme.LocalFluidTokens
import com.example.ui.theme.ProjectAccentColors

@Composable
fun HabitsScreen(
    selectedTab: HabitsTab,
    habits: List<HabitItem>,
    logs: List<HabitLog>,
    onAddHabit: (String, Int, Int) -> Unit,
    onDeleteHabit: (HabitItem) -> Unit,
    onToggleHabitForDate: (String, String) -> Unit
) {
    val accent = FluidMiniApp.HABITS.resolvedAccent()
    val padding = LocalFluidContentPadding.current

    when (selectedTab) {
        HabitsTab.TODAY -> HabitsTodayTab(habits, logs, accent, padding, onAddHabit, onDeleteHabit, onToggleHabitForDate)
        HabitsTab.CALENDAR -> HabitsCalendarTab(habits, logs, accent, padding, onToggleHabitForDate)
        HabitsTab.STATS -> HabitsStatsTab(habits, logs, accent, padding)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitsTodayTab(
    habits: List<HabitItem>,
    logs: List<HabitLog>,
    accent: Color,
    padding: PaddingValues,
    onAddHabit: (String, Int, Int) -> Unit,
    onDeleteHabit: (HabitItem) -> Unit,
    onToggleHabitForDate: (String, String) -> Unit
) {
    val tokens = LocalFluidTokens.current
    val today = remember { todayDateKey() }
    var showAddSheet by remember { mutableStateOf(false) }

    val completedIdsToday = remember(logs, today) {
        logs.filter { it.dateKey == today && it.completed }.map { it.habitId }.toSet()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("habits_today_tab"),
        contentPadding = PaddingValues(
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 28.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Hábitos de hoy", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "${completedIdsToday.size} de ${habits.size} completados",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.labelSecondary
                        )
                    }
                    Button(
                        onClick = { showAddSheet = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                        modifier = Modifier.height(44.dp).testTag("habits_add_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Nuevo")
                    }
                }
            }
        }

        if (habits.isEmpty()) {
            item {
                FluidCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Loop, contentDescription = null, tint = accent, modifier = Modifier.size(34.dp))
                        Text("Construye tu rutina", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Añade hábitos diarios como leer, meditar o caminar para seguir tus rachas y heatmap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.labelSecondary
                        )
                    }
                }
            }
        } else {
            items(habits, key = { it.id.ifBlank { it.name } }) { habit ->
                val done = habit.id in completedIdsToday
                val hColor = ProjectAccentColors[habit.colorIndex.toInt().coerceIn(0, ProjectAccentColors.lastIndex)]
                FluidCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleHabitForDate(habit.id, today) }
                        .testTag("habit_row_${habit.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = if (done) "Hecho" else "Pendiente",
                            tint = if (done) hColor else tokens.labelSecondary,
                            modifier = Modifier.size(26.dp)
                        )
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(hColor))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(habit.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Meta ${habit.targetPerWeek} días/semana",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.labelSecondary
                            )
                        }
                        IconButton(onClick = { onDeleteHabit(habit) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar", tint = tokens.labelSecondary)
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var name by remember { mutableStateOf("") }
        var colorIdx by remember { mutableIntStateOf(0) }

        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = sheetState,
            containerColor = tokens.elevatedSurface,
            scrimColor = tokens.sheetScrimColor,
            shape = tokens.sheetShape,
            dragHandle = { IosSheetGrabber() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Nuevo hábito", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre (ej. Leer 20 min)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProjectAccentColors.take(6).forEachIndexed { idx, col ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(col.copy(alpha = if (colorIdx == idx) 1f else 0.45f))
                                .clickable { colorIdx = idx }
                        )
                    }
                }
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onAddHabit(name, colorIdx, 7)
                            showAddSheet = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Guardar hábito", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun HabitsCalendarTab(
    habits: List<HabitItem>,
    logs: List<HabitLog>,
    accent: Color,
    padding: PaddingValues,
    onToggleHabitForDate: (String, String) -> Unit
) {
    val tokens = LocalFluidTokens.current
    var selectedDate by remember { mutableStateOf(todayDateKey()) }

    val heatmap = remember(habits, logs) {
        if (habits.isEmpty()) emptyMap()
        else {
            val total = habits.size.toFloat()
            logs.filter { it.completed }
                .groupBy { it.dateKey }
                .mapValues { (_, items) -> (items.size / total).coerceIn(0f, 1f) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("habits_calendar_tab"),
        contentPadding = PaddingValues(
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 28.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CalendarHeatmapCard(
                title = "Constancia",
                intensityByDateKey = heatmap,
                accentColor = accent,
                selectedDateKey = selectedDate,
                onSelectDate = { selectedDate = it },
                testTagPrefix = "habits_heatmap"
            )
        }
        item {
            Text("Día $selectedDate", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(habits, key = { "cal_${it.id}" }) { habit ->
            val done = logs.any { it.habitId == habit.id && it.dateKey == selectedDate && it.completed }
            FluidCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleHabitForDate(habit.id, selectedDate) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (done) accent else tokens.labelSecondary
                    )
                    Text(habit.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun HabitsStatsTab(
    habits: List<HabitItem>,
    logs: List<HabitLog>,
    accent: Color,
    padding: PaddingValues
) {
    val totalCompleted = remember(logs) { logs.count { it.completed } }
    val activeDays = remember(logs) { logs.filter { it.completed }.map { it.dateKey }.distinct().size }
    val segments = listOf(
        DonutSegment("Check-ins", totalCompleted.toFloat(), accent, "$totalCompleted"),
        DonutSegment("Días activos", activeDays.toFloat(), Color(0xFF30D158), "$activeDays"),
        DonutSegment("Hábitos", habits.size.toFloat(), Color(0xFFFF9F0A), "${habits.size}")
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("habits_stats_tab"),
        contentPadding = PaddingValues(
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 28.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatsDonutChart(
                        segments = segments,
                        centerValue = "$totalCompleted",
                        centerLabel = "Completados"
                    )
                    StatsLegendList(segments = segments, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
