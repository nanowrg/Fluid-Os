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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
    onAddIntake: (ml: Long, dateKey: String) -> Unit,
    onUpdateEntry: (FitWaterEntry, newMl: Long, newTimeMillis: Long) -> Unit,
    onDeleteEntry: (FitWaterEntry) -> Unit
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val contentPadding = LocalFluidContentPadding.current
    val todayKey = com.example.ui.components.rememberTodayDateKey()
    var lastTodayKey by remember { mutableStateOf(todayKey) }
    var selectedDateKey by remember { mutableStateOf(todayKey) }
    LaunchedEffect(todayKey) {
        if (selectedDateKey == lastTodayKey) {
            selectedDateKey = todayKey
        }
        lastTodayKey = todayKey
    }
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
    val weekBars = remember(waterLogs, waterEntries, selectedDateKey, todayKey, goalMl) {
        val cal = Calendar.getInstance()
        (6 downTo 0).map { daysAgo ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val dk = todayDateKey(c.timeInMillis)
            val entriesSum = waterEntries.filter { it.dateKey == dk }.sumOf { it.ml }
            val total = if (entriesSum > 0L) entriesSum else (waterLogs.firstOrNull { it.dateKey == dk }?.mlConsumed ?: 0L)
            val label = com.example.util.DateFormats.formatShortWeekdayEs(c.time).take(1).uppercase()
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
            Column(modifier = Modifier.fillMaxWidth()) {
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
        }

        // Circular Progress Meter in Liters + Editable Quick-Add Buttons
        item {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val waterPulse = com.example.ui.components.rememberSubtlePulse(0.75f, 1.0f, 1900, "waterGoalPulse")
                    Box(modifier = Modifier.size(196.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 16.dp.toPx()
                            val pad = stroke / 2f + 6.dp.toPx()
                            val sz = Size(size.width - pad * 2, size.height - pad * 2)
                            if (progress >= 0.85f) {
                                drawCircle(
                                    color = accentColor.copy(alpha = 0.08f + 0.09f * waterPulse),
                                    radius = size.minDimension / 2f - 2.dp.toPx(),
                                    center = Offset(size.width / 2f, size.height / 2f)
                                )
                            }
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
                    val maxBar = maxOf(goalMl, weekBars.maxOfOrNull { it.second } ?: goalMl).coerceAtLeast(1L)
                    val goalLineFraction = (goalMl.toFloat() / maxBar.toFloat()).coerceIn(0.15f, 1f)
                    Box(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                        Canvas(modifier = Modifier.fillMaxWidth().height(62.dp).align(Alignment.TopCenter)) {
                            val y = size.height * (1f - goalLineFraction)
                            drawLine(
                                color = accentColor.copy(alpha = 0.48f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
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
            val grouped = dayEntries.groupBy { entry ->
                val hr = Calendar.getInstance().apply { timeInMillis = entry.timeMillis }.get(Calendar.HOUR_OF_DAY)
                when {
                    hr < 12 -> "Mañana"
                    hr < 19 -> "Tarde"
                    else -> "Noche"
                }
            }
            listOf("Mañana", "Tarde", "Noche").forEach { period ->
                val list = grouped[period].orEmpty()
                if (list.isNotEmpty()) {
                    item(key = "water_group_$period") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 2.dp, end = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = period.uppercase(Locale.getDefault()),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                            Text(
                                text = formatLiters(list.sumOf { it.ml }),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.labelSecondary
                            )
                        }
                    }
                    items(list, key = { it.id }) { entry ->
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
        }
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

private fun formatLiters(ml: Long): String {
    val l = ml / 1000.0
    return if (ml % 100L == 0L) String.format(Locale.US, "%.1f L", l)
    else String.format(Locale.US, "%.2f L", l)
}
