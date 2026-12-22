package com.metrolist.music.repository

import com.metrolist.music.data.remote.ChartTrack
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ChartRowLoaderTest {
    private val track = ChartTrack(6, "0lizgQ7Qw35od7CYaoMBZb", "Santa Tell Me", listOf("Ariana Grande"), 100)

    @Test
    fun preloadsAllRanksWithoutScrolling() = runTest {
        val seen = mutableSetOf<Int>()
        val loader = ChartRowLoader(this) { row, _ -> seen.add(row.rank) }
        loader.preload((1..100).map { track.copy(rank = it, spotifyId = it.toString()) })
        assertEquals((1..100).toSet(), seen)
    }

    @Test
    fun startsFirstEightRanksTogetherAndBoundsTheRest() = runTest {
        var active = 0
        var peak = 0
        val loader = ChartRowLoader(this) { _, _ ->
            peak = maxOf(peak, ++active)
            delay(100)
            active--
            true
        }
        loader.preload((1..100).map { track.copy(rank = it, spotifyId = it.toString()) })
        assertEquals(8, peak)
        assertEquals(1_300L, testScheduler.currentTime)
    }

    @Test
    fun recycledRowRejoinsPendingRequestWithoutCancellingIt() = runTest {
        val answer = CompletableDeferred<Boolean>()
        var calls = 0
        val loader = ChartRowLoader(this) { _, _ -> calls++; answer.await() }
        val row = launch { loader.whileVisible(track, online = true) }
        advanceTimeBy(150)
        row.cancelAndJoin()
        val joined = loader.request(track)
        answer.complete(true)
        assertTrue(joined.await())
        assertEquals(1, calls)
    }

    @Test
    fun recoversFromTransientFailureAndEmptyPageWithoutWaitingAMinute() = runTest {
        val attempts = mutableListOf<Long>()
        val loader = ChartRowLoader(this) { _, retry ->
            assertTrue(retry)
            attempts += testScheduler.currentTime
            when (attempts.size) {
                1 -> error("Connection interrupted")
                2 -> false
                else -> true
            }
        }
        loader.whileVisible(track, online = true)
        assertEquals(listOf(100L, 850L, 2_350L), attempts)
    }

    @Test
    fun shortFlingAndOfflineRowsDoNotStartRetryLoops() = runTest {
        var calls = 0
        val loader = ChartRowLoader(this) { _, retry ->
            calls++
            assertEquals(false, retry)
            false
        }
        val row = launch { loader.whileVisible(track, online = true) }
        advanceTimeBy(50)
        row.cancelAndJoin()
        assertEquals(0, calls)
        loader.whileVisible(track, online = false)
        assertEquals(1, calls)
    }
}
