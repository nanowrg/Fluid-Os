package com.example.ui.screens.fit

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ecosystem.WaterReminderConfig
import com.example.data.fit.WaterQuickPrefs
import com.example.data.model.FitWaterEntry
import com.example.data.model.FitWaterLog
import com.example.data.model.todayDateKey
import com.example.ui.components.CalendarHeatmapCard
import com.example.ui.components.FluidCard
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.theme.LocalFluidTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun FitWaterTab(
    waterLogs: List<FitWaterLog>,
    waterEntries: List<FitWaterEntry>,
    waterPrefs: WaterQuickPrefs,
    accentColor: Color,
    waterReminder: WaterReminderConfig = WaterReminderConfig(),
    onUpdateWaterReminder: (WaterReminderConfig) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onAddIntake: (ml: Long, dateKey: String) -> Unit,
    onUpdateEntry: (FitWaterEntry, newMl: Long, newTimeMillis: Long) -> Unit,
    onDeleteEntry: (FitWaterEntry) -> Unit,
    onSetGoal: (goalMl: Long, dateKey: String) -> Unit,
    onUpdatePresets: (List<Long>) -> Unit
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val contentPadding = LocalFluidContentPadding.current
    val todayKey = remember { todayDateKey() }

    var selectedDateKey by remember { mutableStateOf(todayKey) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showPresetsDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<FitWaterEntry?>(null) }

    val dayEntries = remember(waterEntries, selectedDateKey) {
        waterEntries.filter { it.dateKey == selectedDateKey }.sortedByDescending { it.timeMillis }
    }
    val daySummary = remember(waterLogs, selectedDateKey) {
        waterLogs.firstOrNull { it.dateKey == selectedDateKey }
    }
    val goalMl = (daySummary?.goalMl ?: waterPrefs.defaultGoalMl).coerceAtLeast(500L)
    val consumedMl = if (dayEntries.isNotEmpty()) dayEntries.sumOf { it.ml } else (daySummary?.mlConsumed ?: 0L)
    val progress = (consumedMl.toFloat() / goalMl.toFloat()).coerceIn(0f, 1f)

    // Mini 7-day bar data
    val weekBars = remember(waterLogs, waterEntries, selectedDateKey, goalMl) {
        val cal = Calendar.getInstance()
        (6 downTo 0).map { daysAgo ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val dk = todayDateKey(c.timeInMillis)
            val entriesSum = waterEntries.filter { it.dateKey == dk }.sumOf { it.ml }
            val total = if (entriesSum > 0L) entriesSum else (waterLogs.firstOrNull { it.dateKey == dk }?.mlConsumed ?: 0L)
            val label = SimpleDateFormat("EE", Locale.forLanguageTag("es-ES")).format(c.time).take(1).uppercase()
            Triple(label, total, dk)
        }
    }

    val heatmapMap = remember(waterLogs, waterEntries, goalMl) {
        val allKeys = (waterLogs.map { it.dateKey } + waterEntries.map { it.dateKey }).toSet()
        allKeys.associateWith { dk ->
            val sum = waterEntries.filter { it.dateKey == dk }.sumOf { it.ml }
            val valMl = if (sum > 0L) sum else (waterLogs.firstOrNull { it.dateKey == dk }?.mlConsumed ?: 0L)
            val g = (waterLogs.firstOrNull { it.dateKey == dk }?.goalMl ?: goalMl).coerceAtLeast(500L)
            (valMl.toFloat() / g.toFloat()).coerceIn(0f, 1f)
        }
    }

    val avgDailyLiters = remember(weekBars) {
        val nonZero = weekBars.filter { it.second > 0L }
        if (nonZero.isEmpty()) 0.0 else nonZero.map { it.second }.average() / 1000.0
    }
    val daysHitGoal = remember(heatmapMap) { heatmapMap.values.count { it >= 1f } }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Hidratación",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.heroTextColor
                    )
                    Text(
                        text = "Unidad estándar en litros (L) · $selectedDateKey",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.labelSecondary
                    )
                }
                Row {
                    IconButton(
                        onClick = { showReminderDialog = true },
                        modifier = Modifier.testTag("fit_water_reminder_button")
                    ) {
                        Icon(
                            imageVector = if (waterReminder.enabled) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsNone,
                            contentDescription = "Recordatorios de agua",
                            tint = if (waterReminder.enabled) accentColor else tokens.labelSecondary
                        )
                    }
                    IconButton(onClick = { showPresetsDialog = true }) {
                        Icon(Icons.Outlined.Tune, contentDescription = "Editar botones rápidos", tint = accentColor)
                    }
                    IconButton(onClick = { showGoalDialog = true }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Editar meta diaria", tint = accentColor)
                    }
                }
            }
        }

        // Circular Progress Meter in Liters + Editable Quick-Add Buttons
        item {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.size(196.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 16.dp.toPx()
                            val pad = stroke / 2f + 6.dp.toPx()
                            val sz = Size(size.width - pad * 2, size.height - pad * 2)
                            drawArc(
                                color = if (tokens.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = sz,
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                brush = Brush.sweepGradient(listOf(accentColor, Color(0xFF38BDF8), accentColor)),
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = sz,
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatLiters(consumedMl),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "de ${formatLiters(goalMl)} (${(progress * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.labelSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        waterPrefs.quickPresetMl.forEach { ml ->
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAddIntake(ml, selectedDateKey)
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("fit_water_add_${ml}")
                            ) {
                                Icon(Icons.Outlined.Add, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(2.dp))
                                Text(formatLiters(ml), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Mini Weekly Bar Chart & Stats
        item {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Últimos 7 días",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Prom: ${String.format(Locale.US, "%.2f L", avgDailyLiters)} · Metas: $daysHitGoal",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().height(90.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        val maxBar = maxOf(goalMl, weekBars.maxOfOrNull { it.second } ?: goalMl).coerceAtLeast(1L)
                        weekBars.forEach { (label, valMl, dk) ->
                            val frac = (valMl.toFloat() / maxBar.toFloat()).coerceIn(0.06f, 1f)
                            val hit = valMl >= goalMl
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedDateKey = dk },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.65f)
                                        .height((62f * frac).dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                hit -> accentColor
                                                valMl > 0L -> accentColor.copy(alpha = 0.45f)
                                                else -> if (tokens.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                                            }
                                        )
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Own Calendar Heatmap
        item {
            CalendarHeatmapCard(
                title = "Calendario de hidratación",
                intensityByDateKey = heatmapMap,
                accentColor = accentColor,
                selectedDateKey = selectedDateKey,
                onSelectDate = { selectedDateKey = it },
                testTagPrefix = "fit_water_heatmap"
            )
        }

        // Intake History (Editable & Deletable)
        item {
            Text(
                text = "Historial de tomas (${dayEntries.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (dayEntries.isEmpty()) {
            item {
                Text(
                    text = "No hay tomas registradas este día. Usa los botones rápidos arriba.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.labelSecondary
                )
            }
        } else {
            items(dayEntries, key = { it.id }) { entry ->
                FluidCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatLiters(entry.ml),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                            Text(
                                text = timeFmt.format(Date(entry.timeMillis)),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.labelSecondary
                            )
                        }
                        IconButton(onClick = { editingEntry = entry }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Editar toma", tint = tokens.labelSecondary)
                        }
                        IconButton(onClick = { onDeleteEntry(entry) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Eliminar toma", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showGoalDialog) {
        WaterGoalDialog(
            currentGoalMl = goalMl,
            onSave = { newGoal ->
                onSetGoal(newGoal, selectedDateKey)
                showGoalDialog = false
            },
            onDismiss = { showGoalDialog = false }
        )
    }

    if (showPresetsDialog) {
        WaterPresetsDialog(
            currentPresetsMl = waterPrefs.quickPresetMl,
            onSave = { list ->
                onUpdatePresets(list)
                showPresetsDialog = false
            },
            onDismiss = { showPresetsDialog = false }
        )
    }

    editingEntry?.let { entry ->
        EditWaterEntryDialog(
            entry = entry,
            onSave = { newMl, newTimeMillis ->
                onUpdateEntry(entry, newMl, newTimeMillis)
                editingEntry = null
            },
            onDismiss = { editingEntry = null }
        )
    }

    if (showReminderDialog) {
        WaterReminderDialog(
            config = waterReminder,
            accentColor = accentColor,
            onSave = { updated ->
                if (updated.enabled) onRequestNotificationPermission()
                onUpdateWaterReminder(updated)
                showReminderDialog = false
            },
            onDismiss = { showReminderDialog = false }
        )
    }
}

@Composable
private fun WaterGoalDialog(currentGoalMl: Long, onSave: (Long) -> Unit, onDismiss: () -> Unit) {
    var goalLitersText by remember { mutableStateOf(String.format(Locale.US, "%.2f", currentGoalMl / 1000.0)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Meta diaria (Litros)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2.0, 2.5, 3.0, 3.5).forEach { l ->
                        TextButton(onClick = { goalLitersText = String.format(Locale.US, "%.1f", l) }) {
                            Text("${l}L")
                        }
                    }
                }
                OutlinedTextField(
                    value = goalLitersText,
                    onValueChange = { goalLitersText = it },
                    label = { Text("Manual (ej. 2.75)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val liters = goalLitersText.replace(",", ".").toDoubleOrNull() ?: 2.5
                onSave((liters * 1000.0).toLong().coerceIn(500L, 10000L))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun WaterPresetsDialog(currentPresetsMl: List<Long>, onSave: (List<Long>) -> Unit, onDismiss: () -> Unit) {
    var p1 by remember { mutableStateOf(String.format(Locale.US, "%.2f", (currentPresetsMl.getOrNull(0) ?: 250L) / 1000.0)) }
    var p2 by remember { mutableStateOf(String.format(Locale.US, "%.2f", (currentPresetsMl.getOrNull(1) ?: 500L) / 1000.0)) }
    var p3 by remember { mutableStateOf(String.format(Locale.US, "%.2f", (currentPresetsMl.getOrNull(2) ?: 750L) / 1000.0)) }
    var p4 by remember {
        mutableStateOf(currentPresetsMl.getOrNull(3)?.let { String.format(Locale.US, "%.2f", it / 1000.0) }.orEmpty())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar botones rápidos (L)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = p1, onValueChange = { p1 = it }, label = { Text("Botón 1 (L)") }, singleLine = true)
                OutlinedTextField(value = p2, onValueChange = { p2 = it }, label = { Text("Botón 2 (L)") }, singleLine = true)
                OutlinedTextField(value = p3, onValueChange = { p3 = it }, label = { Text("Botón 3 (L)") }, singleLine = true)
                OutlinedTextField(value = p4, onValueChange = { p4 = it }, label = { Text("Botón 4 opcional (L)") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val list = listOf(p1, p2, p3, p4)
                    .filter { it.isNotBlank() }
                    .mapNotNull { it.replace(",", ".").toDoubleOrNull() }
                    .map { (it * 1000.0).toLong().coerceIn(50L, 3000L) }
                    .ifEmpty { listOf(250L, 500L, 750L) }
                onSave(list)
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun EditWaterEntryDialog(entry: FitWaterEntry, onSave: (Long, Long) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }
    var litersText by remember(entry.id) { mutableStateOf(String.format(Locale.US, "%.2f", entry.ml / 1000.0)) }
    var selectedTimeMillis by remember(entry.id) { mutableStateOf(entry.timeMillis) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar toma de agua") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = litersText,
                    onValueChange = { litersText = it },
                    label = { Text("Cantidad en litros (L)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        .clickable {
                            val cal = Calendar.getInstance().apply { timeInMillis = selectedTimeMillis }
                            TimePickerDialog(
                                context,
                                { _, h, min ->
                                    cal.set(Calendar.HOUR_OF_DAY, h)
                                    cal.set(Calendar.MINUTE, min)
                                    cal.set(Calendar.SECOND, 0)
                                    selectedTimeMillis = cal.timeInMillis
                                },
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                true
                            ).show()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Hora registrada", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(timeFmt.format(Date(selectedTimeMillis)), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val liters = litersText.replace(",", ".").toDoubleOrNull() ?: (entry.ml / 1000.0)
                onSave((liters * 1000.0).toLong().coerceIn(10L, 5000L), selectedTimeMillis)
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun WaterReminderDialog(
    config: WaterReminderConfig,
    accentColor: Color,
    onSave: (WaterReminderConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var enabled by remember(config) { mutableStateOf(config.enabled) }
    var intervalHours by remember(config) { mutableIntStateOf(config.intervalHours) }
    var startHour by remember(config) { mutableIntStateOf(config.startHour) }
    var endHour by remember(config) { mutableIntStateOf(config.endHour) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Recordatorios de agua") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Activar avisos periódicos", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Text("Frecuencia", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 2, 3, 4).forEach { hrs ->
                        val sel = intervalHours == hrs
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) accentColor else accentColor.copy(alpha = 0.12f))
                                .clickable { intervalHours = hrs },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${hrs}h",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) Color.White else accentColor
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Desde: ${String.format(Locale.US, "%02d:00", startHour)}", style = MaterialTheme.typography.bodyMedium)
                    Row {
                        TextButton(onClick = { if (startHour > 5) startHour-- }) { Text("−") }
                        TextButton(onClick = { if (startHour < endHour - 2) startHour++ }) { Text("+") }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Hasta: ${String.format(Locale.US, "%02d:00", endHour)}", style = MaterialTheme.typography.bodyMedium)
                    Row {
                        TextButton(onClick = { if (endHour > startHour + 2) endHour-- }) { Text("−") }
                        TextButton(onClick = { if (endHour < 23) endHour++ }) { Text("+") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(WaterReminderConfig(enabled = enabled, intervalHours = intervalHours, startHour = startHour, endHour = endHour))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

private fun formatLiters(ml: Long): String {
    val l = ml / 1000.0
    return if (ml % 100L == 0L) String.format(Locale.US, "%.1f L", l)
    else String.format(Locale.US, "%.2f L", l)
}
