package com.example.data.fit

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class WaterQuickPrefs(
    val defaultGoalMl: Long = 2500L,
    val quickPresetMl: List<Long> = listOf(250L, 500L, 750L)
)

/**
 * Lightweight local store for customizable water quick-add presets (in Liters UI, stored as ml)
 * and default daily hydration goal.
 */
class FitPrefsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _waterPrefs = MutableStateFlow(load())
    val waterPrefs: StateFlow<WaterQuickPrefs> = _waterPrefs.asStateFlow()

    fun updatePresets(presetsMl: List<Long>) {
        val clean = presetsMl.map { it.coerceIn(50L, 3000L) }.take(4).ifEmpty { listOf(250L, 500L, 750L) }
        prefs.edit()
            .putString(KEY_PRESETS, clean.joinToString(","))
            .apply()
        _waterPrefs.value = _waterPrefs.value.copy(quickPresetMl = clean)
    }

    fun updateDefaultGoal(goalMl: Long) {
        val clamped = goalMl.coerceIn(500L, 10000L)
        prefs.edit().putLong(KEY_GOAL_ML, clamped).apply()
        _waterPrefs.value = _waterPrefs.value.copy(defaultGoalMl = clamped)
    }

    fun applyFromCloud(defaultGoalMl: Long, quickPresetsMl: List<Long>) {
        val clampedGoal = defaultGoalMl.coerceIn(500L, 10000L)
        val cleanPresets = quickPresetsMl.map { it.coerceIn(50L, 3000L) }.take(4)
            .ifEmpty { listOf(250L, 500L, 750L) }
        prefs.edit()
            .putLong(KEY_GOAL_ML, clampedGoal)
            .putString(KEY_PRESETS, cleanPresets.joinToString(","))
            .apply()
        _waterPrefs.value = WaterQuickPrefs(defaultGoalMl = clampedGoal, quickPresetMl = cleanPresets)
    }

    private fun load(): WaterQuickPrefs {
        val goal = prefs.getLong(KEY_GOAL_ML, 2500L).coerceIn(500L, 10000L)
        val raw = prefs.getString(KEY_PRESETS, "250,500,750").orEmpty()
        val list = raw.split(",").mapNotNull { it.trim().toLongOrNull() }
            .map { it.coerceIn(50L, 3000L) }
            .take(4)
            .ifEmpty { listOf(250L, 500L, 750L) }
        return WaterQuickPrefs(defaultGoalMl = goal, quickPresetMl = list)
    }

    companion object {
        private const val PREFS_NAME = "fit_water_prefs"
        private const val KEY_GOAL_ML = "default_goal_ml"
        private const val KEY_PRESETS = "quick_presets_ml"
    }
}
