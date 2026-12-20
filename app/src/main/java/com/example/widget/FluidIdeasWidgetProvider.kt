package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

class FluidIdeasWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { appWidgetId ->
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, FluidIdeasWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                ids.forEach { updateAppWidget(appContext, manager, it) }
            }
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val snapshot = WidgetSnapshotCache.loadSnapshot(context)
            val views = RemoteViews(context.packageName, R.layout.widget_fluid_ideas)

            views.setTextViewText(
                R.id.widget_count,
                if (snapshot.pendingCount == 1) "1 pendiente" else "${snapshot.pendingCount} pendientes"
            )

            val rowIds = listOf(R.id.widget_item_1, R.id.widget_item_2, R.id.widget_item_3)
            if (snapshot.topIdeas.isEmpty()) {
                views.setTextViewText(R.id.widget_item_1, "Tu flujo está despejado. Toca para capturar.")
                views.setViewVisibility(R.id.widget_item_1, View.VISIBLE)
                views.setViewVisibility(R.id.widget_item_2, View.GONE)
                views.setViewVisibility(R.id.widget_item_3, View.GONE)
            } else {
                rowIds.forEachIndexed { idx, viewId ->
                    val item = snapshot.topIdeas.getOrNull(idx)
                    if (item != null) {
                        views.setTextViewText(
                            viewId,
                            "${item.priorityScore} · ${item.title} (${item.projectName})"
                        )
                        views.setViewVisibility(viewId, View.VISIBLE)
                    } else {
                        views.setViewVisibility(viewId, View.GONE)
                    }
                }
            }

            val baseCode = appWidgetId * 100
            val captureIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_CAPTURE, true)
            }
            val capturePending = PendingIntent.getActivity(
                context,
                baseCode + 1,
                captureIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val voiceIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_VOICE, true)
            }
            val voicePending = PendingIntent.getActivity(
                context,
                baseCode + 2,
                voiceIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val rootIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val rootPending = PendingIntent.getActivity(
                context,
                baseCode + 0,
                rootIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            views.setOnClickPendingIntent(R.id.widget_root, rootPending)
            views.setOnClickPendingIntent(R.id.widget_capture_btn, capturePending)
            views.setOnClickPendingIntent(R.id.widget_voice_btn, voicePending)

            if (snapshot.topIdeas.isEmpty()) {
                views.setOnClickPendingIntent(R.id.widget_item_1, capturePending)
            } else {
                rowIds.forEachIndexed { idx, viewId ->
                    val item = snapshot.topIdeas.getOrNull(idx)
                    if (item != null && item.id.isNotBlank()) {
                        val itemIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(MainActivity.EXTRA_OPEN_IDEA_ID, item.id)
                        }
                        val itemPending = PendingIntent.getActivity(
                            context,
                            baseCode + 10 + idx,
                            itemIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(viewId, itemPending)
                    } else if (item != null) {
                        views.setOnClickPendingIntent(viewId, rootPending)
                    }
                }
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
