/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.wrapped

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WrappedMessagePolicyTest {
    @Test
    fun selectsMessageFromMatchingListeningBand() {
        val cases = listOf(
            0L to (1..4),
            999L to (1..4),
            1000L to (5..8),
            4999L to (5..8),
            5000L to (9..12),
            14999L to (9..12),
            15000L to (13..16),
            39999L to (13..16),
            40000L to (17..20),
            Long.MAX_VALUE to (17..20),
        )

        cases.forEachIndexed { index, (minutes, expectedIndexes) ->
            val choice = WrappedMessagePolicy.choose(minutes, Random(index))
            assertTrue(choice.index in expectedIndexes)
            assertTrue(minutes in choice.range)
        }
    }

    @Test
    fun retainsFallbackMessageForOutOfRangeNegativeMinutes() {
        val choice = WrappedMessagePolicy.choose(-1L, Random(0))

        assertEquals(21, choice.index)
        assertEquals(0L..Long.MAX_VALUE, choice.range)
    }
}
