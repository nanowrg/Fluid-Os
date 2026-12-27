package com.example.ui.screens.fit

import androidx.compose.runtime.Composable
import com.example.data.ecosystem.RoutineReminderConfig
import com.example.data.ecosystem.WaterReminderConfig
import com.example.data.fit.WaterQuickPrefs
import com.example.data.model.FitFast
import com.example.data.model.FitRoutineLog
import com.example.data.model.FitSmokeConfig
import com.example.data.model.FitSmokeDay
import com.example.data.model.FitWaterEntry
import com.example.data.model.FitWaterLog
import com.example.ui.theme.FitTab
import com.example.ui.theme.FluidMiniApp

/**
 * Modular Fit mini-app hub hosting 4 self-contained tabs.
 * Every tab includes its own calendar heatmap and statistics (no separate Progreso tab).
 */
@Composable
fun FitScreen(
    selectedTab: FitTab,
    routineLogs: List<FitRoutineLog>,
    fasts: List<FitFast>,
    waterLogs: List<FitWaterLog>,
    waterEntries: List<FitWaterEntry>,
    waterPrefs: WaterQuickPrefs,
    smokeConfig: FitSmokeConfig?,
    smokeDays: List<FitSmokeDay>,
    routineReminder: RoutineReminderConfig = RoutineReminderConfig(),
    waterReminder: WaterReminderConfig = WaterReminderConfig(),
    confirmEndFastTrigger: Long = 0L,
    onConfirmEndFastConsumed: () -> Unit = {},
    onUpdateRoutineReminder: (RoutineReminderConfig) -> Unit = {},
    onUpdateWaterReminder: (WaterReminderConfig) -> Unit = {},
    onToggleRoutineSession: (dateKey: String, routineId: String, isMorning: Boolean) -> Unit,
    onStartFast: (targetHours: Long, startMillis: Long) -> Unit,
    onUpdateFast: (fast: FitFast, startMillis: Long, endMillis: Long, targetHours: Long) -> Unit,
    onFinishFast: (FitFast) -> Unit,
    onDeleteFast: (FitFast) -> Unit,
    onAddWaterIntake: (ml: Long, dateKey: String) -> Unit,
    onUpdateWaterEntry: (FitWaterEntry, newMl: Long, newTimeMillis: Long) -> Unit,
    onDeleteWaterEntry: (FitWaterEntry) -> Unit,
    onSetWaterGoal: (goalMl: Long, dateKey: String) -> Unit,
    onUpdateWaterPresets: (List<Long>) -> Unit,
    onSaveSmokeConfig: (quitMillis: Long, cigsPerDay: Long, packPrice: Double, cigsPerPack: Long) -> Unit,
    onSetSmokeDayStatus: (dateKey: String, status: String) -> Unit,
    onRegisterSmokeRelapse: () -> Unit,
    onRequestNotificationPermission: () -> Unit
) {
    val accent = FluidMiniApp.FIT.resolvedAccent()

    when (selectedTab) {
        FitTab.WORKOUT -> FitRoutineTab(
            routineLogs = routineLogs,
            accentColor = accent,
            routineReminder = routineReminder,
            onUpdateRoutineReminder = onUpdateRoutineReminder,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onToggleSession = onToggleRoutineSession
        )
        FitTab.FASTING -> FitFastingTab(
            fasts = fasts,
            accentColor = accent,
            confirmEndFastTrigger = confirmEndFastTrigger,
            onConfirmEndFastConsumed = onConfirmEndFastConsumed,
            onStartFast = onStartFast,
            onUpdateFast = onUpdateFast,
            onFinishFast = onFinishFast,
            onDeleteFast = onDeleteFast,
            onRequestNotificationPermission = onRequestNotificationPermission
        )
        FitTab.WATER -> FitWaterTab(
            waterLogs = waterLogs,
            waterEntries = waterEntries,
            waterPrefs = waterPrefs,
            accentColor = accent,
            waterReminder = waterReminder,
            onUpdateWaterReminder = onUpdateWaterReminder,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onAddIntake = onAddWaterIntake,
            onUpdateEntry = onUpdateWaterEntry,
            onDeleteEntry = onDeleteWaterEntry,
            onSetGoal = onSetWaterGoal,
            onUpdatePresets = onUpdateWaterPresets
        )
        FitTab.SMOKE_FREE -> FitSmokeFreeTab(
            config = smokeConfig,
            smokeDays = smokeDays,
            accentColor = accent,
            onSaveConfig = onSaveSmokeConfig,
            onToggleDayStatus = onSetSmokeDayStatus,
            onRegisterRelapse = onRegisterSmokeRelapse
        )
    }
}
