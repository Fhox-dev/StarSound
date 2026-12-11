package com.metrolist.music.db.entities

import com.metrolist.innertube.YouTube
import kotlinx.coroutines.launch
import timber.log.Timber

/** Android adapter keeps remote artist subscriptions wired to the YouTube Music API. */
fun ArtistEntity.toggleLike(): ArtistEntity = localToggleLike().also {
    if (!isLocal && !isPrivatelyOwnedArtist) {
        EntitySyncScope.launch {
            runCatching {
                val targetChannelId = channelId ?: YouTube.getChannelId(id)
                if (targetChannelId.isNotEmpty()) {
                    YouTube.subscribeChannel(targetChannelId, bookmarkedAt == null).getOrThrow()
                }
            }.onFailure { error -> Timber.e(error, "Failed to sync artist subscription: %s", id) }
        }
    }
}
