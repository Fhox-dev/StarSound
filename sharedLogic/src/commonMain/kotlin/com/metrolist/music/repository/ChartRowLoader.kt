package com.metrolist.music.repository

import com.metrolist.music.data.remote.ChartTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Called on the screen's main dispatcher. A recycled row can rejoin its original lookup. */
class ChartRowLoader(
    private val scope: CoroutineScope,
    private val resolve: suspend (ChartTrack, Boolean) -> Boolean,
) {
    private val pending = mutableMapOf<String, Deferred<Boolean>>()

    suspend fun preload(tracks: List<ChartTrack>) = coroutineScope {
        val queue = tracks.iterator()
        repeat(minOf(8, tracks.size)) {
            launch {
                while (queue.hasNext()) request(queue.next(), retry = false).await()
            }
        }
    }

    fun request(track: ChartTrack, retry: Boolean = true): Deferred<Boolean> {
        val id = track.spotifyId
        pending[id]?.let { return it }
        val task = scope.async(start = CoroutineStart.LAZY) {
            try {
                resolve(track, retry)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // The repository exposes FAILED. Keep the rest of the visible rows running.
                false
            } finally {
                pending.remove(id)
            }
        }
        pending[id] = task
        task.start()
        return task
    }

    /** Only the current request survives scrolling. Retry timers belong to the visible row. */
    suspend fun whileVisible(track: ChartTrack, online: Boolean) {
        delay(100)
        // The repository can still return a saved match offline. Only retry with a connection.
        if (request(track, retry = online).await() || !online) return
        var pause = 750L
        while (true) {
            delay(pause)
            if (request(track).await()) return
            pause = (pause * 2).coerceAtMost(60_000L)
        }
    }
}
