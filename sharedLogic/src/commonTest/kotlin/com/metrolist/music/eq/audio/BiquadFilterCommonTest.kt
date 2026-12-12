package com.metrolist.music.eq.audio

import com.metrolist.music.eq.data.FilterType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class BiquadFilterCommonTest {
    @Test
    fun zeroGainPassesMonoAndStereoSamplesThrough() {
        for (type in FilterType.entries) {
            val filter = BiquadFilter(sampleRate = 48_000, frequency = 1_000.0, gain = 0.0, filterType = type)
            assertEquals(0.25, filter.processSample(0.25), 1e-12)

            filter.reset()
            assertEquals(0.25 to -0.5, filter.processStereo(0.25, -0.5))
        }
    }

    @Test
    fun coefficientUpdatesPreserveDelayStateUntilReset() {
        val filter = BiquadFilter(sampleRate = 48_000, frequency = 1_000.0, gain = 6.0)
        val firstFrame = filter.processStereo(1.0, 0.0)
        assertNotEquals(0.0, firstFrame.first)
        assertEquals(0.0, firstFrame.second)

        filter.recalculate(gainOverride = -6.0)
        val afterRetune = filter.processStereo(0.0, 0.0)
        assertNotEquals(0.0, afterRetune.first)
        assertEquals(0.0, afterRetune.second)

        filter.reset()
        assertEquals(0.0 to 0.0, filter.processStereo(0.0, 0.0))
    }
}
