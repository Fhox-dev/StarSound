package com.metrolist.music.utils.spotify

import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.utils.spotify.account.FavoriteSnapshot
import com.metrolist.music.utils.spotify.account.FavoriteSnapshotCodec
import com.metrolist.music.utils.spotify.account.SpotifyFavoriteTrack
import com.metrolist.music.utils.spotify.account.SpotifyTrackInfo
import com.metrolist.music.utils.spotify.account.toTrackInfo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class SpotifySongSearchTest {
    private val source = SpotifyExportTrack("Qui Quo Qua", listOf("Papa V"), 178, "spotify:track:one")
    private val song = SongItem("audio", source.title, listOf(Artist("Papa V", "artist")), thumbnail = "cover")

    @Test
    fun visibleSongUsesTheLiteralTitleAndStopsAfterOneSuggestion() = runTest {
        val calls = mutableListOf<String>()
        val track = source.copy(title = "Qui Quo Qua (feat. Guest)!")
        val result = SpotifySongSearch.find(track, null, true,
            suggestions = { calls += it; listOf(song) },
            songs = { error("Unexpected songs request") },
            summary = { error("Unexpected summary request") },
        )
        assertEquals(listOf(track.title), calls)
        assertEquals(song.copy(duration = 178), result)
    }

    @Test
    fun successfulBackgroundLookupNeedsOnlyOneRequest() = runTest {
        val result = SpotifySongSearch.find(source, null, false,
            suggestions = { error("Unexpected suggestion request") },
            songs = { assertEquals("Qui Quo Qua Papa V", it); listOf(song) },
            summary = { error("Unexpected summary request") },
        )
        assertEquals(song.id, result?.id)
    }

    @Test
    fun plainTitleRescuesAFilteredMissAndSkipsTheWrongFirstSuggestion() = runTest {
        val calls = mutableListOf<String>()
        val found = SpotifySongSearch.find(source, null, false,
            suggestions = { calls += it; listOf(song.copy(artists = listOf(Artist("Someone else", null)))) },
            songs = { calls += it; emptyList() },
            summary = { calls += it; listOf(song) },
        )
        assertEquals(listOf("Qui Quo Qua Papa V", "Qui Quo Qua", "Qui Quo Qua"), calls)
        assertEquals(song.id, found?.id)
    }

    @Test
    fun inconsistentCreditsDoNotHideTheRightSong() = runTest {
        val track = source.copy(title = "L’anima feat. Guest")
        val audio = song.copy(title = "L'anima (con Guest)")
        val found = SpotifySongSearch.find(track, null, true,
            suggestions = { emptyList() }, songs = { if (it == "L’anima") listOf(audio) else emptyList() },
            summary = { emptyList() },
        )
        assertEquals(audio.id, found?.id)
    }

    @Test
    fun aSingleArtistFieldCanContainTheCompleteSpotifyCredit() = runTest {
        val duet = source.copy(artists = listOf("Papa V", "Nerissima Serpe"))
        val joined = song.copy(artists = listOf(Artist("Papa V & Nerissima Serpe", null)))
        val wrong = joined.copy(id = "wrong", artists = listOf(Artist("Papa V & Other", null)))
        val found = SpotifySongSearch.find(duet, null, true, { listOf(wrong, joined) }, { emptyList() }, { emptyList() })
        assertEquals(joined.id, found?.id)
    }

    @Test
    fun rejectsOtherRecordingsEvenAtTheTopOfEveryPage() = runTest {
        val invalid = listOf(
            song.copy(id = ""),
            song.copy(isEpisode = true),
            song.copy(title = "Qui Quo Qua - Live"),
            song.copy(title = "Qui Quo Qua feat. Guest (Remix)"),
            song.copy(title = "Qui Quo Qua (feat. Guest - Live)"),
            song.copy(title = "Qui Quo Qua (Radio Edit)"),
            song.copy(artists = listOf(Artist("Papa V Tribute", null))),
            song.copy(duration = 240),
        )
        assertNull(SpotifySongSearch.find(source, null, true, { invalid }, { invalid }, { invalid }))
    }

    @Test
    fun slowOrFailedSuggestionsDoNotBlockTheSongsTab() = runTest {
        val result = SpotifySongSearch.find(source, null, true,
            suggestions = { delay(60_000); emptyList() },
            songs = { listOf(song) }, summary = { emptyList() },
        )
        assertEquals(1_600L, testScheduler.currentTime)
        assertEquals(song.id, result?.id)
    }

    @Test
    fun cancellationDoesNotStartFallbackSearches() = runTest {
        var calls = 0
        val job = launch {
            SpotifySongSearch.find(source, null, true, { calls++; delay(30_000); emptyList() },
                { calls++; emptyList() }, { calls++; emptyList() })
        }
        runCurrent()
        job.cancelAndJoin()
        assertEquals(1, calls)
    }

    @Test
    fun oldAndNewMetadataAreUsableWithoutASecondSpotifyRequest() {
        val legacy = SpotifyTrackInfo(source.title, "Papa V, Guest")
        assertEquals(listOf("Papa V", "Guest"), legacy.track("uri")?.artists)
        assertNull(legacy.copy(artist = "").track("uri"))
        val track = SpotifyFavoriteTrack("uri", source.title, listOf("Artist, Jr.", "Guest"), 178, "Album")
        val saved = FavoriteSnapshot(spotifyTrackInfo = mapOf("uri" to track.toTrackInfo()))
        val restored = FavoriteSnapshotCodec.decode(FavoriteSnapshotCodec.encode(saved))
        assertEquals(track, restored.spotifyTrackInfo["uri"]?.track("uri"))
    }
}
