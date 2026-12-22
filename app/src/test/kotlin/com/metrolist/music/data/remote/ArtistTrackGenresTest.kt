package com.metrolist.music.data.remote

import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.models.SongItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtistTrackGenresTest {
    private val artist = "Kid Yugi"
    private val song = SongItem(
        id = "track", title = "Sentire La Musica", artists = listOf(Artist(artist, null)),
        duration = 180, thumbnail = "",
    )
    private val row = CatalogSongGenre(song.title, artist, 180_000, listOf("Hip-Hop/Rap", "Music"))

    @Test
    fun usesOnlyMatchingSongsAndRejectsUnrelatedHouseResult() {
        val wrong = row.copy(genres = listOf("House"))
        val candidates = listOf(
            wrong.copy(title = "Other track"), wrong.copy(artist = "Kid Yugi Tribute"),
            wrong.copy(durationMs = 212_000), wrong.copy(title = song.title + " (Remix)"),
            row.copy(title = "SENTIRE LA MUSICA"),
        )
        assertEquals(mapOf("track" to listOf("rap")), matchTrackGenres(artist, listOf(song), candidates))
        assertTrue(matchTrackGenres(artist, listOf(song), candidates.dropLast(1)).isEmpty())
    }

    @Test
    fun rejectsAmbiguousMatchesAndGuestOnlyTracks() {
        val ambiguous = listOf(row, row.copy(genres = listOf("House")))
        assertTrue(matchTrackGenres(artist, listOf(song), ambiguous).isEmpty())
        val guest = song.copy(artists = listOf(Artist("Other", null), Artist(artist, null)))
        assertTrue(matchTrackGenres(artist, listOf(guest), listOf(row)).isEmpty())
    }

    @Test
    fun creditsAndRepeatedReleasesDoNotInflateVotes() {
        val tracks = listOf(song.copy(title = song.title + " (con Guest)"), song.copy(id = "duplicate"))
        val catalog = listOf(row.copy(artist = "Kid Yugi & Guest", title = song.title + " (feat. Guest)"))
        assertEquals(mapOf("track" to listOf("rap")), matchTrackGenres(artist, tracks, catalog))
    }

    @Test
    fun ignoresOneOffGenreAndKeepsAtMostThree() {
        val tracks = (1..4).associate { it.toString() to listOf("rap", "trap", "pop", "indie") }
        assertEquals(listOf("rap", "trap", "pop"), rankedTrackGenres(tracks + ("5" to listOf("house"))))
    }
}
