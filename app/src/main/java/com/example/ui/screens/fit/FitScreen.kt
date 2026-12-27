package com.example.ui.screens.fit

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FitFast
import com.example.data.model.FitWaterLog
import com.example.data.model.FitWorkout
import com.example.data.model.todayDateKey
import com.example.ui.components.CalendarHeatmapCard
import com.example.ui.components.DonutSegment
import com.example.ui.components.FluidCard
import com.example.ui.components.IosSheetGrabber
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.components.SagePillSegmentRow
import com.example.ui.components.StatsDonutChart
import com.example.ui.components.StatsLegendList
import com.example.ui.theme.FitTab
import com.example.ui.theme.FluidMiniApp
import com.example.ui.theme.LocalFluidTokens
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun FitScreen(
    selectedTab: FitTab,
    workouts: List<FitWorkout>,
    fasts: List<FitFast>,
    waterLogs: List<FitWaterLog>,
    onAddWorkout: (String, String, Long, Long) -> Unit,
    onToggleWorkout: (FitWorkout) -> Unit,
    onDeleteWorkout: (FitWorkout) -> Unit,
    onStartFast: (Long) -> Unit,
    onFinishFast: (FitFast) -> Unit,
    onAdjustWater: (Long) -> Unit,
    onSetWaterGoal: (Long) -> Unit
) {
    val fitAccent = FluidMiniApp.FIT.resolvedAccent()
    val shellPadding = LocalFluidContentPadding.current

    when (selectedTab) {
        FitTab.WORKOUT -> FitWorkoutsTab(
            workouts = workouts,
            accent = fitAccent,
            padding = shellPadding,
            onAddWorkout = onAddWorkout,
            onToggleWorkout = onToggleWorkout,
            onDeleteWorkout = onDeleteWorkout
        )
        FitTab.FASTING -> FitFastingTab(
            fasts = fasts,
            accent = fitAccent,
            padding = shellPadding,
            onStartFast = onStartFast,
            onFinishFast = onFinishFast
        )
        FitTab.WATER -> FitWaterTab(
            waterLogs = waterLogs,
            accent = Color(0xFF0A84FF),
            padding = shellPadding,
            onAdjustWater = onAdjustWater,
            onSetWaterGoal = onSetWaterGoal
        )
        FitTab.PROGRESS -> FitProgressTab(
            workouts = workouts,
            fasts = fasts,
            waterLogs = waterLogs,
            accent = fitAccent,
            padding = shellPadding
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FitWorkoutsTab(
    workouts: List<FitWorkout>,
    accent: Color,
    padding: PaddingValues,
    onAddWorkout: (String, String, Long, Long) -> Unit,
    onToggleWorkout: (FitWorkout) -> Unit,
    onDeleteWorkout: (FitWorkout) -> Unit
) {
    val tokens = LocalFluidTokens.current
    var showAddSheet by remember { mutableStateOf(false) }
    val today = remember { todayDateKey() }
    val todayDone = remember(workouts, today) { workouts.count { it.dateKey == today && it.completed } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("fit_workouts_tab"),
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
                        Text("Rutina de hoy", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "$todayDone completadas · ${workouts.size} registradas",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.labelSecondary
                        )
                    }
                    Button(
                        onClick = { showAddSheet = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                        modifier = Modifier.height(44.dp).testTag("fit_add_workout_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Agregar")
                    }
                }
            }
        }

        if (workouts.isEmpty()) {
            item {
                FluidCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.FitnessCenter, contentDescription = null, tint = accent, modifier = Modifier.size(34.dp))
                        Text("Sin rutinas aún", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Añade tu primer entrenamiento para empezar a llenar tu calendario de calor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.labelSecondary
                        )
                    }
                }
            }
        } else {
            items(workouts.sortedByDescending { it.dateKey }, key = { it.id.ifBlank { it.name + it.dateKey } }) { w ->
                FluidCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleWorkout(w) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (w.completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = if (w.completed) "Completada" else "Pendiente",
                            tint = if (w.completed) accent else tokens.labelSecondary,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(w.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${w.muscleGroup} · ${w.durationMinutes} min · ${w.calories} kcal",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.labelSecondary
                            )
                        }
                        IconButton(onClick = { onDeleteWorkout(w) }) {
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
        var group by remember { mutableStateOf("Full Body") }
        var duration by remember { mutableStateOf("45") }
        var kcal by remember { mutableStateOf("320") }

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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Nueva rutina", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre (ej. Pierna fuerza)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = group,
                    onValueChange = { group = it },
                    label = { Text("Grupo muscular") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = duration,
                        onValueChange = { duration = it.filter { c -> c.isDigit() } },
                        label = { Text("Minutos") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = kcal,
                        onValueChange = { kcal = it.filter { c -> c.isDigit() } },
                        label = { Text("Calorías") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onAddWorkout(
                                name,
                                group,
                                duration.toLongOrNull() ?: 30L,
                                kcal.toLongOrNull() ?: 220L
                            )
                            showAddSheet = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Guardar rutina", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun FitFastingTab(
    fasts: List<FitFast>,
    accent: Color,
    padding: PaddingValues,
    onStartFast: (Long) -> Unit,
    onFinishFast: (FitFast) -> Unit
) {
    val tokens = LocalFluidTokens.current
    val activeFast = remember(fasts) { fasts.firstOrNull { it.active } }
    var selectedHours by remember { mutableLongStateOf(16L) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(activeFast?.id) {
        while (activeFast != null) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val elapsedMillis = if (activeFast != null) (nowMillis - activeFast.startMillis).coerceAtLeast(0L) else 0L
    val targetMillis = (activeFast?.targetHours ?: selectedHours) * 3_600_000L
    val progress = (elapsedMillis.toFloat() / targetMillis.toFloat()).coerceIn(0f, 1f)
    val hrs = elapsedMillis / 3_600_000L
    val mins = (elapsedMillis % 3_600_000L) / 60_000L
    val secs = (elapsedMillis % 60_000L) / 1000L

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("fit_fasting_tab"),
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
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Text(
                        text = if (activeFast != null) "Ayuno activo (${activeFast.targetHours}h)" else "Ayuno intermitente",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Box(modifier = Modifier.size(196.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 16.dp.toPx()
                            val inset = stroke / 2f + 4f
                            val sz = Size(size.width - inset * 2f, size.height - inset * 2f)
                            drawArc(
                                color = if (tokens.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.07f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = sz,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = accent,
                                startAngle = -90f,
                                sweepAngle = (progress * 360f).coerceAtLeast(if (activeFast != null) 4f else 0f),
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = sz,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs),
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (activeFast != null) "${(progress * 100).toInt()}% completado" else "Meta ${selectedHours}h",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.labelSecondary
                            )
                        }
                    }

                    if (activeFast == null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(14L, 16L, 18L, 20L).forEach { h ->
                                FilterChip(
                                    selected = selectedHours == h,
                                    onClick = { selectedHours = h },
                                    label = { Text("${h}h") }
                                )
                            }
                        }
                        Button(
                            onClick = { onStartFast(selectedHours) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("fit_start_fast_button")
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Iniciar ayuno ${selectedHours}h", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Button(
                            onClick = { onFinishFast(activeFast) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("fit_finish_fast_button")
                        ) {
                            Icon(Icons.Outlined.Stop, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Finalizar ayuno", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        val completed = fasts.filter { !it.active && it.endMillis > it.startMillis }.sortedByDescending { it.endMillis }.take(8)
        if (completed.isNotEmpty()) {
            item {
                Text("Historial reciente", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(completed, key = { it.id.ifBlank { it.startMillis.toString() } }) { f ->
                val totalHrs = ((f.endMillis - f.startMillis).coerceAtLeast(0L)) / 3_600_000.0
                FluidCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(f.dateKey, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Meta ${f.targetHours}h", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                        }
                        Surface(shape = RoundedCornerShape(50), color = accent.copy(alpha = 0.16f)) {
                            Text(
                                text = String.format(Locale.US, "%.1f h", totalHrs),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FitWaterTab(
    waterLogs: List<FitWaterLog>,
    accent: Color,
    padding: PaddingValues,
    onAdjustWater: (Long) -> Unit,
    onSetWaterGoal: (Long) -> Unit
) {
    val tokens = LocalFluidTokens.current
    val today = remember { todayDateKey() }
    val todayLog = waterLogs.firstOrNull { it.dateKey == today }
    val consumed = todayLog?.mlConsumed ?: 0L
    val goal = todayLog?.goalMl ?: 2500L
    val pct = (consumed.toFloat() / goal.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("fit_water_tab"),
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
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("Hidratación de hoy", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Box(modifier = Modifier.size(186.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 16.dp.toPx()
                            val inset = stroke / 2f + 4f
                            val sz = Size(size.width - inset * 2f, size.height - inset * 2f)
                            drawArc(
                                color = if (tokens.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.07f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = sz,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = accent,
                                startAngle = -90f,
                                sweepAngle = pct * 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = sz,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.WaterDrop, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                            Text(
                                text = String.format(Locale.US, "%.2f L", consumed / 1000.0),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "de ${String.format(Locale.US, "%.1f L", goal / 1000.0)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.labelSecondary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onAdjustWater(-250L) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("250ml")
                        }
                        Button(
                            onClick = { onAdjustWater(250L) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("fit_add_water_250")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("250ml")
                        }
                        Button(
                            onClick = { onAdjustWater(500L) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent.copy(alpha = 0.85f), contentColor = Color.White),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("+500")
                        }
                    }
                }
            }
        }

        item {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Meta diaria", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2000L, 2500L, 3000L, 3500L).forEach { ml ->
                            FilterChip(
                                selected = goal == ml,
                                onClick = { onSetWaterGoal(ml) },
                                label = { Text("${ml / 1000.0}L") }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FitProgressTab(
    workouts: List<FitWorkout>,
    fasts: List<FitFast>,
    waterLogs: List<FitWaterLog>,
    accent: Color,
    padding: PaddingValues
) {
    var mode by remember { mutableIntStateOf(0) }
    val heatmap = remember(workouts, fasts, waterLogs) {
        val map = mutableMapOf<String, Float>()
        workouts.filter { it.completed }.forEach { w ->
            map[w.dateKey] = ((map[w.dateKey] ?: 0f) + 0.45f).coerceAtMost(1f)
        }
        fasts.filter { !it.active && it.endMillis > it.startMillis }.forEach { f ->
            map[f.dateKey] = ((map[f.dateKey] ?: 0f) + 0.35f).coerceAtMost(1f)
        }
        waterLogs.forEach { wl ->
            val ratio = (wl.mlConsumed.toFloat() / wl.goalMl.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
            map[wl.dateKey] = ((map[wl.dateKey] ?: 0f) + ratio * 0.35f).coerceAtMost(1f)
        }
        map
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("fit_progress_tab"),
        contentPadding = PaddingValues(
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 28.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SagePillSegmentRow(
                items = listOf("Calendario" to null, "Stats" to null),
                selectedIndex = mode,
                onSelect = { mode = it },
                testTagPrefix = "fit_progress_seg"
            )
        }
        if (mode == 0) {
            item {
                CalendarHeatmapCard(
                    title = "Actividad Fit",
                    intensityByDateKey = heatmap,
                    accentColor = accent,
                    testTagPrefix = "fit_heatmap"
                )
            }
        } else {
            item {
                val doneWorkouts = workouts.count { it.completed }
                val doneFasts = fasts.count { !it.active && it.endMillis > it.startMillis }
                val goodWaterDays = waterLogs.count { it.mlConsumed >= it.goalMl }
                val segments = listOf(
                    DonutSegment("Rutinas", doneWorkouts.toFloat(), accent, "$doneWorkouts"),
                    DonutSegment("Ayunos", doneFasts.toFloat(), Color(0xFFFF9F0A), "$doneFasts"),
                    DonutSegment("Agua meta", goodWaterDays.toFloat(), Color(0xFF0A84FF), "$goodWaterDays")
                )
                FluidCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatsDonutChart(
                            segments = segments,
                            centerValue = "${doneWorkouts + doneFasts + goodWaterDays}",
                            centerLabel = "Logros"
                        )
                        StatsLegendList(segments = segments, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
