/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.repository

import com.metrolist.music.data.remote.ChartMarket
import com.metrolist.music.data.remote.ChartMarketCatalogParser
import kotlinx.serialization.Serializable

data class ChartDirectoryState(
    val markets: List<ChartMarket> = ChartMarket.home,
    val hasSourceCatalog: Boolean = false,
    val refreshing: Boolean = false,
    val refreshFailed: Boolean = false,
)

@Serializable
data class CachedChartDirectory(val codes: List<String>, val savedAt: Long)

object ChartDirectoryPolicy {
    fun validCodes(codes: List<String>, isoCountryCodes: Set<String>): Boolean =
        codes.size >= 30 && codes.distinct().size == codes.size &&
            codes.containsAll(listOf("global", "us", "it")) &&
            codes.all { it == "global" || it in isoCountryCodes }

    fun parseSource(html: String, isoCountryCodes: Set<String>): List<String> {
        val codes = ChartMarketCatalogParser.parse(html, 0L, isoCountryCodes).codes
        require(validCodes(codes, isoCountryCodes)) { "Incomplete chart directory" }
        return codes
    }
}
