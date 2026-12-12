package com.metrolist.music.playback.queues

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AlbumRecommendationFilterTest {
    private val song = AlbumRecommendationTrack(
        id = "album-track",
        title = "D\u00e9j\u00e0 vu",
        artists = listOf("Test Artist"),
    )

    @Test
    fun excludesEveryAlbumTrackByIdAcrossBatches() {
        val second = song.copy(id = "second-track", title = "Another song")
        val filter = AlbumRecommendationFilter(listOf(song, second))
        assertFalse(filter.accept(song))
        assertTrue(filter.accept(song.copy(id = "new", title = "New song")))
        assertFalse(filter.accept(second.copy(title = "Different metadata")))
        assertFalse(filter.accept(song.copy(id = "new", title = "New song")))
    }

    @Test
    fun excludesAudioAndVideoEditionsWithDifferentIds() {
        val filter = AlbumRecommendationFilter(listOf(song))
        assertFalse(filter.accept(song.copy(id = "other-audio")))
        assertFalse(filter.accept(song.copy(id = "video", title = "Deja vu (Official Music Video)")))
        assertFalse(filter.accept(song.copy(id = "prefixed-video", title = "Test Artist - D\u00e9j\u00e0 vu - Official Video")))
        assertFalse(filter.accept(song.copy(id = "topic", artists = listOf("Test Artist - Topic"))))
    }

    @Test
    fun keepsOtherSongsAndOtherArtistsWithTheSameTitle() {
        val filter = AlbumRecommendationFilter(listOf(song))
        assertTrue(filter.accept(song.copy(id = "other-song", title = "A different song")))
        assertTrue(filter.accept(song.copy(id = "other-artist", artists = listOf("Other Artist"))))
        assertTrue(filter.accept(song.copy(id = "live", title = "D\u00e9j\u00e0 vu (Live)")))
    }

    @Test
    fun matchesSharedArtistWithoutRequiringIdenticalCredits() {
        val filter = AlbumRecommendationFilter(listOf(song.copy(artists = song.artists + "Guest")))
        assertFalse(filter.accept(song.copy(id = "video")))
    }

    @Test
    fun emptyAlbumAcceptsRecommendationsAndMissingCreditsDoNotMatchUnrelatedTracks() {
        assertTrue(AlbumRecommendationFilter(emptyList()).accept(song))
        val filter = AlbumRecommendationFilter(listOf(song.copy(artists = emptyList())))
        assertTrue(filter.accept(song.copy(id = "other")))
        assertFalse(filter.accept(song))
    }
}
