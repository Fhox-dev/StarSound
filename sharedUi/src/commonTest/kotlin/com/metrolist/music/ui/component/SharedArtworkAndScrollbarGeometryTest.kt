package com.metrolist.music.ui.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ArtistArtworkFadeCommonTest {
    @Test
    fun photoOpacityPreservesFlatEndpointsAndSmoothMidpoint() {
        assertEquals(1f, artistArtworkPhotoOpacity(0.60f))
        assertEquals(0.5f, artistArtworkPhotoOpacity(0.78f), 0.0001f)
        assertEquals(0f, artistArtworkPhotoOpacity(0.96f))
        assertEquals(1f, artistArtworkPhotoOpacity(0f))
        assertEquals(0f, artistArtworkPhotoOpacity(1f))
    }
}

class ArtistPhotoBlurProfileCommonTest {
    @Test
    fun blurProgressClampsAndHandlesInfiniteTitleCoordinates() {
        assertEquals(0f, artistPhotoBlurProgress(Float.POSITIVE_INFINITY, 500f, 900f, 400f, 80f))
        assertEquals(1f, artistPhotoBlurProgress(Float.NEGATIVE_INFINITY, 500f, 900f, 400f, 80f))
        assertEquals(0f, artistPhotoBlurProgress(1000f, 500f, 900f, 400f, 80f))
        assertEquals(1f, artistPhotoBlurProgress(0f, 500f, 900f, 400f, 80f))
    }

    @Test
    fun blurProfileRequiresAValidTransitionWindow() {
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            artistPhotoBlurProgress(0f, 0f, 0f, 0f, 0f)
        }
    }
}

class FolioScrollbarGeometryCommonTest {
    @Test
    fun computesProportionalThumbAndClampsScrollPosition() {
        assertEquals(
            FolioScrollbarThumb(height = 50f, offset = 25f, travel = 50f, scrollRange = 100f),
            folioScrollbarThumb(100f, 200, 100, 50, 10f),
        )
        assertEquals(50f, folioScrollbarThumb(100f, 200, 100, 500, 10f)?.offset)
        assertEquals(0f, folioScrollbarThumb(100f, 200, 100, -20, 10f)?.offset)
    }

    @Test
    fun rejectsInvalidOrUnscrollableGeometry() {
        assertNull(folioScrollbarThumb(0f, 200, 100, 50, 10f))
        assertNull(folioScrollbarThumb(100f, 100, 100, 0, 10f))
        assertNull(folioScrollbarThumb(100f, Int.MAX_VALUE, 100, 0, 10f))
        assertNull(folioScrollbarThumb(100f, 200, 100, Int.MAX_VALUE, 10f))
    }
}