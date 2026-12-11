package com.metrolist.music.models

import kotlinx.datetime.LocalDate
import kotlinx.datetime.atStartOfDayIn

/** Listening timestamps are stored as local calendar values encoded with UTC (see converters). */
fun ReverieMonth.listeningBounds(): LongRange {
    val start = LocalDate(year, month, 1).atStartOfDayIn(kotlinx.datetime.TimeZone.UTC).toEpochMilliseconds()
    val end = plusMonths(1).let { LocalDate(it.year, it.month, 1) }
        .atStartOfDayIn(kotlinx.datetime.TimeZone.UTC).toEpochMilliseconds()
    // Existing ranking queries use an exclusive lower bound and an inclusive upper bound.
    return (start - 1)..(end - 1)
}

fun completedReverieMonths(months: List<ReverieMonth>, today: LocalDate): List<ReverieMonth> =
    months.filter { it < ReverieMonth(today.year, today.monthNumber) }.distinct().sortedDescending()

/** Installation or restored history proves coverage; quiet days are not missing data. */
fun firstFullReverieMonth(trackingStarted: LocalDate): ReverieMonth {
    val startedMonth = ReverieMonth(trackingStarted.year, trackingStarted.monthNumber)
    return if (trackingStarted.day == 1) startedMonth else startedMonth.plusMonths(1)
}

fun coveredReverieMonths(
    months: List<ReverieMonth>,
    today: LocalDate,
    trackingStarted: LocalDate,
): List<ReverieMonth> = completedReverieMonths(months, today)
    .filter { it >= firstFullReverieMonth(trackingStarted) }

fun homeReverieMonth(
    months: List<ReverieMonth>,
    today: LocalDate,
    seenMonths: Set<String>,
    sessionMonths: Set<String>,
): ReverieMonth? {
    if (today.day > 7) return null
    val previousMonth = ReverieMonth(today.year, today.monthNumber).minusMonths(1)
    return previousMonth.takeIf {
        it in months && (it.toString() !in seenMonths || it.toString() in sessionMonths)
    }
}
