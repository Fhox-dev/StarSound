/**
 * SPDX-License-Identifier: GPL-3.0-only
 * Loop and first-frame handoff adapted from SimpMusic/core MediaPlayerView.kt,
 * revision 2894e549763b8a68225b4456d3290f3227bdbb01 (SimpMusic contributors).
 * https://github.com/maxrave-dev/core/tree/2894e549763b8a68225b4456d3290f3227bdbb01/media/media3-ui
 * Iride uses a lifecycle-aware, silent TextureView so Folio's fades and blur apply to video.
 */
package com.metrolist.music.ui.component

import android.content.Context
import android.graphics.Matrix
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import android.view.TextureView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.common.VideoSize
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.common.C
import java.util.concurrent.atomic.AtomicBoolean
import timber.log.Timber

@OptIn(UnstableApi::class)
@Composable
internal fun AppleMusicMotionArtworkPlayer(
    url: String,
    modifier: Modifier = Modifier,
    onFirstFrame: () -> Unit = {},
    onError: () -> Unit = {},
    active: Boolean = true,
    minimumVideoSide: Int = 0,
    fitArtwork: Boolean = false,
) {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val latestOnFirstFrame = rememberUpdatedState(onFirstFrame)
    val latestOnError = rememberUpdatedState(onError)
    val latestActive = rememberUpdatedState(active)
    val player = remember(context, url, lifecycle, minimumVideoSide) {
        try {
            ExoPlayer.Builder(context, DefaultRenderersFactory(context).setEnableDecoderFallback(true))
                .setLoadControl(DefaultLoadControl.Builder()
                    .setBufferDurationsMs(500, 2_500, 250, 500)
                    .setTargetBufferBytes(4 * 1024 * 1024)
                    .build())
                .build()
        } catch (error: RuntimeException) {
            Timber.w(error, "Unable to create artist motion player")
            null
        } catch (error: LinkageError) {
            Timber.w(error, "Artist motion renderer unavailable")
            null
        }
    }
    if (player == null) {
        LaunchedEffect(url) { latestOnError.value() }
        return
    }
    val released = remember(player) { AtomicBoolean(false) }
    var videoAspectRatio by remember(player) { mutableFloatStateOf(1f) }
    DisposableEffect(player, lifecycle) {
        fun updatePlayback() {
            if (!released.get()) {
                try {
                    player.playWhenReady = latestActive.value && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
                } catch (error: RuntimeException) {
                    Timber.d(error, "Unable to update artist motion playback")
                    latestOnError.value()
                }
            }
        }
        var firstFrameRendered = false
        var meetsMinimumSize = minimumVideoSide == 0
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                firstFrameRendered = true
                if (!released.get() && meetsMinimumSize) latestOnFirstFrame.value()
            }
            override fun onPlayerError(error: PlaybackException) {
                Timber.d(error, "Artist motion playback failed")
                if (!released.get()) latestOnError.value()
            }
            override fun onTracksChanged(tracks: Tracks) {
                if (!released.get() && minimumVideoSide > 0 && !tracks.isEmpty && !tracks.isTypeSelected(C.TRACK_TYPE_VIDEO)) {
                    latestOnError.value()
                }
            }
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (!released.get() && videoSize.width > 0 && videoSize.height > 0) {
                    if (minOf(videoSize.width, videoSize.height) < minimumVideoSide) {
                        latestOnError.value()
                        return
                    }
                    if (!meetsMinimumSize) {
                        meetsMinimumSize = true
                        if (firstFrameRendered) latestOnFirstFrame.value()
                    }
                    val ratio = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                    if (ratio.isFinite() && ratio > 0f) videoAspectRatio = ratio
                }
            }
        }
        val observer = LifecycleEventObserver { _, _ -> updatePlayback() }
        player.addListener(listener)
        lifecycle.addObserver(observer)
        try {
            player.volume = 0f
            player.repeatMode = Player.REPEAT_MODE_ONE
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .setMaxVideoSize(1280, 1280)
                .apply {
                    if (minimumVideoSide > 0) {
                        setMinVideoSize(minimumVideoSide, minimumVideoSide)
                    }
                }
                .setPreferredVideoMimeType(MimeTypes.VIDEO_H264)
                .build()
            player.setMediaItem(MediaItem.Builder().setUri(url).setMimeType(MimeTypes.APPLICATION_M3U8).build())
            updatePlayback()
            player.prepare()
        } catch (error: RuntimeException) {
            Timber.w(error, "Unable to prepare artist motion playback")
            latestOnError.value()
        }
        onDispose {
            lifecycle.removeObserver(observer)
            if (released.compareAndSet(false, true)) {
                player.removeListener(listener)
                try {
                    player.clearVideoSurface()
                } catch (error: RuntimeException) {
                    Timber.d(error, "Unable to detach artist motion surface")
                } finally {
                    try {
                        player.release()
                    } catch (error: RuntimeException) {
                        Timber.d(error, "Unable to release artist motion player")
                    }
                }
            }
        }
    }
    LaunchedEffect(player, lifecycle, active) {
        if (!released.get()) {
            try {
                player.playWhenReady = active && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            } catch (error: RuntimeException) {
                Timber.d(error, "Unable to change artist motion playback")
                latestOnError.value()
            }
        }
    }
    key(player) {
        AndroidView(
            factory = { viewContext ->
                ArtistMotionTextureView(viewContext).also { view ->
                    if (!released.get()) {
                        try {
                            player.setVideoTextureView(view)
                        } catch (error: RuntimeException) {
                            Timber.d(error, "Unable to attach artist motion surface")
                            latestOnError.value()
                        }
                    }
                }
            },
            update = { it.updateArtworkLayout(videoAspectRatio, fitArtwork) },
            onRelease = {
                if (!released.get()) {
                    try {
                        player.clearVideoTextureView(it)
                    } catch (error: RuntimeException) {
                        Timber.d(error, "Unable to clear artist motion texture")
                    }
                }
            },
            modifier = modifier,
        )
    }
}

private class ArtistMotionTextureView(context: Context) : TextureView(context) {
    private var videoAspectRatio = 1f
    private var fitArtwork = false

    init {
        isOpaque = false
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        updateTransform()
    }

    fun updateArtworkLayout(aspectRatio: Float, fitArtwork: Boolean) {
        if (videoAspectRatio == aspectRatio && this.fitArtwork == fitArtwork) return
        videoAspectRatio = aspectRatio
        this.fitArtwork = fitArtwork
        updateTransform()
    }

    private fun updateTransform() {
        if (width <= 0 || height <= 0 || !videoAspectRatio.isFinite() || videoAspectRatio <= 0f) return
        val relativeAspect = videoAspectRatio / (width.toFloat() / height)
        setTransform(Matrix().apply {
            if (fitArtwork) {
                setScale(minOf(relativeAspect, 1f), minOf(1f / relativeAspect, 1f), width / 2f, 0f)
            } else {
                setScale(maxOf(relativeAspect, 1f), maxOf(1f / relativeAspect, 1f), width / 2f, height / 2f)
            }
        })
    }
}
