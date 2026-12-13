/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.wrapped

import kotlin.random.Random

data class WrappedMessageChoice(val index: Int, val range: LongRange)

object WrappedMessagePolicy {
    fun choose(minutes: Long, random: Random = Random.Default): WrappedMessageChoice {
        val matchedIndexes = (1..20).filter { minutes in rangeFor(it) }
        val index = matchedIndexes.randomOrNull(random) ?: 21
        return WrappedMessageChoice(index = index, range = rangeFor(index))
    }

    private fun rangeFor(index: Int): LongRange = when (index) {
        in 1..4 -> 0L..999L
        in 5..8 -> 1000L..4999L
        in 9..12 -> 5000L..14999L
        in 13..16 -> 15000L..39999L
        in 17..20 -> 40000L..Long.MAX_VALUE
        21 -> 0L..Long.MAX_VALUE
        else -> error("Unknown Wrapped message index: $index")
    }
}
