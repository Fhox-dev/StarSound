package com.metrolist.music.ui.player

import kotlin.test.Test
import kotlin.test.assertEquals

class IrideMp3DisplayLayoutCommonTest {
    @Test
    fun inlineContentReservesFullFooterAndExpandedContentReservesNone() {
        assertEquals(1f, irideMp3DisplayReservedFraction(0f, false, 1f))
        assertEquals(0f, irideMp3DisplayReservedFraction(1f, false, 1f))
    }

    @Test
    fun visibleFooterReservationTracksControlOpacity() {
        assertEquals(1f, irideMp3DisplayReservedFraction(0f, true, 0f))
        assertEquals(0.5f, irideMp3DisplayReservedFraction(1f, true, 0.5f))
        assertEquals(1f, irideMp3DisplayReservedFraction(1f, true, 1f))
    }

    @Test
    fun visibleFooterOpacityIsClamped() {
        assertEquals(0f, irideMp3DisplayReservedFraction(1f, true, -1f))
        assertEquals(1f, irideMp3DisplayReservedFraction(1f, true, 2f))
    }
}
