/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.models

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class ReverieRecapAggregationTest {
    private val month = ReverieMonth(2028, 2)
    private val artist = ReverieRecapArtistInput("artist", "Artist", "artist.jpg")
    private val album = ReverieRecapAlbumInput("album", "Album", null)

    private fun event(
        id: String,
        day: Int,
        playTime: Long,
        year: Int = month.year,
        monthNumber: Int = month.month,
        artists: List<ReverieRecapArtistInput> = listOf(artist),
        songArtwork: String? = "$id.jpg",
        songAlbum: ReverieRecapAlbumInput? = album,
        explicit: Boolean = false,
        video: Boolean = false,
        episode: Boolean = false,
    ) = ReverieRecapEventInput(
        timestamp = LocalDateTime(year, monthNumber, day, 12, 0),
        playTime = playTime,
        song = ReverieRecapSongInput(
            id, id, songArtwork, explicit, video, episode, artists, songAlbum,
        ),
    )

    @Test
    fun filtersMonthAndPlaybackKindsBeforeCalculatingTotalsAndDailyActivity() {
        val result = aggregateReverieRecap(
            month,
            listOf(
                event("first", 1, 60_000),
                event("leap-day", 29, 120_000),
                event("previous", 31, 400_000, monthNumber = 1),
                event("video", 4, 400_000, video = true),
                event("explicit", 5, 400_000, explicit = true),
                event("episode", 6, 400_000, episode = true),
                event("zero", 7, 0),
            ),
            hideVideoSongs = true,
            hideExplicit = true,
        )

        assertEquals(180_000, result.milliseconds)
        assertEquals(2, result.plays)
        assertEquals(29, result.dailyMilliseconds.size)
        assertEquals(120_000, result.dailyMilliseconds[28])
    }

    @Test
    fun rankingsUseListeningTimeThenPlayCountThenStableIdAndDeduplicateArtistCredits() {
        val guest = ReverieRecapArtistInput("guest", "Guest", null)
        val result = aggregateReverieRecap(
            month,
            listOf(
                event("z", 1, 1),
                event("a", 1, 1),
                event("b", 2, 90_000),
                event("a", 2, 1, artists = listOf(artist, guest, guest)),
            ),
        )

        assertEquals(listOf("b", "a", "z"), result.songs.map { it.id })
        assertEquals(2, result.songs[1].plays)
        assertEquals(listOf("artist", "guest"), result.artists.map { it.id })
        assertEquals(listOf(90_003L, 1L), result.artists.map { it.milliseconds })
    }

    @Test
    fun albumArtworkFallsBackToFirstAvailableSongAndCategoriesKeepSortedSourceIndexes() {
        val result = aggregateReverieRecap(
            month,
            listOf(
                event("no-cover", 1, 10_000, songArtwork = null),
                event("covered", 2, 90_000, songArtwork = "cover.jpg"),
            ),
            categories = listOf(
                ReverieRecapCategoryInput("Earlier", 20),
                ReverieRecapCategoryInput("Top", 50),
                ReverieRecapCategoryInput("Empty", 0),
            ),
        )

        assertEquals("cover.jpg", result.albums.single().artwork)
        assertEquals("covered", result.albums.single().representativeSongId)
        assertEquals(listOf(1, 0), result.categoryIndexes)
    }
}
