package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import java.util.Locale

data class EcosystemWidgetSnapshot(
    val fastingActive: Boolean = false,
    val fastingLabel: String = "Sin ayuno",
    val waterMl: Long = 0L,
    val waterGoalMl: Long = 2500L,
    val habitsDone: Int = 0,
    val habitsTotal: Int = 0,
    val routineDone: Int = 0,
    val ideasPending: Int = 0
)

object EcosystemWidgetCache {
    private const val PREFS_NAME = "fluid_ecosystem_widget_cache"

    fun save(context: Context, snapshot: EcosystemWidgetSnapshot) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean("fast_active", snapshot.fastingActive)
            .putString("fast_label", snapshot.fastingLabel.take(40))
            .putLong("water_ml", snapshot.waterMl)
            .putLong("water_goal", snapshot.waterGoalMl)
            .putInt("habits_done", snapshot.habitsDone)
            .putInt("habits_total", snapshot.habitsTotal)
            .putInt("routine_done", snapshot.routineDone)
            .putInt("ideas_pending", snapshot.ideasPending)
            .apply()
    }

    fun load(context: Context): EcosystemWidgetSnapshot {
        val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return EcosystemWidgetSnapshot(
            fastingActive = p.getBoolean("fast_active", false),
            fastingLabel = p.getString("fast_label", "Sin ayuno") ?: "Sin ayuno",
            waterMl = p.getLong("water_ml", 0L),
            waterGoalMl = p.getLong("water_goal", 2500L).coerceAtLeast(500L),
            habitsDone = p.getInt("habits_done", 0),
            habitsTotal = p.getInt("habits_total", 0),
            routineDone = p.getInt("routine_done", 0),
            ideasPending = p.getInt("ideas_pending", 0)
        )
    }
}

class FluidEcosystemWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id -> updateWidget(context, appWidgetManager, id) }
    }

    companion object {
        fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, FluidEcosystemWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                ids.forEach { updateWidget(appContext, manager, it) }
            }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val snap = EcosystemWidgetCache.load(context)
            val views = RemoteViews(context.packageName, R.layout.widget_fluid_ecosystem)

            views.setTextViewText(R.id.eco_widget_fasting, if (snap.fastingActive) "Ayuno: ${snap.fastingLabel}" else "Ayuno: libre")
            views.setTextViewText(
                R.id.eco_widget_water,
                String.format(Locale.US, "Agua: %.1f/%.1fL", snap.waterMl / 1000.0, snap.waterGoalMl / 1000.0)
            )
            views.setTextViewText(R.id.eco_widget_habits, "Hábitos: ${snap.habitsDone}/${snap.habitsTotal}")
            views.setTextViewText(R.id.eco_widget_routine, "Rutina: ${snap.routineDone}/2 · Ideas: ${snap.ideasPending}")

            val base = widgetId * 20 + 7000
            views.setOnClickPendingIntent(R.id.eco_widget_root, launchPending(context, base, "ideas", ""))
            views.setOnClickPendingIntent(R.id.eco_widget_fasting, launchPending(context, base + 1, "fit", "FASTING"))
            views.setOnClickPendingIntent(R.id.eco_widget_water, launchPending(context, base + 2, "fit", "WATER"))
            views.setOnClickPendingIntent(R.id.eco_widget_habits, launchPending(context, base + 3, "habits", "TODAY"))
            views.setOnClickPendingIntent(R.id.eco_widget_routine, launchPending(context, base + 4, "fit", "WORKOUT"))

            manager.updateAppWidget(widgetId, views)
        }

        private fun launchPending(context: Context, reqCode: Int, miniApp: String, miniTab: String): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_MINI_APP, miniApp)
                if (miniTab.isNotBlank()) putExtra(MainActivity.EXTRA_OPEN_MINI_TAB, miniTab)
            }
            return PendingIntent.getActivity(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
