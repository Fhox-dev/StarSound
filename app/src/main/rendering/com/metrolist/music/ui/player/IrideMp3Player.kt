package com.metrolist.music.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.AdvancedMp3BackgroundKey
import com.metrolist.music.constants.PlayerCoverGradientKey
import com.metrolist.music.constants.PlayerBackgroundStyle
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.component.BottomSheetState
import com.metrolist.music.ui.component.FloatingBottomNavigationHeight
import com.metrolist.music.ui.component.IrideFolio
import com.metrolist.music.ui.component.IrideFolioPlayerPanel
import com.metrolist.music.ui.component.IrideMiniPlayerHeight
import com.metrolist.music.ui.component.LocalBottomSheetPageState
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.TopScreenGradientBackground
import com.metrolist.music.ui.component.irideBottomDockHorizontalInset
import com.metrolist.music.ui.component.irideFolioCombinedClickable
import com.metrolist.music.ui.component.iridePlayerExpansionPhase
import com.metrolist.music.ui.component.rememberDeviceMatchedBottomPanelShape
import com.metrolist.music.ui.component.rememberLightweightFolioMode
import com.metrolist.music.ui.menu.PlayerMenu
import com.metrolist.music.ui.screens.Screens
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.ShowMediaInfo
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.utils.makeTimeString
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.LyricsViewModel
import kotlin.math.abs

internal enum class IrideMp3Page { NowPlaying, Menu, Queue, Video, Lyrics, FindSimilar, Comments, ListenTogether }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IrideMp3PlayerContent(
    mediaMetadata: MediaMetadata,
    artworkUrl: String?,
    position: Long,
    duration: Long,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
    onRadioClick: () -> Unit = {},
    onShuffleClick: () -> Unit = {},
    isShuffleActive: Boolean = false,
    repeatMode: Int = androidx.media3.common.Player.REPEAT_MODE_OFF,
    onRepeatClick: () -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onSeek: (Float) -> Unit = {},
    onArtistClick: (String) -> Unit = {},
    onLyricsOptions: () -> Unit = {},
    isListenTogetherGuest: Boolean = false,
    isMuted: Boolean = false,
    navController: NavController,
    playerBottomSheetState: BottomSheetState,
    playerBackground: PlayerBackgroundStyle = PlayerBackgroundStyle.GRADIENT,
    displayState: IrideMp3DisplayState,
    inlineTopInset: Dp,
    shellHorizontalPadding: Dp,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp,
    bridgeState: IrideBridgeState? = null,
    dockNavigationClearance: Dp? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val bottomSheetPageState = LocalBottomSheetPageState.current
    var page by rememberSaveable { mutableStateOf(IrideMp3Page.NowPlaying) }
    val showMoreMenu: (com.metrolist.music.ui.component.MenuState) -> Unit = { targetMenu ->
        targetMenu.show(anchored = true) {
            PlayerMenu(
                mediaMetadata = mediaMetadata,
                showDissolve = true,
                showWheelActionSetting = false,
                navController = navController,
                playerBottomSheetState = playerBottomSheetState,
                onShowDetailsDialog = {
                    bottomSheetPageState.show { ShowMediaInfo(mediaMetadata.id) }
                },
                onDismiss = targetMenu::dismiss,
            )
        }
    }
    var selectedItem by rememberSaveable { mutableIntStateOf(0) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var videoLandscape by remember { mutableStateOf(false) }
    val reducedMotion = rememberReducedMotion()
    val lightweightMode by rememberLightweightFolioMode()
    val simplifiedMotion = reducedMotion || lightweightMode
    val queueControls = remember { IrideMp3QueueControls() }
    val lyricsControls = remember { com.metrolist.music.ui.component.LyricsPillController() }
    val lyricsViewModel: LyricsViewModel = hiltViewModel()
    val unavailableLyricsMediaId by lyricsViewModel.unavailableLyricsMediaId.collectAsState()
    val showLyricsEntry = unavailableLyricsMediaId != mediaMetadata.id
    val context = LocalContext.current
    val videoConnection = LocalPlayerConnection.current
    val lyricsPage = page == IrideMp3Page.Lyrics
    val coverGradient by rememberPreference(PlayerCoverGradientKey, true)
    val advancedBackground by rememberPreference(AdvancedMp3BackgroundKey, false)
    val useCoverGradient = coverGradient || advancedBackground
    val backgroundPager = if (advancedBackground) remember { Mp3BackgroundPager() } else null
    val coverVisible = playerBottomSheetState.progress >= .5f || displayState.fullscreenActive
    val videoState by
        videoConnection?.videoPlayback?.state?.collectAsState()
            ?: remember { mutableStateOf(com.metrolist.music.playback.VideoPlaybackState()) }
    val videoOpenRequest by
        videoConnection?.videoPlayback?.openPlayerRequests?.collectAsState()
            ?: remember { mutableStateOf(0L) }
    var handledVideoOpenRequest by rememberSaveable { mutableStateOf(0L) }
    val pendingVideoOpen = videoOpenRequest > handledVideoOpenRequest
    val videoPlayerExpanded = playerBottomSheetState.isExpanded
    LaunchedEffect(videoOpenRequest, videoState.isVideo, videoState.mediaId, mediaMetadata.id, videoPlayerExpanded) {
        if (pendingVideoOpen && videoPlayerExpanded &&
            videoConnection?.videoPlayback?.isOpenPlayerReady(mediaMetadata.id) == true
        ) {
            handledVideoOpenRequest = videoOpenRequest
            selectedItem = 2
            page = IrideMp3Page.Video
            displayState.requestFullscreen(true)
        }
    }
    LaunchedEffect(videoState.isVideo) {
        if (videoState.isVideo && !pendingVideoOpen) {
            selectedItem = 2
            page = IrideMp3Page.Video
        }
    }
    val videoPanelVisible =
        page == IrideMp3Page.Video &&
            (!playerBottomSheetState.isCollapsed && !playerBottomSheetState.isDismissed ||
                displayState.fullscreenActive)
    var landscapeVideoActive by remember { mutableStateOf(false) }
    LaunchedEffect(page, videoLandscape) {
        if (page == IrideMp3Page.Video && videoLandscape) {
            landscapeVideoActive = true
            if (displayState.fullscreen) displayState.requestFullscreen(false)
        } else if (landscapeVideoActive) {
            landscapeVideoActive = false
            displayState.requestFullscreen(false)
        }
    }
    val wheelAlpha by
        animateFloatAsState(
            targetValue = if (page == IrideMp3Page.Video && videoLandscape) 0f else 1f,
            animationSpec = tween(
                if (simplifiedMotion) 0 else IrideMotion.Short,
                easing = IrideMotion.EaseOutQuart,
            ),
            label = "mp3LandscapeWheel",
        )
    LaunchedEffect(videoPanelVisible, page, mediaMetadata.id, videoOpenRequest) {
        if (videoPanelVisible) videoConnection?.videoPlayback?.enterVideoMode(mediaMetadata)
        else if (page != IrideMp3Page.Menu && !pendingVideoOpen) {
            videoConnection?.videoPlayback?.leaveVideoMode()
        }
    }
    DisposableEffect(videoConnection) {
        onDispose { videoConnection?.videoPlayback?.leaveVideoMode() }
    }
    val categories =
        listOf(
            IrideMp3Page.NowPlaying,
            IrideMp3Page.Queue,
            IrideMp3Page.Video,
            IrideMp3Page.Lyrics,
            IrideMp3Page.FindSimilar,
            IrideMp3Page.Comments,
            IrideMp3Page.ListenTogether,
        )
    val availableCategoryIndices =
        IrideMp3MenuOrder.filter { index ->
            showLyricsEntry || categories[index] != IrideMp3Page.Lyrics
        }
    LaunchedEffect(availableCategoryIndices) {
        if (selectedItem !in availableCategoryIndices)
            selectedItem = availableCategoryIndices.first()
    }
    fun moveMenuSelection(direction: Int) {
        val current = availableCategoryIndices.indexOf(selectedItem).coerceAtLeast(0)
        selectedItem =
            availableCategoryIndices[
                (current + direction + availableCategoryIndices.size) %
                    availableCategoryIndices.size]
    }
    val menuOpen = page == IrideMp3Page.Menu
    val openMenu = {
        if (
            page == IrideMp3Page.Video &&
                displayState.fullscreenActive &&
                !landscapeVideoActive
        ) {
            displayState.requestFullscreen(false)
        }
        categories.indexOf(page).takeIf { it >= 0 }?.let { selectedItem = it }
        page = IrideMp3Page.Menu
    }
    fun selectCategory(index: Int) {
        if (index !in availableCategoryIndices) return
        selectedItem = index
        if (categories[index] == IrideMp3Page.FindSimilar) {
            val query =
                (listOf(mediaMetadata.title) + mediaMetadata.artists.map { it.name }).joinToString(
                    " "
                )
            page = IrideMp3Page.NowPlaying
            displayState.requestFullscreen(false)
            playerBottomSheetState.collapseSoft()
            navController.navigate(Screens.Search.route) { launchSingleTop = true }
            navController.currentBackStackEntry?.savedStateHandle?.set("playerSearchQuery", query)
        } else {
            page = categories[index]
            if (categories[index] == IrideMp3Page.NowPlaying) {
                displayState.requestFullscreen(false)
            }
        }
    }

    val onDisplaySwipe by rememberUpdatedState<(Float) -> Unit> { distance ->
        when {
            distance > 0f && page != IrideMp3Page.Menu -> openMenu()
            distance < 0f && page == IrideMp3Page.Menu -> selectCategory(selectedItem)
            else -> Unit
        }
    }

    LaunchedEffect(playerBottomSheetState.isCollapsed, playerBottomSheetState.isDismissed) {
        if (
            displayState.fullscreenActive &&
                (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
        ) {
            displayState.requestFullscreen(false)
        }
    }
    BackHandler(enabled = page != IrideMp3Page.NowPlaying && !displayState.fullscreenActive) {
        if (menuOpen) page = IrideMp3Page.NowPlaying else openMenu()
    }
    SideEffect {
        bridgeState?.panelActive = page != IrideMp3Page.NowPlaying
        bridgeState?.mp3FullscreenActive = displayState.fullscreenActive
    }
    DisposableEffect(bridgeState) {
        onDispose {
            bridgeState?.miniPlayerAlpha = 1f
            bridgeState?.panelActive = false
            bridgeState?.mp3FullscreenActive = false
        }
    }
    DisposableEffect(displayState) {
        onDispose { displayState.resetFullscreen() }
    }

    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val sheetProgress = playerBottomSheetState.progress.coerceIn(0f, 1f)
        val artworkReveal = irideMp3ArtworkReveal(sheetProgress)
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val horizontalInsets = WindowInsets.navigationBarsIgnoringVisibility.union(WindowInsets.displayCutout)
        val leftInset = with(density) { horizontalInsets.getLeft(this, layoutDirection).toDp() }
        val rightInset = with(density) { horizontalInsets.getRight(this, layoutDirection).toDp() }
        val shellLeft = shellHorizontalPadding + leftInset
        val panelWidth = (maxWidth - shellLeft - shellHorizontalPadding - rightInset).coerceAtLeast(0.dp)
        val panelHeight = (maxHeight - inlineTopInset).coerceAtLeast(0.dp)
        val textScale = (panelWidth / 360.dp).coerceIn(0.90f, 1.1f)
        val topSpacing = minOf(32.dp, panelHeight * 0.05f)
        val bottomSpacing = maxOf(bottomInset, 20.dp).coerceAtMost(panelHeight)
        val availableHeight = (panelHeight - topSpacing - bottomSpacing).coerceAtLeast(0.dp)
        val preferredScreenHeight = panelWidth * 1.12f + 8.dp
        val screenHeight = minOf(preferredScreenHeight, availableHeight * 0.68f)
        val wheelTopSpacing = minOf(28.dp, availableHeight * .045f)
        val wheelHeight = (availableHeight - screenHeight - wheelTopSpacing).coerceAtLeast(0.dp)
        val wheelSize = minOf(216.dp, panelWidth * .56f, wheelHeight * .94f)
        val measuredWheel = IrideMp3WheelGeometry(wheelSize)
        var inlineWheel by remember { mutableStateOf(measuredWheel) }
        SideEffect { if (!displayState.fullscreenActive) inlineWheel = measuredWheel }
        val wheelGeometry = if (displayState.fullscreenActive) inlineWheel else measuredWheel
        val coverShape = irideSquircle(IrideCoverBorderRadius)
        val finish = ((sheetProgress - 0.5f) / 0.5f).coerceIn(0f, 1f)
        val dockBottomSpacing = (playerBottomSheetState.collapsedBound -
            IrideMiniPlayerHeight - FloatingBottomNavigationHeight).coerceAtLeast(0.dp)
        val dividerInSheet = playerBottomSheetState.value -
            (dockNavigationClearance ?: (dockBottomSpacing + FloatingBottomNavigationHeight))
        val scale = irideMp3ShellScale(sheetProgress)
        val deviceTop = IrideMiniPlayerHeight * (1f - finish)
        val screenBottom = deviceTop + (topSpacing + screenHeight) * scale
        val wheelTop = deviceTop + (topSpacing + screenHeight + wheelTopSpacing +
            (wheelHeight - wheelSize) / 2) * scale
        // The display stays behind the divider; the wheel uses the pill's outer mask instead.
        val clipRelease = ((dividerInSheet - screenBottom) /
            (wheelTop - screenBottom).coerceAtLeast(1.dp)).coerceIn(0f, 1f)
        val dockPhase = iridePlayerExpansionPhase(sheetProgress)
        val pillBottomSpacing = dockBottomSpacing * (1f - dockPhase)
        val pillBottom = playerBottomSheetState.value - pillBottomSpacing
        // Use the classic shell geometry to time the navigation exit independently of its offset.
        val navigationFade = ((pillBottom - screenBottom) /
            (wheelTop - screenBottom).coerceAtLeast(1.dp)).coerceIn(0f, 1f)
        SideEffect { bridgeState?.miniPlayerAlpha = 1f - navigationFade }
        val pillMask = rememberDeviceMatchedBottomPanelShape(
            horizontalPadding = irideBottomDockHorizontalInset() * (1f - dockPhase),
            additionalBottomSpacing = 0.dp,
            topRadius = IrideFolio.ControlsCornerRadius + (32.dp - IrideFolio.ControlsCornerRadius) * dockPhase,
            bottomSpacing = pillBottomSpacing,
            simpleOutline = true,
        )
        Box(Modifier.fillMaxSize().padding(top = inlineTopInset).then(modifier)) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = artworkReveal }.background(Color.Black))
            if (useCoverGradient) {
                Box(
                    Modifier.fillMaxSize().padding(bottom = bottomInset)
                        .graphicsLayer { alpha = artworkReveal },
                ) {
                    Mp3LyricsGradient(
                        mediaMetadata,
                        visible = coverVisible,
                        artworkUrl = artworkUrl,
                        backgroundPager = backgroundPager,
                    )
                }
            } else {
                Box(Modifier.fillMaxSize().padding(bottom = bottomInset)
                    .graphicsLayer { alpha = artworkReveal }
                    .mp3MatteSurface(IrideMp3BackgroundColor))
            }
            Column(
                Modifier.fillMaxSize()
                    .drawWithContent {
                        val outline = pillMask.createOutline(
                            Size(size.width, pillBottom.toPx().coerceIn(0f, size.height)),
                            layoutDirection,
                            this,
                        )
                        val mask = Path().apply { addOutline(outline) }
                        clipPath(mask) { this@drawWithContent.drawContent() }
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        translationY = deviceTop.toPx()
                    }
                    .padding(top = topSpacing, bottom = bottomSpacing)
            ) {
                Spacer(Modifier.height(screenHeight))
                BoxWithConstraints(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(top = wheelTopSpacing)
                        .graphicsLayer { alpha = wheelAlpha },
                    contentAlignment = Alignment.Center,
                ) {
                    IrideClickWheel(
                        isPlaying = isPlaying,
                        isShuffleActive = isShuffleActive,
                        repeatMode = repeatMode,
                        isMenuOpen = menuOpen,
                        onMenuClick = openMenu,
                        onMoveUp = { moveMenuSelection(-1) },
                        onMoveDown = { moveMenuSelection(1) },
                        isListenTogetherGuest = isListenTogetherGuest,
                        isMuted = isMuted,
                        onPlayPauseClick = onPlayPauseClick,
                        onPreviousClick = onPreviousClick,
                        onNextClick = onNextClick,
                        onRadioClick = onRadioClick,
                        onShuffleClick = onShuffleClick,
                        onRepeatClick = onRepeatClick,
                        onCenterClick = {
                            if (menuOpen) selectCategory(selectedItem) else onPlayPauseClick()
                        },
                        wheelSize = wheelGeometry.diameter,
                    )
                }
            }
        }
        if (displayState.fullscreenActive) {
            Box(Modifier.fillMaxSize().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            })
        }
        val frameWidth = (panelWidth - IrideMp3FrameHorizontalPadding * 2).coerceAtLeast(0.dp)
        IrideMp3DisplayHost(
            state = displayState,
            mediaId = mediaMetadata.id,
            inlineLeft = shellLeft + (panelWidth - frameWidth * scale) / 2,
            inlineTop = inlineTopInset + deviceTop + topSpacing * scale,
            inlineWidth = frameWidth,
            inlineHeight = screenHeight,
            inlineScale = scale,
            lyricsPage = lyricsPage,
            allowAutoHide = !lyricsPage || isPlaying,
            modifier = Modifier.drawWithContent {
                if (displayState.fullscreenActive) {
                    drawContent()
                } else {
                    val outline = pillMask.createOutline(
                        Size(panelWidth.toPx(), pillBottom.toPx().coerceIn(0f, panelHeight.toPx())),
                        layoutDirection,
                        this,
                    )
                    val mask = Path().apply {
                        addOutline(outline)
                        translate(Offset(shellLeft.toPx(), inlineTopInset.toPx()))
                    }
                    clipPath(mask) { this@drawWithContent.drawContent() }
                }
            },
            displayModifier = Modifier.drawWithContent {
                if (displayState.fullscreenActive) {
                    drawContent()
                } else {
                    val divider = ((dividerInSheet - deviceTop) / scale - topSpacing).toPx()
                    clipRect(bottom = (divider + (size.height - divider) * clipRelease).coerceIn(0f, size.height)) {
                        this@drawWithContent.drawContent()
                    }
                }
            },
        ) { presentation ->
            val displayMenu = LocalMenuState.current
            val onMoreClick = { showMoreMenu(displayMenu) }
            val expansion = presentation.expansion
            val controlsOpacity = presentation.controlsOpacity
            val frameInset = IrideMp3FrameInset * (1f - expansion)
            val viewportShape = irideSquircle(IrideCoverBorderRadius * (1f - expansion))
            val density = LocalDensity.current
            val safeBottom = with(density) { WindowInsets.displayCutout.getBottom(this).toDp() }
            val displayTextScale = textScale
            Box(
                Modifier.fillMaxSize()
                    .clip(IrideMp3FrameShape)
                    .background(if (useCoverGradient) Color.Transparent else Color.Black)
                    .border(
                        1.dp,
                        IrideMp3FrameBorderColor.copy(alpha = 1f - expansion),
                        IrideMp3FrameShape,
                    )
            ) {
                if (!useCoverGradient) {
                    TopScreenGradientBackground(
                        mediaMetadata = mediaMetadata,
                        playerBackground =
                            when (playerBackground) {
                                PlayerBackgroundStyle.DEFAULT,
                                PlayerBackgroundStyle.BLUR -> PlayerBackgroundStyle.GRADIENT
                                else -> playerBackground
                            },
                        emphasizeArtwork = true,
                        backgroundColor = IrideMp3BackgroundColor,
                        artworkGradientHeight = screenHeight,
                    )
                }
                IrideMp3DisplayLayout(
                    expansion = expansion,
                    modifier = Modifier.fillMaxSize().padding(frameInset),
                    reserveFooterWhenVisible = lyricsPage,
                    controlsOpacity = controlsOpacity,
                ) {
                    Column(Modifier.fillMaxSize()) {
                        if (page != IrideMp3Page.NowPlaying && page != IrideMp3Page.Queue) {
                            IrideMp3CurrentTrack(
                                metadata = videoState.audioMetadata ?: mediaMetadata,
                                remaining = (duration - position).coerceAtLeast(0),
                                textScale = displayTextScale,
                                selected = page == IrideMp3Page.Menu && selectedItem == 0,
                                onClick = {
                                    if (page == IrideMp3Page.Menu) selectCategory(0)
                                    else {
                                        page = IrideMp3Page.NowPlaying
                                        displayState.requestFullscreen(false)
                                    }
                                },
                            )
                            Spacer(Modifier.height(6.dp))
                        }
                        AnimatedContent(
                        targetState = page,
                        modifier =
                            Modifier.weight(1f).fillMaxWidth().clip(viewportShape).pointerInput(
                                displayState.fullscreenActive,
                                page,
                                isListenTogetherGuest,
                            ) {
                                if (displayState.fullscreenActive || page == IrideMp3Page.NowPlaying) return@pointerInput
                                val canSwipeLeft = page == IrideMp3Page.Menu
                                val canSwipeRight = page != IrideMp3Page.Menu
                                val threshold = maxOf(48.dp.toPx(), size.width * 0.20f)
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    var distance = Offset.Zero
                                    var horizontal = false
                                    while (true) {
                                        val change =
                                            awaitPointerEvent().changes.firstOrNull {
                                                it.id == down.id
                                            } ?: break
                                        if (change.isConsumed) break
                                        if (!change.pressed) {
                                            if (horizontal &&
                                                (canSwipeLeft && distance.x <= -threshold ||
                                                    canSwipeRight && distance.x >= threshold)
                                            ) {
                                                onDisplaySwipe(distance.x)
                                            }
                                            break
                                        }
                                        distance += change.positionChange()
                                        if (
                                            !horizontal &&
                                                distance.getDistance() >
                                                    viewConfiguration.touchSlop
                                        ) {
                                            if (abs(distance.x) < abs(distance.y) * 1.7f) break
                                            if (distance.x < 0f && !canSwipeLeft ||
                                                distance.x > 0f && !canSwipeRight
                                            ) break
                                            horizontal = true
                                        }
                                        if (horizontal) change.consume()
                                    }
                                }
                            },
                        transitionSpec = {
                            if (
                                simplifiedMotion ||
                                    displayState.fullscreenActive ||
                                    initialState == IrideMp3Page.Video ||
                                    targetState == IrideMp3Page.Video
                            ) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else if (
                                initialState == IrideMp3Page.Comments ||
                                    targetState == IrideMp3Page.Comments
                            ) {
                                val duration = IrideMotion.Short
                                (
                                    fadeIn(tween(duration, easing = IrideMotion.EaseOutQuart)) +
                                        slideInVertically(
                                            tween(duration, easing = IrideMotion.EaseOutQuart)
                                        ) { -it / 14 }
                                ) togetherWith (
                                    fadeOut(tween(duration, easing = IrideMotion.EaseOutQuart)) +
                                        slideOutVertically(
                                            tween(duration, easing = IrideMotion.EaseOutQuart)
                                        ) { -it / 14 }
                                )
                            } else {
                                fadeIn(
                                    tween(IrideMotion.Short, easing = IrideMotion.EaseOutQuart)
                                ) togetherWith fadeOut(
                                    tween(IrideMotion.Short, easing = IrideMotion.EaseOutQuart)
                                )
                            }
                        },
                        label = "mp3Page",
                    ) { displayedPage ->
                        when (displayedPage) {
                            IrideMp3Page.NowPlaying ->
                                IridePlayerCovers(
                                    metadata = mediaMetadata,
                                    currentArtwork = artworkUrl,
                                    duration = duration,
                                    shape = coverShape,
                                    playing = isPlaying,
                                    allowMotion = !simplifiedMotion,
                                    allowSwipe = !isListenTogetherGuest && sheetProgress >= .98f,
                                    playerBottomSheetState = playerBottomSheetState,
                                    onDismiss = onDismiss,
                                    onLongClick = onMoreClick,
                                    backgroundPager = backgroundPager,
                                    modifier = Modifier.fillMaxSize()
                                        .irideReportRect { bridgeState?.playerArt = it },
                                )
                            IrideMp3Page.Menu ->
                                IrideMp3Menu(
                                    mediaMetadata = mediaMetadata,
                                    remaining = (duration - position).coerceAtLeast(0),
                                    selectedItem = selectedItem,
                                    textScale = textScale,
                                    availableIndices = availableCategoryIndices,
                                    onSelect = ::selectCategory,
                                    showCurrentTrackEntry = false,
                                )
                            IrideMp3Page.Comments ->
                                CommentsPanel(
                                    mediaId = mediaMetadata.id,
                                    textScale = displayTextScale,
                                    onClose = openMenu,
                                    showHeader = false,
                                    textButtonColor = Color.White,
                                    iconButtonColor = Color.White,
                                )
                            IrideMp3Page.ListenTogether ->
                                ListenTogetherPanel(
                                    onClose = openMenu,
                                    onSettings = {
                                        page = IrideMp3Page.NowPlaying
                                        displayState.requestFullscreen(false)
                                        playerBottomSheetState.collapseSoft()
                                        navController.navigate("settings/integrations/listen_together") {
                                            launchSingleTop = true
                                        }
                                    },
                                )
                            IrideMp3Page.Queue ->
                                IrideMp3Queue(
                                    queueControls,
                                    duration - position,
                                    isListenTogetherGuest,
                                    playerBottomSheetState,
                                    navController = navController,
                                    onNowPlaying = {
                                        page = IrideMp3Page.NowPlaying
                                        displayState.requestFullscreen(false)
                                    },
                                    textScale = textScale,
                                )
                            IrideMp3Page.Lyrics ->
                                IrideMp3Lyrics(
                                    position = position,
                                    controller = lyricsControls,
                                    expansion = expansion,
                                    controlsOpacity = controlsOpacity,
                                    onOptions = {
                                        displayState.requestFullscreen(false)
                                        onLyricsOptions()
                                    },
                                    onKeepControlsVisible = {
                                        displayState.keepControlsVisible = it
                                    },
                                    onInteraction = displayState::revealControls,
                                    separateControls = true,
                                )
                            IrideMp3Page.Video ->
                                IrideMp3Video(
                                    metadata = mediaMetadata,
                                    duration = duration,
                                    isPlaying = isPlaying,
                                    isGuest = isListenTogetherGuest,
                                    onSeek = onSeek,
                                    fullscreen = displayState.fullscreen,
                                    onToggleControls = displayState::toggleControls,
                                    morphing = expansion > 0f && expansion < 1f,
                                    onLandscapeChanged = { videoLandscape = it },
                                )
                            IrideMp3Page.FindSimilar -> Unit
                        }
                    }
                    }
                    }
                    IrideFolioPlayerPanel(
                        expansion = expansion,
                        opacity = controlsOpacity,
                        revealOnPageTap = lyricsPage,
                        bottomInset = safeBottom,
                        onReveal = displayState::revealControls,
                        transportHeight = wheelGeometry.centerSize,
                        transport = {
                            IrideMp3Transport(
                                geometry = wheelGeometry,
                                isPlaying = isPlaying,
                                isGuest = isListenTogetherGuest,
                                isMuted = isMuted,
                                canSkipNext =
                                    videoConnection?.canSkipNext?.collectAsState()?.value ==
                                        true,
                                onPlayPause = onPlayPauseClick,
                                onPrevious = onPreviousClick,
                                onNext = onNextClick,
                            )
                        },
                        info = {
                            Column(
                                Modifier.fillMaxWidth()
                                    .padding(start = 6.dp, end = 6.dp, bottom = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement =
                                        androidx.compose.foundation.layout.Arrangement
                                            .SpaceBetween,
                                ) {
                                    val displayedPosition =
                                        dragFraction?.let { (duration * it).toLong() }
                                            ?: position
                                    listOf(
                                            makeTimeString(displayedPosition),
                                            makeTimeString(duration),
                                        )
                                        .forEach { time ->
                                            Text(
                                                text = time,
                                                color = Color.White.copy(alpha = 0.75f),
                                                fontFamily = IBMPlexMonoFontFamily,
                                                fontSize = (10 * displayTextScale).sp,
                                                lineHeight = (14 * displayTextScale).sp,
                                            )
                                        }
                                }
                                IrideMp3Progress(
                                    position = { position },
                                    duration = duration,
                                    dragFraction = dragFraction,
                                    enabled = !isListenTogetherGuest,
                                    onDragFraction = { dragFraction = it },
                                    onSeek = onSeek,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier =
                                            Modifier.weight(1f).irideReportRect {
                                                bridgeState?.playerInfo = it
                                            }
                                    ) {
                                        Text(
                                            text = mediaMetadata.title,
                                            color = Color.White,
                                            fontFamily = IBMPlexMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = (16 * displayTextScale).sp,
                                            lineHeight = (21 * displayTextScale).sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier =
                                                Modifier.basicMarquee(
                                                        iterations = 1,
                                                        initialDelayMillis = 2000,
                                                    )
                                                    .irideFolioCombinedClickable(
                                                        interactionSource =
                                                            remember {
                                                                MutableInteractionSource()
                                                            },
                                                        indication = null,
                                                        onClick = {},
                                                        onLongClick = onMoreClick,
                                                    ),
                                        )
                                        IrideArtistText(
                                            mediaMetadata = mediaMetadata,
                                            color = IrideArtistTextColor,
                                            fontSize = (12 * displayTextScale).sp,
                                            lineHeight = (16 * displayTextScale).sp,
                                            fontWeight = FontWeight.Normal,
                                            fontFamily = IBMPlexMonoFontFamily,
                                            onArtistClick = onArtistClick,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    IrideMp3InfoActions(
                                        isFavorite,
                                        onFavoriteClick,
                                        onMoreClick,
                                        simplifiedMotion,
                                        expansion = expansion,
                                        fullscreenAction =
                                            page == IrideMp3Page.Video ||
                                                page == IrideMp3Page.Lyrics,
                                        contextualIcon =
                                            when (page) {
                                                IrideMp3Page.Video,
                                                IrideMp3Page.Lyrics -> R.drawable.fullscreen
                                                else -> null
                                            },
                                        contextualDescription =
                                            stringResource(
                                                if (displayState.fullscreen)
                                                    R.string.mp3_exit_fullscreen
                                                else R.string.mp3_fullscreen
                                            ),
                                        onContextualClick = {
                                            when (page) {
                                                IrideMp3Page.Lyrics,
                                                IrideMp3Page.Video ->
                                                    displayState.requestFullscreen(
                                                        !displayState.fullscreen
                                                    )
                                                else -> Unit
                                            }
                                        },
                                    )
                                }
                            }
                        },
                    )
            }
        }
    }
}
