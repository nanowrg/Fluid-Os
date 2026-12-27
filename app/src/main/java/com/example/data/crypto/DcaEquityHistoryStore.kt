package com.example.data.crypto

import android.content.Context
import com.example.data.model.DcaEquityPoint
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight local persistence for real-time DCA portfolio equity ticks so the LIVE
 * equity curve survives app restarts and keeps instant continuity.
 */
class DcaEquityHistoryStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadTicks(): List<DcaEquityPoint> = runCatching {
        val raw = prefs.getString(KEY_TICKS, "[]") ?: "[]"
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            DcaEquityPoint(
                timestampMillis = o.optLong("t", 0L),
                equityUsd = o.optDouble("e", 0.0),
                costBasisUsd = o.optDouble("c", 0.0)
            )
        }.filter { it.timestampMillis > 0L && it.equityUsd > 0.0 }
    }.getOrDefault(emptyList())

    fun saveTicks(ticks: List<DcaEquityPoint>) {
        val trimmed = ticks.takeLast(MAX_SAVED_TICKS)
        val arr = JSONArray()
        trimmed.forEach { pt ->
            arr.put(JSONObject().apply {
                put("t", pt.timestampMillis)
                put("e", pt.equityUsd)
                put("c", pt.costBasisUsd)
            })
        }
        prefs.edit().putString(KEY_TICKS, arr.toString()).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_TICKS).apply()
    }

    companion object {
        private const val PREFS_NAME = "dca_equity_history"
        private const val KEY_TICKS = "live_equity_ticks"
        private const val MAX_SAVED_TICKS = 120
    }
}
