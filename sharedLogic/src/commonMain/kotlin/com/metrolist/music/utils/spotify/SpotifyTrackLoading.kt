package com.metrolist.music.utils.spotify

import com.metrolist.innertube.models.SongItem
import com.metrolist.music.utils.spotify.account.SpotifyFavoriteTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit

/** Recycled rows, playlist imports and the background sync can all request the same URI. */
class SpotifyTrackRequests(
    private val scope: CoroutineScope,
    private val search: suspend (SpotifyFavoriteTrack, Boolean) -> SongItem?,
) {
    private val lock = Mutex()
    // The shared request can outlive a scrolled-away row. Bound those requests too.
    private val slots = Semaphore(12)
    private val pending = mutableMapOf<String, Deferred<SongItem?>>()
    private val recent = linkedMapOf<String, SongItem>()

    suspend fun find(track: SpotifyFavoriteTrack, titleFirst: Boolean): SongItem? {
        val task = lock.withLock {
            recent[track.uri]?.let { return it }
            pending.getOrPut(track.uri) {
                scope.async {
                    try {
                        slots.withPermit { search(track, titleFirst) }?.also { song ->
                            lock.withLock {
                                recent[track.uri] = song
                                if (recent.size > 128) recent.remove(recent.keys.first())
                            }
                        }
                    } finally {
                        lock.withLock { pending.remove(track.uri) }
                    }
                }
            }
        }
        return task.await()
    }
}

/** A slow search occupies only its own slot. Results arrive in completion order. */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T, R> Flow<T>.mapSpotifyTracks(concurrency: Int, resolve: suspend (T) -> R): Flow<R> =
    flatMapMerge(concurrency) { track -> flow { emit(resolve(track)) } }

/** Amortize Room and DataStore writes without waiting for the slowest song on a page. */
suspend fun <T : Any> Flow<T>.collectReadyTracks(save: suspend (List<T>) -> Unit) = coroutineScope {
    val ready = produceIn(this)
    for (first in ready) {
        val batch = mutableListOf(first)
        delay(100)
        while (batch.size < 16) batch += ready.tryReceive().getOrNull() ?: break
        save(batch)
    }
}
