package com.metrolist.music.data.remote

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ChartMarketCatalogDomainTest {
    private val isoCodes = setOf("it", "us", "br", "jp", "ng", "af", "fr")
    private val index = """
        <a href="country/global_daily.html">Daily</a>
        <a href="country/it_daily.html">Daily</a>
        <a href="https://www.kworb.net/spotify/country/us_daily.html">Daily</a>
        <a href="country/it_daily.html">Duplicate</a>
        <a href="country/fr_weekly.html">Weekly</a>
        <a href="country/fr_daily_totals.html">Totals</a>
        <a href="country/zz_daily.html">Invalid country</a>
        <a href="https://example.com/spotify/country/br_daily.html">Untrusted host</a>
        <a href="https://kworb.net.evil.example/spotify/country/br_daily.html">Lookalike host</a>
        <a href="http://kworb.net/spotify/country/br_daily.html">Insecure scheme</a>
    """

    @Test
    fun discoversTrustedDailyMarketsAndDeduplicates() {
        val catalog = ChartMarketCatalogParser.parse(index, 123L, isoCodes)

        assertEquals(listOf("global", "it", "us"), catalog.codes)
        assertEquals(123L, catalog.checkedAt)
    }

    @Test
    fun rejectsMissingOrInvalidCatalogInsteadOfReplacingOfflineData() {
        assertFailsWith<IllegalArgumentException> {
            ChartMarketCatalogParser.parse("<h1>Service unavailable</h1>", 123L, isoCodes)
        }

        val catalog = ChartMarketCatalogParser.parse(index, 123L, isoCodes)
        assertTrue(ChartMarketCatalogParser.valid(catalog, isoCodes))
        assertFalse(ChartMarketCatalogParser.valid(catalog.copy(codes = catalog.codes + "../../x"), isoCodes))
        assertFalse(ChartMarketCatalogParser.valid(catalog.copy(codes = catalog.codes + "it"), isoCodes))
        assertFalse(ChartMarketCatalogParser.valid(catalog.copy(codes = listOf("it", "us", "fr")), isoCodes))
        assertFalse(ChartMarketCatalogParser.valid(catalog.copy(checkedAt = -1L), isoCodes))
    }

    @Test
    fun bootstrapMustContainGlobalAndOnlySupportedUniqueMarkets() {
        val bootstrap = listOf("global", "it", "us", "br")
        assertTrue(ChartMarketCatalogParser.valid(ChartMarketCatalog(bootstrap, 123L), isoCodes))
        assertFalse(ChartMarketCatalogParser.valid(ChartMarketCatalog(bootstrap.drop(1), 123L), isoCodes))
        assertFalse(ChartMarketCatalogParser.valid(ChartMarketCatalog(bootstrap + "br", 123L), isoCodes))
        assertFalse(ChartMarketCatalogParser.valid(ChartMarketCatalog(bootstrap + "zz", 123L), isoCodes))
    }
}
