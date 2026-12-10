package com.metrolist.music.ui.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IrideFolioSectionEntranceOrderCommonTest {
    @Test
    fun choosesVisibleUnstartedSectionNearestTheTop() {
        val next =
            nextIrideFolioEntrance(
                slots =
                    listOf(
                        candidate("below", top = 120f),
                        candidate("above", top = -20f, visible = false),
                        candidate("first", top = 18f),
                    ),
                started = emptySet(),
            )

        assertEquals("first", next?.key)
    }

    @Test
    fun breaksEqualPositionTiesByKey() {
        val next =
            nextIrideFolioEntrance(
                slots = listOf(candidate("z", 4f), candidate("a", 4f)),
                started = emptySet(),
            )

        assertEquals("a", next?.key)
    }

    @Test
    fun excludesAlreadyStartedSections() {
        val next =
            nextIrideFolioEntrance(
                slots = listOf(candidate("first", 1f), candidate("second", 2f)),
                started = setOf("first"),
            )

        assertEquals("second", next?.key)
    }

    @Test
    fun returnsNullWhenNoVisibleUnstartedSectionRemains() {
        val next =
            nextIrideFolioEntrance(
                slots = listOf(candidate("hidden", 1f, visible = false)),
                started = emptySet(),
            )

        assertNull(next)
    }

    private fun candidate(
        key: String,
        top: Float,
        visible: Boolean = true,
        ready: Boolean = true,
    ) = IrideFolioEntranceCandidate(key, IrideFolioEntranceSlot(top, visible, ready))
}
