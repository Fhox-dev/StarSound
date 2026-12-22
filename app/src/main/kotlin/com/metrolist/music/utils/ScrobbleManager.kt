package com.metrolist.music.utils

import com.metrolist.lastfm.LastFM
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.models.ScrobbleTrack
import kotlinx.coroutines.CoroutineScope

/** Android metadata and Last.fm adapter for the shared scrobble timer. */
class ScrobbleManager(
    scope: CoroutineScope,
    minSongDuration: Int = 30,
    scrobbleDelayPercent: Float = 0.5f,
    scrobbleDelaySeconds: Int = 50,
) {
    private val coordinator = ScrobbleCoordinator(
        scope = scope,
        client = object : ScrobbleClient {
            override suspend fun scrobble(track: ScrobbleTrack, timestamp: Long) {
                LastFM.scrobble(
                    artist = track.artists.joinToString(),
                    track = track.title,
                    duration = track.durationSeconds,
                    timestamp = timestamp,
                    album = track.album,
                )
            }

            override suspend fun updateNowPlaying(track: ScrobbleTrack) {
                LastFM.updateNowPlaying(
                    artist = track.artists.joinToString(),
                    track = track.title,
                    album = track.album,
                    duration = track.durationSeconds,
                )
            }
        },
        minSongDuration = minSongDuration,
        scrobbleDelayPercent = scrobbleDelayPercent,
        scrobbleDelaySeconds = scrobbleDelaySeconds,
    )

    var minSongDuration: Int
        get() = coordinator.minSongDuration
        set(value) { coordinator.minSongDuration = value }

    var scrobbleDelayPercent: Float
        get() = coordinator.scrobbleDelayPercent
        set(value) { coordinator.scrobbleDelayPercent = value }

    var scrobbleDelaySeconds: Int
        get() = coordinator.scrobbleDelaySeconds
        set(value) { coordinator.scrobbleDelaySeconds = value }

    var useNowPlaying: Boolean
        get() = coordinator.useNowPlaying
        set(value) { coordinator.useNowPlaying = value }

    fun destroy() = coordinator.destroy()

    fun onSongStart(metadata: MediaMetadata?, duration: Long? = null) =
        coordinator.onSongStart(metadata?.toScrobbleTrack(), duration)

    fun onSongResume(metadata: MediaMetadata) = coordinator.onSongResume(metadata.toScrobbleTrack())

    fun onSongPause() = coordinator.onSongPause()

    fun onSongStop() = coordinator.onSongStop()

    fun onPlayerStateChanged(isPlaying: Boolean, metadata: MediaMetadata?, duration: Long? = null) =
        coordinator.onPlayerStateChanged(isPlaying, metadata?.toScrobbleTrack(), duration)

    private fun MediaMetadata.toScrobbleTrack() = ScrobbleTrack(
        artists = artists.map { it.name },
        title = title,
        durationSeconds = duration,
        album = album?.title,
    )
}
