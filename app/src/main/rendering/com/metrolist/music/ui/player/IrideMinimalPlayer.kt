package com.metrolist.music.ui.player

import androidx.compose.ui.graphics.toArgb
import com.metrolist.music.ui.component.artistPortraitFadeIntoBackground
import com.metrolist.music.ui.component.artistPortraitFadeIntoPlayerControls
import com.metrolist.music.ui.component.irideArtistArtworkTint
import com.metrolist.music.ui.component.readableArtistArtworkPigment
import android.app.Activity
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.NavController
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.metrolist.music.R
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.ui.component.ArtistPhotoBlurEffects
import com.metrolist.music.ui.component.LocalBottomSheetPageState
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.EntrancePart
import com.metrolist.music.ui.component.IrideEntrance
import com.metrolist.music.ui.component.IrideMiniPlayerHeight
import com.metrolist.music.ui.component.IrideExpansionMotion
import com.metrolist.music.ui.component.FloatingBottomNavigationHeight
import com.metrolist.music.ui.component.FolioLowPerformanceSurfaceColor
import com.metrolist.music.ui.component.StarSoundFolio
import com.metrolist.music.ui.component.StarSoundFolioCompactControls
import com.metrolist.music.ui.component.SongMenuIconButton
import com.metrolist.music.ui.component.IrideOutlineIconButton
import com.metrolist.music.ui.component.IridePressEffect
import com.metrolist.music.ui.component.FrostBackdrop
import com.metrolist.music.constants.AiProviderKey
import com.metrolist.music.constants.DeeplApiKey
import com.metrolist.music.constants.OpenRouterApiKey
import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.get
import com.metrolist.music.ui.component.frostedNavigationSurface
import com.metrolist.music.ui.component.irideBottomDockHorizontalInset
import com.metrolist.music.ui.component.starSoundFolioPanelBorder
import com.metrolist.music.ui.component.recordFrostBackdrop
import com.metrolist.music.ui.component.rememberFrostBackdrop
import com.metrolist.music.ui.component.invalidateFrostOnChanges
import com.metrolist.music.ui.component.rememberIrideMinimalDockShape
import com.metrolist.music.ui.component.iridePlayerExpansionPhase
import com.metrolist.music.ui.menu.PlayerMenu
import com.metrolist.music.ui.menu.LyricsMenu
import com.metrolist.music.ui.screens.Screens
import com.metrolist.music.ui.utils.ShowMediaInfo
import com.metrolist.music.ui.utils.ShowOffsetDialog
import com.metrolist.music.viewmodels.LyricsViewModel
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.theme.SatoshiFontFamily
import com.metrolist.music.ui.theme.DmSansFontFamily
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.utils.makeTimeString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IrideMinimalPlayer(
    track: MediaMetadata,
    videoAudioTrack: MediaMetadata?,
    page: IrideMp3Page,
    onPageChange: (IrideMp3Page) -> Unit,
    cover: String?,
    backgroundTint: Color,
    sheetProgress: Float,
    position: () -> Long,
    duration: Long,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isGuest: Boolean,
    isMuted: Boolean,
    isShuffleActive: Boolean,
    repeatMode: Int,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFavorite: () -> Unit,
    onRadio: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onArtistClick: (String) -> Unit,
    onArtistSearch: (String) -> Unit,
    onSeek: (Float) -> Unit,
    onClose: () -> Unit,
    playerBottomSheetState: com.metrolist.music.ui.component.BottomSheetState,
    navController: NavController,
    onDismiss: (() -> Unit)? = null,
    dockMorphEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()
    val opening = rememberPlayerOpening(sheetProgress, reducedMotion)
    val backgroundPager = remember { Mp3BackgroundPager() }
    val artworkReveal = irideMp3ArtworkReveal(sheetProgress)
    val showCoverGradient = artworkReveal > 0f
    val menuOpen = page == IrideMp3Page.Menu
    var selectedMenuItem by rememberSaveable { mutableIntStateOf(0) }
    var immersive by remember { mutableStateOf(false) }
    var videoLandscape by remember { mutableStateOf(false) }
    val landscapeVideo = page == IrideMp3Page.Video && videoLandscape
    val landscapeProgress by animateFloatAsState(
        targetValue = if (landscapeVideo) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(IrideMotion.Short, easing = IrideMotion.EaseOutQuart),
        label = "minimalPlayerLandscapeVideo",
    )
    val portraitChrome = 1f - landscapeProgress
    var dragFraction by remember(track.id) { mutableStateOf<Float?>(null) }
    val expandScrubber = !reducedMotion
    val scrubExpansion by animateFloatAsState(
        targetValue = if (expandScrubber && dragFraction != null) 1f else 0f,
        animationSpec = if (expandScrubber) tween(220, easing = MinimalScrubEasing) else snap(),
        label = "minimalPlayerScrub",
    )
    val playerConnection = LocalPlayerConnection.current
    val radioActive = playerConnection?.service?.let { service ->
        val active by service.isAutoMixQueueActive.collectAsState()
        val automatic by service.isAutomaticRecommendations.collectAsState()
        active && !automatic
    } == true
    val artworkTrack = videoAudioTrack ?: track
    val menuState = LocalMenuState.current
    val playerMenuOpen = menuState.isVisible
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val currentSong = playerConnection?.currentSong?.collectAsState(initial = null)?.value
    val currentLyrics = playerConnection?.currentLyrics?.collectAsState(initial = null)?.value
    LaunchedEffect(playerConnection, page, track.id) {
        if (page == IrideMp3Page.Video) {
            playerConnection?.videoPlayback?.enterVideoMode(track)
        }
    }
    val lyricsViewModel: LyricsViewModel = hiltViewModel()
    val unavailableLyricsMediaId by lyricsViewModel.unavailableLyricsMediaId.collectAsState()
    val showLyricsEntry = unavailableLyricsMediaId != track.id
    val commentsModel: com.metrolist.music.viewmodels.CommentsViewModel = hiltViewModel()
    val emptyCommentsId by commentsModel.emptyVideoId.collectAsState()
    val commentsAvailable = emptyCommentsId != track.id
    LaunchedEffect(track.id) { commentsModel.loadComments(track.id) }
    val dockExpansionPhase = iridePlayerExpansionPhase(sheetProgress)
    val shellHorizontalInset = if (dockMorphEnabled) {
        irideBottomDockHorizontalInset() * (1f - dockExpansionPhase)
    } else 0.dp
    val dockBottomSpacing =
        (playerBottomSheetState.collapsedBound - IrideMiniPlayerHeight - FloatingBottomNavigationHeight)
            .coerceAtLeast(0.dp)
    val pillBottomSpacing = dockBottomSpacing * (1f - dockExpansionPhase)
    val pillBottom = playerBottomSheetState.value - pillBottomSpacing
    val pillMask = rememberIrideMinimalDockShape(shellHorizontalInset, pillBottomSpacing, sheetProgress)
    val playerShellLayoutDirection = LocalLayoutDirection.current
    val categories =
        listOf(
            IrideMp3Page.NowPlaying,
            IrideMp3Page.Queue,
            IrideMp3Page.Video,
            IrideMp3Page.Lyrics,
            IrideMp3Page.FindSimilar,
            IrideMp3Page.Comments,
        )
    val availableMenuIndices = IrideMp3MenuOrder.filter { index ->
        index in categories.indices && when (categories[index]) {
            IrideMp3Page.Lyrics -> showLyricsEntry
            IrideMp3Page.Comments -> commentsAvailable
            else -> true
        }
    }
    val queueControls = remember { IrideMp3QueueControls() }
    var queueFocusRequest by remember { mutableIntStateOf(0) }
    var coverSkip by remember { mutableStateOf<MinimalCoverSkip?>(null) }
    fun skipTrack(forward: Boolean, skip: () -> Unit) {
        queueFocusRequest++
        coverSkip = playerConnection?.player?.let { player ->
            val index = if (forward) player.nextMediaItemIndex else player.previousMediaItemIndex
            if (index in 0 until player.mediaItemCount) {
                MinimalCoverSkip(track.id, player.getMediaItemAt(index).mediaId, forward, SystemClock.uptimeMillis())
            } else null
        }
        skip()
    }
    val lyricsControls = remember { com.metrolist.music.ui.component.LyricsPillController() }
    val lyricsControlsTimeout = LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(
        LYRICS_CONTROLS_TIMEOUT_MS, containsIcons = true, containsText = true, containsControls = true,
    ) ?: LYRICS_CONTROLS_TIMEOUT_MS
    var lyricsPanelVisible by remember(track.id) { mutableStateOf(true) }
    var lyricsPanelTouching by remember(track.id) { mutableStateOf(false) }
    var keepLyricsPanelVisible by remember(track.id) { mutableStateOf(false) }
    var lyricsPanelInteraction by remember(track.id) { mutableIntStateOf(0) }
    val revealLyricsPanel: () -> Unit = {
        lyricsPanelVisible = true
        lyricsPanelInteraction++
    }
    val latestRevealLyricsPanel by rememberUpdatedState(revealLyricsPanel)

    LaunchedEffect(availableMenuIndices) {
        if (selectedMenuItem !in availableMenuIndices) {
            selectedMenuItem = availableMenuIndices.first()
        }
    }

    LaunchedEffect(track.id, page) {
        lyricsPanelVisible = true
        if (page != IrideMp3Page.Lyrics) keepLyricsPanelVisible = false
        else lyricsPanelInteraction++
    }
    LaunchedEffect(page, isPlaying) {
        if (page == IrideMp3Page.Lyrics && !isPlaying) revealLyricsPanel()
    }
    LaunchedEffect(
        page,
        lyricsPanelVisible,
        lyricsPanelInteraction,
        lyricsPanelTouching,
        keepLyricsPanelVisible,
        playerMenuOpen,
        isPlaying,
        playerBottomSheetState.isExpanded,
        lyricsControlsTimeout,
    ) {
        if (
            page != IrideMp3Page.Lyrics ||
                !playerBottomSheetState.isExpanded ||
                !isPlaying
        ) {
            return@LaunchedEffect
        }
        if (lyricsPanelVisible && !lyricsPanelTouching && !keepLyricsPanelVisible && !playerMenuOpen) {
            delay(lyricsControlsTimeout)
            lyricsPanelVisible = false
        }
    }

    val openPlayerMenu: () -> Unit = {
        menuState.show(anchored = true) {
            PlayerMenu(
                mediaMetadata = track,
                navController = navController,
                playerBottomSheetState = playerBottomSheetState,
                showDissolve = true,
                minimalPlayerMenu = true,
                onShowDetailsDialog = {
                    bottomSheetPageState.show { ShowMediaInfo(track.id) }
                },
                onDismiss = menuState::dismiss,
                onReturnToPlayer = {
                    onPageChange(IrideMp3Page.NowPlaying)
                    bottomSheetPageState.dismiss()
                    playerBottomSheetState.expandSoft()
                },
                onShowQueue = { onPageChange(IrideMp3Page.Queue) },
                onShowVideo = { onPageChange(IrideMp3Page.Video) },
                onShowLyrics = { onPageChange(IrideMp3Page.Lyrics) },
                onFindSimilar = {
                    val query =
                        (listOf(track.title) + track.artists.map { it.name }).joinToString(" ")
                    playerBottomSheetState.collapseSoft()
                    navController.navigate(Screens.Search.route) { launchSingleTop = true }
                    navController.currentBackStackEntry?.savedStateHandle?.set(
                        "playerSearchQuery",
                        query,
                    )
                },
                onShowComments = { onPageChange(IrideMp3Page.Comments) },
                isFullscreen = immersive,
                onToggleFullscreen = { immersive = !immersive },
                onClosePlayer = {
                    bottomSheetPageState.dismiss()
                    onClose()
                },
            )
        }
    }

    val openMenu: () -> Unit = {
        categories.indexOf(page).takeIf { it >= 0 }?.let { selectedMenuItem = it }
        onPageChange(IrideMp3Page.Menu)
    }

    fun moveMenuSelection(direction: Int) {
        val current = availableMenuIndices.indexOf(selectedMenuItem).coerceAtLeast(0)
        selectedMenuItem =
            availableMenuIndices[(current + direction + availableMenuIndices.size) % availableMenuIndices.size]
    }

    fun selectMenuItem(index: Int) {
        if (index !in availableMenuIndices) return
        selectedMenuItem = index
        if (categories[index] == IrideMp3Page.FindSimilar) {
            playerBottomSheetState.collapseSoft()
            navController.navigate(Screens.Search.route) { launchSingleTop = true }
            navController.currentBackStackEntry?.savedStateHandle?.set(
                "playerSearchQuery",
                (listOf(track.title) + track.artists.map { it.name }).joinToString(" "),
            )
        } else {
            onPageChange(categories[index])
        }
    }

    val showLyricsOptions: () -> Unit = {
        menuState.toggle(anchored = true) {
            LyricsMenu(
                lyricsProvider = { currentLyrics },
                songProvider = { currentSong?.song },
                mediaMetadataProvider = { track },
                onDismiss = menuState::dismiss,
                onShowOffsetDialog = {
                    bottomSheetPageState.show {
                        ShowOffsetDialog(songProvider = { currentSong?.song })
                    }
                },
            )
        }
    }

    if (page == IrideMp3Page.Video) {
        DisposableEffect(playerConnection) {
            onDispose { playerConnection?.videoPlayback?.leaveVideoMode() }
        }
    }
    BackHandler(enabled = !playerMenuOpen && (page != IrideMp3Page.NowPlaying || immersive)) {
        if (page == IrideMp3Page.Menu) {
            onPageChange(IrideMp3Page.NowPlaying)
        } else if (page != IrideMp3Page.NowPlaying) {
            openMenu()
        } else {
            immersive = false
        }
    }
    val hideSystemBars = immersive || landscapeVideo
    DisposableEffect(context, hideSystemBars) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val previousBehavior = controller?.systemBarsBehavior
        if (hideSystemBars && controller != null) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (hideSystemBars && controller != null) {
                controller.show(WindowInsetsCompat.Type.systemBars())
                previousBehavior?.let { controller.systemBarsBehavior = it }
            }
        }
    }

    val showArtwork = page == IrideMp3Page.NowPlaying
    val pageTransition = updateTransition(page, label = "minimalMp3Page")
    // Compose retains the last segment after its animations finish.
    val artworkFlight = !reducedMotion &&
        (pageTransition.currentState != page || pageTransition.isRunning) &&
        pageTransition.segment.isArtworkFlight()
    val menuProgress = pageTransition.animateFloat(
        transitionSpec = {
            if (!reducedMotion && isArtworkFlight()) {
                IrideExpansionMotion.menuFlightSpec(opening = targetState != IrideMp3Page.NowPlaying)
            } else {
                snap()
            }
        },
        label = "minimalPlayerMenu",
    ) { if (it == IrideMp3Page.NowPlaying) 0f else 1f }
    val menuContentAlpha = if (artworkFlight) IrideExpansionMotion.menuContentAlpha(menuProgress.value) else 1f
    val artworkClip = Modifier.graphicsLayer {
        val radius = MinimalCompactArtworkRadius * menuProgress.value
        shape = FolioShape(radius)
        clip = radius > 0.dp
    }
    val expandedBackgroundTint by animateColorAsState(
        targetValue =
            if (sheetProgress >= 1f) backgroundTint
            else IrideMp3BackgroundColor,
        animationSpec = tween(IrideMotion.Short, easing = IrideMotion.EaseOutQuart),
        label = "minimalPlayerExpandedBackgroundTint",
    )
    val artworkFinish = Modifier.artistPortraitFadeIntoBackground(
        fadeStart = .76f,
        fadeEnd = .98f,
        opacity = { 1f - menuProgress.value },
    )
    val lyricsPanelOpacity by animateFloatAsState(
        targetValue = if (page == IrideMp3Page.Lyrics && !lyricsPanelVisible) 0f else 1f,
        animationSpec = if (reducedMotion) snap() else tween(360, easing = lyricsControlsFade.easing),
        label = "minimalPlayerLyricsPanelOpacity",
    )
    val playbackControlsDescription = stringResource(R.string.mp3_playback_controls)
    var controlsPanelHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val menuBottomInset = with(density) { controlsPanelHeightPx.toDp() }
    val panelTravel = with(density) { 12.dp.roundToPx() }
    val useDockArtworkBlur = dockMorphEnabled && !reducedMotion
    val controlsBackdrop = rememberFrostBackdrop(
        backgroundColor = IrideMp3BackgroundColor,
        blurredScale = .65f,
        stableBlur = true,
    )
    // The lyrics buttons are inside controlsBackdrop. Sampling it there creates a layer cycle.
    val lyricsBackdrop = rememberFrostBackdrop(
        backgroundColor = IrideMp3BackgroundColor,
        blurredScale = .65f,
        stableBlur = true,
    )
    val showArtist: (String) -> Unit = {
        immersive = false
        onArtistClick(it)
    }
    val searchArtist: (String) -> Unit = {
        immersive = false
        onArtistSearch(it)
    }
    SharedTransitionLayout(
        modifier = modifier.fillMaxSize()
            .drawWithContent {
                if (!dockMorphEnabled) {
                    drawContent()
                    return@drawWithContent
                }
                val inset = shellHorizontalInset.toPx().coerceIn(0f, size.width / 2f)
                val outline = pillMask.createOutline(
                    Size(size.width - 2f * inset, pillBottom.toPx().coerceIn(0f, size.height)),
                    playerShellLayoutDirection,
                    this,
                )
                val mask = Path().apply {
                    addOutline(outline)
                    translate(Offset(inset, 0f))
                }
                clipPath(mask) { this@drawWithContent.drawContent() }
            },
    ) {
        val sharedTrack = this
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val artworkBlur = if (useDockArtworkBlur) {
                val radius = with(density) { (minOf(maxWidth, maxHeight * .66f) * .22f).toPx() }
                if (radius > 0f) remember(radius) { ArtistPhotoBlurEffects(radius) } else null
            } else null
            val artworkScale = if (dockMorphEnabled && maxWidth > 0.dp) {
                ((maxWidth - shellHorizontalInset * 2) / maxWidth).coerceIn(0f, 1f)
            } else 1f
            val safeTop = WindowInsets.safeDrawing.union(WindowInsets.statusBarsIgnoringVisibility)
                .asPaddingValues().calculateTopPadding()
            val wheelSize = minOf(maxWidth * 0.535f, maxHeight * 0.29f, 226.dp)
            val bottomSpacing = minOf(maxHeight * 0.033f, 34.dp)
            val menuTopSpacing = maxOf(32.dp, safeTop + 8.dp)
            val menuScreenWidth = (maxWidth - IrideMp3FrameHorizontalPadding * 2).coerceAtLeast(0.dp)
            val menuTextScale = (menuScreenWidth / 360.dp).coerceIn(.90f, 1.1f)
            val compactArtworkSize = (maxWidth * .164f).coerceIn(48.dp, 68.dp)
            val compactHeaderTop = (maxHeight * .1075f - menuTopSpacing - 1.dp).coerceAtLeast(0.dp)
            val finish = irideMp3ShellFinish(sheetProgress)
            val scale = irideMp3ShellScale(sheetProgress)
            val deviceTop = IrideMiniPlayerHeight * (1f - finish)
            val sharedArtworkEnabled = !reducedMotion && playerBottomSheetState.isExpanded
            val animateTrackChanges = !reducedMotion && playerBottomSheetState.isExpanded && !artworkFlight
            val artworkAlignment = BiasAlignment(0f, -1f + menuProgress.value)
            val chromeLayout = Modifier.fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    translationY = deviceTop.toPx()
                }
                .windowInsetsPadding(
                    WindowInsets.safeDrawing
                        .union(WindowInsets.navigationBarsIgnoringVisibility)
                        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                )
                .padding(bottom = bottomSpacing * portraitChrome)

            // Capture the active page and its background before drawing any glass controls.
            Box(
                Modifier.matchParentSize().recordFrostBackdrop(
                    controlsBackdrop,
                    enabled = (controlsBackdrop?.recordingRequests ?: 0) > 0,
                    trackScroll = true,
                ),
            ) {
                if (!dockMorphEnabled) {
                    Box(
                        Modifier.matchParentSize()
                            .background(if (showCoverGradient) IrideMp3BackgroundColor else expandedBackgroundTint),
                    )
                }
                Box(
                    Modifier.matchParentSize()
                        .recordFrostBackdrop(
                            lyricsBackdrop,
                            enabled = (lyricsBackdrop?.recordingRequests ?: 0) > 0,
                        )
                        .padding(horizontal = shellHorizontalInset)
                        .invalidateFrostOnChanges { artworkReveal }
                        .graphicsLayer { alpha = artworkReveal },
                ) {
                    Mp3LyricsGradient(
                        artworkTrack,
                        visible = showCoverGradient,
                        artworkUrl = cover,
                        backgroundPager = backgroundPager,
                        renderScale = .5f,
                    )
                }
                if (landscapeProgress > 0f) {
                    Box(
                        Modifier.matchParentSize()
                            .invalidateFrostOnChanges { landscapeProgress }
                            .graphicsLayer { alpha = landscapeProgress }
                            .background(Color.Black),
                    )
                }
                pageTransition.AnimatedVisibility(
                    visible = { it == IrideMp3Page.NowPlaying },
                    modifier = Modifier.fillMaxWidth().fillMaxHeight(.66f),
                    enter = EnterTransition.None,
                    exit = ExitTransition.None,
                ) {
                    IridePlayerCovers(
                        metadata = track,
                        currentArtwork = cover,
                        duration = duration,
                        shape = RectangleShape,
                        playing = isPlaying,
                        allowMotion = showArtwork && !artworkFlight && !reducedMotion && playerBottomSheetState.isExpanded,
                        allowSwipe = showArtwork && !isGuest && playerBottomSheetState.isExpanded,
                        playerBottomSheetState = playerBottomSheetState,
                        onDismiss = onDismiss,
                        backgroundPager = backgroundPager,
                        animateTrackChanges = showArtwork && animateTrackChanges,
                        parallaxEnabled = !reducedMotion,
                        progressiveArtwork = true,
                        skipForward = { from, to ->
                            coverSkip?.takeIf {
                                it.from == from && it.to == to && SystemClock.uptimeMillis() - it.requestedAt < 2_500L
                            }?.forward
                        },
                        alignment = artworkAlignment,
                        modifier = Modifier.fillMaxSize()
                            .invalidateFrostOnChanges {
                                menuProgress.value
                                if (useDockArtworkBlur) playerBottomSheetState.progress
                            }
                            .then(sharedTrack.sharedArtwork(this, sharedArtworkEnabled))
                            .graphicsLayer {
                                scaleX = artworkScale * (opening?.coverScale ?: 1f)
                                scaleY = scaleX
                                transformOrigin = TransformOrigin(0.5f, 0f)
                                // Keep the sharp cover opaque until the closing blur begins.
                                val coverReveal = if (useDockArtworkBlur) {
                                    IrideExpansionMotion.smoothstep(
                                        IrideMp3ArtworkRevealStart, .50f, playerBottomSheetState.progress,
                                    )
                                } else artworkReveal
                                alpha = coverReveal
                                renderEffect = if (coverReveal > 0f) artworkBlur?.at(1f - coverReveal) else null
                            }
                            .then(artworkClip)
                            .then(artworkFinish),
                    )
                }
                Column(
                    chromeLayout
                        .padding(
                            top = menuTopSpacing * portraitChrome,
                            start = IrideMp3FrameHorizontalPadding * portraitChrome,
                            end = IrideMp3FrameHorizontalPadding * portraitChrome,
                        ),
                ) {
                    pageTransition.AnimatedVisibility(
                        visible = { it != IrideMp3Page.NowPlaying },
                        enter = EnterTransition.None,
                        exit = if (reducedMotion) ExitTransition.None else minimalPageExit,
                    ) {
                        if (portraitChrome > 0f) {
                            IrideMinimalCompactArtwork(
                                track = artworkTrack,
                                artworkUrl = cover ?: artworkTrack.thumbnailUrl,
                                artworkSize = compactArtworkSize,
                                artworkAlignment = artworkAlignment,
                                animateTrackChanges = animateTrackChanges,
                                instantArtwork = page == IrideMp3Page.Video,
                                topPadding = compactHeaderTop + 1.dp,
                                modifier = Modifier.layout { measurable, constraints ->
                                    val header = measurable.measure(constraints)
                                    layout(header.width, (header.height * portraitChrome).roundToInt()) {
                                        header.placeRelative(0, 0)
                                    }
                                },
                                artworkModifier = sharedTrack.sharedArtwork(
                                    this,
                                    sharedArtworkEnabled,
                                ).then(artworkClip).then(artworkFinish).graphicsLayer { alpha = portraitChrome },
                                selected = menuOpen && selectedMenuItem == 0,
                                onClick = { selectMenuItem(0) },
                            )
                        }
                    }

                    pageTransition.AnimatedContent(
                        modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
                        transitionSpec = {
                            if (reducedMotion) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else if (isArtworkFlight()) {
                                EnterTransition.None togetherWith
                                    if (targetState == IrideMp3Page.NowPlaying) minimalPageExit else ExitTransition.None
                            } else {
                                val offset = if (targetState == IrideMp3Page.Menu) -panelTravel else panelTravel
                                val enter = fadeIn(tween(190, easing = IrideEntrance.easing)) +
                                    slideInVertically(tween(225, easing = IrideEntrance.easing)) { offset }
                                val exit = fadeOut(tween(120, easing = IrideEntrance.easing)) +
                                    slideOutVertically(tween(135, easing = IrideEntrance.easing)) { -offset / 2 }
                                enter togetherWith exit
                            }
                        },
                    ) { displayedPage ->
                        val pageModifier = when (displayedPage) {
                            IrideMp3Page.Menu, IrideMp3Page.Queue -> Modifier.padding(bottom = menuBottomInset)
                            IrideMp3Page.Video -> Modifier.padding(bottom = menuBottomInset * portraitChrome)
                            IrideMp3Page.Lyrics, IrideMp3Page.Comments -> Modifier.artistPortraitFadeIntoPlayerControls(
                                controlsHeightPx = controlsPanelHeightPx,
                                fadeHeightPx = controlsPanelHeightPx * .25f,
                                opacity = { lyricsPanelOpacity },
                            )
                            else -> Modifier
                        }
                        Box(
                            Modifier.fillMaxSize().then(pageModifier).graphicsLayer {
                                alpha = if (artworkFlight && !showArtwork) menuContentAlpha else 1f
                            },
                        ) {
                            when (displayedPage) {
                                IrideMp3Page.NowPlaying,
                                IrideMp3Page.ListenTogether,
                                IrideMp3Page.FindSimilar -> Unit
                                IrideMp3Page.Menu -> IrideMp3Menu(
                                    mediaMetadata = track,
                                    remaining = 0L,
                                    selectedItem = selectedMenuItem,
                                    textScale = menuTextScale,
                                    availableIndices = availableMenuIndices,
                                    onSelect = ::selectMenuItem,
                                    minimal = true,
                                    minimalArtworkSize = compactArtworkSize,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                                IrideMp3Page.Queue -> IrideMp3Queue(
                                    controls = queueControls,
                                    remaining = 0L,
                                    isGuest = isGuest,
                                    sheetState = playerBottomSheetState,
                                    navController = navController,
                                    onNowPlaying = { onPageChange(IrideMp3Page.NowPlaying) },
                                    textScale = menuTextScale,
                                    showCurrentTrackHeader = false,
                                    active = page == IrideMp3Page.Queue && playerBottomSheetState.isExpanded,
                                    focusRequest = queueFocusRequest,
                                )
                                IrideMp3Page.Video -> IrideMp3Video(
                                    metadata = track,
                                    duration = duration,
                                    isPlaying = isPlaying,
                                    isGuest = isGuest,
                                    onSeek = onSeek,
                                    fullscreen = immersive,
                                    onToggleControls = { immersive = !immersive },
                                    morphing = false,
                                    usePlayerBackground = true,
                                    onLandscapeChanged = { videoLandscape = it },
                                    allowScreenRotation = playerBottomSheetState.isExpanded,
                                )
                                IrideMp3Page.Lyrics -> {
                                    val lyricsGestures = Modifier.pointerInput(track.id) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(
                                                requireUnconsumed = false,
                                                pass = PointerEventPass.Initial,
                                            )
                                            val revealOnly = !lyricsPanelVisible
                                            var isTap = true
                                            lyricsPanelTouching = true
                                            try {
                                                do {
                                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                                    val change = event.changes.firstOrNull { it.id == down.id }
                                                    if (event.changes.size != 1 || change == null ||
                                                        (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                                                    ) {
                                                        isTap = false
                                                    }
                                                    // Cancel the line click before its release reaches combinedClickable.
                                                    if (revealOnly && isTap && change != null && !change.pressed) {
                                                        change.consume()
                                                    }
                                                } while (event.changes.any { it.pressed })
                                                if (isTap) latestRevealLyricsPanel()
                                                else lyricsPanelInteraction++
                                            } finally {
                                                lyricsPanelTouching = false
                                            }
                                        }
                                    }
                                    IrideMp3Lyrics(
                                        lyricsGestures = lyricsGestures,
                                        position = position(),
                                        controller = lyricsControls,
                                        expansion = 0f,
                                        controlsOpacity = lyricsPanelOpacity,
                                        onOptions = showLyricsOptions,
                                        playerBackdrop = lyricsBackdrop,
                                        onTranslate = {
                                            val settings = context.dataStore
                                            val key = if (settings[AiProviderKey] == "DeepL") DeeplApiKey else OpenRouterApiKey
                                            if (!lyricsControls.hasTranslations && settings[key].isNullOrBlank()) {
                                                playerBottomSheetState.collapseSoft()
                                                navController.navigate(AppRoutes.SettingsAi) { launchSingleTop = true }
                                            } else lyricsControls.translateAction()
                                        },
                                        onKeepControlsVisible = { keepLyricsPanelVisible = it },
                                        onInteraction = revealLyricsPanel,
                                        usePlayerBackground = true,
                                        fullscreen = !lyricsPanelVisible,
                                        rubberBandScroll = true,
                                    )
                                }
                                IrideMp3Page.Comments -> CommentsPanel(
                                    mediaId = track.id,
                                    commentsViewModel = commentsModel,
                                    onClose = openMenu,
                                    textButtonColor = Color.White,
                                    iconButtonColor = Color.White,
                                    textScale = menuTextScale,
                                    showHeader = false,
                                    minimalPlayer = true,
                                )
                            }
                        }
                    }
                }
            }

            Box(chromeLayout) {
                if (portraitChrome > 0f) {
                    // Keep the gaps between controls in the same hit area as the buttons.
                    val controlsHitArea = if (
                        page == IrideMp3Page.Lyrics && (lyricsPanelVisible || lyricsPanelOpacity > 0f)
                    ) {
                        Modifier.pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) awaitPointerEvent(PointerEventPass.Final)
                            }
                        }
                    } else Modifier
                    Box(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .graphicsLayer { alpha = portraitChrome }
                            .then(controlsHitArea),
                    ) {
                        Column(
                            Modifier.fillMaxWidth()
                                .graphicsLayer {
                                    alpha = lyricsPanelOpacity
                                    translationY = panelTravel * (1f - lyricsPanelOpacity)
                                }
                                .then(
                                    if (page == IrideMp3Page.Lyrics && !lyricsPanelVisible) {
                                        Modifier.clearAndSetSemantics {}
                                    } else Modifier,
                                )
                                .padding(horizontal = IrideMp3FrameHorizontalPadding),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Column(
                                Modifier.onSizeChanged { controlsPanelHeightPx = it.height },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Column(opening?.layer(2, EntrancePart.Controls) ?: Modifier) {
                                    key(track.id) {
                                        IrideMp3Progress(
                                            position = position,
                                            duration = duration,
                                            dragFraction = dragFraction,
                                            enabled = !isGuest,
                                            onDragFraction = { dragFraction = it },
                                            onSeek = onSeek,
                                            touchTargetHeight = 24.dp,
                                            minimalExpansion = scrubExpansion,
                                            expandMinimalTrack = expandScrubber,
                                        )
                                    }
                                    Row(
                                        Modifier.fillMaxWidth().offset(y = 3.dp * scrubExpansion),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        val readTime = { dragFraction?.let { (duration * it).toLong() } ?: position() }
                                        MinimalTime(readTime, scrubExpansion)
                                        MinimalTime({ duration - readTime() }, scrubExpansion, remaining = true)
                                    }
                                }
                                Box(
                                    Modifier.padding(top = 12.dp)
                                        .then(opening?.layer(3, EntrancePart.Controls) ?: Modifier),
                                ) {
                                    IrideClickWheel(
                                        isPlaying = isPlaying,
                                        isShuffleActive = isShuffleActive,
                                        repeatMode = repeatMode,
                                        isMenuOpen = menuOpen,
                                        onMenuClick = openMenu,
                                        onMoveUp = { moveMenuSelection(-1) },
                                        onMoveDown = { moveMenuSelection(1) },
                                        isListenTogetherGuest = isGuest,
                                        isMuted = isMuted,
                                        onPlayPauseClick = onPlayPause,
                                        onPreviousClick = { skipTrack(forward = false, onPrevious) },
                                        onNextClick = { skipTrack(forward = true, onNext) },
                                        onRadioClick = onRadio,
                                        onShuffleClick = onShuffle,
                                        onRepeatClick = onRepeat,
                                        onCenterClick = {
                                            if (menuOpen) selectMenuItem(selectedMenuItem) else onPlayPause()
                                        },
                                        wheelSize = wheelSize,
                                        minimal = true,
                                        minimalBackdrop = controlsBackdrop,
                                        isRadioActive = radioActive,
                                    )
                                }
                            }
                        }
                        if (page == IrideMp3Page.Lyrics && !lyricsPanelVisible) {
                            Box(
                                Modifier.matchParentSize()
                                    .semantics { contentDescription = playbackControlsDescription }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = latestRevealLyricsPanel,
                                    ),
                            )
                        }
                    }
                    for (compact in listOf(false, true)) {
                        pageTransition.AnimatedVisibility(
                            visible = { (it != IrideMp3Page.NowPlaying) == compact },
                            modifier = Modifier.align(if (compact) Alignment.TopCenter else Alignment.BottomCenter)
                                .offset(y = if (compact) menuTopSpacing + compactHeaderTop + 1.dp else -menuBottomInset)
                                .fillMaxWidth(),
                            enter = if (reducedMotion) EnterTransition.None else minimalHeaderEnter,
                            exit = if (reducedMotion) ExitTransition.None else minimalHeaderExit,
                        ) {
                            val returnToArtwork: (String) -> Unit = { selectMenuItem(0) }
                            Row(
                                Modifier.fillMaxWidth()
                                    .padding(horizontal = IrideMp3FrameHorizontalPadding)
                                    .padding(start = if (compact) compactArtworkSize + 12.dp else 0.dp)
                                    .heightIn(min = if (compact) compactArtworkSize else 45.dp)
                                    .then(if (compact) Modifier else opening?.layer(1, EntrancePart.Heading) ?: Modifier)
                                    .graphicsLayer { alpha = portraitChrome * if (compact) 1f else artworkReveal }
                                    .then(if (compact == showArtwork) Modifier.clearAndSetSemantics {} else Modifier),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                MinimalTrackInfo(
                                    track = if (compact) artworkTrack else track,
                                    compact = compact,
                                    textScale = menuTextScale,
                                    marquee = compact && !reducedMotion,
                                    onArtistClick = if (compact) returnToArtwork else showArtist,
                                    onArtistSearch = if (compact) returnToArtwork else searchArtist,
                                    modifier = Modifier.weight(1f),
                                )
                                MinimalTrackActions(isFavorite, controlsBackdrop, onFavorite, openPlayerMenu)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IrideMinimalCompactArtwork(
    track: MediaMetadata,
    artworkUrl: String?,
    artworkSize: Dp,
    artworkAlignment: Alignment,
    animateTrackChanges: Boolean,
    instantArtwork: Boolean,
    topPadding: Dp,
    artworkModifier: Modifier,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth()
            .padding(top = topPadding, bottom = 8.dp)
            .selectable(selected = selected, role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        key(track.id.takeIf { instantArtwork }) {
            IridePlayerCovers(
                metadata = track,
                currentArtwork = artworkUrl,
                duration = 0L,
                shape = IrideMinimalCompactArtworkShape,
                artworkBorderColor = IrideMinimalCompactArtworkBorder,
                playing = false,
                allowMotion = false,
                allowSwipe = false,
                animateTrackChanges = animateTrackChanges && !instantArtwork,
                progressiveArtwork = true,
                alignment = artworkAlignment,
                modifier = Modifier.size(artworkSize).then(artworkModifier)
                    .clickable(role = Role.Button, onClick = onClick),
            )
        }
    }
}

@Composable
private fun MinimalTrackInfo(
    track: MediaMetadata,
    compact: Boolean,
    textScale: Float,
    marquee: Boolean,
    onArtistClick: (String) -> Unit,
    onArtistSearch: (String) -> Unit,
    modifier: Modifier,
) {
    val fontFamily = if (compact) IBMPlexMonoFontFamily else SatoshiFontFamily
    Column(modifier) {
        Text(
            text = track.title,
            color = Color.White,
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) (17 * textScale).sp else 21.sp,
            lineHeight = if (compact) (20 * textScale).sp else 26.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = (if (marquee) Modifier.basicMarquee().fillMaxWidth() else Modifier).offset(y = (-2).dp),
        )
        IrideArtistText(
            mediaMetadata = track,
            color = MinimalSecondary,
            fontFamily = fontFamily,
            fontWeight = if (compact) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = if (compact) (13 * textScale).sp else 16.sp,
            lineHeight = if (compact) (15 * textScale).sp else 22.sp,
            onArtistClick = onArtistClick,
            onArtistSearch = onArtistSearch,
        )
    }
}

@Composable
internal fun Modifier.irideMinimalPlayerControlSurface(backdrop: FrostBackdrop?, shape: Shape): Modifier =
    frostedNavigationSurface(
        backdrop = backdrop,
        surface = if (backdrop == null) FolioLowPerformanceSurfaceColor else Color.White,
        shape = shape,
        surfaceAlpha = if (backdrop == null) 1f else .09f,
        observeBackdrop = true,
        opaqueBackground = false,
        lowPerformanceSurface = FolioLowPerformanceSurfaceColor,
    ).starSoundFolioPanelBorder(shape)

@Composable
private fun MinimalTrackActions(
    isFavorite: Boolean,
    backdrop: FrostBackdrop?,
    onFavorite: () -> Unit,
    onMore: () -> Unit,
) {
    Row(
        modifier = Modifier.irideMinimalPlayerControlSurface(backdrop, StarSoundFolio.ControlsShape).padding(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StarSoundFolioCompactControls(normalizeHeaderActionIcons = true) {
            CompositionLocalProvider(
                LocalMinimumInteractiveComponentSize provides 0.dp,
                LocalRippleConfiguration provides null,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IrideMinimalFavoriteButton(isFavorite, onFavorite)
                    SongMenuIconButton(
                        onClick = onMore,
                        modifier = Modifier.size(StarSoundFolio.ControlsTouchTargetSize),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.more_vert),
                            contentDescription = stringResource(R.string.mp3_more),
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun IrideMinimalFavoriteButton(
    isFavorite: Boolean,
    onFavorite: () -> Unit,
    tint: Color = Color.White,
    size: Dp = StarSoundFolio.ControlsTouchTargetSize,
    iconSize: Dp = 20.dp,
) {
    IrideOutlineIconButton(
        onClick = onFavorite,
        icon = if (isFavorite) R.drawable.ic_widget_star_nav else R.drawable.ic_widget_star_outline_nav,
        contentDescription = stringResource(
            if (isFavorite) R.string.mp3_remove_favorite else R.string.mp3_add_favorite,
        ),
        tint = tint,
        size = size,
        iconSize = iconSize,
        pressEffect = IridePressEffect.Punch,
    )
}

private fun Transition.Segment<IrideMp3Page>.isArtworkFlight(): Boolean =
    (initialState == IrideMp3Page.NowPlaying) != (targetState == IrideMp3Page.NowPlaying)

private val minimalPageExit = fadeOut(tween(durationMillis = 140, delayMillis = 170, easing = IrideEntrance.easing))
private val minimalHeaderEnter = fadeIn(tween(durationMillis = 220, delayMillis = 120, easing = IrideEntrance.easing)) +
    slideInVertically(tween(220, delayMillis = 120, easing = IrideEntrance.easing)) { it / 7 }
private val minimalHeaderExit = fadeOut(tween(durationMillis = 180, easing = IrideEntrance.easing))

@Composable
private fun SharedTransitionScope.sharedArtwork(
    visibility: AnimatedVisibilityScope,
    enabled: Boolean,
): Modifier {
    if (!enabled) return Modifier
    return Modifier.sharedElement(
        sharedContentState = rememberSharedContentState("minimalPlayerArtwork"),
        animatedVisibilityScope = visibility,
        boundsTransform = { from, to ->
            IrideExpansionMotion.menuFlightSpec(opening = to.height < from.height)
        },
        zIndexInOverlay = 1f,
    )
}

@Composable
internal fun rememberIrideMinimalPlayerTint(url: String?, fallbackUrl: String? = null): Color {
    val context = LocalContext.current
    var tintArgb by rememberSaveable { mutableIntStateOf(Color.Black.toArgb()) }
    LaunchedEffect(url, fallbackUrl, context) {
        val bitmap = loadPlayerArtworkBitmap(context, url, fallbackUrl) ?: return@LaunchedEffect
        val extractedArgb = withContext(Dispatchers.Default) {
            runCatching { readableArtistArtworkPigment(bitmap.irideArtistArtworkTint(1f).toArgb()) }.getOrNull()
        } ?: return@LaunchedEffect
        tintArgb = extractedArgb
    }
    return animateColorAsState(
        targetValue = Color(tintArgb),
        animationSpec = tween(700),
        label = "minimalPlayerBackgroundTint",
    ).value
}

@Composable
private fun MinimalTime(position: () -> Long, scrubExpansion: Float, remaining: Boolean = false) {
    val anchoredRight = remaining != (LocalLayoutDirection.current == LayoutDirection.Rtl)
    Text(
        (if (remaining) "-" else "") + makeTimeString(position().coerceAtLeast(0)),
        style = MaterialTheme.typography.labelSmall,
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.Medium,
        color = lerp(MinimalSecondary, Color.White, scrubExpansion),
        modifier = Modifier.graphicsLayer {
            val scale = 1f + .28f * scrubExpansion
            scaleX = scale
            scaleY = scale
            translationX = MinimalProgressSideExpansion.toPx() * scrubExpansion * if (anchoredRight) 1f else -1f
            transformOrigin = TransformOrigin(if (anchoredRight) 1f else 0f, 0f)
        },
    )
}

private val MinimalSecondary = Color.White.copy(alpha = 0.56f)
private data class MinimalCoverSkip(val from: String, val to: String, val forward: Boolean, val requestedAt: Long)
private val MinimalCompactArtworkRadius = 8.dp
internal val IrideMinimalCompactArtworkShape = FolioShape(MinimalCompactArtworkRadius)
internal val IrideMinimalCompactArtworkBorder = Color.White.copy(alpha = .20f)
private val MinimalScrubEasing = CubicBezierEasing(0.5f, 0.2f, 0.4f, 1f)

