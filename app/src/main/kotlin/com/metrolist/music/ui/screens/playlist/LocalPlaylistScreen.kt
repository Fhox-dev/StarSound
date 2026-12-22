/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.playlist

import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.ui.component.LibrarySyncMessage
import com.metrolist.music.ui.component.LibraryFooterCount
import com.metrolist.music.ui.component.SongMenuIconButton
import com.metrolist.music.ui.component.ArtistMixArtwork
import com.metrolist.music.ui.component.rememberHomeArtistMix
import com.metrolist.music.ui.component.playlistExpansionTarget

import com.metrolist.music.ui.component.StarSoundFolioPrimaryButton
import com.metrolist.music.ui.component.StarSoundFolioSecondaryButton

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import com.metrolist.music.ui.component.starSoundFolioCombinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastSumBy
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import com.metrolist.innertube.YouTube
import com.metrolist.music.LocalDatabase
import com.metrolist.music.LocalDownloadUtil
import com.metrolist.music.LocalListenTogetherManager
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.LocalSyncUtils
import com.metrolist.music.R
import com.metrolist.music.db.currentLocalDateTime
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.constants.PlaylistSongSortDescendingKey
import com.metrolist.music.constants.PlaylistSongSortType
import com.metrolist.music.constants.PlaylistSongSortTypeKey
import com.metrolist.music.constants.SwipeToRemoveSongKey
import com.metrolist.music.db.entities.PlaylistSong
import com.metrolist.music.db.entities.GeneratedPlaylist
import com.metrolist.music.db.entities.toggleLike
import com.metrolist.music.extensions.move
import com.metrolist.music.extensions.toMediaItem
import com.metrolist.music.playback.ExoDownloadService
import com.metrolist.music.playback.queues.ListQueue
import com.metrolist.music.ui.component.CategoryFilterState
import com.metrolist.music.ui.component.CategoryPillsRow
import com.metrolist.music.ui.component.DefaultDialog
import com.metrolist.music.ui.component.CreatePlaylistDialog
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.component.IrideOutlineIconButton
import com.metrolist.music.ui.component.EntrancePart
import com.metrolist.music.ui.component.IrideEntrance
import com.metrolist.music.ui.component.detailItemEntrance
import com.metrolist.music.ui.component.LocalCollectionExpansionProgress
import com.metrolist.music.ui.component.PlaylistPageCapabilities
import com.metrolist.music.ui.component.playlistPageSections
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.SelectionIndicator
import com.metrolist.music.ui.component.SongListItem
import com.metrolist.music.ui.component.SongRowReorderButton
import com.metrolist.music.ui.menu.LocalPlaylistMenu
import com.metrolist.music.ui.menu.SelectionSongMenu
import com.metrolist.music.ui.menu.SongMenu
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.ui.utils.prefetchThumbnails
import com.metrolist.music.ui.utils.rememberEnterProgress
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.utils.spotify.account.isSpotifyPlaylistId
import com.metrolist.music.viewmodels.LocalPlaylistViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@SuppressLint("RememberReturnType")
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LocalPlaylistScreen(
    navController: NavController,
    isOffline: Boolean = false,
    viewModel: LocalPlaylistViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val queueTitle by playerConnection.queueTitle.collectAsState()

    val playlist by viewModel.playlist.collectAsState()
    val artistMix = rememberHomeArtistMix(viewModel.playlistId)
    val songs by viewModel.playlistSongs.collectAsState()
    val isThisPlaylistQueueLoaded = playlist != null && queueTitle == playlist?.playlist?.name
    val isThisPlaylistPlaying = isPlaying && isThisPlaylistQueueLoaded
    val mutableSongs = remember { mutableStateListOf<PlaylistSong>() }
    val playlistLength =
        remember(songs) {
            songs.fastSumBy { it.song.song.duration.coerceAtLeast(0) }
        }
    val (sortType, onSortTypeChange) =
        rememberEnumPreference(
            PlaylistSongSortTypeKey,
            PlaylistSongSortType.CUSTOM,
        )
    val (sortDescending, onSortDescendingChange) =
        rememberPreference(
            PlaylistSongSortDescendingKey,
            true,
        )
    var locked by rememberSaveable { mutableStateOf(true) }
    val swipeRemoveEnabled by rememberPreference(SwipeToRemoveSongKey, defaultValue = true)

    val playlistTitle = playlist?.playlist?.name
    val collectionExpansion = LocalCollectionExpansionProgress.current
    val screenProgress =
        rememberEnterProgress(
            play = true,
            durationMillis = IrideMotion.Short,
            easing = IrideEntrance.easing,
        )
    val syncUtils = LocalSyncUtils.current
    val loadingSpotifyPlaylists by syncUtils.accountFavorites.loadingPlaylists.collectAsState()
    val spotifyPlaylist = isSpotifyPlaylistId(viewModel.playlistId)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(playlist?.playlist?.browseId, syncUtils) {
        if (playlist?.playlist?.browseId != null) {
            syncUtils.tryAutoSync()
        }
    }

    val search = rememberPlaylistSearch()
    val isSearching = search.active
    val query = search.query
    val createPlaylist = rememberCreatePlaylistAction(navController)

    val filteredSongs =
        remember(songs, query.text) {
            if (query.text.isEmpty()) {
                songs
            } else {
                songs.filter { song ->
                    song.song.song.title.contains(query.text, ignoreCase = true) ||
                        song.song.artists.fastAny {
                            it.name.contains(query.text, ignoreCase = true)
                        }
                }
            }
        }

    val categories by viewModel.categories.collectAsState()
    val songCategoryIds by viewModel.songCategoryIds.collectAsState()
    var selectedCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    val categoryFilter =
        CategoryFilterState(
            categories = categories,
            songCategoryIds = songCategoryIds,
            selectedCategoryId = selectedCategoryId?.takeIf { id -> categories.any { it.category.id == id } },
            onSelect = { id -> selectedCategoryId = if (selectedCategoryId == id) null else id },
        )


    var inSelectMode by rememberSaveable { mutableStateOf(false) }
    val selection =
        rememberSaveable(
            saver =
                listSaver<MutableList<Int>, Int>(
                    save = { it.toList() },
                    restore = { it.toMutableStateList() },
                )
        ) {
            mutableStateListOf()
        }
    var selectionAnchorMapId by rememberSaveable { mutableStateOf<Int?>(null) }
    val onExitSelectionMode = {
        inSelectMode = false
        selection.clear()
        selectionAnchorMapId = null
    }

    if (isSearching) {
        BackHandler {
            search.close()
        }
    } else if (inSelectMode) {
        BackHandler(onBack = onExitSelectionMode)
    } else if (!locked) {
        BackHandler { locked = true }
    }

    val downloadUtil = LocalDownloadUtil.current
    var downloadState by remember {
        mutableIntStateOf(Download.STATE_STOPPED)
    }

    val generated = playlist?.playlist?.generated
    val room = LocalListenTogetherManager.current
    val guest = room?.isInRoom == true && !room.isHost
    val editable = generated == null && playlist?.playlist?.isEditable == true && !guest
    val canDeletePlaylist = editable || (spotifyPlaylist && !guest)
    val generatedActions = if (generated == null) null else generatedPlaylistActions(
        navController = navController,
        songs = remember(songs) { songs.map { it.song.toMediaMetadata() } },
        bookmarked = playlist?.playlist?.bookmarkedAt != null,
        saving = false,
        onToggleBookmark = {
            database.transaction {
                playlistBlocking(viewModel.playlistId)?.playlist?.let { update(it.localToggleLike()) }
            }
        },
    )

    LaunchedEffect(songs) {
        mutableSongs.apply {
            clear()
            addAll(songs)
        }
        if (songs.isEmpty() || generated != null) return@LaunchedEffect
        downloadUtil.downloads.collect { downloads ->
            downloadState =
                if (songs.all { downloads[it.song.id]?.state == Download.STATE_COMPLETED }) {
                    Download.STATE_COMPLETED
                } else if (
                    songs.all {
                        downloads[it.song.id]?.state == Download.STATE_QUEUED ||
                            downloads[it.song.id]?.state == Download.STATE_DOWNLOADING ||
                            downloads[it.song.id]?.state == Download.STATE_COMPLETED
                    }
                ) {
                    Download.STATE_DOWNLOADING
                } else {
                    Download.STATE_STOPPED
                }
        }
    }

    var showAddMusic by rememberSaveable { mutableStateOf(false) }
    if (showAddMusic && editable) {
        playlist?.playlist?.let { target ->
            CreatePlaylistDialog(
                onDismiss = { showAddMusic = false },
                targetPlaylist = target,
            )
        }
    }
    var showRemoveDownloadDialog by remember {
        mutableStateOf(false)
    }

    if (showRemoveDownloadDialog && playlist != null) {
        DefaultDialog(
            onDismiss = { showRemoveDownloadDialog = false },
            content = {
                Text(
                    text =
                        stringResource(
                            R.string.remove_download_playlist_confirm,
                            playlistTitle.orEmpty(),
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
                        songs.forEach { song ->
                            DownloadService.sendRemoveDownload(
                                context,
                                ExoDownloadService::class.java,
                                song.song.id,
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

    var showDeletePlaylistDialog by remember {
        mutableStateOf(false)
    }
    if (showDeletePlaylistDialog && canDeletePlaylist) {
        DefaultDialog(
            onDismiss = { showDeletePlaylistDialog = false },
            content = {
                Text(
                    text =
                        stringResource(
                            if (spotifyPlaylist) R.string.delete_spotify_playlist_confirm
                            else R.string.delete_playlist_confirm,
                            playlistTitle.orEmpty(),
                        ),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            },
            buttons = {
                StarSoundFolioSecondaryButton(
                    onClick = {
                        showDeletePlaylistDialog = false
                    }
                ) {
                    Text(text = stringResource(android.R.string.cancel))
                }
                StarSoundFolioPrimaryButton(
                    onClick = {
                        showDeletePlaylistDialog = false
                        viewModel.viewModelScope.launch(Dispatchers.IO) {
                            if (
                                spotifyPlaylist &&
                                    !syncUtils.accountFavorites.unfollowSpotifyPlaylist(viewModel.playlistId)
                            ) {
                                withContext(Dispatchers.Main) {
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.spotify_playlist_remove_failed)
                                    )
                                }
                                return@launch
                            }
                            database.withTransaction {
                                deleteCategoriesForPlaylist(viewModel.playlistId)
                                playlist?.let { delete(it.playlist) }
                            }
                            if (!spotifyPlaylist) {
                                playlist?.playlist?.browseId?.let { YouTube.deletePlaylist(it) }
                            }
                            withContext(Dispatchers.Main) { navController.popBackStack() }
                        }
                    }
                ) {
                    Text(text = stringResource(android.R.string.ok))
                }
            },
        )
    }

    val lazyListState = rememberLazyListState()

    var dragInfo by remember {
        mutableStateOf<Pair<Int, Int>?>(null)
    }
    val reorderableState =
        rememberReorderableLazyListState(
            lazyListState = lazyListState,
            scrollThresholdPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
        ) { from, to ->
            // Use map IDs so header animation and category filtering cannot offset the move.
            val start = mutableSongs.indexOfFirst { it.map.id == from.key }
            val end = mutableSongs.indexOfFirst { it.map.id == to.key }
            if (editable && sortType == PlaylistSongSortType.CUSTOM && start >= 0 && end >= 0 && start != end) {
                dragInfo = (dragInfo?.first ?: start) to end
                mutableSongs.move(start, end)
            }
        }

    LaunchedEffect(reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging) {
            dragInfo?.let { (from, to) ->
                dragInfo = null
                if (!editable || from == to) return@let
                val moved = songs.getOrNull(from)?.map ?: return@let
                val target = songs.getOrNull(to)?.map ?: return@let
                val browseId = playlist?.playlist?.browseId
                database.query {
                    // Resolve positions and the remote successor before changing the same rows.
                    val remoteMove = withTransaction {
                        val maps = playlistSongMaps(viewModel.playlistId, 0)
                        val start = maps.indexOfFirst { it.id == moved.id }
                        val end = maps.indexOfFirst { it.id == target.id }
                        if (start < 0 || end < 0) return@withTransaction null
                        val successor = maps.getOrNull(if (start > end) end else end + 1)
                        move(viewModel.playlistId, maps[start].position, maps[end].position)
                        maps[start].setVideoId?.let { it to successor?.setVideoId }
                    }
                    if (browseId != null && remoteMove != null) {
                        YouTube.moveSongPlaylist(browseId, remoteMove.first, remoteMove.second)
                    }
                }
            }
        }
    }

    val showTopBarTitle by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex > 0
        }
    }

    val displayedSongs =
        (if (isSearching) filteredSongs else mutableSongs).filter {
            categoryFilter.matches(it.song.id)
        }

    LaunchedEffect(displayedSongs) {
        if (selection.isNotEmpty()) {
            val visibleIds = displayedSongs.mapTo(mutableSetOf()) { it.map.id }
            selection.retainAll(visibleIds)
            if (selectionAnchorMapId !in visibleIds) selectionAnchorMapId = selection.firstOrNull()
        }
        prefetchThumbnails(context, displayedSongs.take(20).map { it.song.thumbnailUrl })
    }

    val onTopBarPlaylistDownloadClick: () -> Unit = {
        when (downloadState) {
            Download.STATE_COMPLETED ->
                showRemoveDownloadDialog = true
            Download.STATE_DOWNLOADING,
            Download.STATE_QUEUED -> {
                downloadUtil.cancelPendingDownloads(songs.map { it.song.id })
            }
            else -> {
                songs.forEach { song ->
                    val downloadRequest =
                        DownloadRequest.Builder(
                                song.song.id,
                                song.song.id.toUri(),
                            )
                            .setCustomCacheKey(song.song.id)
                            .setData(
                                song.song.song.title
                                    .toByteArray()
                            )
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

    val onTopBarShuffleClick: () -> Unit = {
        playlist?.let { current ->
            playerConnection.playQueue(
                ListQueue(
                    sourceRoute = AppRoutes.localPlaylist(current.playlist.id, offline = isOffline),
                    title = current.playlist.name,
                    items = songs.shuffled().map { it.song.toMediaItem() },
                )
            )
        }
    }
    val onTopBarPlaylistPlayClick: () -> Unit = {
        if (isThisPlaylistQueueLoaded) {
            playerConnection.togglePlayPause()
        } else {
            playlist?.let { current ->
                playerConnection.playQueue(
                    ListQueue(
                        sourceRoute = AppRoutes.localPlaylist(current.playlist.id, offline = isOffline),
                        title = current.playlist.name,
                        items = songs.map { it.song.toMediaItem() },
                    )
                )
            }
        }
    }
    val onTopBarLikeClick: () -> Unit = {
        playlist?.let { current ->
            database.query {
                update(current.playlist.toggleLike())
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = if (collectionExpansion != null) 1f else screenProgress }) {

            val topBarNavigationIcon: @Composable () -> Unit = {
                if (inSelectMode) {
                    IconButton(onClick = onExitSelectionMode) {
                        Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = null,
                        )
                    }
                } else if (!locked) {
                    IconButton(onClick = { locked = true }) {
                        Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = stringResource(R.string.reorder),
                        )
                    }
                } else {
                    IconButton(
                        onClick = {
                            if (isSearching) {
                                search.close()
                            } else {
                                navController.navigateUp()
                            }
                        },
                        onLongClick = {
                            if (!isSearching) {
                                navController.backToMain()
                            }
                        },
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
                                        displayedSongs
                                            .filter { it.map.id in selection }
                                            .map { it.song },
                                    onDismiss = menuState::dismiss,
                                    clearAction = onExitSelectionMode,
                                    songPosition = if (!editable) null else
                                        displayedSongs
                                            .filter { it.map.id in selection }
                                            .map { it.map }
                                            .sortedBy { it.position },
                                )
                            }
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.more_vert),
                            contentDescription = null,
                        )
                    }
                } else if (!isSearching && locked) {
                    playlist?.let { currentPlaylist ->
                        SongMenuIconButton(
                            onClick = {
                                menuState.show(anchored = true) {
                                    LocalPlaylistMenu(
                                        playlist = currentPlaylist,
                                        onCreatePlaylist = createPlaylist.onClick,
                                        songs = songs,
                                        context = context,
                                        downloadState = downloadState,
                                        onDelete = { showDeletePlaylistDialog = true },
                                        onReorder =
                                            if (editable) {
                                                {
                                                    locked = false
                                                    onSortTypeChange(PlaylistSongSortType.CUSTOM)
                                                }
                                            } else {
                                                null
                                            },
                                        sortType = sortType,
                                        onSortTypeChange = onSortTypeChange,
                                        sortDescending = sortDescending,
                                        onSortDescendingChange = onSortDescendingChange,
                                        showSortDescending = sortType != PlaylistSongSortType.CUSTOM,
                                        onDownload = onTopBarPlaylistDownloadClick,
                                        onQueue = {
                                            playerConnection.addToQueue(songs.map { it.song.toMediaItem() })
                                        },
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            }
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.more_vert),
                                contentDescription = null,
                            )
                        }
                    }
                }
            }
            val coverThumbnails = remember(songs, playlist) {
                songs.asSequence().mapNotNull { it.song.thumbnailUrl }.take(4).toList()
                    .ifEmpty { playlist?.songThumbnails.orEmpty().filterNotNull().take(4) }
            }
            PlaylistDetailLayout(
                playlistId = playlist?.playlist?.browseId ?: viewModel.playlistId,
                artworkUrl = playlist?.playlist?.thumbnailUrl,
                thumbnails = coverThumbnails,
                search = search,
                title = playlistTitle.orEmpty(),
                state = lazyListState,
                navigationIcon = if (gestureNavigationEnabled() && (!locked || !inSelectMode)) null else topBarNavigationIcon,
                menuSections = if (inSelectMode || isSearching) emptyList() else generatedActions?.menuSections.orEmpty(),
                actions = {
                    if (!inSelectMode && locked && !isSearching && editable) {
                        IrideOutlineIconButton(
                            onClick = { showAddMusic = true },
                            icon = R.drawable.add_bold,
                            contentDescription = stringResource(R.string.playlist_draft_add_music),
                            size = 40.dp,
                            iconSize = 20.dp,
                        )
                    }
                    if (!inSelectMode && locked && !isSearching) {
                        if (generatedActions != null) {
                            generatedActions.bookmark()
                        } else if (playlist != null) {
                            PlaylistBookmarkButton(
                                bookmarked = playlist?.playlist?.bookmarkedAt != null,
                                onToggleBookmark = onTopBarLikeClick,
                                enabled = true,
                            )
                        }
                    }
                    if (generatedActions == null || inSelectMode) topBarActions()
                },
                topBarContent =
                    if (inSelectMode || (!locked && !gestureNavigationEnabled()))
                        ({
                            Text(
                                when {
                                    inSelectMode ->
                                        pluralStringResource(
                                            R.plurals.n_selected,
                                            selection.size,
                                            selection.size,
                                        )
                                    !locked -> stringResource(R.string.reorder)
                                    else -> ""
                                }
                            )
                        })
                    else null,
            ) {
                playlist?.let { playlist ->
                    val isEmptyPlaylist =
                        playlist.songCount == 0 && (playlist.playlist.remoteSongCount ?: 0) == 0
                    playlistPageSections(
                        capabilities = PlaylistPageCapabilities(
                            showHeader = !isSearching,
                            showPlaybackControls = !isEmptyPlaylist || isSearching,
                            showFilters = !isEmptyPlaylist && !isSearching && categories.isNotEmpty(),
                        ),
                        header = {
                            PlaylistDetailHeader(
                                personal = playlist.playlist.run {
                                    generated == null && isEditable && (isLocal || isAutoSync || browseId == null)
                                },
                                title = playlist.title,
                                playlistId = playlist.playlist.browseId ?: playlist.id,
                                generated = playlist.playlist.generated,
                                thumbnailUrl = playlist.playlist.thumbnailUrl,
                                thumbnails = coverThumbnails,
                                count = if (playlist.songCount == 0) playlist.playlist.remoteSongCount ?: 0 else playlist.songCount,
                                totalDuration = playlistLength,
                                onRefresh = if (playlist.playlist.generated == GeneratedPlaylist.DISCOVER_WEEKLY) {
                                    viewModel::refreshDiscoveryWeekly
                                } else null,
                                artwork = if (artistMix == null) null else { artworkModifier ->
                                    ArtistMixArtwork(
                                        artistMix,
                                        artworkModifier.playlistExpansionTarget(
                                            artworkKey = viewModel.playlistId,
                                            branded = true,
                                        ),
                                    )
                                },
                                onRename = if (!editable) null else { name ->
                                    val entity = playlist.playlist
                                    database.query { update(entity.copy(name = name, lastUpdateTime = currentLocalDateTime())) }
                                    viewModel.viewModelScope.launch(Dispatchers.IO) {
                                        entity.browseId?.let { YouTube.renamePlaylist(it, name) }
                                    }
                                },
                            )
                        },
                        playbackControls = {
                            PlaylistControls(
                                search = search,
                                searchEnabled = locked && !inSelectMode,
                                onShuffleClick = onTopBarShuffleClick,
                                onPlayClick = onTopBarPlaylistPlayClick,
                                isPlaying = isThisPlaylistPlaying,
                            )
                        },
                        filters = {
                            if (categories.isNotEmpty()) {
                                CategoryPillsRow(
                                    state = categoryFilter,
                                    modifier = Modifier.detailItemEntrance(EntrancePart.Controls),
                                )
                            }
                        },
                    )

                    if (isEmptyPlaylist && editable) {
                        item(key = "empty_playlist_add") {
                            StarSoundFolioPrimaryButton(
                                onClick = { showAddMusic = true },
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                            ) {
                                Icon(painterResource(R.drawable.add), null, Modifier.size(20.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(stringResource(R.string.playlist_draft_add_music))
                            }
                        }
                    }
                }

                playlistSearchEmpty(search, displayedSongs.isEmpty() && songs.isNotEmpty())
                itemsIndexed(
                    items = displayedSongs,
                    key = { _, song -> song.map.id },
                ) { index, song ->
                    ReorderableItem(
                        state = reorderableState,
                        key = song.map.id,
                    ) { isDragging ->
                        val currentItem by rememberUpdatedState(song)

                        fun deleteFromPlaylist() {
                            val browseId = playlist?.playlist?.browseId
                            val setVideoId = currentItem.map.setVideoId
                            val songId = currentItem.map.songId
                            val playlistId = currentItem.map.playlistId

                            viewModel.viewModelScope.launch(Dispatchers.IO) {
                                database.withTransaction {
                                    move(playlistId, currentItem.map.position, Int.MAX_VALUE)
                                    delete(currentItem.map.copy(position = Int.MAX_VALUE))
                                }

                                if (browseId != null) {
                                    syncUtils.scheduleRemoveFromPlaylist(
                                        browseId,
                                        songId,
                                        playlistId,
                                    ) {
                                        var resolvedSetVideoId: String? = setVideoId
                                        if (resolvedSetVideoId == null) {
                                            for (attempt in 0 until 10) {
                                                resolvedSetVideoId = database.getSetVideoId(songId)?.setVideoId
                                                if (resolvedSetVideoId != null) break
                                                delay(3_000L)
                                            }
                                        }
                                        resolvedSetVideoId
                                    }
                                }
                            }
                        }

                        val dismissBoxState =
                            rememberSwipeToDismissBoxState(
                                positionalThreshold = { totalDistance -> totalDistance }
                            )
                        var processedDismiss by remember { mutableStateOf(false) }
                        LaunchedEffect(dismissBoxState.currentValue) {
                            val dv = dismissBoxState.currentValue
                            if (
                                editable && !locked && !inSelectMode && swipeRemoveEnabled &&
                                    !processedDismiss &&
                                    (dv == SwipeToDismissBoxValue.StartToEnd ||
                                        dv == SwipeToDismissBoxValue.EndToStart)
                            ) {
                                processedDismiss = true
                                deleteFromPlaylist()
                            }
                            if (dv == SwipeToDismissBoxValue.Settled) {
                                processedDismiss = false
                            }
                        }

                        val onCheckedChange: (Boolean) -> Unit = {
                            if (it) {
                                selection.add(song.map.id)
                            } else {
                                selection.remove(Integer.valueOf(song.map.id))
                            }
                        }

                        val content: @Composable () -> Unit = {
                            SongListItem(
                                song = song.song,
                                subtitleColor = Color.Unspecified,
                                isActive = song.song.id == mediaMetadata?.id,
                                isPlaying = isPlaying,
                                trailingContent = {
                                    if (inSelectMode) {
                                        SelectionIndicator(
                                            selected = selection.contains(song.map.id),
                                            onClick = {
                                                onCheckedChange(!selection.contains(song.map.id))
                                            },
                                        )
                                    } else {
                                        val reordering =
                                            sortType == PlaylistSongSortType.CUSTOM &&
                                                !locked &&
                                                !inSelectMode &&
                                                !isSearching &&
                                                editable
                                        SongRowReorderButton(
                                            reordering = reordering,
                                            onMenuClick = {
                                                menuState.show(anchored = true) {
                                                    SongMenu(
                                                        originalSong = song.song,
                                                        playlistSong = song.takeIf { editable },
                                                        playlistBrowseId =
                                                            playlist?.playlist?.browseId,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                        )
                                    }
                                },
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .starSoundFolioCombinedClickable(
                                            explicitTrack = !inSelectMode && song.song.song.explicit,
                                            onClick = {
                                                if (inSelectMode) {
                                                    onCheckedChange(
                                                        !selection.contains(song.map.id)
                                                    )
                                                } else if (song.song.id == mediaMetadata?.id) {
                                                    playerConnection.togglePlayPause()
                                                } else {
                                                    playerConnection.playQueue(
                                                        ListQueue(
                                                            sourceRoute = AppRoutes.localPlaylist(viewModel.playlistId, offline = isOffline),
                                                            title = playlist!!.playlist.name,
                                                            items =
                                                                songs.map { it.song.toMediaItem() },
                                                            startIndex =
                                                                songs.indexOfFirst {
                                                                    it.map.id == song.map.id
                                                                },
                                                        )
                                                    )
                                                }
                                            },
                                            onLongClick = {
                                                if (inSelectMode && selection.contains(song.map.id)) {
                                                    if (selection.size == displayedSongs.size) {
                                                        selection.clear()
                                                    } else {
                                                        selection.clear()
                                                        selection.addAll(
                                                            displayedSongs.map { it.map.id }
                                                        )
                                                    }
                                                } else if (inSelectMode) {
                                                    val anchorIndex =
                                                        selectionAnchorMapId?.let { anchorMapId ->
                                                            displayedSongs.indexOfFirst {
                                                                it.map.id == anchorMapId
                                                            }
                                                        } ?: -1

                                                    if (anchorIndex == -1) {
                                                        onCheckedChange(true)
                                                        selectionAnchorMapId = song.map.id
                                                    } else {
                                                        val range =
                                                            if (anchorIndex <= index)
                                                                anchorIndex..index
                                                            else index..anchorIndex
                                                        for (rangeIndex in range) {
                                                            val rangeMapId =
                                                                displayedSongs[rangeIndex].map.id
                                                            if (rangeMapId !in selection) {
                                                                selection.add(rangeMapId)
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    menuState.show(anchored = true) {
                                                        SongMenu(
                                                            originalSong = song.song,
                                                            playlistSong = song.takeIf { editable },
                                                            playlistBrowseId = playlist?.playlist?.browseId,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                }
                                            },
                                        ),
                            )
                        }

                        val rowMotionModifier =
                            playlistRowMotion()

                        if (!editable || locked || inSelectMode || !swipeRemoveEnabled) {
                            Box(modifier = rowMotionModifier) {
                                content()
                            }
                        } else {
                            SwipeToDismissBox(
                                state = dismissBoxState,
                                backgroundContent = {},
                                modifier = rowMotionModifier,
                            ) {
                                content()
                            }
                        }
                    }
                }
                if (spotifyPlaylist && songs.isEmpty() && viewModel.playlistId in loadingSpotifyPlaylists) {
                    item(key = "playlist_sync_progress") {
                        LibrarySyncMessage(200.dp)
                    }
                }
                if (!spotifyPlaylist && playlist != null) {
                    item(key = "playlist_source") {
                        LibraryFooterCount(text = stringResource(R.string.playlist_data_from_youtube_music))
                    }
                }
            }

        }

        val topBarTitle: @Composable () -> Unit = {
            if (inSelectMode) {
                Text(pluralStringResource(R.plurals.n_selected, selection.size, selection.size))
            } else if (!locked) {
                Text(stringResource(R.string.reorder))
            } else if (showTopBarTitle) {
                Text(playlist?.playlist?.name.orEmpty())
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier.windowInsetsPadding(
                        LocalPlayerAwareWindowInsets.current.union(WindowInsets.ime)
                    )
                    .align(Alignment.BottomCenter),
        )
    }
}
