package com.example.widget

import android.content.Context
import com.example.data.model.IdeaItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class WidgetIdeaSnapshot(
    val id: String = "",
    val title: String,
    val projectName: String,
    val priorityScore: Int
)

data class WidgetSnapshot(
    val pendingCount: Int,
    val topIdeas: List<WidgetIdeaSnapshot>
)

/**
 * Lightweight local snapshot used solely by the Home Screen widget to render
 * top active priority ideas without spinning up Firestore or storing any credentials.
 */
object WidgetSnapshotCache {
    private const val FILE_NAME = "fluid_widget_snapshot.json"

    fun saveSnapshot(context: Context, ideas: List<IdeaItem>) {
        val active = ideas.filterNot { it.completed }
            .sortedByDescending { it.priorityScore }
        val top = active.take(3).map {
            WidgetIdeaSnapshot(
                id = it.id,
                title = it.title.take(1200),
                projectName = it.projectName.ifBlank { "Bandeja" }.take(24),
                priorityScore = it.priorityScore.toInt()
            )
        }
        runCatching {
            val arr = JSONArray()
            top.forEach { item ->
                arr.put(
                    JSONObject()
                        .put("id", item.id)
                        .put("title", item.title)
                        .put("projectName", item.projectName)
                        .put("priorityScore", item.priorityScore)
                )
            }
            val root = JSONObject()
                .put("pendingCount", active.size)
                .put("topIdeas", arr)
            File(context.applicationContext.filesDir, FILE_NAME).writeText(root.toString())
        }
    }

    fun loadSnapshot(context: Context): WidgetSnapshot {
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        if (!file.exists()) return WidgetSnapshot(0, emptyList())
        return runCatching {
            val root = JSONObject(file.readText())
            val pending = root.optInt("pendingCount", 0)
            val arr = root.optJSONArray("topIdeas") ?: JSONArray()
            val items = buildList {
                for (i in 0 until minOf(arr.length(), 3)) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        WidgetIdeaSnapshot(
                            id = obj.optString("id", ""),
                            title = obj.optString("title", ""),
                            projectName = obj.optString("projectName", "Bandeja"),
                            priorityScore = obj.optInt("priorityScore", 50)
                        )
                    )
                }
            }
            WidgetSnapshot(pendingCount = pending, topIdeas = items)
        }.getOrDefault(WidgetSnapshot(0, emptyList()))
    }
}
