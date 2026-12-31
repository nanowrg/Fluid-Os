package com.example.ui.screens.fit

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.fit.FastingMetabolicPhases
import com.example.data.model.FitFast
import com.example.data.model.todayDateKey
import com.example.ui.components.CalendarHeatmapCard
import com.example.ui.components.FluidCard
import com.example.ui.components.LocalFluidContentPadding
import com.example.ui.theme.LocalFluidTokens
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max

@Composable
fun FitFastingTab(
    fasts: List<FitFast>,
    accentColor: Color,
    confirmEndFastTrigger: Long = 0L,
    onConfirmEndFastConsumed: () -> Unit = {},
    onStartFast: (targetHours: Long, startMillis: Long) -> Unit,
    onUpdateFast: (fast: FitFast, startMillis: Long, endMillis: Long, targetHours: Long) -> Unit,
    onFinishFast: (FitFast) -> Unit,
    onDeleteFast: (FitFast) -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val contentPadding = LocalFluidContentPadding.current
    val activeFast = remember(fasts) { fasts.firstOrNull { it.active } }
    val completedFasts = remember(fasts) {
        fasts.filter { !it.active && it.endMillis > it.startMillis }
            .sortedByDescending { it.startMillis }
    }

    val isResumed by com.example.ui.components.rememberIsAppResumed()
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(activeFast?.id, isResumed) {
        if (activeFast == null) return@LaunchedEffect
        nowMillis = System.currentTimeMillis()
        if (!isResumed) return@LaunchedEffect
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val todayKey = com.example.ui.components.rememberTodayDateKey()
    var lastTodayKey by remember { mutableStateOf(todayKey) }
    var selectedPresetHours by remember { mutableLongStateOf(16L) }
    var editingFast by remember { mutableStateOf<FitFast?>(null) }
    var selectedDateKey by remember { mutableStateOf(todayKey) }
    LaunchedEffect(todayKey) {
        if (selectedDateKey == lastTodayKey) {
            selectedDateKey = todayKey
        }
        lastTodayKey = todayKey
    }
    var showConfirmEndFastDialog by remember { mutableStateOf(false) }

    LaunchedEffect(confirmEndFastTrigger, activeFast?.id) {
        if (confirmEndFastTrigger > 0L && activeFast != null) {
            showConfirmEndFastDialog = true
            onConfirmEndFastConsumed()
        }
    }

    val elapsedMs = if (activeFast != null) (nowMillis - activeFast.startMillis).coerceAtLeast(0L) else 0L
    val elapsedHours = elapsedMs / 3_600_000.0
    val targetMs = (activeFast?.targetHours ?: selectedPresetHours) * 3_600_000L
    val progress = if (targetMs > 0L) (elapsedMs.toFloat() / targetMs.toFloat()).coerceIn(0f, 1f) else 0f
    val currentPhase = remember(elapsedHours.toInt(), activeFast != null) {
        FastingMetabolicPhases.phaseAtHours(elapsedHours)
    }

    val pulse = com.example.ui.components.rememberLifecycleGatedPulse(
        initialValue = 0f,
        targetValue = 1f,
        durationMillis = 2400,
        easing = FastOutSlowInEasing,
        repeatMode = RepeatMode.Reverse,
        staticValue = 0.5f,
        label = "fastingRingPulse"
    )

    val heatmapMap = remember(completedFasts, activeFast, nowMillis) {
        val map = mutableMapOf<String, Float>()
        completedFasts.forEach { f ->
            val hrs = (f.endMillis - f.startMillis) / 3_600_000f
            val intensity = (hrs / f.targetHours.coerceAtLeast(1L).toFloat()).coerceIn(0.2f, 1f)
            map[f.dateKey] = max(map[f.dateKey] ?: 0f, intensity)
        }
        activeFast?.let {
            map[it.dateKey] = max(map[it.dateKey] ?: 0f, progress.coerceAtLeast(0.25f))
        }
        map
    }

    // Complete fasting stats
    val totalHoursFasted = remember(completedFasts) {
        completedFasts.sumOf { (it.endMillis - it.startMillis).coerceAtLeast(0L) } / 3_600_000.0
    }
    val avgHours = if (completedFasts.isNotEmpty()) totalHoursFasted / completedFasts.size else 0.0
    val longestHours = remember(completedFasts) {
        completedFasts.maxOfOrNull { (it.endMillis - it.startMillis).coerceAtLeast(0L) }?.div(3_600_000.0) ?: 0.0
    }
    val hitTargetRate = remember(completedFasts) {
        if (completedFasts.isEmpty()) 0
        else (completedFasts.count { (it.endMillis - it.startMillis) >= it.targetHours * 3_600_000L } * 100) / completedFasts.size
    }

    val timeFmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.forLanguageTag("es-ES")) }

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
                        text = "Ayuno intermitente",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.heroTextColor
                    )
                    Text(
                        text = if (activeFast != null) "Notificación persistente activa" else "Elige tu ventana de ayuno",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.labelSecondary
                    )
                }
                if (activeFast != null) {
                    IconButton(onClick = { editingFast = activeFast }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Editar inicio de ayuno", tint = accentColor)
                    }
                }
            }
        }

        // Pulsing Progress Ring Hero Card
        item {
            val phaseColor = if (activeFast != null) Color(currentPhase.colorHex) else accentColor
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier.size(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 16.dp.toPx()
                            val pad = stroke / 2f + 10.dp.toPx()
                            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                            if (activeFast != null) {
                                drawCircle(
                                    color = phaseColor.copy(alpha = 0.08f + 0.10f * pulse),
                                    radius = size.minDimension / 2f - 2.dp.toPx(),
                                    center = Offset(size.width / 2f, size.height / 2f)
                                )
                            }
                            drawArc(
                                color = if (tokens.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                brush = Brush.sweepGradient(listOf(accentColor, phaseColor, accentColor)),
                                startAngle = -90f,
                                sweepAngle = 360f * (if (activeFast != null) progress else 0.02f),
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(stroke + (if (activeFast != null) 2.5f * pulse else 0f).dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (activeFast != null) currentPhase.shortTag else "LISTO",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = phaseColor
                            )
                            Text(
                                text = formatHms(elapsedMs),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (activeFast != null) {
                                    "Meta ${activeFast.targetHours}h · ${(progress * 100).toInt()}%"
                                } else {
                                    "Protocolo ${selectedPresetHours}:${24 - selectedPresetHours.coerceAtMost(23)}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.labelSecondary
                            )
                        }
                    }

                    if (activeFast != null) {
                        val estimatedEnd = activeFast.startMillis + activeFast.targetHours * 3_600_000L
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, null, tint = accentColor, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Inicio: ${timeFmt.format(Date(activeFast.startMillis))} · Fin: ${timeFmt.format(Date(estimatedEnd))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.labelSecondary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { editingFast = activeFast },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Outlined.Edit, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Editar inicio")
                            }
                            Button(
                                onClick = { onFinishFast(activeFast) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("fit_fasting_stop_button")
                            ) {
                                Icon(Icons.Outlined.Stop, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Finalizar")
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(14L, 16L, 18L, 20L).forEach { hrs ->
                                val selected = selectedPresetHours == hrs
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (selected) accentColor else accentColor.copy(alpha = 0.12f))
                                        .clickable { selectedPresetHours = hrs },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${hrs}h",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else accentColor
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = {
                                onRequestNotificationPermission()
                                onStartFast(selectedPresetHours, System.currentTimeMillis())
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("fit_fasting_start_button")
                        ) {
                            Icon(Icons.Outlined.PlayArrow, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Iniciar ayuno ${selectedPresetHours}h", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Horizontal Scrollable Metabolic Phases Timeline
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Fases metabólicas hora a hora",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(FastingMetabolicPhases.phases, key = { "${it.startHour}_${it.endHour}" }) { phase ->
                        val isCurrent = activeFast != null && elapsedHours >= phase.startHour && elapsedHours < phase.endHour
                        val isPassed = activeFast != null && elapsedHours >= phase.endHour
                        val pColor = Color(phase.colorHex)
                        Box(
                            modifier = Modifier
                                .width(196.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    when {
                                        isCurrent -> pColor.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)
                                        tokens.isDark -> Color(0xFF0A0A0E)
                                        else -> Color.White.copy(alpha = 0.88f)
                                    }
                                )
                                .border(
                                    width = if (isCurrent) 1.3.dp else 0.8.dp,
                                    color = if (isCurrent) pColor.copy(alpha = 0.55f + 0.4f * pulse)
                                    else if (isPassed) pColor.copy(alpha = 0.45f)
                                    else tokens.borderColor,
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .padding(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(if (isCurrent || isPassed) pColor else pColor.copy(alpha = 0.30f))
                                    )
                                    Text(
                                        text = "${phase.startHour}–${phase.endHour}h" + if (isCurrent) " · ACTIVA" else if (isPassed) " ✓" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = pColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = phase.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = phase.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.labelSecondary,
                                    maxLines = 3
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2x2 Complete Stats Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Estadísticas de ayuno",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FastStatBox("Promedio", String.format(Locale.US, "%.1fh", avgHours), accentColor, Modifier.weight(1f))
                    FastStatBox("Más largo", String.format(Locale.US, "%.1fh", longestHours), accentColor, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FastStatBox("Completados", "${completedFasts.size}", accentColor, Modifier.weight(1f))
                    FastStatBox("Meta cumplida", "$hitTargetRate%", accentColor, Modifier.weight(1f))
                }
            }
        }

        // Own Calendar Heatmap
        item {
            CalendarHeatmapCard(
                title = "Calendario de ayunos",
                intensityByDateKey = heatmapMap,
                accentColor = accentColor,
                selectedDateKey = selectedDateKey,
                onSelectDate = { selectedDateKey = it },
                testTagPrefix = "fit_fasting_heatmap"
            )
        }

        // Editable / Deletable History
        item {
            Text(
                text = "Historial de ayunos (${completedFasts.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (completedFasts.isEmpty()) {
            item {
                Text(
                    text = "Tus ayunos completados aparecerán aquí para editarlos o eliminarlos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.labelSecondary
                )
            }
        } else {
            items(completedFasts.take(25), key = { it.id }) { fast ->
                val hrs = (fast.endMillis - fast.startMillis) / 3_600_000.0
                val reachedGoal = hrs >= fast.targetHours
                FluidCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = String.format(Locale.US, "%.1f h / meta %dh", hrs, fast.targetHours) + if (reachedGoal) " ✓" else "",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (reachedGoal) accentColor else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${timeFmt.format(Date(fast.startMillis))} → ${timeFmt.format(Date(fast.endMillis))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.labelSecondary
                            )
                        }
                        IconButton(onClick = { editingFast = fast }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Editar ayuno", tint = tokens.labelSecondary)
                        }
                        IconButton(onClick = { onDeleteFast(fast) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Eliminar ayuno", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    editingFast?.let { fast ->
        EditFastDialog(
            fast = fast,
            onSave = { newStart, newEnd, newTarget ->
                onUpdateFast(fast, newStart, newEnd, newTarget)
                editingFast = null
            },
            onDismiss = { editingFast = null }
        )
    }

    if (showConfirmEndFastDialog && activeFast != null) {
        AlertDialog(
            onDismissRequest = { showConfirmEndFastDialog = false },
            title = { Text("¿Finalizar ayuno?") },
            text = {
                Text(
                    "Llevas ${formatHms(elapsedMs)} de tu meta de ${activeFast.targetHours} h. ¿Deseas guardar y terminar este ayuno?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmEndFastDialog = false
                        onFinishFast(activeFast)
                    }
                ) {
                    Text("Finalizar", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmEndFastDialog = false }) {
                    Text("Continuar ayuno")
                }
            }
        )
    }
}

@Composable
private fun FastStatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val tokens = LocalFluidTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = if (tokens.isDark) 0.14f else 0.08f))
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
    }
}

@Composable
private fun EditFastDialog(
    fast: FitFast,
    onSave: (startMillis: Long, endMillis: Long, targetHours: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val fmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.forLanguageTag("es-ES")) }
    var startMillis by remember(fast.id) { mutableLongStateOf(fast.startMillis) }
    var endMillis by remember(fast.id) {
        mutableLongStateOf(if (!fast.active && fast.endMillis > fast.startMillis) fast.endMillis else System.currentTimeMillis())
    }
    var targetHoursText by remember(fast.id) { mutableStateOf(fast.targetHours.toString()) }

    fun pickDateTime(initial: Long, onPicked: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply { timeInMillis = initial }
        DatePickerDialog(
            context,
            { _, y, m, d ->
                cal.set(Calendar.YEAR, y)
                cal.set(Calendar.MONTH, m)
                cal.set(Calendar.DAY_OF_MONTH, d)
                TimePickerDialog(
                    context,
                    { _, h, min ->
                        cal.set(Calendar.HOUR_OF_DAY, h)
                        cal.set(Calendar.MINUTE, min)
                        cal.set(Calendar.SECOND, 0)
                        onPicked(cal.timeInMillis)
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    true
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val durHours = if (!fast.active) ((endMillis - startMillis).coerceAtLeast(0L) / 3_600_000.0) else 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (fast.active) "Editar ayuno activo" else "Editar ayuno completado") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FastTimestampRow(
                    label = "Inicio del ayuno",
                    value = fmt.format(Date(startMillis)),
                    onClick = { pickDateTime(startMillis) { startMillis = it.coerceAtMost(System.currentTimeMillis()) } }
                )
                if (!fast.active) {
                    FastTimestampRow(
                        label = "Fin del ayuno (${String.format(Locale.US, "%.1f h", durHours)})",
                        value = fmt.format(Date(endMillis)),
                        onClick = { pickDateTime(endMillis) { endMillis = it.coerceAtLeast(startMillis + 60_000L) } }
                    )
                }
                OutlinedTextField(
                    value = targetHoursText,
                    onValueChange = { targetHoursText = it },
                    label = { Text("Meta de ayuno (horas)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val newTarget = targetHoursText.toLongOrNull()?.coerceIn(1L, 72L) ?: fast.targetHours
                val safeEnd = if (fast.active) 0L else endMillis.coerceAtLeast(startMillis + 60_000L)
                onSave(startMillis, safeEnd, newTarget)
            }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun FastTimestampRow(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        Icon(Icons.Outlined.Edit, contentDescription = label, modifier = Modifier.size(18.dp))
    }
}

private fun formatHms(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}
