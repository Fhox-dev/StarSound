package com.metrolist.music.playback

import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.models.SongItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VideoEditionPolicyTest {
    @Test
    fun keepsPlaybackPositionFractionAndBoundsAcrossDurations() {
        assertEquals(120_000L, VideoEditionPolicy.proportionalVideoPosition(90_000, 180_000, 240_000))
        assertEquals(239_999L, VideoEditionPolicy.proportionalVideoPosition(999_999, 180_000, 240_000))
        assertEquals(60_000L, VideoEditionPolicy.proportionalVideoPosition(60_000, -1, 240_000))
        assertEquals(60_000L, VideoEditionPolicy.proportionalVideoPosition(60_000, 180_000, -1))
    }

    @Test
    fun ranksOnlyOfficialMatchingArtistVideosAndRejectsLyricUploads() {
        val source = source(title = "Déjà Vu", artist = "Beyoncé", artistId = "UC_beyonce")
        val video = song(
            id = "official",
            title = "Deja Vu (Official Video)",
            artist = "Beyonce",
            artistId = "UC_beyonce",
            type = "MUSIC_VIDEO_TYPE_OMV",
        )
        val lyrics = song(
            id = "lyrics",
            title = "Deja Vu Lyrics",
            artist = "Beyonce",
            artistId = "UC_beyonce",
            type = "MUSIC_VIDEO_TYPE_OMV",
        )
        val wrongArtist = song(
            id = "wrong",
            title = "Deja Vu (Official Video)",
            artist = "Other",
            artistId = "UC_other",
            type = "MUSIC_VIDEO_TYPE_OMV",
        )

        assertEquals(listOf(video), VideoEditionPolicy.rankVideoEditions(source, listOf(lyrics, wrongArtist, video)))
        assertTrue(VideoEditionPolicy.isOfficialVideoMetadata(source.copy(musicVideoType = "MUSIC_VIDEO_TYPE_OMV")))
        assertFalse(VideoEditionPolicy.isAllowedOfficialVideoTitle("Deja Vu Lyrics"))
    }

    @Test
    fun audioEditionMatchingRejectsUnrelatedResultsAndFindsStudioTrack() {
        val source = source(
            title = "Test Artist - Song (Official Video)",
            artist = "Test Artist",
            artistId = "UC_artist",
            duration = 195,
        )
        val unrelated = song("other", "Another title", "Test Artist", "UC_artist")
        val studio = song("studio", "Song", "Test Artist", "UC_artist", duration = 180)
        val video = studio.copy(id = "video", musicVideoType = "MUSIC_VIDEO_TYPE_OMV")

        assertEquals(studio, VideoEditionPolicy.matchingAudioEdition(source, listOf(unrelated, video, studio)))
        assertNull(VideoEditionPolicy.matchingAudioEdition(source, listOf(unrelated)))
    }

    @Test
    fun acceptsOnlyOriginalYoutubeVideoThumbnails() {
        assertEquals(
            "https://i.ytimg.com/vi/video/maxresdefault.jpg",
            VideoEditionPolicy.youtubeVideoThumbnail("video", "https://i.ytimg.com/vi/video/maxresdefault.jpg?sqp=square"),
        )
        assertEquals(
            "https://i.ytimg.com/vi/video/hqdefault.jpg",
            VideoEditionPolicy.youtubeVideoThumbnail("video", "https://lh3.googleusercontent.com/album=w544-h544"),
        )
    }

    private fun source(
        title: String,
        artist: String,
        artistId: String,
        duration: Int = 180,
    ) = VideoEditionSource(
        id = "audio",
        title = title,
        artists = listOf(VideoEditionArtist(artistId, artist)),
        duration = duration,
    )

    private fun song(
        id: String,
        title: String,
        artist: String,
        artistId: String,
        duration: Int = 180,
        type: String? = null,
    ) = SongItem(
        id = id,
        title = title,
        artists = listOf(Artist(artist, artistId)),
        duration = duration,
        thumbnail = "",
        musicVideoType = type,
    )
}
