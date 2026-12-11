package com.metrolist.music.models

data class ReverieGenreSong(val id: String, val milliseconds: Long)

data class ReverieGenreRank(
    val name: String,
    val milliseconds: Long,
    val songCount: Int,
    val representativeSongId: String,
)

/** Stable top genres from cached song-to-genre assignments; no platform locale APIs required. */
fun rankReverieGenreAssignments(
    songs: List<ReverieGenreSong>,
    assignments: Map<String, List<String>>,
): List<ReverieGenreRank> = songs.flatMap { song ->
    assignments[song.id].orEmpty()
        .map(String::trim)
        .filter(String::isNotBlank)
        .distinctBy(String::lowercase)
        .map { it to song }
}.groupBy { it.first.lowercase() }.values.map { matches ->
    val representative = matches.maxBy { it.second.milliseconds }
    ReverieGenreRank(
        name = representative.first,
        milliseconds = matches.sumOf { it.second.milliseconds },
        songCount = matches.size,
        representativeSongId = representative.second.id,
    )
}.sortedWith(compareByDescending<ReverieGenreRank> { it.milliseconds }.thenBy { it.name }).take(4)
