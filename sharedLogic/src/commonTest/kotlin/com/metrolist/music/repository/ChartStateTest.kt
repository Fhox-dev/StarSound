package com.metrolist.music.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChartStateTest {
    @Test
    fun chartStateKeepsNeutralAndFailureFlagsIndependent() {
        assertEquals(ChartState(), ChartState(chart = null))
        val failed = ChartState(refreshFailed = true, sourceMissing = true)
        assertFalse(failed.refreshing)
        assertTrue(failed.refreshFailed)
        assertTrue(failed.sourceMissing)
    }

    @Test
    fun trackStateDefaultsAndKeepsCheckedAtInEpochMilliseconds() {
        val state = ChartTrackState(ChartTrackStatus.LOADING)
        assertEquals(null, state.song)
        assertTrue(state.checkedAt > 0L)
        assertEquals(ChartTrackStatus.READY, state.copy(status = ChartTrackStatus.READY).status)
    }
}
