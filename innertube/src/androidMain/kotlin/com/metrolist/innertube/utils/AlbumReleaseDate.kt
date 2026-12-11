package com.metrolist.innertube.utils

import java.time.LocalDate

/** Android adapter preserving the existing java.time API for Android callsites. */
fun parseAlbumReleaseDate(value: String?): LocalDate? =
    parseAlbumReleaseDateParts(value)?.let { LocalDate.of(it.year, it.month, it.day) }

fun albumReleaseDate(releaseDate: String?, year: Int?): LocalDate? =
    parseAlbumReleaseDate(releaseDate) ?: year?.takeIf { it in 1..9999 }?.let { LocalDate.of(it, 1, 1) }
