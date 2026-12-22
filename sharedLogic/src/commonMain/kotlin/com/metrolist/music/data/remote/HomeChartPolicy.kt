package com.metrolist.music.data.remote

/** Only a checked chart can supply a Home card. No playlist is created by browsing. */
data class HomeChart(val market: ChartMarket, val trackCount: Int) {
    init { require(trackCount > 0) }
}

object HomeChartPolicy {
    fun showHumanitarianNotice(code: String): Boolean = when (code) {
        "ru", "il", "us", "sd" -> true
        else -> false
    }

    private val languageMarkets = mapOf(
        "en" to "us", "es" to "es", "it" to "it", "fr" to "fr", "de" to "de",
        "pt" to "pt", "ja" to "jp", "ko" to "kr", "zh" to "tw", "ar" to "sa",
        "hi" to "in", "bn" to "in", "th" to "th", "vi" to "vn", "ms" to "my",
        "id" to "id", "ru" to "ru", "tr" to "tr", "pl" to "pl", "nl" to "nl",
        "da" to "dk", "sv" to "se", "nb" to "no", "nn" to "no", "no" to "no",
        "fi" to "fi", "el" to "gr", "cs" to "cz", "sk" to "sk", "uk" to "ua",
        "he" to "il", "hu" to "hu", "ro" to "ro", "bg" to "bg", "et" to "ee",
        "is" to "is", "lv" to "lv", "lt" to "lt", "ur" to "pk", "fil" to "ph",
    )

    fun preferredMarket(language: String, region: String): String? {
        val country = region.lowercase()
        val regional = when (language) {
            "en" -> country in setOf("us", "gb", "ca", "au", "nz", "ie", "in", "sg", "za")
            "es" -> country in setOf("ar", "bo", "cl", "co", "cr", "do", "ec", "es", "gt", "hn", "mx", "ni", "pa", "pe", "py", "sv", "uy", "ve")
            "pt" -> country == "br" || country == "pt"
            "zh" -> country == "hk" || country == "tw"
            "ar" -> country in setOf("ae", "eg", "ma", "sa")
            else -> false
        }
        return if (regional) country else languageMarkets[language] ?: country.takeIf(ChartBackendPolicy::supportsMarket)
    }

    /** Stable ties retain the caller's localized country order. */
    fun ordered(
        markets: List<ChartMarket>,
        preferred: String?,
        listeningMs: Map<String, Long>,
    ): List<ChartMarket> = markets.distinct().filter { ChartBackendPolicy.supportsMarket(it.code) }
        .sortedWith(compareBy<ChartMarket> {
            when (it.code) {
                "global" -> 0
                preferred -> 1
                else -> 2
            }
        }.thenByDescending { listeningMs[it.code] ?: 0L })

    fun checkedCard(market: ChartMarket, chart: DailyChart?, sourceMissing: Boolean, today: String): HomeChart? {
        if (sourceMissing || chart == null || chart.tracks.isEmpty() ||
            !chart.isCurrentForCode(market.code, today)
        ) return null
        return HomeChart(market, chart.tracks.size)
    }
}
