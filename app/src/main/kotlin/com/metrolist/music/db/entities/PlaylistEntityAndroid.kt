package com.metrolist.music.db.entities

import com.metrolist.innertube.YouTube
import kotlinx.coroutines.launch
import timber.log.Timber

/** Android adapter keeps remote playlist likes wired to the YouTube Music API. */
fun PlaylistEntity.toggleLike(): PlaylistEntity = localToggleLike().also {
    browseId?.takeUnless { isLocal }?.let { id ->
        EntitySyncScope.launch {
            runCatching { YouTube.likePlaylist(id, bookmarkedAt == null).getOrThrow() }
                .onFailure { error -> Timber.e(error, "Failed to sync playlist like: %s", id) }
        }
    }
}
