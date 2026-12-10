package com.metrolist.music.ui.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ArtistArtworkResolutionCommonTest {
    @Test
    fun flightOnlyAcceptsSharperPixelsOfTheSamePhoto() {
        assertTrue(artistArtworkCanUpgrade("photo", "photo", 192, 1200))
        assertFalse(artistArtworkCanUpgrade("photo", "editorial", 192, 1200))
        assertFalse(artistArtworkCanUpgrade(null, null, 192, 1200))
        assertFalse(artistArtworkCanUpgrade("photo", "photo", 1200, 448))
        assertFalse(artistArtworkCanUpgrade("photo", "photo", 1200, 1200))
    }

    @Test
    fun allowsFourKWhenItsDecodedPhotoFitsTheBudget() {
        assertEquals(3840, artistArtworkDetailResolution(64 * 1024 * 1024))
    }

    @Test
    fun smallerMemoryBudgetsKeepPhotoAndFrostTexturesWithinTheirLimit() {
        for (budget in listOf(4, 8, 16, 32)) {
            val bytes = budget * 1024 * 1024
            val side = artistArtworkDetailResolution(bytes)
            assertTrue(side < 3840)
            assertTrue(side.toLong() * side * 4 + 512 * 1024 <= bytes)
        }
    }

    @Test
    fun neverEnlargesASmallNativePhotoToPretendItIsFourK() {
        assertEquals(640, artistArtworkSquareSide(640, 640, 3840))
        assertEquals(640, artistArtworkSquareSide(960, 640, 3840))
    }

    @Test
    fun preservesAvailableDetailsAndBoundsLargerImages() {
        assertEquals(3840, artistArtworkSquareSide(3840, 3840, 3840))
        assertEquals(3840, artistArtworkSquareSide(6000, 4000, 3840))
        assertEquals(1200, artistArtworkSquareSide(3840, 3840, 1200))
    }

    @Test
    fun rejectsInvalidImageDimensions() {
        assertFailsWith<IllegalArgumentException> { artistArtworkSquareSide(0, 640, 3840) }
    }
}
