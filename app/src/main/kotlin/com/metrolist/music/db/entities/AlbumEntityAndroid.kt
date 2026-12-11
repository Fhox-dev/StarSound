package com.metrolist.music.db.entities

import com.metrolist.innertube.YouTube
import kotlinx.coroutines.launch
import timber.log.Timber

/** Android adapter keeps remote album likes wired to the YouTube Music API. */
fun AlbumEntity.toggleLike(): AlbumEntity = localToggleLike().also {
    playlistId?.let { id ->
        EntitySyncScope.launch {
            runCatching { YouTube.likePlaylist(id, bookmarkedAt == null).getOrThrow() }
                .onFailure { error -> Timber.e(error, "Failed to sync album like: %s", id) }
        }
    }
}
