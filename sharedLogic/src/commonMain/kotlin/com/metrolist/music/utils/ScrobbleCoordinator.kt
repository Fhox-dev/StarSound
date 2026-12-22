package com.metrolist.music.utils

import com.metrolist.music.models.ScrobbleTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.time.Clock

interface ScrobbleClient {
    suspend fun scrobble(track: ScrobbleTrack, timestamp: Long)
    suspend fun updateNowPlaying(track: ScrobbleTrack)
}

/** Shared pause/resume timing rules for Last.fm playback reports. */
class ScrobbleCoordinator(
    private val scope: CoroutineScope,
    private val client: ScrobbleClient,
    var minSongDuration: Int = 30,
    var scrobbleDelayPercent: Float = 0.5f,
    var scrobbleDelaySeconds: Int = 50,
) {
    private var scrobbleJob: Job? = null
    private var scrobbleRemainingMillis = 0L
    private var scrobbleTimerStartedAt = 0L
    private var songStartedAt = 0L
    private var songStarted = false
    var useNowPlaying = true

    fun destroy() {
        scrobbleJob?.cancel()
        scrobbleRemainingMillis = 0L
        scrobbleTimerStartedAt = 0L
        songStartedAt = 0L
        songStarted = false
    }

    fun onSongStart(track: ScrobbleTrack?, duration: Long? = null) {
        if (track == null) return
        songStartedAt = Clock.System.now().epochSeconds
        songStarted = true
        startScrobbleTimer(track, duration)
        if (useNowPlaying) updateNowPlaying(track)
    }

    fun onSongResume(track: ScrobbleTrack) {
        resumeScrobbleTimer(track)
    }

    fun onSongPause() {
        pauseScrobbleTimer()
    }

    fun onSongStop() {
        stopScrobbleTimer()
        songStarted = false
    }

    private fun startScrobbleTimer(track: ScrobbleTrack, duration: Long? = null) {
        scrobbleJob?.cancel()
        val durationSeconds = duration?.toInt()?.div(1000) ?: track.durationSeconds
        if (durationSeconds <= minSongDuration) return

        val threshold = durationSeconds * 1000L * scrobbleDelayPercent
        scrobbleRemainingMillis = min(threshold.toLong(), scrobbleDelaySeconds * 1000L)
        if (scrobbleRemainingMillis <= 0) {
            scrobbleTrack(track)
            return
        }
        scrobbleTimerStartedAt = Clock.System.now().toEpochMilliseconds()
        scrobbleJob = scope.launch {
            delay(scrobbleRemainingMillis)
            scrobbleTrack(track)
            scrobbleJob = null
        }
    }

    private fun pauseScrobbleTimer() {
        scrobbleJob?.cancel()
        if (scrobbleTimerStartedAt != 0L) {
            val elapsed = Clock.System.now().toEpochMilliseconds() - scrobbleTimerStartedAt
            scrobbleRemainingMillis = (scrobbleRemainingMillis - elapsed).coerceAtLeast(0L)
            scrobbleTimerStartedAt = 0L
        }
    }

    private fun resumeScrobbleTimer(track: ScrobbleTrack) {
        if (scrobbleRemainingMillis <= 0) return
        scrobbleJob?.cancel()
        scrobbleTimerStartedAt = Clock.System.now().toEpochMilliseconds()
        scrobbleJob = scope.launch {
            delay(scrobbleRemainingMillis)
            scrobbleTrack(track)
            scrobbleJob = null
        }
    }

    private fun stopScrobbleTimer() {
        scrobbleJob?.cancel()
        scrobbleJob = null
        scrobbleRemainingMillis = 0L
    }

    private fun scrobbleTrack(track: ScrobbleTrack) {
        scope.launch { client.scrobble(track, songStartedAt) }
    }

    private fun updateNowPlaying(track: ScrobbleTrack) {
        scope.launch { client.updateNowPlaying(track) }
    }

    fun onPlayerStateChanged(isPlaying: Boolean, track: ScrobbleTrack?, duration: Long? = null) {
        if (track == null) return
        if (isPlaying) {
            if (!songStarted) onSongStart(track, duration) else onSongResume(track)
        } else {
            onSongPause()
        }
    }
}
