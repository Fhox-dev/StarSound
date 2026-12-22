package com.metrolist.music.db

import com.metrolist.innertube.utils.albumReleaseDateParts
import com.metrolist.music.db.entities.Album
import java.util.Locale

internal expect fun platformLocalePrimaryComparator(): Comparator<String>

/** Shared album date ordering used by Android, iOS and desktop library views. */
fun sortAlbumsByReleaseDate(albums: List<Album>, descending: Boolean): List<Album> {
    val dates = albums.associate { album ->
        val year = album.album.year?.takeIf { it in 1..9999 }
        val parsedDate = albumReleaseDateParts(album.album.releaseDate, year)
            ?.takeIf { year == null || it.year == year }
            ?: albumReleaseDateParts(null, year)
        album.id to parsedDate?.let {
            AlbumReleaseDateKey(
                year = it.year,
                month = it.month,
                day = it.day,
            )
        }
    }

    return albums.sortedWith(Comparator { first, second ->
        val firstDate = dates[first.id]
        val secondDate = dates[second.id]
        var result = compareValues(firstDate == null, secondDate == null)

        if (result == 0 && firstDate != null && secondDate != null) {
            result = compareReleaseDates(firstDate, secondDate, descending)
        }

        if (result == 0) {
            result = first.album.title.lowercase(Locale.ROOT).compareTo(second.album.title.lowercase(Locale.ROOT))
        }
        if (result == 0) result = first.id.compareTo(second.id)
        result
    })
}

private data class AlbumReleaseDateKey(
    val year: Int,
    val month: Int?,
    val day: Int?,
)

private fun compareReleaseDates(
    first: AlbumReleaseDateKey,
    second: AlbumReleaseDateKey,
    descending: Boolean,
): Int {
    fun compareKnownValues(firstValue: Int, secondValue: Int): Int =
        if (descending) compareValues(secondValue, firstValue) else compareValues(firstValue, secondValue)

    val year = compareKnownValues(first.year, second.year)
    if (year != 0) return year

    if (first.month == null || second.month == null) {
        return when {
            first.month != null -> -1
            second.month != null -> 1
            else -> 0
        }
    }

    val month = compareKnownValues(first.month, second.month)
    if (month != 0) return month

    if (first.day == null || second.day == null) {
        return when {
            first.day != null -> -1
            second.day != null -> 1
            else -> 0
        }
    }

    return compareKnownValues(first.day, second.day)
}
