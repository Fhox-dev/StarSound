package com.metrolist.music.models

import java.time.LocalDate
import java.time.YearMonth

/** Keeps Android java.time callers on the shared monthly coverage policy. */
fun YearMonth.listeningBounds(): LongRange = toReverieMonth().listeningBounds()

fun completedReverieMonths(months: List<YearMonth>, today: LocalDate): List<YearMonth> =
    com.metrolist.music.models.completedReverieMonths(months.map(YearMonth::toReverieMonth), today.toSharedDate())
        .map(ReverieMonth::toYearMonth)

fun firstFullReverieMonth(trackingStarted: LocalDate): YearMonth =
    com.metrolist.music.models.firstFullReverieMonth(trackingStarted.toSharedDate()).toYearMonth()

fun coveredReverieMonths(months: List<YearMonth>, today: LocalDate, trackingStarted: LocalDate): List<YearMonth> =
    com.metrolist.music.models.coveredReverieMonths(
        months.map(YearMonth::toReverieMonth),
        today.toSharedDate(),
        trackingStarted.toSharedDate(),
    ).map(ReverieMonth::toYearMonth)

fun homeReverieMonth(
    months: List<YearMonth>,
    today: LocalDate,
    seenMonths: Set<String>,
    sessionMonths: Set<String>,
): YearMonth? = com.metrolist.music.models.homeReverieMonth(
    months.map(YearMonth::toReverieMonth),
    today.toSharedDate(),
    seenMonths,
    sessionMonths,
)?.toYearMonth()

private fun YearMonth.toReverieMonth() = ReverieMonth(year, monthValue)

private fun ReverieMonth.toYearMonth() = YearMonth.of(year, month)

private fun LocalDate.toSharedDate() = kotlinx.datetime.LocalDate(year, monthValue, dayOfMonth)
