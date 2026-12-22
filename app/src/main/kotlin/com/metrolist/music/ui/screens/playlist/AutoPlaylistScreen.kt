/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.playlist

import com.metrolist.music.navigation.AppRoutes

import com.metrolist.music.ui.component.LibrarySyncMessage
import com.metrolist.music.ui.component.TrackAssociationPlaceholder
import com.metrolist.music.ui.component.StarSoundFolioPrimaryButton
import com.metrolist.music.ui.component.StarSoundFolioSecondaryButton

import android.net.Uri
import com.metrolist.music.ui.component.StarSoundFolioToast as Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import com.metrolist.music.ui.component.starSoundFolioCombinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachReversed
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import com.metrolist.innertube.YouTube
import com.metrolist.music.LocalDownloadUtil
import com.metrolist.music.LocalListenTogetherManager
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.LocalSyncUtils
import com.metrolist.music.R
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.constants.AutoPlaylistSongSortDescendingKey
import com.metrolist.music.constants.AutoPlaylistSongSortType
import com.metrolist.music.constants.AutoPlaylistSongSortTypeKey
import com.metrolist.music.constants.HideExplicitKey
import com.metrolist.music.constants.CONTENT_TYPE_SONG
import com.metrolist.music.constants.YtmSyncKey
import com.metrolist.music.db.entities.Song
import com.metrolist.music.extensions.toMediaItem
import com.metrolist.music.playback.ExoDownloadService
import com.metrolist.music.playback.queues.ListQueue
import com.metrolist.music.ui.component.DefaultDialog
import com.metrolist.music.ui.component.EmptyPlaceholder
import com.metrolist.music.ui.component.GlassPlaylistCover
import com.metrolist.music.ui.component.playlistExpansionTarget
import com.metrolist.music.ui.theme.CollectionArtworkShape
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.component.StarSoundFolioMenuAction
import com.metrolist.music.ui.component.LibraryFooterCount
import com.metrolist.music.ui.component.PlaylistPageCapabilities
import com.metrolist.music.ui.component.playlistPageSections
import com.metrolist.music.ui.component.SongMenuIconButton
import com.metrolist.music.ui.component.TrackOverflowIcon
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.SelectionIndicator
import com.metrolist.music.ui.component.SongListItem
import com.metrolist.music.ui.menu.AutoPlaylistMenu
import com.metrolist.music.ui.menu.SelectionSongMenu
import com.metrolist.music.ui.menu.SongMenu
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.ui.utils.isScrollingUp
import com.metrolist.music.ui.utils.prefetchThumbnails
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.AutoPlaylistViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AutoPlaylistScreen(
    navController: NavController,
    isOffline: Boolean = false,
    viewModel: AutoPlaylistViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val listenTogetherManager = LocalListenTogetherManager.current
    val syncUtils = LocalSyncUtils.current
    val accountFavorites = syncUtils.accountFavorites
    val youtubeSync by syncUtils.syncState.collectAsState()
    val isListenTogetherGuest = listenTogetherManager?.isInRoom == true && !listenTogetherManager.isHost
    val uploadUnsupportedFormatStr = stringResource(R.string.upload_unsupported_format)
    val uploadFileTooLargeStr = stringResource(R.string.storage_upload_limit)
    val uploadFailedStr = stringResource(R.string.upload_failed)
    val uploadCompleteStr = stringResource(R.string.upload_complete)
    val playerConnection = LocalPlayerConnection.current
    val isPlaying = playerConnection?.isEffectivelyPlaying?.collectAsState()?.value == true
    val mediaMetadata = playerConnection?.mediaMetadata?.collectAsState()?.value
    val queueTitle = playerConnection?.queueTitle?.collectAsState()?.value
    val playlist =
        when (viewModel.playlist) {
            "all_tracks" -> stringResource(if (isOffline) R.string.downloaded_songs else R.string.all_tracks)
            "local_songs" -> stringResource(R.string.local_songs)
            "liked" -> stringResource(R.string.starred)
            "downloaded" -> stringResource(R.string.downloaded_songs)
            "uploaded" -> stringResource(R.string.uploaded_playlist)
            "starred" -> stringResource(R.string.starred)
            else -> stringResource(R.string.offline)
        }

    val songs by viewModel.likedSongs.collectAsState(null)
    val unmatchedSpotify by viewModel.unmatchedSpotifyLikes.collectAsState(emptyList())
    val accountSyncStatus by viewModel.accountSyncStatus.collectAsState()
    val online by viewModel.online.collectAsState()
    val favoritesSyncing = viewModel.playlist in setOf("liked", "starred") &&
        (accountSyncStatus.syncing || youtubeSync.likedSongs == com.metrolist.music.utils.SyncStatus.Syncing)

    val playlistSongCount by viewModel.playlistSongCount.collectAsState()
    val favoriteCoverThumbnails by viewModel.favoriteCoverThumbnails.collectAsState()
    val search = rememberPlaylistSearch()
    val isSearching = search.active
    val query = search.query
    val createPlaylist = rememberCreatePlaylistAction(navController)

    val hideExplicit by rememberPreference(key = HideExplicitKey, defaultValue = false)

    val (ytmSync) = rememberPreference(YtmSyncKey, true)

    val likeLength by viewModel.playlistDuration.collectAsState()

    val playlistId = viewModel.playlist
    val playlistType =
        when (playlistId) {
            "liked" -> PlaylistType.LIKE
            "downloaded" -> PlaylistType.DOWNLOAD
            "uploaded" -> PlaylistType.UPLOADED
            "starred" -> PlaylistType.STARRED
            else -> PlaylistType.OTHER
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

    if (isSearching) {
        BackHandler {
            search.close()
        }
    } else if (inSelectMode) {
        BackHandler(onBack = onExitSelectionMode)
    }

    val (sortType, onSortTypeChange) =
        rememberEnumPreference(
            AutoPlaylistSongSortTypeKey,
            AutoPlaylistSongSortType.CREATE_DATE,
        )
    val (sortDescending, onSortDescendingChange) =
        rememberPreference(AutoPlaylistSongSortDescendingKey, true)

    val downloadUtil = LocalDownloadUtil.current
    var downloadState by remember {
        mutableIntStateOf(Download.STATE_STOPPED)
    }

    val scope = rememberCoroutineScope()
    var isPlaylistPlaybackPending by remember(playlistId) { mutableStateOf(false) }

    var showUploadDialog by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableFloatStateOf(0f) }
    var currentUploadIndex by remember { mutableIntStateOf(0) }
    var totalUploads by remember { mutableIntStateOf(0) }
    var currentFileName by remember { mutableStateOf("") }
    var isUploading by remember { mutableStateOf(false) }
    var uploadJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val filePickerLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenMultipleDocuments()
        ) { uris: List<Uri> ->
            if (uris.isNotEmpty()) {
                uploadJob = scope.launch {
                    isUploading = true
                    showUploadDialog = true
                    totalUploads = uris.size
                    var successCount = 0

                    uris.forEachIndexed { index, uri ->
                        currentUploadIndex = index + 1
                        uploadProgress = 0f

                        try {
                            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "unknown"
                            currentFileName = fileName
                            val extension = fileName.substringAfterLast('.', "").lowercase()

                            if (extension !in YouTube.SUPPORTED_UPLOAD_TYPES) {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(
                                            context,
                                            uploadUnsupportedFormatStr,
                                            Toast.LENGTH_SHORT,
                                        )
                                        .show()
                                }
                                return@forEachIndexed
                            }

                            val inputStream = context.contentResolver.openInputStream(uri)
                            val data = inputStream?.readBytes()
                            inputStream?.close()

                            if (data == null) return@forEachIndexed

                            if (data.size > YouTube.MAX_UPLOAD_SIZE) {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(
                                            context,
                                            uploadFileTooLargeStr,
                                            Toast.LENGTH_SHORT,
                                        )
                                        .show()
                                }
                                return@forEachIndexed
                            }

                            val result =
                                YouTube.uploadSong(
                                    filename = fileName,
                                    data = data,
                                    onProgress = { progress ->
                                        uploadProgress = progress
                                    },
                                )

                            if (result.isSuccess && result.getOrDefault(false)) {
                                successCount++
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(
                                        context,
                                        uploadFailedStr + ": ${e.message}",
                                        Toast.LENGTH_SHORT,
                                    )
                                    .show()
                            }
                        }
                    }

                    isUploading = false

                    if (successCount > 0) {
                        uploadProgress = 1f
                        currentFileName = uploadCompleteStr
                        kotlinx.coroutines.delay(1000)

                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                    context,
                                    uploadCompleteStr,
                                    Toast.LENGTH_SHORT,
                                )
                                .show()
                        }

                        showUploadDialog = false

                        viewModel.syncUploadedSongs()
                    } else {
                        showUploadDialog = false
                    }
                }
            }
        }

    LaunchedEffect(Unit) {
        if (ytmSync) {
            viewModel.refresh()
        }
    }

    LaunchedEffect(songs) {
        if (songs?.isEmpty() == true) return@LaunchedEffect
        downloadUtil.downloads.collect { downloads ->
            downloadState =
                if (
                    songs?.all { downloads[it.song.id]?.state == Download.STATE_COMPLETED } == true
                ) {
                    Download.STATE_COMPLETED
                } else if (
                    songs?.all {
                        downloads[it.song.id]?.state == Download.STATE_QUEUED ||
                            downloads[it.song.id]?.state == Download.STATE_DOWNLOADING ||
                            downloads[it.song.id]?.state == Download.STATE_COMPLETED
                    } == true
                ) {
                    Download.STATE_DOWNLOADING
                } else {
                    Download.STATE_STOPPED
                }
        }
    }

    var showRemoveDownloadDialog by remember {
        mutableStateOf(false)
    }

    if (showRemoveDownloadDialog) {
        DefaultDialog(
            onDismiss = { showRemoveDownloadDialog = false },
            content = {
                Text(
                    text = stringResource(R.string.remove_download_playlist_confirm, playlist),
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
                        songs!!.forEach { song ->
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

    if (showUploadDialog) {
        DefaultDialog(
            onDismiss = {
                if (isUploading) {
                    uploadJob?.cancel()
                    isUploading = false
                }
                showUploadDialog = false
            },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.upload),
                    contentDescription = null,
                )
            },
            title = { Text(stringResource(R.string.uploading)) },
            buttons = {
                StarSoundFolioSecondaryButton(
                    onClick = {
                        if (isUploading) {
                            uploadJob?.cancel()
                            isUploading = false
                        }
                        showUploadDialog = false
                    }
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        ) {
            Text(
                text = stringResource(R.string.upload_progress, currentUploadIndex, totalUploads),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = currentFileName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { uploadProgress },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    val favoriteGroups = if (unmatchedSpotify.isNotEmpty()) {
        accountFavorites.favoriteGroups.collectAsState(emptyList()).value
    } else emptyList()
    var filteredSongs by remember(playlistId) { mutableStateOf(emptyList<Song>()) }
    LaunchedEffect(songs, query.text) {
        val sourceSongs = songs.orEmpty()
        val queryText = query.text
        filteredSongs = withContext(Dispatchers.Default) {
            sourceSongs.asSequence()
                .filter { song ->
                    queryText.isEmpty() || song.song.title.contains(queryText, true) ||
                        song.artists.any { it.name.contains(queryText, true) }
                }
                .toList()
        }
    }

    val unmatchedByUri = remember(unmatchedSpotify, query.text) {
        unmatchedSpotify.filter {
            query.text.isBlank() || it.title.orEmpty().contains(query.text, ignoreCase = true) ||
                it.artist.orEmpty().contains(query.text, ignoreCase = true)
        }.associateBy { it.uri }
    }
    val songIndexes = remember(filteredSongs, unmatchedByUri.isEmpty()) {
        if (unmatchedByUri.isEmpty()) emptyMap()
        else filteredSongs.indices.associateBy { filteredSongs[it].id }
    }
    val rowKeys = remember(filteredSongs, unmatchedByUri, favoriteGroups, sortType, sortDescending) {
        if (unmatchedByUri.isEmpty() || favoriteGroups.isEmpty()) {
            filteredSongs.map { it.id } + unmatchedByUri.keys
        } else {
            val songsById = filteredSongs.associateBy(Song::id)
            val collator = Collator.getInstance(Locale.getDefault()).apply { strength = Collator.PRIMARY }
            val direction = if (sortDescending) -1 else 1
            val visible = favoriteGroups.flatten()
                .filter { it in songsById || it in unmatchedByUri }
                .distinct()
            when (sortType) {
                AutoPlaylistSongSortType.CREATE_DATE -> if (sortDescending) visible else visible.asReversed()
                AutoPlaylistSongSortType.NAME -> visible.sortedWith { left, right ->
                    direction * collator.compare(
                        songsById[left]?.song?.title ?: unmatchedByUri[left]?.title.orEmpty(),
                        songsById[right]?.song?.title ?: unmatchedByUri[right]?.title.orEmpty(),
                    )
                }
                AutoPlaylistSongSortType.ARTIST -> visible.sortedWith { left, right ->
                    direction * collator.compare(
                        songsById[left]?.orderedArtists?.joinToString("") { it.name }
                            ?: unmatchedByUri[left]?.artist.orEmpty(),
                        songsById[right]?.orderedArtists?.joinToString("") { it.name }
                            ?: unmatchedByUri[right]?.artist.orEmpty(),
                    )
                }
                AutoPlaylistSongSortType.PLAY_TIME -> visible.sortedWith { left, right ->
                    val leftTime = songsById[left]?.song?.totalPlayTime ?: 0L
                    val rightTime = songsById[right]?.song?.totalPlayTime ?: 0L
                    direction * leftTime.compareTo(rightTime)
                }
            }
        }
    }

    LaunchedEffect(filteredSongs) {
        selection.fastForEachReversed { songId ->
            if (filteredSongs.find { it.id == songId } == null) {
                selection.remove(songId)
            }
        }

        if (
            selectionAnchorSongId != null && filteredSongs.none { it.id == selectionAnchorSongId }
        ) {
            selectionAnchorSongId = filteredSongs.firstOrNull { it.id in selection }?.id
        }
    }

    LaunchedEffect(filteredSongs) {
        prefetchThumbnails(
            context,
            filteredSongs.asSequence().take(20).map { it.song.thumbnailUrl }.toList(),
        )
    }

    val state = rememberLazyListState()

    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val pullRefreshState = rememberPullToRefreshState()
    val canRefresh = playlistType == PlaylistType.LIKE || playlistType == PlaylistType.UPLOADED ||
        (playlistType == PlaylistType.STARRED && !isOffline)

    fun queuePlaylist(shuffle: Boolean) {
        if (playerConnection == null) return
        fun playSongs(playlistSongs: List<Song>) {
            if (playlistSongs.isEmpty()) return
            playerConnection.playQueue(
                ListQueue(
                    sourceRoute = AppRoutes.autoPlaylist(playlistId, offline = isOffline),
                    title = playlist,
                    items = (if (shuffle) playlistSongs.shuffled() else playlistSongs)
                        .map { it.toMediaItem() },
                )
            )
        }

        val currentSongs = songs
        if (currentSongs != null) {
            playSongs(currentSongs)
        } else if (!isPlaylistPlaybackPending) {
            isPlaylistPlaybackPending = true
            scope.launch {
                try {
                    playSongs(viewModel.likedSongs.first { it != null }.orEmpty())
                } finally {
                    isPlaylistPlaybackPending = false
                }
            }
        }
    }

    val onTopBarShuffleClick: () -> Unit = { queuePlaylist(shuffle = true) }
    val isThisPlaylistQueueLoaded = queueTitle == playlist
    val isThisPlaylistPlaying = isPlaying && isThisPlaylistQueueLoaded
    val onTopBarPlaylistPlayClick: () -> Unit = {
        if (isThisPlaylistQueueLoaded) {
            playerConnection?.togglePlayPause()
        } else {
            queuePlaylist(shuffle = false)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier =
                Modifier.fillMaxSize()
                    .then(
                        if (canRefresh) {
                            Modifier.pullToRefresh(
                                state = pullRefreshState,
                                isRefreshing = isRefreshing,
                                onRefresh = viewModel::refresh,
                            )
                        } else {
                            Modifier
                        }
                    )
        ) {

            val topBarNavigationIcon: @Composable () -> Unit = {
                IconButton(
                    onClick = {
                        when {
                            isSearching -> {
                                search.close()
                            }

                            inSelectMode -> {
                                onExitSelectionMode()
                            }

                            else -> {
                                navController.navigateUp()
                            }
                        }
                    },
                    onLongClick = {
                        if (!isSearching && !inSelectMode) {
                            navController.backToMain()
                        }
                    },
                ) {
                    Icon(
                        painter =
                            painterResource(
                                if (inSelectMode) R.drawable.close else R.drawable.arrow_back
                            ),
                        contentDescription = null,
                    )
                }
            }
            val topBarActions: @Composable RowScope.() -> Unit = {
                if (inSelectMode) {
                    SongMenuIconButton(
                        enabled = selection.isNotEmpty(),
                        onClick = {
                            menuState.show(anchored = true) {
                                SelectionSongMenu(
                                    songSelection = filteredSongs.filter { it.id in selection },
                                    onDismiss = menuState::dismiss,
                                    clearAction = onExitSelectionMode,
                                    isUploadedPlaylist = playlistType == PlaylistType.UPLOADED,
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
            val onDownloadPlaylist: () -> Unit = {
                when (downloadState) {
                    Download.STATE_COMPLETED -> showRemoveDownloadDialog = true
                    Download.STATE_DOWNLOADING, Download.STATE_QUEUED -> {
                        downloadUtil.cancelPendingDownloads(songs.orEmpty().map { it.song.id })
                    }
                    else -> {
                        songs?.forEach { song ->
                            val downloadRequest =
                                DownloadRequest.Builder(song.song.id, song.song.id.toUri())
                                    .setCustomCacheKey(song.song.id)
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
            val playlistSortOptions =
                listOf(
                    AutoPlaylistSongSortType.CREATE_DATE to stringResource(
                        if (playlistId == "liked" || playlistId == "starred") R.string.sort_by_like_date
                        else R.string.sort_by_create_date,
                    ),
                    AutoPlaylistSongSortType.NAME to stringResource(R.string.sort_by_name),
                    AutoPlaylistSongSortType.ARTIST to stringResource(R.string.sort_by_artist),
                    AutoPlaylistSongSortType.PLAY_TIME to stringResource(R.string.sort_by_play_time),
                )
            val playlistSortActions = playlistSortOptions.map { (type, label) ->
                StarSoundFolioMenuAction(
                    label = label,
                    selected = type == sortType,
                    onClick = {
                        onSortTypeChange(type)
                        if (type == AutoPlaylistSongSortType.CREATE_DATE && (playlistId == "liked" || playlistId == "starred")) {
                            onSortDescendingChange(true)
                        }
                    },
                )
            } + listOf(
                StarSoundFolioMenuAction(
                    label = stringResource(R.string.sort_ascending),
                    selected = !sortDescending,
                    onClick = { onSortDescendingChange(false) },
                ),
                StarSoundFolioMenuAction(
                    label = stringResource(R.string.sort_descending),
                    selected = sortDescending,
                    onClick = { onSortDescendingChange(true) },
                ),
            )
            val imageMenuActions = com.metrolist.music.ui.component.playlistImageHeaderActions(viewModel.playlist)
            val playlistMenuSections =
                if (isSearching || inSelectMode) emptyList()
                else {
                    listOfNotNull(
                        listOfNotNull(
                            createPlaylist,
                            if (isListenTogetherGuest) null
                            else StarSoundFolioMenuAction(
                                label = stringResource(R.string.add_to_queue),
                                icon = R.drawable.queue_music,
                                onClick = {
                                    playerConnection?.addToQueue(songs.orEmpty().map { it.toMediaItem() })
                                },
                            ),
                            if (songs.isNullOrEmpty()) null
                            else StarSoundFolioMenuAction(
                                label = stringResource(
                                    when (downloadState) {
                                        Download.STATE_COMPLETED -> R.string.remove_download
                                        Download.STATE_DOWNLOADING,
                                        Download.STATE_QUEUED -> R.string.folio_cancel_download
                                        else -> R.string.action_download
                                    },
                                ),
                                icon = if (downloadState == Download.STATE_COMPLETED) {
                                    R.drawable.track_downloaded
                                } else {
                                    R.drawable.track_download
                                },
                                onClick = onDownloadPlaylist,
                            ),
                            if (songs.isNullOrEmpty()) null
                            else StarSoundFolioMenuAction(
                                label = stringResource(R.string.export_playlist),
                                icon = R.drawable.share,
                                onClick = {
                                    menuState.show(anchored = true) {
                                        AutoPlaylistMenu(
                                            downloadState = downloadState,
                                            onQueue = {},
                                            onDownload = {},
                                            onDismiss = menuState::dismiss,
                                            songs = songs.orEmpty(),
                                            playlistName = playlist,
                                            exportOnly = true,
                                        )
                                    }
                                },
                            ),
                        ).takeIf { it.isNotEmpty() },
                        playlistSortActions.takeIf { it.isNotEmpty() },
                    )
                }
            val coverThumbnails = remember(playlistId, favoriteCoverThumbnails, songs) {
                if (playlistId == "liked" || playlistId == "starred") {
                    favoriteCoverThumbnails.orEmpty().distinct().take(4)
                } else {
                    songs.orEmpty().asSequence().mapNotNull { it.song.thumbnailUrl }.distinct().take(4).toList()
                }
            }
            PlaylistDetailLayout(
                playlistId = playlistId,
                thumbnails = coverThumbnails,
                search = search,
                title = playlist,
                state = state,
                navigationIcon = if (gestureNavigationEnabled() && !inSelectMode) null else topBarNavigationIcon,
                actions = {
                    topBarActions()
                },
                menuSections = if (isSearching || inSelectMode) playlistMenuSections else playlistMenuSections + listOf(imageMenuActions),
                topBarContent =
                    if (inSelectMode)
                        ({
                            Text(
                                when {
                                    inSelectMode ->
                                        pluralStringResource(
                                            R.plurals.n_song,
                                            selection.size,
                                            selection.size,
                                        )
                                    else -> ""
                                }
                            )
                        })
                    else null,
            ) {
                val playlistIsEmpty = songs?.isEmpty() == true && unmatchedSpotify.isEmpty()
                playlistPageSections(
                    capabilities = PlaylistPageCapabilities(
                        showHeader = !isSearching,
                        showPlaybackControls = isSearching || (songs != null && !playlistIsEmpty),
                    ),
                    header = {
                        AutoPlaylistHeader(
                            playlistId = playlistId,
                            isOffline = isOffline,
                            name = playlist,
                            songCount = playlistSongCount ?: songs?.size,
                            likeLength = likeLength,
                            artworkThumbnails = coverThumbnails,
                            ready = if (playlistId == "liked" || playlistId == "starred") favoriteCoverThumbnails != null else songs != null,
                        )
                    },
                    playbackControls = {
                        PlaylistControls(
                            search = search,
                            onShuffleClick = onTopBarShuffleClick,
                            onPlayClick = onTopBarPlaylistPlayClick,
                            isPlaying = isThisPlaylistPlaying,
                        )
                    },
                )

                if (favoritesSyncing && songs.isNullOrEmpty()) {
                    item(key = "favorites_sync_progress") {
                        LibrarySyncMessage(200.dp)
                    }
                } else if (songs == null) {
                    item(key = "loading_song_rows") {
                        Column {
                            repeat(6) {
                                TrackAssociationPlaceholder(
                                    showFavoriteStar = playlistId == "liked" || playlistId == "starred",
                                )
                            }
                        }
                    }
                } else if (playlistIsEmpty) {
                    item(key = "empty_placeholder") {
                        EmptyPlaceholder(
                            icon = R.drawable.music_note,
                            text = stringResource(R.string.playlist_is_empty),
                        )
                    }
                }

                if ((playlistId == "liked" || playlistId == "starred") && accountSyncStatus.writeFailed) {
                    item(key = "spotify_like_sync_status") {
                        Text(
                            stringResource(R.string.spotify_like_sync_error),
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                playlistSearchEmpty(search, rowKeys.isEmpty() && songs != null && !playlistIsEmpty)
                if (rowKeys.isNotEmpty()) {
                    itemsIndexed(
                        items = rowKeys,
                        key = { _, key -> key },
                        contentType = { _, key -> if (key in unmatchedByUri) "unmatched" else CONTENT_TYPE_SONG },
                    ) { rowIndex, key ->
                        val track = unmatchedByUri[key]
                        if (track != null) {
                            LaunchedEffect(track, online, accountSyncStatus.connected) {
                                if (online && accountSyncStatus.connected) {
                                    accountFavorites.resolveUnmatchedSpotifyTrack(track.uri)
                                }
                            }
                            TrackAssociationPlaceholder(
                                modifier = playlistRowMotion(),
                                showFavoriteStar = true,
                                title = track.title,
                                artist = track.artist,
                            )
                            return@itemsIndexed
                        }
                        val index = songIndexes[key] ?: rowIndex
                        val song = filteredSongs[index]
                        val onCheckedChange: (Boolean) -> Unit = {
                            if (it) {
                                selection.add(song.id)
                            } else {
                                selection.remove(song.id)
                            }
                        }

                        SongListItem(
                            song = song,
                            subtitleColor = Color.Unspecified,
                            isActive = song.song.id == mediaMetadata?.id,
                            isPlaying = isPlaying,
                            trailingContent = {
                                if (inSelectMode) {
                                    SelectionIndicator(
                                        selected = song.id in selection,
                                        onClick = { onCheckedChange(song.id !in selection) },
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
                                        TrackOverflowIcon(contentDescription = stringResource(R.string.menu))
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
                                            } else if (song.song.id == mediaMetadata?.id) {
                                                playerConnection?.togglePlayPause()
                                            } else {
                                                playerConnection?.playQueue(
                                                    ListQueue(
                                                        sourceRoute = AppRoutes.autoPlaylist(playlistId, offline = isOffline),
                                                        title = playlist,
                                                        items =
                                                            songs!!.map { it.toMediaItem() },
                                                        startIndex =
                                                            songs!!.indexOfFirst {
                                                                it.id == song.id
                                                            },
                                                    )
                                                )
                                            }
                                        },
                                        onLongClick = {
                                            if (inSelectMode) {
                                                val anchorIndex =
                                                    selectionAnchorSongId?.let { anchorSongId ->
                                                        filteredSongs.indexOfFirst {
                                                            it.id == anchorSongId
                                                        }
                                                    } ?: -1

                                                if (anchorIndex == -1) {
                                                    onCheckedChange(true)
                                                    selectionAnchorSongId = song.id
                                                } else {
                                                    val range =
                                                        if (anchorIndex <= index)
                                                            anchorIndex..index
                                                        else index..anchorIndex
                                                    for (rangeIndex in range) {
                                                        val rangeSongId =
                                                            filteredSongs[rangeIndex].id
                                                        if (rangeSongId !in selection) {
                                                            selection.add(rangeSongId)
                                                        }
                                                    }
                                                }
                                            } else {
                                                menuState.show(anchored = true) {
                                                    SongMenu(
                                                        originalSong = song,
                                                        navController = navController,
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            }
                                        },
                                    )
                                    .then(
                                        if (playlistId == "all_tracks" && !isSearching) Modifier else playlistRowMotion(),
                                    ),
                        )
                    }
                }
                if (playlistId == "uploaded") {
                    item(key = "playlist_source") {
                        LibraryFooterCount(text = stringResource(R.string.playlist_data_from_youtube_music))
                    }
                }
            }

            if (canRefresh && playlistType != PlaylistType.LIKE) {
                Indicator(
                    isRefreshing = isRefreshing,
                    state = pullRefreshState,
                    modifier =
                        Modifier.align(Alignment.TopCenter)
                            .padding(LocalPlayerAwareWindowInsets.current.asPaddingValues()),
                )
            }

            if (playlistType == PlaylistType.UPLOADED) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.isScrollingUp(),
                    enter = androidx.compose.animation.slideInVertically { it },
                    exit = androidx.compose.animation.slideOutVertically { it },
                    modifier =
                        Modifier.align(Alignment.BottomEnd)
                            .windowInsetsPadding(
                                LocalPlayerAwareWindowInsets.current.only(
                                    WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                                )
                            )
                            .padding(16.dp),
                ) {
                    FloatingActionButton(
                        onClick = {
                            filePickerLauncher.launch(
                                arrayOf(
                                    "audio/mpeg",
                                    "audio/mp4",
                                    "audio/x-m4a",
                                    "audio/flac",
                                    "audio/ogg",
                                    "audio/x-ms-wma",
                                )
                            )
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.upload),
                            contentDescription = stringResource(R.string.upload_songs),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoPlaylistHeader(
    playlistId: String,
    isOffline: Boolean,
    name: String,
    songCount: Int?,
    likeLength: Int?,
    artworkThumbnails: List<String>,
    ready: Boolean,
) {
    val artworkIcon = when (playlistId) {
        "liked", "starred" -> R.drawable.star
        "all_tracks" -> if (isOffline) R.drawable.track_downloaded else R.drawable.music_note
        "downloaded" -> R.drawable.track_downloaded
        "uploaded" -> R.drawable.upload
        "local_songs" -> R.drawable.library_music_outlined
        else -> null
    }
    PlaylistDetailHeader(
        personal = playlistId == "starred" || playlistId == "liked",
        playlistId = playlistId,
        title = name,
        count = songCount,
        totalDuration = likeLength,
        thumbnails = artworkThumbnails,
        artwork = if (artworkIcon != null) {
            { coverModifier ->
                GlassPlaylistCover(
                    thumbnails = artworkThumbnails,
                    icon = artworkIcon,
                    size = com.metrolist.music.ui.component.albumCoverSize(),
                    shape = CollectionArtworkShape,
                    modifier = coverModifier.playlistExpansionTarget(ready = ready),
                )
            }
        } else {
            null
        },
    )
}

enum class PlaylistType {
    LIKE,
    DOWNLOAD,
    UPLOADED,
    STARRED,
    OTHER,
}
