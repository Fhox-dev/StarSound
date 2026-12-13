/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.repository

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChartDirectoryPolicyTest {
    private val countries = setOf("us", "it", "fr")

    @Test
    fun validatesCompleteUniqueCountryIndexAndRequiredMarkets() {
        val valid = listOf("global", "us", "it") + (1..27).map { "country-$it" }
        val iso = countries + valid.drop(3)

        assertTrue(ChartDirectoryPolicy.validCodes(valid, iso))
        assertFalse(ChartDirectoryPolicy.validCodes(valid.dropLast(1), iso))
        assertFalse(ChartDirectoryPolicy.validCodes(valid + "us", iso))
        assertFalse(ChartDirectoryPolicy.validCodes(valid.filterNot { it == "it" }, iso))
        assertFalse(ChartDirectoryPolicy.validCodes(valid + "invalid", iso))
    }

    @Test
    fun cachedDirectoryJsonKeepsExistingFieldNamesAndOrder() {
        val cached = CachedChartDirectory(listOf("global", "it"), 123L)
        val json = Json.encodeToString(cached)

        assertEquals("{\"codes\":[\"global\",\"it\"],\"savedAt\":123}", json)
        assertEquals(cached, Json.decodeFromString(json))
    }
}
