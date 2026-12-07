/* SPDX-License-Identifier: GPL-3.0-or-later
 * Cover drift adapted from OpenTune contributors (0eff07f, ui/components/Motion.kt).
 * Carousel masking and relative translation adapted from Melo Project (C) 2026.
 * https://github.com/aarush-io/melo/blob/1fb4298/app/src/main/java/in/melo/presentation/components/RoundedParallaxCarousell.kt
 */
package com.metrolist.music.ui.player

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.media3.common.Timeline
import coil3.compose.AsyncImage
import coil3.imageLoader
import com.metrolist.innertube.OfflineNetwork
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.IrideSoftBorderWidth
import com.metrolist.music.constants.PlayerAnimatedCoversKey
import com.metrolist.music.constants.PlayerMovingArtworkKey
import com.metrolist.music.constants.PlayerSharperCoversKey
import com.metrolist.music.constants.SwipeThumbnailKey
import com.metrolist.music.extensions.metadata
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.playback.PlayerConnection
import com.metrolist.music.ui.component.AppleMusicMotionArtworkPlayer
import com.metrolist.music.ui.component.BottomSheetState
import com.metrolist.music.ui.component.LocalPlayerSheetGestureLock
import com.metrolist.music.ui.component.irideFolioCombinedClickable
import com.metrolist.music.ui.component.irideFolioPlayerArtworkRequest
import com.metrolist.music.ui.component.isDetailedPlayerArtwork
import com.metrolist.music.ui.component.rememberLightweightFolioMode
import com.metrolist.music.ui.theme.strokeItemSoft
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.irideArtworkOverlayBorder
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.sin

@Composable
internal fun IridePlayerCovers(
    metadata: MediaMetadata,
    currentArtwork: String?,
    duration: Long,
    shape: Shape,
    playing: Boolean,
    allowMotion: Boolean,
    allowSwipe: Boolean,
    allowDrift: Boolean = true,
    playerBottomSheetState: BottomSheetState? = null,
    onDismiss: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Crop,
    onArtworkReady: (() -> Unit)? = null,
    backgroundPager: Mp3BackgroundPager? = null,
    animateTrackChanges: Boolean = allowMotion,
    parallaxEnabled: Boolean = animateTrackChanges,
) {
    val connection = LocalPlayerConnection.current
    // Measure and render the same queue, even when playback publishes a new one
    // before Compose has recomposed the pager's keys and item content.
    val windows = connection?.queueWindows?.collectAsState()?.value.orEmpty()
    val queueIndex = connection?.currentWindowIndex?.collectAsState()?.value ?: -1
    val prepared = connection?.playbackArtwork?.covers?.collectAsState()?.value.orEmpty()
    val swipe by rememberPreference(SwipeThumbnailKey, true)
    val lightweightMode by rememberLightweightFolioMode()
    val coverMotionEnabled = allowMotion && !lightweightMode
    if (connection == null) {
        PlayerCover(
            metadata, metadata.thumbnailUrl, currentArtwork, duration, shape, playing, coverMotionEnabled,
            onLongClick, modifier, alignment, contentScale, allowDrift = allowDrift, onArtworkReady = onArtworkReady,
        )
        return
    }

    val windowKeys = remember(connection) { CoverWindowKeys() }
    val queuePages = remember(windows, windowKeys) {
        windows.map { window ->
            val item = window.mediaItem
            CoverPage(windowKeys.keyFor(window.uid), window.uid, item.mediaId,
                item.metadata?.thumbnailUrl ?: item.mediaMetadata.artworkUri?.toString())
        }.also { windowKeys.retain(windows) }
    }
    val current = queuePages.getOrNull(queueIndex)?.takeIf { it.mediaId == metadata.id }
        ?: queuePages.firstOrNull { it.mediaId == metadata.id }
        ?: CoverPage("track:${metadata.id}", null, metadata.id, metadata.thumbnailUrl)
    val currentQueue = if (current.uid == null) listOf(current) else queuePages
    var presentedPages by remember(connection) { mutableStateOf(currentQueue) }
    val pager = rememberPagerState(initialPage = currentQueue.indexOf(current)) { presentedPages.size }
    val latestQueue by rememberUpdatedState(currentQueue)
    val latestCurrent by rememberUpdatedState(current)
    val animateTrackChange by rememberUpdatedState(animateTrackChanges)
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    var movingToTrack by remember { mutableStateOf(false) }
    val pagerEnabled = allowSwipe && swipe && !movingToTrack
    val latestPagerEnabled by rememberUpdatedState(pagerEnabled)
    var dragging by remember { mutableStateOf(false) }
    var userScroll by remember { mutableStateOf(false) }
    var swipeFromKey by remember { mutableStateOf<String?>(null) }
    var pendingSwipe by remember { mutableStateOf<CoverSwipe?>(null) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    fun coverAt(index: Int): Mp3BackgroundCover? {
        val page = presentedPages.getOrNull(index) ?: return null
        val active = page.key == current.key
        val source = if (active) metadata.thumbnailUrl ?: page.artworkUrl else page.artworkUrl
        val artwork = if (active) currentArtwork
        else prepared[page.mediaId]?.takeIf { it.source == source }?.url
        return Mp3BackgroundCover(page.key, artwork, source)
    }

    if (backgroundPager != null) {
        val latestCoverAt by rememberUpdatedState { index: Int -> coverAt(index) }
        DisposableEffect(backgroundPager, pager, rtl) {
            val binding = Mp3BackgroundPages(pager, rtl, { userScroll || movingToTrack }) { latestCoverAt(it) }
            backgroundPager.pages = binding
            onDispose { if (backgroundPager.pages === binding) backgroundPager.pages = null }
        }
    }

    fun commitSwipe(index: Int) {
        val selected = presentedPages.getOrNull(index) ?: return
        val uid = selected.uid ?: return
        val fromKey = swipeFromKey ?: return
        if (latestPagerEnabled && latestCurrent.key == fromKey && selected.key != fromKey &&
            latestQueue.any { it.key == selected.key }
        ) {
            pendingSwipe = CoverSwipe(fromKey, selected.key)
            playCoverPage(connection, uid)
        }
    }

    LaunchedEffect(pager, connection) {
        launch {
            pager.interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is DragInteraction.Start -> {
                        if (!userScroll) swipeFromKey = latestCurrent.key
                        dragging = true
                        userScroll = true
                    }
                    is DragInteraction.Stop, is DragInteraction.Cancel -> dragging = false
                }
            }
        }
        snapshotFlow { userScroll && !dragging && !pager.isScrollInProgress }.collect { settled ->
            if (settled) {
                commitSwipe(pager.settledPage)
                userScroll = false
            }
        }
    }

    // Swap the pages and request the matching position before the next layout. Keep the deck
    // stable through each animation, even if Playback publishes a replacement queue mid-flight.
    LaunchedEffect(pager, connection) {
        suspend fun placePages(pages: List<CoverPage>, index: Int) {
            if (presentedPages == pages && pager.currentPage == index &&
                pager.currentPageOffsetFraction == 0f
            ) return
            presentedPages = pages
            pager.requestScrollToPage(index)
            val key = pages[index].key
            snapshotFlow {
                pager.currentPage == index && pager.currentPageOffsetFraction == 0f &&
                    pager.layoutInfo.visiblePagesInfo.any { it.index == index && it.key == key }
            }.first { it }
        }

        snapshotFlow { if (userScroll) null else Triple(latestQueue, latestCurrent.key, pendingSwipe) }
            .collect { change ->
                if (change == null) return@collect
                change.third?.let { pending ->
                    withTimeoutOrNull(2_500L) {
                        snapshotFlow {
                            latestCurrent.key != pending.fromKey || latestQueue.none { it.key == pending.toKey }
                        }.first { it }
                    }
                    if (pendingSwipe == pending) pendingSwipe = null
                }
                if (userScroll) return@collect

                val destination = latestCurrent
                val nextPages = latestQueue
                val nextIndex = nextPages.indexOfFirst { it.key == destination.key }
                if (nextIndex < 0) return@collect
                val currentIndex = pager.currentPage
                val source = presentedPages.getOrNull(currentIndex)
                if (animateTrackChange && source != null && source.mediaId != destination.mediaId) {
                    movingToTrack = true
                    try {
                        val destinationIndex = presentedPages.indexOfFirst { it.key == destination.key }
                        val adjacentIndex = if (abs(destinationIndex - currentIndex) == 1 && destinationIndex >= 0) {
                            destinationIndex
                        } else {
                            val sourceIndex = nextPages.indexOfFirst { it.key == source.key }
                            val backwards = if (destinationIndex >= 0) destinationIndex < currentIndex
                                else sourceIndex >= 0 && nextIndex < sourceIndex
                            val slidePages = if (backwards) listOf(destination, source) else listOf(source, destination)
                            val origin = if (backwards) 1 else 0
                            placePages(slidePages, origin)
                            1 - origin
                        }
                        coroutineScope {
                            launch {
                                pager.animateScrollToPage(
                                    adjacentIndex,
                                    animationSpec = tween(320, easing = IrideMotion.EaseOutQuart),
                                )
                            }.join()
                        }
                        placePages(nextPages, nextIndex)
                    } finally {
                        movingToTrack = false
                    }
                } else {
                    placePages(nextPages, nextIndex)
                }
            }
    }

    val sheetGestureLock = LocalPlayerSheetGestureLock.current
    val sheetState = playerBottomSheetState
    val sheetDragPriority = if (sheetState == null) Modifier else Modifier.pointerInput(
        pager,
        sheetState,
        sheetGestureLock,
    ) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (sheetGestureLock.value) return@awaitEachGesture
                val velocityTracker = VelocityTracker()
                velocityTracker.addPointerInputChange(down)
                var totalX = 0f
                var totalY = 0f
                var draggingSheet = false
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        velocityTracker.addPointerInputChange(change)
                        if (!draggingSheet) {
                            if (sheetGestureLock.value || change.isConsumed) break
                            val delta = change.positionChange()
                            totalX += delta.x
                            totalY += delta.y
                            val slop = viewConfiguration.touchSlop
                            val verticalIntent = abs(totalY) > slop && abs(totalY) >= abs(totalX) * 0.8f
                            val horizontalIntent = abs(totalX) > slop * 2f &&
                                abs(totalX) > abs(totalY) * 1.5f
                            if (verticalIntent) {
                                draggingSheet = true
                                if (userScroll) commitSwipe(pager.targetPage)
                                userScroll = false
                                change.consume()
                                sheetState.dispatchRawDelta(totalY - sign(totalY) * slop)
                            } else if (horizontalIntent || !change.pressed) {
                                break
                            }
                        } else {
                            sheetState.dispatchRawDelta(change.positionChange().y)
                            change.consume()
                            if (!change.pressed) {
                                sheetState.performFling(
                                    -velocityTracker.calculateVelocity().y,
                                    latestOnDismiss,
                                )
                                draggingSheet = false
                                break
                            }
                        }
                    }
                } finally {
                    if (draggingSheet) sheetState.performFling(0f, latestOnDismiss)
                }
            }
        }
    Box(modifier = modifier.then(sheetDragPriority)) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize(),
            key = { index -> presentedPages.getOrNull(index)?.key ?: index },
            overscrollEffect = null,
            beyondViewportPageCount = 1,
            userScrollEnabled = pagerEnabled,
        ) { index ->
        val cover = coverAt(index) ?: return@HorizontalPager
        val current = cover.key == latestCurrent.key
        fun offset() = (index - pager.currentPage - pager.currentPageOffsetFraction).coerceIn(-1f, 1f)
        val coverMotionAtRest = coverMotionEnabled &&
            !movingToTrack && !pager.isScrollInProgress && current
        PlayerCover(
            metadata = metadata.takeIf { current },
            source = cover.originalUrl,
            url = cover.url,
            duration = duration,
            shape = shape,
            playing = current && playing,
            // Pause animated artwork decoding while covers are moving; keep pager parallax active.
            allowMotion = current && coverMotionAtRest,
            onLongClick = onLongClick?.takeIf { current && !pager.isScrollInProgress },
            modifier = Modifier.fillMaxSize(),
            alignment = alignment,
            contentScale = contentScale,
            holdDrift = { pager.isScrollInProgress },
            imageModifier = if (parallaxEnabled) Modifier.graphicsLayer {
                val direction = if (rtl) -1 else 1
                transformOrigin = TransformOrigin(.5f, 0f)
                translationX = -size.width * CoverParallax * offset() * direction
            } else Modifier,
            allowDrift = allowDrift,
            onArtworkReady = onArtworkReady.takeIf { current },
        )
        }
    }
}

@Composable
private fun PlayerCover(
    metadata: MediaMetadata?,
    source: String?,
    url: String?,
    duration: Long,
    shape: Shape,
    playing: Boolean,
    allowMotion: Boolean,
    onLongClick: (() -> Unit)?,
    modifier: Modifier,
    alignment: Alignment,
    contentScale: ContentScale,
    allowDrift: Boolean = true,
    imageModifier: Modifier = Modifier,
    holdDrift: () -> Boolean = { false },
    onArtworkReady: (() -> Unit)? = null,
) {
    val repository = LocalPlayerConnection.current?.service?.playerArtworkRepository
    val moving by rememberPreference(PlayerMovingArtworkKey, true)
    val animated by rememberPreference(PlayerAnimatedCoversKey, true)
    val sharper by rememberPreference(PlayerSharperCoversKey, true)
    val offline by OfflineNetwork.enabled.collectAsState()
    val context = LocalContext.current
    val requestedArtwork = url ?: source
    var displayedArtwork by remember { mutableStateOf(requestedArtwork) }
    var incomingArtwork by remember { mutableStateOf<String?>(null) }
    val artworkFade = remember { Animatable(1f) }
    LaunchedEffect(metadata?.id, requestedArtwork, sharper, offline) {
        incomingArtwork?.let { interruptedArtwork ->
            if (artworkFade.value >= .5f) displayedArtwork = interruptedArtwork
            incomingArtwork = null
            artworkFade.snapTo(1f)
        }
        if (requestedArtwork == null || requestedArtwork == displayedArtwork) return@LaunchedEffect
        delay(CoverArtworkSwitchDelayMillis)
        val image = context.imageLoader
            .execute(irideFolioPlayerArtworkRequest(context, requestedArtwork))
            .image ?: return@LaunchedEffect
        if (!offline && !isDetailedPlayerArtwork(image)) return@LaunchedEffect
        incomingArtwork = requestedArtwork
        artworkFade.snapTo(0f)
        artworkFade.animateTo(1f, tween(CoverArtworkFadeMillis))
        if (incomingArtwork == requestedArtwork) {
            displayedArtwork = requestedArtwork
            incomingArtwork = null
            artworkFade.snapTo(1f)
        }
    }
    val durationMs = metadata?.duration?.takeIf { it > 0 }?.times(1_000L) ?: duration
    val clips by produceState(null as Pair<String, List<String>>?, metadata?.id, durationMs, animated, offline, allowMotion, repository) {
        value = if (metadata != null && allowMotion && animated && !offline && repository != null) {
            metadata.id to repository.motionFor(metadata, durationMs)
        } else null
    }
    val availableClips = clips?.takeIf { it.first == metadata?.id && allowMotion && animated && !offline }?.second.orEmpty()
    val border = if (shape == RectangleShape) Modifier else
        Modifier.irideArtworkOverlayBorder(IrideSoftBorderWidth, MaterialTheme.colorScheme.strokeItemSoft, shape)
    val press = if (onLongClick == null) Modifier else Modifier.irideFolioCombinedClickable(
        interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}, onLongClick = onLongClick,
    )
    Box(modifier.then(border).clip(shape).then(press)) {
        Box(Modifier.fillMaxSize().then(imageModifier)) {
            val drift = coverDrift(
                metadata?.id,
                allowDrift && moving && allowMotion && contentScale == ContentScale.Crop && availableClips.isEmpty(),
                playing,
                holdDrift,
            )
            Box(Modifier.fillMaxSize().then(drift)) {
                val description = metadata?.let { stringResource(R.string.mp3_now_playing) }
                CoverImage(
                    displayedArtwork,
                    description,
                    alignment,
                    contentScale,
                    offline,
                    alpha = { if (incomingArtwork == null) 1f else 1f - artworkFade.value },
                    onArtworkReady = onArtworkReady.takeIf { displayedArtwork == requestedArtwork },
                )
                incomingArtwork?.let { incoming ->
                    CoverImage(
                        incoming,
                        null,
                        alignment,
                        contentScale,
                        offline,
                        alpha = { artworkFade.value },
                        onArtworkReady = onArtworkReady.takeIf { incoming == requestedArtwork },
                    )
                }
            }
            if (availableClips.isNotEmpty()) {
                key(metadata?.id, availableClips) {
                    var index by remember { mutableIntStateOf(0) }
                    availableClips.getOrNull(index)?.let { clip ->
                        var ready by remember(clip) { mutableStateOf(false) }
                        val reveal by animateFloatAsState(if (ready) 1f else 0f, tween(360), label = "motionCoverReveal")
                        AppleMusicMotionArtworkPlayer(clip, Modifier.fillMaxSize().graphicsLayer { alpha = reveal },
                            onFirstFrame = { ready = true },
                            onError = { if (availableClips.getOrNull(index) == clip) index++ },
                            active = playing, minimumVideoSide = 480, fitArtwork = contentScale == ContentScale.Fit)
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverImage(
    url: String?,
    description: String?,
    alignment: Alignment,
    contentScale: ContentScale,
    offline: Boolean,
    alpha: () -> Float = { 1f },
    onArtworkReady: (() -> Unit)? = null,
) {
    if (url == null) return
    val context = LocalContext.current
    var ready by remember(url, offline) { mutableStateOf(false) }
    val request = remember(context, url, offline) { irideFolioPlayerArtworkRequest(context, url) }
    AsyncImage(
        model = request,
        contentDescription = description,
        contentScale = contentScale,
        alignment = alignment,
        onSuccess = {
            ready = true
            if (offline || isDetailedPlayerArtwork(it.result.image)) onArtworkReady?.invoke()
        },
        onError = { ready = false },
        modifier = Modifier.fillMaxSize().graphicsLayer { this.alpha = if (ready) alpha() else 0f },
    )
}

private const val CoverParallax = 0.5f
private const val CoverArtworkSwitchDelayMillis = 450L
private const val CoverArtworkFadeMillis = 650

private data class CoverPage(val key: String, val uid: Any?, val mediaId: String, val artworkUrl: String?)

private data class CoverSwipe(val fromKey: String, val toKey: String)

private class CoverWindowKeys {
    private val keys = mutableMapOf<Any, String>()
    private var nextKey = 0L

    fun keyFor(uid: Any): String = keys.getOrPut(uid) { "window:${nextKey++}" }

    fun retain(windows: List<Timeline.Window>) {
        keys.keys.retainAll(windows.mapTo(mutableSetOf()) { it.uid })
    }
}

private fun playCoverPage(connection: PlayerConnection, uid: Any) {
    val timeline = connection.player.currentTimeline
    val window = Timeline.Window()
    val index = (0 until timeline.windowCount).firstOrNull {
        timeline.getWindow(it, window).uid == uid
    } ?: return
    connection.playQueueItem(index)
}

@Composable
private fun coverDrift(mediaId: String?, enabled: Boolean, playing: Boolean, hold: () -> Boolean): Modifier {
    var clock by remember(mediaId) { mutableFloatStateOf(0f) }
    val holdDrift by rememberUpdatedState(hold)
    LaunchedEffect(mediaId, enabled, playing) {
        if (!enabled || !playing) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            if (!holdDrift()) clock += ((now - last) / 1e9f).coerceAtMost(.1f)
            last = now
        }
    }
    return Modifier.graphicsLayer {
        translationX = if (enabled) size.width * .012f * sin(clock * .08f) else 0f
    }
}
