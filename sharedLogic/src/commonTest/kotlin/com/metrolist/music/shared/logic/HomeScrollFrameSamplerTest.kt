package com.metrolist.music.shared.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeScrollFrameSamplerTest {
    @Test
    fun ignoresInvalidDurationsWithoutAdvancingSample() {
        val sampler = HomeScrollFrameSampler(framesPerSample = 2, minimumSlowFrames = 1)

        assertNull(sampler.record(0L, 10L))
        assertNull(sampler.record(10L, 0L))
        assertFalse(sampler.isComplete)
        assertNull(sampler.record(10L, 10L))
        assertEquals(false, sampler.record(10L, 10L))
    }

    @Test
    fun returnsSlowOnlyWhenThresholdIsReached() {
        val belowThreshold = HomeScrollFrameSampler(framesPerSample = 3, minimumSlowFrames = 2)
        assertNull(belowThreshold.record(20L, 10L))
        assertNull(belowThreshold.record(10L, 10L))
        assertEquals(false, belowThreshold.record(10L, 10L))

        val atThreshold = HomeScrollFrameSampler(framesPerSample = 3, minimumSlowFrames = 2)
        assertNull(atThreshold.record(20L, 10L))
        assertNull(atThreshold.record(20L, 10L))
        assertEquals(true, atThreshold.record(20L, 10L))
    }

    @Test
    fun completedSampleIgnoresSubsequentFrames() {
        val sampler = HomeScrollFrameSampler(framesPerSample = 1, minimumSlowFrames = 1)

        assertEquals(true, sampler.record(20L, 10L))
        assertTrue(sampler.isComplete)
        assertNull(sampler.record(1_000L, 10L))
    }
}
