/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.playlist

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import com.metrolist.music.ui.component.IrideCheckbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastForEachReversed
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import com.metrolist.music.LocalDatabase
import com.metrolist.music.LocalDownloadUtil
import com.metrolist.music.LocalListenTogetherManager
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.db.entities.PlaylistEntity
import com.metrolist.music.db.entities.PlaylistSongMap
import com.metrolist.music.db.entities.toggleLike
import com.metrolist.music.extensions.toMediaItem
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.playback.ExoDownloadService
import com.metrolist.music.playback.queues.ListQueue
import com.metrolist.music.playback.queues.YouTubePlaylistQueue
import com.metrolist.music.ui.component.DefaultDialog
import com.metrolist.music.ui.component.StarSoundFolioPrimaryButton
import com.metrolist.music.ui.component.StarSoundFolioSecondaryButton
import com.metrolist.music.ui.component.IrideLoadingIndicator
import com.metrolist.music.ui.component.LibraryFooterCount
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.SongMenuIconButton
import com.metrolist.music.ui.menu.YouTubePlaylistMenu
import com.metrolist.music.ui.menu.YouTubeSelectionSongMenu
import com.metrolist.music.viewmodels.OnlinePlaylistViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun OnlinePlaylistScreen(
    navController: NavController,
    isOffline: Boolean = false,
    viewModel: OnlinePlaylistViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val listenTogetherManager = LocalListenTogetherManager.current
    val isListenTogetherGuest = listenTogetherManager?.let { it.isInRoom && !it.isHost } ?: false
    val coroutineScope = rememberCoroutineScope()

    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val queueTitle by playerConnection.queueTitle.collectAsState()

    val playlist by viewModel.playlist.collectAsState()
    val songs by viewModel.playlistSongs.collectAsState()
    val dbPlaylist by viewModel.dbPlaylist.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isLoadingMore by viewModel.isLoadingMore.collectAsState()
    val error by viewModel.error.collectAsState()
    val isPodcastPlaylist = viewModel.isPodcastPlaylist

    val isThisPlaylistQueueLoaded = playlist != null && queueTitle == playlist?.title
    val isThisPlaylistPlaying = isPlaying && isThisPlaylistQueueLoaded

    val lazyListState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    val createPlaylist = rememberCreatePlaylistAction(navController)
    val search = rememberPlaylistSearch()
    val query = search.query
    val isSearching = search.active
    val indexedSongs = remember(songs) { songs.mapIndexed { index, song -> index to song } }
    val duration = remember(songs) { songs.sumOf { it.duration ?: 0 } }
    val covers = remember(songs) { songs.take(4).map { it.thumbnail } }
    val filteredSongs =
        remember(indexedSongs, query.text) {
            indexedSongs.filter { (_, song) ->
                query.text.isEmpty() ||
                    song.title.contains(query.text, true) ||
                    song.artists.fastAny { it.name.contains(query.text, true) }
            }
        }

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
    var selectionAnchorSongId by rememberSaveable { mutableStateOf<String?>(null) }
    val onExitSelectionMode = {
        inSelectMode = false
        selection.clear()
        selectionAnchorSongId = null
    }

    LaunchedEffect(filteredSongs) {
        selection.fastForEachReversed { songId ->
            if (filteredSongs.find { it.second.id == songId } == null) {
                selection.remove(songId)
            }
        }

        if (
            selectionAnchorSongId != null &&
                filteredSongs.none { it.second.id == selectionAnchorSongId }
        ) {
            selectionAnchorSongId =
                filteredSongs.firstOrNull { it.second.id in selection }?.second?.id
        }
    }

    val downloadUtil = LocalDownloadUtil.current
    var downloadState by remember { mutableIntStateOf(Download.STATE_STOPPED) }
    LaunchedEffect(songs) {
        if (songs.isEmpty()) return@LaunchedEffect
        downloadUtil.downloads.collect { downloads ->
            downloadState =
                if (songs.all { downloads[it.id]?.state == Download.STATE_COMPLETED }) {
                    Download.STATE_COMPLETED
                } else if (
                    songs.all {
                        downloads[it.id]?.state == Download.STATE_QUEUED ||
                            downloads[it.id]?.state == Download.STATE_DOWNLOADING ||
                            downloads[it.id]?.state == Download.STATE_COMPLETED
                    }
                ) {
                    Download.STATE_DOWNLOADING
                } else {
                    Download.STATE_STOPPED
                }
        }
    }
    var showRemoveDownloadDialog by remember { mutableStateOf(false) }

    val onControlPanelShuffleClick: () -> Unit = {
        playlist?.let { current ->
            playerConnection.playQueue(
                ListQueue(
                    sourceRoute = AppRoutes.onlinePlaylist(current.id, offline = isOffline),
                    title = current.title,
                    items = songs.shuffled().map { it.toMediaItem() },
                )
            )
        }
    }
    val onControlPanelPlayClick: () -> Unit = {
        if (!isListenTogetherGuest) {
            if (isThisPlaylistQueueLoaded) {
                playerConnection.togglePlayPause()
            } else {
                playlist?.let { current ->
                    playerConnection.playQueue(
                        YouTubePlaylistQueue(
                            playlistId = current.id,
                            playlistTitle = current.title,
                            initialSongs = songs,
                            initialContinuation = viewModel.continuation,
                        )
                    )
                }
            }
        }
    }
    val onTopBarLikeClick: () -> Unit = {
        playlist?.let { current ->
            if (dbPlaylist != null) {
                database.transaction {
                    val currentPlaylist = dbPlaylist!!.playlist
                    update(currentPlaylist, current)
                    update(currentPlaylist.toggleLike())
                }
            } else {
                database.transaction {
                    val playlistEntity =
                        PlaylistEntity(
                                name = current.title,
                                browseId = current.id,
                                thumbnailUrl = current.thumbnail,
                                isEditable = current.isEditable,
                                remoteSongCount =
                                    current.songCountText?.let {
                                        Regex("""\d+""").find(it)?.value?.toIntOrNull()
                                    },
                                playEndpointParams = current.playEndpoint?.params,
                                shuffleEndpointParams = current.shuffleEndpoint?.params,
                                radioEndpointParams = current.radioEndpoint?.params,
                            )
                            .toggleLike()
                    insert(playlistEntity)
                    coroutineScope.launch(Dispatchers.IO) {
                        songs
                            .map { it.toMediaMetadata() }
                            .onEach { insert(it) }
                            .mapIndexed { index, song ->
                                PlaylistSongMap(
                                    songId = song.id,
                                    playlistId = playlistEntity.id,
                                    position = index,
                                    setVideoId = song.setVideoId,
                                )
                            }
                            .forEach { insert(it) }
                    }
                }
            }
        }
    }

    if (showRemoveDownloadDialog) {
        DefaultDialog(
            onDismiss = { showRemoveDownloadDialog = false },
            content = {
                Text(
                    text =
                        stringResource(
                            R.string.remove_download_playlist_confirm,
                            playlist?.title ?: "",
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

    Box(modifier = Modifier.fillMaxSize()) {
        val topBarActions: @Composable RowScope.() -> Unit = {
            if (inSelectMode) {
                IrideCheckbox(
                    checked = selection.size == filteredSongs.size && selection.isNotEmpty(),
                    onCheckedChange = {
                        if (selection.size == filteredSongs.size) {
                            selection.clear()
                        } else {
                            selection.clear()
                            selection.addAll(filteredSongs.map { it.second.id })
                        }
                    },
                )
                SongMenuIconButton(
                    enabled = selection.isNotEmpty(),
                    onClick = {
                        menuState.show(anchored = true) {
                            YouTubeSelectionSongMenu(
                                songSelection =
                                    filteredSongs
                                        .filter { it.second.id in selection }
                                        .map { it.second },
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
            } else if (!isSearching) {
                playlist?.let { currentPlaylist ->
                    SongMenuIconButton(
                        onClick = {
                            menuState.show(anchored = true) {
                                YouTubePlaylistMenu(
                                    showPageControls = false,
                                    onCreatePlaylist = createPlaylist.onClick,
                                    showDownloadAction = true,
                                    playlist = currentPlaylist,
                                    songs = songs,
                                    coroutineScope = coroutineScope,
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
        PlaylistContentLayout(
            title = playlist?.title.orEmpty(),
            playlistId = playlist?.id,
            artworkUrl = playlist?.thumbnail,
            thumbnails = covers,
            navController = navController,
            search = search,
            state = lazyListState,
            onExitSelection = if (inSelectMode) onExitSelectionMode else null,
            actions = {
                if (playlist != null && !inSelectMode && !isSearching) {
                    PlaylistBookmarkButton(
                        bookmarked = dbPlaylist?.playlist?.bookmarkedAt != null,
                        onToggleBookmark = onTopBarLikeClick,
                        enabled = true,
                    )
                }
                topBarActions()
            },
            topBarContent =
                if (inSelectMode)
                    ({
                        Text(
                            when {
                                inSelectMode ->
                                    if (isPodcastPlaylist) {
                                        pluralStringResource(
                                            R.plurals.n_episode,
                                            selection.size,
                                            selection.size,
                                        )
                                    } else {
                                        pluralStringResource(
                                            R.plurals.n_song,
                                            selection.size,
                                            selection.size,
                                        )
                                    }
                                else -> ""
                            }
                        )
                    })
                else null,
        ) {
            if (playlist == null) {
                playlistPlaceholder(isLoading, error, songs.isEmpty()) { viewModel.retry() }
            } else {
                playlist?.let { playlist ->
                    playlistContent(
                        title = playlist.title,
                        playlistId = playlist.id,
                        thumbnailUrl = playlist.thumbnail,
                        thumbnails = covers,
                        count = songs.size,
                        totalDuration = duration,
                        search = search,
                        onShuffleClick = onControlPanelShuffleClick,
                        onPlayClick = onControlPanelPlayClick,
                        isPlaying = isThisPlaylistPlaying,
                        isPodcastPlaylist = isPodcastPlaylist,
                        author = playlist.author?.name,
                        authorId = playlist.author?.id,
                    )
                    if (songs.isEmpty()) {
                        playlistPlaceholder(isLoading, error) { viewModel.retry() }
                    }

                    playlistSearchEmpty(search, filteredSongs.isEmpty() && songs.isNotEmpty())
                    itemsIndexed(filteredSongs, key = { _, row -> row.first }) { index, (_, songItem) ->
                        val onCheckedChange: (Boolean) -> Unit = {
                            if (it) {
                                selection.add(songItem.id)
                            } else {
                                selection.remove(songItem.id)
                            }
                        }

                        PlaylistTrack(
                            song = songItem,
                            navController = navController,
                            isActive = mediaMetadata?.id == songItem.id,
                            isPlaying = isPlaying,
                            isSelected = inSelectMode && songItem.id in selection,
                            onCheckedChange = if (inSelectMode) onCheckedChange else null,
                            onSelectRange = if (!inSelectMode) null else ({
                                val anchorIndex =
                                    selectionAnchorSongId?.let { anchorSongId ->
                                        filteredSongs.indexOfFirst {
                                            it.second.id == anchorSongId
                                        }
                                    } ?: -1

                                if (anchorIndex == -1) {
                                    onCheckedChange(true)
                                    selectionAnchorSongId = songItem.id
                                } else {
                                    val range =
                                        if (anchorIndex <= index)
                                            anchorIndex..index
                                        else index..anchorIndex
                                    for (rangeIndex in range) {
                                        val rangeSongId =
                                            filteredSongs[rangeIndex].second.id
                                        if (rangeSongId !in selection) {
                                            selection.add(rangeSongId)
                                        }
                                    }
                                }
                            }),
                            onPlay = {
                                if (songItem.id == mediaMetadata?.id) {
                                    playerConnection.togglePlayPause()
                                } else {
                                    playerConnection.playQueue(
                                        YouTubePlaylistQueue(
                                            playlistId = playlist.id,
                                            playlistTitle = playlist.title,
                                            initialSongs = filteredSongs.map { it.second },
                                            initialContinuation = viewModel.continuation,
                                            startIndex = index,
                                        )
                                    )
                                }
                            },
                        )
                    }

                    if (isLoadingMore) {
                        item(key = "loading_more") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                IrideLoadingIndicator()
                            }
                        }
                    }
                    if (!isLoading && !isLoadingMore) {
                        item(key = "playlist_source") {
                            LibraryFooterCount(text = stringResource(R.string.playlist_data_from_youtube_music))
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
