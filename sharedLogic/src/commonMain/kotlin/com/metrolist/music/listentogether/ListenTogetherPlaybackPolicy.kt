/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.listentogether

import kotlin.math.abs
import kotlin.math.max

/** Platform-independent timing and drift decisions for synchronized playback. */
object ListenTogetherPlaybackPolicy {
    const val SYNC_DEBOUNCE_THRESHOLD_MS = 1_000L
    const val POSITION_TOLERANCE_MS = 2_000L
    const val PLAYBACK_POSITION_TOLERANCE_MS = 3_000L

    fun adjustedPlaybackPosition(
        basePositionMs: Long,
        serverTimeMs: Long?,
        nowMs: Long,
    ): Long =
        serverTimeMs?.let { basePositionMs + max(0L, nowMs - it) } ?: basePositionMs

    fun positionDifferenceMs(
        currentPositionMs: Long,
        targetPositionMs: Long,
    ): Long = abs(currentPositionMs - targetPositionMs)

    fun shouldSeek(
        positionDifferenceMs: Long,
        toleranceMs: Long,
    ): Boolean = positionDifferenceMs > toleranceMs

    fun isSyncDebounceWindowActive(timeSinceLastSyncMs: Long): Boolean =
        timeSinceLastSyncMs < SYNC_DEBOUNCE_THRESHOLD_MS

    fun shouldDebouncePlaybackCommand(
        alreadyInRequestedState: Boolean,
        positionDifferenceMs: Long,
        timeSinceLastSyncMs: Long,
        positionToleranceMs: Long,
    ): Boolean =
        alreadyInRequestedState &&
            positionDifferenceMs < positionToleranceMs &&
            isSyncDebounceWindowActive(timeSinceLastSyncMs)
}
