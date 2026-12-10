package com.metrolist.music.ui.component

import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FontSizeRangeCommonTest {
    @Test
    fun defaultStepRemainsOneSp() {
        assertEquals(1f, FontSizeRange(min = 12.sp, max = 24.sp).step.value)
    }

    @Test
    fun minimumMustBeBelowMaximum() {
        assertFailsWith<IllegalArgumentException> {
            FontSizeRange(min = 24.sp, max = 24.sp)
        }
    }

    @Test
    fun stepMustBePositive() {
        assertFailsWith<IllegalArgumentException> {
            FontSizeRange(min = 12.sp, max = 24.sp, step = 0.sp)
        }
    }
}
