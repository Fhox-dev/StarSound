/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.extensions

import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.sortAlbumsByReleaseDate
import com.metrolist.innertube.utils.ParsedAlbumReleaseDate
import com.metrolist.innertube.utils.albumReleaseDateParts

internal fun parseAlbumReleaseDate(value: String?): ParsedAlbumReleaseDate? = albumReleaseDateParts(value, year = null)

fun List<Album>.sortedByReleaseDate(descending: Boolean): List<Album> =
    sortAlbumsByReleaseDate(this, descending)
