/* SPDX-License-Identifier: GPL-3.0-or-later
 * Cover drift adapted from OpenTune contributors (0eff07f, ui/components/Motion.kt).
 * Carousel masking and relative translation adapted from Melo Project (C) 2026.
 * https://github.com/aarush-io/melo/blob/1fb4298/app/src/main/java/in/melo/presentation/components/RoundedParallaxCarousell.kt
 */
package com.metrolist.music.ui.player

import android.os.SystemClock
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import coil3.Image as CoilImage
import coil3.compose.AsyncImage
import coil3.compose.asPainter
import coil3.imageLoader
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import com.metrolist.innertube.OfflineNetwork
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.IrideSoftBorderWidth
import com.metrolist.music.constants.PlayerAnimatedCoversKey
import com.metrolist.music.constants.PlayerLowResolutionCoversKey
import com.metrolist.music.constants.SwipeThumbnailKey
import com.metrolist.music.extensions.metadata
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.playback.PlaybackArtwork
import com.metrolist.music.playback.PlayerConnection
import com.metrolist.music.ui.component.AppleMusicMotionArtworkPlayer
import com.metrolist.music.ui.component.BottomSheetState
import com.metrolist.music.ui.component.LocalPlayerSheetGestureLock
import com.metrolist.music.ui.component.irideFolioCombinedClickable
import com.metrolist.music.ui.component.IridePlayerArtworkSize
import com.metrolist.music.ui.component.IridePlayerPreviewArtworkSize
import com.metrolist.music.ui.component.irideFolioPlayerArtworkRequest
import com.metrolist.music.ui.component.isDetailedPlayerArtwork
import com.metrolist.music.ui.theme.strokeItemSoft
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.irideArtworkOverlayBorder
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.sign

@Composable
internal fun IridePlayerCovers(
    metadata: MediaMetadata,
    currentArtwork: String?,
    duration: Long,
    shape: Shape,
    playing: Boolean,
    allowMotion: Boolean,
    allowSwipe: Boolean,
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
    progressiveArtwork: Boolean = false,
    skipForward: (fromId: String, toId: String) -> Boolean? = { _, _ -> null },
    artworkBorderColor: Color? = null,
) {
    val connection = LocalPlayerConnection.current
    // Measure and render the same queue, even when playback publishes a new one
    // before Compose has recomposed the pager's keys and item content.
    val windows = connection?.queueWindows?.collectAsState()?.value.orEmpty()
    val queueIndex = connection?.currentWindowIndex?.collectAsState()?.value ?: -1
    val prepared = connection?.playbackArtwork?.covers?.collectAsState()?.value.orEmpty()
    val swipe by rememberPreference(SwipeThumbnailKey, true)
    val coverMotionEnabled = allowMotion
    val fadePreviewUpgrade = progressiveArtwork && !rememberReducedMotion()
    if (connection == null) {
        PlayerCover(
            metadata, metadata.thumbnailUrl, currentArtwork, duration, shape, playing, coverMotionEnabled,
            onLongClick, modifier, alignment, contentScale, onArtworkReady = onArtworkReady,
            progressiveArtwork = progressiveArtwork,
            fadeArtworkUpgrade = fadePreviewUpgrade,
            artworkBorderColor = artworkBorderColor,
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
    val latestSkipForward by rememberUpdatedState(skipForward)
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    val readyPages = remember(connection, progressiveArtwork) { mutableSetOf<String>() }
    var movingToTrack by remember { mutableStateOf(false) }
    var lastRapidSkipAt by remember(pager) { mutableLongStateOf(0L) }
    val skippingRapidly = lastRapidSkipAt != 0L
    LaunchedEffect(lastRapidSkipAt) {
        if (lastRapidSkipAt != 0L) {
            delay(CoverSlideDurationMillis.toLong())
            lastRapidSkipAt = 0L
        }
    }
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
        val warmed = prepared[page.mediaId]?.takeIf { it.source == source }?.url
        val artwork = if (active) {
            if (progressiveArtwork) warmed ?: currentArtwork else currentArtwork
        } else warmed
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

    LaunchedEffect(pager, connection) {
        var lastTrackId = latestCurrent.mediaId
        var lastTrackChangeAt: Long? = null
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

        // A new selection interrupts the slide. Queue-only updates sync once the slide settles.
        snapshotFlow { if (userScroll) null else latestCurrent.key to pendingSwipe }
            .collectLatest { selection ->
                if (selection == null) return@collectLatest
                selection.second?.let { pending ->
                    withTimeoutOrNull(2_500L) {
                        snapshotFlow {
                            latestCurrent.key != pending.fromKey || latestQueue.none { it.key == pending.toKey }
                        }.first { it }
                    }
                    if (pendingSwipe == pending) pendingSwipe = null
                }
                if (userScroll) return@collectLatest

                val destination = latestCurrent
                val nextPages = latestQueue
                val nextIndex = nextPages.indexOfFirst { it.key == destination.key }
                if (nextIndex < 0) return@collectLatest
                val currentIndex = pager.currentPage
                val source = presentedPages.getOrNull(currentIndex)
                val changedTrack = lastTrackId != destination.mediaId
                val now = SystemClock.uptimeMillis()
                val rapidSkip = lastTrackChangeAt?.let { now - it < CoverSlideDurationMillis } == true
                if (changedTrack) {
                    lastTrackId = destination.mediaId
                    lastTrackChangeAt = now
                    if (progressiveArtwork) lastRapidSkipAt = if (rapidSkip) now else 0L
                }
                if (animateTrackChange && changedTrack && !rapidSkip && source != null &&
                    source.mediaId != destination.mediaId && pager.currentPageOffsetFraction == 0f &&
                    (!progressiveArtwork || (source.key in readyPages && destination.key in readyPages))
                ) {
                    movingToTrack = true
                    try {
                        val destinationIndex = presentedPages.indexOfFirst { it.key == destination.key }
                        val sourceIndex = nextPages.indexOfFirst { it.key == source.key }
                        val forwards = latestSkipForward(source.mediaId, destination.mediaId)
                            ?: when {
                                destinationIndex >= 0 -> destinationIndex > currentIndex
                                sourceIndex >= 0 -> nextIndex > sourceIndex
                                else -> true
                            }
                        val adjacentIndex = if (destinationIndex >= 0 &&
                            destinationIndex - currentIndex == (if (forwards) 1 else -1)
                        ) {
                            destinationIndex
                        } else {
                            val slidePages = if (forwards) listOf(source, destination) else listOf(destination, source)
                            val origin = if (forwards) 0 else 1
                            placePages(slidePages, origin)
                            1 - origin
                        }
                        pager.animateScrollToPage(
                            adjacentIndex,
                            animationSpec = tween(CoverSlideDurationMillis, easing = IrideMotion.EaseOutQuart),
                        )
                    } finally {
                        movingToTrack = false
                    }
                }
                snapshotFlow { latestQueue }.collectLatest { pages ->
                    val index = pages.indexOfFirst { it.key == destination.key }
                    if (index >= 0) placePages(pages, index)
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
        val warmed = prepared[presentedPages[index].mediaId]?.takeIf {
            it.source == cover.originalUrl && it.url == cover.url
        }
        val current = cover.key == latestCurrent.key
        fun offset() = (index - pager.currentPage - pager.currentPageOffsetFraction).coerceIn(-1f, 1f)
        val atRest = !movingToTrack && !pager.isScrollInProgress
        val canRefineArtwork = current && atRest && !skippingRapidly
        val refineArtwork = if (progressiveArtwork) {
            val artworkSettled by produceState(false, canRefineArtwork) {
                value = false
                if (canRefineArtwork) {
                    delay(CoverArtworkIdleMillis)
                    value = true
                }
            }
            canRefineArtwork && artworkSettled
        } else true
        val coverMotionAtRest = coverMotionEnabled && atRest && refineArtwork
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
            imageModifier = if (parallaxEnabled) Modifier.graphicsLayer {
                val direction = if (rtl) -1 else 1
                transformOrigin = TransformOrigin(.5f, 0f)
                translationX = -size.width * CoverParallax * offset() * direction
            } else Modifier,
            progressiveArtwork = progressiveArtwork,
            preparedArtwork = warmed,
            refineArtwork = refineArtwork,
            fadeArtworkUpgrade = fadePreviewUpgrade && canRefineArtwork,
            onCoverReadyChange = { ready ->
                if (ready) readyPages.add(cover.key) else readyPages.remove(cover.key)
            },
            artworkBorderColor = artworkBorderColor,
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
    imageModifier: Modifier = Modifier,
    onArtworkReady: (() -> Unit)? = null,
    progressiveArtwork: Boolean = false,
    preparedArtwork: PlaybackArtwork.Ready? = null,
    refineArtwork: Boolean = true,
    fadeArtworkUpgrade: Boolean = true,
    onCoverReadyChange: (Boolean) -> Unit = {},
    artworkBorderColor: Color? = null,
) {
    val repository = LocalPlayerConnection.current?.service?.playerArtworkRepository
    val animated by rememberPreference(PlayerAnimatedCoversKey, true)
    val lowResolution by rememberPreference(PlayerLowResolutionCoversKey, false)
    val artworkSize = if (lowResolution) IridePlayerPreviewArtworkSize else IridePlayerArtworkSize
    val offline by OfflineNetwork.enabled.collectAsState()
    val requestedArtwork = url ?: source
    val durationMs = metadata?.duration?.takeIf { it > 0 }?.times(1_000L) ?: duration
    val clips by produceState(null as Pair<String, List<String>>?, metadata?.id, durationMs, animated, offline, allowMotion, repository) {
        value = if (metadata != null && allowMotion && animated && !offline && repository != null) {
            metadata.id to repository.motionFor(metadata, durationMs)
        } else null
    }
    val availableClips = clips?.takeIf { it.first == metadata?.id && allowMotion && animated && !offline }?.second.orEmpty()
    val border = if (shape == RectangleShape) Modifier else Modifier.irideArtworkOverlayBorder(
        IrideSoftBorderWidth, artworkBorderColor ?: MaterialTheme.colorScheme.strokeItemSoft, shape,
    )
    val press = if (onLongClick == null) Modifier else Modifier.irideFolioCombinedClickable(
        interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}, onLongClick = onLongClick,
    )
    Box(modifier.then(border).clip(shape).then(press)) {
        Box(Modifier.fillMaxSize().then(imageModifier)) {
            val description = metadata?.let { stringResource(R.string.mp3_now_playing) }
            if (progressiveArtwork) {
                ProgressiveCoverImage(
                    source = source ?: url,
                    artwork = requestedArtwork,
                    description = description,
                    alignment = alignment,
                    contentScale = contentScale,
                    offline = offline,
                    artworkSize = artworkSize,
                    preparedImage = preparedArtwork?.takeIf { it.size == artworkSize && it.offline == offline }?.image,
                    refineArtwork = refineArtwork,
                    fadeUpgrade = fadeArtworkUpgrade,
                    onCoverReadyChange = onCoverReadyChange,
                    onArtworkReady = onArtworkReady,
                )
            } else {
                CoverImageWithUpgrade(
                    metadata?.id, requestedArtwork, description, alignment, contentScale,
                    offline, artworkSize, onArtworkReady,
                )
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
private fun CoverImageWithUpgrade(
    mediaId: String?,
    requestedArtwork: String?,
    description: String?,
    alignment: Alignment,
    contentScale: ContentScale,
    offline: Boolean,
    artworkSize: Int,
    onArtworkReady: (() -> Unit)?,
) {
    val context = LocalContext.current
    var displayedArtwork by remember { mutableStateOf(requestedArtwork) }
    var incomingArtwork by remember { mutableStateOf<String?>(null) }
    var incomingReady by remember { mutableStateOf<Boolean?>(null) }
    val artworkFade = remember { Animatable(1f) }
    LaunchedEffect(mediaId, requestedArtwork, artworkSize, offline) {
        incomingArtwork?.let { interruptedArtwork ->
            if (incomingReady == true && artworkFade.value >= .5f) displayedArtwork = interruptedArtwork
            incomingArtwork = null
        }
        if (requestedArtwork == null || requestedArtwork == displayedArtwork) return@LaunchedEffect
        delay(CoverArtworkSwitchDelayMillis)
        val image = context.imageLoader
            .execute(irideFolioPlayerArtworkRequest(context, requestedArtwork, artworkSize))
            .image ?: return@LaunchedEffect
        if (!offline && artworkSize != IridePlayerPreviewArtworkSize && !isDetailedPlayerArtwork(image)) return@LaunchedEffect
        artworkFade.snapTo(0f)
        incomingReady = null
        incomingArtwork = requestedArtwork
        val ready = snapshotFlow { incomingReady }.filterNotNull().first()
        if (ready) {
            artworkFade.animateTo(1f, tween(CoverArtworkFadeMillis))
            displayedArtwork = requestedArtwork
        }
        incomingArtwork = null
    }
    // Keep the base opaque, and retain the decoded image when it becomes the base.
    for (artwork in listOfNotNull(displayedArtwork, incomingArtwork).distinct()) {
        key(artwork) {
            val incoming = artwork != displayedArtwork
            CoverImage(
                artwork,
                description.takeUnless { incoming },
                alignment,
                contentScale,
                offline,
                artworkSize,
                alpha = { if (artwork == displayedArtwork) 1f else artworkFade.value },
                onArtworkReady = onArtworkReady.takeIf { artwork == requestedArtwork },
                onFullArtworkFinished = if (incoming) {
                    { loaded -> if (artwork == incomingArtwork) incomingReady = loaded }
                } else null,
            )
        }
    }
}

@Composable
private fun ProgressiveCoverImage(
    source: String?,
    artwork: String?,
    description: String?,
    alignment: Alignment,
    contentScale: ContentScale,
    offline: Boolean,
    artworkSize: Int,
    preparedImage: CoilImage?,
    refineArtwork: Boolean,
    fadeUpgrade: Boolean,
    onCoverReadyChange: (Boolean) -> Unit,
    onArtworkReady: (() -> Unit)?,
) {
    if (source == null || artwork == null) return
    val context = LocalContext.current
    val loader = context.imageLoader
    val previewRequest = remember(context, source, offline) {
        irideFolioPlayerArtworkRequest(context, source, IridePlayerPreviewArtworkSize)
    }
    val fullRequest = remember(context, artwork, offline, artworkSize) {
        irideFolioPlayerArtworkRequest(context, artwork, artworkSize)
    }
    fun cached(request: ImageRequest): CoilImage? = request.memoryCacheKey?.let {
        loader.memoryCache?.get(MemoryCache.Key(it, request.memoryCacheKeyExtras))?.image
    }
    fun accept(image: CoilImage): Boolean =
        offline || artworkSize == IridePlayerPreviewArtworkSize || isDetailedPlayerArtwork(image)

    var loadedFull by remember(source, previewRequest, artworkSize) {
        mutableStateOf(cached(fullRequest)?.takeIf(::accept))
    }
    val full = preparedImage ?: loadedFull
    var preview by remember(previewRequest) { mutableStateOf(cached(previewRequest)) }
    val needsPreview = full == null
    LaunchedEffect(previewRequest, needsPreview) {
        if (needsPreview && preview == null) preview = loader.execute(previewRequest).image
    }
    LaunchedEffect(preparedImage, fullRequest, refineArtwork) {
        if (preparedImage != null) {
            loadedFull = preparedImage
            return@LaunchedEffect
        }
        if (!refineArtwork) return@LaunchedEffect
        val image = cached(fullRequest) ?: if (
            (artworkSize != IridePlayerPreviewArtworkSize || fullRequest.memoryCacheKey != previewRequest.memoryCacheKey)
        ) loader.execute(fullRequest).image else null
        if (image != null && accept(image)) loadedFull = image
    }
    val ready = full != null ||
        (preview != null && (offline || artworkSize == IridePlayerPreviewArtworkSize))
    DisposableEffect(ready) {
        if (ready) onCoverReadyChange(true)
        onDispose { if (ready) onCoverReadyChange(false) }
    }
    val latestOnArtworkReady by rememberUpdatedState(onArtworkReady)
    LaunchedEffect(full, preview?.takeIf { artworkSize == IridePlayerPreviewArtworkSize }) {
        if (full != null || (preview != null && artworkSize == IridePlayerPreviewArtworkSize)) {
            latestOnArtworkReady?.invoke()
        }
    }
    val opacity = remember(previewRequest) { Animatable(if (full == null) 0f else 1f) }
    val hasFull = full != null
    LaunchedEffect(opacity, hasFull, fadeUpgrade) {
        when {
            !hasFull -> opacity.snapTo(0f)
            preview != null && fadeUpgrade -> opacity.animateTo(1f, tween(CoverPreviewFadeMillis))
            else -> opacity.snapTo(1f)
        }
    }
    val showPreview by remember(opacity) { derivedStateOf { opacity.value < 1f } }
    if (full == null || (fadeUpgrade && showPreview)) {
        preview?.let { image ->
            Image(
                painter = remember(image, context) { image.asPainter(context) },
                contentDescription = description.takeIf { full == null },
                modifier = Modifier.fillMaxSize(),
                alignment = alignment,
                contentScale = contentScale,
            )
        }
    }
    full?.let { image ->
        Image(
            painter = remember(image, context) { image.asPainter(context) },
            contentDescription = description,
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = if (fadeUpgrade) opacity.value else 1f },
            alignment = alignment,
            contentScale = contentScale,
        )
    }
}

@Composable
private fun CoverImage(
    url: String,
    description: String?,
    alignment: Alignment,
    contentScale: ContentScale,
    offline: Boolean,
    artworkSize: Int,
    alpha: () -> Float = { 1f },
    onArtworkReady: (() -> Unit)? = null,
    onFullArtworkFinished: ((Boolean) -> Unit)? = null,
) {
    val context = LocalContext.current
    var ready by remember(url, offline, artworkSize) { mutableStateOf(false) }
    val request = remember(context, url, offline, artworkSize) {
        irideFolioPlayerArtworkRequest(context, url, artworkSize)
    }
    AsyncImage(
        model = request,
        contentDescription = description,
        contentScale = contentScale,
        alignment = alignment,
        onSuccess = {
            ready = true
            onFullArtworkFinished?.invoke(true)
            if (offline || artworkSize == IridePlayerPreviewArtworkSize || isDetailedPlayerArtwork(it.result.image)) {
                onArtworkReady?.invoke()
            }
        },
        onError = {
            ready = false
            onFullArtworkFinished?.invoke(false)
        },
        modifier = Modifier.fillMaxSize().graphicsLayer { this.alpha = if (ready) alpha() else 0f },
    )
}

private const val CoverParallax = 0.5f
private const val CoverSlideDurationMillis = 320
private const val CoverArtworkIdleMillis = 150L
private const val CoverPreviewFadeMillis = 140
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
