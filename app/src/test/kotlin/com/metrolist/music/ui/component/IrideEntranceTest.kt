package com.metrolist.music.ui.component

import androidx.compose.runtime.BroadcastFrameClock
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IrideEntranceTest {
    @Test
    fun dockOnlyPreviewsAnEntranceAndTracksUseAShorterLead() {
        val edge = 700f
        assertEquals(0f, dockPreview(721f, edge, 160f, 20f), 0f)
        assertEquals(0.08f, dockPreview(710f, edge, 160f, 20f), 0.001f)
        assertEquals(0f, dockPreview(710f, edge, 40f, 20f), 0f)
        assertEquals(0.16f, dockPreview(edge, edge, 40f, 20f), 0f)
        // Opening the mini player moves the threshold up, away from the same track.
        assertEquals(0f, dockPreview(edge, edge - 56f, 40f, 20f), 0f)
    }

    @Test
    fun visibleTracksStartIndividuallyInReadingOrder() = runBlocking {
        val clock = BroadcastFrameClock()
        val page = DetailMotion(reduced = false, simplified = false)
        val requests = listOf(
            EntranceSlot(top = 350f, start = 100f),
            EntranceSlot(top = 210f, start = 100f),
            EntranceSlot(top = 280f, start = 100f),
            EntranceSlot(top = 350f, start = 200f),
        ).map { async(clock, start = CoroutineStart.UNDISPATCHED) { page.delayFor(it) } }
        clock.sendFrame(0)
        val step = IrideEntrance.stepMs
        assertEquals(listOf(2 * step, 0, step, 3 * step), requests.awaitAll())

        // An item discarded by prefetch cannot delay the next visible row.
        val removed = async(clock, start = CoroutineStart.UNDISPATCHED) {
            page.delayFor(EntranceSlot(0f, 0f))
        }
        removed.cancelAndJoin()
        val next = async(clock, start = CoroutineStart.UNDISPATCHED) {
            page.delayFor(EntranceSlot(800f, 0f))
        }
        clock.sendFrame(16_000_000L)
        assertEquals(0, next.await())
    }

    @Test
    fun staggerIsBoundedAndTheLandingNeverReverses() {
        for (size in listOf(1, 4, 8, 24, 60)) {
            val delays = List(size) { IrideEntrance.delayMs(it, size) }
            assertEquals(0, delays.first())
            assertTrue(delays.last() <= 350)
            assertTrue(delays.zipWithNext().all { (a, b) -> b > a })
        }
        val frames = (0..400).map { IrideEntrance.progress(it.toFloat(), 24f, IrideEntrance.itemMs.toFloat()) }
        assertEquals(0f, frames.first(), 0f)
        assertEquals(1f, frames.last(), 0f)
        assertTrue(frames.zipWithNext().all { (a, b) -> b >= a })
    }
}
