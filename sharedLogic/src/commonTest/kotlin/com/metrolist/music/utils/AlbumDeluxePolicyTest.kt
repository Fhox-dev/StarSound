package com.metrolist.music.utils

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.pages.AlbumPage
import com.metrolist.innertube.models.SongItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class AlbumDeluxePolicyTest {
    private fun song(id: String) = SongItem(
        id = id,
        title = id,
        artists = listOf(Artist("Artist", "artist")),
        duration = 180,
        thumbnail = "",
    )

    private val originals = listOf("a", "b", "c").map(::song)
    private val bonus = listOf("x", "y").map(::song)

    @Test
    fun sharedPrefixAndSuffixKeepCurrentTrackOrder() {
        assertEquals(listOf("c", "b", "a"), sharedAlbumEdge(originals.reversed() + bonus, originals))
        assertEquals(listOf("a", "b", "c"), sharedAlbumEdge(bonus + originals, originals))
    }

    @Test
    fun scatteredInteriorAndShortSharedTracksAreRejected() {
        val previous = originals + song("d")
        assertNull(sharedAlbumEdge(originals + bonus + song("d"), previous))
        assertNull(sharedAlbumEdge(listOf(bonus[0]) + originals + bonus[1], originals))
        assertNull(sharedAlbumEdge(originals.take(2) + bonus, originals))
    }

    @Test
    fun alternateIdsMatchOnlyWhenTitleArtistsDurationAndExplicitStatusAgree() {
        val reissued = originals.map { it.copy(id = "new-${it.id}", title = " ${it.title.uppercase()} ", duration = 181) }
        assertEquals(reissued.map { it.id }, sharedAlbumEdge(reissued + bonus, originals))
        assertNull(sharedAlbumEdge(reissued.map { it.copy(artists = listOf(Artist("Other", "other"))) } + bonus, originals))
        assertNull(sharedAlbumEdge(reissued.map { it.copy(duration = 240) } + bonus, originals))
        assertNull(sharedAlbumEdge(reissued.map { it.copy(explicit = true) } + bonus, originals))
    }

    @Test
    fun repeatedCopiesOfOneRecordingCannotMeetThreeTrackThreshold() {
        assertNull(sharedAlbumEdge(List(3) { song("a") } + bonus, originals))
    }

    @Test
    fun sourceMustBeAnEarlierDifferentAlbum() {
        val current = page("deluxe", 2025, originals + bonus)
        assertNotNull(detectAlbumDeluxe(current, page("original", 2024, originals)))
        assertNull(detectAlbumDeluxe(current, page("future", 2026, originals)))
        assertNull(detectAlbumDeluxe(current, page("deluxe", 2024, originals)))
        assertNull(detectAlbumDeluxe(current, page("unknown", null, originals)))
    }

    @Test
    fun sameYearRequiresPreciseEarlierReleaseDates() {
        val current = page("deluxe", 2025, originals + bonus, "2025-06-01")
        assertNotNull(detectAlbumDeluxe(current, page("original", 2025, originals, "2025-02-01")))
        assertNull(detectAlbumDeluxe(current, page("original", 2025, originals)))
        assertNull(detectAlbumDeluxe(current, page("original", 2025, originals, "2025-06-01")))
    }

    private fun page(id: String, year: Int?, songs: List<SongItem>, date: String? = null) = AlbumPage(
        album = AlbumItem(
            browseId = id,
            playlistId = "playlist-$id",
            title = id,
            artists = listOf(Artist("Artist", "artist")),
            year = year,
            thumbnail = "",
        ),
        songs = songs,
        otherVersions = emptyList(),
        releaseDate = date,
    )
}
