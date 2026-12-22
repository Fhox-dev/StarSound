package com.metrolist.music.viewmodels

import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.entities.Artist
import com.metrolist.music.db.entities.Playlist
import com.metrolist.music.db.entities.Song
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow

internal data class LibraryLikes(val date: LocalDateTime?, val count: Int, val covers: List<String>)

internal data class LibraryTracks(val songs: List<Song>, val local: List<Song>) {
    val all = (songs + local).distinctBy { it.id }
}

internal data class LibraryOverview(
    val albums: List<Album>,
    val artists: List<Artist>,
    val playlists: List<Playlist>,
    val tracks: LibraryTracks,
    val likes: LibraryLikes,
)

/** Room is the disk cache. Keep its first complete read visible while imports write batches. */
internal fun <T> Flow<T>.holdDuringLibraryImport(importing: Flow<Boolean>): Flow<T> = flow {
    var presented = false
    this@holdDuringLibraryImport.combine(importing) { page, busy -> page to busy }
        .collect { (page, busy) ->
            if (!presented || !busy) {
                emit(page)
                presented = true
            }
        }
}
