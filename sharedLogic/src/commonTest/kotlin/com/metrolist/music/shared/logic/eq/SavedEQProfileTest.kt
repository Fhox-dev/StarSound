package com.metrolist.music.shared.logic.eq

import com.metrolist.music.eq.data.ParametricEQBand
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SavedEQProfileTest {
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    @Test
    fun profileSerializationKeepsExistingFieldNamesAndDefaults() {
        val profile = SavedEQProfile(
            id = "custom-1",
            name = "Studio",
            deviceModel = "Studio",
            bands = listOf(ParametricEQBand(frequency = 100.0, gain = 2.0)),
            addedTimestamp = 1_700_000_000_000,
            bassBoostIntensity = 0.5,
            transientStrength = 0.25,
        )

        val encoded = json.encodeToString(profile)
        val decoded = json.decodeFromString<SavedEQProfile>(encoded)

        assertEquals(profile, decoded)
        assertTrue(encoded.contains("\"addedTimestamp\":1700000000000"))
        assertTrue(encoded.contains("\"bassBoostIntensity\":0.5"))
        assertTrue(encoded.contains("\"transientStrength\":0.25"))
    }

    @Test
    fun legacyJsonWithoutTimestampUsesCurrentEpochMillisDefault() {
        val before = kotlin.time.Clock.System.now().toEpochMilliseconds()
        val decoded = json.decodeFromString<SavedEQProfile>(
            """{"id":"legacy","name":"Old","deviceModel":"Old","bands":[],"preamp":0.0,"isCustom":false,"isActive":false,"bassBoostIntensity":0.0,"transientStrength":0.0}""",
        )
        val after = kotlin.time.Clock.System.now().toEpochMilliseconds()

        assertTrue(decoded.addedTimestamp in before..after)
    }

    @Test
    fun bassBoostDbUsesSharedPresetScale() {
        val profile = SavedEQProfile(
            id = "bass",
            name = "Bass",
            deviceModel = "Bass",
            bands = emptyList(),
            bassBoostIntensity = 0.5,
        )

        assertEquals(4.0, profile.bassBoostDb())
    }
}
