package com.metrolist.music.data.remote

import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** Shared one-request-per-second limit for all MusicBrainz lookups in the app. */
object MusicBrainzRequestThrottle {
    private val mutex = Mutex()
    private var lastRequestAt: TimeMark? = null

    suspend fun awaitTurn() = mutex.withLock {
        val elapsed = lastRequestAt?.elapsedNow()
        val remaining = elapsed?.let { 1.seconds - it }
        if (remaining != null && remaining.isPositive()) delay(remaining)
        lastRequestAt = TimeSource.Monotonic.markNow()
    }
}
