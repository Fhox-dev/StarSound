package com.metrolist.music.utils

import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.pages.AlbumPage
import com.metrolist.innertube.utils.albumReleaseDateParts
import kotlin.math.abs

const val AlbumDeluxeGroupingEnabled = false

data class AlbumDeluxeBlock(
    val sourceAlbumId: String,
    val sourceAlbumTitle: String,
    val songIds: List<String>,
)

/** Compare complete track lists before display filters, preserving source ordering. */
fun sharedAlbumEdge(current: List<SongItem>, previous: List<SongItem>): List<String>? {
    fun String.normalized() = trim().lowercase().replace(Regex("\\s+"), " ")
    fun sameRecording(song: SongItem, other: SongItem): Boolean {
        val duration = song.duration
        val otherDuration = other.duration
        return song.id == other.id ||
            (song.title.normalized() == other.title.normalized() &&
                song.artists.isNotEmpty() && other.artists.isNotEmpty() &&
                song.artists.map { it.name.normalized() }.toSet() == other.artists.map { it.name.normalized() }.toSet() &&
                duration != null && otherDuration != null && abs(duration - otherDuration) <= 2 &&
                song.explicit == other.explicit)
    }

    val shared = current.indices.filter { index -> previous.any { sameRecording(current[index], it) } }
    if (shared.size < 3 || shared.last() - shared.first() + 1 != shared.size) return null
    if (shared.first() != 0 && shared.last() != current.lastIndex) return null
    // Repeated copies of one recording must not satisfy the three-track threshold.
    val distinctRecordings = previous.filter { old -> shared.any { sameRecording(current[it], old) } }
        .distinctBy { it.title.normalized() to it.artists.map { artist -> artist.name.normalized() }.toSet() }
    if (distinctRecordings.size < 3) return null
    return shared.map { current[it].id }
}

fun detectAlbumDeluxe(current: AlbumPage, previous: AlbumPage): AlbumDeluxeBlock? {
    if (current.album.id == previous.album.id) return null
    val currentRelease = current.releaseDate ?: current.album.releaseDate
    val previousRelease = previous.releaseDate ?: previous.album.releaseDate
    val currentDate = albumReleaseDateParts(currentRelease, current.album.year) ?: return null
    val previousDate = albumReleaseDateParts(previousRelease, previous.album.year) ?: return null
    val previousIsNotEarlier = when {
        previousDate.year != currentDate.year -> previousDate.year > currentDate.year
        previousDate.month != currentDate.month -> previousDate.month > currentDate.month
        else -> previousDate.day >= currentDate.day
    }
    if (previousIsNotEarlier) return null
    // A year or month alone cannot establish which of two releases in that year came first.
    if (previousDate.year == currentDate.year && (currentRelease?.length != 10 || previousRelease?.length != 10)) {
        return null
    }
    val shared = sharedAlbumEdge(current.songs, previous.songs) ?: return null
    return AlbumDeluxeBlock(previous.album.id, previous.album.title, shared)
}
