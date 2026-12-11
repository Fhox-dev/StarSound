package com.metrolist.music.db.entities

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlaylistEntityTest {
    @Test
    fun playlistIdsKeepExistingPrefixLengthAndAlphabet() {
        repeat(100) {
            val id = PlaylistEntity.generatePlaylistId()

            assertEquals(10, id.length)
            assertTrue(id.startsWith("LP"))
            assertTrue(id.drop(2).all { it in 'A'..'Z' || it in 'a'..'z' })
        }
    }
}
