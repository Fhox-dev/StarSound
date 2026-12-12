package com.metrolist.music.ui.component

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ArtistFrostProfileTest {
    @Test
    fun reusedBuffersMatchFreshPassesAcrossChangingRadiiWithoutMutatingTheSource() {
        val width = 7
        val height = 5
        val original = IntArray(width * height) { index -> index * 0x1020304 }
        val source = original.copyOf()
        val horizontal = IntArray(source.size)
        val vertical = IntArray(source.size)
        for (radius in listOf(0, 1, 12, 2, 0, 12)) {
            var expected = source
            var actual = source
            repeat(3) {
                expected = artistBoxBlur(expected, width, height, true, radius)
                expected = artistBoxBlur(expected, width, height, false, radius)
                assertSame(horizontal, artistBoxBlur(actual, width, height, true, radius, horizontal))
                actual = artistBoxBlur(horizontal, width, height, false, radius, vertical)
                assertSame(vertical, actual)
            }
            assertContentEquals(expected, actual)
            assertContentEquals(original, source)
        }
    }

    @Test
    fun rejectsOverlappingSourceAndDestination() {
        val pixels = IntArray(9)
        assertFailsWith<IllegalArgumentException> { artistBoxBlur(pixels, 3, 3, true, 2, pixels) }
    }

    @Test
    fun rejectsIncorrectDestinationSize() {
        assertFailsWith<IllegalArgumentException> { artistBoxBlur(IntArray(9), 3, 3, true, 2, IntArray(8)) }
    }

    @Test
    fun repeatedBlurPreservesSolidColorAndOpaqueEdgesEvenOnSmallImages() {
        val original = IntArray(7 * 5) { 0xFF2468AC.toInt() }
        var pixels = original
        repeat(3) {
            pixels = artistBoxBlur(pixels, 7, 5, horizontal = true, radius = 12)
            pixels = artistBoxBlur(pixels, 7, 5, horizontal = false, radius = 12)
        }
        assertContentEquals(original, pixels)
    }

    @Test
    fun bothAxesProduceEquivalentResultsOnRotatedInputs() {
        val pixels = intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF333333.toInt())
        assertContentEquals(
            artistBoxBlur(pixels, 3, 1, horizontal = true, radius = 2),
            artistBoxBlur(pixels, 1, 3, horizontal = false, radius = 2),
        )
    }

    @Test
    fun blurSoftensDetailsWithoutCreatingTransparentOrBlackBorders() {
        val pixels = IntArray(9 * 9) { 0xFFFFFFFF.toInt() }
        pixels[4 * 9 + 4] = 0xFF000000.toInt()
        val horizontal = artistBoxBlur(pixels, 9, 9, horizontal = true, radius = 2)
        val result = artistBoxBlur(horizontal, 9, 9, horizontal = false, radius = 2)
        assertTrue(result.all { it ushr 24 == 255 })
        assertEquals(0xFFFFFFFF.toInt(), result.first())
        assertTrue((result[4 * 9 + 4] and 255) in 1..254)
        assertTrue(result[4 * 9 + 4] == result[4 * 9 + 3])
    }

    @Test
    fun rejectsInvalidBitmapShape() {
        assertFailsWith<IllegalArgumentException> {
            artistBoxBlur(IntArray(5), 3, 3, horizontal = true, radius = 2)
        }
    }
}
