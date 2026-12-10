package com.metrolist.music.ui.screens.equalizer

import com.metrolist.music.eq.data.FilterType
import com.metrolist.music.eq.data.ParametricEQBand
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EqCurveMathCommonTest {
    @Test
    fun logarithmicFrequencyScaleHasStableEndpointsAndRoundTripsGridFrequencies() {
        assertEquals(0f, EqCurveMath.logFraction(EqCurveMath.MIN_DISPLAY_FREQUENCY))
        assertEquals(1f, EqCurveMath.logFraction(EqCurveMath.MAX_DISPLAY_FREQUENCY))

        listOf(20.0, 50.0, 100.0, 500.0, 1000.0, 5000.0, 10000.0, 20000.0).forEach { frequency ->
            val restored = EqCurveMath.frequencyAt(EqCurveMath.logFraction(frequency))
            assertTrue(kotlin.math.abs(restored - frequency) / frequency < 1e-6)
        }
    }

    @Test
    fun responseCombinesPreampAndEnabledBandWhileIgnoringDisabledAndFlatBands() {
        val bands = listOf(
            ParametricEQBand(1000.0, 6.0, 1.0, FilterType.PK),
            ParametricEQBand(500.0, 5.0, 1.0, FilterType.PK, enabled = false),
            ParametricEQBand(2000.0, 0.0, 1.0, FilterType.PK),
        )

        assertEquals(4.0, EqCurveMath.responseDb(bands, 0.0, -2.0, 1000.0), 1e-6)
    }

    @Test
    fun responseIncludesBassBoostShelfWhenRequested() {
        val withoutBoost = EqCurveMath.responseDb(emptyList(), 0.0, 1.5, 40.0)
        val withBoost = EqCurveMath.responseDb(emptyList(), 3.0, 1.5, 40.0)

        assertTrue(withBoost > withoutBoost)
        assertEquals(1.5, withoutBoost)
    }
}
