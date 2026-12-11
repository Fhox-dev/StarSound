package com.metrolist.music.db.entities

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SongEntityTest {
    private fun song() = SongEntity(id = "song", title = "Song")

    @Test
    fun libraryCreatedByLikeIsClearedTogetherWithLike() {
        val liked = song().withLikeStatus(true)
        assertTrue(liked.liked)
        assertNotNull(liked.likedDate)
        assertEquals(liked.likedDate, liked.inLibrary)

        val cleared = liked.clearLike()
        assertFalse(cleared.liked)
        assertNull(cleared.likedDate)
        assertNull(cleared.inLibrary)
    }

    @Test
    fun independentlySavedSongRemainsInLibraryAfterUnliking() {
        val likedAt = LocalDateTime(2025, 1, 2, 0, 0)
        val savedAt = LocalDateTime(2025, 1, 1, 0, 0)
        val song = song().copy(liked = true, likedDate = likedAt, inLibrary = savedAt)

        val cleared = song.clearLike()

        assertNull(cleared.likedDate)
        assertEquals(savedAt, cleared.inLibrary)
    }

    @Test
    fun localLibraryToggleKeepsLikeUnlessRemovingLibrarySave() {
        val liked = song().copy(liked = true, likedDate = LocalDateTime(2025, 1, 1, 0, 0))
        val saved = liked.localToggleLibrary()
        assertTrue(saved.liked)
        assertNotNull(saved.inLibrary)

        val removed = saved.localToggleLibrary()
        assertFalse(removed.liked)
        assertNull(removed.inLibrary)
    }
}
