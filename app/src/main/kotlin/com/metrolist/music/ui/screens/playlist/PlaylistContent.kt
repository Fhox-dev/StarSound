package com.metrolist.music.ui.screens.playlist

import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import com.metrolist.music.LocalDatabase
import com.metrolist.music.LocalDownloadUtil
import com.metrolist.music.constants.HideExplicitKey
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.playback.ExoDownloadService
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import com.metrolist.music.ui.component.IrideCheckbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.metrolist.music.ui.component.formatTrackArtistCredits
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.R
import com.metrolist.music.db.entities.GeneratedPlaylist
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.component.IrideEntrance
import com.metrolist.music.utils.joinByBullet
import java.text.NumberFormat
import java.util.Locale
import com.metrolist.music.ui.component.StarSoundFolioMenuAction
import com.metrolist.music.ui.component.IrideLoadingIndicator
import com.metrolist.music.ui.component.IrideOutlineIconButton
import com.metrolist.music.ui.component.IridePressEffect
import com.metrolist.music.ui.component.LocalCollectionExpansionProgress
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.PlaylistPageCapabilities
import com.metrolist.music.ui.component.SongMenuIconButton
import com.metrolist.music.ui.component.TrackOverflowIcon
import com.metrolist.music.ui.component.YouTubeListItem
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.starSoundFolioCombinedClickable
import com.metrolist.music.ui.component.isExplicitSong
import com.metrolist.music.ui.component.playlistPageSections
import com.metrolist.music.ui.menu.YouTubeSongMenu
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.ui.utils.irideEnterScale
import com.metrolist.music.ui.utils.rememberEnterProgress

/** One presentation for online playlists and daily charts. The source owns its queue and actions. */
@Composable
internal fun PlaylistContentLayout(
    title: String,
    playlistId: String?,
    artworkUrl: String?,
    thumbnails: List<String> = emptyList(),
    navController: NavController,
    search: PlaylistSearch,
    state: LazyListState = rememberLazyListState(),
    onExitSelection: (() -> Unit)? = null,
    menuSections: List<List<StarSoundFolioMenuAction>> = emptyList(),
    actions: @Composable RowScope.() -> Unit,
    topBarContent: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val expansion = LocalCollectionExpansionProgress.current
    val progress = rememberEnterProgress(
        play = true,
        durationMillis = IrideMotion.Short,
        easing = IrideEntrance.easing,
    )
    val selecting = onExitSelection != null
    if (search.active) {
        BackHandler(onBack = search.close)
    } else if (onExitSelection != null) {
        BackHandler(onBack = onExitSelection)
    }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (expansion != null) 1f else progress }) {
        PlaylistDetailLayout(
            title = title,
            playlistId = playlistId,
            search = search,
            artworkUrl = artworkUrl,
            thumbnails = thumbnails,
            state = state,
            navigationIcon = if (gestureNavigationEnabled() && !selecting) null else ({
                IconButton(
                    onClick = {
                        when {
                            search.active -> search.close()
                            onExitSelection != null -> onExitSelection()
                            else -> navController.navigateUp()
                        }
                    },
                    onLongClick = { if (!search.active && !selecting) navController.backToMain() },
                ) {
                    Icon(
                        painterResource(if (selecting) R.drawable.close else R.drawable.arrow_back),
                        contentDescription = stringResource(R.string.back),
                    )
                }
            }),
            menuSections = if (search.active) emptyList() else menuSections,
            actions = { if (!search.active || selecting) actions() },
            topBarContent = topBarContent,
            content = content,
        )
    }
}

internal class GeneratedPlaylistActions(
    val menuSections: List<List<StarSoundFolioMenuAction>>,
    val bookmark: @Composable () -> Unit,
)

@Composable
internal fun rememberLivePlaylistActions(
    navController: NavController,
    id: String,
    title: String,
    songs: List<MediaMetadata>,
    thumbnailUrl: String? = null,
): GeneratedPlaylistActions {
    val database = LocalDatabase.current
    val saved by remember(database, id) { database.playlist(id) }.collectAsStateWithLifecycle(initialValue = null)
    val bookmarked = saved?.playlist?.bookmarkedAt != null
    var saving by remember(id) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(id, title, thumbnailUrl, songs, bookmarked) {
        if (bookmarked && songs.isNotEmpty()) {
            database.saveLivePlaylist(id, title, songs, thumbnailUrl, toggle = false)
        }
    }
    return generatedPlaylistActions(
        navController, songs, bookmarked, saving,
        onToggleBookmark = {
            if (!saving) {
                saving = true
                val write = database.query { saveLivePlaylist(id, title, songs, thumbnailUrl, toggle = true) }
                scope.launch {
                    write.join()
                    saving = false
                }
            }
        },
    )
}

@Composable
internal fun generatedPlaylistActions(
    navController: NavController,
    songs: List<MediaMetadata>,
    bookmarked: Boolean,
    saving: Boolean,
    onToggleBookmark: () -> Unit,
    allResolved: Boolean = true,
    resolveSongs: suspend () -> List<MediaMetadata> = { songs },
): GeneratedPlaylistActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val downloadUtil = LocalDownloadUtil.current
    val downloads by downloadUtil.downloads.collectAsStateWithLifecycle()
    val hideExplicit by rememberPreference(HideExplicitKey, false)
    var preparation by remember { mutableStateOf<Job?>(null) }
    val eligible = songs.filterNot { hideExplicit && it.explicit }
    val complete = allResolved && eligible.isNotEmpty() && eligible.all { downloads[it.id]?.state == Download.STATE_COMPLETED }
    val downloading = preparation != null || eligible.any {
        downloads[it.id]?.state == Download.STATE_DOWNLOADING || downloads[it.id]?.state == Download.STATE_QUEUED
    }
    val download = StarSoundFolioMenuAction(
        label = stringResource(when {
            downloading -> R.string.folio_cancel_download
            complete -> R.string.remove_download
            else -> R.string.action_download
        }),
        icon = if (complete) R.drawable.track_downloaded else R.drawable.track_download,
        onClick = {
            when {
                downloading -> {
                    preparation?.cancel()
                    downloadUtil.cancelPendingDownloads(eligible.map { it.id })
                }
                complete -> {
                    eligible.forEach { song ->
                        DownloadService.sendRemoveDownload(context, ExoDownloadService::class.java, song.id, false)
                    }
                }
                else -> scope.launch(start = CoroutineStart.LAZY) {
                    try {
                        resolveSongs().filterNot {
                            hideExplicit && it.explicit || downloadUtil.downloads.value[it.id]?.state == Download.STATE_COMPLETED
                        }.forEach { song ->
                            val request = DownloadRequest.Builder(song.id, song.id.toUri()).setCustomCacheKey(song.id)
                                .setData(song.title.toByteArray()).build()
                            DownloadService.sendAddDownload(context, ExoDownloadService::class.java, request, false)
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        timber.log.Timber.w(error, "Could not prepare playlist download")
                    } finally {
                        preparation = null
                    }
                }.let { job ->
                    preparation = job
                    job.start()
                }
            }
        },
    )
    val menu = listOfNotNull(rememberCreatePlaylistAction(navController), download.takeIf { eligible.isNotEmpty() || !allResolved })
    return GeneratedPlaylistActions(listOf(menu)) {
        PlaylistBookmarkButton(bookmarked, onToggleBookmark, enabled = !saving)
    }
}

@Composable
internal fun PlaylistBookmarkButton(
    bookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    enabled: Boolean,
) {
    IrideOutlineIconButton(
        onClick = onToggleBookmark,
        icon = if (bookmarked) R.drawable.favorite else R.drawable.favorite_border,
        contentDescription = stringResource(if (bookmarked) R.string.iride_remove_star else R.string.iride_star),
        enabled = enabled,
        size = 40.dp,
        iconSize = 20.dp,
        pressEffect = IridePressEffect.Punch,
        modifier = Modifier.irideEnterScale(rememberEnterProgress(play = true, durationMillis = IrideMotion.Short)),
    )
}

internal class PlaylistSearch(
    val active: Boolean,
    val query: TextFieldValue,
    val update: (TextFieldValue) -> Unit,
    val open: () -> Unit,
    val close: () -> Unit,
)

@Composable
internal fun rememberPlaylistSearch(): PlaylistSearch {
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    return rememberPlaylistSearch(query) { query = it }
}

@Composable
internal fun rememberPlaylistSearch(query: TextFieldValue, update: (TextFieldValue) -> Unit): PlaylistSearch {
    var active by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    return PlaylistSearch(active, query, update, { active = true }) {
        active = false
        update(TextFieldValue())
        focusManager.clearFocus()
        keyboard?.hide()
    }
}

internal fun LazyListScope.playlistPlaceholder(
    isLoading: Boolean,
    error: String?,
    isEmpty: Boolean = true,
    onRetry: () -> Unit,
) {
    if (isLoading) {
        item(key = "loading_placeholder") {
            Box(
                modifier = Modifier.fillParentMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                IrideLoadingIndicator()
            }
        }
    } else if (error != null) {
        item(key = "error_placeholder") {
            Column(
                modifier = Modifier.fillParentMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(
                    onClick = onRetry
                ) {
                    Text(stringResource(R.string.retry))
                }
            }
        }
    } else if (isEmpty) {
        item(key = "empty_placeholder") {
            Box(
                modifier = Modifier.fillParentMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.playlist_is_empty),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

internal fun LazyListScope.playlistContent(
    title: String,
    playlistId: String,
    thumbnailUrl: String?,
    thumbnails: List<String>,
    count: Int,
    totalDuration: Int,
    search: PlaylistSearch,
    onShuffleClick: () -> Unit,
    onPlayClick: () -> Unit,
    isPlaying: Boolean,
    isPodcastPlaylist: Boolean = false,
    author: String? = null,
    authorId: String? = null,
    generated: GeneratedPlaylist? = null,
    onRefresh: (() -> Unit)? = null,
    notice: (@Composable () -> Unit)? = null,
    artwork: (@Composable (Modifier) -> Unit)? = null,
) {
    playlistPageSections(
        capabilities = PlaylistPageCapabilities(
            showHeader = !search.active,
            showPlaybackControls = count > 0 || search.active,
        ),
        header = {
            PlaylistDetailHeader(
                title = title,
                playlistId = playlistId,
                thumbnails = thumbnails,
                count = count,
                totalDuration = totalDuration,
                thumbnailUrl = thumbnailUrl,
                author = author,
                authorId = authorId,
                isPodcast = isPodcastPlaylist,
                generated = generated, onRefresh = onRefresh, artwork = artwork,
            )
        },
        playbackControls = {
            PlaylistControls(search, onShuffleClick, onPlayClick, isPlaying)
            if (!search.active) notice?.invoke()
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LazyItemScope.PlaylistTrack(
    song: SongItem,
    navController: NavController,
    isActive: Boolean,
    isPlaying: Boolean,
    isSelected: Boolean = false,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    onSelectRange: (() -> Unit)? = null,
    enabled: Boolean = true,
    animateRow: Boolean = true,
    viewCount: Long? = null,
    onPlay: () -> Unit,
) {
    val menuState = LocalMenuState.current
    val showMenu: () -> Unit = {
        menuState.show(anchored = true) {
            YouTubeSongMenu(song = song, navController = navController, onDismiss = menuState::dismiss)
        }
    }
    YouTubeListItem(
        item = song,
        isActive = isActive,
        isPlaying = isPlaying,
        isSelected = isSelected,
        isSwipeable = enabled,
        subtitleOverride = viewCount?.let { views ->
            joinByBullet(
                formatTrackArtistCredits(song.artists.map { it.name }, song.title),
                formatExactViewCount(views),
            )
        },
        modifier = Modifier.starSoundFolioCombinedClickable(
            explicitTrack = onCheckedChange == null && song.isExplicitSong(),
            enabled = enabled,
            onClick = { if (onCheckedChange != null) onCheckedChange(!isSelected) else onPlay() },
            onLongClick = onSelectRange ?: showMenu,
        ).then(if (animateRow) playlistRowMotion() else Modifier),
        trailingContent = {
            if (onCheckedChange != null) {
                IrideCheckbox(checked = isSelected, onCheckedChange = onCheckedChange)
            } else {
                SongMenuIconButton(onClick = showMenu) { TrackOverflowIcon() }
            }
        },
    )
}

private fun formatExactViewCount(count: Long): String =
    NumberFormat.getIntegerInstance(Locale.getDefault()).format(count)
