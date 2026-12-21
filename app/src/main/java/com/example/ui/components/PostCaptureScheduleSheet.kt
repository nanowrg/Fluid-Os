package com.example.ui.components

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalFluidTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class QuickReminderPreset(val id: String, val label: String) {
    NONE("none", "Sin alerta"),
    IN_1H("1h", "En 1 h"),
    IN_3H("3h", "En 3 h"),
    TOMORROW_9("tomorrow_9", "Mañana 9:00"),
    CUSTOM("custom", "Otra hora…")
}

private enum class QuickDuePreset(val id: String, val label: String) {
    NONE("none", "Sin fecha"),
    TODAY("today", "Hoy"),
    TOMORROW("tomorrow", "Mañana"),
    NEXT_MONDAY("next_monday", "Próx. lunes"),
    CUSTOM("custom", "Otra fecha…")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostCaptureScheduleSheet(
    ideaPreviewText: String,
    attachmentCount: Int = 0,
    onSkip: () -> Unit,
    onConfirm: (dueAtMillis: Long, reminderAtMillis: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalFluidTokens.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var reminderPreset by remember { mutableStateOf(QuickReminderPreset.NONE) }
    var reminderAtMillis by remember { mutableLongStateOf(0L) }
    var duePreset by remember { mutableStateOf(QuickDuePreset.NONE) }
    var dueAtMillis by remember { mutableLongStateOf(0L) }
    var showDatePicker by remember { mutableStateOf(false) }

    val hasSelection = reminderAtMillis > 0L || dueAtMillis > 0L
    val timeFormatter = remember { SimpleDateFormat("d MMM · HH:mm", Locale.forLanguageTag("es-ES")) }
    val dateFormatter = remember { SimpleDateFormat("EEE d MMM", Locale.forLanguageTag("es-ES")) }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = tokens.accentSolid,
        selectedLabelColor = tokens.onAccentSolid,
        selectedLeadingIconColor = tokens.onAccentSolid,
        containerColor = if (tokens.isDark) {
            Color.White.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        labelColor = MaterialTheme.colorScheme.onSurface
    )

    val openCustomTimePicker = {
        val base = Calendar.getInstance()
        val initialHour = (base.get(Calendar.HOUR_OF_DAY) + 1) % 24
        val initialMinute = 0
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val chosen = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hourOfDay)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= System.currentTimeMillis() + 30_000L) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }
                reminderPreset = QuickReminderPreset.CUSTOM
                reminderAtMillis = chosen.timeInMillis
            },
            initialHour,
            initialMinute,
            true
        ).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "¿Añadir alerta o fecha?",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Por defecto se guarda limpia, sin recordatorio ni vencimiento.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (tokens.isDark) {
                        Color.White.copy(alpha = 0.06f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(0.7.dp, tokens.borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = ideaPreviewText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (attachmentCount > 0) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(tokens.accentSolid.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AttachFile,
                                    contentDescription = null,
                                    tint = tokens.accentSolid,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "$attachmentCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Alerta (opcional)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = tokens.accentSolid,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Alerta",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (reminderAtMillis > 0L) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = timeFormatter.format(Date(reminderAtMillis)),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.accentSolid,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(tokens.accentSolid.copy(alpha = if (tokens.isDark) 0.22f else 0.11f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickReminderPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = reminderPreset == preset,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                when (preset) {
                                    QuickReminderPreset.NONE -> {
                                        reminderPreset = QuickReminderPreset.NONE
                                        reminderAtMillis = 0L
                                    }
                                    QuickReminderPreset.IN_1H -> {
                                        reminderPreset = QuickReminderPreset.IN_1H
                                        reminderAtMillis = System.currentTimeMillis() + 60L * 60_000L
                                    }
                                    QuickReminderPreset.IN_3H -> {
                                        reminderPreset = QuickReminderPreset.IN_3H
                                        reminderAtMillis = System.currentTimeMillis() + 3L * 60L * 60_000L
                                    }
                                    QuickReminderPreset.TOMORROW_9 -> {
                                        val tomorrow9 = Calendar.getInstance().apply {
                                            add(Calendar.DAY_OF_YEAR, 1)
                                            set(Calendar.HOUR_OF_DAY, 9)
                                            set(Calendar.MINUTE, 0)
                                            set(Calendar.SECOND, 0)
                                            set(Calendar.MILLISECOND, 0)
                                        }
                                        reminderPreset = QuickReminderPreset.TOMORROW_9
                                        reminderAtMillis = tomorrow9.timeInMillis
                                    }
                                    QuickReminderPreset.CUSTOM -> openCustomTimePicker()
                                }
                            },
                            label = {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = if (preset == QuickReminderPreset.CUSTOM) {
                                {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            } else null,
                            shape = tokens.chipShape,
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = reminderPreset == preset,
                                borderColor = tokens.borderColor,
                                selectedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("post_capture_reminder_${preset.id}")
                        )
                    }
                }
            }

            // Fecha de vencimiento (opcional)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = tokens.accentSolid,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Fecha de vencimiento",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (dueAtMillis > 0L) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = dateFormatter.format(Date(dueAtMillis))
                                .replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.accentSolid,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(tokens.accentSolid.copy(alpha = if (tokens.isDark) 0.22f else 0.11f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickDuePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = duePreset == preset,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                when (preset) {
                                    QuickDuePreset.NONE -> {
                                        duePreset = QuickDuePreset.NONE
                                        dueAtMillis = 0L
                                    }
                                    QuickDuePreset.TODAY -> {
                                        duePreset = QuickDuePreset.TODAY
                                        dueAtMillis = endOfLocalDayMillis(0)
                                    }
                                    QuickDuePreset.TOMORROW -> {
                                        duePreset = QuickDuePreset.TOMORROW
                                        dueAtMillis = endOfLocalDayMillis(1)
                                    }
                                    QuickDuePreset.NEXT_MONDAY -> {
                                        duePreset = QuickDuePreset.NEXT_MONDAY
                                        dueAtMillis = nextMondayEndMillis()
                                    }
                                    QuickDuePreset.CUSTOM -> showDatePicker = true
                                }
                            },
                            label = {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            shape = tokens.chipShape,
                            colors = chipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = duePreset == preset,
                                borderColor = tokens.borderColor,
                                selectedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("post_capture_due_${preset.id}")
                        )
                    }
                }
            }

            // Action row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!hasSelection) {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSkip()
                        },
                        shape = tokens.buttonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentSolid,
                            contentColor = tokens.onAccentSolid
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("post_capture_skip_button")
                    ) {
                        Text(
                            text = "Omitir y guardar",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSkip()
                        },
                        shape = tokens.buttonShape,
                        border = BorderStroke(1.dp, tokens.glassBorderBottom),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(50.dp)
                            .testTag("post_capture_skip_button")
                    ) {
                        Text(
                            text = "Omitir",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onConfirm(dueAtMillis, reminderAtMillis)
                        },
                        shape = tokens.buttonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentSolid,
                            contentColor = tokens.onAccentSolid
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .testTag("post_capture_save_button")
                    ) {
                        Text(
                            text = when {
                                reminderAtMillis > 0L && dueAtMillis > 0L -> "Guardar con ambos"
                                reminderAtMillis > 0L -> "Guardar con alerta"
                                else -> "Guardar con fecha"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = if (dueAtMillis > 0L) dueAtMillis else System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val utcSelected = datePickerState.selectedDateMillis
                        if (utcSelected != null) {
                            duePreset = QuickDuePreset.CUSTOM
                            dueAtMillis = utcMidnightToLocalEndOfDay(utcSelected)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun endOfLocalDayMillis(daysOffset: Int): Long {
    return Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, daysOffset)
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun nextMondayEndMillis(): Long {
    val cal = Calendar.getInstance()
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val daysUntilMonday = when (dayOfWeek) {
        Calendar.SUNDAY -> 1
        Calendar.MONDAY -> 7
        else -> (Calendar.SATURDAY - dayOfWeek) + 2
    }
    return endOfLocalDayMillis(daysUntilMonday)
}

private fun utcMidnightToLocalEndOfDay(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
