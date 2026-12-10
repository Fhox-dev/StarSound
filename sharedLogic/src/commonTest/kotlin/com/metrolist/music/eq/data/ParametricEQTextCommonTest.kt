package com.metrolist.music.eq.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ParametricEQTextCommonTest {
    @Test
    fun parsesPreampBandsAndMetadataWithoutChangingValues() {
        val parsed = ParametricEQText.parseText(
            """Name: Studio profile
                Preamp: -5.2 dB
                Filter 1: ON LSC Fc 105 Hz Gain 8.8 dB Q 0.70
                Filter 2: ON PK Fc 70 Hz Gain -6.7 dB Q 0.29
                Filter 3: OFF PK Fc 100 Hz Gain 2 dB Q 1
            """.trimIndent(),
        )

        assertEquals(-5.2, parsed.preamp)
        assertEquals("Studio profile", parsed.metadata["Name"])
        assertEquals(2, parsed.bands.size)
        assertEquals(ParametricEQBand(105.0, 8.8, 0.70, FilterType.LSC), parsed.bands[0])
        assertEquals(ParametricEQBand(70.0, -6.7, 0.29, FilterType.PK), parsed.bands[1])
    }

    @Test
    fun malformedAndUnknownFilterLinesAreSkipped() {
        val parsed = ParametricEQText.parseText(
            """Filter 1: ON Unsupported Fc 100 Hz Gain 2 dB Q 1
                Filter 2: ON PK Fc 100 Hz Gain 2 dB
                Filter 3: OFF PK Fc 200 Hz Gain 3 dB Q 1
            """.trimIndent(),
        )
        assertTrue(parsed.bands.isEmpty())
    }

    @Test
    fun validationRetainsExistingLimitsAndMessages() {
        val invalid = ParametricEQ(
            preamp = 60.0,
            bands = listOf(ParametricEQBand(frequency = 0.0, gain = 40.0, q = 0.0)),
        )
        assertEquals(
            listOf(
                "Preamp value 60.0 dB is out of range (-50 to +50 dB)",
                "Band 1: Frequency 0.0 Hz is out of range (1 to 100000 Hz)",
                "Band 1: Gain 40.0 dB is out of range (-30 to +30 dB)",
                "Band 1: Q factor 0.0 is out of range (0.01 to 20)",
            ),
            ParametricEQText.validate(invalid),
        )
    }

    @Test
    fun exportFormattingUsesInjectedQFormatter() {
        val profile = ParametricEQ(preamp = -1.0, bands = listOf(ParametricEQBand(1000.0, 2.5, 0.7)))
        assertEquals(
            "Preamp: -1.0 dB\nFilter 1: ON PK Fc 1000 Hz Gain 2.5 dB Q q=0.70\n",
            ParametricEQText.toFileFormat(profile) { "q=0.70" },
        )
    }
}
