/* SPDX-License-Identifier: GPL-3.0-or-later
 * Playback warmup and ready-only upgrades adapted from OpenTune PlayerViewModel (0eff07f).
 */
package com.metrolist.music.playback

import android.content.Context
import androidx.core.net.toUri
import androidx.media3.common.Timeline
import coil3.imageLoader
import coil3.request.SuccessResult
import com.metrolist.innertube.OfflineNetwork
import com.metrolist.music.constants.PlayerSharperCoversKey
import com.metrolist.music.data.remote.PlayerArtworkRepository
import com.metrolist.music.extensions.metadata
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.component.IridePlayerRowArtworkSize
import com.metrolist.music.ui.component.irideFolioPlayerArtworkRequest
import com.metrolist.music.ui.component.isDetailedPlayerArtwork
import com.metrolist.music.utils.dataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal class PlaybackArtwork(
    private val context: Context,
    private val repository: PlayerArtworkRepository,
    scope: CoroutineScope,
    currentTrack: StateFlow<MediaMetadata?>,
    windows: StateFlow<List<Timeline.Window>>,
    queueIndex: StateFlow<Int>,
    durations: StateFlow<Pair<String, Long>?>,
) {
    internal data class Ready(val source: String?, val url: String)

    private val warmed = MutableStateFlow<Map<String, Ready>>(emptyMap())
    private val upgraded = MutableStateFlow<Pair<String, Ready>?>(null)
    val covers = combine(warmed, upgraded) { nearby, current ->
        if (current == null) nearby else nearby + current
    }.stateIn(scope, SharingStarted.Eagerly, emptyMap())

    init {
        val sharper = context.dataStore.data.map { it[PlayerSharperCoversKey] ?: true }.distinctUntilChanged()
        val policy = combine(sharper, OfflineNetwork.enabled) { enabled, offline -> enabled to offline }
        val upcoming = combine(currentTrack, windows, queueIndex) { current, queue, index ->
            val start = index.takeIf { queue.getOrNull(it)?.mediaItem?.mediaId == current?.id }
            val next = if (start == null) emptyList() else
                queue.asSequence().drop(start + 1).take(2).mapNotNull { it.mediaItem.metadata }.toList()
            (listOfNotNull(current) + next).distinctBy { it.id }
        }.distinctUntilChanged()

        scope.launch {
            var previousPolicy: Pair<Boolean, Boolean>? = null
            combine(upcoming, policy) { tracks, settings -> tracks to settings }.collectLatest { (tracks, settings) ->
                val (enabled, offline) = settings
                val sources = tracks.associate { it.id to it.thumbnailUrl }
                warmed.update { entries ->
                    if (settings == previousPolicy) entries.filter { (id, ready) -> id in sources && sources[id] == ready.source }
                    else emptyMap()
                }
                previousPolicy = settings
                coroutineScope {
                    tracks.forEach { track ->
                        launch {
                            val source = track.thumbnailUrl
                            val cached = if (enabled) repository.cachedCover(track) else null
                            val candidates = listOfNotNull(cached, source).distinct()
                            val ready = candidates.firstOrNull { warm(it, requireDetail = !offline) }
                                ?: if (offline) null else sharperVideoFrame(source)
                            if (ready != null) warmed.update { it + (track.id to Ready(source, ready)) }
                        }
                    }
                }
            }
        }

        scope.launch {
            combine(currentTrack, policy) { track, settings -> track to settings }.collectLatest { (track, settings) ->
                val (enabled, offline) = settings
                upgraded.value = null
                if (track == null || !enabled || offline) return@collectLatest

                val cached = repository.cachedCover(track)
                if (cached != null && warm(cached, requireDetail = true)) {
                    upgraded.value = track.id to Ready(track.thumbnailUrl, cached)
                    return@collectLatest
                }

                val duration = withTimeoutOrNull(20_000) {
                    durations.first { it != null && it.first == track.id && it.second > 0 }?.second
                } ?: track.duration.coerceAtLeast(0) * 1_000L
                val resolved = repository.coverFor(track, duration) { warm(it, requireDetail = true) }
                if (resolved != null) upgraded.value = track.id to Ready(track.thumbnailUrl, resolved)
            }
        }
    }

    private suspend fun warm(url: String, requireDetail: Boolean): Boolean = coroutineScope {
        launch {
            withTimeoutOrNull(5_000) {
                context.imageLoader.execute(irideFolioPlayerArtworkRequest(context, url, IridePlayerRowArtworkSize))
            }
        }
        val result = withTimeoutOrNull(5_000) {
            context.imageLoader.execute(irideFolioPlayerArtworkRequest(context, url))
        } as? SuccessResult
        result != null && (!requireDetail || isDetailedPlayerArtwork(result.image))
    }

    private suspend fun sharperVideoFrame(source: String?): String? {
        val uri = source?.toUri() ?: return null
        if (uri.host !in VideoArtworkHosts) return null
        val parts = uri.pathSegments
        val videoId = parts.getOrNull(1)?.takeIf { it.matches(VideoId) } ?: return null
        if (parts.firstOrNull() !in setOf("vi", "vi_webp")) return null
        return listOf("maxresdefault", "sddefault").firstNotNullOfOrNull { size ->
            val url = "https://i.ytimg.com/vi/$videoId/$size.jpg"
            url.takeIf { it != source && warm(it, requireDetail = true) }
        }
    }

    private companion object {
        val VideoArtworkHosts = setOf("i.ytimg.com", "img.youtube.com")
        val VideoId = Regex("[A-Za-z0-9_-]{11}")
    }
}
