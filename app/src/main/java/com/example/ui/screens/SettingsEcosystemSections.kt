package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LocalDrink
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.SmokeFree
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ecosystem.DcaDisplayCurrency
import com.example.data.ecosystem.HabitSchedulePref
import com.example.data.ecosystem.RoutineReminderConfig
import com.example.data.ecosystem.WaterReminderConfig
import com.example.data.fit.WaterQuickPrefs
import com.example.data.model.FitSmokeConfig
import com.example.data.model.HabitItem
import com.example.ui.components.FluidCard
import com.example.ui.components.SagePillRow
import com.example.ui.theme.LocalFluidTokens
import java.util.Calendar
import java.util.Locale

private val SETTINGS_WEEKDAYS = listOf(
    Calendar.MONDAY to "L",
    Calendar.TUESDAY to "M",
    Calendar.WEDNESDAY to "X",
    Calendar.THURSDAY to "J",
    Calendar.FRIDAY to "V",
    Calendar.SATURDAY to "S",
    Calendar.SUNDAY to "D"
)

@Composable
internal fun SettingsMiniAppSectionHeader(
    title: String,
    subtitle: String,
    accentColor: Color
) {
    val tokens = LocalFluidTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.heroTextColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.labelSecondary
            )
        }
    }
}

@Composable
internal fun FitSettingsSection(
    accentColor: Color,
    routineReminder: RoutineReminderConfig,
    waterPrefs: WaterQuickPrefs,
    waterReminder: WaterReminderConfig,
    smokeConfig: FitSmokeConfig?,
    onUpdateRoutineReminder: (RoutineReminderConfig) -> Unit,
    onSetWaterGoal: (Long) -> Unit,
    onUpdateWaterPresets: (List<Long>) -> Unit,
    onUpdateWaterReminder: (WaterReminderConfig) -> Unit,
    onSaveSmokeConfig: (quitMillis: Long, cigsPerDay: Long, packPrice: Double, cigsPerPack: Long) -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalFluidTokens.current

    var routineExpanded by remember { mutableStateOf(false) }
    var waterGoalExpanded by remember { mutableStateOf(false) }
    var waterPresetsExpanded by remember { mutableStateOf(false) }
    var waterReminderExpanded by remember { mutableStateOf(false) }
    var smokeExpanded by remember { mutableStateOf(false) }

    val routineSummary = if (routineReminder.enabled) {
        String.format(
            Locale.US,
            "Activo · %02d:%02d / %02d:%02d",
            routineReminder.morningHour, routineReminder.morningMinute,
            routineReminder.afternoonHour, routineReminder.afternoonMinute
        )
    } else {
        "Desactivado · Configura bloques mañana/tarde"
    }

    val goalSummary = "${formatSettingsLiters(waterPrefs.defaultGoalMl)} diarios"
    val presetsSummary = waterPrefs.quickPresetMl.joinToString(" · ") { formatSettingsLiters(it) }
    val waterRemSummary = if (waterReminder.enabled) {
        "Cada ${waterReminder.intervalHours}h · ${String.format(Locale.US, "%02d:00–%02d:00", waterReminder.startHour, waterReminder.endHour)}"
    } else {
        "Desactivado · Frecuencia y horario"
    }
    val smokeDaysAgo = remember(smokeConfig?.quitMillis) {
        smokeConfig?.let { ((System.currentTimeMillis() - it.quitMillis) / 86_400_000L).coerceAtLeast(0L) } ?: 0L
    }
    val smokeSummary = "${smokeConfig?.cigsPerDay ?: 10L}/día · \$${smokeConfig?.packPrice ?: 5.0} cajetilla · ${smokeDaysAgo}d"

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1. Routine Reminders
        SagePillRow(
            icon = Icons.Outlined.FitnessCenter,
            title = "Fit · Recordatorios de rutina",
            subtitle = routineSummary,
            badgeText = if (routineReminder.enabled) "Activo" else null,
            badgeColor = accentColor,
            onClick = { routineExpanded = !routineExpanded },
            testTag = "settings_fit_routine_row"
        )
        AnimatedVisibility(visible = routineExpanded) {
            var enabled by remember(routineReminder) { mutableStateOf(routineReminder.enabled) }
            var mHour by remember(routineReminder) { mutableIntStateOf(routineReminder.morningHour) }
            var mMin by remember(routineReminder) { mutableIntStateOf(routineReminder.morningMinute) }
            var aHour by remember(routineReminder) { mutableIntStateOf(routineReminder.afternoonHour) }
            var aMin by remember(routineReminder) { mutableIntStateOf(routineReminder.afternoonMinute) }

            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Activar avisos diarios", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    SettingsTimeRow(
                        label = "Bloque mañana",
                        time = String.format(Locale.US, "%02d:%02d", mHour, mMin),
                        accentColor = accentColor,
                        onClick = {
                            TimePickerDialog(context, { _, h, min -> mHour = h; mMin = min }, mHour, mMin, true).show()
                        }
                    )
                    SettingsTimeRow(
                        label = "Bloque tarde",
                        time = String.format(Locale.US, "%02d:%02d", aHour, aMin),
                        accentColor = accentColor,
                        onClick = {
                            TimePickerDialog(context, { _, h, min -> aHour = h; aMin = min }, aHour, aMin, true).show()
                        }
                    )
                    Button(
                        onClick = {
                            if (enabled) onRequestNotificationPermission()
                            onUpdateRoutineReminder(
                                RoutineReminderConfig(
                                    enabled = enabled,
                                    morningHour = mHour,
                                    morningMinute = mMin,
                                    afternoonHour = aHour,
                                    afternoonMinute = aMin
                                )
                            )
                            routineExpanded = false
                        },
                        shape = tokens.buttonShape,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_fit_routine_save")
                    ) {
                        Text("Guardar recordatorios", color = Color(0xFF001A0C), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. Water Daily Goal
        SagePillRow(
            icon = Icons.Outlined.WaterDrop,
            title = "Fit · Meta diaria de agua",
            subtitle = goalSummary,
            onClick = { waterGoalExpanded = !waterGoalExpanded },
            testTag = "settings_fit_water_goal_row"
        )
        AnimatedVisibility(visible = waterGoalExpanded) {
            var goalText by remember(waterPrefs.defaultGoalMl) {
                mutableStateOf(String.format(Locale.US, "%.2f", waterPrefs.defaultGoalMl / 1000.0))
            }
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(2.0, 2.5, 3.0, 3.5).forEach { l ->
                            val lbl = String.format(Locale.US, "%.1f", l)
                            Surface(
                                onClick = { goalText = lbl },
                                shape = RoundedCornerShape(50),
                                color = accentColor.copy(alpha = 0.14f),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("${lbl}L", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accentColor)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = goalText,
                        onValueChange = { goalText = it },
                        label = { Text("Meta manual en litros (ej. 2.75)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val liters = goalText.replace(",", ".").toDoubleOrNull() ?: 2.5
                            onSetWaterGoal((liters * 1000.0).toLong().coerceIn(500L, 10000L))
                            waterGoalExpanded = false
                        },
                        shape = tokens.buttonShape,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_fit_water_goal_save")
                    ) {
                        Text("Guardar meta", color = Color(0xFF001A0C), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Water Quick Containers / Presets
        SagePillRow(
            icon = Icons.Outlined.LocalDrink,
            title = "Fit · Envases rápidos de agua",
            subtitle = presetsSummary,
            onClick = { waterPresetsExpanded = !waterPresetsExpanded },
            testTag = "settings_fit_water_presets_row"
        )
        AnimatedVisibility(visible = waterPresetsExpanded) {
            var p1 by remember(waterPrefs.quickPresetMl) {
                mutableStateOf(String.format(Locale.US, "%.2f", (waterPrefs.quickPresetMl.getOrNull(0) ?: 250L) / 1000.0))
            }
            var p2 by remember(waterPrefs.quickPresetMl) {
                mutableStateOf(String.format(Locale.US, "%.2f", (waterPrefs.quickPresetMl.getOrNull(1) ?: 500L) / 1000.0))
            }
            var p3 by remember(waterPrefs.quickPresetMl) {
                mutableStateOf(String.format(Locale.US, "%.2f", (waterPrefs.quickPresetMl.getOrNull(2) ?: 750L) / 1000.0))
            }
            var p4 by remember(waterPrefs.quickPresetMl) {
                mutableStateOf(waterPrefs.quickPresetMl.getOrNull(3)?.let { String.format(Locale.US, "%.2f", it / 1000.0) }.orEmpty())
            }
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Personaliza los botones rápidos en litros (L) que ves en Agua.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.labelSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = p1,
                            onValueChange = { p1 = it },
                            label = { Text("Botón 1 (L)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = p2,
                            onValueChange = { p2 = it },
                            label = { Text("Botón 2 (L)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = p3,
                            onValueChange = { p3 = it },
                            label = { Text("Botón 3 (L)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = p4,
                            onValueChange = { p4 = it },
                            label = { Text("Botón 4 opc.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            val list = listOf(p1, p2, p3, p4)
                                .filter { it.isNotBlank() }
                                .mapNotNull { it.replace(",", ".").toDoubleOrNull() }
                                .map { (it * 1000.0).toLong().coerceIn(50L, 3000L) }
                                .ifEmpty { listOf(250L, 500L, 750L) }
                            onUpdateWaterPresets(list)
                            waterPresetsExpanded = false
                        },
                        shape = tokens.buttonShape,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_fit_water_presets_save")
                    ) {
                        Text("Guardar envases", color = Color(0xFF001A0C), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 4. Water Reminders
        SagePillRow(
            icon = Icons.Outlined.NotificationsActive,
            title = "Fit · Recordatorios de agua",
            subtitle = waterRemSummary,
            badgeText = if (waterReminder.enabled) "Activo" else null,
            badgeColor = accentColor,
            onClick = { waterReminderExpanded = !waterReminderExpanded },
            testTag = "settings_fit_water_reminder_row"
        )
        AnimatedVisibility(visible = waterReminderExpanded) {
            var enabled by remember(waterReminder) { mutableStateOf(waterReminder.enabled) }
            var intervalHours by remember(waterReminder) { mutableIntStateOf(waterReminder.intervalHours) }
            var startHour by remember(waterReminder) { mutableIntStateOf(waterReminder.startHour) }
            var endHour by remember(waterReminder) { mutableIntStateOf(waterReminder.endHour) }

            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Activar avisos periódicos", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    Text("Frecuencia", style = MaterialTheme.typography.labelSmall, color = tokens.labelSecondary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 2, 3, 4).forEach { hrs ->
                            val sel = intervalHours == hrs
                            Surface(
                                onClick = { intervalHours = hrs },
                                shape = RoundedCornerShape(50),
                                color = if (sel) accentColor else accentColor.copy(alpha = 0.14f),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${hrs}h",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sel) Color(0xFF001A0C) else accentColor
                                    )
                                }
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
                            IconButton(onClick = { if (startHour > 5) startHour-- }) { Text("−", fontWeight = FontWeight.Bold) }
                            IconButton(onClick = { if (startHour < endHour - 2) startHour++ }) { Text("+", fontWeight = FontWeight.Bold) }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Hasta: ${String.format(Locale.US, "%02d:00", endHour)}", style = MaterialTheme.typography.bodyMedium)
                        Row {
                            IconButton(onClick = { if (endHour > startHour + 2) endHour-- }) { Text("−", fontWeight = FontWeight.Bold) }
                            IconButton(onClick = { if (endHour < 23) endHour++ }) { Text("+", fontWeight = FontWeight.Bold) }
                        }
                    }
                    Button(
                        onClick = {
                            if (enabled) onRequestNotificationPermission()
                            onUpdateWaterReminder(
                                WaterReminderConfig(
                                    enabled = enabled,
                                    intervalHours = intervalHours,
                                    startHour = startHour,
                                    endHour = endHour
                                )
                            )
                            waterReminderExpanded = false
                        },
                        shape = tokens.buttonShape,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_fit_water_reminder_save")
                    ) {
                        Text("Guardar avisos de agua", color = Color(0xFF001A0C), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 5. Smoke-Free Parameters
        SagePillRow(
            icon = Icons.Outlined.SmokeFree,
            title = "Fit · Parámetros sin humo",
            subtitle = smokeSummary,
            onClick = { smokeExpanded = !smokeExpanded },
            testTag = "settings_fit_smoke_row"
        )
        AnimatedVisibility(visible = smokeExpanded) {
            var daysAgoText by remember(smokeConfig?.quitMillis) {
                val d = smokeConfig?.let { ((System.currentTimeMillis() - it.quitMillis) / 86_400_000L).coerceAtLeast(0L) } ?: 0L
                mutableStateOf(d.toString())
            }
            var cpdText by remember(smokeConfig?.cigsPerDay) { mutableStateOf((smokeConfig?.cigsPerDay ?: 10L).toString()) }
            var priceText by remember(smokeConfig?.packPrice) { mutableStateOf((smokeConfig?.packPrice ?: 5.0).toString()) }
            var packText by remember(smokeConfig?.cigsPerPack) { mutableStateOf((smokeConfig?.cigsPerPack ?: 20L).toString()) }

            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = daysAgoText,
                            onValueChange = { daysAgoText = it },
                            label = { Text("Días sin fumar") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = cpdText,
                            onValueChange = { cpdText = it },
                            label = { Text("Cigarros / día") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it },
                            label = { Text("Precio cajetilla") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = packText,
                            onValueChange = { packText = it },
                            label = { Text("Cigarros / caj.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            val daysAgo = daysAgoText.toLongOrNull()?.coerceIn(0L, 5000L) ?: 0L
                            val quitMs = System.currentTimeMillis() - daysAgo * 86_400_000L
                            onSaveSmokeConfig(
                                quitMs,
                                cpdText.toLongOrNull()?.coerceIn(1L, 120L) ?: 10L,
                                priceText.replace(",", ".").toDoubleOrNull()?.coerceIn(0.0, 500.0) ?: 5.0,
                                packText.toLongOrNull()?.coerceIn(1L, 100L) ?: 20L
                            )
                            smokeExpanded = false
                        },
                        shape = tokens.buttonShape,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_fit_smoke_save")
                    ) {
                        Text("Guardar parámetros", color = Color(0xFF001A0C), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun HabitsSettingsSection(
    accentColor: Color,
    habits: List<HabitItem>,
    habitSchedules: Map<String, HabitSchedulePref>,
    onSaveHabitSchedule: (habitId: String, HabitSchedulePref) -> Unit,
    onUpdateHabit: (HabitItem, name: String, colorIndex: Int, targetPerWeek: Int, timeOfDay: String, archived: Boolean) -> Unit,
    onDeleteHabit: (HabitItem) -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalFluidTokens.current
    val activeHabits = remember(habits) { habits.filter { !it.archived } }
    val archivedHabits = remember(habits) { habits.filter { it.archived } }

    var schedulesExpanded by remember { mutableStateOf(false) }
    var archivedExpanded by remember { mutableStateOf(false) }

    val activeRemindersCount = remember(activeHabits, habitSchedules) {
        activeHabits.count { (habitSchedules[it.id]?.reminderEnabled) == true }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SagePillRow(
            icon = Icons.Outlined.CalendarMonth,
            title = "Hábitos · Horarios y recordatorios",
            subtitle = if (activeHabits.isEmpty()) {
                "Sin hábitos activos todavía"
            } else {
                "${activeHabits.size} activos · $activeRemindersCount con aviso diario"
            },
            badgeText = if (activeRemindersCount > 0) "$activeRemindersCount" else null,
            badgeColor = accentColor,
            onClick = { schedulesExpanded = !schedulesExpanded },
            testTag = "settings_habits_schedules_row"
        )
        AnimatedVisibility(visible = schedulesExpanded) {
            FluidCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activeHabits.isEmpty()) {
                        Text(
                            text = "Crea hábitos en la app Hábitos para ajustar aquí sus días y recordatorios.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.labelSecondary
                        )
                    } else {
                        activeHabits.forEachIndexed { idx, habit ->
                            val schedule = habitSchedules[habit.id] ?: HabitSchedulePref()
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = habit.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = schedule.reminderEnabled,
                                        onCheckedChange = { enable ->
                                            if (enable) onRequestNotificationPermission()
                                            onSaveHabitSchedule(habit.id, schedule.copy(reminderEnabled = enable))
                                        }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    SETTINGS_WEEKDAYS.forEach { (calDay, label) ->
                                        val sel = calDay in schedule.daysOfWeek
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(if (sel) accentColor else accentColor.copy(alpha = 0.14f))
                                                .clickable {
                                                    val next = if (sel && schedule.daysOfWeek.size > 1) {
                                                        schedule.daysOfWeek - calDay
                                                    } else {
                                                        schedule.daysOfWeek + calDay
                                                    }
                                                    onSaveHabitSchedule(habit.id, schedule.copy(daysOfWeek = next))
                                                    onUpdateHabit(
                                                        habit,
                                                        habit.name,
                                                        habit.colorIndex.toInt(),
                                                        next.size.coerceIn(1, 7),
                                                        habit.timeOfDay,
                                                        habit.archived
                                                    )
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (sel) Color(0xFF00141A) else accentColor
                                            )
                                        }
                                    }
                                }
                                if (schedule.reminderEnabled) {
                                    SettingsTimeRow(
                                        label = "Hora del aviso",
                                        time = String.format(Locale.US, "%02d:%02d", schedule.reminderHour, schedule.reminderMinute),
                                        accentColor = accentColor,
                                        onClick = {
                                            TimePickerDialog(
                                                context,
                                                { _, h, min ->
                                                    onSaveHabitSchedule(habit.id, schedule.copy(reminderHour = h, reminderMinute = min))
                                                },
                                                schedule.reminderHour,
                                                schedule.reminderMinute,
                                                true
                                            ).show()
                                        }
                                    )
                                }
                            }
                            if (idx < activeHabits.lastIndex) {
                                HorizontalDivider(color = tokens.labelSecondary.copy(alpha = 0.16f))
                            }
                        }
                    }
                }
            }
        }

        if (archivedHabits.isNotEmpty()) {
            SagePillRow(
                icon = Icons.Outlined.Archive,
                title = "Hábitos · Archivados",
                subtitle = "${archivedHabits.size} hábito(s) archivado(s)",
                onClick = { archivedExpanded = !archivedExpanded },
                testTag = "settings_habits_archived_row"
            )
            AnimatedVisibility(visible = archivedExpanded) {
                FluidCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        archivedHabits.forEach { arch ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = arch.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.labelSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(start = 4.dp)
                                )
                                IconButton(
                                    onClick = {
                                        onUpdateHabit(arch, arch.name, arch.colorIndex.toInt(), arch.targetPerWeek.toInt(), arch.timeOfDay, false)
                                    }
                                ) {
                                    Icon(Icons.Outlined.Unarchive, contentDescription = "Restaurar", tint = accentColor)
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
}

@Composable
internal fun DcaCurrencySettingCard(
    accentColor: Color,
    selectedCurrency: DcaDisplayCurrency,
    onSelectCurrency: (DcaDisplayCurrency) -> Unit
) {
    val tokens = LocalFluidTokens.current
    FluidCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.Payments, contentDescription = null, tint = accentColor, modifier = Modifier.size(19.dp))
                Column {
                    Text(
                        text = "Divisa base de DCA",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Convierte todos los saldos y movimientos",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.labelSecondary
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DcaDisplayCurrency.entries.forEach { curr ->
                    val active = curr == selectedCurrency
                    Surface(
                        onClick = { onSelectCurrency(curr) },
                        shape = RoundedCornerShape(50),
                        color = if (active) accentColor else accentColor.copy(alpha = 0.14f),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_dca_currency_${curr.code.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${curr.symbol} ${curr.code}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color(0xFF140826) else accentColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTimeRow(
    label: String,
    time: String,
    accentColor: Color,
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
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(time, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accentColor)
    }
}

private fun formatSettingsLiters(ml: Long): String {
    val l = ml / 1000.0
    return if (ml % 100L == 0L) String.format(Locale.US, "%.1f L", l)
    else String.format(Locale.US, "%.2f L", l)
}
