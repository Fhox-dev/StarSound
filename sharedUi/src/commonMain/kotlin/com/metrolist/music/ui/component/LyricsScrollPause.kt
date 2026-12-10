package com.metrolist.music.ui.component

/** Resume on a lyric change only after the finger has had time to leave the page. */
class LyricsScrollPause(private val clock: () -> Long = ::elapsedRealtimeMillis) {
    private var touching = false
    private var releasedAt = 0L

    fun touchStarted() {
        touching = true
    }

    fun touchReleased() {
        touching = false
        manualScroll()
    }

    fun manualScroll() {
        releasedAt = clock()
    }

    fun canResume(): Boolean =
        !touching && clock() - releasedAt >= 1_500L
}

internal expect fun elapsedRealtimeMillis(): Long
