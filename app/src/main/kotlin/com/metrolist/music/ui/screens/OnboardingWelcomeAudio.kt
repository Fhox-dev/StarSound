@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.metrolist.music.ui.screens

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.DefaultAudioTrackBufferSizeProvider
import com.metrolist.music.R
import com.metrolist.music.playback.PlaybackEditionDissolveMillis
import com.metrolist.music.playback.PreparedPreviewAudio
import com.metrolist.music.playback.audio.OnboardingDissolveAudioProcessor
import com.metrolist.music.playback.playbackFadeInGain
import com.metrolist.music.playback.runPlaybackDissolve
import com.metrolist.music.playback.runPlaybackGainDissolve
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

internal const val WelcomeTrackId = "2ru92T7Y5z0"
internal const val WelcomeExcerptStartMillis = 44_000L
internal const val WelcomeExcerptLengthMillis = 8_000L
private const val WelcomeContinuationId = "onboarding-blinding-lights-continuation"
private const val WelcomeVolume = 0.82f
private const val WelcomeExitFadeMillis = 6_000L
private const val WelcomeHandoffStartMillis = 6_650L
private const val WelcomeHandoffDeadlineMillis = WelcomeExcerptLengthMillis - PlaybackEditionDissolveMillis - 100L

private val WelcomeAudioAttributes = AudioAttributes.Builder()
    .setUsage(C.USAGE_MEDIA)
    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
    .build()

internal fun Context.hasWelcomeNetwork(): Boolean {
    val connectivity = getSystemService(ConnectivityManager::class.java) ?: return false
    val network = connectivity.activeNetwork ?: return false
    return connectivity.getNetworkCapabilities(network)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}

@Composable
internal fun rememberOnboardingWelcomeAudio(welcome: Boolean): WelcomePlayback? {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val onWelcome by rememberUpdatedState(welcome)
    var playback by remember { mutableStateOf<WelcomePlayback?>(null) }
    var hasStarted by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(context, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                snapshotFlow { onWelcome }.collectLatest { visible ->
                    val session = playback
                    if (visible) {
                        if (session == null && !hasStarted) {
                            playback = WelcomePlayback(context, this)
                            hasStarted = true
                        } else if (session != null && session.volume < WelcomeVolume) {
                            session.fadeVolume(WelcomeVolume, 550L)
                        }
                    } else if (session != null) {
                        val current = session.player
                        if (current.playWhenReady && current.playbackState != Player.STATE_ENDED &&
                            current.playerError == null && session.volume > 0f
                        ) {
                            session.fadeVolume(0f, WelcomeExitFadeMillis)
                        }
                        playback = null
                        session.release()
                    }
                }
            } finally {
                playback?.release()
                playback = null
            }
        }
    }
    return playback
}

internal class WelcomePlayback(private val context: Context, scope: CoroutineScope) {
    val excerptItem = MediaItem.fromUri("android.resource://${context.packageName}/${R.raw.onboarding_blinding_lights}")
    private val excerpt = createPlayer(local = true).apply {
        volume = WelcomeVolume
        setMediaItem(excerptItem)
        prepare()
        play()
    }
    var player by mutableStateOf(excerpt)
        private set
    var volume = WelcomeVolume
        private set
    private var incoming: ExoPlayer? = null
    private var incomingMix = 0f
    private var excerptReleased = false
    private var released = false
    private var timelineCorrectionMillis = 0L
    private var correctionStartedMillis = 0L
    private val handoffJob: Job = scope.launch { prepareContinuation() }

    val positionMillis: Long
        get() {
            if (player.currentMediaItem?.mediaId != WelcomeContinuationId) return player.currentPosition
            val correctionRemaining = (1f - (SystemClock.elapsedRealtime() - correctionStartedMillis) /
                PlaybackEditionDissolveMillis.toFloat()).coerceIn(0f, 1f)
            return (player.currentPosition - WelcomeExcerptStartMillis +
                (timelineCorrectionMillis * correctionRemaining).toLong()).coerceAtLeast(0L)
        }

    fun replay() {
        timelineCorrectionMillis = 0L
        val online = player.getMediaItemAt(0).mediaId == WelcomeContinuationId
        player.seekTo(0, if (online) WelcomeExcerptStartMillis else 0L)
    }

    suspend fun fadeVolume(target: Float, durationMillis: Long) {
        val start = volume
        runPlaybackDissolve(durationMillis, isPlaying = { true }) { progress ->
            val phase = if (target > start) playbackFadeInGain(progress) else progress
            volume = start + (target - start) * phase
            applyVolume()
        }
    }

    private fun applyVolume() {
        if (!excerptReleased) excerpt.volume = volume * (1f - incomingMix)
        incoming?.volume = volume * incomingMix
    }

    private suspend fun prepareContinuation() {
        if (!context.hasWelcomeNetwork()) return
        val uri = withTimeoutOrNull(WelcomeExcerptLengthMillis) {
            PreparedPreviewAudio(context).resolveStreamUrl(WelcomeTrackId)
        } ?: return
        if (!canHandoff()) return

        val next = createPlayer(local = false).apply {
            volume = 0f
            setMediaItem(
                MediaItem.Builder().setUri(uri).setMediaId(WelcomeContinuationId).build(),
                WelcomeExcerptStartMillis + WelcomeHandoffStartMillis,
            )
            prepare()
        }
        incoming = next
        val followExcerpt = object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                next.playWhenReady = playWhenReady
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK) handoffJob.cancel()
            }
        }
        var committed = false
        try {
            val started = withTimeoutOrNull(10_000L) {
                if (!awaitHandoff(next) {
                    excerpt.isPlaying && excerpt.currentPosition >= WelcomeHandoffStartMillis &&
                        next.playbackState == Player.STATE_READY
                }) return@withTimeoutOrNull false

                val alignedPosition = WelcomeExcerptStartMillis + excerpt.currentPosition
                if (abs(next.currentPosition - alignedPosition) > 20L) next.seekTo(alignedPosition)
                if (!awaitHandoff(next) { excerpt.isPlaying && next.playbackState == Player.STATE_READY }) {
                    return@withTimeoutOrNull false
                }
                next.play()
                if (!awaitHandoff(next) { excerpt.isPlaying && next.isPlaying }) return@withTimeoutOrNull false
                val currentPosition = WelcomeExcerptStartMillis + excerpt.currentPosition
                if (abs(next.currentPosition - currentPosition) <= 45L) return@withTimeoutOrNull true
                next.seekTo(currentPosition)
                awaitHandoff(next) { excerpt.isPlaying && next.isPlaying }
            } ?: false
            if (!started) return

            excerpt.pauseAtEndOfMediaItems = true
            excerpt.addListener(followExcerpt)
            val dissolved = withTimeoutOrNull(1_500L) {
                runPlaybackGainDissolve(PlaybackEditionDissolveMillis, isPlaying = { next.isPlaying }) { _, gain ->
                    incomingMix = gain
                    applyVolume()
                }
                true
            } ?: false
            if (!dissolved || next.playerError != null) return

            if (excerpt.mediaItemCount > 1) {
                next.addMediaItems((1 until excerpt.mediaItemCount).map(excerpt::getMediaItemAt))
            }
            timelineCorrectionMillis = excerpt.currentPosition - (next.currentPosition - WelcomeExcerptStartMillis)
            correctionStartedMillis = SystemClock.elapsedRealtime()
            excerpt.removeListener(followExcerpt)
            releaseExcerpt()
            next.setAudioAttributes(WelcomeAudioAttributes, true)
            player = next
            committed = true
        } finally {
            if (!committed && !released) {
                excerpt.removeListener(followExcerpt)
                excerpt.pauseAtEndOfMediaItems = false
                incoming = null
                next.release()
                incomingMix = 0f
                applyVolume()
            }
        }
    }

    private suspend fun awaitHandoff(next: ExoPlayer, ready: () -> Boolean): Boolean {
        while (canHandoff() && next.playerError == null && next.playbackState != Player.STATE_ENDED) {
            if (ready()) return true
            delay(16L)
        }
        return false
    }

    private fun canHandoff() = !released && excerpt.playerError == null &&
        excerpt.playbackState != Player.STATE_ENDED && excerpt.currentMediaItemIndex == 0 &&
        excerpt.currentPosition < WelcomeHandoffDeadlineMillis

    private fun releaseExcerpt() {
        if (excerptReleased) return
        excerptReleased = true
        excerpt.release()
    }

    fun release() {
        if (released) return
        released = true
        handoffJob.cancel()
        incoming?.release()
        incoming = null
        releaseExcerpt()
    }

    private fun createPlayer(local: Boolean): ExoPlayer {
        val renderers = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ) = DefaultAudioSink.Builder(context).apply {
                if (local) setAudioProcessors(arrayOf(OnboardingDissolveAudioProcessor(WelcomeExcerptLengthMillis)))
                setAudioTrackBufferSizeProvider(
                    DefaultAudioTrackBufferSizeProvider.Builder()
                        .setMinPcmBufferDurationUs(60_000)
                        .setMaxPcmBufferDurationUs(180_000)
                        .build(),
                )
            }.build()
        }
        return ExoPlayer.Builder(context, renderers)
            .setLoadControl(DefaultLoadControl.Builder().setBufferDurationsMs(500, 4_000, 0, 0).build())
            .build().apply {
                setAudioAttributes(WelcomeAudioAttributes, local)
                setHandleAudioBecomingNoisy(true)
            }
    }
}
