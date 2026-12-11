package com.metrolist.music.db.entities

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaylistArtworkPolicyTest {
    @Test
    fun recognizesCustomArtworkUrisAndLegacyStudioArtwork() {
        assertTrue(isCustomPlaylistImage("file:///covers/playlist.jpg"))
        assertTrue(isCustomPlaylistImage("content://media/playlist.jpg"))
        assertTrue(isCustomPlaylistImage("https://example.com/studio_square_thumbnail"))
    }

    @Test
    fun rejectsMissingAndRemoteDefaultArtwork() {
        assertFalse(isCustomPlaylistImage(null))
        assertFalse(isCustomPlaylistImage("https://example.com/playlist.jpg"))
    }
}
