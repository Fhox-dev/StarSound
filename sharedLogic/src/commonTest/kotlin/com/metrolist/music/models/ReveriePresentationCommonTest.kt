package com.metrolist.music.models

import kotlin.test.Test
import kotlin.test.assertEquals

class ReveriePresentationCommonTest {
    @Test
    fun gestureAxisHonorsSlopAndDominantDirection() {
        assertEquals(ReverieGestureAxis.UNDECIDED, reverieGestureAxis(8f, 8f, 10f))
        assertEquals(ReverieGestureAxis.HORIZONTAL, reverieGestureAxis(11f, 10f, 10f))
        assertEquals(ReverieGestureAxis.VERTICAL, reverieGestureAxis(10f, -11f, 10f))
    }

    @Test
    fun swipeStepKeepsDistanceVelocityAndThresholdRules() {
        assertEquals(0, reverieSwipeStep(13.9f, 699f, 100f))
        assertEquals(1, reverieSwipeStep(-14f, 0f, 100f))
        assertEquals(-1, reverieSwipeStep(14f, 0f, 100f))
        assertEquals(1, reverieSwipeStep(0f, -700f, 100f))
        assertEquals(-1, reverieSwipeStep(0f, 700f, 100f))
    }

    @Test
    fun panelHeightAndChapterSelectionRespectBounds() {
        assertEquals(890f, reveriePanelHeight(1000f))
        assertEquals(0f, reveriePanelHeight(40f))
        val cursor = ReverieCursor(chapter = 1, revision = 2)
        assertEquals(ReverieCursor(chapter = 3, revision = 3, instant = true), seekReverieChapter(cursor, 3, 5))
        assertEquals(cursor, seekReverieChapter(cursor, -1, 5))
        assertEquals(cursor, seekReverieChapter(cursor, 5, 5))
    }

    @Test
    fun recapChapterNamesRemainStable() {
        assertEquals(
            listOf("OVERTURE", "TIME", "RHYTHM", "ARTIST", "SONG", "GENRES", "COLOURS", "ALBUM", "POSTER"),
            ReverieChapter.entries.map { it.name },
        )
    }
}