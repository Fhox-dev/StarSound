/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.player

import com.metrolist.music.navigation.AppRoutes
import androidx.compose.foundation.shape.CircleShape

import com.metrolist.music.ui.component.LocalFloatingPanelAppearance
import com.metrolist.music.ui.component.irideBottomDockHorizontalInset
import com.metrolist.music.ui.component.iridePlayerExpansionPhase
import com.metrolist.music.ui.component.iridePlayerPanelCornerRadius

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.view.WindowManager
import com.metrolist.music.ui.component.StarSoundFolio
import com.metrolist.music.ui.component.StarSoundFolioToast as Toast
import com.metrolist.music.ui.component.iridePunchScale
import com.metrolist.music.ui.component.rememberIridePunchAnimation
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Spring
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import com.metrolist.music.ui.component.starSoundFolioCombinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import com.metrolist.music.ui.theme.FolioShape
import sv.lib.squircleshape.SquircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import com.metrolist.music.ui.component.IrideArtworkPlaceholderColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment as UiAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import java.net.URLEncoder
import androidx.navigation.NavController
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import com.metrolist.music.LocalDatabase
import com.metrolist.music.LocalDownloadUtil
import com.metrolist.music.LocalListenTogetherManager
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.BetterGradientSmoothTransitionKey
import com.metrolist.music.constants.CropAlbumArtKey
import com.metrolist.music.constants.DarkModeKey
import com.metrolist.music.constants.HidePlayerThumbnailKey
import com.metrolist.music.constants.HideStatusBarOnFullscreenKey
import com.metrolist.music.constants.KeepScreenOn
import com.metrolist.music.constants.PlayerBackgroundStyle
import com.metrolist.music.constants.PlayerBackgroundStyleKey
import com.metrolist.music.constants.PlayerButtonsStyle
import com.metrolist.music.constants.PlayerButtonsStyleKey
import com.metrolist.music.constants.CurtainCornerRevealHeight
import com.metrolist.music.constants.MiniPlayerHeight
import com.metrolist.music.constants.PlayerHorizontalPadding
import com.metrolist.music.constants.SliderStyle
import com.metrolist.music.constants.SliderStyleKey
import com.metrolist.music.constants.SquigglySliderKey
import com.metrolist.music.constants.ThumbnailCarouselModeKey
import com.metrolist.music.constants.irideArtworkBorderWidth
import com.metrolist.music.extensions.togglePlayPause
import com.metrolist.music.extensions.toggleRepeatMode
import com.metrolist.music.extensions.metadata
import com.metrolist.music.listentogether.RoomRole
import com.metrolist.music.lyrics.LyricsDebugLog
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.playback.PlayerConnection
import com.metrolist.music.ui.component.AnimatedAlbumGradientBackground
import com.metrolist.music.ui.component.BetterAnimatedGradientBackground
import com.metrolist.music.ui.component.irideBackgroundGrain
import com.metrolist.music.ui.component.BottomSheet
import com.metrolist.music.ui.component.BottomSheetState
import com.metrolist.music.ui.component.LocalBottomSheetPageState
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.observeSongMenuAnchor
import com.metrolist.music.ui.component.Lyrics
import com.metrolist.music.ui.component.LyricsPillController
import com.metrolist.music.ui.component.PillPlayerRow
import com.metrolist.music.ui.component.PillProgressState
import com.metrolist.music.ui.component.placeholderMediaMetadata
import com.metrolist.music.ui.component.IrideMiniPlayerPreview
import com.metrolist.music.ui.component.IrideMiniPlayerHeight
import com.metrolist.music.utils.MiniPlayerSnapshotStore
import com.metrolist.music.ui.component.PlayerSliderTrack
import com.metrolist.music.ui.component.SquigglySlider
import com.metrolist.music.ui.component.WavySlider
import com.metrolist.music.ui.menu.PlayerMenu
import com.metrolist.music.ui.screens.settings.DarkMode
import com.metrolist.music.ui.theme.InterFontFamily
import com.metrolist.music.ui.theme.PlayerColorExtractor
import com.metrolist.music.ui.theme.PlayerSliderColors
import com.metrolist.music.ui.theme.strokeOverArtwork
import com.metrolist.music.ui.utils.ShowMediaInfo
import com.metrolist.music.ui.utils.ShowOffsetDialog
import com.metrolist.music.ui.utils.irideArtworkOverlayBorder
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.utils.makeTimeString
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.LyricsViewModel
import com.metrolist.music.viewmodels.CommentsViewModel
import com.metrolist.music.viewmodels.CommentsStatus
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun BottomSheetPlayer(
    state: BottomSheetState,
    navController: NavController,
    modifier: Modifier = Modifier,
    pureBlack: Boolean,
    showPeekContent: Boolean = true,
    // New Iride UI bridge: shared with IrideMiniPlayerBridgeOverlay (rendered by the caller on top
    // of everything) so the cover/title-artist/top-bar can morph between this collapsed peek and
    // the expanded IrideMp3PlayerContent instead of cross-fading duplicates. Null outside curtain mode.
    bridgeState: IrideBridgeState? = null,
    expandedTopInset: Dp = 0.dp,
    minimalPlayer: Boolean = true,
    dockNavigationClearance: Dp? = null,
    dockNavigationAlpha: Float? = null,
) {
    val context = LocalContext.current
    val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val menuState = LocalMenuState.current
    val database = LocalDatabase.current
    val copiedTitleStr = stringResource(R.string.copied_title)
    val copiedArtistStr = stringResource(R.string.copied_artist)
    val bottomSheetPageState = LocalBottomSheetPageState.current
    val playerConnection = LocalPlayerConnection.current
    val miniPlayerContentColor = LocalFloatingPanelAppearance.current.contentColor
    if (playerConnection == null) {
        if (!showPeekContent) {
            val cachedMetadata by MiniPlayerSnapshotStore.metadata.collectAsState()
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
                Column(
                    modifier = Modifier.fillMaxWidth().height(state.collapsedBound)
                        .padding(bottom = (state.collapsedBound - IrideMiniPlayerHeight).coerceAtLeast(0.dp)),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    IrideMiniPlayerPreview(cachedMetadata, miniPlayerContentColor)
                }
            }
        }
        return
    }

    val (hidePlayerThumbnail, onHidePlayerThumbnailChange) = rememberPreference(HidePlayerThumbnailKey, false)
    val thumbnailCarouselMode by rememberPreference(ThumbnailCarouselModeKey, defaultValue = false)
    val (hideStatusBarOnFullscreen) = rememberPreference(HideStatusBarOnFullscreenKey, false)
    val cropAlbumArt by rememberPreference(CropAlbumArtKey, false)
    // The Iride player panel is drawn over the app; its collapsed content is the Mini Player.
    val curtainMode = !showPeekContent
    val mp3DisplayState = remember { IrideMp3DisplayState() }
    val mp3Fullscreen = mp3DisplayState.fullscreenActive
    DisposableEffect(mp3Fullscreen, context) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val previousBehavior = controller?.systemBarsBehavior
        if (mp3Fullscreen && controller != null) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (mp3Fullscreen && controller != null) {
                controller.show(WindowInsetsCompat.Type.systemBars())
                previousBehavior?.let { controller.systemBarsBehavior = it }
            }
        }
    }

    var showInlineLyrics by rememberSaveable {
        mutableStateOf(false)
    }

    var showQueue by rememberSaveable {
        mutableStateOf(false)
    }

    // Bumped every time the queue is opened, so InlineQueuePanel always resets its
    // scroll back to the current song regardless of whether it stayed composed.
    var queueOpenNonce by rememberSaveable {
        mutableStateOf(0)
    }

    // Bumped by the New Iride UI wheel's Radio button: tells the (opened) UP NEXT panel to
    // jump straight into Auto-Mix instead of restarting playback.
    var radioNonce by rememberSaveable {
        mutableStateOf(0)
    }

    var showComments by rememberSaveable {
        mutableStateOf(false)
    }

    var isFullScreen by rememberSaveable {
        mutableStateOf(false)
    }

    LaunchedEffect(state.isExpanded) {
        if (!state.isExpanded) {
            showQueue = false
            showInlineLyrics = false
            showComments = false
            isFullScreen = false
        }
    }

    // isFullScreen only makes sense while lyrics or queue is open. Every toggle site
    // (New Iride wheel labels, classic thumbnail/title taps, peek fullscreen button...)
    // used to reset showInlineLyrics/showQueue without also resetting isFullScreen,
    // leaving the fullscreen button's stroke/background stuck in the "active" state
    // after lyrics/queue closed. Resetting it here once covers every caller.
    LaunchedEffect(showInlineLyrics, showQueue) {
        if (!showInlineLyrics && !showQueue) {
            isFullScreen = false
        }
    }

    val playerBackground by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.BETTER_ANIMATED_GRADIENT,
    )
    val playerButtonsStyle by rememberEnumPreference(
        key = PlayerButtonsStyleKey,
        defaultValue = PlayerButtonsStyle.DEFAULT,
    )

    val isSystemInDarkTheme = isSystemInDarkTheme()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.ON)
    val useDarkTheme =
        remember(darkTheme, isSystemInDarkTheme) {
            if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
        }

    val shouldUseDarkButtonColors =
        remember(playerBackground, useDarkTheme) {
            when (playerBackground) {
                PlayerBackgroundStyle.BLUR, PlayerBackgroundStyle.GRADIENT, PlayerBackgroundStyle.ANIMATED_GRADIENT, PlayerBackgroundStyle.BETTER_ANIMATED_GRADIENT -> true
                else -> useDarkTheme
            }
        }

    val isPlaying by playerConnection.isPlaying.collectAsState()
    val isKeepScreenOn by rememberPreference(KeepScreenOn, false)
    val keepScreenOn = isPlaying && isKeepScreenOn

    DisposableEffect(playerBackground, state.isExpanded, useDarkTheme, keepScreenOn, isFullScreen, hideStatusBarOnFullscreen) {
        val window = (context as? Activity)?.window
        if (window != null && state.isExpanded) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)

            when (playerBackground) {
                PlayerBackgroundStyle.BLUR, PlayerBackgroundStyle.GRADIENT, PlayerBackgroundStyle.ANIMATED_GRADIENT, PlayerBackgroundStyle.BETTER_ANIMATED_GRADIENT -> {
                    insetsController.isAppearanceLightStatusBars = false
                }

                else -> {
                    insetsController.isAppearanceLightStatusBars = !useDarkTheme
                }
            }

            if (isFullScreen && hideStatusBarOnFullscreen) {
                insetsController.hide(WindowInsetsCompat.Type.statusBars())
                insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else if (!mp3DisplayState.fullscreenActive) {
                insetsController.show(WindowInsetsCompat.Type.statusBars())
            }

            if (keepScreenOn && state.isExpanded) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        onDispose {
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.isAppearanceLightStatusBars = !useDarkTheme
                if (!mp3DisplayState.fullscreenActive) {
                    insetsController.show(WindowInsetsCompat.Type.statusBars())
                }
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    BackHandler(enabled = state.isExpanded && showQueue) {
        showQueue = false
    }

    BackHandler(enabled = state.isExpanded && showComments) {
        showComments = false
    }

    val playbackState by playerConnection.playbackState.collectAsState()
    val playbackMetadata by playerConnection.mediaMetadata.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val mediaMetadata = remember(playbackMetadata, currentSong) {
        playbackMetadata?.let { metadata ->
            val stored = currentSong?.takeIf { it.id == metadata.id }
            if (metadata.artists.none { it.name.isNotBlank() } && stored != null) {
                metadata.copy(artists = stored.toMediaMetadata().artists)
            } else {
                metadata
            }
        }
    }
    val queueWindows by playerConnection.queueWindows.collectAsState()
    val currentQueueIndex by playerConnection.currentWindowIndex.collectAsState()
    val upcomingQueueArtwork = remember(queueWindows, currentQueueIndex) {
        queueWindows
            .drop((currentQueueIndex + 1).coerceIn(0, queueWindows.size))
            .mapNotNull { window ->
                window.mediaItem.metadata?.thumbnailUrl
                    ?.takeIf(String::isNotBlank)
                    ?: window.mediaItem.mediaMetadata.artworkUri?.toString()
            }
            .take(2)
    }
    val videoOpenRequest by playerConnection.videoPlayback.openPlayerRequests.collectAsState()
    val videoPlaybackState by playerConnection.videoPlayback.state.collectAsState()
    val miniPlayerMetadata = if (videoPlaybackState.isVideo) {
        videoPlaybackState.audioMetadata ?: mediaMetadata
    } else {
        mediaMetadata
    }
    var consumedVideoOpenRequest by rememberSaveable { mutableStateOf(0L) }
    var minimalPage by remember(minimalPlayer) { mutableStateOf(IrideMp3Page.NowPlaying) }
    LaunchedEffect(
        state,
        minimalPlayer,
        videoPlaybackState.isVideo,
        videoPlaybackState.audioMetadata?.isVideoSong,
    ) {
        if (minimalPlayer) {
            snapshotFlow { state.isCollapsed || state.isDismissed }.collect { closed ->
                val keepNativeVideo = videoPlaybackState.isVideo &&
                    videoPlaybackState.audioMetadata?.isVideoSong != false
                if (closed && !keepNativeVideo) minimalPage = IrideMp3Page.NowPlaying
            }
        }
    }
    var expandedPageName by rememberSaveable {
        mutableStateOf(IrideMp3Page.NowPlaying.name)
    }
    val expandedPage = IrideMp3Page.entries.firstOrNull { it.name == expandedPageName }
        ?: IrideMp3Page.NowPlaying
    LaunchedEffect(videoOpenRequest, videoPlaybackState.isVideo, videoPlaybackState.mediaId, mediaMetadata?.id) {
        if (videoOpenRequest > consumedVideoOpenRequest &&
            mediaMetadata?.id?.let(playerConnection.videoPlayback::isOpenPlayerReady) == true
        ) {
            consumedVideoOpenRequest = videoOpenRequest
            state.expandSoft()
            if (minimalPlayer) {
                snapshotFlow { state.value > state.collapsedBound }.first { it }
                minimalPage = IrideMp3Page.Video
            }
        }
    }
    val favoriteSong by playerConnection.favoriteSong.collectAsState(initial = null)
    val isEpisodeFavorite = if (currentSong?.song?.isEpisode == true) {
        favoriteSong?.song?.inLibrary != null
    } else {
        favoriteSong?.song?.liked == true
    }
    var optimisticFavorite by remember(favoriteSong?.song?.id) { mutableStateOf<Boolean?>(null) }
    val isFavorite = optimisticFavorite ?: isEpisodeFavorite
    LaunchedEffect(favoriteSong?.song?.id, isEpisodeFavorite, optimisticFavorite) {
        if (optimisticFavorite == isEpisodeFavorite) optimisticFavorite = null
    }
    val currentLyrics by playerConnection.currentLyrics.collectAsState(initial = null)

    val commentsViewModel: CommentsViewModel = hiltViewModel()
    val commentsStatus by commentsViewModel.status.collectAsState()
    val comments by commentsViewModel.comments.collectAsState()
    LaunchedEffect(mediaMetadata?.id, minimalPlayer) {
        if (!minimalPlayer) mediaMetadata?.id?.let(commentsViewModel::loadComments)
    }

    val lyricsViewModel: LyricsViewModel = hiltViewModel()
    LaunchedEffect(mediaMetadata?.id) {
        val metadata = mediaMetadata ?: return@LaunchedEffect
        lyricsViewModel.loadProgressiveLyrics(
            mediaMetadata = metadata,
            enabledLanguages = emptyList(),
            romanizeCyrillicByLine = false,
            showIntervalIndicator = false,
        )
    }
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val isMuted by playerConnection.isMuted.collectAsState()

    val sliderStyle by rememberEnumPreference(SliderStyleKey, SliderStyle.SLIM)
    val squigglySlider by rememberPreference(SquigglySliderKey, defaultValue = false)

    // Listen Together state (reactive)
    val listenTogetherManager = LocalListenTogetherManager.current
    val listenTogetherRoleState = listenTogetherManager?.role?.collectAsState(initial = RoomRole.NONE)
    val isListenTogetherGuest = listenTogetherRoleState?.value == RoomRole.GUEST

    // Cast state - safely access castConnectionHandler to prevent crashes during service lifecycle changes
    val castHandler =
        remember(playerConnection) {
            try {
                playerConnection.service.castConnectionHandler
            } catch (e: Exception) {
                null
            }
        }
    val isCasting by castHandler?.isCasting?.collectAsState() ?: remember { mutableStateOf(false) }
    val castPosition by castHandler?.castPosition?.collectAsState() ?: remember { mutableLongStateOf(0L) }
    val castDuration by castHandler?.castDuration?.collectAsState() ?: remember { mutableLongStateOf(0L) }
    val castIsPlaying by castHandler?.castIsPlaying?.collectAsState() ?: remember { mutableStateOf(false) }

    // Use Cast state when casting, otherwise local player
    val effectiveIsPlaying = if (isCasting) castIsPlaying else isPlaying

    // Use State objects for position/duration to pass to MiniPlayer without causing recomposition
    // These states persist across playback state changes to ensure continuous progress updates
    val positionState = remember(playerConnection) {
        mutableLongStateOf(
            (playerConnection.player.currentPosition + playerConnection.service.scratchProcessor.driftMs)
                .coerceIn(0L, playerConnection.player.duration.coerceAtLeast(0L))
        )
    }
    val durationState = remember(playerConnection) { mutableLongStateOf(playerConnection.player.duration) }

    // Convenience accessors for local use
    var position by positionState
    var duration by durationState

    val effectivePosition by remember(positionState) {
        derivedStateOf {
            if (isCasting) {
                castPosition
            } else {
                position
            }
        }
    }

    var sliderPosition by remember {
        mutableStateOf<Long?>(null)
    }
    val sliderInteractionSource = remember { MutableInteractionSource() }
    val isSliderPressed by sliderInteractionSource.collectIsPressedAsState()
    // Track when we last manually set position to avoid Cast overwriting it
    var lastManualSeekTime by remember { mutableLongStateOf(0L) }
    var pendingMinimalSeek by remember(playerConnection, mediaMetadata?.id, isCasting) {
        mutableStateOf<Long?>(null)
    }

    LaunchedEffect(pendingMinimalSeek) {
        val target = pendingMinimalSeek ?: return@LaunchedEffect
        // A faded local seek and a Cast seek can both report the old position after release.
        withTimeoutOrNull(1_500L) {
            snapshotFlow { effectivePosition }.first { abs(it - target) <= 150L }
        }
        pendingMinimalSeek = null
    }

    // Keep lyrics mode open while the next song's lyrics load.
    LaunchedEffect(mediaMetadata?.id) {
        isFullScreen = false
    }

    val TextBackgroundColor by animateColorAsState(
        targetValue =
            when (playerBackground) {
                PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.onBackground
                else -> Color.White
            },
        label = "TextBackgroundColor",
    )

    val icBackgroundColor by animateColorAsState(
        targetValue =
            when (playerBackground) {
                PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.surface
                else -> Color.Black
            },
        label = "icBackgroundColor",
    )

    val (textButtonColor, iconButtonColor) =
        when {
            playerBackground == PlayerBackgroundStyle.BLUR ||
                    playerBackground == PlayerBackgroundStyle.GRADIENT ||
                    playerBackground == PlayerBackgroundStyle.ANIMATED_GRADIENT ||
                    playerBackground == PlayerBackgroundStyle.BETTER_ANIMATED_GRADIENT -> {
                when (playerButtonsStyle) {
                    PlayerButtonsStyle.DEFAULT -> {
                        Pair(Color.White, Color.Black)
                    }

                    PlayerButtonsStyle.PRIMARY -> {
                        Pair(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.onPrimary,
                        )
                    }

                    PlayerButtonsStyle.TERTIARY -> {
                        Pair(
                            MaterialTheme.colorScheme.tertiary,
                            MaterialTheme.colorScheme.onTertiary,
                        )
                    }
                }
            }

            else -> {
                when (playerButtonsStyle) {
                    PlayerButtonsStyle.DEFAULT -> {
                        if (useDarkTheme) {
                            Pair(Color.White, Color.Black)
                        } else {
                            Pair(Color.Black, Color.White)
                        }
                    }

                    PlayerButtonsStyle.PRIMARY -> {
                        Pair(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.onPrimary,
                        )
                    }

                    PlayerButtonsStyle.TERTIARY -> {
                        Pair(
                            MaterialTheme.colorScheme.tertiary,
                            MaterialTheme.colorScheme.onTertiary,
                        )
                    }
                }
            }
        }

    // Separate colors for Previous/Next buttons in PRIMARY/TERTIARY modes
    val (sideButtonContainerColor, sideButtonContentColor) =
        when {
            playerBackground == PlayerBackgroundStyle.BLUR ||
                    playerBackground == PlayerBackgroundStyle.GRADIENT ||
                    playerBackground == PlayerBackgroundStyle.ANIMATED_GRADIENT ||
                    playerBackground == PlayerBackgroundStyle.BETTER_ANIMATED_GRADIENT -> {
                when (playerButtonsStyle) {
                    PlayerButtonsStyle.DEFAULT -> {
                        Pair(
                            Color.White.copy(alpha = 0.2f),
                            Color.White,
                        )
                    }

                    PlayerButtonsStyle.PRIMARY -> {
                        Pair(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }

                    PlayerButtonsStyle.TERTIARY -> {
                        Pair(
                            MaterialTheme.colorScheme.tertiaryContainer,
                            MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }

            else -> {
                when (playerButtonsStyle) {
                    PlayerButtonsStyle.DEFAULT -> {
                        Pair(
                            MaterialTheme.colorScheme.surfaceContainerHighest,
                            MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    PlayerButtonsStyle.PRIMARY -> {
                        Pair(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }

                    PlayerButtonsStyle.TERTIARY -> {
                        Pair(
                            MaterialTheme.colorScheme.tertiaryContainer,
                            MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }
        }

    val download by LocalDownloadUtil.current
        .getDownload(mediaMetadata?.id ?: "")
        .collectAsState(initial = null)

    var showChoosePlaylistDialog by rememberSaveable {
        mutableStateOf(false)
    }

    // The engine's clock counts frames handed to the speaker, which is only the same thing as
    // track time while the turntable head runs at 1x. Adding the head's running drift is what
    // makes the cursor track a scratch live — forwards, backwards, and staying put when the disc
    // is held — with nothing to reconcile once the finger lifts.
    fun heardPosition(): Long {
        val drift = playerConnection.service.scratchProcessor.driftMs
        return (playerConnection.player.currentPosition + drift)
            .coerceIn(0L, playerConnection.player.duration.coerceAtLeast(0L))
    }

    // Position update - only for local playback
    // When casting, we use castPosition directly to avoid sync issues
    // Use isPlaying instead of playbackState to ensure continuous updates during playback
    LaunchedEffect(effectiveIsPlaying, isCasting) {
        if (!isCasting && effectiveIsPlaying) {
            while (isActive) {
                // A scratch moves the cursor far faster than playback does, so the poll has to be
                // frame-ish or the progress bar staircases behind the disc.
                delay(32)
                if (sliderPosition == null) { // Only update if user isn't dragging
                    position = heardPosition()
                    duration = playerConnection.player.duration
                }
            }
        }
    }

    // Also update position when playback state changes (e.g., song change, seek)
    LaunchedEffect(playbackState, mediaMetadata?.id) {
        if (!isCasting) {
            position = heardPosition()
            duration = playerConnection.player.duration
        }
    }

    // When casting, use Cast position/duration directly
    // But wait a bit after manual seeks to let Cast catch up
    LaunchedEffect(isCasting, castPosition, castDuration) {
        if (isCasting && sliderPosition == null) {
            val timeSinceManualSeek = System.currentTimeMillis() - lastManualSeekTime
            if (timeSinceManualSeek > 1500) {
                // Only update from Cast if we haven't manually seeked recently
                position = castPosition
                if (castDuration > 0) duration = castDuration
            }
        }
    }

    val preparedArtwork by playerConnection.playbackArtwork.covers.collectAsState()
    val playerCover = mediaMetadata?.let { track ->
        preparedArtwork[track.id]?.takeIf { it.source == track.thumbnailUrl }?.url ?: track.thumbnailUrl
    }
    val minimalVideoAudio = videoPlaybackState.audioMetadata?.takeIf {
        minimalPlayer && minimalPage == IrideMp3Page.Video && videoPlaybackState.isVideo &&
            videoPlaybackState.mediaId == mediaMetadata?.id
    }
    val minimalCover = if (minimalVideoAudio == null) playerCover else
        preparedArtwork[minimalVideoAudio.id]?.takeIf { it.source == minimalVideoAudio.thumbnailUrl }?.url
            ?: minimalVideoAudio.thumbnailUrl
    val minimalTint = if (minimalPlayer) {
        rememberIrideMinimalPlayerTint(minimalCover, (minimalVideoAudio ?: mediaMetadata)?.thumbnailUrl)
    } else IrideMp3BackgroundColor

    // The new MP3 (Iride) player owns its own dark background end-to-end; never let the
    // lighter Material surfaceContainer peek through around its edges/insets.
    val bottomSheetBackgroundColor = IrideMp3BackgroundColor

    val onSheetDismiss: (() -> Unit)? =
        if (!isListenTogetherGuest) {
            {
                playerConnection.service.clearAutomix()
                playerConnection.player.stop()
                playerConnection.player.clearMediaItems()
            }
        } else {
            null
        }

    com.metrolist.music.ui.component.StarSoundFolioDragPanel(
        state = state,
        modifier = modifier,
        clickableHeight = if (curtainMode) state.collapsedBound else MiniPlayerHeight,
        curtainMode = curtainMode,
        // New Iride UI: the curtain is always mounted (see MainActivity's curtainActive), but with
        // no track loaded there's nothing to expand into — IrideMp3PlayerContent below only renders
        // for a non-null mediaMetadata, so disable both the tap and the drag-to-expand gesture until
        // a real track lands, instead of opening onto a blank body.
        isExpandable = if (curtainMode) mediaMetadata != null else true,
        // The expanded panel leaves a glimpse of the app above its rounded top edge.
        expandedTopInset = expandedTopInset,
        fullscreen = mp3Fullscreen,
        // Minimal player shares one moving shell with the navigation dock; its own mask follows
        // that shell, so the sheet must not clip at the dock's fading divider.
        dockNavigationClearance = if (minimalPlayer) null else dockNavigationClearance,
        minimalPlayer = minimalPlayer,
        simplifyBackInLowPowerMode = false,
        contentRevealStart = if (curtainMode) 0f else 0.15f,
        contentRevealEnd = if (curtainMode) 0.16f else 0.4f,
        collapsedFadeStart = if (curtainMode) 0.42f else 0f,
        collapsedFadeEnd = if (curtainMode) 0.6f else 0.15f,
        collapsedAlpha = when {
            !curtainMode -> null
            minimalPlayer && dockNavigationAlpha != null -> { { dockNavigationAlpha } }
            bridgeState != null -> { { if (state.isCollapsed) 1f else bridgeState.miniPlayerAlpha } }
            else -> null
        },
        background = background@{
            // The expanded MP3 content owns its artwork gradient.
            if (curtainMode || minimalPlayer) {
                return@background
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(bottomSheetBackgroundColor),
            ) {
                when (playerBackground) {
                    PlayerBackgroundStyle.GRADIENT -> {
                        val source = miniPlayerMetadata?.thumbnailUrl
                        val resolved = if (miniPlayerMetadata?.id == mediaMetadata?.id) playerCover else source
                        val artwork = rememberPlayerGradientArtwork(resolved, source).displayed
                        val surface = MaterialTheme.colorScheme.surface
                        val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
                        var gradientColors by remember { mutableStateOf<List<Color>?>(null) }
                        LaunchedEffect(artwork, surface) {
                            val bitmap = artwork ?: return@LaunchedEffect
                            gradientColors = withContext(Dispatchers.Default) {
                                PlayerColorExtractor.extractGradientColors(
                                    palette = Palette.from(bitmap).maximumColorCount(8).resizeBitmapArea(100 * 100).generate(),
                                    fallbackColor = surface.toArgb(),
                                )
                            }
                        }
                        AnimatedContent(
                            targetState = gradientColors ?: listOf(surface, surfaceVariant),
                            transitionSpec = {
                                fadeIn(tween(400)).togetherWith(fadeOut(tween(400)))
                            },
                            label = "gradientBackground",
                        ) { colors ->
                            if (colors.isNotEmpty()) {
                                val gradientColorStops =
                                    if (colors.size >= 3) {
                                        arrayOf(
                                            0.0f to colors[0],
                                            0.5f to colors[1],
                                            1.0f to colors[2],
                                        )
                                    } else {
                                        arrayOf(
                                            0.0f to colors[0],
                                            0.6f to colors[0].copy(alpha = 0.7f),
                                            1.0f to Color.Black,
                                        )
                                    }
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { alpha = state.progress.coerceIn(0f, 1f) }
                                        .background(Brush.verticalGradient(colorStops = gradientColorStops))
                                        .background(Color.Black.copy(alpha = 0.2f))
                                        .irideBackgroundGrain(),
                                )
                            }
                        }
                    }

                    PlayerBackgroundStyle.ANIMATED_GRADIENT -> {
                        val artwork = rememberPlayerGradientArtwork(playerCover, mediaMetadata?.thumbnailUrl)
                        AnimatedAlbumGradientBackground(
                            thumbnail = artwork.displayed,
                            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = state.progress.coerceIn(0f, 1f) }
                        )
                    }

                    PlayerBackgroundStyle.BETTER_ANIMATED_GRADIENT -> {
                        val smoothTransition by rememberPreference(BetterGradientSmoothTransitionKey, true)
                        val artwork = rememberPlayerGradientArtwork(
                            playerCover,
                            fallbackUrl = mediaMetadata?.thumbnailUrl,
                            transitionMillis = if (smoothTransition) 400 else 0,
                        )
                        BetterAnimatedGradientBackground(
                            thumbnail = artwork.displayed,
                            incomingThumbnail = artwork.incoming,
                            crossfadeProgress = artwork.progress,
                            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = state.progress.coerceIn(0f, 1f) }
                        )
                    }

                    else -> {}
                }
            }
        },
        onDismiss = onSheetDismiss,
        collapsedContent = {
            val currentMetadata = mediaMetadata
            if (curtainMode) {
                val rowColor = miniPlayerContentColor
                val displayMetadata = currentMetadata ?: placeholderMediaMetadata()
                val pillProgressState = remember(positionState, durationState) {
                    PillProgressState(positionState, durationState)
                }
                val hasPendingQueueRestore by playerConnection.service.hasPendingQueueRestoreFlow.collectAsState()
                val cachedMetadata by MiniPlayerSnapshotStore.metadata.collectAsState()
                val dockExpansionProgress = if (minimalPlayer) state.progress else 0f
                Box(
                    modifier = Modifier
                        .fillMaxSize(),
                ) {
                    // Keep the floating row above navigation, including while restoring the queue.
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .align(Alignment.BottomStart)
                            .padding(bottom = (state.collapsedBound - IrideMiniPlayerHeight).coerceAtLeast(0.dp)),
                        verticalArrangement = Arrangement.Bottom,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (hasPendingQueueRestore || (currentMetadata == null && cachedMetadata != null)) {
                            IrideMiniPlayerPreview(cachedMetadata, rowColor, dockExpansionProgress)
                        } else {
                        // The handle is drawn by MainActivity above this row and follows the sheet's position.
                        PillPlayerRow(
                            gesturesEnabled = state.isCollapsed && currentMetadata != null,
                            isIrideStyle = true,
                            progressState = pillProgressState,
                            displayMetadata = displayMetadata,
                            favoriteSongId = currentMetadata?.id,
                            playbackState = playbackState,
                            canSkipNext = canSkipNext,
                            isCasting = isCasting,
                            castHandler = castHandler,
                            playerConnection = playerConnection,
                            listenTogetherManager = listenTogetherManager,
                            // The collapsed row follows the page ink; the expanded player stays dark.
                            primaryColor = rowColor,
                            outlineColor = rowColor,
                            onSurfaceColor = rowColor,
                            errorColor = if (rowColor == Color.Black) {
                                Color(0xFFB3261E)
                            } else {
                                Color(0xFFFF6B6B)
                            },
                            // PillPlayerRow has its own clickable, independent of BottomSheet's
                            // isExpandable — guard here too, or a placeholder tap would still open
                            // onto IrideMp3PlayerContent's blank (mediaMetadata == null) body.
                            onExpandClick = { if (currentMetadata != null) state.expandSoft() },
                            expansionProgress = dockExpansionProgress,
                        )
                        }
                    }
                }
            } else if (showPeekContent) {
                MiniPlayer(
                    positionState = positionState,
                    durationState = durationState,
                    playerBottomSheetState = state,
                )
            }
        },
    ) {
        if (minimalPlayer) {
            mediaMetadata?.let { track ->
                val seekDuration = if (isCasting && castDuration > 0) castDuration else duration
                val dockShapeFraction = if (curtainMode) {
                    1f - iridePlayerExpansionPhase(state.progress)
                } else 0f
                val corner = if (curtainMode) {
                    iridePlayerPanelCornerRadius(state.progress)
                } else 0.dp
                val panelShape = FolioShape(topStart = corner, topEnd = corner)
                IrideMinimalPlayer(
                    track = track,
                    videoAudioTrack = minimalVideoAudio,
                    page = minimalPage,
                    onPageChange = { minimalPage = it },
                    cover = minimalCover,
                    backgroundTint = minimalTint,
                    sheetProgress = state.progress,
                    position = { pendingMinimalSeek ?: effectivePosition },
                    duration = seekDuration,
                    isPlaying = effectiveIsPlaying,
                    isFavorite = isFavorite,
                    isGuest = isListenTogetherGuest,
                    isMuted = isMuted,
                    isShuffleActive = shuffleModeEnabled,
                    repeatMode = repeatMode,
                    onPlayPause = {
                        if (isListenTogetherGuest) playerConnection.toggleMute()
                        else if (isCasting) {
                            if (castIsPlaying) castHandler?.pause() else castHandler?.play()
                        } else playerConnection.togglePlayPause()
                    },
                    onPrevious = playerConnection::seekToPrevious,
                    onNext = playerConnection::seekToNext,
                    onFavorite = {
                        optimisticFavorite = !isFavorite
                        playerConnection.service.toggleLike()
                    },
                    onRadio = { playerConnection.toggleRadio(minimalVideoAudio ?: track) },
                    onShuffle = {
                        if (!isListenTogetherGuest) {
                            playerConnection.player.shuffleModeEnabled = !playerConnection.player.shuffleModeEnabled
                        }
                    },
                    onRepeat = {
                        if (!isListenTogetherGuest) {
                            val player = playerConnection.player
                            player.repeatMode = if (player.repeatMode == Player.REPEAT_MODE_ONE) {
                                Player.REPEAT_MODE_OFF
                            } else {
                                Player.REPEAT_MODE_ONE
                            }
                        }
                    },
                    onArtistClick = { artistId ->
                        navController.navigate(AppRoutes.artist(artistId))
                        state.collapseSoft()
                    },
                    onArtistSearch = { artistName ->
                        navController.navigate(AppRoutes.search(artistName))
                        state.collapseSoft()
                    },
                    onSeek = { fraction ->
                        val seekPosition = (seekDuration * fraction).toLong()
                        pendingMinimalSeek = seekPosition
                        lastManualSeekTime = System.currentTimeMillis()
                        playerConnection.seekTo(seekPosition)
                        if (!isCasting && !effectiveIsPlaying) position = seekPosition
                    },
                    onClose = state::collapseSoft,
                    playerBottomSheetState = state,
                    navController = navController,
                    onDismiss = onSheetDismiss,
                    dockMorphEnabled = curtainMode,
                    modifier = if (curtainMode) {
                        Modifier
                    } else {
                        Modifier
                            .padding(horizontal = irideBottomDockHorizontalInset() * dockShapeFraction)
                            .clip(panelShape)
                    },
                )
            }
            return@StarSoundFolioDragPanel
        }
        val controlsContent: @Composable ColumnScope.(MediaMetadata) -> Unit = { mediaMetadata ->
            val playPauseRoundness by animateDpAsState(
                targetValue = if (effectiveIsPlaying) 24.dp else 36.dp,
                animationSpec = tween(durationMillis = 90, easing = LinearEasing),
                label = "playPauseRoundness",
            )

            val controlsRowTopPadding by animateDpAsState(
                targetValue = if (isFullScreen) 6.dp else 0.dp,
                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                label = "controlsRowTopPadding",
            )
            val controlsToSliderSpacing by animateDpAsState(
                targetValue = if (isFullScreen) 10.dp else 24.dp,
                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                label = "controlsToSliderSpacing",
            )
            val durationRowTopSpacing by animateDpAsState(
                targetValue = if (isFullScreen) 0.dp else 4.dp,
                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                label = "durationRowTopSpacing",
            )
            val durationFontSize by animateFloatAsState(
                targetValue = (if (isFullScreen) 10f else 11f) + if (isSliderPressed) 2f else 0f,
                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                label = "durationFontSize",
            )
            val fullscreenBtnBgColor by animateColorAsState(
                targetValue = if (isFullScreen) textButtonColor.copy(alpha = 0.1f) else textButtonColor,
                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                label = "fullscreenBtnBgColor",
            )
            val fullscreenBtnBorderAlpha by animateFloatAsState(
                targetValue = if (isFullScreen) 0.3f else 0f,
                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                label = "fullscreenBtnBorderAlpha",
            )
            val fullscreenBtnIconColor by animateColorAsState(
                targetValue = if (isFullScreen) textButtonColor else iconButtonColor,
                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                label = "fullscreenBtnIconColor",
            )

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PlayerHorizontalPadding)
                        .padding(top = controlsRowTopPadding)
                        .heightIn(min = 56.dp),
            ) {
                AnimatedContent(
                    targetState =
                        when {
                            showInlineLyrics -> "lyrics"
                            showQueue -> "queue"
                            else -> "none"
                        },
                    label = "ThumbnailAnimation",
                    transitionSpec = {
                        fadeIn(tween(380, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(380, easing = FastOutSlowInEasing))
                    },
                ) { panelState ->
                    val show = panelState != "none"
                    if (show) {
                        Row {
                            val thumbnailShape = SquircleShape(radius = 8.dp, cornerSmoothing = 0.6f)
                            if (panelState == "queue") {
                                QueueArtworkStack(
                                    artworkUrls = if (hidePlayerThumbnail) emptyList() else upcomingQueueArtwork,
                                    tint = textButtonColor,
                                    borderColor = MaterialTheme.colorScheme.strokeOverArtwork,
                                    onClick = {
                                        if (isFullScreen) {
                                            isFullScreen = false
                                            showInlineLyrics = false
                                            showQueue = false
                                        } else {
                                            showInlineLyrics = false
                                            showQueue = false
                                        }
                                    },
                                )
                            } else if (hidePlayerThumbnail) {
                                Box(
                                    modifier =
                                        Modifier
                                            .size(56.dp)
                                            .irideArtworkOverlayBorder(
                                                width = irideArtworkBorderWidth(56.dp),
                                                color = MaterialTheme.colorScheme.strokeOverArtwork,
                                                shape = thumbnailShape,
                                            )
                                            .clip(thumbnailShape)
                                            .background(IrideArtworkPlaceholderColor)
                                            .clickable { if (isFullScreen) { isFullScreen = false; showInlineLyrics = false; showQueue = false } else { showInlineLyrics = false; showQueue = false } },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.small_icon),
                                        contentDescription = null,
                                        modifier =
                                            Modifier
                                                .size(32.dp),
                                        tint = textButtonColor.copy(alpha = 0.7f),
                                    )
                                }
                            } else {
                                AsyncImage(
                                    model = mediaMetadata.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = if (cropAlbumArt) ContentScale.Crop else ContentScale.Fit,
                                    modifier =
                                        Modifier
                                            .size(56.dp)
                                                .irideArtworkOverlayBorder(
                                                    width = irideArtworkBorderWidth(56.dp),
                                                    color = MaterialTheme.colorScheme.strokeOverArtwork,
                                                    shape = thumbnailShape,
                                                )
                                                .clip(thumbnailShape)
                                            .clickable { if (isFullScreen) { isFullScreen = false; showInlineLyrics = false; showQueue = false } else { showInlineLyrics = false; showQueue = false } },
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                    } else {
                        Spacer(modifier = Modifier.width(0.dp))
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                ) {
                    AnimatedContent(
                        targetState = mediaMetadata.title,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "",
                    ) { title ->
                        ExplicitBadgeText(
                            title = title,
                            explicit = mediaMetadata.explicit,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = TextBackgroundColor,
                            modifier =
                                Modifier
                                    .basicMarquee(iterations = 1, initialDelayMillis = 3000, velocity = 30.dp)
                                    .starSoundFolioCombinedClickable(
                                        enabled = true,
                                        indication = null,
                                        interactionSource = remember { MutableInteractionSource() },
                                        onClick = {
                                            if (isFullScreen) {
                                                isFullScreen = false
                                                showInlineLyrics = false
                                            } else {
                                                val albumId = mediaMetadata.album?.id
                                                    ?: currentSong?.album?.id
                                                    ?: currentSong?.song?.albumId
                                                if (albumId != null) {
                                                    navController.navigate(AppRoutes.album(albumId))
                                                    state.collapseSoft()
                                                }
                                            }
                                        },
                                        onLongClick = {
                                            val clip = ClipData.newPlainText(copiedTitleStr, title)
                                            clipboardManager.setPrimaryClip(clip)
                                            Toast
                                                .makeText(context, copiedTitleStr, Toast.LENGTH_SHORT)
                                                .show()
                                        },
                                    ),
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (mediaMetadata.artists.any { it.name.isNotBlank() }) {
                            val annotatedString =
                                buildAnnotatedString {
                                    mediaMetadata.artists.forEachIndexed { index, artist ->
                                        val artistId = artist.id.orEmpty()
                                        if (artistId.isNotBlank()) {
                                            val artistLink =
                                                LinkAnnotation.Clickable(
                                                    tag = "artist_$artistId",
                                                    styles =
                                                        TextLinkStyles(
                                                            style =
                                                                SpanStyle(
                                                                    color = TextBackgroundColor,
                                                                    fontSize = 16.sp,
                                                                ),
                                                            pressedStyle =
                                                                SpanStyle(
                                                                    textDecoration = TextDecoration.Underline,
                                                                ),
                                                        ),
                                                ) {
                                                    navController.navigate(AppRoutes.artist(artistId))
                                                    state.collapseSoft()
                                                }
                                            withLink(artistLink) {
                                                append(artist.name)
                                            }
                                        } else {
                                            append(artist.name)
                                        }
                                        if (index != mediaMetadata.artists.lastIndex) append(", ")
                                    }
                                }

                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .basicMarquee(iterations = 1, initialDelayMillis = 3000, velocity = 30.dp)
                                        .padding(end = 12.dp)
                                        .starSoundFolioCombinedClickable(
                                            enabled = true,
                                            indication = null,
                                            interactionSource = remember { MutableInteractionSource() },
                                            onClick = {},
                                            onLongClick = {
                                                val clip =
                                                    ClipData.newPlainText(
                                                        copiedArtistStr,
                                                        annotatedString,
                                                    )
                                                clipboardManager.setPrimaryClip(clip)
                                                Toast
                                                    .makeText(
                                                        context,
                                                        copiedArtistStr,
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                            },
                                        ),
                            ) {
                                Text(
                                    text = annotatedString,
                                    style = MaterialTheme.typography.titleMedium.copy(color = TextBackgroundColor),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                val shareShape =
                    FolioShape(
                        topStart = 50.dp,
                        bottomStart = 50.dp,
                        topEnd = 3.dp,
                        bottomEnd = 3.dp,
                    )

                val favShape =
                    FolioShape(
                        topStart = 3.dp,
                        bottomStart = 3.dp,
                        topEnd = 50.dp,
                        bottomEnd = 50.dp,
                    )

                val middleShape = FolioShape(3.dp)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedContent(
                        targetState =
                            when {
                                showInlineLyrics -> "lyrics"
                                showQueue -> "queue"
                                else -> "none"
                            },
                        label = "MoreButton",
                        transitionSpec = {
                            fadeIn(tween(380, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(380, easing = FastOutSlowInEasing))
                        },
                    ) { panelState ->
                        val show = panelState != "none"
                        if (!show) {
                            FilledIconButton(
                                onClick = {
                                    menuState.toggle(anchored = true) {
                                        PlayerMenu(
                                            mediaMetadata = mediaMetadata,
                                            navController = navController,
                                            playerBottomSheetState = state,
                                            showDissolve = true,
                                            onShowDetailsDialog = {
                                                mediaMetadata.id.let {
                                                    bottomSheetPageState.show {
                                                        ShowMediaInfo(it)
                                                    }
                                                }
                                            },
                                            onDismiss = menuState::dismiss,
                                            onShowComments = if (commentsStatus == CommentsStatus.Loaded && comments.isNotEmpty()) {
                                                {
                                                    showQueue = false
                                                    showInlineLyrics = false
                                                    showComments = true
                                                }
                                            } else null,
                                        )
                                    }
                                },
                                shape = shareShape,
                                colors =
                                    IconButtonDefaults.filledIconButtonColors(
                                        containerColor = textButtonColor,
                                        contentColor = iconButtonColor,
                                    ),
                                modifier = Modifier.size(42.dp).observeSongMenuAnchor(menuState),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.more_vert),
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }

                    val isLyricsOrQueue = showInlineLyrics || showQueue
                    val btnCornerTopStart by animateDpAsState(
                        targetValue = if (isLyricsOrQueue) 21.dp else 3.dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
                        label = "btnCornerTopStart",
                    )
                    val btnCornerBottomStart by animateDpAsState(
                        targetValue = if (isLyricsOrQueue) 21.dp else 3.dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
                        label = "btnCornerBottomStart",
                    )
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .border(1.dp, textButtonColor.copy(alpha = fullscreenBtnBorderAlpha), CircleShape)
                            .clip(FolioShape(
                                topStart = btnCornerTopStart,
                                topEnd = 21.dp,
                                bottomStart = btnCornerBottomStart,
                                bottomEnd = 21.dp,
                            ))
                            .background(fullscreenBtnBgColor)
                            .clickable {
                                if (isLyricsOrQueue) {
                                    isFullScreen = !isFullScreen
                                } else {
                                    optimisticFavorite = !isFavorite
                                    playerConnection.toggleLike()
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Crossfade(
                            targetState = isLyricsOrQueue,
                            animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing),
                            label = "LikeButtonIconCrossfade",
                        ) { showLyricsOrQueue ->
                            if (showLyricsOrQueue) {
                                Icon(
                                    painter = painterResource(if (isFullScreen) R.drawable.expand_less else R.drawable.fullscreen),
                                    contentDescription = null,
                                    tint = fullscreenBtnIconColor,
                                    modifier = Modifier.size(24.dp),
                                )
                            } else {
                                Icon(
                                    painter = painterResource(if (isFavorite) R.drawable.favorite else R.drawable.favorite_border),
                                    contentDescription = null,
                                    tint = fullscreenBtnIconColor,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(controlsToSliderSpacing))

            when (sliderStyle) {
                SliderStyle.DEFAULT -> {
                    Slider(
                        value = (sliderPosition ?: effectivePosition).toFloat(),
                        valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                        onValueChange = {
                            if (!isListenTogetherGuest) {
                                sliderPosition = it.toLong()
                            }
                        },
                        onValueChangeFinished = {
                            if (!isListenTogetherGuest) {
                                sliderPosition?.let {
                                    if (isCasting) {
                                        castHandler?.seekTo(it)
                                        lastManualSeekTime = System.currentTimeMillis()
                                    } else {
                                        playerConnection.seekToLocal(it)
                                    }
                                    position = it
                                }
                                sliderPosition = null
                            }
                        },
                        enabled = !isListenTogetherGuest,
                        interactionSource = sliderInteractionSource,
                        colors = PlayerSliderColors.getSliderColors(textButtonColor, playerBackground, useDarkTheme),
                        modifier = Modifier.padding(horizontal = PlayerHorizontalPadding),
                    )
                }

                SliderStyle.WAVY -> {
                    if (squigglySlider) {
                        SquigglySlider(
                            value = (sliderPosition ?: effectivePosition).toFloat(),
                            valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                            onValueChange = {
                                sliderPosition = it.toLong()
                            },
                            onValueChangeFinished = {
                                sliderPosition?.let {
                                    if (isCasting) {
                                        castHandler?.seekTo(it)
                                        lastManualSeekTime = System.currentTimeMillis()
                                    } else {
                                        playerConnection.seekToLocal(it)
                                    }
                                    position = it
                                }
                                sliderPosition = null
                            },
                            modifier = Modifier.padding(horizontal = PlayerHorizontalPadding),
                            colors = PlayerSliderColors.getSliderColors(textButtonColor, playerBackground, useDarkTheme),
                            isPlaying = effectiveIsPlaying,
                        )
                    } else {
                        WavySlider(
                            value = (sliderPosition ?: effectivePosition).toFloat(),
                            valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                            onValueChange = {
                                sliderPosition = it.toLong()
                            },
                            onValueChangeFinished = {
                                sliderPosition?.let {
                                    if (isCasting) {
                                        castHandler?.seekTo(it)
                                        lastManualSeekTime = System.currentTimeMillis()
                                    } else {
                                        playerConnection.seekToLocal(it)
                                    }
                                    position = it
                                }
                                sliderPosition = null
                            },
                            colors = PlayerSliderColors.getSliderColors(textButtonColor, playerBackground, useDarkTheme),
                            modifier = Modifier.padding(horizontal = PlayerHorizontalPadding),
                            isPlaying = effectiveIsPlaying,
                        )
                    }
                }

                SliderStyle.SLIM -> {
                    Slider(
                        value = (sliderPosition ?: effectivePosition).toFloat(),
                        valueRange = 0f..(if (duration == C.TIME_UNSET) 0f else duration.toFloat()),
                        onValueChange = {
                            if (!isListenTogetherGuest) {
                                sliderPosition = it.toLong()
                            }
                        },
                        onValueChangeFinished = {
                            if (!isListenTogetherGuest) {
                                sliderPosition?.let {
                                    if (isCasting) {
                                        castHandler?.seekTo(it)
                                        lastManualSeekTime = System.currentTimeMillis()
                                    } else {
                                        playerConnection.seekToLocal(it)
                                    }
                                    position = it
                                }
                                sliderPosition = null
                            }
                        },
                        enabled = !isListenTogetherGuest,
                        interactionSource = sliderInteractionSource,
                        thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                        track = { sliderState ->
                            PlayerSliderTrack(
                                sliderState = sliderState,
                                colors = PlayerSliderColors.getSliderColors(textButtonColor, playerBackground, useDarkTheme),
                            )
                        },
                        modifier = Modifier.padding(horizontal = PlayerHorizontalPadding),
                    )
                }
            }

            Spacer(Modifier.height(durationRowTopSpacing))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PlayerHorizontalPadding),
            ) {
                Text(
                    text = makeTimeString(sliderPosition ?: effectivePosition),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = durationFontSize.sp),
                    color = TextBackgroundColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = if (duration != C.TIME_UNSET) makeTimeString(duration) else "",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = durationFontSize.sp),
                    color = TextBackgroundColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(24.dp))

            AnimatedVisibility(
                visible = !isFullScreen,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Top) + slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = PlayerHorizontalPadding),
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            IconButton(
                                onClick = playerConnection::seekToPrevious,
                                enabled = canSkipPrevious && !isListenTogetherGuest,
                                colors = IconButtonDefaults.iconButtonColors(
                                    contentColor = sideButtonContentColor,
                                    disabledContentColor = sideButtonContentColor.copy(alpha = 0.38f),
                                ),
                                modifier = Modifier.size(96.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.fast_forward),
                                    contentDescription = stringResource(R.string.mp3_previous),
                                    modifier = Modifier.size(72.dp).graphicsLayer { scaleX = -1f },
                                )
                            }
                        }

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            val playPausePunch = rememberIridePunchAnimation()
                            IconButton(
                                onClick = {
                                    playPausePunch.play()
                                    if (isListenTogetherGuest) {
                                        playerConnection.toggleMute()
                                        return@IconButton
                                    }
                                    if (isCasting) {
                                        if (castIsPlaying) {
                                            castHandler?.pause()
                                        } else {
                                            castHandler?.play()
                                        }
                                    } else {
                                        playerConnection.togglePlayPause()
                                    }
                                },
                                colors = IconButtonDefaults.iconButtonColors(
                                    contentColor = textButtonColor,
                                    disabledContentColor = textButtonColor.copy(alpha = 0.38f),
                                ),
                                modifier = Modifier.size(84.dp),
                            ) {
                                Icon(
                                    painter =
                                        painterResource(
                                            if (isListenTogetherGuest) {
                                                if (isMuted) R.drawable.volume_off else R.drawable.volume_up
                                            } else {
                                                if (effectiveIsPlaying) R.drawable.pause else R.drawable.play
                                            },
                                        ),
                                    contentDescription =
                                        if (isListenTogetherGuest) {
                                            if (isMuted) stringResource(R.string.unmute) else stringResource(R.string.mute)
                                        } else {
                                            if (effectiveIsPlaying) stringResource(R.string.pause) else stringResource(R.string.play)
                                        },
                                    modifier = Modifier.size(60.dp).iridePunchScale(playPausePunch).graphicsLayer {
                                        if (!isListenTogetherGuest && !effectiveIsPlaying) {
                                            translationX = size.width * 0.04f
                                        }
                                    },
                                )
                            }
                        }

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            IconButton(
                                onClick = playerConnection::seekToNext,
                                enabled = canSkipNext && !isListenTogetherGuest,
                                colors = IconButtonDefaults.iconButtonColors(
                                    contentColor = sideButtonContentColor,
                                    disabledContentColor = sideButtonContentColor.copy(alpha = 0.38f),
                                ),
                                modifier = Modifier.size(96.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.fast_forward),
                                    contentDescription = stringResource(R.string.mp3_next),
                                    modifier = Modifier.size(72.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // The MP3 panel owns video fullscreen; rotation must not replace its composition.
        when (if (curtainMode) Configuration.ORIENTATION_PORTRAIT else LocalConfiguration.current.orientation) {
            Configuration.ORIENTATION_LANDSCAPE -> {
                // Calculate vertical padding like OuterTune
                val density = LocalDensity.current
                val verticalPadding =
                    max(
                        WindowInsets.systemBars.getTop(density),
                        WindowInsets.systemBars.getBottom(density),
                    )
                val verticalPaddingDp = with(density) { verticalPadding.toDp() }
                val verticalWindowInsets = WindowInsets(left = 0.dp, top = verticalPaddingDp, right = 0.dp, bottom = verticalPaddingDp)

                Row(
                    modifier =
                        Modifier
                            .windowInsetsPadding(
                                WindowInsets.systemBars.only(WindowInsetsSides.Horizontal).add(verticalWindowInsets),
                            ).padding(bottom = 24.dp)
                            .fillMaxSize(),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .weight(1f)
                                .nestedScroll(state.preUpPostDownNestedScrollConnection),
                    ) {
                        // Remember lambdas to prevent unnecessary recomposition
                        val currentSliderPosition by rememberUpdatedState(sliderPosition)
                        val sliderPositionProvider = remember { { currentSliderPosition } }
                        val isExpandedProvider = remember(state) { { state.isExpanded } }
                        Box(modifier = Modifier.fillMaxSize()) {
                            val snapshot = mediaMetadata
                            val lyricsAlpha by animateFloatAsState(
                                targetValue = if (showInlineLyrics) 1f else 0f,
                                animationSpec = tween(650, easing = FastOutSlowInEasing),
                                label = "lyricsAlpha",
                            )
                            if (snapshot != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .zIndex(if (showInlineLyrics) 1f else 0f)
                                        .alpha(lyricsAlpha),
                                ) {
                                    InlineLyricsView(
                                        mediaMetadata = snapshot,
                                        showLyrics = showInlineLyrics,
                                        positionProvider = sliderPositionProvider,
                                        isFullScreen = isFullScreen,
                                        onExitFullScreen = { isFullScreen = false },
                                        onShowOptionsMenu = {
                                            menuState.toggle(anchored = true) {
                                                com.metrolist.music.ui.menu.LyricsMenu(
                                                    lyricsProvider = { currentLyrics },
                                                    songProvider = { currentSong?.song },
                                                    mediaMetadataProvider = { snapshot },
                                                    onDismiss = menuState::dismiss,
                                                    onShowOffsetDialog = {
                                                        bottomSheetPageState.show {
                                                            ShowOffsetDialog(songProvider = { currentSong?.song })
                                                        }
                                                    },
                                                )
                                            }
                                        },
                                        textButtonColor = textButtonColor,
                                        iconButtonColor = iconButtonColor,
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(if (showInlineLyrics) 0f else 1f)
                                    .alpha(1f - lyricsAlpha),
                            ) {
                                AnimatedContent(
                                    targetState = when {
                                        showQueue -> "queue"
                                        showComments -> "comments"
                                        else -> "thumbnail"
                                    },
                                    label = "PlayerView",
                                    transitionSpec = {
                                        val skipAnim = (initialState == "thumbnail" && lyricsAlpha > 0f) ||
                                                       (targetState == "thumbnail" && showInlineLyrics)
                                        if (skipAnim) {
                                            EnterTransition.None togetherWith ExitTransition.None
                                        } else {
                                            fadeIn(tween(380, easing = FastOutSlowInEasing)) togetherWith
                                            fadeOut(tween(380, easing = FastOutSlowInEasing))
                                        }
                                    },
                                ) { view ->
                                    when (view) {
                                        "queue" ->
                                            InlineQueuePanel(
                                                navController = navController,
                                                playerBottomSheetState = state,
                                                textButtonColor = textButtonColor,
                                                iconButtonColor = iconButtonColor,
                                                onClose = { showQueue = false },
                                                openNonce = queueOpenNonce,
                                            )
                                        "comments" ->
                                            CommentsPanel(
                                                mediaId = mediaMetadata?.id,
                                                onClose = { showComments = false },
                                                textButtonColor = textButtonColor,
                                                iconButtonColor = iconButtonColor,
                                                commentsViewModel = commentsViewModel,
                                            )
                                        else ->
                                            if (thumbnailCarouselMode) {
                                                ThumbnailCarousel(
                                                    sliderPositionProvider = sliderPositionProvider,
                                                    modifier = Modifier.animateContentSize(),
                                                    isPlayerExpanded = isExpandedProvider,
                                                    isLandscape = true,
                                                    isListenTogetherGuest = isListenTogetherGuest,
                                                )
                                            } else {
                                                Thumbnail(
                                                    sliderPositionProvider = sliderPositionProvider,
                                                    modifier = Modifier.animateContentSize(),
                                                    isPlayerExpanded = isExpandedProvider,
                                                    isLandscape = true,
                                                    isListenTogetherGuest = isListenTogetherGuest,
                                                )
                                            }
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier =
                            Modifier
                                .weight(if (showInlineLyrics || showQueue) 0.65f else 1f, false)
                                .animateContentSize()
                                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top)),
                    ) {
                        Spacer(Modifier.weight(1f))

                        mediaMetadata?.let {
                            controlsContent(it)
                        }

                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            else -> {
                mediaMetadata?.let {
                    val horizontalPadding = irideBottomDockHorizontalInset() * (1f - iridePlayerExpansionPhase(state.progress))
                    val panelShape = FolioShape(
                        topStart = 32.dp,
                        topEnd = 32.dp,
                        bottomStart = 50.dp,
                        bottomEnd = 50.dp,
                    )
                    IrideMp3PlayerContent(
                        mediaMetadata = it,
                        currentPage = expandedPage,
                        onPageChange = { expandedPageName = it.name },
                        artworkUrl = playerCover,
                        position = sliderPosition ?: effectivePosition,
                        duration = duration,
                        isPlaying = effectiveIsPlaying,
                        isFavorite = isFavorite,
                        onPlayPauseClick = {
                            if (isListenTogetherGuest) {
                                playerConnection.toggleMute()
                            } else if (isCasting) {
                                if (castIsPlaying) castHandler?.pause() else castHandler?.play()
                            } else {
                                playerConnection.togglePlayPause()
                            }
                        },
                        onPreviousClick = {
                            if (!isListenTogetherGuest) {
                                playerConnection.seekToPrevious()
                            }
                        },
                        onNextClick = {
                            if (!isListenTogetherGuest) {
                                playerConnection.seekToNext()
                            }
                        },
                        onFavoriteClick = {
                            optimisticFavorite = !isFavorite
                            playerConnection.service.toggleLike()
                        },
                        onLyricsOptions = {
                            menuState.toggle(anchored = true) {
                                com.metrolist.music.ui.menu.LyricsMenu(
                                    lyricsProvider = { currentLyrics },
                                    songProvider = { currentSong?.song },
                                    mediaMetadataProvider = { it },
                                    onDismiss = menuState::dismiss,
                                    onShowOffsetDialog = {
                                        bottomSheetPageState.show {
                                            ShowOffsetDialog(songProvider = { currentSong?.song })
                                        }
                                    },
                                )
                            }
                        },
                        isShuffleActive = shuffleModeEnabled,
                        repeatMode = repeatMode,
                        onRadioClick = {
                            playerConnection.startRadioSeamlessly()
                        },
                        onShuffleClick = {
                            if (!isListenTogetherGuest) {
                                playerConnection.player.shuffleModeEnabled = !playerConnection.player.shuffleModeEnabled
                            }
                        },
                        onRepeatClick = {
                            if (!isListenTogetherGuest) playerConnection.player.toggleRepeatMode()
                        },
                        isListenTogetherGuest = isListenTogetherGuest,
                        isMuted = isMuted,
                        onSeek = { fraction ->
                            if (!isListenTogetherGuest && duration > 0) {
                                val seekPosition = (duration * fraction).toLong()
                                playerConnection.seekToLocal(seekPosition)
                                position = seekPosition
                                lastManualSeekTime = System.currentTimeMillis()
                            }
                        },
                        onArtistClick = { artistId ->
                            if (artistId.isNotBlank()) {
                                navController.navigate(AppRoutes.artist(artistId))
                                state.collapseSoft()
                            }
                        },
                        navController = navController,
                        playerBottomSheetState = state,
                        // Just the raw nav-bar inset — using state.collapsedBound here (as before)
                        // baked in the whole collapsed miniplayer strip's height (MiniPlayerHeight +
                        // FloatingPillBottomSpacing + the curtain corner reveal, on top of the inset)
                        // as permanent bottom padding for the *expanded* content's control row, even
                        // though that collapsed strip isn't on screen anymore once the player is
                        // actually open. That left a dead gap at the true bottom of the screen —
                        // exactly MiniPlayerHeight-ish tall — that only the collapsed peek content
                        // ever used.
                        displayState = mp3DisplayState,
                        inlineTopInset = if (mp3Fullscreen) expandedTopInset else 0.dp,
                        shellHorizontalPadding = horizontalPadding,
                        bottomInset = WindowInsets.safeDrawing
                            .union(WindowInsets.navigationBarsIgnoringVisibility)
                            .asPaddingValues().calculateBottomPadding(),
                        bridgeState = bridgeState,
                        dockNavigationClearance = dockNavigationClearance,
                        onDismiss = onSheetDismiss,
                        modifier = Modifier
                            .padding(horizontal = horizontalPadding)
                            .clip(panelShape)
                            .windowInsetsPadding(
                                WindowInsets.navigationBarsIgnoringVisibility
                                    .union(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Horizontal)
                            ),
                    )
                }
            }
        }

    }
}

@Composable
fun InlineLyricsView(
    mediaMetadata: MediaMetadata?,
    showLyrics: Boolean,
    positionProvider: () -> Long?,
    onShowOptionsMenu: () -> Unit = {},
    isFullScreen: Boolean = false,
    onExitFullScreen: () -> Unit = {},
    textButtonColor: Color,
    iconButtonColor: Color,
) {
    val pillsController = remember { LyricsPillController() }
    val context = LocalContext.current
    val debugEntries by LyricsDebugLog.entries.collectAsState()

    InlinePlayerPageFrame(
        isFullScreen = isFullScreen,
        pills = {
            PlayerPill(
                icon = R.drawable.more_vert,
                isActive = false,
                textButtonColor = textButtonColor,
                iconButtonColor = iconButtonColor,
                modifier = Modifier.weight(1f).observeSongMenuAnchor(LocalMenuState.current),
                onClick = onShowOptionsMenu,
            )
            PlayerPill(
                icon = R.drawable.translate,
                isActive = pillsController.hasTranslations,
                textButtonColor = textButtonColor,
                iconButtonColor = iconButtonColor,
                modifier = Modifier.weight(1f),
                onClick = { pillsController.translateAction() },
            )
            PlayerPill(
                icon = R.drawable.lyrics,
                isActive = pillsController.isSelectionModeActive,
                textButtonColor = textButtonColor,
                iconButtonColor = iconButtonColor,
                modifier = Modifier.weight(1f),
                onClick = { pillsController.selectionAction() },
            )
        },
        content = {
            ProvideTextStyle(
                value = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    fontFamily = InterFontFamily,
                ),
            ) {
                Lyrics(
                    sliderPositionProvider = positionProvider,
                    showLyrics = showLyrics,
                    onShowOptionsMenu = onShowOptionsMenu,
                    isFullScreen = isFullScreen,
                    onExitFullScreen = onExitFullScreen,
                    showPills = false,
                    pillsController = pillsController,
                )
            }
        },
    )
}

@Composable
internal fun PlayerPill(
    icon: Int,
    isActive: Boolean,
    enabled: Boolean = true,
    textButtonColor: Color,
    iconButtonColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
) {
    val bgColor = if (isActive) textButtonColor else Color.Transparent
    val iconTint = if (isActive) iconButtonColor else textButtonColor.copy(alpha = if (enabled) 0.8f else 0.4f)
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, textButtonColor.copy(alpha = if (enabled) 0.35f else 0.2f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (text != null) {
            Text(
                text = text,
                color = iconTint,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().basicMarquee(),
            )
        } else {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun QueueArtworkStack(
    artworkUrls: List<String>,
    tint: Color,
    borderColor: Color,
    onClick: () -> Unit,
) {
    val artworkShape = SquircleShape(radius = 8.dp, cornerSmoothing = 0.6f)
    val offsets = listOf((-6).dp to (-3).dp, 6.dp to 4.dp)
    val rotations = listOf(-11f, 9f)

    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
        artworkUrls.take(2).forEachIndexed { index, artworkUrl ->
            Crossfade(
                targetState = artworkUrl,
                animationSpec = tween(300, easing = FastOutSlowInEasing),
                label = "queueArtwork$index",
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = offsets[index].first, y = offsets[index].second)
                    .size(44.dp)
                    .graphicsLayer { rotationZ = rotations[index] }
                    .irideArtworkOverlayBorder(
                        width = irideArtworkBorderWidth(44.dp),
                        color = borderColor,
                        shape = artworkShape,
                    )
                    .clip(artworkShape),
            ) { visibleArtwork ->
                AsyncImage(
                    model = visibleArtwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(56.dp)
                .irideArtworkOverlayBorder(
                    width = irideArtworkBorderWidth(56.dp),
                    color = borderColor,
                    shape = artworkShape,
                )
                .clip(artworkShape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.queue_music),
                contentDescription = stringResource(R.string.queue),
                tint = tint,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

@Composable
internal fun InlinePlayerPageFrame(
    modifier: Modifier = Modifier,
    isFullScreen: Boolean = false,
    pills: @Composable RowScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top))
            .padding(horizontal = PlayerHorizontalPadding)
            .padding(top = 20.dp, bottom = 16.dp),
    ) {
        AnimatedVisibility(
            visible = !isFullScreen,
            enter = slideInVertically(tween(380, easing = FastOutSlowInEasing)) { -it } + fadeIn(tween(380, easing = FastOutSlowInEasing)),
            exit = shrinkVertically(tween(380, easing = FastOutSlowInEasing), shrinkTowards = Alignment.Top) + slideOutVertically(tween(380, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(380, easing = FastOutSlowInEasing)),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                content = pills,
            )
        }
        Box(modifier = Modifier.weight(1f), content = content)
    }
}
