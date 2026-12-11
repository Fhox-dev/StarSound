package com.metrolist.music.playback

/** Platform-independent timing and fade rules for the playback sleep timer. */
object SleepTimerPolicy {
    const val TICK_INTERVAL_MILLIS = 1_000L
    const val FADE_OUT_WINDOW_MILLIS = 60_000L

    fun volumeMultiplierForRemainingTime(remainingMillis: Long): Float {
        if (remainingMillis >= FADE_OUT_WINDOW_MILLIS) return 1f
        return (remainingMillis.toFloat() / FADE_OUT_WINDOW_MILLIS).coerceIn(0f, 1f)
    }
}
