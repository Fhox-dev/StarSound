package com.metrolist.music.data.remote

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ChartMarketTest {
    @Test
    fun keepsStableMarketIdsAndSourceUrl() {
        assertEquals(listOf("global", "it", "us"), ChartMarket.home.map { it.code })
        assertEquals(
            "https://kworb.net/spotify/country/it_daily.html",
            ChartMarket.Italy.url,
        )
        assertEquals(ChartMarket("gb"), ChartMarket("gb"))
    }

    @Test
    fun rejectsMalformedMarketCodes() {
        listOf("IT", "ita", "1a", "global ").forEach { code ->
            assertFailsWith<IllegalArgumentException> { ChartMarket(code) }
        }
    }
}
