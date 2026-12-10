package com.metrolist.music.eq.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EqFilterMathCommonTest {
    @Test
    fun zeroGainPeakingFilterRemainsUnityAcrossTheAudioBand() {
        val coefficients = EqFilterMath.peaking(48000.0, 1000.0, gainDb = 0.0, q = 1.0)

        listOf(20.0, 100.0, 1000.0, 10000.0, 23999.0).forEach { frequency ->
            assertEquals(0.0, EqFilterMath.magnitudeDb(coefficients, frequency, 48000.0), 1e-8)
        }
    }

    @Test
    fun lowShelfAppliesGainAtLowFrequencyAndTendsToUnityAtNyquist() {
        val coefficients = EqFilterMath.lowShelf(48000.0, 200.0, gainDb = 6.0)

        assertEquals(6.0, EqFilterMath.magnitudeDb(coefficients, 1.0, 48000.0), 0.05)
        assertEquals(0.0, EqFilterMath.magnitudeDb(coefficients, 23999.0, 48000.0), 0.05)
    }

    @Test
    fun highShelfRetainsItsCurrentAndroidResponseCurve() {
        val coefficients = EqFilterMath.highShelf(48000.0, 8000.0, gainDb = -4.0)

        assertEquals(10.129800694277185, EqFilterMath.magnitudeDb(coefficients, 1.0, 48000.0), 1e-8)
        assertEquals(-15.842223449841232, EqFilterMath.magnitudeDb(coefficients, 23999.0, 48000.0), 1e-8)
    }

    @Test
    fun normalizedCoefficientsRemainFiniteForSupportedFilterTypes() {
        val filters = listOf(
            EqFilterMath.peaking(48000.0, 1000.0, 6.0, 0.5),
            EqFilterMath.lowShelf(48000.0, 90.0, 8.0),
            EqFilterMath.highShelf(48000.0, 12000.0, -6.0),
        )

        assertTrue(filters.all { coefficients -> coefficients.size == 5 && coefficients.all(Double::isFinite) })
    }
}
