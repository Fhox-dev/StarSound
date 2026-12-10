package com.metrolist.innertube.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class YouTubeUrlParserTest {
    @Test
    fun parsesVideoLinksAndCreatesWatchEndpoints() {
        val links = listOf(
            "https://www.youtube.com/watch?v=abcdefghijk",
            "https://music.youtube.com/watch?v=abcdefghijk&list=PL123",
            "https://youtu.be/abcdefghijk",
            "https://www.youtube.com/shorts/abcdefghijk",
        )

        links.forEach { link ->
            assertEquals(YouTubeUrlParser.ParsedUrl.Video("abcdefghijk"), YouTubeUrlParser.parse(link))
            assertEquals("abcdefghijk", YouTubeUrlParser.createWatchEndpoint(link)?.videoId)
        }
    }

    @Test
    fun differentiatesPlaylistsAlbumsAndArtists() {
        assertEquals(
            YouTubeUrlParser.ParsedUrl.Playlist("PL_123"),
            YouTubeUrlParser.parse("https://www.youtube.com/playlist?list=PL_123"),
        )
        assertEquals(
            YouTubeUrlParser.ParsedUrl.Album("OLAK5uy_123"),
            YouTubeUrlParser.parse("https://music.youtube.com/playlist?list=OLAK5uy_123"),
        )
        assertEquals(
            YouTubeUrlParser.ParsedUrl.Artist("UCabc_123"),
            YouTubeUrlParser.parse("https://music.youtube.com/channel/UCabc_123"),
        )
        assertEquals(
            YouTubeUrlParser.ParsedUrl.Artist("MPREb_123"),
            YouTubeUrlParser.parse("https://music.youtube.com/browse/MPREb_123"),
        )
    }

    @Test
    fun extractionHelpersKeepExistingPlaylistAndUrlSemantics() {
        val albumLink = "https://music.youtube.com/playlist?list=OLAK5uy_123"

        assertTrue(YouTubeUrlParser.isYouTubeUrl(albumLink))
        assertEquals("OLAK5uy_123", YouTubeUrlParser.extractPlaylistId(albumLink))
        assertFalse(YouTubeUrlParser.isYouTubeUrl("https://example.com/watch?v=abcdefghijk"))
        assertNull(YouTubeUrlParser.extractVideoId("https://youtu.be/short"))
        assertNull(YouTubeUrlParser.createWatchEndpoint("https://music.youtube.com/browse/MPREb_123"))
    }
}
