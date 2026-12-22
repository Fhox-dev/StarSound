/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.artist

import com.metrolist.music.ui.component.isExplicitSong
import java.time.format.FormatStyle
import androidx.compose.ui.platform.LocalConfiguration
import com.metrolist.music.ui.component.rememberCollectionExpansionTile
import com.metrolist.music.ui.component.CollectionExpansionKind
import androidx.compose.foundation.layout.Row
import com.metrolist.music.ui.theme.strokeCard
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import com.metrolist.music.ui.component.ItemThumbnail
import com.metrolist.music.ui.utils.irideArtworkOverlayBorder
import com.metrolist.music.viewmodels.AlbumReleaseType
import com.metrolist.music.navigation.AppRoutes
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.metrolist.music.ui.component.LocalArtistControlMotion
import com.metrolist.music.ui.component.LocalArtistPortraitTransitionActive
import com.metrolist.music.ui.component.LocalIrideExpansionContentMotion
import com.metrolist.music.ui.component.irideExpansionContentModifier
import com.metrolist.music.ui.component.irideExpansionControlsModifier
import com.metrolist.music.ui.component.IrideExpansionMotion
import com.metrolist.music.ui.component.clipIrideExpansion
import com.metrolist.music.ui.component.irideExpansionPanelModifier
import com.metrolist.music.ui.component.measureIrideExpansion
import com.metrolist.music.ui.component.rememberIrideExpansionMotion
import com.metrolist.music.ui.component.drawIrideReturnArtwork
import com.metrolist.music.ui.component.LocalIrideExpansionBackdrop
import com.metrolist.music.ui.component.LocalCollectionSourceEntry
import com.metrolist.music.ui.component.irideExpansionBackdropModifier
import com.metrolist.music.ui.component.irideExpansionReturnArtwork
import com.metrolist.music.ui.component.artistPortraitFadeIntoBackground
import com.metrolist.music.ui.component.invalidateFrostOnChanges
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.tween
import com.metrolist.music.ui.component.LocalArtistPortraitNavigation
import com.metrolist.music.ui.component.LocalAnimatedVisibilityScope
import com.metrolist.music.ui.component.irideExpansionOverlayModifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.ExperimentalFoundationApi
import com.metrolist.music.ui.component.starSoundFolioCombinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.background
import androidx.compose.ui.unit.em
import com.metrolist.music.ui.component.LocalFolioTypewriterFont
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import com.metrolist.music.ui.theme.FolioShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.pages.sortedByReleaseDate
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.EpisodeItem
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.models.PodcastItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.WatchEndpoint
import com.metrolist.music.LocalListenTogetherManager
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.HideExplicitKey
import com.metrolist.music.constants.ShowArtistDescriptionKey
import com.metrolist.music.constants.ShowArtistSubscriberCountKey
import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.entities.toAlbumEntity
import com.metrolist.music.extensions.toMediaItem
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.playback.queues.ListQueue
import com.metrolist.music.playback.queues.YouTubeQueue
import com.metrolist.music.ui.component.AlbumGridItem
import com.metrolist.music.ui.component.ArtistMixArtwork
import com.metrolist.music.ui.component.GridItem
import com.metrolist.music.ui.component.IrideArtistEditorialTitle
import com.metrolist.music.ui.component.StarSoundFolioCollectionAction
import com.metrolist.music.ui.component.StarSoundFolioCollectionControlPanel
import com.metrolist.music.ui.component.EntrancePart
import com.metrolist.music.ui.component.detailItemEntrance
import com.metrolist.music.ui.component.IrideOutlineIconButton
import com.metrolist.music.ui.component.IridePressEffect
import com.metrolist.music.ui.component.ExpandableText
import com.metrolist.music.ui.component.StarSoundFolio
import com.metrolist.music.ui.component.StarSoundFolioSection
import com.metrolist.music.ui.component.StarSoundFolioSectionSkeleton
import com.metrolist.music.ui.component.IrideCollectionPageLayout
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.LinkSegment
import com.metrolist.music.ui.component.SongMenuIconButton
import com.metrolist.music.ui.component.TrackOverflowIcon
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.NavigationTitle
import com.metrolist.music.ui.component.SharedQuickPicksCarousel
import com.metrolist.music.ui.component.SongListItem
import com.metrolist.music.ui.component.LocalItemHorizontalPadding
import com.metrolist.music.ui.component.YouTubeGridItem
import com.metrolist.music.ui.component.YouTubeListItem
import com.metrolist.music.ui.theme.InterFontFamily
import com.metrolist.music.ui.component.rememberRubberBandPull
import com.metrolist.music.ui.component.IrideArtistBackground
import com.metrolist.music.ui.component.IrideArtistArtwork
import com.metrolist.music.ui.component.IrideArtworkSurface
import com.metrolist.music.ui.component.IrideArtistArtworkImage
import com.metrolist.music.ui.component.artistPhotoBlurProgress
import com.metrolist.music.ui.component.iridePageStatusBarTopPadding
import com.metrolist.music.ui.component.rememberIrideArtistArtwork
import com.metrolist.music.ui.component.rubberBandOverscroll
import com.metrolist.music.ui.menu.AlbumMenu
import com.metrolist.music.ui.menu.ArtistMenu
import com.metrolist.music.ui.menu.SongMenu
import com.metrolist.music.ui.menu.YouTubeArtistMenu
import com.metrolist.music.ui.menu.YouTubePlaylistMenu
import com.metrolist.music.ui.menu.YouTubeSongMenu
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.discovery.HomeArtistMix
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.ui.utils.resize
import com.metrolist.music.ui.utils.revealMask
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.ArtistViewModel
import com.metrolist.lastfm.LastFM
import com.metrolist.lastfm.LastFmArtistInfo
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import sv.lib.squircleshape.SquircleShape
import com.metrolist.music.ui.component.StarSoundFolioTertiaryButton
import java.text.NumberFormat

@Composable
fun ArtistScreen(
    navController: NavController,
    viewModel: ArtistViewModel = hiltViewModel(),
    portraitSourceKey: String? = null,
) {
    val libraryArtist by viewModel.libraryArtist.collectAsState()
    val portraitFlightActive = LocalArtistPortraitTransitionActive.current
    val portraitSeed =
        LocalArtistPortraitNavigation.current?.seed?.takeIf {
            it.artistId == viewModel.artistId &&
                (if (portraitSourceKey == null) portraitFlightActive else it.sourceKey == portraitSourceKey)
        }
    val flightArtwork = remember(viewModel.artistId) { portraitSeed?.artwork }
    val reducedMotion = rememberReducedMotion()
    var portraitSettled by
        rememberSaveable(viewModel.artistId) {
            mutableStateOf(portraitSeed == null || reducedMotion)
        }
    LaunchedEffect(viewModel.artistId, reducedMotion) {
        if (!portraitSettled) {
            if (!reducedMotion) delay(IrideExpansionMotion.OpeningDuration.toLong())
            portraitSettled = true
        }
    }
    val thumbnail = viewModel.artistPage?.artist?.thumbnail ?: libraryArtist?.artist?.thumbnailUrl ?: portraitSeed?.thumbnailUrl
    val portraitArtwork by
        rememberIrideArtistArtwork(
            artistId = viewModel.artistId,
            url = thumbnail?.resize(1200, 1200),
            artistName = viewModel.artistPage?.artist?.title ?: libraryArtist?.artist?.name ?: portraitSeed?.name,
            channelId = viewModel.artistPage?.artist?.channelId ?: libraryArtist?.artist?.channelId,
            externalEnabled =
                libraryArtist?.artist?.isPodcastChannel != true &&
                    viewModel.artistId.startsWith("UC") &&
                    viewModel.artistPage?.artist?.isProfile != true,
            highResolution = true,
            detailResolutionOverride = 1920,
        )
    val portraitNavigation = LocalArtistPortraitNavigation.current
    val targetState = LocalAnimatedVisibilityScope.current?.transition?.targetState
    val expansionBackdrop = LocalIrideExpansionBackdrop.current
    val exitingPage = targetState == EnterExitState.PostExit ||
        (targetState == EnterExitState.PreEnter && expansionBackdrop?.returning == true)
    val pageArtwork =
        if (!portraitSettled) flightArtwork ?: portraitArtwork
        else {
            val handoffArtwork = portraitSeed?.artwork ?: flightArtwork
            portraitArtwork?.takeIf {
                // The full-size portrait may resolve to a different URL after the flight.
                it.bitmap.width > (handoffArtwork?.bitmap?.width ?: 0)
            } ?: handoffArtwork ?: portraitArtwork
        }
    val appleMusicEditorial by viewModel.appleMusicEditorial.collectAsState()
    // Keep the bitmap already on screen while its layer travels back to the tile.
    var displayedArtwork by remember(viewModel.artistId) { mutableStateOf<IrideArtistArtwork?>(null) }
    val profileArtwork = pageArtwork
    val artistArtwork = if (exitingPage) displayedArtwork ?: profileArtwork else profileArtwork
    SideEffect { if (!exitingPage) displayedArtwork = artistArtwork }
    // Only the original YouTube portrait can upgrade the shared navigation tile.
    LaunchedEffect(pageArtwork, portraitSettled) {
        if (portraitSettled && !exitingPage) pageArtwork?.let { portraitNavigation?.upgrade(viewModel.artistId, it) }
    }
    var savedPigment by rememberSaveable(viewModel.artistId) { mutableStateOf<Int?>(null) }
    val artworkPigment = artistArtwork?.tint?.let { tint ->
        val channelSpread = maxOf(tint.red, tint.green, tint.blue) - minOf(tint.red, tint.green, tint.blue)
        val brightness = (tint.red + tint.green + tint.blue) / 3f
        if (channelSpread < 0.12f && brightness > 0.55f) Color.Black else tint
    }
    val artistBackground = artworkPigment?.takeUnless { exitingPage }
        ?: savedPigment?.let { Color(it) } ?: artworkPigment ?: Color.Black
    SideEffect {
        if (!exitingPage && artworkPigment != null) savedPigment = artworkPigment.toArgb()
    }
    IrideArtworkSurface(
        backgroundColor = artistBackground,
        contentColor = Color.White,
        paintBackground = false,
        lowPerformanceSurfaceColor = artistBackground,
    ) {
        ArtistScreenContent(
            navController = navController,
            viewModel = viewModel,
            artistArtwork = artistArtwork,
            appleMusicEditorial = appleMusicEditorial,
            portraitSourceKey = portraitSourceKey,
            artistBackdropColor = artistBackground,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ArtistScreenContent(
    navController: NavController,
    viewModel: ArtistViewModel,
    artistArtwork: IrideArtistArtwork?,
    appleMusicEditorial: com.metrolist.music.data.remote.AppleMusicArtistEditorial?,
    portraitSourceKey: String?,
    artistBackdropColor: Color,
) {
    val menuState = LocalMenuState.current
    val uriHandler = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()
    val playerConnection = LocalPlayerConnection.current ?: return
    val listenTogetherManager = LocalListenTogetherManager.current
    val isGuest = listenTogetherManager?.isInRoom == true && !listenTogetherManager.isHost
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val queueSourceRoute by playerConnection.queueSourceRoute.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val artistPage = viewModel.artistPage
    val trackGenres by viewModel.trackGenres.collectAsState()
    val cachedListeners by viewModel.cachedListeners.collectAsState()
    val generatedArtistMixes by viewModel.generatedArtistMixes.collectAsState()
    LaunchedEffect(artistPage) { viewModel.loadGeneratedArtistMixes(artistPage) }
    val playlistSection = artistPage?.sections?.firstOrNull { section ->
        section.items.any { it is PlaylistItem }
    }
    val hasPlaylistSection = playlistSection != null
    val reducedMotion = rememberReducedMotion()
    val libraryArtist by viewModel.libraryArtist.collectAsState()
    val isChannelSubscribed by viewModel.isChannelSubscribed.collectAsState()
    val librarySongs by viewModel.librarySongs.collectAsState()
    val libraryHasSongs by viewModel.libraryHasSongs.collectAsState()
    val libraryAlbums by viewModel.libraryAlbums.collectAsState()
    val recentAlbum by viewModel.recentAlbum.collectAsState()
    val expandedTopSongs by viewModel.expandedTopSongs.collectAsState()
    val hideExplicit by rememberPreference(key = HideExplicitKey, defaultValue = false)
    val showArtistDescription by
        rememberPreference(key = ShowArtistDescriptionKey, defaultValue = true)
    val showArtistSubscriberCount by
        rememberPreference(key = ShowArtistSubscriberCountKey, defaultValue = true)
    // Match Mochy Music's ArtistDesign.kt portrait framing (GPL-3.0, bb90ad3f).
    val configuration = LocalConfiguration.current
    val landscape = configuration.screenWidthDp > configuration.screenHeightDp
    val imageAspectRatio = 1f
    val bannerHeight = configuration.screenHeightDp.dp * (if (landscape) 1f else 0.56f)
    val imageHeight = minOf(bannerHeight, configuration.screenWidthDp.dp / imageAspectRatio)
    val irideHorizontalPadding = 20.dp

    val albumsTitles =
        remember(artistPage) {
            artistPage
                ?.sections
                ?.filter { it.title.contains("Album", ignoreCase = true) }
                ?.flatMap { it.items }
                ?.filterIsInstance<AlbumItem>()
                ?.map { it.title.lowercase().trim() }
                ?.toSet() ?: emptySet()
        }

    val essentialAlbums =
        remember(artistPage, expandedTopSongs) {
            val albumSection =
                artistPage?.sections?.firstOrNull { section ->
                    section.title.contains("Album", ignoreCase = true) &&
                        !section.title.contains("Single", ignoreCase = true) &&
                        !section.title.contains("EP", ignoreCase = true)
                }
            val albums = albumSection?.items?.filterIsInstance<AlbumItem>() ?: emptyList()
            val isFamous =
                hasLargeAudience(artistPage?.monthlyListenerCount) ||
                    hasLargeAudience(artistPage?.subscriberCountText)
            if (albums.size < 8 || !isFamous) {
                emptyList()
            } else {
                val topSongsSection =
                    artistPage?.sections?.firstOrNull { section ->
                        (section.items.firstOrNull() as? SongItem)?.album != null
                    }
                val shelfTopSongs =
                    topSongsSection?.items?.filterIsInstance<SongItem>() ?: emptyList()
                val topSongs =
                    expandedTopSongs?.takeIf { it.size > shelfTopSongs.size } ?: shelfTopSongs

                val albumsById = albums.associateBy { it.id }
                val albumsByTitle = albums.associateBy { it.title.lowercase().trim() }
                val ranked = LinkedHashSet<AlbumItem>()
                topSongs.forEach { song ->
                    val album =
                        song.album?.id?.let(albumsById::get)
                            ?: song.album?.name?.lowercase()?.trim()?.let(albumsByTitle::get)
                    album?.let(ranked::add)
                }
                albums.forEach(ranked::add)
                ranked.take(4).sortedByReleaseDate()
            }
        }

    val lazyListState = rememberLazyListState()
    val headerVisible by remember(lazyListState) {
        derivedStateOf {
            val visibleItems = lazyListState.layoutInfo.visibleItemsInfo
            visibleItems.isEmpty() || visibleItems.any { it.key == "header" }
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    var showLocal by rememberSaveable { mutableStateOf(false) }
    val density = LocalDensity.current
    val headerPull = rememberRubberBandPull()
    val artworkCaptureProgress = remember { Animatable(1f) }
    LaunchedEffect(artistArtwork, reducedMotion) {
        artworkCaptureProgress.snapTo(0f)
        artworkCaptureProgress.animateTo(1f, tween(if (reducedMotion) 0 else IrideExpansionMotion.Dissolve))
    }
    var headerRevealed by rememberSaveable(viewModel.artistId) { mutableStateOf(false) }

    val portraitFlightActive = LocalArtistPortraitTransitionActive.current
    val portraitSeed = LocalArtistPortraitNavigation.current?.seed?.takeIf {
        it.artistId == viewModel.artistId &&
            (if (portraitSourceKey == null) portraitFlightActive else it.sourceKey == portraitSourceKey)
    }
    val artistName = artistPage?.artist?.title?.takeIf(String::isNotBlank)
        ?: libraryArtist?.artist?.name?.takeIf(String::isNotBlank)
        ?: portraitSeed?.name?.takeIf(String::isNotBlank)
    var lastFmArtistInfo by remember(viewModel.artistId) { mutableStateOf<LastFmArtistInfo?>(null) }
    var lastFmArtistInfoLoadedName by remember(viewModel.artistId) { mutableStateOf<String?>(null) }
    var lastFmArtistInfoLoading by remember(viewModel.artistId) { mutableStateOf(false) }
    LaunchedEffect(artistName, showLocal, showArtistDescription, showArtistSubscriberCount) {
        val name = artistName?.trim()?.takeIf(String::isNotEmpty) ?: return@LaunchedEffect
        if (showLocal || (!showArtistDescription && !showArtistSubscriberCount) || name == lastFmArtistInfoLoadedName) {
            return@LaunchedEffect
        }
        if (!LastFM.hasApiKey()) {
            lastFmArtistInfoLoadedName = name
            return@LaunchedEffect
        }
        lastFmArtistInfo = null
        lastFmArtistInfoLoading = true
        try {
            lastFmArtistInfo = withContext(Dispatchers.IO) {
                LastFM.getArtistInfo(name, configuration.locales[0].language).getOrNull()
            }
            lastFmArtistInfoLoadedName = name
        } finally {
            lastFmArtistInfoLoading = false
        }
    }
    val visibilityScope = LocalAnimatedVisibilityScope.current
    val portraitTransitionActive = LocalArtistPortraitTransitionActive.current
    val expansionBackdrop = LocalIrideExpansionBackdrop.current
    val pageEntryId = LocalCollectionSourceEntry.current
    val panelContentMotion = rememberIrideExpansionMotion(
        anchor = portraitSeed?.anchor?.takeUnless { reducedMotion },
        visibility = visibilityScope,
        active = portraitTransitionActive && !reducedMotion,
        onDismiss = { navController.popBackStack() },
        artistPortrait = true,
    )

    val editorialEnabled = libraryArtist?.artist?.isPodcastChannel != true &&
        libraryArtist?.artist?.isPrivatelyOwnedArtist != true &&
        libraryArtist?.artist?.isLocal != true && artistPage?.artist?.isProfile != true
    val releaseTitle = recentAlbum?.album?.album?.title
    LaunchedEffect(artistName, editorialEnabled, releaseTitle) {
        viewModel.loadAppleMusicEditorial(artistName.takeIf { editorialEnabled }, releaseTitle)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.loadAppleMusicEditorial(artistName.takeIf { editorialEnabled }, releaseTitle)
    }

    LaunchedEffect(libraryArtist) {
        showLocal = libraryArtist?.artist?.isLocal == true
    }

    var showLocalInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(showLocal) {
        viewModel.setLibraryContentActive(showLocal)
        if (showLocalInitialized) {
            lazyListState.animateScrollToItem(0)
        } else {
            showLocalInitialized = true
        }
    }

    val artistLoadFailed = viewModel.artistPageLoadFailed && !showLocal
    val artistLoading = artistPage == null && !showLocal && !artistLoadFailed
    val thumbnail = artistPage?.artist?.thumbnail ?: libraryArtist?.artist?.thumbnailUrl
    var artworkHeightPx by remember(viewModel.artistId) { mutableIntStateOf(0) }
    val artistArtworkScroll: () -> Float = {
        val header = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "header" }
        when {
            header != null -> (-header.offset).coerceAtLeast(0).toFloat()
            lazyListState.firstVisibleItemIndex > 0 -> artworkHeightPx.toFloat().coerceAtLeast(1f)
            else -> lazyListState.firstVisibleItemScrollOffset.toFloat()
        }
    }
    val statusTopPadding = iridePageStatusBarTopPadding()
    val controlsBottomPx = with(density) {
        (statusTopPadding + StarSoundFolio.ControlsTopSpacing + StarSoundFolio.ControlsHeight).toPx()
    }
    val showArtistArtwork = artistArtwork != null || thumbnail != null || artistLoading
    val titleTop = if (showArtistArtwork) {
        (imageHeight - StarSoundFolio.ArtistTitleOverlap).coerceAtLeast(0.dp)
    } else 80.dp
    val initialTitleTopPx = with(density) { titleTop.toPx() }
    val blurLeadPx = with(density) { StarSoundFolio.ArtistPhotoBlurLead.toPx() }
    val blurFinishGapPx = with(density) { StarSoundFolio.TopScrimFadeHeight.toPx() }
    val artistTitleTop: () -> Float = {
        val header = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "header" }
        when {
            header != null -> header.offset + lazyListState.layoutInfo.beforeContentPadding + initialTitleTopPx
            lazyListState.firstVisibleItemIndex > 0 -> Float.NEGATIVE_INFINITY
            else -> initialTitleTopPx - lazyListState.firstVisibleItemScrollOffset
        }
    }
    val artistBlurProgress: () -> Float = {
        artistPhotoBlurProgress(artistTitleTop(), initialTitleTopPx, controlsBottomPx, blurLeadPx, blurFinishGapPx)
    }
    val artistStatusScrimVisible by remember(lazyListState, showArtistArtwork, initialTitleTopPx, controlsBottomPx) {
        derivedStateOf { showArtistArtwork && artistTitleTop() <= controlsBottomPx }
    }

    val restoringPortrait = portraitTransitionActive && panelContentMotion != null &&
        expansionBackdrop?.returning == true && expansionBackdrop.entryId != pageEntryId
    val closingPortrait = restoringPortrait && visibilityScope?.transition?.currentState != EnterExitState.PreEnter
    val returnWithDissolve = remember(closingPortrait) {
        closingPortrait && (artistArtwork == null || artworkHeightPx <= 0 ||
            artistArtworkScroll() >= artworkHeightPx)
    }
    val restorePortraitPosition = closingPortrait && !returnWithDissolve
    Box(Modifier.fillMaxSize().measureIrideExpansion(panelContentMotion)) {
    Box(
        modifier = Modifier.fillMaxSize()
            .then(irideExpansionOverlayModifier {
                portraitTransitionActive && panelContentMotion != null &&
                    (visibilityScope?.transition?.isRunning == true || expansionBackdrop?.visible == true)
            })
            .clipIrideExpansion(panelContentMotion)
            .then(if (panelContentMotion != null) irideExpansionPanelModifier(
                panelContentMotion, sourceRoundness = 0.5f, continuousCorners = false, tileBorder = portraitSeed?.borderColor,
            ) else Modifier)
            .then(pageEntryId?.let { irideExpansionBackdropModifier(it, backgroundColor = artistBackdropColor) } ?: Modifier)
    ) {
        CompositionLocalProvider(
            LocalArtistControlMotion provides null,
            LocalFolioTypewriterFont provides InterFontFamily,
            LocalIrideExpansionContentMotion provides panelContentMotion,
        ) {
        IrideCollectionPageLayout(
            lowPerformancePanelColor = artistBackdropColor,
            background = {
                val backgroundTint = artistBackdropColor
                Box(Modifier.fillMaxSize()) {
                    IrideArtistBackground(
                        tint = backgroundTint,
                        modifier = Modifier.invalidateFrostOnChanges {
                            visibilityScope?.transition?.currentState
                            visibilityScope?.transition?.targetState
                            expansionBackdrop?.visible
                            backgroundTint
                        },
                    )
                    Box(
                        Modifier.fillMaxWidth()
                            .invalidateFrostOnChanges {
                                artworkCaptureProgress.value
                                headerPull.offset
                                artistArtworkScroll()
                                artistBlurProgress()
                                backgroundTint
                            }
                            .height(bannerHeight),
                    ) {
                        Box(
                            Modifier.fillMaxWidth()
                                .height(imageHeight)
                                .align(Alignment.TopCenter)
                                // Measure visible photo bounds even when navigation restores below the header.
                                .onSizeChanged { artworkHeightPx = it.height },
                        ) {
                            val portraitRestorationFactor: () -> Float = {
                                if (restorePortraitPosition) {
                                    IrideExpansionMotion.restorationProgress(panelContentMotion.fraction)
                                } else {
                                    1f
                                }
                            }
                            val portraitScroll: () -> Float = { artistArtworkScroll() * portraitRestorationFactor() }
                            val portraitBlur: () -> Float = { artistBlurProgress() * portraitRestorationFactor() }
                            val portraitStretch: () -> Float = {
                                val height = artworkHeightPx.coerceAtLeast(1)
                                1f + (headerPull.offset / height).coerceAtLeast(0f) * portraitRestorationFactor()
                            }
                            val portraitFinishOpacity: () -> Float = {
                                val motion = panelContentMotion
                                if (returnWithDissolve || motion == null || motion.frame.isEmpty) {
                                    1f
                                } else {
                                    val panel = motion.aperture
                                    val panelScale = panel.width / motion.frame.width
                                    val photoBottom = (artworkHeightPx - portraitScroll()) * portraitStretch()
                                    IrideExpansionMotion.artistGradientAlpha(
                                        motion.fraction, photoBottom * panelScale, panel.height,
                                    )
                                }
                            }
                            Box(
                                Modifier.fillMaxSize()
                                    .graphicsLayer {
                                        val stretch = portraitStretch()
                                        scaleX = stretch
                                        scaleY = stretch
                                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                                    }
                                    .graphicsLayer {
                                        translationY = -portraitScroll()
                                        // Keep the parallax image and its gradient inside the same header.
                                        clip = true
                                    }
                                    .artistPortraitFadeIntoBackground(fadeStart = 0.64f, opacity = portraitFinishOpacity),
                            ) {
                                if (artistArtwork != null) {
                                    IrideArtistArtworkImage(
                                        artwork = artistArtwork,
                                        scrollOffset = portraitScroll,
                                        blurProgress = portraitBlur,
                                        pullOffset = { 0f },
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }
            },
            title = artistName.orEmpty(),
            showTopBar = true,
            state = lazyListState,
            pageTransitionKey = listOf(viewModel.artistId, showLocal),
            listModifier = panelContentMotion?.let { irideExpansionContentModifier(it, closingPortrait) } ?: Modifier,
            topBarModifier = irideExpansionControlsModifier(panelContentMotion, closing = closingPortrait),
            navigationIcon = if (gestureNavigationEnabled()) null else ({ IridePageBackButton(navController) }),
            actions = {
                IrideOutlineIconButton(
                    onClick = { viewModel.toggleChannelSubscription() },
                    icon = if (isChannelSubscribed) {
                        R.drawable.ic_widget_star_nav
                    } else {
                        R.drawable.ic_widget_star_outline_nav
                    },
                    contentDescription = stringResource(
                        if (isChannelSubscribed) R.string.remove_from_library else R.string.add_to_library,
                    ),
                    size = 40.dp,
                    iconSize = 20.dp,
                    enabled = artistPage != null || libraryArtist != null,
                    pressEffect = IridePressEffect.Punch,
                )
                SongMenuIconButton(
                    modifier = Modifier.size(StarSoundFolio.ControlsTouchTargetSize),
                    enabled = libraryArtist != null || artistPage?.artist != null,
                    onClick = {
                        val savedArtist = libraryArtist
                        val onlineArtist = artistPage?.artist
                        menuState.show(anchored = true) {
                            if (savedArtist != null) {
                                ArtistMenu(
                                    originalArtist = savedArtist,
                                    coroutineScope = coroutineScope,
                                    onDismiss = menuState::dismiss,
                                    onSelectLibraryView = if (savedArtist.artist.isLocal || onlineArtist == null) null else {
                                        { useLibrary -> showLocal = useLibrary }
                                    },
                                    libraryViewActive = showLocal,
                                )
                            } else if (onlineArtist != null) {
                                YouTubeArtistMenu(
                                    artist = onlineArtist,
                                    onDismiss = menuState::dismiss,
                                )
                            }
                        }
                    },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.more_vert),
                        contentDescription = stringResource(R.string.more_options),
                    )
                }
            },
            showTopScrim = artistStatusScrimVisible,
            topScrimFadeDurationMillis = 250,
            topScrimColor = artistBackdropColor,
            animateTopScrimColor = false,
            backgroundFrostUsesStableBlur = true,
            showPageTitle = false,
            contentTopPadding = 0.dp,
            overscrollPull = headerPull,
            bottomPadding =
                LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding(),
        ) {
            item(key = "header") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = irideHorizontalPadding)
                        .padding(top = titleTop),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val irideNameStyle = TextStyle(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        lineHeight = 40.sp,
                        letterSpacing = (-0.06).em,
                    )
                    IrideArtistEditorialTitle(
                        artistId = viewModel.artistId,
                        artistName = artistName.orEmpty(),
                        logoUrl = appleMusicEditorial?.logoUrl,
                        logoAspect = appleMusicEditorial?.logoAspect ?: 3f,
                        style = irideNameStyle,
                        color = MaterialTheme.colorScheme.onBackground,
                        animateTitle = !headerRevealed,
                        onTitleTyped = { headerRevealed = true },
                    )
                    val shuffleEndpointForPlay = artistPage?.artist?.shuffleEndpoint?.takeUnless { showLocal }
                    val artistTopSongs = remember(artistPage, expandedTopSongs, showLocal) {
                        if (showLocal) {
                            emptyList()
                        } else {
                            val shelfSongs = artistPage?.sections
                                ?.firstOrNull { (it.items.firstOrNull() as? SongItem)?.album != null }
                                ?.items
                                ?.filterIsInstance<SongItem>()
                                ?.distinctBy { it.id }
                                .orEmpty()
                            expandedTopSongs?.takeIf { it.size > shelfSongs.size } ?: shelfSongs
                        }
                    }
                    if (libraryArtist?.artist?.isPodcastChannel != true && artistPage?.artist?.isProfile != true) {
                        ArtistHeaderStats(
                            listeners = when {
                                showLocal -> null
                                artistPage != null -> artistPage.monthlyListenerCount
                                else -> cachedListeners
                            },
                            genres = trackGenres,
                            reducedMotion = reducedMotion,
                        )
                    }
                    val canShufflePlay =
                        shuffleEndpointForPlay != null || artistTopSongs.isNotEmpty() || libraryHasSongs
                    val canPlayArtistSongs = artistTopSongs.isNotEmpty() || libraryHasSongs
                    val isThisArtistQueueLoaded = queueSourceRoute == AppRoutes.artist(viewModel.artistId)
                    StarSoundFolioCollectionControlPanel(
                        leadingAction = StarSoundFolioCollectionAction(
                            icon = R.drawable.shuffle,
                            contentDescription = stringResource(R.string.shuffle),
                            onClick = {
                                if (!isGuest) {
                                    if (shuffleEndpointForPlay != null) {
                                        playerConnection.playQueue(
                                            YouTubeQueue(
                                                shuffleEndpointForPlay,
                                                sourceRoute = AppRoutes.artist(viewModel.artistId),
                                            )
                                        )
                                    } else {
                                        coroutineScope.launch {
                                            val queueItems = if (artistTopSongs.isNotEmpty()) {
                                                withContext(Dispatchers.Default) {
                                                    artistTopSongs.shuffled().map { it.toMediaItem() }
                                                }
                                            } else {
                                                val songs = librarySongs.takeIf { it.isNotEmpty() }
                                                    ?: viewModel.loadLibrarySongsForPlayback()
                                                withContext(Dispatchers.Default) {
                                                    songs.shuffled().map { it.toMediaItem() }
                                                }
                                            }
                                            if (queueItems.isNotEmpty()) {
                                                playerConnection.playQueue(
                                                    ListQueue(
                                                        sourceRoute = AppRoutes.artist(viewModel.artistId),
                                                        title = artistName.orEmpty(),
                                                        items = queueItems,
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = canShufflePlay && !isGuest,
                            pressEffect = IridePressEffect.Spin,
                        ),
                        onPlayClick = {
                            if (isThisArtistQueueLoaded) {
                                playerConnection.togglePlayPause()
                            } else if (artistTopSongs.isNotEmpty()) {
                                playerConnection.playQueue(
                                    ListQueue(
                                        sourceRoute = AppRoutes.artist(viewModel.artistId),
                                        title = artistName.orEmpty(),
                                        items = artistTopSongs.map { it.toMediaItem() },
                                    )
                                )
                            } else {
                                coroutineScope.launch {
                                    val songs = librarySongs.takeIf { it.isNotEmpty() }
                                        ?: viewModel.loadLibrarySongsForPlayback()
                                    if (songs.isNotEmpty()) {
                                        val queueItems = withContext(Dispatchers.Default) {
                                            songs.map { it.toMediaItem() }
                                        }
                                        playerConnection.playQueue(
                                            ListQueue(
                                                sourceRoute = AppRoutes.artist(viewModel.artistId),
                                                title = artistName.orEmpty(),
                                                items = queueItems,
                                                startIndex = 0,
                                            )
                                        )
                                    }
                                }
                            }
                        },
                        isPlaying = isPlaying && isThisArtistQueueLoaded,
                        playEnabled = (canPlayArtistSongs || isThisArtistQueueLoaded) && !isGuest,
                        pressedScale = 0.88f,
                        playSize = 52.dp,
                        modifier = Modifier.width(
                            StarSoundFolio.CollectionActionTouchTargetSize + StarSoundFolio.CollectionPanelButtonSpacing + 52.dp,
                        ).padding(top = 4.dp),
                    )
                }
            }

            if (!showLocal) recentAlbum?.let { release ->
                item(key = "artist_latest_release") {
                    val date by viewModel.recentAlbumPreciseDate.collectAsState()
                    val album = release.album
                    RecentAlbumPanel(
                        album = album,
                        releaseType = release.type,
                        preciseDate = date?.takeIf { it.first == album.id }?.second,
                        modifier = Modifier
                            .fillParentMaxWidth()
                            .padding(horizontal = irideHorizontalPadding)
                            .padding(top = 12.dp)
                            .detailItemEntrance(EntrancePart.Controls),
                        isActive = mediaMetadata?.album?.id == album.id,
                        isPlaying = isPlaying,
                        onClick = { navController.navigate(AppRoutes.album(album.id)) },
                        onLongClick = {
                            menuState.show(anchored = true) {
                                AlbumMenu(
                                    originalAlbum = album,
                                    loadOnlineTracks = true,
                                    navController = navController,
                                    onDismiss = menuState::dismiss,
                                )
                            }
                        },
                    )
                }
            }

            if (artistLoading) {
                item(key = "artist_songs_loading") {
                    StarSoundFolioSectionSkeleton(180.dp, songs = true)
                }
                item(key = "artist_albums_loading") {
                    StarSoundFolioSectionSkeleton(180.dp)
                }
            } else if (artistLoadFailed) {
                item(key = "artist_load_error") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = irideHorizontalPadding, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.artist_page_load_error),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        TextButton(onClick = viewModel::fetchArtistsFromYTM) {
                            Text(stringResource(R.string.retry))
                        }
                    }
                }
            }

            if (showLocal) {
                if (librarySongs.isNotEmpty()) {
                    val savedSongs = librarySongs.take(4)
                    item(key = "local_top_songs") {
                        StarSoundFolioSection(
                            sectionKey = "local_top_songs",
                            modifier = Modifier.animateItem(
                                fadeInSpec = null,
                                placementSpec = if (reducedMotion) null else IrideMotion.PlacementSpec,
                                fadeOutSpec = null,
                            ),
                            placeholder = { StarSoundFolioSectionSkeleton(180.dp, songs = true, songRows = 1) },
                        ) {
                            NavigationTitle(
                                modifier = Modifier.padding(horizontal = irideHorizontalPadding - StarSoundFolio.HorizontalPadding),
                                topPadding = 20.dp,
                                bottomPadding = 4.dp,
                                title = stringResource(R.string.top_songs),
                                showDivider = false,
                                useIrideStyle = true,
                                prominentTitle = true,
                                sentenceCaseTitle = true,
                            )

                            SharedQuickPicksCarousel(
                                items = savedSongs,
                                key = { it.id },
                                loading = false,
                                contentPadding = irideHorizontalPadding - 4.dp,
                            ) { song, itemWidth ->
                                CompositionLocalProvider(LocalItemHorizontalPadding provides false) {
                                    SongListItem(
                                        song = song,
                                        isActive = mediaMetadata?.id == song.id,
                                        isPlaying = isPlaying,
                                        isSwipeable = false,
                                        showDivider = false,
                                        trailingContent = {
                                            SongMenuIconButton(
                                                onClick = {
                                                    menuState.show(anchored = true) {
                                                        SongMenu(
                                                            originalSong = song,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                },
                                            ) {
                                                TrackOverflowIcon()
                                            }
                                        },
                                        modifier = Modifier.width(itemWidth)
                                            .detailItemEntrance(EntrancePart.Track)
                                            .starSoundFolioCombinedClickable(
                                                explicitTrack = song.song.explicit,
                                                onClick = {
                                                    if (!isGuest) {
                                                        if (song.id == mediaMetadata?.id) {
                                                            playerConnection.togglePlayPause()
                                                        } else {
                                                            playerConnection.playQueue(
                                                                ListQueue(
                                                                    sourceRoute = AppRoutes.artist(viewModel.artistId),
                                                                    title = artistName.orEmpty(),
                                                                    items = librarySongs.map { it.toMediaItem() },
                                                                    startIndex = librarySongs.indexOfFirst { it.id == song.id },
                                                                )
                                                            )
                                                        }
                                                    }
                                                },
                                                onLongClick = {
                                                    menuState.show(anchored = true) {
                                                        SongMenu(
                                                            originalSong = song,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                },
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }

                if (libraryAlbums.isNotEmpty()) {
                    val filteredLibraryAlbums = libraryAlbums.filter { album ->
                        !hideExplicit || !album.album.explicit
                    }

                    if (filteredLibraryAlbums.isNotEmpty()) {

                        item(key = "local_albums_list") {
                            StarSoundFolioSection(
                                sectionKey = "local_albums",
                                modifier =
                                    Modifier.animateItem(
                                        fadeInSpec = null,
                                        placementSpec = if (reducedMotion) null else IrideMotion.PlacementSpec,
                                        fadeOutSpec = null,
                                    ),
                                placeholder = { StarSoundFolioSectionSkeleton(180.dp) },
                            ) {
                                NavigationTitle(
                                    modifier = Modifier.padding(horizontal = irideHorizontalPadding - StarSoundFolio.HorizontalPadding),
                                    topPadding = 20.dp,
                                    bottomPadding = 4.dp,
                                    title = stringResource(R.string.albums),
                                    showDivider = false,
                                    useIrideStyle = true,
                                    prominentTitle = true,
                                    sentenceCaseTitle = true,
                                    onClick = { navController.navigate(AppRoutes.artistAlbums(viewModel.artistId)) },
                                )

                                val rowState = rememberLazyListState()
                                LazyRow(
                                    state = rowState,
                                    overscrollEffect = null,
                                    modifier = Modifier.rubberBandOverscroll(Orientation.Horizontal, rowState),
                                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                                    contentPadding = PaddingValues(horizontal = irideHorizontalPadding),
                                ) {
                                    items(
                                        items = filteredLibraryAlbums,
                                        key = { "local_album_${it.id}_${filteredLibraryAlbums.indexOf(it)}" },
                                    ) { album ->
                                        AlbumGridItem(
                                            album = album,
                                            isActive = mediaMetadata?.album?.id == album.id,
                                            isPlaying = isPlaying,
                                            coroutineScope = coroutineScope,
                                            size = 180.dp,
                                            modifier =
                                                Modifier.starSoundFolioCombinedClickable(
                                                        onClick = { navController.navigate(AppRoutes.album(album.id)) },
                                                        onLongClick = {
                                                            menuState.show(anchored = true) {
                                                                AlbumMenu(
                                                                    originalAlbum = album,
                                                                    navController = navController,
                                                                    onDismiss = menuState::dismiss,
                                                                )
                                                            }
                                                        },
                                                    )
                                                    .animateItem(fadeInSpec = null, placementSpec = IrideMotion.PlacementSpec),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                var essentialAlbumsRendered = false
                artistPage?.sections?.fastForEach { section ->
                    if (section.items.isNotEmpty()) {
                        val isSinglesSection =
                            section.title.contains("Single", ignoreCase = true) ||
                                section.title.contains("EP", ignoreCase = true)
                        val filteredItemsUnsorted =
                            section.items.filter { item ->
                                val isDuplicate =
                                    isSinglesSection &&
                                        item is AlbumItem &&
                                        albumsTitles.contains(item.title.lowercase().trim())
                                !isDuplicate
                            }

                        val isAlbumOrSingleEpSection =
                            section.title.contains("Album", ignoreCase = true) ||
                                section.title.contains("Single", ignoreCase = true) ||
                                section.title.contains("EP", ignoreCase = true)
                        val filteredItems =
                            if (isAlbumOrSingleEpSection) {
                                filteredItemsUnsorted.filterIsInstance<AlbumItem>()
                            } else {
                                filteredItemsUnsorted
                            }

                        if (filteredItems.isNotEmpty()) {
                            val isTopSongsShelf =
                                (filteredItems.firstOrNull() as? SongItem)?.album != null

                            if (isTopSongsShelf) {
                                val shelfTopSongs =
                                    filteredItems.distinctBy { it.id }.filterIsInstance<SongItem>()
                                val topSongs =
                                    expandedTopSongs?.takeIf { it.size > shelfTopSongs.size }
                                        ?: shelfTopSongs
                                item(key = "top_songs_carousel_${section.title}") {
                                    StarSoundFolioSection(
                                        sectionKey = "online_${section.title}",
                                        modifier =
                                            Modifier.animateItem(
                                                fadeInSpec = null,
                                                placementSpec = if (reducedMotion) null else IrideMotion.PlacementSpec,
                                                fadeOutSpec = null,
                                            ),
                                        placeholder = { StarSoundFolioSectionSkeleton(180.dp, songs = true, songRows = 1) },
                                    ) {
                                        NavigationTitle(
                                            modifier = Modifier.padding(horizontal = irideHorizontalPadding - StarSoundFolio.HorizontalPadding),
                                            topPadding = 20.dp,
                                            bottomPadding = 4.dp,
                                            title = stringResource(R.string.viral_tracks),
                                            showDivider = false,
                                            useIrideStyle = true,
                                            prominentTitle = true,
                                            sentenceCaseTitle = true,
                                            onClick = null,
                                        )

                                        SharedQuickPicksCarousel(
                                            items = topSongs,
                                            key = { it.id },
                                            loading = false,
                                            contentPadding = irideHorizontalPadding - 4.dp,
                                            usePager = true,
                                            minimumRows = 1,
                                        ) { song, itemWidth ->
                                            CompositionLocalProvider(LocalItemHorizontalPadding provides false) {
                                            YouTubeListItem(
                                                item = song,
                                                isActive = mediaMetadata?.id == song.id,
                                                isPlaying = isPlaying,
                                                isSwipeable = false,
                                                showDivider = false,
                                                trailingContent = {
                                                    SongMenuIconButton(
                                                        onClick = {
                                                            menuState.show(anchored = true) {
                                                                YouTubeSongMenu(
                                                                    song = song,
                                                                    navController = navController,
                                                                    onDismiss = menuState::dismiss,
                                                                )
                                                            }
                                                        }
                                                    ) {
                                                        TrackOverflowIcon()
                                                    }
                                                },
                                                modifier = Modifier.width(itemWidth)
                                                        .detailItemEntrance(EntrancePart.Track)
                                                        .starSoundFolioCombinedClickable(
                                                            explicitTrack = song.isExplicitSong(),
                                                            onClick = {
                                                                if (!isGuest) {
                                                                    if (song.id == mediaMetadata?.id) {
                                                                        playerConnection.togglePlayPause()
                                                                    } else {
                                                                        playerConnection.playQueue(
                                                                            ListQueue(
                                                                                sourceRoute = AppRoutes.artist(viewModel.artistId),
                                                                                title = section.title,
                                                                                items = topSongs.map { it.toMediaItem() },
                                                                                startIndex =
                                                                                    topSongs.indexOfFirst { it.id == song.id },
                                                                            )
                                                                        )
                                                                    }
                                                                }
                                                            },
                                                            onLongClick = {
                                                                menuState.show(anchored = true) {
                                                                    YouTubeSongMenu(
                                                                        song = song,
                                                                        navController = navController,
                                                                        onDismiss = menuState::dismiss,
                                                                    )
                                                                }
                                                            },
                                                        ),
                                            )
                                            }
                                        }
                                    }
                                }

                                if (essentialAlbums.isNotEmpty() && !essentialAlbumsRendered) {
                                    essentialAlbumsRendered = true

                                    item(key = "essential_albums_row") {
                                        StarSoundFolioSection(
                                            sectionKey = "essential_albums",
                                            modifier =
                                                Modifier.animateItem(
                                                    fadeInSpec = null,
                                                    placementSpec = if (reducedMotion) null else IrideMotion.PlacementSpec,
                                                    fadeOutSpec = null,
                                                ),
                                            placeholder = { StarSoundFolioSectionSkeleton(270.dp) },
                                        ) {
                                            NavigationTitle(
                                                modifier = Modifier.padding(horizontal = irideHorizontalPadding - StarSoundFolio.HorizontalPadding),
                                                topPadding = 20.dp,
                                                bottomPadding = 4.dp,
                                                title = stringResource(R.string.essential_albums),
                                                showDivider = false,
                                                useIrideStyle = true,
                                                prominentTitle = true,
                                                sentenceCaseTitle = true,
                                            )

                                            val rowState = rememberLazyListState()
                                            LazyRow(
                                                state = rowState,
                                                overscrollEffect = null,
                                                modifier = Modifier.rubberBandOverscroll(Orientation.Horizontal, rowState),
                                                horizontalArrangement = Arrangement.spacedBy(0.dp),
                                                contentPadding = PaddingValues(horizontal = irideHorizontalPadding),
                                            ) {
                                                items(items = essentialAlbums, key = { "essential_album_${it.id}" }) { album ->
                                                    YouTubeGridItem(
                                                        item = album,
                                                        showAlbumArtistSubtitle = false,
                                                        isActive = mediaMetadata?.album?.id == album.id,
                                                        isPlaying = isPlaying,
                                                        coroutineScope = coroutineScope,
                                                        size = 270.dp,
                                                        thumbnailShape = FolioShape(270.dp * 0.06f),
                                                        hairlineBorder = true,
                                                        modifier =
                                                            Modifier.detailItemEntrance(EntrancePart.Card)
                                                                .starSoundFolioCombinedClickable(
                                                                    onClick = { navController.navigate(AppRoutes.album(album.id)) },
                                                                    onLongClick = {
                                                                        menuState.show(anchored = true) {
                                                                            AlbumMenu(
                                                                                originalAlbum = album.toAlbumEntity(),
                                                                                loadOnlineTracks = true,
                                                                                navController = navController,
                                                                                onDismiss = menuState::dismiss,
                                                                            )
                                                                        }
                                                                    },
                                                                )
                                                                .animateItem(fadeInSpec = null, placementSpec = IrideMotion.PlacementSpec),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                item(key = "section_list_${section.title}") {
                                    StarSoundFolioSection(
                                        sectionKey = "online_${section.title}",
                                        modifier =
                                            Modifier.animateItem(
                                                fadeInSpec = null,
                                                placementSpec = if (reducedMotion) null else IrideMotion.PlacementSpec,
                                                fadeOutSpec = null,
                                            ),
                                        placeholder = { StarSoundFolioSectionSkeleton(180.dp, songs = false) },
                                    ) {
                                        NavigationTitle(
                                            modifier = Modifier.padding(horizontal = irideHorizontalPadding - StarSoundFolio.HorizontalPadding),
                                            topPadding = 20.dp,
                                            bottomPadding = 4.dp,
                                            title = section.title,
                                            showDivider = false,
                                            useIrideStyle = true,
                                            prominentTitle = true,
                                            sentenceCaseTitle = true,
                                            onClick = null,
                                        )

                                        val isAlbumSection = section.title.contains("Album", ignoreCase = true)
                                        val isVideoSection =
                                            section.title.contains("Video", ignoreCase = true) ||
                                                section.title.contains("Performance", ignoreCase = true) ||
                                                section.items.all { it is SongItem && it.isVideoSong }
                                        val rowState = rememberLazyListState()
                                        val orderedRowIds = remember(filteredItems) { filteredItems.map { it.id } }
                                        var previousRowIds by rememberSaveable { mutableStateOf(orderedRowIds) }
                                        LaunchedEffect(orderedRowIds) {
                                            if (previousRowIds != orderedRowIds) {
                                                rowState.scrollToItem(0)
                                                previousRowIds = orderedRowIds
                                            }
                                        }
                                        LazyRow(
                                            state = rowState,
                                            overscrollEffect = null,
                                            modifier = Modifier.rubberBandOverscroll(Orientation.Horizontal, rowState),
                                            horizontalArrangement = Arrangement.spacedBy(0.dp),
                                            contentPadding = PaddingValues(horizontal = irideHorizontalPadding),
                                        ) {
                                            if (section === playlistSection) {
                                                items(
                                                    items = generatedArtistMixes,
                                                    key = { "official_artist_mix_${it.id}" },
                                                ) { mix ->
                                                    ArtistMixPlaylistTile(mix, navController)
                                                }
                                            }
                                            items(
                                                items = filteredItems.distinctBy { it.id },
                                                key = { "youtube_album_${it.id}" },
                                            ) { item ->
                                                val isVideo = item is SongItem && (isVideoSection || item.isVideoSong)
                                                YouTubeGridItem(
                                                    item = item,
                                                    showAlbumArtistSubtitle = false,
                                                    isActive =
                                                        when (item) {
                                                            is SongItem -> mediaMetadata?.id == item.id
                                                            is AlbumItem -> mediaMetadata?.album?.id == item.id
                                                            else -> false
                                                        },
                                                    isPlaying = isPlaying,
                                                    coroutineScope = coroutineScope,
                                                    thumbnailRatio = if (isVideo) StarSoundFolio.VideoThumbnailRatio else 1f,
                                                    forceThumbnailRatio = isVideo,
                                                    cropBlackBorders = isVideo,
                                                    useThumbnailOverride = isVideo,
                                                    thumbnailUrlOverride =
                                                        if (isVideo)
                                                            com.metrolist.music.playback.youtubeVideoThumbnail(
                                                                item.id,
                                                                item.thumbnail,
                                                            )
                                                        else null,
                                                    thumbnailCornerRadius =
                                                        if (isVideo) StarSoundFolio.VideoThumbnailRadius else 3.dp,
                                                    size =
                                                        when {
                                                            isVideo -> StarSoundFolio.VideoThumbnailHeight
                                                            isAlbumSection -> 180.dp
                                                            else -> 148.dp
                                                        },
                                                    modifier =
                                                        Modifier.detailItemEntrance(EntrancePart.Card)
                                                            .starSoundFolioCombinedClickable(
                                                                explicitTrack = item.isExplicitSong(),
                                                                onClick = {
                                                                    when (item) {
                                                                        is SongItem -> {
                                                                            if (isVideo) {
                                                                                if (!isGuest)
                                                                                    playerConnection.videoPlayback.playVideo(
                                                                                        item.toMediaMetadata(),
                                                                                        AppRoutes.artist(viewModel.artistId),
                                                                                    )
                                                                            } else if (!isGuest) {
                                                                                playerConnection.playQueue(
                                                                                    YouTubeQueue(
                                                                                        WatchEndpoint(videoId = item.id),
                                                                                        item.toMediaMetadata(),
                                                                                        sourceRoute =
                                                                                            AppRoutes.artist(viewModel.artistId),
                                                                                    )
                                                                                )
                                                                            }
                                                                        }

                                                                        is AlbumItem -> {
                                                                            navController.navigate(AppRoutes.album(item.id))
                                                                        }

                                                                        is ArtistItem -> {
                                                                            navController.navigate(AppRoutes.artist(item.id))
                                                                        }

                                                                        is PlaylistItem -> {
                                                                            navController.navigate(AppRoutes.onlinePlaylist(item.id))
                                                                        }

                                                                        is PodcastItem -> {
                                                                            navController.navigate(AppRoutes.onlinePodcast(item.id))
                                                                        }

                                                                        is EpisodeItem -> {
                                                                            if (!isGuest) {
                                                                                playerConnection.playQueue(
                                                                                    YouTubeQueue(
                                                                                        WatchEndpoint(videoId = item.id),
                                                                                        item.toMediaMetadata(),
                                                                                        sourceRoute =
                                                                                            AppRoutes.artist(viewModel.artistId),
                                                                                    )
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                },
                                                                onLongClick = {
                                                                    menuState.show(anchored = true) {
                                                                        when (item) {
                                                                            is SongItem -> {
                                                                                YouTubeSongMenu(
                                                                                    song = item,
                                                                                    navController = navController,
                                                                                    onDismiss = menuState::dismiss,
                                                                                )
                                                                            }

                                                                            is AlbumItem -> {
                                                                                AlbumMenu(
                                                                                    originalAlbum = item.toAlbumEntity(),
                                                                                    loadOnlineTracks = true,
                                                                                    navController = navController,
                                                                                    onDismiss = menuState::dismiss,
                                                                                )
                                                                            }

                                                                            is ArtistItem -> {
                                                                                YouTubeArtistMenu(
                                                                                    artist = item,
                                                                                    onDismiss = menuState::dismiss,
                                                                                )
                                                                            }

                                                                            is PlaylistItem -> {
                                                                                YouTubePlaylistMenu(
                                                                                    playlist = item,
                                                                                    coroutineScope = coroutineScope,
                                                                                    onDismiss = menuState::dismiss,
                                                                                )
                                                                            }

                                                                            is PodcastItem -> {
                                                                                YouTubePlaylistMenu(
                                                                                    playlist = item.asPlaylistItem(),
                                                                                    coroutineScope = coroutineScope,
                                                                                    onDismiss = menuState::dismiss,
                                                                                )
                                                                            }

                                                                            is EpisodeItem -> {
                                                                                YouTubeSongMenu(
                                                                                    song = item.asSongItem(),
                                                                                    navController = navController,
                                                                                    onDismiss = menuState::dismiss,
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                },
                                                            )
                                                            .animateItem(fadeInSpec = null, placementSpec = IrideMotion.PlacementSpec),
                                                )
                                            }
                                        }

                                    }
                                }
                            }
                        }
                    }
                }

                if (!hasPlaylistSection && generatedArtistMixes.isNotEmpty()) {
                    item(key = "generated_artist_playlists") {
                        StarSoundFolioSection(
                            sectionKey = "generated_artist_playlists_${viewModel.artistId}",
                            modifier = Modifier.animateItem(
                                fadeInSpec = null,
                                placementSpec = if (reducedMotion) null else IrideMotion.PlacementSpec,
                                fadeOutSpec = null,
                            ),
                            placeholder = { StarSoundFolioSectionSkeleton(180.dp, songs = false) },
                        ) {
                            NavigationTitle(
                                modifier = Modifier.padding(horizontal = irideHorizontalPadding - StarSoundFolio.HorizontalPadding),
                                topPadding = 20.dp,
                                bottomPadding = 4.dp,
                                title = stringResource(R.string.playlists),
                                showDivider = false,
                                useIrideStyle = true,
                                prominentTitle = true,
                                sentenceCaseTitle = true,
                            )
                            LazyRow(
                                overscrollEffect = null,
                                horizontalArrangement = Arrangement.spacedBy(0.dp),
                                contentPadding = PaddingValues(horizontal = irideHorizontalPadding),
                            ) {
                                items(
                                    items = generatedArtistMixes,
                                    key = { "official_artist_mix_${it.id}" },
                                ) { mix ->
                                    ArtistMixPlaylistTile(mix, navController)
                                }
                            }
                        }
                    }
                }

                if (!showLocal && artistName != null && (showArtistDescription || showArtistSubscriberCount)) {
                    // Composition and Last.fm biography handling adapted from Mochy's GPL-3.0 About Artist screen:
                    // https://github.com/NatuneGroup/Mochy/blob/main/shared/src/commonMain/kotlin/com/metrolist/shared/ui/screens/AboutArtistContent.kt
                    val lastFmBiography = lastFmArtistInfo?.biography?.takeIf(String::isNotBlank)
                    val description = lastFmBiography ?: artistPage?.description
                    val descriptionRuns = if (lastFmBiography == null) artistPage?.descriptionRuns else null
                    val subscriberCount = artistPage?.subscriberCountText
                    val showBiography = showArtistDescription &&
                        (!description.isNullOrEmpty() || !descriptionRuns.isNullOrEmpty() ||
                            trackGenres.isNotEmpty())
                    val showAudience = showArtistSubscriberCount &&
                        (!subscriberCount.isNullOrEmpty() || lastFmArtistInfo?.listeners != null ||
                            lastFmArtistInfo?.scrobbles != null)

                    if (showBiography || showAudience || lastFmArtistInfoLoading) {
                        item(key = "about_artist") {
                            StarSoundFolioSection(
                                sectionKey = "about_artist",
                                modifier = Modifier.animateItem(
                                    fadeInSpec = null,
                                    placementSpec = if (reducedMotion) null else IrideMotion.PlacementSpec,
                                    fadeOutSpec = null,
                                ),
                            ) {
                                Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                                    NavigationTitle(
                                        title = stringResource(R.string.about_artist_title, artistName),
                                        modifier = Modifier.padding(
                                            horizontal = irideHorizontalPadding - StarSoundFolio.HorizontalPadding,
                                        ),
                                        topPadding = 12.dp,
                                        bottomPadding = 12.dp,
                                        showDivider = false,
                                        useIrideStyle = true,
                                        prominentTitle = true,
                                        titleMaxLines = 2,
                                    )

                                    if (showAudience) {
                                        if (!subscriberCount.isNullOrEmpty()) {
                                            Text(
                                                text = formatSubscriberCount(subscriberCount) ?: subscriberCount,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(
                                                    start = irideHorizontalPadding,
                                                    end = irideHorizontalPadding,
                                                    bottom = 8.dp,
                                                ),
                                            )
                                        }
                                        lastFmArtistInfo?.listeners?.let { listeners ->
                                            Text(
                                                text = stringResource(
                                                    R.string.artist_lastfm_listeners,
                                                    formatArtistAboutCount(listeners),
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(
                                                    horizontal = irideHorizontalPadding,
                                                    vertical = 2.dp,
                                                ),
                                            )
                                        }
                                        lastFmArtistInfo?.scrobbles?.let { scrobbles ->
                                            Text(
                                                text = stringResource(
                                                    R.string.artist_lastfm_scrobbles,
                                                    formatArtistAboutCount(scrobbles),
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(
                                                    horizontal = irideHorizontalPadding,
                                                    vertical = 2.dp,
                                                ),
                                            )
                                        }
                                    }

                                    if (showBiography && !description.isNullOrEmpty()) {
                                        val linkSegments = remember(descriptionRuns) {
                                            descriptionRuns?.map { run ->
                                                LinkSegment(
                                                    text = run.text,
                                                    url = run.navigationEndpoint?.urlEndpoint?.url,
                                                )
                                            }
                                        }
                                        ExpandableText(
                                            text = description.orEmpty(),
                                            runs = linkSegments,
                                            collapsedMaxLines = 4,
                                            modifier = Modifier.padding(horizontal = irideHorizontalPadding),
                                        )

                                        val wikiLink = if (lastFmBiography == null) {
                                            descriptionRuns
                                                ?.find {
                                                    it.text.contains("Wikipedia", ignoreCase = true) ||
                                                        it.navigationEndpoint?.urlEndpoint?.url
                                                            ?.contains("wikipedia.org") == true
                                                }
                                                ?.navigationEndpoint
                                                ?.urlEndpoint
                                                ?.url
                                        } else null
                                        if (wikiLink != null) {
                                            StarSoundFolioTertiaryButton(
                                                label = stringResource(R.string.artist_read_more_wikipedia),
                                                icon = R.drawable.open_in_new,
                                                onClick = { uriHandler.openUri(wikiLink) },
                                                modifier = Modifier.padding(start = irideHorizontalPadding, top = 4.dp),
                                            )
                                        }
                                    }

                                    if (showBiography && trackGenres.isNotEmpty()) {
                                        Text(
                                            text = stringResource(
                                                R.string.artist_lastfm_genres,
                                                trackGenres.joinToString(" · "),
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(
                                                start = irideHorizontalPadding,
                                                end = irideHorizontalPadding,
                                                top = 12.dp,
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    if (showBiography && lastFmBiography != null) {
                                        lastFmArtistInfo?.profileUrl?.let { profileUrl ->
                                            StarSoundFolioTertiaryButton(
                                                label = stringResource(R.string.artist_read_more_lastfm),
                                                icon = R.drawable.open_in_new,
                                                onClick = { uriHandler.openUri(profileUrl) },
                                                modifier = Modifier.padding(start = irideHorizontalPadding, top = 4.dp),
                                            )
                                        }
                                    }

                                    if (lastFmArtistInfoLoading && !showBiography && !showAudience) {
                                        Text(
                                            text = stringResource(R.string.artist_about_loading),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = irideHorizontalPadding),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier.windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
                    .align(Alignment.BottomCenter),
        )
        // The tall banner crops differently from the square source tile at both ends of a flight.
        if (panelContentMotion != null && portraitSeed != null) {
            val bitmap = (artistArtwork ?: portraitSeed.artwork).bitmap
            val photo = remember(bitmap) { bitmap.asImageBitmap() }
            Box(Modifier.matchParentSize().irideExpansionReturnArtwork(panelContentMotion) { bounds, _ ->
                drawIrideReturnArtwork(photo, bounds)
            })
        }
    }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentAlbumPanel(
    album: Album,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    releaseType: AlbumReleaseType? = null,
    preciseDate: String? = null,
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    captureArtworkTransition: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val artistLocale = LocalConfiguration.current.locales[0]
    val panelInk = MaterialTheme.colorScheme.onBackground
    val (collectionTap, collectionCover) = if (captureArtworkTransition) {
        rememberCollectionExpansionTile(
            CollectionExpansionKind.Album, album.id, artworkUrl = album.thumbnailUrl, title = album.title,
        )
    } else {
        Modifier to Modifier
    }
    val panelSecondaryInk = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    val panelShape = StarSoundFolio.ControlsShape
    Column(
        modifier =
            modifier.fillMaxWidth()
                .then(collectionTap)
                .starSoundFolioCombinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                .irideArtworkOverlayBorder(
                    StarSoundFolio.PanelBorderWidth,
                    MaterialTheme.colorScheme.strokeCard.copy(alpha = 0.14f),
                    panelShape,
                )
                .clip(panelShape)
                .padding(14.dp),
    ) {
        val date = remember(album.album.releaseDate, preciseDate, artistLocale) {
            formatExtendedDate(album.album.releaseDate ?: preciseDate, artistLocale)
        } ?: album.album.year?.toString()
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ItemThumbnail(
                thumbnailUrl = album.thumbnailUrl?.resize(544, 544),
                isActive = isActive,
                isPlaying = isPlaying,
                shape = SquircleShape(radius = 9.dp, cornerSmoothing = 0.5f),
                modifier = Modifier.size(108.dp).then(collectionCover),
                hairlineBorder = true,
                softBorder = false,
                showPausedOutline = false,
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start,
            ) {
                val eyebrowText = stringResource(R.string.artist_latest_release).uppercase() +
                    (releaseType?.let { " • ${it.name}" } ?: "")
                Text(
                    text = eyebrowText,
                    style = TextStyle(
                        fontFamily = IBMPlexMonoFontFamily,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.padding(bottom = 8.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = album.album.title,
                    style = TextStyle(
                        fontFamily = IBMPlexMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    ),
                    fontWeight = FontWeight.Bold,
                    color = panelInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val metaText = listOfNotNull(
                    date,
                    if (album.album.songCount > 0) {
                        pluralStringResource(
                            R.plurals.n_song,
                            album.album.songCount,
                            album.album.songCount,
                        )
                    } else {
                        null
                    },
                ).joinToString(" • ")
                if (metaText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = metaText,
                        style = TextStyle(fontFamily = IBMPlexMonoFontFamily, fontSize = 12.sp),
                        color = panelSecondaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

fun formatExtendedDate(dateStr: String?, locale: Locale = Locale.getDefault()): String? {
    if (dateStr == null) return null
    return try {
        val parts = dateStr.split("-")
        val date =
            when (parts.size) {
                3 -> java.time.LocalDate.of(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
                2 -> java.time.LocalDate.of(parts[0].toInt(), parts[1].toInt(), 1)
                else -> java.time.LocalDate.of(parts[0].toInt(), 1, 1)
            }

        val formatter =
            when (parts.size) {
                3 -> DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)
                2 -> DateTimeFormatter.ofPattern("LLLL yyyy", locale)
                else -> DateTimeFormatter.ofPattern("yyyy", locale)
            }

        date.format(formatter)
    } catch (e: Exception) {
        null
    }
}

/**
 * True when a YTM count string ("2.1M subscribers", "850K monthly listeners"...) reaches million+
 * scale.
 */
private fun hasLargeAudience(countText: String?): Boolean {
    if (countText == null) return false
    val unit =
        """([\d.,]+)\s*([KMB])"""
            .toRegex(RegexOption.IGNORE_CASE)
            .find(countText)
            ?.groupValues
            ?.get(2)
            ?.uppercase()
    return unit == "M" || unit == "B"
}

fun formatSubscriberCount(subscriberCount: String?): String? {
    if (subscriberCount == null) return null
    val regex = """([\d.,]+)\s*([KMB]?)""".toRegex(RegexOption.IGNORE_CASE)
    val matchResult = regex.find(subscriberCount) ?: return null
    val (numStr, unit) = matchResult.destructured
    val num = numStr.replace(",", ".").toDoubleOrNull() ?: return null

    if (unit.isEmpty() && num < 1000) return null

    val rounded = (num * 10.0).roundToInt() / 10.0
    val formattedNum = if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()

    return when (unit.uppercase()) {
        "K" -> "${formattedNum}k subscribers on YouTube"
        "M" -> "$formattedNum million subscribers on YouTube"
        "B" -> "$formattedNum billion subscribers on YouTube"
        else -> "$formattedNum subscribers on YouTube"
    }
}

private fun formatArtistAboutCount(count: Long): String =
    NumberFormat.getIntegerInstance(Locale.getDefault()).format(count)

@Composable
private fun ArtistMixPlaylistTile(mix: HomeArtistMix, navController: NavController) {
    val title = if (mix.radio) mix.title else stringResource(R.string.artist_best_tracks_title, mix.artist.name)
    val (collectionTap, collectionCover) = rememberCollectionExpansionTile(
        CollectionExpansionKind.Playlist,
        mix.id,
        title = title,
        branded = true,
    )
    GridItem(
        title = title,
        subtitle = pluralStringResource(R.plurals.n_song, mix.tracks.size, mix.tracks.size),
        modifier = collectionTap.starSoundFolioCombinedClickable(
            onLongClick = com.metrolist.music.ui.screens.artistMixLongPress(mix, title),
            onClick = { navController.navigate(AppRoutes.artistMix(mix.id)) },
        ),
        size = 148.dp,
        thumbnailContent = {
            ArtistMixArtwork(mix, Modifier.fillMaxSize().then(collectionCover))
        },
    )
}
