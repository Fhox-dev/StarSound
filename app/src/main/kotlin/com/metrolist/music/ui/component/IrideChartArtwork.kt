package com.metrolist.music.ui.component

import com.metrolist.music.data.remote.ChartBackendPolicy
import java.util.Locale

fun chartCountryName(code: String, locale: Locale, globalLabel: String): String =
    if (code == "global") {
        globalLabel
    } else {
        Locale.Builder().setRegion(code.uppercase(Locale.ROOT)).build().getDisplayCountry(locale)
    }

fun supportsChartMarket(code: String): Boolean = ChartBackendPolicy.supportsMarket(code)
