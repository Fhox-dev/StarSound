package com.metrolist.music.data.remote

import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.models.SongItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChartTrackMatcherTest {
    private val track = ChartTrack(1, "0000000000000000000001", "Halo", listOf("Beyonc\u00e9"), 100)

    private fun song(
        title: String = "Halo",
        artist: String = "Beyonc\u00e9",
        type: String? = "MUSIC_VIDEO_TYPE_ATV",
    ) = SongItem("youtube-id", title, listOf(Artist(artist, null)), thumbnail = "", musicVideoType = type)

    @Test
    fun matchesAudioWithAccentNormalization() {
        assertEquals("youtube-id", ChartTrackMatcher.bestMatch(track, listOf(song(artist = "Beyonce")))?.id)
    }

    @Test
    fun matchesLocalizedCreditsAndUnbracketedFeatures() {
        assertEquals("youtube-id", ChartTrackMatcher.bestMatch(track, listOf(song(title = "Halo (con Guest)")))?.id)
        assertEquals("youtube-id", ChartTrackMatcher.bestMatch(track.copy(title = "Halo feat. Guest"), listOf(song()))?.id)
        val collaboration = song().copy(artists = listOf(Artist("Beyonc\u00e9", null), Artist("Guest", null)))
        assertEquals("youtube-id", ChartTrackMatcher.bestMatch(track.copy(title = "Halo CON GUEST"), listOf(collaboration))?.id)
    }

    @Test
    fun acceptsRemastersAndArtistArticlesWithoutAcceptingDifferentRecordings() {
        assertEquals("youtube-id", ChartTrackMatcher.bestMatch(track.copy(title = "Halo - Remastered 2026"), listOf(song()))?.id)
        val dolls = track.copy(title = "Iris", artists = listOf("The Goo Goo Dolls"))
        assertEquals("youtube-id", ChartTrackMatcher.bestMatch(dolls, listOf(song(title = "Iris", artist = "Goo Goo Dolls")))?.id)
        assertNull(ChartTrackMatcher.bestMatch(track, listOf(song(title = "Halo (Radio Edit)"))))
        assertNull(ChartTrackMatcher.bestMatch(track, listOf(song(title = "Halo (Guest Version)"))))
        assertNull(ChartTrackMatcher.bestMatch(track, listOf(song(title = "Halo (Unplugged)"))))
    }

    @Test
    fun matchesEquivalentSubtitleAndRemixLabels() {
        assertEquals(
            "youtube-id",
            ChartTrackMatcher.bestMatch(
                track.copy(title = "Halo - Inedito"),
                listOf(song(title = "Halo (Inedito) (con Guest)")),
            )?.id,
        )
        assertEquals(
            "youtube-id",
            ChartTrackMatcher.bestMatch(track.copy(title = "Halo RMX - Remix"), listOf(song(title = "Halo (Remix)")))?.id,
        )
        assertNull(ChartTrackMatcher.bestMatch(track, listOf(song(title = "Halo (Remix)"))))
    }

    @Test
    fun matchesSplitJointArtistCredits() {
        val duet = track.copy(artists = listOf("Beyonc\u00e9 & Guest"))
        val split = song().copy(artists = listOf(Artist("Beyonc\u00e9", null), Artist("Guest", null)))
        assertEquals("youtube-id", ChartTrackMatcher.bestMatch(duet, listOf(split))?.id)
        assertNull(ChartTrackMatcher.bestMatch(duet, listOf(song())))
    }

    @Test
    fun rejectsVideosUnknownTypesCoversAndAlternateVersions() {
        assertNull(ChartTrackMatcher.bestMatch(track, listOf(song(type = "MUSIC_VIDEO_TYPE_OMV"))))
        assertNull(ChartTrackMatcher.bestMatch(track, listOf(song(type = null))))
        assertNull(ChartTrackMatcher.bestMatch(track, listOf(song(artist = "Cover Band"))))
        assertNull(ChartTrackMatcher.bestMatch(track, listOf(song(artist = "Beyonc\u00e9 Tribute Band"))))
        assertNull(ChartTrackMatcher.bestMatch(track, listOf(song(title = "Halo - Live"))))
        assertNull(ChartTrackMatcher.bestMatch(track, listOf(song(title = "Halo - Remix"))))
        assertNull(ChartTrackMatcher.bestMatch(track, listOf(song().copy(isEpisode = true))))
    }
}
