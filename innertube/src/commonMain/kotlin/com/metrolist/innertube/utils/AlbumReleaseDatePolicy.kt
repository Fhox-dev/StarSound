package com.metrolist.innertube.utils

data class ParsedAlbumReleaseDate(
    val year: Int,
    val month: Int = 1,
    val day: Int = 1,
)

internal fun parseAlbumReleaseDateParts(value: String?): ParsedAlbumReleaseDate? {
    if (value == null || value.length !in setOf(4, 7, 10)) return null
    val year = value.substring(0, 4).toAsciiInt() ?: return null
    if (year !in 1..9999) return null
    if (value.length == 4) return ParsedAlbumReleaseDate(year)
    if (value[4] != '-') return null

    val month = value.substring(5, 7).toAsciiInt() ?: return null
    if (month !in 1..12) return null
    if (value.length == 7) return ParsedAlbumReleaseDate(year, month)
    if (value[7] != '-') return null

    val day = value.substring(8, 10).toAsciiInt() ?: return null
    val daysInMonth =
        when (month) {
            2 -> if (year.isLeapYear()) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
    if (day !in 1..daysInMonth) return null
    return ParsedAlbumReleaseDate(year, month, day)
}

/** Platform-free release date with the same year-only fallback used by album sorting. */
fun albumReleaseDateParts(releaseDate: String?, year: Int?): ParsedAlbumReleaseDate? =
    parseAlbumReleaseDateParts(releaseDate)
        ?: year?.takeIf { it in 1..9999 }?.let { ParsedAlbumReleaseDate(it) }

fun needsPreciseAlbumReleaseDate(current: String?, year: Int?): Boolean {
    val date = parseAlbumReleaseDateParts(current) ?: return true
    return current?.length != 10 || (year != null && year in 1..9999 && date.year != year)
}

/** Keep known date components and never replace an album's date with another year's edition. */
fun morePreciseAlbumReleaseDate(current: String?, candidate: String?, year: Int?): String? {
    val proposed = candidate ?: return null
    val date = parseAlbumReleaseDateParts(proposed) ?: return null
    val expectedYear = year?.takeIf { it in 1..9999 } ?: parseAlbumReleaseDateParts(current)?.year
    if (expectedYear != null && date.year != expectedYear) return null
    val previous = current?.takeIf {
        parseAlbumReleaseDateParts(it)?.year?.let { previousYear -> previousYear == expectedYear } == true
    }
    if (previous != null && (proposed.length <= previous.length || !proposed.startsWith(previous))) return null
    return proposed
}

private fun String.toAsciiInt(): Int? {
    if (isEmpty() || any { it !in '0'..'9' }) return null
    return toIntOrNull()
}

private fun Int.isLeapYear(): Boolean = this % 4 == 0 && (this % 100 != 0 || this % 400 == 0)
