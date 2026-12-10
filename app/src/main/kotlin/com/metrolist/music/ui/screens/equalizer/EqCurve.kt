package com.metrolist.music.ui.screens.equalizer

import com.metrolist.music.eq.data.ParametricEQBand

/**
 * Frequency-response evaluation for the editor's live curve preview.
 * Uses a nominal 48 kHz sample rate; visualization only.
 */
object EqCurve {

    const val NOMINAL_SAMPLE_RATE = EqCurveMath.NOMINAL_SAMPLE_RATE
    const val MIN_DISPLAY_FREQUENCY = EqCurveMath.MIN_DISPLAY_FREQUENCY
    const val MAX_DISPLAY_FREQUENCY = EqCurveMath.MAX_DISPLAY_FREQUENCY
    const val DISPLAY_RANGE_DB = EqCurveMath.DISPLAY_RANGE_DB

    val GRID_LINES = EqCurveMath.GRID_LINES

    fun responseDb(
        bands: List<ParametricEQBand>,
        bassBoostDb: Double,
        preampDb: Double,
        frequency: Double
    ): Double = EqCurveMath.responseDb(bands, bassBoostDb, preampDb, frequency)

    fun logFraction(frequency: Double): Float = EqCurveMath.logFraction(frequency)

    fun frequencyAt(fraction: Float): Double = EqCurveMath.frequencyAt(fraction)

    fun formatFrequency(frequency: Double): String = when {
        frequency >= 1000 -> {
            val khz = frequency / 1000.0
            if (khz % 1.0 < 0.05 || khz % 1.0 > 0.95) "${khz.toInt()} kHz"
            else "%.1f kHz".format(khz)
        }
        else -> "${frequency.toInt()} Hz"
    }

    fun formatGain(gain: Double): String = "%+.1f dB".format(gain)
}
