package com.metrolist.music.ui.component

import kotlin.test.Test
import kotlin.test.assertEquals

class IridePunchAnimationCommonTest {
    @Test
    fun scaleStartsAndEndsAtRest() {
        assertEquals(1f, iridePunchScaleAt(progress = 0f, scaleAmount = 0.28f))
        assertEquals(1f, iridePunchScaleAt(progress = 1f, scaleAmount = 0.28f))
    }

    @Test
    fun scalePeaksAtConfiguredAmountAtMidpoint() {
        assertEquals(1.28f, iridePunchScaleAt(progress = 0.5f, scaleAmount = 0.28f), 0.00001f)
    }
}
