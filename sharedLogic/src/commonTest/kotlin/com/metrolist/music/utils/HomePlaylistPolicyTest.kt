package com.metrolist.music.utils

import com.metrolist.innertube.models.PlaylistItem
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomePlaylistPolicyTest {
    @Test
    fun recognizesTheStableLikedPlaylistIdWithoutTitleDependence() {
        assertTrue(isLikedMusicPlaylistIdentity("LM", ""))
        assertTrue(isLikedMusicPlaylistIdentity("lm", "unrelated"))
    }

    @Test
    fun recognizesSupportedLocalizedNamesAfterPlatformNormalization() {
        listOf(
            "starred",
            "liked music",
            "liked songs",
            "your likes",
            "musica che ti piace",
            "musica che mi piace",
            "brani che ti piacciono",
        ).forEach { assertTrue(isLikedMusicPlaylistIdentity("playlist", it)) }
        assertFalse(isLikedMusicPlaylistIdentity("playlist", "music for you"))
    }

    @Test
    fun playlistExtensionNormalizesAccentsAndPunctuationBeforePolicyLookup() {
        assertTrue(playlist("playlist", "Música che ti piace").isLikedMusicPlaylist())
        assertFalse(playlist("playlist", "Music for you").isLikedMusicPlaylist())
    }

    private fun playlist(id: String, title: String) = PlaylistItem(
        id = id,
        title = title,
        author = null,
        songCountText = null,
        thumbnail = null,
        playEndpoint = null,
        shuffleEndpoint = null,
        radioEndpoint = null,
    )
}
