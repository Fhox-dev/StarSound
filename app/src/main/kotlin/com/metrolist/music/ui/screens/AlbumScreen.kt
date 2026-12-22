/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.Job
import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.ui.component.StarSoundFolioPrimaryButton
import com.metrolist.music.ui.component.StarSoundFolioSecondaryButton
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.metrolist.music.ui.component.awaitSettled
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.starSoundFolioCombinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachReversed
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.ColorPainter
import coil3.imageLoader
import coil3.request.SuccessResult
import coil3.toBitmap
import com.metrolist.music.LocalDatabase
import com.metrolist.music.LocalDownloadUtil
import com.metrolist.music.LocalListenTogetherManager
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.LocalSyncUtils
import com.metrolist.music.R
import com.metrolist.music.constants.AlbumTopGradientKey
import com.metrolist.music.constants.HideVideoSongsKey
import com.metrolist.music.db.entities.AlbumPlayEvent
import com.metrolist.music.db.entities.Song
import com.metrolist.music.extensions.toMediaItem
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.playback.ExoDownloadService
import com.metrolist.music.playback.queues.ListQueue
import com.metrolist.music.playback.queues.LocalAlbumRadio
import com.metrolist.music.playback.queues.YouTubeAlbumRadio
import com.metrolist.music.ui.component.DefaultDialog
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.component.IrideLoadingIndicator
import com.metrolist.music.ui.component.IrideOutlineIconButton
import com.metrolist.music.ui.component.EntrancePart
import com.metrolist.music.ui.component.detailItemEntrance
import com.metrolist.music.ui.component.AlbumCoverBackground
import com.metrolist.music.ui.component.AlbumHeader
import com.metrolist.music.ui.component.AlbumTitle
import com.metrolist.music.ui.component.AlbumTitleGap
import com.metrolist.music.ui.component.StarSoundFolioCompactControls
import com.metrolist.music.ui.component.albumCoverSize
import com.metrolist.music.ui.component.rememberCollectionBackdrop
import com.metrolist.music.ui.component.rememberCoverScroll
import com.metrolist.music.ui.component.IrideCollectionPageLayout
import com.metrolist.music.ui.component.collectionExpansionTarget
import com.metrolist.music.ui.component.LocalCollectionExpansionProgress
import com.metrolist.music.ui.component.LocalCollectionExpansionSource
import com.metrolist.music.ui.component.CollectionExpansionKind
import com.metrolist.music.ui.component.IridePressEffect
import com.metrolist.music.ui.component.SongMenuIconButton
import com.metrolist.music.ui.component.TrackOverflowIcon
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.utils.rememberEnterProgressState
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.ui.component.SharedHomeSectionTitle
import com.metrolist.music.ui.component.StarSoundFolioAlbumShelf
import com.metrolist.music.ui.component.SelectionIndicator
import com.metrolist.music.ui.component.SongListItem
import com.metrolist.music.ui.component.formatAlbumTrackArtistCredits
import com.metrolist.music.ui.component.IrideArtworkSurface
import com.metrolist.music.ui.component.IrideExpansionMotion
import com.metrolist.music.ui.component.LocalIrideExpansionContentMotion
import com.metrolist.music.ui.component.VinylPeekDisc
import com.metrolist.music.ui.component.rememberCollectionArtworkRequest
import com.metrolist.music.ui.theme.CollectionArtworkShape
import com.metrolist.music.ui.menu.albumScreenMenuSections
import com.metrolist.music.ui.menu.SelectionSongMenu
import com.metrolist.music.ui.menu.SongMenu
import com.metrolist.music.ui.menu.YouTubeAlbumMenu
import com.metrolist.music.utils.AlbumDeluxeGroupingEnabled
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.strokeCard
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.ui.utils.irideEnterScale
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.AlbumViewModel
import kotlin.math.abs
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import sv.lib.squircleshape.SquircleShape
import com.metrolist.music.ui.component.IridePlaylistControlPanel

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun AlbumScreen(
    navController: NavController,
    isOffline: Boolean = false,
    viewModel: AlbumViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val database = LocalDatabase.current
    val coroutineScope = rememberCoroutineScope()
    val accountFavorites = LocalSyncUtils.current.accountFavorites
    val playerConnection = LocalPlayerConnection.current ?: return
    val listenTogetherManager = LocalListenTogetherManager.current
    val isListenTogetherGuest = listenTogetherManager?.let { it.isInRoom && !it.isHost } ?: false

    val scope = rememberCoroutineScope()

    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsStateWithLifecycle()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()

    val playlistId by viewModel.playlistId.collectAsStateWithLifecycle()
    val unavailableSongs by viewModel.unavailableSongs.collectAsStateWithLifecycle()
    val albumWithSongs by viewModel.albumWithSongs.collectAsStateWithLifecycle()
    val otherVersions by viewModel.otherVersions.collectAsStateWithLifecycle()
    val deluxeBlock by viewModel.deluxeBlock.collectAsStateWithLifecycle()
    val hasError by viewModel.hasError.collectAsStateWithLifecycle()
    val collectionExpansion = LocalCollectionExpansionProgress.current
    val expansionMotion = LocalIrideExpansionContentMotion.current
    val expansionSource = LocalCollectionExpansionSource.current
    val hideVideoSongs by rememberPreference(key = HideVideoSongsKey, defaultValue = false)
    val albumTopGradientEnabled by rememberPreference(AlbumTopGradientKey, defaultValue = true)
    val lazyListState = rememberLazyListState()
    val albumTitle = albumWithSongs?.album?.title
    val sourceAlbum = expansionSource?.takeIf {
        it.kind == CollectionExpansionKind.Album && it.id == viewModel.albumId
    }
    // The press, cover, record label and backdrop share one decode for this album.
    val coverSize = albumCoverSize()
    val catalogUrl = albumWithSongs?.album?.thumbnailUrl?.takeIf(String::isNotBlank)
    var fixedUrl by remember(viewModel.albumId) { mutableStateOf(sourceAlbum?.artworkUrl?.takeIf(String::isNotBlank)) }
    val albumArtworkUrl = fixedUrl ?: catalogUrl
    SideEffect { if (fixedUrl == null && catalogUrl != null) fixedUrl = catalogUrl }
    val request = rememberCollectionArtworkRequest(albumArtworkUrl, coverSize)
    var preview by remember(viewModel.albumId) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var decoded by remember(viewModel.albumId) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var failedUrl by remember(viewModel.albumId) { mutableStateOf<String?>(null) }
    LaunchedEffect(viewModel.albumId, sourceAlbum) {
        if (decoded == null && preview == null) {
            val tile = sourceAlbum?.artwork?.takeUnless { it.isReleased }
            if (tile != null) preview = runCatching { tile.toImageBitmap().asAndroidBitmap() }.getOrNull()
        }
    }
    val artworkOnline by viewModel.artworkOnline.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel.albumId, albumArtworkUrl, artworkOnline) {
        if (decoded != null || albumArtworkUrl == null) return@LaunchedEffect
        val preload = sourceAlbum?.albumPreload?.takeIf { sourceAlbum.artworkUrl == albumArtworkUrl && failedUrl != albumArtworkUrl }
        val result = if (preload != null && !preload.job.isCancelled) preload.job.await()
            else context.imageLoader.execute(request)
        decoded = (result as? SuccessResult)?.image?.toBitmap()
        if (decoded == null) failedUrl = albumArtworkUrl else preview = null
    }
    LaunchedEffect(failedUrl, catalogUrl) {
        if (decoded == null && failedUrl != null && catalogUrl != null && catalogUrl != failedUrl) fixedUrl = catalogUrl
    }
    val coverBitmap = decoded ?: preview
    val coverPainter = remember(coverBitmap) {
        coverBitmap?.let { BitmapPainter(it.asImageBitmap()) } ?: ColorPainter(Color.Transparent)
    }
    val backdrop = if (albumTopGradientEnabled) {
        rememberCollectionBackdrop(listOfNotNull(albumArtworkUrl), albumCover = coverBitmap, fromCoverOnly = true)
    } else null
    val albumBackground = if (albumTopGradientEnabled) backdrop?.surface ?: Color(0xFF202020) else Color.Black
    var showAlbumLoadingIndicator by remember(viewModel.albumId) { mutableStateOf(false) }
    LaunchedEffect(albumWithSongs == null, hasError) {
        showAlbumLoadingIndicator = false
        if (albumWithSongs == null && !hasError) {
            delay(1_200L)
            showAlbumLoadingIndicator = albumWithSongs == null && !hasError
        }
    }
    val filteredSongs =
        remember(albumWithSongs, hideVideoSongs) {
            var songs = albumWithSongs?.songs ?: emptyList()
            if (hideVideoSongs) {
                songs = songs.filter { !it.song.isVideo }
            }
            songs
        }
    val isSingleTrackAlbum = albumWithSongs?.songs?.size == 1

    val recentAlbumPlayEvents by
        produceState<List<AlbumPlayEvent>>(initialValue = emptyList(), albumWithSongs?.album?.id) {
            val albumId = albumWithSongs?.album?.id
            if (albumId == null) {
                value = emptyList()
            } else {
                database.recentAlbumPlayEvents(albumId).collect { value = it }
            }
        }
    val resumeTrackIndex =
        remember(recentAlbumPlayEvents, albumWithSongs) {
            val songCount = albumWithSongs?.songs?.size ?: 0
            var inOrderStreak = 0
            for (i in recentAlbumPlayEvents.indices) {
                inOrderStreak =
                    if (i == 0) {
                        1
                    } else if (
                        recentAlbumPlayEvents[i - 1].songIndex -
                            recentAlbumPlayEvents[i].songIndex == 1
                    ) {
                        inOrderStreak + 1
                    } else {
                        break
                    }
            }
            val lastPlayedIndex = recentAlbumPlayEvents.firstOrNull()?.songIndex
            if (inOrderStreak >= 3 && lastPlayedIndex != null) {
                (lastPlayedIndex + 1).takeIf { it in 0 until songCount }
            } else {
                null
            }
        }
    var resumeDismissed by rememberSaveable(albumWithSongs?.album?.id) { mutableStateOf(false) }
    val isThisAlbumQueueLoaded = mediaMetadata?.album?.id == (albumWithSongs?.album?.id ?: viewModel.albumId)
    val isThisAlbumPlaying = isPlaying && isThisAlbumQueueLoaded

    var inSelectMode by rememberSaveable { mutableStateOf(false) }
    val selection =
        rememberSaveable(
            saver =
                listSaver<MutableList<String>, String>(
                    save = { it.toList() },
                    restore = { it.toMutableStateList() },
                )
        ) {
            mutableStateListOf()
        }
    val onExitSelectionMode = {
        inSelectMode = false
        selection.clear()
    }
    if (inSelectMode) {
        BackHandler(onBack = onExitSelectionMode)
    }

    LaunchedEffect(filteredSongs) {
        selection.fastForEachReversed { songId ->
            if (filteredSongs.find { it.id == songId } == null) {
                selection.remove(songId)
            }
        }
    }

    val downloadUtil = LocalDownloadUtil.current
    var downloadState by remember {
        mutableIntStateOf(Download.STATE_STOPPED)
    }
    var showRemoveDownloadDialog by remember { mutableStateOf(false) }

    val onControlPanelPlayClick: () -> Unit = {
        if (!isListenTogetherGuest) {
            if (isThisAlbumQueueLoaded) {
                playerConnection.togglePlayPause()
            } else {
                albumWithSongs?.let { current ->
                    coroutineScope.launch {
                        val queue = if (current.songs.isNotEmpty()) {
                            LocalAlbumRadio(current)
                        } else {
                            playlistId.takeIf(String::isNotBlank)?.let(::YouTubeAlbumRadio)
                        }
                        queue?.let(playerConnection::playQueue)
                    }
                }
            }
        }
    }
    val onControlPanelShuffleClick: () -> Unit = {
        albumWithSongs?.let { current ->
            playerConnection.playQueue(
                ListQueue(
                    sourceRoute = AppRoutes.album(current.album.id, offline = isOffline),
                    title = current.album.title,
                    items = current.songs.shuffled().map { it.toMediaItem() },
                )
            )
        }
    }
    val onAlbumDownloadClick: () -> Unit = {
        albumWithSongs?.let { current ->
            when (downloadState) {
                Download.STATE_COMPLETED -> showRemoveDownloadDialog = true
                Download.STATE_DOWNLOADING,
                Download.STATE_QUEUED -> {
                    current.songs.forEach { song ->
                        DownloadService.sendRemoveDownload(
                            context,
                            ExoDownloadService::class.java,
                            song.id,
                            false,
                        )
                    }
                }
                else -> {
                    current.songs.forEach { song ->
                        val downloadRequest =
                            DownloadRequest.Builder(song.id, song.id.toUri())
                                .setCustomCacheKey(song.id)
                                .setData(song.song.title.toByteArray())
                                .build()
                        DownloadService.sendAddDownload(
                            context,
                            ExoDownloadService::class.java,
                            downloadRequest,
                            false,
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(albumWithSongs) {
        val current = albumWithSongs ?: return@LaunchedEffect
        if (current.songs.isEmpty()) return@LaunchedEffect
        collectionExpansion.awaitSettled()
        combine(downloadUtil.downloads, downloadUtil.artworkRevision) { downloads, _ ->
            val isFullyDownloaded = current.album.songCount > 0 &&
                current.songs.size == current.album.songCount &&
                downloadUtil.hasLocalArtwork(current.album.thumbnailUrl) &&
                current.songs.all { song ->
                    downloadUtil.isSongFullyDownloaded(
                        song.id,
                        song.thumbnailUrl ?: current.album.thumbnailUrl,
                    )
                }
            if (isFullyDownloaded) {
                Download.STATE_COMPLETED
            } else {
                when {
                    current.songs.any {
                        val state = downloads[it.id]?.state
                        state == Download.STATE_QUEUED || state == Download.STATE_DOWNLOADING
                    } -> Download.STATE_DOWNLOADING
                    else -> Download.STATE_STOPPED
                }
            }
        }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
            .collect { downloadState = it }
    }

    if (showRemoveDownloadDialog) {
        DefaultDialog(
            onDismiss = { showRemoveDownloadDialog = false },
            content = {
                Text(
                    text =
                        stringResource(
                            R.string.remove_download_playlist_confirm,
                            albumWithSongs?.album?.title ?: "",
                        ),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            },
            buttons = {
                StarSoundFolioSecondaryButton(onClick = { showRemoveDownloadDialog = false }) {
                    Text(text = stringResource(android.R.string.cancel))
                }
                StarSoundFolioPrimaryButton(
                    onClick = {
                        showRemoveDownloadDialog = false
                        albumWithSongs?.songs?.forEach { song ->
                            DownloadService.sendRemoveDownload(
                                context,
                                ExoDownloadService::class.java,
                                song.id,
                                false,
                            )
                        }
                    }
                ) {
                    Text(text = stringResource(android.R.string.ok))
                }
            },
        )
    }

    // Keep the record and sleeve centered as a pair, with clearance on narrow displays.
    val available = LocalConfiguration.current.screenWidthDp.dp
    val playingScale = 0.9f
    val shift = minOf(
        coverSize * ((AlbumDiscPeekFraction + AlbumCoverShiftFraction) / 2f),
        ((available - coverSize * playingScale) / 2f - 8.dp).coerceAtLeast(0.dp),
    )
    val coverShiftPx = with(LocalDensity.current) { shift.toPx() }
    val coverInset = 12.dp
    val reducedMotion = rememberReducedMotion()
    val coverScroll = rememberCoverScroll(lazyListState, coverSize, reducedMotion)
    // Top-bar actions remain safe before the album has loaded.
    val onTopBarLikeClick: () -> Unit = {
        albumWithSongs?.let { current ->
            coroutineScope.launch {
                accountFavorites.toggleAlbumFavorite(current.album)
            }
        }
    }
    val albumMenuSections =
        albumScreenMenuSections(
            albumWithSongs = albumWithSongs,
            downloadState = downloadState,
            onDownload = onAlbumDownloadClick,
            onRefetch = viewModel::retry,
        )

    IrideArtworkSurface(
        backgroundColor = albumBackground,
        contentColor = Color.White,
        lowPerformanceSurfaceColor = albumBackground,
        modifier = Modifier.fillMaxSize(),
    ) {

        val topBarNavigationIcon: @Composable () -> Unit = {
            if (inSelectMode) {
                IconButton(onClick = onExitSelectionMode) {
                    Icon(
                        painter = painterResource(R.drawable.close),
                        contentDescription = null,
                    )
                }
            } else {
                IconButton(
                    onClick = { navController.navigateUp() },
                    onLongClick = { navController.backToMain() },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.arrow_back),
                        contentDescription = null,
                    )
                }
            }
        }
        val topBarActions: @Composable RowScope.() -> Unit = {
            if (inSelectMode) {
                SongMenuIconButton(
                    enabled = selection.isNotEmpty(),
                    onClick = {
                        menuState.show(anchored = true) {
                            SelectionSongMenu(
                                songSelection =
                                    selection.mapNotNull { songId ->
                                        filteredSongs.find { it.id == songId }
                                    },
                                onDismiss = menuState::dismiss,
                                clearAction = onExitSelectionMode,
                            )
                        }
                    },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.more_vert),
                        contentDescription = null,
                    )
                }
            }
        }
        IrideCollectionPageLayout(
            topScrimColor = albumBackground,
            lowPerformancePanelColor = albumBackground,
            background = {
                if (backdrop != null) {
                    AlbumCoverBackground(backdrop, albumBackground, coverScroll, reducedMotion)
                }
            },
            backgroundFrostUsesStableBlur = true,
            title = albumWithSongs?.album?.title.orEmpty(),
            state = lazyListState,
            showTopBar = true,
            showPageTitle = false,
            menuSections = if (inSelectMode) emptyList() else albumMenuSections,
            bottomPadding =
                LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding(),
            navigationIcon = if (gestureNavigationEnabled() && !inSelectMode) null else ({
                val backProgress =
                    rememberEnterProgressState(play = true, durationMillis = IrideMotion.Short)
                Box(modifier = Modifier.irideEnterScale(backProgress, from = 0.8f)) {
                    topBarNavigationIcon()
                }
            }),
            actions = {
                if (!inSelectMode && albumWithSongs != null) {
                    val actionsProgress =
                        rememberEnterProgressState(play = true, durationMillis = IrideMotion.Short)
                    IrideOutlineIconButton(
                        onClick = onTopBarLikeClick,
                        icon =
                            if (albumWithSongs?.album?.bookmarkedAt != null) R.drawable.favorite
                            else R.drawable.favorite_border,
                        contentDescription =
                            stringResource(
                                if (albumWithSongs?.album?.bookmarkedAt != null)
                                    R.string.iride_remove_star
                                else R.string.iride_star
                            ),
                        size = 40.dp,
                        iconSize = 20.dp,
                        pressEffect = IridePressEffect.Punch,
                        modifier = Modifier.irideEnterScale(actionsProgress),
                    )
                }
                topBarActions()
            },
            topBarContent =
                if (inSelectMode)
                    ({
                        Text(
                            pluralStringResource(
                                R.plurals.n_selected,
                                selection.size,
                                selection.size,
                            )
                        )
                    })
                else null,
        ) {
            val albumWithSongs = albumWithSongs
            if (albumWithSongs != null || albumArtworkUrl != null) {
                // Scroll the entire header as one item so the backdrop fades continuously.
                item(key = "album_artwork") {
                    val albumId = viewModel.albumId
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = coverInset),
                        contentAlignment = Alignment.Center,
                    ) {
                        val coverLoaded = coverBitmap != null
                        val reveal = remember(albumId) { Animatable(0f) }
                        val exposure by remember(reveal, expansionMotion) {
                            derivedStateOf {
                                reveal.value * IrideExpansionMotion.discExposure(expansionMotion?.detail ?: 1f)
                            }
                        }
                        var rotation by remember(albumId) { mutableFloatStateOf(0f) }
                        var isScratchingDisc by remember(albumId) { mutableStateOf(false) }
                        val discOut = (isThisAlbumPlaying || isScratchingDisc) && coverLoaded
                        val discScope = rememberCoroutineScope()
                        DisposableEffect(albumId, playerConnection) {
                            onDispose {
                                if (isScratchingDisc) playerConnection.service.scratchProcessor.setVelocity(1.0)
                            }
                        }
                        LaunchedEffect(albumId, discOut, reducedMotion) {
                            val target = if (discOut) 1f else 0f
                            if (discOut && reveal.value == 0f && !reducedMotion) withFrameNanos { }
                            if (reducedMotion) reveal.snapTo(target)
                            else reveal.animateTo(target, tween(AlbumDiscRevealMs, easing = IrideMotion.EaseOutExpo))
                        }
                        LaunchedEffect(discOut, reducedMotion, albumId, isScratchingDisc) {
                            if (!discOut || reducedMotion || isScratchingDisc) return@LaunchedEffect
                            var previous = withFrameNanos { it }
                            while (true) {
                                withFrameNanos { now ->
                                    val seconds = (now - previous).coerceAtMost(50_000_000L) / 1_000_000_000f
                                    rotation = (rotation + seconds * AlbumDiscDegreesPerSecond) % 360f
                                    previous = now
                                }
                            }
                        }

                        // Reuse the original platter gesture only on the revealed record.
                        val scratchGesture = if (discOut) Modifier
                            .pointerInput(albumId, coverShiftPx) {
                                var center = Offset.Zero
                                var lastAngle = 0f
                                var lastEventUptimeMillis = 0L
                                var lastVelocity = 1.0
                                var coastJob: Job? = null
                                var holdWatchJob: Job? = null
                                var acceptedDrag = false

                                fun startCoast() {
                                    holdWatchJob?.cancel()
                                    coastJob = discScope.launch {
                                        val scratch =
                                            playerConnection.service.scratchProcessor
                                        var velocity = lastVelocity
                                        var lastFrame = withFrameNanos { it }
                                        while (AlbumDiscScratchPolicy.isCoasting(velocity)) {
                                            withFrameNanos { now ->
                                                val dtSec =
                                                    (now - lastFrame) / 1_000_000_000.0
                                                lastFrame = now
                                                velocity =
                                                    AlbumDiscScratchPolicy.coastVelocity(
                                                        velocity,
                                                        dtSec,
                                                    )
                                                rotation =
                                                    AlbumDiscScratchPolicy.rotationAfterDelta(
                                                        rotation,
                                                        AlbumDiscScratchPolicy.coastRotationDelta(
                                                            velocity,
                                                            dtSec,
                                                        ),
                                                    )
                                                scratch.setVelocity(velocity)
                                            }
                                        }
                                        scratch.setVelocity(1.0)
                                        isScratchingDisc = false
                                    }
                                }

                                detectDragGestures(
                                    onDragStart = { startPosition ->
                                        val reveal = exposure
                                        val coverRight = size.width - 2f * coverShiftPx * reveal /
                                            (1f - (1f - playingScale) * reveal)
                                        center = Offset(size.width / 2f, size.height / 2f)
                                        acceptedDrag = reveal >= 0.4f &&
                                            startPosition.x > coverRight &&
                                            (startPosition - center).getDistance() <= size.width / 2f
                                        if (!acceptedDrag)
                                            return@detectDragGestures
                                        coastJob?.cancel()
                                        holdWatchJob?.cancel()
                                        center =
                                            Offset(size.width / 2f, size.height / 2f)
                                        lastAngle = angleOfTouch(startPosition, center)
                                        lastEventUptimeMillis = 0L
                                        lastVelocity = 1.0
                                        isScratchingDisc = true
                                        // Touching the platter grabs it, like a hand
                                        // landing on a record.
                                        playerConnection.service.scratchProcessor
                                            .setVelocity(0.0)
                                        holdWatchJob = discScope.launch {
                                            while (true) {
                                                delay(AlbumDiscScratchPolicy.HoldTimeoutMs)
                                                val idleMs =
                                                    android.os.SystemClock
                                                        .uptimeMillis() -
                                                        lastEventUptimeMillis
                                                if (
                                                    lastEventUptimeMillis != 0L &&
                                                        idleMs >= AlbumDiscScratchPolicy.HoldTimeoutMs
                                                ) {
                                                    lastVelocity = 0.0
                                                    playerConnection.service
                                                        .scratchProcessor
                                                        .setVelocity(0.0)
                                                }
                                            }
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        if (!acceptedDrag || !isScratchingDisc) return@detectDragGestures
                                        val angle =
                                            angleOfTouch(change.position, center)
                                        val delta =
                                            AlbumDiscScratchPolicy.shortestAngleDelta(
                                                lastAngle,
                                                angle,
                                            )
                                        lastAngle = angle
                                        rotation =
                                            AlbumDiscScratchPolicy.rotationAfterDelta(
                                                rotation,
                                                delta,
                                            )
                                        val scratch =
                                            playerConnection.service.scratchProcessor
                                        val dtMs =
                                            change.uptimeMillis - lastEventUptimeMillis
                                        if (lastEventUptimeMillis != 0L && dtMs > 0) {
                                            val instVelocity =
                                                AlbumDiscScratchPolicy.scratchVelocity(
                                                    delta,
                                                    dtMs,
                                                )
                                            scratch.setVelocity(instVelocity)
                                            lastVelocity =
                                                AlbumDiscScratchPolicy.smoothVelocity(
                                                    lastVelocity,
                                                    instVelocity,
                                                )
                                        }
                                        lastEventUptimeMillis = change.uptimeMillis
                                    },
                                    onDragEnd = {
                                        if (acceptedDrag) startCoast()
                                        acceptedDrag = false
                                    },
                                    onDragCancel = {
                                        if (acceptedDrag) startCoast()
                                        acceptedDrag = false
                                    },
                                )
                            }
                        else Modifier
                        VinylPeekDisc(
                            thumbnailUrl = null,
                            artwork = coverBitmap,
                            size = coverSize,
                            modifier = Modifier.graphicsLayer {
                                translationX = coverShiftPx * exposure
                                scaleX = 1f - (1f - playingScale) * exposure
                                scaleY = scaleX
                                alpha = if (coverLoaded) exposure else 0f
                            }.then(scratchGesture).graphicsLayer { rotationZ = rotation },
                        )
                        Image(
                            painter = coverPainter,
                            contentDescription = albumTitle ?: sourceAlbum?.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(coverSize)
                                .graphicsLayer {
                                    scaleX = 1f - (1f - playingScale) * exposure
                                    scaleY = scaleX
                                }
                                .collectionExpansionTarget(ready = coverLoaded, artworkKey = decoded != null, offsetX = {
                                    -coverShiftPx * exposure / (1f - (1f - playingScale) * exposure)
                                })
                                .clip(CollectionArtworkShape)
                                // Let the list scroll over the sleeve without grabbing the disc underneath.
                                .pointerInput(Unit) {
                                    awaitPointerEventScope { while (true) awaitPointerEvent() }
                                },
                        )
                    }
                    if (albumWithSongs != null) {
                        AlbumHeader(albumWithSongs, filteredSongs) { artist ->
                            if (viewModel.albumId.startsWith("itunes:") && !artist.id.startsWith("UC")) {
                                navController.navigate(AppRoutes.search(artist.name))
                            } else {
                                navController.navigate(AppRoutes.artist(artist.id))
                            }
                        }
                        if (unavailableSongs.isNotEmpty()) {
                            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                                Text(
                                    text = stringResource(R.string.external_album_unavailable),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                unavailableSongs.forEach { title ->
                                    Text(text = title, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        if (albumWithSongs.songs.isNotEmpty()) {
                            StarSoundFolioCompactControls {
                                IridePlaylistControlPanel(
                                    onShuffleClick = onControlPanelShuffleClick,
                                    onPlayClick = onControlPanelPlayClick,
                                    isPlaying = isThisAlbumPlaying,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (albumWithSongs != null) {
                if (resumeTrackIndex != null) {
                    item(key = "resume_banner") {
                        AnimatedVisibility(
                            visible = !resumeDismissed && !isThisAlbumPlaying,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            val resumeShape = SquircleShape(radius = 12.dp, cornerSmoothing = 0.45f)
                            // New Iride UI: hairline-bordered console panel, no filled surface —
                            // matches IntegrationCard/NewMenuComponents' flat monochrome
                            // vocabulary.
                            Row(
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .clip(resumeShape)
                                        .border(
                                            BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.strokeCard,
                                            ),
                                            resumeShape,
                                        )
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.resume_album),
                                        style =
                                            MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = IBMPlexMonoFontFamily,
                                                letterSpacing = (-0.1).sp,
                                            ),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.textPrimary,
                                    )
                                    Text(
                                        text =
                                            stringResource(
                                                R.string.resume_album_track_progress,
                                                resumeTrackIndex + 1,
                                                albumWithSongs.songs.size,
                                            ),
                                        style =
                                            TextStyle(
                                                fontFamily = IBMPlexMonoFontFamily,
                                                fontSize = 13.sp,
                                            ),
                                        color = MaterialTheme.colorScheme.textSecondary,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                StarSoundFolioSecondaryButton(
                                    onClick = {
                                        val album = albumWithSongs
                                        resumeDismissed = true
                                        if (!isListenTogetherGuest) {
                                            playerConnection.playQueue(
                                                LocalAlbumRadio(
                                                    album,
                                                    startIndex = resumeTrackIndex,
                                                )
                                            )
                                        }
                                    },
                                ) {
                                    Text(
                                        text = stringResource(R.string.resume),
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredSongs.isNotEmpty()) {
                    val sourceBlock = deluxeBlock.takeIf { AlbumDeluxeGroupingEnabled }
                    val sourceSongIds = sourceBlock?.songIds.orEmpty().toSet()
                    val firstSourceSongId = filteredSongs.firstOrNull { it.id in sourceSongIds }?.id
                    itemsIndexed(
                        filteredSongs,
                        key = { index, song -> "album_track_${index}_${song.id}" },
                        contentType = { _, _ -> "album_track" },
                    ) { index, song ->
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .padding(
                                    top = if (index == 0) 8.dp else 0.dp,
                                    bottom = if (index == filteredSongs.lastIndex) 8.dp else 0.dp,
                                )
                                .animateItem(fadeInSpec = null, placementSpec = IrideMotion.PlacementSpec),
                        ) {
                            if (sourceBlock != null && song.id == firstSourceSongId) {
                                Column(
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Text(
                                        text = stringResource(R.string.album_tracks_from, sourceBlock.sourceAlbumTitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            val onCheckedChange: (Boolean) -> Unit = {
                                if (it) {
                                    selection.add(song.id)
                                } else {
                                    selection.remove(song.id)
                                }
                            }

                            SongListItem(
                                song = song,
                                albumIndex = index + 1,
                                artistCreditOverride =
                                    formatAlbumTrackArtistCredits(
                                        trackArtistNames = song.orderedArtists.map { it.name },
                                        albumArtistNames = albumWithSongs.artists.map { it.name },
                                        title = song.song.title,
                                    ),
                                subtitleColor = Color.Unspecified,
                                isActive = song.matchesCurrentTrack(mediaMetadata),
                                isPlaying = isPlaying,
                                trailingContent = {
                                    if (inSelectMode) {
                                        SelectionIndicator(
                                            selected = song.id in selection,
                                            onClick = {
                                                onCheckedChange(song.id !in selection)
                                            },
                                        )
                                    } else {
                                        SongMenuIconButton(
                                            onClick = {
                                                menuState.show(anchored = true) {
                                                    SongMenu(
                                                        originalSong = song,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            }
                                        ) {
                                            TrackOverflowIcon()
                                        }
                                    }
                                },
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .starSoundFolioCombinedClickable(
                                            explicitTrack = !inSelectMode && song.song.explicit,
                                            onClick = {
                                                if (inSelectMode) {
                                                    onCheckedChange(song.id !in selection)
                                                } else if (!isListenTogetherGuest) {
                                                    if (song.id == mediaMetadata?.id) {
                                                        playerConnection.togglePlayPause()
                                                    } else {
                                                        playerConnection.playQueue(
                                                            LocalAlbumRadio(
                                                                albumWithSongs,
                                                                startIndex = index,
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

                if (!isSingleTrackAlbum && otherVersions.isNotEmpty()) {
                    item(key = "other_versions_title") {
                        SharedHomeSectionTitle(
                            title = stringResource(R.string.other_versions),
                            modifier =
                                Modifier.animateItem(fadeInSpec = null, placementSpec = IrideMotion.PlacementSpec)
                                    .detailItemEntrance(EntrancePart.Heading),
                        )
                    }
                    item(key = "other_versions_list") {
                        StarSoundFolioAlbumShelf(
                            albums = otherVersions.distinctBy { it.id },
                            loading = false,
                            activeAlbumId = mediaMetadata?.album?.id,
                            isPlaying = isPlaying,
                            coroutineScope = scope,
                            onClick = { navController.navigate(AppRoutes.album(it.id)) },
                            onLongClick = { album ->
                                menuState.show(anchored = true) {
                                    YouTubeAlbumMenu(
                                        albumItem = album,
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            },
                        )
                    }
                }
            } else {
                if (hasError) {
                    item(key = "error") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = stringResource(R.string.error_title),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Spacer(Modifier.height(12.dp))
                                StarSoundFolioPrimaryButton(onClick = viewModel::retry) {
                                    Text(stringResource(R.string.retry))
                                }
                            }
                        }
                    }
                } else {
                    item(key = "loading") {
                        if (sourceAlbum != null) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                                    .padding(top = if (albumArtworkUrl != null) AlbumTitleGap else 12.dp, bottom = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                AlbumTitle(title = sourceAlbum.title)
                                if (showAlbumLoadingIndicator) {
                                    Spacer(Modifier.height(20.dp))
                                    IrideLoadingIndicator()
                                }
                            }
                        } else if (showAlbumLoadingIndicator) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                IrideLoadingIndicator()
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Song.matchesCurrentTrack(current: MediaMetadata?): Boolean {
    if (current == null) return false
    if (song.id == current.id) return true

    fun normalize(value: String) = value.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

    val currentDuration = current.duration
    return normalize(song.title) == normalize(current.title) &&
        orderedArtists.isNotEmpty() && current.artists.isNotEmpty() &&
        orderedArtists.map { normalize(it.name) }.toSet() == current.artists.map { normalize(it.name) }.toSet() &&
        currentDuration > 0 && abs(song.duration - currentDuration) <= 2 &&
        song.explicit == current.explicit
}
