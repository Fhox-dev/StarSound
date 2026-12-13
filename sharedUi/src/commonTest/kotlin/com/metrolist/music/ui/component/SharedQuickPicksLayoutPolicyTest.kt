package com.metrolist.music.ui.component

import kotlin.test.Test
import kotlin.test.assertEquals

class SharedQuickPicksLayoutPolicyTest {
    @Test
    fun rowCountKeepsPartialAndMinimumLayoutsInsideFourRows() {
        assertEquals(1, SharedQuickPicksLayoutPolicy.rows(0, 1))
        assertEquals(1, SharedQuickPicksLayoutPolicy.rows(1, 1))
        assertEquals(3, SharedQuickPicksLayoutPolicy.rows(3, 1))
        assertEquals(4, SharedQuickPicksLayoutPolicy.rows(5, 2))
        assertEquals(4, SharedQuickPicksLayoutPolicy.rows(20, 7))
    }

    @Test
    fun choosesTwoColumnsAtSameWidthThresholdAndKeepsColumnFirstOrder() {
        assertEquals(1, SharedQuickPicksLayoutPolicy.columns(651.99f))
        assertEquals(2, SharedQuickPicksLayoutPolicy.columns(652f))
        assertEquals(0.9f, SharedQuickPicksLayoutPolicy.itemWidthFactor(673.68f))
        assertEquals(0.475f, SharedQuickPicksLayoutPolicy.itemWidthFactor(673.69f))

        val rows = 3
        val columns = 2
        assertEquals(0, SharedQuickPicksLayoutPolicy.itemIndex(0, 0, 0, rows, columns))
        assertEquals(2, SharedQuickPicksLayoutPolicy.itemIndex(0, 0, 2, rows, columns))
        assertEquals(3, SharedQuickPicksLayoutPolicy.itemIndex(0, 1, 0, rows, columns))
        assertEquals(8, SharedQuickPicksLayoutPolicy.itemIndex(1, 0, 2, rows, columns))
    }
}
