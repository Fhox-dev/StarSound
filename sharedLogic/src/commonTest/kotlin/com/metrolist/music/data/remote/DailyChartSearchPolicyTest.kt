package com.metrolist.music.data.remote

import com.metrolist.innertube.models.Album
import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.models.SongItem
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DailyChartSearchPolicyTest {
    private val tracks = listOf(
        ChartTrack(1, "1234567890123456789012", "Silver Lines", listOf("North Star"), 120L),
        ChartTrack(2, "1234567890123456789013", "Quiet Night", listOf("The Silver Keys"), 90L),
    )

    @Test
    fun blankQueryRetainsChartOrder() {
        assertEquals(tracks, DailyChartSearchPolicy.filter(tracks, "  "))
    }

    @Test
    fun queryMatchesTitlesAndArtistsWithoutCaseSensitivity() {
        assertEquals(listOf(tracks[0]), DailyChartSearchPolicy.filter(tracks, "SILVER LINES"))
        assertEquals(listOf(tracks[1]), DailyChartSearchPolicy.filter(tracks, "silver keys"))
    }

    private val santa = tracks.first().copy(title = "Santa Tell Me", artists = listOf("Ariana Grande"))
    private val audio = SongItem(
        "audio", santa.title, listOf(Artist("Ariana Grande", "artist-id")),
        album = Album("Santa Tell Me", "release"), thumbnail = "",
    )

    @Test
    fun localSearchCombinesTitleAndArtistInEitherOrder() {
        val rows = tracks + santa
        assertEquals(listOf(santa), DailyChartSearchPolicy.filter(rows, "  ARIÁNA   santa—tell  "))
        assertEquals(listOf(santa), DailyChartSearchPolicy.filter(rows, "Tell me Grande"))
        assertEquals(emptyList(), DailyChartSearchPolicy.filter(rows, "Santa Keys"))
    }

    @Test
    fun japaneseAudioUsesOneRequestAndFallsBackToDisplayedCredits() = runTest {
        val track = santa.copy(title = "Yes! 東京", artists = listOf("EBiDAN (恵比寿学園男子部)", "chotokkyu"))
        val top = audio.copy(
            title = "Yes! 東京 - Yes! Tokyo",
            artists = listOf(Artist("EBiDAN Ebisu Gakuen Boys Club", "ebidan")),
            musicVideoType = "MUSIC_VIDEO_TYPE_ATV",
        )
        val calls = mutableListOf<String>()
        val direct = top.copy(title = track.title)
        assertEquals(direct, DailyChartSearchPolicy.findSong(track,
            songs = { calls += it; listOf(direct) },
            summary = { error("Audio already matched") },
        ))
        assertEquals(listOf("Yes! 東京 EBiDAN (恵比寿学園男子部)"), calls)
        calls.clear()
        val result = DailyChartSearchPolicy.findSong(track,
            songs = { emptyList() },
            summary = { calls += it; listOf(top) },
        )
        assertEquals(listOf("Yes! 東京 EBiDAN (恵比寿学園男子部) feat. chotokkyu"), calls)
        assertEquals(top, result)
        assertEquals(top, DailyChartSearchPolicy.match(track, listOf(top)))
        assertNull(DailyChartSearchPolicy.match(track, listOf(
            top.copy(title = "Yes! 東京 - Live"),
            top.copy(title = "Yes! 東京 - Yes! Tokyo (Remix)"),
            top.copy(artists = listOf(Artist("EBiDAN Tribute Band", "other"))),
            top.copy(artists = listOf(Artist("Other", "other"))),
            top.copy(musicVideoType = "MUSIC_VIDEO_TYPE_OMV"),
        )))
    }

    @Test
    fun usesMainSearchWhenSongsTabMissesAndStopsOnSuccess() = runTest {
        val calls = mutableListOf<String>()
        val result = DailyChartSearchPolicy.findSong(
            santa,
            songs = { calls += "songs $it"; listOf(audio.copy(title = "Santa Tell Me (Live)")) },
            summary = { calls += "summary $it"; listOf(audio) },
        )
        assertEquals(audio, result)
        assertEquals(listOf("songs Santa Tell Me Ariana Grande", "summary Santa Tell Me"), calls)
    }

    @Test
    fun asheUsesTheSamePlainQueryAsManualSearch() = runTest {
        val track = santa.copy(title = "Stop The Wedding!", artists = listOf("Ashe"))
        val song = audio.copy(title = track.title, artists = listOf(Artist("Ashe", "artist")))
        assertEquals(song, DailyChartSearchPolicy.findSong(track, songs = { emptyList() },
            summary = { if (it == "Stop The Wedding") listOf(song) else emptyList() }))
    }

    @Test
    fun titleOnlyFallbackStillRequiresCorrectArtistAndRecording() = runTest {
        val wrongArtist = audio.copy(artists = listOf(Artist("Cover Band", null)))
        val result = DailyChartSearchPolicy.findSong(
            santa,
            songs = { if (it == santa.title) listOf(wrongArtist, audio) else emptyList() },
            summary = { listOf(wrongArtist) },
        )
        assertEquals(audio, result)
        assertNull(DailyChartSearchPolicy.match(santa, listOf(
            wrongArtist, audio.copy(isEpisode = true), audio.copy(musicVideoType = "MUSIC_VIDEO_TYPE_OMV"),
            audio.copy(album = null), audio.copy(title = "Santa Tell Me (Remix)"),
        )))
    }

    @Test
    fun titleOnlyMainSearchAndSearchBarSuggestionsRescueMissingTracks() = runTest {
        val main = DailyChartSearchPolicy.findSong(
            santa,
            songs = { emptyList() },
            summary = { if (it == santa.title) listOf(audio) else emptyList() },
        )
        assertEquals(audio, main)
        val suggestion = DailyChartSearchPolicy.findSong(
            santa,
            songs = { emptyList() },
            summary = { emptyList() },
            suggestions = { listOf(audio) },
        )
        assertEquals(audio, suggestion)
    }

    @Test
    fun usesTheUneditedChartTitleForSearchBarSuggestions() = runTest {
        val track = santa.copy(title = "Santa Tell Me!")
        val calls = mutableListOf<String>()
        val result = DailyChartSearchPolicy.findSong(track,
            songs = { emptyList() },
            summary = { emptyList() },
            suggestions = { calls += it; if (it == track.title) listOf(audio.copy(title = it)) else emptyList() },
        )
        assertEquals(audio.id, result?.id)
        assertEquals(listOf(track.title), calls)
    }

    @Test
    fun prefersTypedAudioAndDoesNotMakeUnnecessaryRequests() = runTest {
        val typed = audio.copy(id = "preferred", musicVideoType = "MUSIC_VIDEO_TYPE_ATV")
        val result = DailyChartSearchPolicy.findSong(
            santa,
            songs = { listOf(audio, typed) },
            summary = { error("Unexpected second request") },
        )
        assertEquals(typed, result)
    }
}
