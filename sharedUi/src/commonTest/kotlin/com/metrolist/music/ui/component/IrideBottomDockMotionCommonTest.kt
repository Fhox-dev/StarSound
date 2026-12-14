package com.metrolist.music.ui.component

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals

class IrideBottomDockMotionCommonTest {
    @Test
    fun dragUpdatesOffsetAndResetReturnsToOrigin() {
        val offset = mutableStateOf(Offset.Zero)
        var dragging = false
        val motion =
            IrideBottomDockMotion(offset) { nextOffset, isDragging ->
                offset.value = nextOffset
                dragging = isDragging
            }

        motion.updateDrag(Offset(3f, -2f), true)
        assertEquals(Offset(3f, -2f), motion.offset.value)
        assertEquals(true, dragging)

        motion.reset()
        assertEquals(Offset.Zero, motion.offset.value)
        assertEquals(false, dragging)
    }

    @Test
    fun crossingAndReversingAtTabMidpointDoesNotChatter() {
        assertEquals(0, dockTabAt(0.52f, 0, 2))
        assertEquals(1, dockTabAt(0.56f, 0, 2))
        assertEquals(1, dockTabAt(0.48f, 1, 2))
        assertEquals(0, dockTabAt(0.44f, 1, 2))
        assertEquals(2, dockTabAt(2f, 0, 2))
        assertEquals(0, dockTabAt(2f, 0, 0))
    }

    @Test
    fun onlyNetDistanceAndAvailableDirectionCommitASkip() {
        fun step(distance: Float) = dockTrackStep(distance, 0.73f, true, true)
        assertEquals(1, step(-60f))
        assertEquals(-1, step(60f))
        assertEquals(0, step(-60f + 52f))
        assertEquals(0, dockTrackStep(150f, 1f, false, true))
        assertEquals(0, dockTrackStep(-150f, 1f, true, false))
        assertEquals(0, dockTrackStep(50f, 0f, true, true))
        assertEquals(-1, dockTrackStep(50f, 1f, true, true))
    }
}
