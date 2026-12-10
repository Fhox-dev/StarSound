package com.metrolist.music.ui.component

import kotlin.time.TimeSource

private val monotonicTimeOrigin = TimeSource.Monotonic.markNow()

internal actual fun elapsedRealtimeMillis(): Long = monotonicTimeOrigin.elapsedNow().inWholeMilliseconds
