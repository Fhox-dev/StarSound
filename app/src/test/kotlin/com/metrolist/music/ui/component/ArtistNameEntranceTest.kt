package com.metrolist.music.ui.component

import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtistNameEntranceTest {
    private class Clock(private val frameMillis: Long) : MonotonicFrameClock {
        var elapsed = -frameMillis

        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            elapsed += frameMillis
            check(elapsed < 1_000)
            return onFrame(elapsed * 1_000_000)
        }
    }

    @Test
    fun usesWholeCharactersAndKeepsLongNamesShort() {
        val clock = Clock(16)
        val offsets = (1..80).map { it * 2 }
        val frames = mutableListOf<Int>()
        runBlocking(clock) { typeArtistName(offsets) { frames.add(it) } }
        assertTrue(frames.all { it in offsets })
        assertTrue(frames.distinct().size in 2 until offsets.size)
        assertEquals(offsets.last(), frames.last())
        assertTrue(clock.elapsed in 325L..341L)
    }

    @Test
    fun lateFirstFrameStillShowsPartOfTheName() {
        val frames = mutableListOf<Int>()
        runBlocking(Clock(450)) { typeArtistName(listOf(1, 3)) { frames.add(it) } }
        assertEquals(listOf(1, 3), frames)
    }
}
