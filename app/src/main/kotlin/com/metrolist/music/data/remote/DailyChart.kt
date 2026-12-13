package com.metrolist.music.data.remote

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

/** Localized market label remains a platform adapter over the shared market code. */
fun ChartMarket.countryName(locale: Locale = Locale.getDefault()): String =
    Locale.Builder().setRegion(code.uppercase(Locale.ROOT)).build().getDisplayCountry(locale)

fun DailyChart.isHistorical(today: LocalDate = LocalDate.now(java.time.ZoneOffset.UTC)): Boolean =
    isHistoricalOn(today.toString())

fun DailyChart.isUsableFor(market: ChartMarket): Boolean = isUsableFor(market.code)

fun DailyChart.isCurrentFor(market: ChartMarket, today: LocalDate = LocalDate.now(java.time.ZoneOffset.UTC)): Boolean =
    isCurrentForCode(market.code, today.toString())

object DailyChartParser {
    const val TRACK_COUNT = DailyChartDocumentParser.TRACK_COUNT
    private val dateFormatter = DateTimeFormatter.ofPattern("uuuu/MM/dd").withResolverStyle(ResolverStyle.STRICT)

    fun parse(html: String, market: ChartMarket, checkedAt: Long): DailyChart {
        try {
            return DailyChartDocumentParser.parse(html, market.code, market.url, checkedAt)
        } catch (error: InvalidChartDateException) {
            // Preserve the Android-facing DateTimeParseException contract.
            LocalDate.parse(error.value, dateFormatter)
            throw error
        }
    }
}
