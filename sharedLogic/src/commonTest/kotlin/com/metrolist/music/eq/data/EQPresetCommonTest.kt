package com.metrolist.music.eq.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EQPresetCommonTest {
    @Test
    fun defaultsUseEightOrderedBandsInsideTheEditableRange() {
        val bands = EQPreset.defaultBands()

        assertEquals(8, bands.size)
        assertEquals(EQPreset.DEFAULT_BAND_FREQUENCIES.toList(), bands.map { it.frequency })
        assertEquals(true, bands.all { it.gain == 0.0 && it.q == EQPreset.DEFAULT_Q && it.enabled })
        bands.indices.forEach { index ->
            val bounds = EQPreset.frequencyBounds(index)
            assertEquals(true, bands[index].frequency in bounds)
        }
    }

    @Test
    fun generatedPresetsMatchTheirStableIdentifiers() {
        val presets = listOf(
            EQPreset.PRESET_STANDARD,
            EQPreset.PRESET_BALANCED,
            EQPreset.PRESET_MORE_BASS,
            EQPreset.PRESET_MORE_TREBLE,
            EQPreset.PRESET_VOICE,
        )

        presets.forEach { preset ->
            assertEquals(preset, EQPreset.matchPreset(EQPreset.bandsForPreset(preset)!!))
        }
        assertNull(EQPreset.bandsForPreset(EQPreset.PRESET_CUSTOM))
    }

    @Test
    fun automaticPreampUsesLargestPositiveGainAndHalfDecibelSteps() {
        assertEquals(-4.5, EQPreset.autoPreampDb(EQPreset.defaultBands().mapIndexed { i, band ->
            if (i == 2) band.copy(gain = 6.0) else band
        }, bassBoostDb = 2.0))
        assertEquals(-6.0, EQPreset.autoPreampDb(EQPreset.defaultBands(), bassBoostDb = 8.0))
        assertEquals(0.0, EQPreset.autoPreampDb(EQPreset.defaultBands().map { it.copy(gain = -2.0) }, 0.0))
    }
}
