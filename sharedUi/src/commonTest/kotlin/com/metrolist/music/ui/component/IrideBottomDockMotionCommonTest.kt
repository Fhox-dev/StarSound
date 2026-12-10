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
}
