/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.playlist

import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.navigation.AppRoutes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import com.metrolist.music.ui.component.starSoundFolioCombinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import com.metrolist.music.ui.component.IrideCheckbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachReversed
import androidx.compose.ui.util.fastSumBy
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.constants.LibraryViewType
import com.metrolist.music.constants.MyTopFilter
import com.metrolist.music.db.entities.GeneratedPlaylist
import com.metrolist.music.extensions.toMediaItem
import com.metrolist.music.playback.queues.ListQueue
import com.metrolist.music.ui.component.EmptyPlaceholder
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.component.PlaylistPageCapabilities
import com.metrolist.music.ui.component.playlistPageSections
import com.metrolist.music.ui.component.LibrarySortRow
import com.metrolist.music.ui.component.SongMenuIconButton
import com.metrolist.music.ui.component.TrackOverflowIcon
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.SongListItem
import com.metrolist.music.ui.menu.SelectionSongMenu
import com.metrolist.music.ui.menu.SongMenu
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.viewmodels.TopPlaylistViewModel

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TopPlaylistScreen(
    navController: NavController,
    viewModel: TopPlaylistViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val maxSize = viewModel.top
    val maxSizeCount = maxSize.toIntOrNull() ?: 50

    val songs by viewModel.topSongs.collectAsState(null)

    val likeLength =
        remember(songs) {
            songs?.fastSumBy { it.song.duration } ?: 0
        }

    val search = rememberPlaylistSearch()
    val isSearching = search.active
    val query = search.query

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

    val filteredSongs =
        remember(songs, query.text) {
            if (query.text.isEmpty()) songs ?: emptyList()
            else
                songs?.filter { song ->
                    song.title.contains(query.text, true) ||
                        song.artists.any { it.name.contains(query.text, true) }
                } ?: emptyList()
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

    if (isSearching) {
        BackHandler {
            search.close()
        }
    } else if (inSelectMode) {
        BackHandler(onBack = onExitSelectionMode)
    }

    val sortType by viewModel.topPeriod.collectAsState()
    val name = stringResource(R.string.top_playlist_with_count, maxSizeCount)
    val queueTitle by playerConnection.queueTitle.collectAsState()
    val topPlaylistItems = remember(songs) { songs.orEmpty().map { it.toMediaItem() } }

    val playlistId = AppRoutes.topPlaylist(maxSize)
    val actions = rememberLivePlaylistActions(
        navController, playlistId, name, remember(songs) { songs.orEmpty().map { it.toMediaMetadata() } },
    )
    val state = rememberLazyListState()

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            val coverThumbnails = remember(songs) {
                songs.orEmpty().asSequence().mapNotNull { it.thumbnailUrl }.take(4).toList()
            }
            PlaylistDetailLayout(
                playlistId = playlistId,
                thumbnails = coverThumbnails,
                search = search,
                title = name,
                state = state,
                navigationIcon = if (gestureNavigationEnabled() && !inSelectMode) null else ({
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
                }),
                menuSections = if (inSelectMode || isSearching) emptyList() else actions.menuSections,
                actions = {
                    if (inSelectMode) {
                        IrideCheckbox(
                            checked =
                                selection.size == filteredSongs.size && selection.isNotEmpty(),
                            onCheckedChange = {
                                if (selection.size == filteredSongs.size) {
                                    selection.clear()
                                } else {
                                    selection.clear()
                                    selection.addAll(filteredSongs.map { it.id })
                                }
                            },
                        )
                        SongMenuIconButton(
                            enabled = selection.isNotEmpty(),
                            onClick = {
                                menuState.show(anchored = true) {
                                    SelectionSongMenu(
                                        songSelection = filteredSongs.filter { it.id in selection },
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
                        actions.bookmark()
                    }
                },
                topBarContent =
                    if (inSelectMode)
                        ({
                            when {
                                inSelectMode -> {
                                    Text(
                                        text =
                                            pluralStringResource(
                                                R.plurals.n_song,
                                                selection.size,
                                                selection.size,
                                            )
                                    )
                                }
                            }
                        })
                    else null,
            ) {
                if (songs != null) {
                    if (songs!!.isEmpty()) {
                        item(key = "empty_playlist_title") {
                            PlaylistDetailHeader(name, playlistId, emptyList(), 0, 0, generated = GeneratedPlaylist.MY_TOP)
                        }
                        item(key = "empty_placeholder") {
                            EmptyPlaceholder(
                                icon = R.drawable.music_note,
                                text = stringResource(R.string.playlist_is_empty),
                            )
                        }
                    } else {
                        playlistPageSections(
                            capabilities = PlaylistPageCapabilities(
                                showHeader = !isSearching,
                                showPlaybackControls = true,
                                showSecondaryControls = !isSearching,
                            ),
                            header = {
                                PlaylistDetailHeader(
                                    name, playlistId, coverThumbnails, songs!!.size, likeLength,
                                    generated = GeneratedPlaylist.MY_TOP,
                                )
                            },
                            playbackControls = {
                                PlaylistControls(
                                    search = search,
                                    onShuffleClick = {
                                        playerConnection.playQueue(
                                            ListQueue(
                                                sourceRoute = AppRoutes.topPlaylist(maxSize.toString()),
                                                title = name,
                                                items = topPlaylistItems.shuffled(),
                                            )
                                        )
                                    },
                                    onPlayClick = {
                                        if (queueTitle == name) {
                                            playerConnection.togglePlayPause()
                                        } else {
                                            playerConnection.playQueue(
                                                ListQueue(
                                                    sourceRoute = AppRoutes.topPlaylist(maxSize.toString()),
                                                    title = name,
                                                    items = topPlaylistItems,
                                                )
                                            )
                                        }
                                    },
                                    isPlaying = isPlaying && queueTitle == name,
                                )
                            },
                            secondaryControls = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 8.dp),
                                ) {
                                    LibrarySortRow(
                                        sortOptions =
                                            listOf(
                                                MyTopFilter.ALL_TIME to
                                                    stringResource(R.string.all_time),
                                                MyTopFilter.DAY to
                                                    stringResource(R.string.past_24_hours),
                                                MyTopFilter.WEEK to stringResource(R.string.past_week),
                                                MyTopFilter.MONTH to
                                                    stringResource(R.string.past_month),
                                                MyTopFilter.YEAR to stringResource(R.string.past_year),
                                            ),
                                        currentSort = sortType,
                                        onSortChange = { viewModel.topPeriod.value = it },
                                        sortDescending = false,
                                        onSortDescendingChange = {},
                                        showDescending = false,
                                        availableViewTypes =
                                            listOf(LibraryViewType.GRID, LibraryViewType.GRID_WIDE),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            },
                            secondaryControlsKey = "songs_header",
                        )
                    }

                    playlistSearchEmpty(search, filteredSongs.isEmpty() && !songs.isNullOrEmpty())
                    if (filteredSongs.isNotEmpty()) {
                        itemsIndexed(
                            items = filteredSongs,
                            key = { _, song -> song.id },
                        ) { index, song ->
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
                                isActive = song.id == mediaMetadata?.id,
                                isPlaying = isPlaying,
                                trailingContent = {
                                    if (inSelectMode) {
                                        IrideCheckbox(
                                            checked = song.id in selection,
                                            onCheckedChange = onCheckedChange,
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
                                                } else if (song.song.id == mediaMetadata?.id) {
                                                    playerConnection.togglePlayPause()
                                                } else {
                                                    playerConnection.playQueue(
                                                        ListQueue(
                                                            sourceRoute = AppRoutes.topPlaylist(maxSize.toString()),
                                                            title = name,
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
                                        .then(playlistRowMotion()),
                            )
                        }
                    }
                }
            }
        }
    }
}
