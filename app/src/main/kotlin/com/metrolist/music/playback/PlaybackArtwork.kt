/* SPDX-License-Identifier: GPL-3.0-or-later
 * Playback warmup and ready-only upgrades adapted from OpenTune PlayerViewModel (0eff07f).
 */
package com.metrolist.music.playback

import android.content.Context
import androidx.core.net.toUri
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import coil3.Image
import coil3.imageLoader
import coil3.request.SuccessResult
import com.metrolist.innertube.OfflineNetwork
import com.metrolist.music.utils.PerformanceModes
import com.metrolist.music.data.remote.PlayerArtworkRepository
import com.metrolist.music.extensions.metadata
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.component.IridePlayerArtworkSize
import com.metrolist.music.ui.component.IridePlayerPreviewArtworkSize
import com.metrolist.music.ui.component.IridePlayerRowArtworkSize
import com.metrolist.music.ui.component.starSoundFolioPlayerArtworkRequest
import com.metrolist.music.ui.component.isDetailedPlayerArtwork
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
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
    repeatMode: StateFlow<Int>,
    durations: StateFlow<Pair<String, Long>?>,
) {
    internal data class Ready(
        val source: String?,
        val url: String,
        val image: Image,
        val size: Int,
        val offline: Boolean,
    )

    private val warmed = MutableStateFlow<Map<String, Ready>>(emptyMap())
    private val upgraded = MutableStateFlow<Pair<String, Ready>?>(null)
    val covers = combine(warmed, upgraded) { nearby, current ->
        if (current == null) nearby else nearby + current
    }.stateIn(scope, SharingStarted.Eagerly, emptyMap())

    init {
        val sharper = PerformanceModes.state.map { !it.smallerPlayerCover }.distinctUntilChanged()
        val policy = combine(sharper, OfflineNetwork.enabled) { enabled, offline -> enabled to offline }
        val limitImages = PerformanceModes.state.map { it.limitImages }.distinctUntilChanged()
        val nearbyTracks = combine(currentTrack, windows, queueIndex, repeatMode, limitImages) { current, queue, index, repeat, limit ->
            if (limit) return@combine listOfNotNull(current)
            if (current == null) return@combine emptyList()
            val currentIndex = if (queue.getOrNull(index)?.mediaItem?.mediaId == current.id) index
            else queue.indexOfFirst { it.mediaItem.mediaId == current.id }
            val neighbors = if (currentIndex >= 0 && queue.size > 1) {
                val previous = if (currentIndex == 0 && repeat == Player.REPEAT_MODE_ALL) queue.lastIndex
                else currentIndex - 1
                val next = if (currentIndex == queue.lastIndex && repeat == Player.REPEAT_MODE_ALL) 0
                else currentIndex + 1
                listOfNotNull(
                    queue.getOrNull(previous)?.mediaItem?.metadata,
                    queue.getOrNull(next)?.mediaItem?.metadata,
                )
            } else emptyList()
            (listOf(current) + neighbors).distinctBy { it.id }
        }.distinctUntilChanged()

        scope.launch {
            var previousPolicy: Pair<Boolean, Boolean>? = null
            val loads = mutableMapOf<String, Pair<String?, Job>>()
            combine(nearbyTracks, policy) { tracks, settings -> tracks to settings }.collect { (tracks, settings) ->
                val (enabled, offline) = settings
                val sources = tracks.associate { it.id to it.thumbnailUrl }
                // A neighboring track can become current while its cover is still decoding.
                loads.entries.removeAll { (id, load) ->
                    val remove = settings != previousPolicy || id !in sources || sources[id] != load.first
                    if (remove) load.second.cancel()
                    remove
                }
                warmed.update { entries ->
                    if (settings == previousPolicy) entries.filter { (id, ready) -> id in sources && sources[id] == ready.source }
                    else emptyMap()
                }
                previousPolicy = settings
                for (track in tracks) {
                    if (track.id in warmed.value || loads[track.id]?.second?.isActive == true) continue
                    val size = if (enabled) IridePlayerArtworkSize else IridePlayerPreviewArtworkSize
                    loads[track.id] = track.thumbnailUrl to launch {
                        val ready = prepareCover(track, size, offline, searchCatalogue = track.id != currentTrack.value?.id)
                            ?: return@launch
                        ensureActive()
                        warmed.update { it + (track.id to ready) }
                        warmRow(ready.url)
                    }
                }
            }
        }

        scope.launch {
            combine(currentTrack, policy) { track, settings -> track to settings }.collectLatest { (track, settings) ->
                val (enabled, offline) = settings
                upgraded.value = null
                if (track == null || !enabled || offline) return@collectLatest

                delay(ArtworkWarmupDelayMillis)
                val cached = repository.cachedCover(track)
                if (cached != null) {
                    val image = loadCover(cached, requireDetail = true)
                    if (image != null) {
                        upgraded.value = track.id to Ready(track.thumbnailUrl, cached, image, IridePlayerArtworkSize, false)
                        warmRow(cached)
                        return@collectLatest
                    }
                }

                val duration = durations.value?.takeIf { it.first == track.id && it.second > 0 }?.second
                    ?: track.duration.takeIf { it > 0 }?.times(1_000L)
                    ?: withTimeoutOrNull(20_000) {
                        durations.first { it != null && it.first == track.id && it.second > 0 }?.second
                    } ?: 0L
                val resolved = catalogueCover(track, duration)
                if (resolved != null) {
                    upgraded.value = track.id to resolved
                    warmRow(resolved.url)
                }
            }
        }
    }

    private suspend fun prepareCover(track: MediaMetadata, size: Int, offline: Boolean, searchCatalogue: Boolean): Ready? {
        val source = track.thumbnailUrl
        val highResolution = size == IridePlayerArtworkSize
        val cached = if (highResolution) repository.cachedCover(track) else null
        val requireDetail = highResolution && !offline
        for (url in listOfNotNull(cached, source).distinct()) {
            val image = loadCover(url, requireDetail, size) ?: continue
            return Ready(source, url, image, size, offline)
        }
        if (!requireDetail) return null
        for (url in sharperVideoFrames(source)) {
            val image = loadCover(url, requireDetail = true) ?: continue
            return Ready(source, url, image, size, offline)
        }
        return if (searchCatalogue) catalogueCover(track, track.duration.coerceAtLeast(0) * 1_000L) else null
    }

    private suspend fun catalogueCover(track: MediaMetadata, duration: Long): Ready? {
        var image: Image? = null
        val url = repository.coverFor(track, duration) {
            image = loadCover(it, requireDetail = true)
            image != null
        } ?: return null
        return image?.let { Ready(track.thumbnailUrl, url, it, IridePlayerArtworkSize, false) }
    }

    private suspend fun loadCover(
        url: String,
        requireDetail: Boolean,
        artworkSize: Int = IridePlayerArtworkSize,
    ): Image? {
        val result = withTimeoutOrNull(5_000) {
            context.imageLoader.execute(starSoundFolioPlayerArtworkRequest(context, url, artworkSize))
        } as? SuccessResult
        return result?.image?.takeIf { !requireDetail || isDetailedPlayerArtwork(it) }
    }

    private suspend fun warmRow(url: String) {
        loadCover(url, requireDetail = false, artworkSize = IridePlayerRowArtworkSize)
    }

    private fun sharperVideoFrames(source: String?): List<String> {
        val uri = source?.toUri() ?: return emptyList()
        if (uri.host !in VideoArtworkHosts) return emptyList()
        val parts = uri.pathSegments
        val videoId = parts.getOrNull(1)?.takeIf { it.matches(VideoId) } ?: return emptyList()
        if (parts.firstOrNull() !in setOf("vi", "vi_webp")) return emptyList()
        return listOf("maxresdefault", "sddefault").map { "https://i.ytimg.com/vi/$videoId/$it.jpg" }
            .filter { it != source }
    }

    private companion object {
        const val ArtworkWarmupDelayMillis = 320L
        val VideoArtworkHosts = setOf("i.ytimg.com", "img.youtube.com")
        val VideoId = Regex("[A-Za-z0-9_-]{11}")
    }
}
