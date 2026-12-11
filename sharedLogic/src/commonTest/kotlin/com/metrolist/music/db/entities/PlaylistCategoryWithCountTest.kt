package com.metrolist.music.db.entities

import kotlin.test.Test
import kotlin.test.assertEquals

class PlaylistCategoryWithCountTest {
    @Test
    fun projectionKeepsCategoryAndCount() {
        val category = PlaylistCategoryEntity(
            id = "PCcategory",
            playlistId = "LPplaylist",
            name = "Favorites",
        )
        val projection = PlaylistCategoryWithCount(category = category, songCount = 3)

        assertEquals(category, projection.category)
        assertEquals(3, projection.songCount)
    }
}
