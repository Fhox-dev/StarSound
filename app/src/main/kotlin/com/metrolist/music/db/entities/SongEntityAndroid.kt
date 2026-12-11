package com.metrolist.music.db.entities

import com.metrolist.innertube.YouTube
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber

/** Isolated Android scope for immediate YouTube state synchronization. */
internal val EntitySyncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

fun SongEntity.toggleLike(): SongEntity = toggleLike(syncToYouTube = true)

fun SongEntity.toggleLike(syncToYouTube: Boolean): SongEntity =
    withLikeStatus(!liked).also {
        if (syncToYouTube && !isLocal) {
            EntitySyncScope.launch {
                runCatching { YouTube.likeVideo(id, !liked).getOrThrow() }
                    .onFailure { error -> Timber.e(error, "Failed to sync song like: %s", id) }
            }
        }
    }

fun SongEntity.toggleLibrary(syncToYouTube: Boolean = true): SongEntity =
    localToggleLibrary().also {
        if (syncToYouTube && !isLocal) {
            EntitySyncScope.launch {
                runCatching { YouTube.toggleSongLibrary(id, inLibrary == null).getOrThrow() }
                    .onFailure { error -> Timber.e(error, "Failed to sync song library state: %s", id) }
            }
        }
    }
