package com.metrolist.music.db.entities

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AlbumEntityTest {
    private fun album() = AlbumEntity(id = "album", title = "Album", songCount = 10, duration = 100)

    @Test
    fun localLikeToggleAlternatesBookmarkState() {
        val liked = album().localToggleLike()

        assertNotNull(liked.bookmarkedAt)
        assertNull(liked.localToggleLike().bookmarkedAt)
    }

    @Test
    fun libraryAndUploadTogglesKeepExistingStateTransitions() {
        val added = album().toggleLibrary()
        assertNotNull(added.inLibrary)
        assertNull(added.toggleLibrary().inLibrary)

        assertTrue(album().toggleUploaded().isUploaded)
        assertFalse(album().toggleUploaded().toggleUploaded().isUploaded)
    }
}
