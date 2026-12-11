package com.metrolist.music.db.entities

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ArtistEntityTest {
    @Test
    fun generatedIdsKeepExistingFormat() {
        repeat(100) {
            val id = ArtistEntity.generateArtistId()

            assertEquals(10, id.length)
            assertTrue(id.startsWith("LA"))
            assertTrue(id.drop(2).all { it in 'A'..'Z' || it in 'a'..'z' })
        }
    }

    @Test
    fun artistClassificationKeepsExistingPrefixes() {
        val regularArtist = ArtistEntity(id = "UCartist", name = "Artist")
        val privateArtist = ArtistEntity(
            id = "FEmusic_library_privately_owned_artist123",
            name = "Private Artist",
        )
        val localArtist = ArtistEntity(id = "local", name = "Local", isLocal = true)

        assertTrue(regularArtist.isYouTubeArtist)
        assertFalse(regularArtist.isPrivatelyOwnedArtist)
        assertTrue(privateArtist.isYouTubeArtist)
        assertTrue(privateArtist.isPrivatelyOwnedArtist)
        assertFalse(localArtist.isYouTubeArtist)
    }
}
