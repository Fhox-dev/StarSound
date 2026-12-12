/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.listentogether

/** Platform-independent timing and persisted-session rules used by the WebSocket adapter. */
object ListenTogetherSessionPolicy {
    const val MAX_RECONNECT_ATTEMPTS = 15
    const val INITIAL_RECONNECT_DELAY_MS = 1_000L
    const val MAX_RECONNECT_DELAY_MS = 120_000L
    const val PING_INTERVAL_MS = 25_000L
    const val MAX_LOG_ENTRIES = 500
    const val SESSION_GRACE_PERIOD_MS = 10 * 60 * 1_000L

    /** Keeps the existing reconnect curve; the caller supplies the platform RNG sample. */
    fun calculateBackoffDelayMs(
        attempt: Int,
        randomUnit: Double,
    ): Long {
        val exponentialDelay = INITIAL_RECONNECT_DELAY_MS * (2 shl minOf(attempt - 1, 4))
        val cappedDelay = minOf(exponentialDelay, MAX_RECONNECT_DELAY_MS)
        val jitter = (cappedDelay * 0.2 * randomUnit).toLong()
        return cappedDelay + jitter
    }

    fun hasValidPersistedSession(
        token: String,
        roomCode: String,
        timestampMillis: Long,
        nowMillis: Long,
    ): Boolean =
        token.isNotEmpty() &&
            roomCode.isNotEmpty() &&
            nowMillis - timestampMillis < SESSION_GRACE_PERIOD_MS
}
