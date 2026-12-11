package com.metrolist.music.data.remote

import java.util.Locale

object ChartMarkets {
    const val INDEX_URL = ChartMarketCatalogParser.INDEX_URL
    private val isoCodes = Locale.getISOCountries().map { it.lowercase(Locale.ROOT) }.toSet()

    val countries: List<ChartMarket> = isoCodes.sorted().map(::ChartMarket)

    // Offline bootstrap; the public country index updates this list automatically.
    val bootstrap: List<ChartMarket> = ("global us gb ad ar au at by be bo br bg ca cl co cr cy cz dk do ec eg sv ee fi fr " +
        "de gr gt hn hk hu is in id ie il it jp kz lv lt lu my mt mx ma nl nz ni ng no pk pa py pe ph pl pt ro ru sa " +
        "sg sk za kr es se ch tw th tr ua ae uy ve vn").split(' ').map(::ChartMarket)

    fun valid(catalog: ChartMarketCatalog): Boolean = ChartMarketCatalogParser.valid(catalog, isoCodes)

    fun parse(html: String, checkedAt: Long): ChartMarketCatalog =
        ChartMarketCatalogParser.parse(html, checkedAt, isoCodes)
}
