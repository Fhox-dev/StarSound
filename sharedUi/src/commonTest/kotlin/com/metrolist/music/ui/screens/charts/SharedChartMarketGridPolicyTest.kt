package com.metrolist.music.ui.screens.charts

import com.metrolist.music.data.remote.ChartMarket
import kotlin.test.Test
import kotlin.test.assertEquals

class SharedChartMarketGridPolicyTest {
    @Test
    fun keepsMarketOrderAndCreatesBalancedTwoColumnRows() {
        val markets = listOf("it", "global", "us", "gb", "fr").map(::ChartMarket)
        val rows = SharedChartMarketGridPolicy.rows(markets)

        assertEquals(
            listOf(listOf("it", "global"), listOf("us", "gb"), listOf("fr")),
            rows.map { row -> row.map { it.code } },
        )
        assertEquals(listOf("charts_it", "charts_us", "charts_fr"), rows.map(SharedChartMarketGridPolicy::key))
    }
}
