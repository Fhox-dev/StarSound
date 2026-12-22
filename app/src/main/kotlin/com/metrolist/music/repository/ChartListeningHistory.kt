package com.metrolist.music.repository

import android.content.Context
import com.metrolist.music.data.remote.ChartBackendPolicy

/** Accessed only from IO. Keep the sort snapshot fixed even if Home is recreated. */
internal object ChartListeningHistory {
    private var initial: Map<String, Long>? = null

    private fun storage(context: Context) =
        context.getSharedPreferences("chart_listening_ms", Context.MODE_PRIVATE)

    @Synchronized
    fun sessionOrder(context: Context): Map<String, Long> =
        initial ?: storage(context).all.mapNotNull { (code, value) ->
            (value as? Long)?.let { code to it }
        }.toMap().also { initial = it }

    @Synchronized
    fun record(context: Context, code: String, playedMs: Long) {
        if (playedMs <= 0L || !ChartBackendPolicy.supportsMarket(code)) return
        sessionOrder(context)
        val prefs = storage(context)
        prefs.edit().putLong(code, prefs.getLong(code, 0L) + playedMs).apply()
    }
}
