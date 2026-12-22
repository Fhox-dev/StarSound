package com.metrolist.music.utils.spotify

import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.utils.spotify.account.SpotifyFavoriteTrack
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class SpotifyTrackLoadingTest {
    private val track = SpotifyFavoriteTrack("uri", "Song", listOf("Artist"), 180, "Album")
    private val song = SongItem("id", "Song", listOf(Artist("Artist", null)), thumbnail = "cover")

    @Test
    fun aSlowTrackDoesNotBlockOtherRowsOrTheNextPage() = runTest {
        val savedAt = mutableMapOf<Int, Long>()
        var active = 0
        var peak = 0
        (1..24).asFlow().mapSpotifyTracks(8) { id ->
            peak = maxOf(peak, ++active)
            delay(if (id == 1) 5_000L else 50L)
            active--
            id
        }.collectReadyTracks { batch ->
            batch.forEach { savedAt[it] = testScheduler.currentTime }
        }
        assertEquals(8, peak)
        assertEquals(24, savedAt.size)
        assertEquals(150L, savedAt[2])
        assertEquals(150L, savedAt[9])
        assertEquals(5_100L, savedAt[1])
    }

    @Test
    fun scrollingAndBackgroundImportShareOneSearchAndReuseTheAnswer() = runTest {
        var calls = 0
        val requests = SpotifyTrackRequests(this) { _, _ -> calls++; delay(500); song }
        val visible = async { requests.find(track, true) }
        runCurrent()
        val background = async { requests.find(track, false) }
        runCurrent()
        visible.cancelAndJoin()
        assertEquals(song, background.await())
        assertEquals(song, requests.find(track, true))
        assertEquals(1, calls)
    }

    @Test
    fun aMissIsNotCachedAsASuccess() = runTest {
        var calls = 0
        val requests = SpotifyTrackRequests(this) { _, _ -> if (++calls == 1) null else song }
        assertNull(requests.find(track, false))
        assertEquals(song, requests.find(track, true))
        assertEquals(2, calls)
    }
}
