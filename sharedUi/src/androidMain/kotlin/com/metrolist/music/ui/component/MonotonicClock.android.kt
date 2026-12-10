package com.metrolist.music.ui.component

import android.os.SystemClock

internal actual fun elapsedRealtimeMillis(): Long = SystemClock.elapsedRealtime()
