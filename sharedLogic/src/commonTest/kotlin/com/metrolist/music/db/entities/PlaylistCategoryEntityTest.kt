package com.metrolist.music.db.entities

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlaylistCategoryEntityTest {
    @Test
    fun categoryIdsKeepExistingPrefixLengthAndAlphabet() {
        repeat(100) {
            val id = PlaylistCategoryEntity.generateCategoryId()

            assertEquals(10, id.length)
            assertTrue(id.startsWith("PC"))
            assertTrue(id.drop(2).all { it in 'A'..'Z' || it in 'a'..'z' })
        }
    }
}
