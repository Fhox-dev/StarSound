package com.metrolist.music.ui.component

import kotlinx.browser.window

internal actual fun elapsedRealtimeMillis(): Long = window.performance.now().toLong()
