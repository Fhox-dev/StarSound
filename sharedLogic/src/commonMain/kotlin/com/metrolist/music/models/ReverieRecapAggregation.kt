/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.models

import kotlinx.datetime.LocalDateTime

data class ReverieRecapArtistInput(val id: String, val name: String, val artwork: String?)
data class ReverieRecapAlbumInput(val id: String, val title: String, val artwork: String?)
data class ReverieRecapSongInput(
    val id: String,
    val title: String,
    val artwork: String?,
    val explicit: Boolean,
    val video: Boolean,
    val episode: Boolean,
    val artists: List<ReverieRecapArtistInput>,
    val album: ReverieRecapAlbumInput?,
)
data class ReverieRecapEventInput(
    val timestamp: LocalDateTime,
    val playTime: Long,
    val song: ReverieRecapSongInput,
)
data class ReverieRecapCategoryInput(val name: String, val timeListened: Long?)
data class ReverieRankSummary(
    val id: String,
    val title: String,
    val subtitle: String,
    val artwork: String?,
    val milliseconds: Long,
    val plays: Int,
    val representativeSongId: String,
)
data class ReverieRecapSummary(
    val month: ReverieMonth,
    val milliseconds: Long,
    val plays: Int,
    val songs: List<ReverieRankSummary>,
    val artists: List<ReverieRankSummary>,
    val albums: List<ReverieRankSummary>,
    val categoryIndexes: List<Int>,
    val dailyMilliseconds: List<Long>,
)

/** Platform-neutral monthly grouping and ranking. Input order remains the tie-break for display metadata. */
fun aggregateReverieRecap(
    month: ReverieMonth,
    events: List<ReverieRecapEventInput>,
    categories: List<ReverieRecapCategoryInput> = emptyList(),
    hideVideoSongs: Boolean = false,
    hideExplicit: Boolean = false,
): ReverieRecapSummary {
    val listening = events.filter { row ->
        val timestamp = row.timestamp
        timestamp.year == month.year && timestamp.monthNumber == month.month && row.playTime > 0 &&
            !row.song.episode && (!hideVideoSongs || !row.song.video) &&
            (!hideExplicit || !row.song.explicit)
    }
    val ranking = compareByDescending<ReverieRankSummary> { it.milliseconds }
        .thenByDescending { it.plays }
        .thenBy { it.id }

    fun rank(
        id: String,
        title: String,
        subtitle: String,
        artwork: String?,
        rows: List<ReverieRecapEventInput>,
    ): ReverieRankSummary {
        val representative = rows.groupBy { it.song.id }.values
            .sortedWith(
                compareByDescending<List<ReverieRecapEventInput>> { group -> group.sumOf { it.playTime } }
                    .thenBy { it.first().song.id },
            ).first().first().song.id
        return ReverieRankSummary(
            id = id,
            title = title,
            subtitle = subtitle,
            artwork = artwork,
            milliseconds = rows.sumOf { it.playTime },
            plays = rows.size,
            representativeSongId = representative,
        )
    }

    val songs = listening.groupBy { it.song.id }.map { (id, rows) ->
        val song = rows.first().song
        rank(id, song.title, song.artists.joinToString { it.name }, song.artwork, rows)
    }.sortedWith(ranking)

    val artists = listening.flatMap { row ->
        row.song.artists.distinctBy { it.id }.map { it to row }
    }.groupBy { it.first.id }.map { (id, pairs) ->
        val artist = pairs.first().first
        rank(id, artist.name, "", artist.artwork, pairs.map { it.second })
    }.sortedWith(ranking)

    val albums = listening.filter { it.song.album != null }.groupBy { it.song.album!!.id }.map { (id, rows) ->
        val song = rows.first().song
        val album = requireNotNull(song.album)
        val artwork = album.artwork?.takeIf(String::isNotBlank)
            ?: rows.firstNotNullOfOrNull { it.song.artwork?.takeIf(String::isNotBlank) }
        rank(id, album.title, song.artists.joinToString { it.name }, artwork, rows)
    }.sortedWith(ranking)

    val days = LongArray(month.lengthOfMonth())
    listening.forEach { days[it.timestamp.day - 1] += it.playTime }
    val categoryIndexes = categories.withIndex()
        .filter { (it.value.timeListened ?: 0L) > 0L }
        .sortedByDescending { it.value.timeListened }
        .map { it.index }
    return ReverieRecapSummary(
        month = month,
        milliseconds = listening.sumOf { it.playTime },
        plays = listening.size,
        songs = songs,
        artists = artists,
        albums = albums,
        categoryIndexes = categoryIndexes,
        dailyMilliseconds = days.toList(),
    )
}

private fun ReverieMonth.lengthOfMonth(): Int = when (month) {
    2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}
