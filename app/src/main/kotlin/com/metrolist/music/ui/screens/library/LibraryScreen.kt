/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.library


import com.metrolist.music.ui.component.LibrarySyncMessage
import com.metrolist.music.ui.component.IrideFolioPrimaryButton
import com.metrolist.music.ui.component.IrideFolioSecondaryButton

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.metrolist.music.ui.component.irideFolioCombinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.offline.Download
import androidx.navigation.NavController
import androidx.navigation.NavBackStackEntry
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import coil3.compose.AsyncImage
import com.metrolist.innertube.utils.completed
import com.metrolist.innertube.utils.parseCookieString
import com.metrolist.innertube.YouTube
import com.metrolist.music.constants.AlbumSortType
import com.metrolist.music.constants.AlbumSortTypeKey
import com.metrolist.music.constants.AlbumViewTypeKey
import com.metrolist.music.constants.ArtistSongSortType
import com.metrolist.music.constants.ArtistSortType
import com.metrolist.music.constants.ArtistSortTypeKey
import com.metrolist.music.constants.ArtistViewTypeKey
import com.metrolist.music.constants.CONTENT_TYPE_ALBUM
import com.metrolist.music.constants.CONTENT_TYPE_ARTIST
import com.metrolist.music.constants.CONTENT_TYPE_HEADER
import com.metrolist.music.constants.CONTENT_TYPE_PLAYLIST
import com.metrolist.music.constants.CONTENT_TYPE_SONG
import com.metrolist.music.constants.GridItemSize
import com.metrolist.music.constants.GridItemsSizeKey
import com.metrolist.music.constants.GridThumbnailHeight
import com.metrolist.music.constants.HideExplicitKey
import com.metrolist.music.constants.FavoriteSourcePriority
import com.metrolist.music.constants.FavoriteSourcePriorityKey
import com.metrolist.music.constants.OfflineModeKey
import com.metrolist.music.constants.InnerTubeCookieKey
import com.metrolist.music.constants.LibraryViewType
import com.metrolist.music.constants.AlbumSortDescendingKey
import com.metrolist.music.constants.ArtistSortDescendingKey
import com.metrolist.music.constants.PlaylistSortDescendingKey
import com.metrolist.music.constants.MixSortDescendingKey
import com.metrolist.music.utils.spotify.account.libraryOrderDate
import com.metrolist.music.constants.MixSortType
import com.metrolist.music.constants.MixSortTypeKey
import com.metrolist.music.constants.MixViewTypeKey
import com.metrolist.music.constants.PlaylistSortType
import com.metrolist.music.constants.PlaylistSortTypeKey
import com.metrolist.music.constants.PlaylistViewTypeKey
import com.metrolist.music.constants.PureBlackKey
import com.metrolist.music.constants.ShowUploadedPlaylistKey
import com.metrolist.music.constants.SongSortType
import com.metrolist.music.constants.SongSortTypeKey
import com.metrolist.music.constants.StatPeriod
import com.metrolist.music.constants.YtmSyncKey
import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.currentLocalDateTime
import com.metrolist.music.db.toJavaLocalDateTime
import com.metrolist.music.db.toKotlinxLocalDateTime
import com.metrolist.music.db.entities.isSingleRelease
import com.metrolist.music.db.entities.Artist
import com.metrolist.music.db.entities.Playlist
import com.metrolist.music.db.entities.PlaylistEntity
import com.metrolist.music.db.entities.Song
import com.metrolist.music.extensions.matchesNormalizedQuery
import com.metrolist.music.extensions.normalizeForSearch
import com.metrolist.music.extensions.reversed
import com.metrolist.music.extensions.toMediaItem
import com.metrolist.music.LocalSyncUtils
import com.metrolist.music.LocalDatabase
import com.metrolist.music.LocalDownloadUtil
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.playback.queues.buildRotationQueue
import com.metrolist.music.playback.queues.ListQueue
import com.metrolist.music.playback.queues.weightedRandomOrNull
import com.metrolist.music.R
import com.metrolist.music.ui.component.AlbumGridItem
import com.metrolist.music.ui.component.ArtistGridItem
import com.metrolist.music.ui.component.ChipsRow
import com.metrolist.music.ui.component.CreatePlaylistDialog
import com.metrolist.music.ui.component.DefaultDialog
import com.metrolist.music.ui.component.EmptyPlaceholder
import com.metrolist.music.ui.component.HideOnScrollFAB
import com.metrolist.music.ui.component.IrideAdaptiveTopBar
import com.metrolist.music.ui.component.IrideCategoryArrow
import com.metrolist.music.ui.component.IridePageLayout
import com.metrolist.music.ui.component.IrideGeneratedPlaylistHeader
import com.metrolist.music.ui.component.IrideFolioSection
import com.metrolist.music.ui.component.LocalIridePageTitleVisible
import com.metrolist.music.ui.component.IridePageLayoutDefaults
import com.metrolist.music.ui.component.IrideSearchBox
import com.metrolist.music.ui.component.LibraryAlbumGridItem
import com.metrolist.music.ui.component.LibraryAlbumListItem
import com.metrolist.music.ui.component.LibraryArtistGridItem
import com.metrolist.music.ui.component.LibraryArtistListItem
import com.metrolist.music.ui.component.LibraryContinueListeningAlbumItem
import com.metrolist.music.ui.component.LibraryFooterCount
import com.metrolist.music.ui.component.LibraryEmptyState
import com.metrolist.music.ui.component.LibraryGridPage
import com.metrolist.music.ui.component.LibraryGridLoadingItem
import com.metrolist.music.ui.component.LibraryListPage
import com.metrolist.music.ui.component.LibraryPageMenuAction
import com.metrolist.music.ui.component.LibraryPlaybackActions
import com.metrolist.music.ui.component.LibraryPlaylistGridItem
import com.metrolist.music.ui.component.LibraryPlaylistListItem
import com.metrolist.music.ui.component.LibraryRowLoadingItem
import com.metrolist.music.ui.component.LibrarySearchEmptyPlaceholder
import com.metrolist.music.ui.component.LibrarySectionLabel
import com.metrolist.music.ui.component.librarySortMenuActions
import com.metrolist.music.ui.component.LibrarySuggestedFollowArtistItem
import com.metrolist.music.ui.component.LibrarySuggestedFollowArtistListItem
import com.metrolist.music.ui.component.LocalItemHorizontalPadding
import com.metrolist.music.ui.component.LocalLibraryTextColor
import com.metrolist.music.ui.component.SongMenuIconButton
import com.metrolist.music.ui.component.TrackOverflowIcon
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.PlaylistGridItem
import com.metrolist.music.ui.component.PlaylistListItem
import com.metrolist.music.ui.component.rubberBandOverscroll
import com.metrolist.music.ui.component.SongGridItem
import com.metrolist.music.ui.component.SongListItem
import com.metrolist.music.ui.menu.AlbumMenu
import com.metrolist.music.ui.menu.ArtistMenu
import com.metrolist.music.ui.menu.PlaylistMenu
import com.metrolist.music.ui.menu.SelectionSongMenu
import com.metrolist.music.ui.menu.SongMenu
import com.metrolist.music.ui.screens.Screens
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.fillSubtle
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.ui.theme.strokeHairline
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.ui.theme.textTertiary
import com.metrolist.music.ui.utils.irideEnter
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.IrideTabEntrance
import com.metrolist.music.ui.utils.rememberDiscreteProgress
import com.metrolist.music.ui.utils.rememberEnterProgress
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.ui.utils.rememberSectionEnter
import com.metrolist.music.ui.utils.revealMask
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.CachePlaylistViewModel
import com.metrolist.music.viewmodels.LibraryAlbumsViewModel
import com.metrolist.music.viewmodels.LibraryArtistsViewModel
import com.metrolist.music.viewmodels.LibraryMixViewModel
import com.metrolist.music.viewmodels.LibraryPlaylistsViewModel
import com.metrolist.music.viewmodels.LibrarySongsViewModel
import java.text.Collator
import java.time.LocalDateTime
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class LibraryCategory(@StringRes val titleRes: Int) {
    HOME(R.string.filter_library),
    ALBUMS(R.string.albums),
    PLAYLISTS(R.string.playlists),
    ARTISTS(R.string.artists),
    SONGS(R.string.all_tracks),
    LOCAL_SONGS(R.string.local_songs),
    CACHE(R.string.offline_ready_songs),
}

@Composable
private fun librarySyncing(): Boolean {
    val sync = LocalSyncUtils.current
    val youtube by sync.syncState.collectAsState()
    val spotify by sync.accountFavorites.status.collectAsState()
    return youtube.librarySyncing || spotify.syncing
}

@Composable
private fun LibrarySyncInProgress() {
    LibrarySyncMessage(320.dp)
}

@Composable
private fun LibrarySearchAndActions(
    query: TextFieldValue,
    onQueryChange: (TextFieldValue) -> Unit,
    placeholderRes: Int,
    focusRequester: FocusRequester,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    bottomContentSpacing: androidx.compose.ui.unit.Dp = 0.dp,
    showActions: Boolean = true,
    actions: (@Composable () -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IrideSearchBox(
            query = query,
            onQueryChange = onQueryChange,
            placeholderText = stringResource(placeholderRes),
            focusRequester = focusRequester,
            onFocusChanged = {},
            onSearch = onSearch,
            onClear = onClear,
        )
        if (showActions) actions?.invoke()
        Spacer(Modifier.height(bottomContentSpacing))
    }
}

@Composable
fun LibraryScreen(
    navController: NavController,
    initialCategory: LibraryCategory = LibraryCategory.HOME,
    initialOffline: Boolean = false,
    initialCache: Boolean = false,
    libraryFilter: MutableState<Boolean>? = null,
) {
    val category = if (initialCache) LibraryCategory.CACHE else initialCategory
    val isOffline = initialOffline || initialCache
    val backStackEntry = LocalViewModelStoreOwner.current as? NavBackStackEntry
    val resetLibrary = backStackEntry?.savedStateHandle
        ?.getStateFlow("resetLibrary", false)?.collectAsState()
    LaunchedEffect(resetLibrary?.value) {
        if (resetLibrary?.value == true) {
            backStackEntry.savedStateHandle.set("scrollLibraryRootToTop", true)
            backStackEntry.savedStateHandle.set("resetLibrary", false)
        }
    }

    val onSelectCategory: (LibraryCategory, Boolean) -> Unit = { selected, offline ->
        val route = when (selected) {
            LibraryCategory.HOME -> Screens.Library.route
            LibraryCategory.ALBUMS -> if (offline) "library_albums_offline" else "library_albums"
            LibraryCategory.PLAYLISTS -> if (offline) "library_playlists_offline" else "library_playlists"
            LibraryCategory.ARTISTS -> if (offline) "library_artists_offline" else "library_artists"
            LibraryCategory.SONGS -> "auto_playlist/all_tracks?offline=$offline"
            LibraryCategory.LOCAL_SONGS -> "auto_playlist/local_songs"
            LibraryCategory.CACHE -> "cache_playlist/cached"
        }
        // Real destinations share the album's NavHost transition and predictive back gesture.
        navController.navigate(route) { launchSingleTop = true }
    }

    val swipeToCloseModifier = if (category == LibraryCategory.HOME) {
        Modifier
    } else {
        Modifier.pointerInput(category) {
            var horizontalDrag = 0f
            detectHorizontalDragGestures(
                onHorizontalDrag = { change, dragAmount ->
                    horizontalDrag += dragAmount
                    change.consume()
                },
                onDragEnd = {
                    if (kotlin.math.abs(horizontalDrag) >= 96.dp.toPx()) {
                        navController.popBackStack()
                    }
                    horizontalDrag = 0f
                },
                onDragCancel = { horizontalDrag = 0f },
            )
        }
    }

    Box(Modifier.fillMaxSize().then(swipeToCloseModifier)) {
        when (category) {
            LibraryCategory.HOME -> LibraryMixScreen(
                navController = navController,
                libraryFilter = libraryFilter ?: rememberSaveable { mutableStateOf(!isOffline) },
                onSelectCategory = onSelectCategory,
            )
            LibraryCategory.ALBUMS -> LibraryAlbumsScreen(
                navController = navController,
                isOffline = isOffline,
                onSelectCategory = onSelectCategory,
            )
            LibraryCategory.PLAYLISTS -> LibraryPlaylistsScreen(
                navController = navController,
                isOffline = isOffline,
                onSelectCategory = onSelectCategory,
            )
            LibraryCategory.ARTISTS -> LibraryArtistsScreen(
                navController = navController,
                isOffline = isOffline,
                onSelectCategory = onSelectCategory,
            )
            LibraryCategory.SONGS -> LibrarySongsScreen(
                navController = navController,
                isOffline = isOffline,
                onSelectCategory = onSelectCategory,
            )
            LibraryCategory.LOCAL_SONGS -> LibrarySongsScreen(
                navController = navController,
                isLocal = true,
                onSelectCategory = onSelectCategory,
            )
            LibraryCategory.CACHE -> LibrarySongsScreen(
                navController = navController,
                isOffline = isOffline,
                isCache = true,
                onSelectCategory = onSelectCategory,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LibraryAlbumsScreen(
    navController: NavController,
    isOffline: Boolean = false,
    onSelectCategory: ((LibraryCategory, Boolean) -> Unit)? = null,
    onReturnToLibrary: (() -> Unit)? = null,
    viewModel: LibraryAlbumsViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    val playerConnection = LocalPlayerConnection.current
    val database = LocalDatabase.current
    val isPlaying = playerConnection?.isEffectivelyPlaying?.collectAsState()?.value == true
    val mediaMetadata = playerConnection?.mediaMetadata?.collectAsState()?.value

    val (sortType, onSortTypeChange) =
        rememberEnumPreference(AlbumSortTypeKey, AlbumSortType.CREATE_DATE)
    val (favoriteSourcePriority) = rememberEnumPreference(
        FavoriteSourcePriorityKey,
        FavoriteSourcePriority.AUTOMATIC,
    )

    val (ytmSync) = rememberPreference(YtmSyncKey, true)
    val hideExplicit by rememberPreference(key = HideExplicitKey, defaultValue = false)
    val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
    val betterLibraryBeta by rememberPreference(com.metrolist.music.constants.BetterLibraryBetaKey, defaultValue = false)

    LaunchedEffect(Unit) {
        if (ytmSync) {
            withContext(Dispatchers.IO) { viewModel.sync() }
        }
    }

    val albumResults by (if (isOffline) viewModel.downloadedAlbums else viewModel.allAlbums).collectAsState()
    val albums = remember(albumResults, isOffline) {
        if (isOffline) albumResults.filterNot { it.album.isSingleRelease() } else albumResults
    }
    val albumsLoaded by (if (isOffline) viewModel.downloadedAlbumsLoaded else viewModel.allAlbumsLoaded)
        .collectAsState()
    val recentAlbums by viewModel.continueListeningAlbums.collectAsState()
    val offlineMode by rememberPreference(OfflineModeKey, false)
    val continueListeningAlbums = remember(offlineMode, recentAlbums, albums) {
        if (offlineMode) {
            val downloadedIds = albums.map { it.id }.toSet()
            recentAlbums.filter { it.id in downloadedIds }
        } else {
            recentAlbums
        }
    }
    val continueListeningHidden by viewModel.isContinueListeningHidden.collectAsState()
    val continueListeningAvailable = rememberUpdatedState(continueListeningAlbums.isNotEmpty())
    val continueListeningAlbumSelected = remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        var visitActive = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    visitActive = true
                    continueListeningAlbumSelected.value = false
                }
                Lifecycle.Event.ON_PAUSE -> if (visitActive) {
                    visitActive = false
                    if (continueListeningAvailable.value) {
                        viewModel.recordContinueListeningVisit(continueListeningAlbumSelected.value)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (visitActive && continueListeningAvailable.value) {
                viewModel.recordContinueListeningVisit(continueListeningAlbumSelected.value)
            }
        }
    }

    LaunchedEffect(mediaMetadata?.album?.id, continueListeningAlbums) {
        val activeAlbumId = mediaMetadata?.album?.id
        if (activeAlbumId != null && continueListeningAlbums.any { it.id == activeAlbumId }) {
            viewModel.hideContinueListening()
        }
    }
    val searchQuery by viewModel.searchQuery.collectAsState()
    val importing = !isOffline && librarySyncing()
    val spotifyFirst = favoriteSourcePriority != FavoriteSourcePriority.YOUTUBE_MUSIC
    val descending by rememberPreference(AlbumSortDescendingKey, true)
    var searchFieldValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(searchQuery))
    }
    LaunchedEffect(searchQuery) {
        if (searchFieldValue.text != searchQuery) {
            searchFieldValue = TextFieldValue(searchQuery, TextRange(searchQuery.length))
        }
    }
    val searchFocusRequester = remember { FocusRequester() }
    val normalizedQuery = remember(searchQuery) { searchQuery.normalizeForSearch() }

    val filteredAlbums = remember(albums, hideExplicit, normalizedQuery, sortType, spotifyFirst, descending) {
        val visible = if (hideExplicit) albums.filter { !it.album.explicit } else albums
        val matching = visible.filter { album ->
            val artistNames = album.artists.map { it.name }.toTypedArray()
            matchesNormalizedQuery(normalizedQuery, album.album.title, *artistNames)
        }.distinctBy { it.id }
        if (sortType != AlbumSortType.CREATE_DATE) matching else {
            matching.sortedBy { (it.album.bookmarkedAt ?: it.album.inLibrary).toJavaLocalDateTime().libraryOrderDate(spotifyFirst) }
                .reversed(descending)
        }
    }

    val downloadUtil = LocalDownloadUtil.current
    val likedAlbumsSongs by viewModel.likedAlbumsSongs.collectAsState()
    val isProcessingDownloads by viewModel.isProcessingDownloads.collectAsState()
    var downloadState by remember { mutableIntStateOf(Download.STATE_STOPPED) }
    var showRemoveDownloadDialog by remember { mutableStateOf(false) }

    LaunchedEffect(likedAlbumsSongs, isProcessingDownloads) {
        if (isProcessingDownloads) {
            downloadState = Download.STATE_DOWNLOADING
            return@LaunchedEffect
        }
        if (likedAlbumsSongs.isEmpty()) {
            downloadState = Download.STATE_STOPPED
            return@LaunchedEffect
        }
        downloadUtil.downloads.collect { downloads ->
            downloadState =
                if (likedAlbumsSongs.all { downloads[it.id]?.state == Download.STATE_COMPLETED }) {
                    Download.STATE_COMPLETED
                } else if (likedAlbumsSongs.any {
                        downloads[it.id]?.state == Download.STATE_QUEUED ||
                            downloads[it.id]?.state == Download.STATE_DOWNLOADING
                    }
                ) {
                    Download.STATE_DOWNLOADING
                } else {
                    Download.STATE_STOPPED
                }
        }
    }

    val onDownloadAllClick: () -> Unit = {
        when (downloadState) {
            Download.STATE_COMPLETED -> {
                showRemoveDownloadDialog = true
            }
            Download.STATE_DOWNLOADING, Download.STATE_QUEUED -> {
                viewModel.removeAllFavoriteAlbumsDownloads()
            }
            else -> {
                viewModel.downloadAllFavoriteAlbums()
            }
        }
    }

    if (showRemoveDownloadDialog) {
        DefaultDialog(
            onDismiss = { showRemoveDownloadDialog = false },
            content = {
                Text(
                    text = stringResource(R.string.remove_all_favorite_albums_confirm),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            },
            buttons = {
                IrideFolioSecondaryButton(onClick = { showRemoveDownloadDialog = false }) {
                    Text(text = stringResource(R.string.cancel))
                }
                IrideFolioPrimaryButton(
                    onClick = {
                        showRemoveDownloadDialog = false
                        viewModel.removeAllFavoriteAlbumsDownloads()
                    },
                ) {
                    Text(text = stringResource(R.string.remove_download))
                }
            },
        )
    }

    val sortOptions = listOf(
        AlbumSortType.CREATE_DATE to stringResource(R.string.sort_by_create_date),
        AlbumSortType.YEAR        to stringResource(R.string.sort_by_year),
        AlbumSortType.NAME        to stringResource(R.string.sort_by_name),
        AlbumSortType.SONG_COUNT  to stringResource(R.string.sort_by_song_count),
        AlbumSortType.LENGTH     to stringResource(R.string.sort_by_length),
        AlbumSortType.PLAY_TIME  to stringResource(R.string.sort_by_play_time),
    )

    val itemCountText = pluralStringResource(R.plurals.n_album, filteredAlbums.size, filteredAlbums.size)
    val albumsQueueTitle = stringResource(R.string.albums)

    val lazyGridState = rememberLazyGridState()
    val backStackEntry = LocalViewModelStoreOwner.current as? NavBackStackEntry
    val scrollToTop =
        backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            lazyGridState.animateScrollToItem(0)
            backStackEntry.savedStateHandle.set("scrollToTop", false)
        }
    }

    val continueListeningTitle: @Composable () -> Unit = {
        LibrarySectionLabel(
            text = stringResource(R.string.continue_listening),
            verticalPadding = 4.dp,
        )
    }
    val continueListeningRow: @Composable () -> Unit = {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val albumTileSize = (maxWidth - 24.dp) / 3
            val continueListeningState = rememberLazyListState()
            LazyRow(
                state = continueListeningState,
                contentPadding = PaddingValues(horizontal = 0.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                overscrollEffect = null,
                modifier = Modifier.rubberBandOverscroll(Orientation.Horizontal, continueListeningState),
            ) {
                items(continueListeningAlbums, key = { "continue_listening_${it.id}" }) { album ->
                    LibraryContinueListeningAlbumItem(
                        navController = navController,
                        menuState = menuState,
                        coroutineScope = coroutineScope,
                        album = album,
                        isActive = album.id == mediaMetadata?.album?.id,
                        isPlaying = isPlaying,
                        size = albumTileSize,
                        isOffline = isOffline,
                        onAlbumSelected = { continueListeningAlbumSelected.value = true },
                    )
                }
            }
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalItemHorizontalPadding provides false,
            LocalContentColor provides Color.White,
            LocalLibraryTextColor provides Color.White,
        ) {
                    LibraryGridPage(
                        titleRes = R.string.albums,
                        onNavigateUp = { onReturnToLibrary?.invoke() ?: navController.navigateUp() },
                        viewTypeKey = AlbumViewTypeKey,
                        state = lazyGridState,
                        bottomPadding = LocalPlayerAwareWindowInsets.current
                            .asPaddingValues().calculateBottomPadding(),
                        menuSections = listOf(
                            librarySortMenuActions(sortOptions, sortType, onSortTypeChange),
                        ),
                        menuActions = if (filteredAlbums.isNotEmpty()) listOf(
                            LibraryPageMenuAction(
                                label = stringResource(
                                    if (downloadState == Download.STATE_STOPPED) R.string.download_all_albums else R.string.remove_download,
                                ),
                                icon = R.drawable.download,
                                onClick = onDownloadAllClick,
                            ),
                        ) else emptyList(),
                    ) {
                        item(key = "library_search_actions", span = { GridItemSpan(maxLineSpan) }) {
                            if (filteredAlbums.isNotEmpty() || searchQuery.isNotBlank()) {
                            LibrarySearchAndActions(
                                query = searchFieldValue,
                                onQueryChange = { value ->
                                    searchFieldValue = value
                                    viewModel.updateSearchQuery(value.text)
                                },
                                placeholderRes = R.string.search_albums,
                                focusRequester = searchFocusRequester,
                                onSearch = { keyboardController?.hide() },
                                onClear = {
                                    searchFieldValue = TextFieldValue()
                                    viewModel.updateSearchQuery("")
                                },
                                actions = {
                                    LibraryPlaybackActions(
                                onShuffle = {
                                    coroutineScope.launch {
                                        val monthlyStats = database.mostPlayedAlbums(
                                            fromTimeStamp = StatPeriod.MONTH_1.toTimeMillis(),
                                            limit = 100,
                                        ).first()
                                        val monthlyTimes = monthlyStats.associate { it.id to (it.timeListened ?: 0L) }
                                        val listenedAlbums = filteredAlbums.filter { monthlyTimes.containsKey(it.id) }
                                        val album = if (listenedAlbums.isNotEmpty() && kotlin.random.Random.nextFloat() < 0.85f) {
                                            weightedRandomOrNull(listenedAlbums) { monthlyTimes[it.id] ?: 0L }
                                        } else {
                                            filteredAlbums.randomOrNull()
                                        } ?: return@launch
                                        val queue = loadAlbumMediaItems(database, album).shuffled()
                                        if (queue.isNotEmpty()) {
                                            playerConnection?.playQueue(
                                                ListQueue(
                                                    title = album.album.title,
                                                    items = queue,
                                                    sourceRoute = "album/${album.id}?offline=$isOffline",
                                                )
                                            )
                                        }
                                    }
                                },
                                onRotation = {
                                    coroutineScope.launch {
                                        val playedAlbums = database.mostPlayedAlbums(
                                            fromTimeStamp = StatPeriod.MONTH_1.toTimeMillis(),
                                            limit = 100,
                                        ).first()
                                        val visibleAlbumIds = filteredAlbums.mapTo(mutableSetOf()) { it.id }
                                        val strongestListenTime = playedAlbums.firstOrNull()?.timeListened ?: 0L
                                        val rotationAlbums = playedAlbums
                                            .filter { it.id in visibleAlbumIds }
                                            .filter { (it.timeListened ?: 0L) >= maxOf(30_000L, strongestListenTime / 20) }
                                            .take(20)
                                        val items = rotationAlbums.flatMap { loadAlbumMediaItems(database, it) }
                                        val queue = database.buildRotationQueue(items)
                                        if (queue.isNotEmpty()) {
                                            playerConnection?.playQueue(
                                                ListQueue(
                                                    title = albumsQueueTitle,
                                                    items = queue,
                                                    sourceRoute = "library_albums",
                                                )
                                            )
                                        }
                                    }
                                },
                                    )
                                },
                                showActions = filteredAlbums.isNotEmpty(),
                            )
                            }
                        }

                        if (!continueListeningHidden && continueListeningAlbums.isNotEmpty()) {
                            item(key = "continue_listening_title", span = { GridItemSpan(maxLineSpan) }) { continueListeningTitle() }
                            item(key = "continue_listening_row", span = { GridItemSpan(maxLineSpan) }) { continueListeningRow() }
                        }

                            filteredAlbums.let { albums ->
                                if (albums.isEmpty() && importing && searchQuery.isBlank()) {
                                    item(span = { GridItemSpan(maxLineSpan) }) { LibrarySyncInProgress() }
                                } else if (albums.isEmpty() && !albumsLoaded) {
                                    items(count = 6, key = { "album_loading_$it" }) {
                                        LibraryGridLoadingItem(modifier = Modifier.animateItem())
                                    }
                                } else if (albums.isEmpty()) {
                                    item(span = { GridItemSpan(maxLineSpan) }) {
                                        if (searchQuery.isNotBlank()) {
                                            LibrarySearchEmptyPlaceholder(modifier = Modifier.animateItem())
                                        } else {
                                            LibraryEmptyState(
                                                title = stringResource(R.string.library_empty_albums_title),
                                                text = stringResource(R.string.library_empty_albums),
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 480.dp).animateItem(),
                                            )
                                        }
                                    }
                                }
                                items(
                                    items = albums,
                                    key = { it.id },
                                    contentType = { CONTENT_TYPE_ALBUM },
                                ) { album ->
                                    LibraryAlbumGridItem(
                                        navController = navController,
                                        menuState = menuState,
                                        coroutineScope = coroutineScope,
                                        album = album,
                                        isOffline = isOffline,
                                        isActive = album.id == mediaMetadata?.album?.id,
                                        isPlaying = isPlaying,
                                        modifier = if (importing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                        else Modifier.animateItem(),
                                    )
                                }
                            }
                        if (filteredAlbums.isNotEmpty()) item(
                            key = "footer",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            LibraryFooterCount(text = itemCountText)
                        }
                    }
            }
        }
}

private suspend fun loadAlbumMediaItems(
    database: com.metrolist.music.db.MusicDatabase,
    album: com.metrolist.music.db.entities.Album,
): List<MediaItem> {
    val storedSongs = database.albumSongs(album.id).first()
    if (storedSongs.isNotEmpty()) return storedSongs.map { it.toMediaItem() }
    return YouTube.album(album.id)
        .getOrNull()
        ?.songs
        .orEmpty()
        .map { it.toMediaMetadata().toMediaItem() }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LibraryArtistsScreen(
    navController: NavController,
    isOffline: Boolean = false,
    onSelectCategory: ((LibraryCategory, Boolean) -> Unit)? = null,
    onReturnToLibrary: (() -> Unit)? = null,
    viewModel: LibraryArtistsViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    val playerConnection = LocalPlayerConnection.current
    val database = LocalDatabase.current

    val (sortType, onSortTypeChange) = rememberEnumPreference(
        ArtistSortTypeKey,
        ArtistSortType.CREATE_DATE
    )
    val (favoriteSourcePriority) = rememberEnumPreference(
        FavoriteSourcePriorityKey,
        FavoriteSourcePriority.AUTOMATIC,
    )
    val spotifyFirst = favoriteSourcePriority != FavoriteSourcePriority.YOUTUBE_MUSIC
    val (ytmSync) = rememberPreference(YtmSyncKey, true)

    val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)

    val sortOptions = listOf(
        ArtistSortType.CREATE_DATE to stringResource(R.string.sort_by_create_date),
        ArtistSortType.NAME        to stringResource(R.string.sort_by_name),
        ArtistSortType.SONG_COUNT  to stringResource(R.string.sort_by_song_count),
        ArtistSortType.PLAY_TIME   to stringResource(R.string.sort_by_play_time),
    )

    LaunchedEffect(Unit) {
        if (ytmSync) {
            withContext(Dispatchers.IO) {
                viewModel.sync()
            }
        }
    }

    val searchQuery by viewModel.searchQuery.collectAsState()
    val filteredArtistsRaw by viewModel.filteredArtists.collectAsState()
    val importing = !isOffline && librarySyncing()
    val descending by rememberPreference(ArtistSortDescendingKey, true)
    var searchFieldValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(searchQuery))
    }
    LaunchedEffect(searchQuery) {
        if (searchFieldValue.text != searchQuery) {
            searchFieldValue = TextFieldValue(searchQuery, TextRange(searchQuery.length))
        }
    }
    val searchFocusRequester = remember { FocusRequester() }
    val allArtistsLoaded by viewModel.allArtistsLoaded.collectAsState()
    val artistsLoaded = isOffline || allArtistsLoaded
    val filteredArtists = remember(isOffline, filteredArtistsRaw, sortType, spotifyFirst, descending) {
        when {
            isOffline -> emptyList()
            sortType != ArtistSortType.CREATE_DATE -> filteredArtistsRaw
            else -> filteredArtistsRaw.sortedBy { it.artist.bookmarkedAt.toJavaLocalDateTime().libraryOrderDate(spotifyFirst) }
                .reversed(descending)
        }
    }
    val itemCountText = pluralStringResource(R.plurals.n_artist, filteredArtists.size, filteredArtists.size)
    val queueTitle = stringResource(R.string.queue_all_songs)

    val suggestedFollowArtists by viewModel.suggestedFollowArtists.collectAsState()
    val showSuggestedFollow = !isOffline && searchQuery.isBlank() && suggestedFollowArtists.isNotEmpty()

    val lazyGridState = rememberLazyGridState()
    val backStackEntry = LocalViewModelStoreOwner.current as? NavBackStackEntry
    val scrollToTop =
        backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            lazyGridState.animateScrollToItem(0)
            backStackEntry.savedStateHandle.set("scrollToTop", false)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent),
        ) {
            CompositionLocalProvider(
                LocalItemHorizontalPadding provides false,
                LocalContentColor provides Color.White,
                LocalLibraryTextColor provides Color.White,
            ) {
                LibraryGridPage(
                    titleRes = R.string.artists,
                    onNavigateUp = { onReturnToLibrary?.invoke() ?: navController.navigateUp() },
                    state = lazyGridState,
                    viewTypeKey = ArtistViewTypeKey,
                    bottomPadding = LocalPlayerAwareWindowInsets.current
                        .asPaddingValues().calculateBottomPadding(),
                    compactSpacingFrom = 3,
                    menuSections = listOf(
                        librarySortMenuActions(sortOptions, sortType, onSortTypeChange),
                    ),
                ) {
                    item(key = "library_search_actions", span = { GridItemSpan(maxLineSpan) }) {
                        if (filteredArtists.isNotEmpty() || searchQuery.isNotBlank()) {
                        LibrarySearchAndActions(
                            query = searchFieldValue,
                            onQueryChange = { value ->
                                searchFieldValue = value
                                viewModel.updateSearchQuery(value.text)
                            },
                            placeholderRes = R.string.search_artists,
                            focusRequester = searchFocusRequester,
                            onSearch = { keyboardController?.hide() },
                            onClear = {
                                searchFieldValue = TextFieldValue()
                                viewModel.updateSearchQuery("")
                            },
                            showActions = filteredArtists.isNotEmpty(),
                            actions = {
                                LibraryPlaybackActions(
                                onShuffle = {
                                    coroutineScope.launch {
                                        val monthlyStats = database.mostPlayedArtists(
                                            StatPeriod.MONTH_1.toTimeMillis(),
                                            limit = 100,
                                        ).first()
                                        val monthlyTimes = monthlyStats.associate { it.id to (it.timeListened ?: 0).toLong() }
                                        val listenedArtists = filteredArtists.filter { monthlyTimes.containsKey(it.id) }
                                        val artist = if (listenedArtists.isNotEmpty() && kotlin.random.Random.nextFloat() < 0.85f) {
                                            weightedRandomOrNull(listenedArtists) { monthlyTimes[it.id] ?: 0L }
                                        } else {
                                            filteredArtists.randomOrNull()
                                        } ?: return@launch
                                        val queue = database.artistSongs(artist.id, ArtistSongSortType.CREATE_DATE, true)
                                            .first().map { it.toMediaItem() }.distinctBy { it.mediaId }.shuffled()
                                        if (queue.isNotEmpty()) {
                                            playerConnection?.playQueue(
                                                ListQueue(
                                                    title = artist.artist.name,
                                                    items = queue,
                                                    sourceRoute = "artist/${artist.id}",
                                                )
                                            )
                                        }
                                    }
                                },
                                onRotation = {
                                    coroutineScope.launch {
                                        val ids = filteredArtists.map { it.id }.toSet()
                                        val playedArtists = database.mostPlayedArtists(
                                            StatPeriod.MONTH_1.toTimeMillis(),
                                            limit = 100,
                                        ).first()
                                        val strongestListenTime = playedArtists.firstOrNull()?.timeListened?.toLong() ?: 0L
                                        val ranked = playedArtists
                                            .filter { it.id in ids }
                                            .filter { (it.timeListened ?: 0).toLong() >= maxOf(30_000L, strongestListenTime / 20) }
                                            .take(20)
                                        val tracks = ranked.flatMap { artist ->
                                            database.artistSongs(artist.id, ArtistSongSortType.CREATE_DATE, true)
                                                .first().map { it.toMediaItem() }
                                        }.distinctBy { it.mediaId }
                                        val queue = database.buildRotationQueue(tracks)
                                        if (queue.isNotEmpty()) {
                                            playerConnection?.playQueue(
                                                ListQueue(
                                                    title = queueTitle,
                                                    items = queue,
                                                    sourceRoute = "library",
                                                )
                                            )
                                        }
                                    }
                                },
                                )
                            },
                        )
                        }
                    }

                    if (filteredArtists.isEmpty() && importing && searchQuery.isBlank()) {
                        item(span = { GridItemSpan(maxLineSpan) }) { LibrarySyncInProgress() }
                    } else if (filteredArtists.isEmpty() && !artistsLoaded) {
                        items(count = 6, key = { "artist_loading_$it" }) {
                            LibraryGridLoadingItem(
                                modifier = Modifier.animateItem(),
                                isArtist = true,
                            )
                        }
                    } else if (filteredArtists.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            if (searchQuery.isNotBlank()) {
                                LibrarySearchEmptyPlaceholder(
                                    icon = R.drawable.search,
                                    text = stringResource(R.string.no_results_found),
                                    modifier = Modifier.animateItem(),
                                )
                            } else {
                                LibraryEmptyState(
                                    title = stringResource(R.string.library_empty_artists_title),
                                    text = stringResource(R.string.library_empty_artists),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 480.dp).animateItem(),
                                )
                            }
                        }
                    }

                    items(
                        items = filteredArtists,
                        key = { it.id },
                        contentType = { CONTENT_TYPE_ARTIST },
                    ) { artist ->
                        LibraryArtistGridItem(
                            navController = navController,
                            menuState = menuState,
                            coroutineScope = coroutineScope,
                            modifier = if (importing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                else Modifier.animateItem(),
                            artist = artist,
                        )
                    }

                    if (showSuggestedFollow) {
                        items(
                            items = suggestedFollowArtists,
                            key = { "suggested_follow_${it.id}" },
                            contentType = { CONTENT_TYPE_ARTIST },
                        ) { artist ->
                            LibrarySuggestedFollowArtistItem(
                                navController = navController,
                                artist = artist,
                                onFollow = { viewModel.followSuggestedArtist(artist.id) },
                                onDismiss = { viewModel.dismissSuggestedFollowArtist(artist.id) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }

                    if (filteredArtists.isNotEmpty()) item(key = "footer", span = { GridItemSpan(maxLineSpan) }) {
                        LibraryFooterCount(text = itemCountText)
                    }
                }
            }
        }
    }
}

private data class VisiblePlaylistItem(
    val key: String,
    val playlist: Playlist,
    val autoPlaylist: Boolean,
    val route: String? = null,
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LibraryPlaylistsScreen(
    navController: NavController,
    isOffline: Boolean = false,
    viewModel: LibraryPlaylistsViewModel = hiltViewModel(),
    initialTextFieldValue: String? = null,
    allowSyncing: Boolean = true,
    onSelectCategory: ((LibraryCategory, Boolean) -> Unit)? = null,
    onReturnToLibrary: (() -> Unit)? = null,
) {
    val menuState = LocalMenuState.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    val playerConnection = LocalPlayerConnection.current
    val database = LocalDatabase.current
    val mediaMetadata = playerConnection?.mediaMetadata?.collectAsState()?.value
    val activeQueueTitle = playerConnection?.queueTitle?.collectAsState()?.value
    val isPlaying = playerConnection?.isEffectivelyPlaying?.collectAsState()?.value == true

    val (sortType, onSortTypeChange) = rememberEnumPreference(
        PlaylistSortTypeKey,
        PlaylistSortType.CREATE_DATE,
    )
    val (favoriteSourcePriority) = rememberEnumPreference(
        FavoriteSourcePriorityKey,
        FavoriteSourcePriority.AUTOMATIC,
    )
    val spotifyFirst = favoriteSourcePriority != FavoriteSourcePriority.YOUTUBE_MUSIC
    val gridItemSize by rememberEnumPreference(GridItemsSizeKey, GridItemSize.BIG)
    val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
    val betterLibraryBeta by rememberPreference(com.metrolist.music.constants.BetterLibraryBetaKey, defaultValue = false)

    val playlists by viewModel.allPlaylists.collectAsState()
    val playlistsLoaded by viewModel.allPlaylistsLoaded.collectAsState()
    val importing = !isOffline && librarySyncing()
    val descending by rememberPreference(PlaylistSortDescendingKey, true)
    val downloadedPlaylistIds by viewModel.downloadedPlaylistIds.collectAsState()
    val likedSongCount by viewModel.likedSongCount.collectAsState()
    val likedSongThumbnails by viewModel.likedSongThumbnails.collectAsState()
    val likedPlaylistLoaded = likedSongCount != null && likedSongThumbnails != null

    val likedName = stringResource(R.string.starred)
    val likedPlaylist = remember(likedName, likedSongCount, likedSongThumbnails) {
        Playlist(
            playlist = PlaylistEntity(
                id = PlaylistEntity.LIKED_PLAYLIST_ID,
                name = likedName,
            ),
            songCount = likedSongCount ?: 0,
            songThumbnails = likedSongThumbnails.orEmpty(),
        )
    }

    val searchQuery by viewModel.searchQuery.collectAsState()
    var searchFieldValue by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(searchQuery))
    }
    LaunchedEffect(searchQuery) {
        if (searchFieldValue.text != searchQuery) {
            searchFieldValue = TextFieldValue(searchQuery, TextRange(searchQuery.length))
        }
    }
    val searchFocusRequester = remember { FocusRequester() }
    val normalizedQuery = remember(searchQuery) { searchQuery.normalizeForSearch() }
    val filteredPlaylists = remember(playlists, normalizedQuery, isOffline, downloadedPlaylistIds, sortType, spotifyFirst, descending) {
        val base = if (isOffline) playlists.filter { it.id in downloadedPlaylistIds } else playlists
        val matching = if (normalizedQuery.isBlank()) {
            base
        } else {
            base.filter { playlist ->
                matchesNormalizedQuery(normalizedQuery, playlist.playlist.name)
            }
        }
        if (sortType != PlaylistSortType.CREATE_DATE) matching else {
            matching.sortedBy {
                (it.playlist.bookmarkedAt ?: it.playlist.createdAt)
                    .toJavaLocalDateTime()
                    .libraryOrderDate(spotifyFirst)
            }
                .reversed(descending)
        }
    }

    val offlineMode by rememberPreference(OfflineModeKey, false)
    val visibleResults = remember(filteredPlaylists, normalizedQuery, likedPlaylist, likedSongCount, isOffline, offlineMode) {
        buildList {
            if (!offlineMode && ((likedSongCount ?: 0) > 0 || !likedPlaylistLoaded) && matchesNormalizedQuery(normalizedQuery, likedPlaylist.playlist.name)) {
                add(
                    VisiblePlaylistItem(
                        key = likedPlaylist.id,
                        playlist = likedPlaylist,
                        autoPlaylist = true,
                        route = "auto_playlist/liked?offline=$isOffline",
                    ),
                )
            }
            addAll(
                filteredPlaylists.distinctBy { it.id }.map { playlist ->
                    VisiblePlaylistItem(
                        key = playlist.id,
                        playlist = playlist,
                        autoPlaylist = false,
                    )
                },
            )
        }
    }

    val sortOptions = listOf(
        PlaylistSortType.CREATE_DATE  to stringResource(R.string.sort_by_create_date),
        PlaylistSortType.NAME         to stringResource(R.string.sort_by_name),
        PlaylistSortType.SONG_COUNT   to stringResource(R.string.sort_by_song_count),
        PlaylistSortType.LAST_UPDATED to stringResource(R.string.sort_by_last_updated),
    )

    val itemCountText = pluralStringResource(R.plurals.n_playlist, visibleResults.size, visibleResults.size)
    val queueTitle = stringResource(R.string.queue_all_songs)

    val lazyGridState = rememberLazyGridState()

    val backStackEntry = LocalViewModelStoreOwner.current as? NavBackStackEntry
    val scrollToTop =
        backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

    val (innerTubeCookie) = rememberPreference(InnerTubeCookieKey, "")
    val isLoggedIn = remember(innerTubeCookie) {
        "SAPISID" in parseCookieString(innerTubeCookie)
    }

    val (ytmSync) = rememberPreference(YtmSyncKey, true)

    LaunchedEffect(Unit) {
        if (ytmSync) {
            withContext(Dispatchers.IO) {
                viewModel.sync()
            }
        }
    }

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            lazyGridState.animateScrollToItem(0)
            backStackEntry.savedStateHandle.set("scrollToTop", false)
        }
    }

    var showCreatePlaylistDialog by rememberSaveable { mutableStateOf(false) }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylistDialog = false },
            initialTextFieldValue = initialTextFieldValue,
            allowSyncing = allowSyncing,
            onPlaylistCreated = { playlistId ->
                showCreatePlaylistDialog = false
                navController.navigate("local_playlist/$playlistId")
            },
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalItemHorizontalPadding provides false,
            LocalContentColor provides Color.White,
            LocalLibraryTextColor provides Color.White,
        ) {
            LibraryGridPage(
                titleRes = R.string.playlists,
                onNavigateUp = { onReturnToLibrary?.invoke() ?: navController.navigateUp() },
                state = lazyGridState,
                viewTypeKey = PlaylistViewTypeKey,
                bottomPadding = LocalPlayerAwareWindowInsets.current
                    .asPaddingValues().calculateBottomPadding(),
                menuSections = listOf(
                    librarySortMenuActions(sortOptions, sortType, onSortTypeChange),
                ),
                menuActions = buildList {
                    if (!isOffline) add(
                        LibraryPageMenuAction(
                            label = stringResource(R.string.download_all_playlists),
                            icon = R.drawable.download,
                            onClick = viewModel::downloadAllPlaylists,
                        ),
                    )
                    add(
                        LibraryPageMenuAction(
                            label = stringResource(R.string.create_playlist),
                            icon = R.drawable.add,
                            onClick = { showCreatePlaylistDialog = true },
                        ),
                    )
                },
            ) {
                item(key = "library_search_actions", span = { GridItemSpan(maxLineSpan) }) {
                    LibrarySearchAndActions(
                        query = searchFieldValue,
                        onQueryChange = { value ->
                            searchFieldValue = value
                            viewModel.updateSearchQuery(value.text)
                        },
                        placeholderRes = R.string.search_playlists,
                        focusRequester = searchFocusRequester,
                        onSearch = { keyboardController?.hide() },
                        onClear = {
                            searchFieldValue = TextFieldValue()
                            viewModel.updateSearchQuery("")
                        },
                        actions = {
                            // Keep the pinned playlist in place while playlist data loads.
                            Box(Modifier.height(48.dp)) {
                                if (filteredPlaylists.isNotEmpty()) {
                                    LibraryPlaybackActions(
                                        onShuffle = {
                                            coroutineScope.launch {
                                                val chosen = filteredPlaylists.randomOrNull() ?: return@launch
                                                val queue = loadPlaylistMediaItems(database, chosen).shuffled()
                                                if (queue.isNotEmpty()) {
                                                    playerConnection?.playQueue(
                                                        ListQueue(
                                                            title = chosen.playlist.name,
                                                            items = queue,
                                                            sourceRoute = "local_playlist/${chosen.id}?offline=$isOffline",
                                                        )
                                                    )
                                                }
                                            }
                                        },
                                        onRotation = {
                                            coroutineScope.launch {
                                                val items = filteredPlaylists.flatMap { loadPlaylistMediaItems(database, it) }
                                                val queue = database.buildRotationQueue(items)
                                                if (queue.isNotEmpty()) {
                                                    playerConnection?.playQueue(
                                                        ListQueue(
                                                            title = queueTitle,
                                                            items = queue,
                                                            sourceRoute = "library",
                                                        )
                                                    )
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        },
                    )
                }

                if (visibleResults.isEmpty() && importing && searchQuery.isBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { LibrarySyncInProgress() }
                } else if (visibleResults.isEmpty() && playlistsLoaded) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        if (searchQuery.isNotBlank()) {
                            LibrarySearchEmptyPlaceholder(modifier = Modifier.animateItem())
                        } else {
                            LibraryEmptyState(
                                title = stringResource(R.string.library_empty_playlists_title),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 480.dp).animateItem(),
                                text = stringResource(R.string.library_empty_playlists),
                            )
                        }
                    }
                }

                items(
                    items = visibleResults,
                    key = { it.key },
                    contentType = { CONTENT_TYPE_PLAYLIST },
                ) { item ->
                    val motion = if (importing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                        else Modifier.animateItem()
                    if (item.autoPlaylist) {
                        if (item.key == PlaylistEntity.LIKED_PLAYLIST_ID && !likedPlaylistLoaded) {
                            LibraryGridLoadingItem(modifier = Modifier.animateItem())
                        } else {
                            PlaylistGridItem(
                                playlist = item.playlist,
                                fillMaxWidth = true,
                                autoPlaylist = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .irideFolioCombinedClickable(
                                        onClick = {
                                            item.route?.let(navController::navigate)
                                        },
                                    )
                                    .then(motion),
                            )
                        }
                    } else {
                    LibraryPlaylistGridItem(
                            navController = navController,
                            menuState = menuState,
                            coroutineScope = coroutineScope,
                        playlist = item.playlist,
                        isOffline = isOffline,
                        isActive = activeQueueTitle == item.playlist.playlist.name,
                        isPlaying = isPlaying,
                            modifier = motion,
                        )
                    }
                }

                if (!playlistsLoaded && !importing) {
                    items(count = 4, key = { "playlist_loading_$it" }) {
                        LibraryGridLoadingItem(modifier = Modifier.animateItem())
                    }
                }

                if (visibleResults.isNotEmpty()) item(
                    key = "footer",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    LibraryFooterCount(text = itemCountText)
                }
            }
        }
    }
}

private suspend fun loadPlaylistMediaItems(
    database: com.metrolist.music.db.MusicDatabase,
    playlist: Playlist,
): List<androidx.media3.common.MediaItem> {
    val storedSongs = database.playlistSongs(playlist.id).first()
    if (storedSongs.isNotEmpty()) return storedSongs.map { it.song.toMediaItem() }
    return YouTube.playlist(playlist.playlist.id)
        .completed()
        .getOrNull()
        ?.songs
        .orEmpty()
        .map { it.toMediaMetadata().toMediaItem() }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LibrarySongsScreen(
    navController: NavController,
    isOffline: Boolean = false,
    isCache: Boolean = false,
    isLocal: Boolean = false,
    onSelectCategory: ((LibraryCategory, Boolean) -> Unit)? = null,
    onReturnToLibrary: (() -> Unit)? = null,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val menuState = LocalMenuState.current
    val database = LocalDatabase.current
    val coroutineScope = rememberCoroutineScope()
    val queueAllSongsStr = stringResource(R.string.queue_all_songs)
    val cachedPlaylistStr = stringResource(R.string.offline_ready_songs)
    val sourceRoute = when {
        isCache -> "cache_playlist/cached"
        isLocal -> "library_songs_local"
        isOffline -> "library_songs_offline"
        else -> "library_songs"
    }
    val playerConnection = LocalPlayerConnection.current
    val isPlaying = playerConnection?.isEffectivelyPlaying?.collectAsState()?.value == true
    val mediaMetadata = playerConnection?.mediaMetadata?.collectAsState()?.value

    val (sortType, onSortTypeChange) =
        rememberEnumPreference(SongSortTypeKey, SongSortType.CREATE_DATE)

    val (ytmSync) = rememberPreference(YtmSyncKey, true)
    val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
    val betterLibraryBeta by rememberPreference(com.metrolist.music.constants.BetterLibraryBetaKey, defaultValue = false)

    val viewModel = if (isCache) null else hiltViewModel<LibrarySongsViewModel>()
    val cacheViewModel = if (isCache || isOffline) hiltViewModel<CachePlaylistViewModel>() else null
    val emptySongs = remember { kotlinx.coroutines.flow.MutableStateFlow(emptyList<com.metrolist.music.db.entities.Song>()) }
    val cacheSongs by (cacheViewModel?.cachedSongs ?: emptySongs).collectAsState()
    val localSongs by (viewModel?.localSongs ?: emptySongs).collectAsState()
    val regularSongsFlow = when {
        isLocal -> viewModel?.localSongs
        isOffline -> viewModel?.downloadedSongs
        else -> viewModel?.allSongs
    } ?: emptySongs
    val regularSongs by regularSongsFlow.collectAsState()
    val allSongsLoaded = viewModel?.allSongsLoaded?.collectAsState()?.value ?: true
    val songs = when {
        isCache -> cacheSongs
        isOffline -> (regularSongs + localSongs + cacheSongs).distinctBy { it.id }
        else -> regularSongs
    }
    var searchFieldValue by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (ytmSync && !isCache && !isLocal) {
            viewModel?.syncLibrarySongs()
        }
    }

    var inSelectMode by rememberSaveable(isCache) { mutableStateOf(false) }
    val selection = rememberSaveable(isCache, saver = listSaver<MutableList<String>, String>(
        save = { it.toList() },
        restore = { it.toMutableStateList() },
    )) { mutableStateListOf() }
    var selectionAnchorSongId by rememberSaveable(isCache) { mutableStateOf<String?>(null) }
    val onExitSelectionMode = {
        inSelectMode = false
        selection.clear()
        selectionAnchorSongId = null
    }
    BackHandler(enabled = isCache && inSelectMode, onBack = onExitSelectionMode)

    val filteredSongs by remember(songs, searchFieldValue.text) {
        derivedStateOf {
            val visible = songs
            if (searchFieldValue.text.isBlank()) visible else visible.filter { song ->
                song.song.title.contains(searchFieldValue.text, true) ||
                    song.album?.title?.contains(searchFieldValue.text, true) == true ||
                    song.artists.any { it.name.contains(searchFieldValue.text, true) }
            }
        }
    }

    LaunchedEffect(filteredSongs, isCache) {
        if (isCache) {
            selection.removeAll { selectedId -> filteredSongs.none { it.id == selectedId } }
            if (selectionAnchorSongId != null && filteredSongs.none { it.id == selectionAnchorSongId }) {
                selectionAnchorSongId = filteredSongs.firstOrNull { it.id in selection }?.id
            }
        }
    }

    val lazyListState = rememberLazyListState()
    val backStackEntry = LocalViewModelStoreOwner.current as? NavBackStackEntry
    val scrollToTop = backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            lazyListState.animateScrollToItem(0)
            backStackEntry.savedStateHandle.set("scrollToTop", false)
        }
    }

    val selectionTopBar: @Composable () -> Unit = {
        IrideAdaptiveTopBar(
            title = { Text(pluralStringResource(R.plurals.n_song, selection.size, selection.size)) },
            navigationIcon = {
                IconButton(onClick = onExitSelectionMode) {
                    Icon(painter = painterResource(R.drawable.close), contentDescription = null)
                }
            },
            actions = {
                androidx.compose.material3.Checkbox(
                    checked = selection.size == filteredSongs.size && selection.isNotEmpty(),
                    onCheckedChange = {
                        if (selection.size == filteredSongs.size) selection.clear()
                        else {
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
                    Icon(painter = painterResource(R.drawable.more_vert), contentDescription = null)
                }
            },
        )
    }

    LibraryTracksPage(
        imagePlaylistId = if (isCache) "cached" else null,
        titleRes = when {
            isCache -> R.string.offline_ready_songs
            isLocal -> R.string.local_songs
            else -> R.string.all_tracks
        },
        songs = filteredSongs,
        isLoading = !isCache && !isLocal && !isOffline && !allSongsLoaded,
        state = lazyListState,
        query = searchFieldValue,
        onQueryChange = {
            searchFieldValue = it
            viewModel?.updateSearchQuery(it.text)
        },
        searchPlaceholderRes = if (isOffline || isCache) R.string.search_downloads else R.string.search_songs,
        searchFocusRequester = searchFocusRequester,
        sortType = sortType,
        onSortTypeChange = onSortTypeChange,
        emptyMessageRes = when {
            isCache -> R.string.playlist_is_empty
            isOffline -> R.string.no_downloads_yet
            else -> R.string.library_empty_songs
        },
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding(),
        onNavigateUp = { onReturnToLibrary?.invoke() ?: navController.navigateUp() },
        showNavigationPill = !isCache || !inSelectMode,
        onShuffle = {
            val queue = filteredSongs.shuffled().map { it.toMediaItem() }
            if (queue.isNotEmpty()) {
                playerConnection?.playQueue(
                    ListQueue(
                        title = queueAllSongsStr,
                        items = queue,
                        sourceRoute = sourceRoute,
                    )
                )
            }
        },
        onRotation = {
            coroutineScope.launch {
                val queue = database.buildRotationQueue(filteredSongs.map { it.toMediaItem() })
                if (queue.isNotEmpty()) {
                    playerConnection?.playQueue(
                        ListQueue(
                            title = queueAllSongsStr,
                            items = queue,
                            sourceRoute = sourceRoute,
                        )
                    )
                }
            }
        },
        overlay = { if (isCache && inSelectMode) selectionTopBar() },
        collectionHeader = if (isCache) ({
            IrideGeneratedPlaylistHeader(
                title = cachedPlaylistStr,
                playlistId = "cached",
                metadataLine = pluralStringResource(R.plurals.n_song, filteredSongs.size, filteredSongs.size),
                thumbnails = filteredSongs.mapNotNull { it.thumbnailUrl },
                hasItems = filteredSongs.isNotEmpty(),
            )
        }) else null,
    ) { song, index ->
        val onCheckedChange: (Boolean) -> Unit = { checked ->
            if (checked) selection.add(song.id) else selection.remove(song.id)
        }
        SongListItem(
            song = song,
            showLikedIcon = true,
            showDownloadIcon = !isCache,
            isActive = song.id == mediaMetadata?.id,
            isPlaying = isPlaying,
            trailingContent = {
                if (isCache && inSelectMode) {
                    androidx.compose.material3.Checkbox(
                        checked = song.id in selection,
                        onCheckedChange = onCheckedChange,
                    )
                } else {
                    SongMenuIconButton(onClick = {
                        menuState.show(anchored = true) {
                            SongMenu(
                                originalSong = song,
                                navController = navController,
                                onDismiss = menuState::dismiss,
                                isFromCache = isCache,
                            )
                        }
                    }) {
                        TrackOverflowIcon()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().irideFolioCombinedClickable(
                explicitTrack = song.song.explicit,
                onClick = {
                    if (isCache && inSelectMode) {
                        onCheckedChange(song.id !in selection)
                    } else if (song.id == mediaMetadata?.id) {
                        playerConnection?.togglePlayPause()
                    } else {
                        playerConnection?.playQueue(
                            ListQueue(
                                sourceRoute = sourceRoute,
                                title = if (isCache) cachedPlaylistStr else queueAllSongsStr,
                                items = filteredSongs.map { it.toMediaItem() },
                                startIndex = index,
                            ),
                        )
                    }
                },
                onLongClick = if (isCache) {
                    {
                        if (!inSelectMode) {
                            inSelectMode = true
                            onCheckedChange(true)
                            selectionAnchorSongId = song.id
                        } else {
                            val anchorIndex = selectionAnchorSongId?.let { anchor ->
                                filteredSongs.indexOfFirst { it.id == anchor }
                            } ?: -1
                            if (anchorIndex < 0) {
                                onCheckedChange(true)
                                selectionAnchorSongId = song.id
                            } else {
                                val range = if (anchorIndex <= index) anchorIndex..index else index..anchorIndex
                                range.forEach { rangeIndex -> selection.add(filteredSongs[rangeIndex].id) }
                            }
                        }
                    }
                } else null,
            ).animateItem(),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryTracksPage(
    titleRes: Int,
    songs: List<Song>,
    isLoading: Boolean = false,
    state: LazyListState,
    query: TextFieldValue,
    onQueryChange: (TextFieldValue) -> Unit,
    searchPlaceholderRes: Int,
    searchFocusRequester: FocusRequester,
    sortType: SongSortType,
    onSortTypeChange: (SongSortType) -> Unit,
    emptyMessageRes: Int?,
    modifier: Modifier = Modifier,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onNavigateUp: () -> Unit,
    showNavigationPill: Boolean = true,
    onShuffle: () -> Unit,
    onRotation: () -> Unit,
    overlay: @Composable BoxScope.() -> Unit = {},
    collectionHeader: (@Composable () -> Unit)? = null,
    imagePlaylistId: String? = null,
    rowContent: @Composable LazyItemScope.(Song, Int) -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val itemCountText = pluralStringResource(R.plurals.n_song, songs.size, songs.size)
    val sortOptions = listOf(
        SongSortType.CREATE_DATE to stringResource(R.string.sort_by_create_date),
        SongSortType.NAME to stringResource(R.string.sort_by_name),
        SongSortType.PLAY_TIME to stringResource(R.string.sort_by_play_time),
    )

    CompositionLocalProvider(
        LocalItemHorizontalPadding provides false,
        LocalContentColor provides Color.White,
        LocalLibraryTextColor provides Color.White,
        LocalIridePageTitleVisible provides (collectionHeader == null),
    ) {
        LibraryListPage(
            titleRes = titleRes,
            state = state,
            modifier = modifier,
            bottomPadding = bottomPadding,
            onNavigateUp = onNavigateUp,
            showNavigationPill = showNavigationPill,
            menuSections = listOf(librarySortMenuActions(sortOptions, sortType, onSortTypeChange)) +
                if (imagePlaylistId != null) listOf(com.metrolist.music.ui.component.playlistImageHeaderActions(imagePlaylistId)) else emptyList(),
            overlay = overlay,
        ) {
            if (collectionHeader != null) item(key = "collection_header") { collectionHeader() }
            item(key = "library_search_actions", contentType = CONTENT_TYPE_HEADER) {
                if (songs.isNotEmpty() || query.text.isNotBlank()) {
                LibrarySearchAndActions(
                    query = query,
                    onQueryChange = onQueryChange,
                    placeholderRes = searchPlaceholderRes,
                    focusRequester = searchFocusRequester,
                    onSearch = { keyboardController?.hide() },
                    onClear = { onQueryChange(TextFieldValue()) },
                    bottomContentSpacing = 8.dp,
                    showActions = songs.isNotEmpty(),
                    actions = { LibraryPlaybackActions(onShuffle, onRotation) },
                )
                }
            }
            if (isLoading && songs.isEmpty()) {
                item(key = "loading_tracks") {
                    Box(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 480.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(Modifier.size(32.dp))
                    }
                }
            } else if (songs.isEmpty() && query.text.isBlank() && emptyMessageRes != null) {
                item(key = "empty_tracks") {
                    LibraryEmptyState(
                        title = stringResource(R.string.library_empty_songs_title),
                        text = stringResource(emptyMessageRes),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 480.dp),
                    )
                }
            } else if (songs.isEmpty() && query.text.isNotBlank()) {
                item(key = "empty_search_result", contentType = CONTENT_TYPE_HEADER) {
                    LibrarySearchEmptyPlaceholder(modifier = Modifier.animateItem())
                }
            }
            itemsIndexed(songs, key = { _, song -> song.id }, contentType = { _, _ -> CONTENT_TYPE_SONG }) { index, song ->
                rowContent(song, index)
            }
            if (songs.isNotEmpty()) item(key = "footer") { LibraryFooterCount(text = itemCountText) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LibraryMixScreen(
    navController: NavController,
    libraryFilter: MutableState<Boolean>,
    onSelectCategory: ((LibraryCategory, Boolean) -> Unit)? = null,
    viewModel: LibraryMixViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val queueSearchedSongsStr = stringResource(R.string.queue_searched_songs)
    val playerConnection = LocalPlayerConnection.current
    val isPlaying = playerConnection?.isEffectivelyPlaying?.collectAsState()?.value == true
    val mediaMetadata = playerConnection?.mediaMetadata?.collectAsState()?.value

    var viewType by rememberEnumPreference(MixViewTypeKey, LibraryViewType.GRID)
    val isListView = viewType == LibraryViewType.LIST
    val gridItemSize by rememberEnumPreference(GridItemsSizeKey, GridItemSize.BIG)
    val contentGutter = if (isListView) 0.dp else 12.dp
    val (sortType, onSortTypeChange) =
        rememberEnumPreference(
            MixSortTypeKey,
            MixSortType.CREATE_DATE,
        )
    val (sortDescending, onSortDescendingChange) = rememberPreference(MixSortDescendingKey, true)

    val sortOptions = listOf(
        MixSortType.CREATE_DATE  to stringResource(R.string.sort_by_create_date),
        MixSortType.NAME         to stringResource(R.string.sort_by_name),
        MixSortType.LAST_UPDATED to stringResource(R.string.sort_by_last_updated),
    )

    val (ytmSync) = rememberPreference(YtmSyncKey, true)
    val offlineMode by rememberPreference(OfflineModeKey, false)
    val isLibraryFilter = libraryFilter.value && !offlineMode
    val accountAction: @Composable () -> Unit = {
        if (offlineMode) {
            IconButton(onClick = { navController.navigate(Screens.Account.route) }) {
                Icon(
                    painterResource(Screens.Account.iconIdInactive),
                    stringResource(Screens.Account.titleId),
                )
            }
        }
    }
    val isOffline = !isLibraryFilter
    val libraryTabKey = "library_$isLibraryFilter"
    val revealedSections = remember(isLibraryFilter) { IrideTabEntrance.sectionsFor(libraryTabKey) }
    val searchQuery by viewModel.searchQuery.collectAsState()
    val debouncedSearchQuery by viewModel.debouncedSearchQuery.collectAsState()
    val normalizedQuery = remember(debouncedSearchQuery) { debouncedSearchQuery.normalizeForSearch() }
    val showItemSubtitles = isLibraryFilter || normalizedQuery.isNotBlank()

    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val hardResetContext = LocalContext.current
    var hardResetArmed by remember { mutableStateOf(false) }
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            hardResetArmed = true
        } else if (hardResetArmed) {
            hardResetArmed = false
            val restartIntent = hardResetContext.packageManager
                .getLaunchIntentForPackage(hardResetContext.packageName)
                ?.let { Intent.makeRestartActivityTask(it.component) }
            if (restartIntent != null) {
                hardResetContext.startActivity(restartIntent)
                Runtime.getRuntime().exit(0)
            }
        }
    }
    val topSize by viewModel.topValue.collectAsState(initial = "50")
    val topSizeCount = topSize.toIntOrNull() ?: 50
    val lastLikedDate by viewModel.lastLikedDate.collectAsState()
    val likedSongCount by viewModel.likedSongCount.collectAsState()
    val lastLikedThumbnails by viewModel.lastLikedThumbnails.collectAsState()
    val likedPlaylistName = stringResource(R.string.starred)
    val likedPlaylistLoaded = likedSongCount != null && lastLikedThumbnails != null
    val likedPlaylist = remember(lastLikedDate, likedPlaylistName, likedSongCount, lastLikedThumbnails) {
        Playlist(
            playlist = PlaylistEntity(
                id = PlaylistEntity.LIKED_PLAYLIST_ID,
                name = likedPlaylistName,
                createdAt = lastLikedDate?.toKotlinxLocalDateTime() ?: if (!likedPlaylistLoaded) currentLocalDateTime() else null,
                lastUpdateTime = lastLikedDate?.toKotlinxLocalDateTime() ?: if (!likedPlaylistLoaded) currentLocalDateTime() else null,
            ),
            songCount = likedSongCount ?: 0,
            songThumbnails = lastLikedThumbnails.orEmpty(),
        )
    }

    val topPlaylist =
        Playlist(
            playlist =
                PlaylistEntity(
                    id = "$topSize",
                    name = stringResource(R.string.top_playlist_with_count, topSizeCount),
                ),
            songCount = 0,
            songThumbnails = emptyList(),
        )

    val uploadedPlaylist =
        Playlist(
            playlist =
                PlaylistEntity(
                    id = "uploaded",
                    name = stringResource(R.string.uploaded_playlist),
                ),
            songCount = 0,
            songThumbnails = emptyList(),
        )

    val downloadedSongs by viewModel.downloadedSongs.collectAsState()
    val downloadedPlaylistIds by viewModel.downloadedPlaylistIds.collectAsState()
    val cacheViewModel: CachePlaylistViewModel = hiltViewModel()
    val cachedSongs by cacheViewModel.cachedSongs.collectAsState()

    val (showUploaded) = rememberPreference(ShowUploadedPlaylistKey, false)
    val isImportSyncing = !offlineMode && isLibraryFilter && librarySyncing()
    val showTopPlaylists = false
    val showUploadedPlaylists =
        !offlineMode && showUploaded && matchesNormalizedQuery(normalizedQuery, uploadedPlaylist.playlist.name)

    val albums = viewModel.albums.collectAsState()
    val artist = viewModel.artists.collectAsState()
    val songs = viewModel.songs.collectAsState()
    val playlist = viewModel.playlists.collectAsState()
    val uploadedSongs by viewModel.uploadedSongs.collectAsState()
    val downloadedAlbums by viewModel.downloadedAlbums.collectAsState()
    val localSongs by viewModel.localSongs.collectAsState()
    val libraryPlaylists = playlist.value.filterNot { item ->
        item.id == PlaylistEntity.LIKED_PLAYLIST_ID ||
            item.id == PlaylistEntity.WEEKLY_MOST_PLAYLIST_ID ||
            item.id == PlaylistEntity.MONTHLY_MOST_PLAYLIST_ID
    }
    val downloadedPlaylists = libraryPlaylists.filter { it.id in downloadedPlaylistIds }
    val libraryTrackItems = (songs.value + localSongs).distinctBy { it.id }
    val offlineTrackItems = (downloadedSongs + cachedSongs + localSongs).distinctBy { it.id }
    val categoryArtworks = mapOf(
        "library_playlists" to (
            libraryPlaylists.mapNotNull { it.thumbnails.firstOrNull() }
            ).distinct().take(2),
        "library_playlists_offline" to downloadedPlaylists.mapNotNull { it.thumbnails.firstOrNull() }.distinct().take(2),
        "library_albums" to albums.value.map { it.album.thumbnailUrl }.distinct().take(2),
        "library_artists" to artist.value.map { it.artist.thumbnailUrl }.distinct().take(2),
        "library_songs" to libraryTrackItems.map { it.song.thumbnailUrl }.distinct().take(2),
        "library_songs_local" to localSongs.map { it.song.thumbnailUrl }.distinct().take(2),
        "library_albums_offline" to downloadedAlbums.map { it.album.thumbnailUrl }.distinct().take(2),
        "library_songs_offline" to offlineTrackItems.map { it.song.thumbnailUrl }.distinct().take(2),
        "auto_playlist/uploaded" to uploadedSongs.map { it.song.thumbnailUrl }.distinct().take(2),
    )
    val categoryCounts = mapOf(
        "library_playlists" to libraryPlaylists.size,
        "library_playlists_offline" to downloadedPlaylists.size,
        "library_albums" to albums.value.size,
        "library_artists" to artist.value.size,
        "library_songs" to maxOf(libraryTrackItems.size, likedSongCount ?: 0),
        "library_songs_local" to localSongs.size,
        "library_albums_offline" to downloadedAlbums.size,
        "library_songs_offline" to offlineTrackItems.size,
        "auto_playlist/uploaded" to uploadedSongs.size,
    )
    val locale = LocalLocale.current.platformLocale
    val collator = remember(locale) {
        Collator.getInstance(locale).apply {
            strength = Collator.PRIMARY
        }
    }
    val base = if (!isLibraryFilter) {
        downloadedAlbums
    } else {
        val likedEntry = if (lastLikedDate != null) listOf(likedPlaylist) else emptyList()
        albums.value + artist.value + playlist.value.filterNot { playlist ->
            playlist.id == PlaylistEntity.WEEKLY_MOST_PLAYLIST_ID ||
                playlist.id == PlaylistEntity.MONTHLY_MOST_PLAYLIST_ID
        } + likedEntry
    }
    var allItems = when (sortType) {
        MixSortType.CREATE_DATE -> {
            base.sortedBy { item ->
                when (item) {
                    is Album -> item.album.bookmarkedAt.toJavaLocalDateTime()
                    is Artist -> item.artist.bookmarkedAt.toJavaLocalDateTime()
                    is Playlist -> item.playlist.createdAt.toJavaLocalDateTime()
                    is Song -> item.song.dateDownload.toJavaLocalDateTime() ?: item.song.inLibrary.toJavaLocalDateTime() ?: LocalDateTime.now()
                }
            }
        }
        MixSortType.NAME -> {
            base.sortedWith(
                compareBy(collator) { item ->
                    when (item) {
                        is Album -> item.album.title
                        is Artist -> item.artist.name
                        is Playlist -> item.playlist.name
                        is Song -> item.song.title
                    }
                },
            )
        }
        MixSortType.LAST_UPDATED -> {
            base.sortedBy { item ->
                when (item) {
                    is Album -> item.album.lastUpdateTime.toJavaLocalDateTime()
                    is Artist -> item.artist.lastUpdateTime.toJavaLocalDateTime()
                    is Playlist -> item.playlist.lastUpdateTime.toJavaLocalDateTime()
                    is Song -> item.song.dateDownload.toJavaLocalDateTime() ?: item.song.inLibrary.toJavaLocalDateTime() ?: LocalDateTime.now()
                }
            }
        }
    }.reversed(sortDescending)

    val searchableItems = if (normalizedQuery.isBlank()) allItems else {
        allItems + if (isLibraryFilter) songs.value else downloadedSongs
    }

    val filteredItems = remember(searchableItems, normalizedQuery, collator) {
        val matchedItems =
            searchableItems.filter { item ->
                when (item) {
                    is Song -> {
                        val artistNames = item.orderedArtists.map { it.name }.toTypedArray()
                        matchesNormalizedQuery(normalizedQuery, item.song.title, item.song.albumName, *artistNames)
                    }

                    is Album -> {
                        val artistNames = item.artists.map { it.name }.toTypedArray()
                        matchesNormalizedQuery(normalizedQuery, item.album.title, *artistNames)
                    }

                    is Artist -> matchesNormalizedQuery(normalizedQuery, item.artist.name)
                    is Playlist -> matchesNormalizedQuery(normalizedQuery, item.playlist.name)
                }
            }

        if (normalizedQuery.isBlank()) {
            val distinct = matchedItems.distinctBy { it.id }
            val (pinned, rest) = distinct.partition { it is Playlist && it.playlist.id == PlaylistEntity.LIKED_PLAYLIST_ID }
            pinned + rest
        } else {
            matchedItems
                .sortedWith { first, second ->
                    val firstPriority =
                        when (first) {
                            is Playlist -> 0
                            is Song -> 1
                            is Artist -> 2
                            is Album -> 3
                        }
                    val secondPriority =
                        when (second) {
                            is Playlist -> 0
                            is Song -> 1
                            is Artist -> 2
                            is Album -> 3
                        }

                    if (firstPriority != secondPriority) {
                        firstPriority.compareTo(secondPriority)
                    } else {
                        val firstName =
                            when (first) {
                                is Playlist -> first.playlist.name
                                is Song -> first.song.title
                                is Artist -> first.artist.name
                                is Album -> first.album.title
                            }
                        val secondName =
                            when (second) {
                                is Playlist -> second.playlist.name
                                is Song -> second.song.title
                                is Artist -> second.artist.name
                                is Album -> second.album.title
                            }
                        collator.compare(firstName, secondName)
                    }
                }
                .distinctBy { it.id }
        }
    }

    val hasRecentItems = filteredItems.isNotEmpty() || showTopPlaylists || showUploadedPlaylists

    val coroutineScope = rememberCoroutineScope()

    val lazyGridState = rememberLazyGridState()
    val lazyListState = rememberLazyListState()
    val reducedMotion = rememberReducedMotion()
    val backStackEntry = LocalViewModelStoreOwner.current as? NavBackStackEntry
    val scrollToTop =
        backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

    val scrollLibraryRootToTop = backStackEntry?.savedStateHandle
        ?.getStateFlow("scrollLibraryRootToTop", false)?.collectAsState()
    LaunchedEffect(scrollToTop?.value, scrollLibraryRootToTop?.value) {
        if (scrollToTop?.value == true || scrollLibraryRootToTop?.value == true) {
            if (reducedMotion) {
                if (isListView) lazyListState.scrollToItem(0) else lazyGridState.scrollToItem(0)
            } else {
                if (isListView) lazyListState.animateScrollToItem(0) else lazyGridState.animateScrollToItem(0)
            }
            backStackEntry.savedStateHandle.set("scrollToTop", false)
            backStackEntry.savedStateHandle.set("scrollLibraryRootToTop", false)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.updateSearchQuery("")
        if (ytmSync) {
            withContext(Dispatchers.IO) {
                viewModel.syncAllLibrary()
            }
        }
    }

    val pageMenuSections = if (offlineMode) emptyList() else listOf(
        listOf(
            LibraryPageMenuAction(
                label = stringResource(R.string.filter_library),
                icon = if (isLibraryFilter) R.drawable.bookmark_filled else R.drawable.bookmark_outlined,
                selected = isLibraryFilter,
                onClick = { if (!offlineMode) libraryFilter.value = true },
            ),
            LibraryPageMenuAction(
                label = stringResource(R.string.filter_downloaded),
                icon = R.drawable.track_downloaded,
                selected = !isLibraryFilter,
                onClick = { if (!offlineMode) libraryFilter.value = false },
            ),
        ),
    )

    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainer = Color.Black,
            surfaceContainerHigh = Color(0xFF202020),
            secondary = Color.White,
            tertiary = Color.White,
            onBackground = Color.White,
            onSurface = Color.White,
            onSurfaceVariant = Color.White,
            onPrimaryContainer = Color.White,
            onSecondaryContainer = Color.White,
        ),
    ) {
    CompositionLocalProvider(LocalContentColor provides Color.White) {
    Scaffold(
        modifier = Modifier,
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
    ) { paddingValues ->
        Box(
            modifier = Modifier.fillMaxSize(),
        ) {
            CompositionLocalProvider(LocalItemHorizontalPadding provides false) {
                if (isListView) {
                    IridePageLayout(
                        titleRes = if (isLibraryFilter) R.string.filter_library else R.string.filter_downloaded,
                        state = lazyListState,
                        pageTransitionKey = isLibraryFilter,
                        menuSections = pageMenuSections,
                        showTopBar = offlineMode,
                        actions = { accountAction() },
                        reducedMotion = reducedMotion,
                        contentHorizontalPadding = 20.dp,
                        bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding(),
                    ) {
                        item(key = "categories") {
                            CategoriesContent(
                                navController = navController,
                                showLibraryPlaylists = libraryPlaylists.isNotEmpty(),
                                showLibraryAlbums = albums.value.isNotEmpty(),
                                showLibraryArtists = artist.value.isNotEmpty(),
                                showLibrarySongs = songs.value.isNotEmpty() || localSongs.isNotEmpty() || (likedSongCount ?: 0) > 0,
                                showUploads = !offlineMode && uploadedSongs.isNotEmpty(),
                                showLocalSongs = localSongs.isNotEmpty(),
                                showDownloadedPlaylists = downloadedPlaylists.isNotEmpty(),
                                showDownloadedAlbums = downloadedAlbums.isNotEmpty(),
                                showDownloadedSongs = downloadedSongs.isNotEmpty() ||
                                    localSongs.isNotEmpty() || cachedSongs.isNotEmpty(),
                                isOffline = !isLibraryFilter,
                                onSelectCategory = onSelectCategory,
                                useIrideStyle = true,
                                artworkByRoute = categoryArtworks,
                                countByRoute = categoryCounts,
                            )
                        }
                        if (normalizedQuery.isBlank() && hasRecentItems) {
                            item(key = "recently_added_label", contentType = CONTENT_TYPE_HEADER) {
                                LibrarySectionLabel(
                                    text = if (isOffline && downloadedSongs.isEmpty() &&
                                        localSongs.isEmpty() && cachedSongs.isEmpty()
                                    ) {
                                        stringResource(R.string.download_songs_to_see_recent)
                                    } else {
                                        stringResource(if (isLibraryFilter) R.string.recently_added else R.string.recently_downloaded)
                                    },
                                    modifier = Modifier.padding(top = 20.dp),
                                    useHomeTitleFont = true,
                                )
                            }
                        }
                        if (isImportSyncing && !hasRecentItems && normalizedQuery.isBlank()) {
                            item(key = "library_sync_in_progress") { LibrarySyncInProgress() }
                        } else if (!hasRecentItems && normalizedQuery.isBlank() && searchQuery.isBlank()) {
                            item(key = "library_empty_state") {
                                LibraryEmptyState(
                                    title = stringResource(R.string.library_empty_home_title),
                                    text = stringResource(R.string.library_empty_home),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 480.dp),
                                )
                            }
                        }
                        if (showTopPlaylists) item(key = "TopPlaylist") {
                            PlaylistListItem(
                                playlist = topPlaylist,
                                autoPlaylist = true,
                                showSubtitle = showItemSubtitles,
                                modifier = Modifier.fillMaxWidth().clickable { navController.navigate("top_playlist/$topSize") },
                            )
                        }
                        if (showUploadedPlaylists) item(key = "uploadedPlaylist") {
                            PlaylistListItem(
                                playlist = uploadedPlaylist,
                                autoPlaylist = true,
                                showSubtitle = showItemSubtitles,
                                modifier = Modifier.fillMaxWidth().clickable { navController.navigate("auto_playlist/uploaded?offline=$isOffline") },
                            )
                        }
                        listItems(filteredItems) { item ->
                            when (item) {
                                is Playlist -> {
                                    if (item.id == PlaylistEntity.LIKED_PLAYLIST_ID) {
                                        PlaylistListItem(
                                            playlist = item,
                                            autoPlaylist = true,
                                            showSubtitle = showItemSubtitles,
                                            modifier = Modifier.fillMaxWidth().clickable { navController.navigate("auto_playlist/liked?offline=$isOffline") },
                                        )
                                    } else {
                                        LibraryPlaylistListItem(
                                            navController = navController,
                                            menuState = menuState,
                                            coroutineScope = coroutineScope,
                                            playlist = item,
                                            showSubtitle = showItemSubtitles,
                                        )
                                    }
                                }
                                is Album -> LibraryAlbumListItem(
                                    navController = navController,
                                    menuState = menuState,
                                    album = item,
                                    isOffline = isOffline,
                                    isActive = item.id == mediaMetadata?.album?.id,
                                    isPlaying = isPlaying,
                                    showSubtitle = showItemSubtitles,
                                )
                                is Artist -> LibraryArtistListItem(
                                    navController = navController,
                                    menuState = menuState,
                                    coroutineScope = coroutineScope,
                                    artist = item,
                                    showSubtitle = showItemSubtitles,
                                )
                                is Song -> {
                                    val onClick: () -> Unit = {
                                        if (item.id == mediaMetadata?.id) {
                                            playerConnection?.togglePlayPause()
                                        } else {
                                            val filteredSongs = filteredItems.filterIsInstance<Song>()
                                            playerConnection?.playQueue(
                                                ListQueue(
                                                    sourceRoute = "library",
                                                    title = queueSearchedSongsStr,
                                                    items = filteredSongs.map { it.toMediaItem() },
                                                    startIndex = filteredSongs.indexOfFirst { it.id == item.id },
                                                ),
                                            )
                                        }
                                    }
                                    SongListItem(
                                        song = item,
                                        isActive = item.id == mediaMetadata?.id,
                                        isPlaying = isPlaying,
                                        showSubtitle = showItemSubtitles,
                                        modifier = Modifier.fillMaxWidth().irideFolioCombinedClickable(
                                            explicitTrack = item.song.explicit,
                                            onClick = onClick,
                                            onLongClick = {
                                                menuState.show(anchored = true) {
                                                    SongMenu(
                                                        originalSong = item,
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
                        if (filteredItems.isEmpty() && !showTopPlaylists && !showUploadedPlaylists &&
                            searchQuery.isNotBlank()
                        ) item(key = "empty_search_result") {
                            LibrarySearchEmptyPlaceholder()
                        }
                    }
                } else {
                IridePageLayout(
                    titleRes = if (isLibraryFilter) R.string.filter_library else R.string.filter_downloaded,
                    state = lazyGridState,
                    pageTransitionKey = isLibraryFilter,
                    menuSections = pageMenuSections,
                    showTopBar = offlineMode,
                    actions = { accountAction() },
                    reducedMotion = reducedMotion,
                    columns = when {
                        !isLibraryFilter -> GridCells.Fixed(2)
                        viewType == LibraryViewType.GRID_WIDE -> GridCells.Fixed(3)
                        else -> GridCells.Adaptive(
                            minSize = GridThumbnailHeight + if (gridItemSize == GridItemSize.BIG) 24.dp else (-24).dp,
                        )
                    },
                    bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "categories", span = { GridItemSpan(maxLineSpan) }) {
                        CategoriesContent(
                            navController = navController,
                            showLibraryPlaylists = libraryPlaylists.isNotEmpty(),
                            showLibraryAlbums = albums.value.isNotEmpty(),
                            showLibraryArtists = artist.value.isNotEmpty(),
                            showLibrarySongs = songs.value.isNotEmpty() || localSongs.isNotEmpty() || (likedSongCount ?: 0) > 0,
                            showUploads = !offlineMode && uploadedSongs.isNotEmpty(),
                            showLocalSongs = localSongs.isNotEmpty(),
                            showDownloadedPlaylists = downloadedPlaylists.isNotEmpty(),
                            showDownloadedAlbums = downloadedAlbums.isNotEmpty(),
                                showDownloadedSongs = downloadedSongs.isNotEmpty() ||
                                    localSongs.isNotEmpty() || cachedSongs.isNotEmpty(),
                            isOffline = !isLibraryFilter,
                            onSelectCategory = onSelectCategory,
                            useIrideStyle = true,
                            artworkByRoute = categoryArtworks,
                            countByRoute = categoryCounts,
                            modifier = Modifier.then(
                                        if (isImportSyncing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                        else Modifier.animateItem(placementSpec = IrideMotion.PlacementSpec),
                                    ),
                        )
                    }

                    if (normalizedQuery.isBlank() && hasRecentItems) {
                        item(
                            key = "recently_added_label",
                            span = { GridItemSpan(maxLineSpan) },
                            contentType = CONTENT_TYPE_HEADER,
                        ) {
                            LibrarySectionLabel(
                            text = if (isOffline && downloadedSongs.isEmpty() &&
                                    localSongs.isEmpty() && cachedSongs.isEmpty()
                                ) {
                                    stringResource(R.string.download_songs_to_see_recent)
                                } else if (isLibraryFilter) {
                                    stringResource(R.string.recently_added)
                                } else {
                                    stringResource(R.string.recently_downloaded)
                                },
                                modifier = Modifier
                                    .padding(top = 20.dp)
                                    .then(
                                        if (isImportSyncing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                        else Modifier.animateItem(placementSpec = IrideMotion.PlacementSpec),
                                    )
                                    .revealMask(rememberSectionEnter("recently_added_label", revealedSections)),
                                useHomeTitleFont = true,
                            )
                        }
                    }

                    if (isImportSyncing && !hasRecentItems && normalizedQuery.isBlank()) {
                        item(key = "library_sync_in_progress", span = { GridItemSpan(maxLineSpan) }) {
                            LibrarySyncInProgress()
                        }
                    } else if (!hasRecentItems && normalizedQuery.isBlank() && searchQuery.isBlank()) {
                        item(key = "library_empty_state", span = { GridItemSpan(maxLineSpan) }) {
                            LibraryEmptyState(
                                title = stringResource(R.string.library_empty_home_title),
                                text = stringResource(R.string.library_empty_home),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 480.dp),
                            )
                        }
                    }
                    if (showTopPlaylists) {
                        item(key = "TopPlaylist", contentType = { CONTENT_TYPE_PLAYLIST }) {
                            Box(
                                modifier = Modifier
                                    .padding(bottom = contentGutter)
                                    .irideEnter(rememberSectionEnter("TopPlaylist", revealedSections)),
                            ) {
                                if (isListView) {
                                    PlaylistListItem(
                                        playlist = topPlaylist,
                                        autoPlaylist = true,
                                        showSubtitle = showItemSubtitles,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { navController.navigate("top_playlist/$topSize") }
                                            .then(
                                                if (isImportSyncing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                                else Modifier.animateItem(placementSpec = IrideMotion.PlacementSpec),
                                            ),
                                    )
                                } else {
                                    PlaylistGridItem(
                                        playlist = topPlaylist,
                                        fillMaxWidth = true,
                                        autoPlaylist = true,
                                        showSubtitle = showItemSubtitles,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .irideFolioCombinedClickable(
                                                onClick = { navController.navigate("top_playlist/$topSize") },
                                            )
                                            .then(
                                                if (isImportSyncing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                                else Modifier.animateItem(placementSpec = IrideMotion.PlacementSpec),
                                            ),
                                    )
                                }
                            }
                        }
                    }

                    if (showUploadedPlaylists) {
                        item(key = "uploadedPlaylist", contentType = { CONTENT_TYPE_PLAYLIST }) {
                            Box(
                                modifier = Modifier
                                    .padding(bottom = contentGutter)
                                    .irideEnter(rememberSectionEnter("uploadedPlaylist", revealedSections)),
                            ) {
                                if (isListView) {
                                    PlaylistListItem(
                                        playlist = uploadedPlaylist,
                                        autoPlaylist = true,
                                        showSubtitle = showItemSubtitles,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { navController.navigate("auto_playlist/uploaded?offline=$isOffline") }
                                            .then(
                                                if (isImportSyncing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                                else Modifier.animateItem(placementSpec = IrideMotion.PlacementSpec),
                                            ),
                                    )
                                } else {
                                    PlaylistGridItem(
                                        playlist = uploadedPlaylist,
                                        fillMaxWidth = true,
                                        autoPlaylist = true,
                                        showSubtitle = showItemSubtitles,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { navController.navigate("auto_playlist/uploaded?offline=$isOffline") }
                                            .then(
                                                if (isImportSyncing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                                else Modifier.animateItem(placementSpec = IrideMotion.PlacementSpec),
                                            ),
                                    )
                                }
                            }
                        }
                    }

                    items(
                        items = filteredItems,
                        contentType = { CONTENT_TYPE_PLAYLIST },
                    ) { item ->
                        Box(modifier = Modifier.padding(bottom = contentGutter)) {
                            when (item) {
                                is Playlist -> {
                                    if (isListView) {
                                        if (item.id == PlaylistEntity.LIKED_PLAYLIST_ID && !likedPlaylistLoaded) {
                                            LibraryRowLoadingItem()
                                        } else if (item.id == PlaylistEntity.LIKED_PLAYLIST_ID) {
                                            PlaylistListItem(
                                                playlist = item,
                                                autoPlaylist = true,
                                                showSubtitle = showItemSubtitles,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { navController.navigate("auto_playlist/liked?offline=$isOffline") }
                                                    .then(
                                                        if (isImportSyncing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                                        else Modifier.animateItem(placementSpec = IrideMotion.PlacementSpec),
                                                    ),
                                            )
                                        } else {
                                            LibraryPlaylistListItem(
                                                navController = navController,
                                                menuState = menuState,
                                                coroutineScope = coroutineScope,
                                                playlist = item,
                                                showSubtitle = showItemSubtitles,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .then(
                                                        if (isImportSyncing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                                        else Modifier.animateItem(placementSpec = IrideMotion.PlacementSpec),
                                                    ),
                                            )
                                        }
                                    } else {
                                if (item.id == PlaylistEntity.LIKED_PLAYLIST_ID && !likedPlaylistLoaded) {
                                    LibraryGridLoadingItem()
                                } else PlaylistGridItem(
                                            playlist = item,
                                            fillMaxWidth = true,
                                            autoPlaylist = item.id == PlaylistEntity.LIKED_PLAYLIST_ID,
                                            showSubtitle = showItemSubtitles,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .irideFolioCombinedClickable(
                                                    onClick = {
                                                        if (item.id == PlaylistEntity.LIKED_PLAYLIST_ID) {
                                                            navController.navigate("auto_playlist/liked?offline=$isOffline")
                                                        } else if (!item.playlist.isEditable && item.songCount == 0 &&
                                                            item.playlist.browseId != null
                                                        ) {
                                                            navController.navigate("online_playlist/${item.playlist.browseId}?offline=$isOffline")
                                                        } else {
                                                            navController.navigate("local_playlist/${item.id}?offline=$isOffline")
                                                        }
                                                    },
                                                    onLongClick = {
                                                        if (item.id != PlaylistEntity.LIKED_PLAYLIST_ID) {
                                                            menuState.show(anchored = true) {
                                                                PlaylistMenu(
                                                                    playlist = item,
                                                                    coroutineScope = coroutineScope,
                                                                    onDismiss = menuState::dismiss,
                                                                )
                                                            }
                                                        }
                                                    },
                                                )
                                                .then(
                                                    if (isImportSyncing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                                    else Modifier.animateItem(placementSpec = IrideMotion.PlacementSpec),
                                                ),
                                        )
                                    }
                                }

                                is Song -> {
                                    val onClick: () -> Unit = {
                                        if (item.id == mediaMetadata?.id) {
                                            playerConnection?.togglePlayPause()
                                        } else {
                                            val filteredSongs = filteredItems.filterIsInstance<Song>()
                                            playerConnection?.playQueue(
                                                ListQueue(
                                                    sourceRoute = "library",
                                                    title = queueSearchedSongsStr,
                                                    items = filteredSongs.map { it.toMediaItem() },
                                                    startIndex = filteredSongs.indexOfFirst { it.id == item.id },
                                                ),
                                            )
                                        }
                                    }
                                    val onLongClick = {
                                        menuState.show(anchored = true) {
                                            SongMenu(
                                                originalSong = item,
                                                navController = navController,
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    }
                                    if (isListView) {
                                        CompositionLocalProvider(LocalItemHorizontalPadding provides true) {
                                            SongListItem(
                                                song = item,
                                                isActive = item.id == mediaMetadata?.id,
                                                isPlaying = isPlaying,
                                                showSubtitle = showItemSubtitles,
                                                showLikedIcon = true,
                                                showDivider = true,
                                                hairlineBorder = false,
                                                softBorder = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .irideFolioCombinedClickable(explicitTrack = item.song.explicit, onClick = onClick, onLongClick = onLongClick)
                                                    .then(
                                                        if (isImportSyncing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                                        else Modifier.animateItem(placementSpec = IrideMotion.PlacementSpec),
                                                    ),
                                            )
                                        }
                                    } else {
                                        SongGridItem(
                                            song = item,
                                            isActive = item.id == mediaMetadata?.id,
                                            isPlaying = isPlaying,
                                            showLikedIcon = false,
                                            fillMaxWidth = true,
                                            showSubtitle = showItemSubtitles,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .irideFolioCombinedClickable(explicitTrack = item.song.explicit, onClick = onClick, onLongClick = onLongClick)
                                                .then(
                                                    if (isImportSyncing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                                    else Modifier.animateItem(placementSpec = IrideMotion.PlacementSpec),
                                                ),
                                        )
                                    }
                                }

                                is Album -> {
                                    if (isListView) {
                                        LibraryAlbumListItem(
                                            navController = navController,
                                            menuState = menuState,
                                            album = item,
                                            isActive = item.id == mediaMetadata?.album?.id,
                                            isPlaying = isPlaying,
                                            showSubtitle = showItemSubtitles,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(
                                                    if (isImportSyncing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                                    else Modifier.animateItem(placementSpec = IrideMotion.PlacementSpec),
                                                ),
                                        )
                                    } else {
                                        AlbumGridItem(
                                            album = item,
                                            showLikedIcon = false,
                                            isActive = item.id == mediaMetadata?.album?.id,
                                            isPlaying = isPlaying,
                                            coroutineScope = coroutineScope,
                                            fillMaxWidth = true,
                                            showSubtitle = showItemSubtitles,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .irideFolioCombinedClickable(
                                                    onClick = { navController.navigate("album/${item.id}?offline=$isOffline") },
                                                    onLongClick = {
                                                        menuState.show(anchored = true) {
                                                            AlbumMenu(
                                                                originalAlbum = item,
                                                                navController = navController,
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                        }
                                                    },
                                                )
                                                .then(
                                                    if (isImportSyncing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                                    else Modifier.animateItem(placementSpec = IrideMotion.PlacementSpec),
                                                ),
                                        )
                                    }
                                }

                                is Artist -> {
                                    if (!isListView) {
                                        ArtistGridItem(
                                            artist = item,
                                            showLikedIcon = false,
                                            fillMaxWidth = true,
                                            showSubtitle = showItemSubtitles,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .irideFolioCombinedClickable(
                                                    onClick = { navController.navigate("artist/${item.id}") },
                                                    onLongClick = {
                                                        menuState.show(anchored = true) {
                                                            ArtistMenu(
                                                                originalArtist = item,
                                                                coroutineScope = coroutineScope,
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                        }
                                                    },
                                                )
                                                .then(
                                                    if (isImportSyncing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                                    else Modifier.animateItem(placementSpec = IrideMotion.PlacementSpec),
                                                ),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (
                        filteredItems.isEmpty() &&
                        !showTopPlaylists &&
                        !showUploadedPlaylists &&
                        searchQuery.isNotBlank()
                    ) {
                        item(
                            key = "empty_search_result",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            LibrarySearchEmptyPlaceholder(
                                modifier = Modifier
                                    .then(
                                        if (isImportSyncing) Modifier.animateItem(fadeOutSpec = null, placementSpec = null)
                                        else Modifier.animateItem(placementSpec = IrideMotion.PlacementSpec),
                                    )
                                    .irideEnter(rememberEnterProgress(play = true, durationMillis = IrideMotion.Short)),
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
}

private data class CategoryItem(
    val label: String,
    val icon: Int,
    val route: String,
    val count: Int,
    val artworkUrls: List<String?>,
    val roundCovers: Boolean = false,
)

@Composable
private fun CategoriesContent(
    navController: NavController,
    showLibraryPlaylists: Boolean,
    showLibraryAlbums: Boolean,
    showLibraryArtists: Boolean,
    showLibrarySongs: Boolean,
    showUploads: Boolean,
    showLocalSongs: Boolean,
    showDownloadedPlaylists: Boolean,
    showDownloadedAlbums: Boolean,
    showDownloadedSongs: Boolean,
    isOffline: Boolean,
    onSelectCategory: ((LibraryCategory, Boolean) -> Unit)? = null,
    useIrideStyle: Boolean = false,
    artworkByRoute: Map<String, List<String?>> = emptyMap(),
    countByRoute: Map<String, Int> = emptyMap(),
    modifier: Modifier = Modifier,
) {
    val albumsStr = stringResource(R.string.albums)
    val artistsStr = stringResource(R.string.artists)
    val playlistsStr = stringResource(R.string.playlists)
    val allTracksStr = stringResource(R.string.all_tracks)
    val localSongsStr = stringResource(R.string.local_songs)
    val uploadedStr = stringResource(R.string.filter_uploaded)

    val categoryItem: (String, Int, String) -> CategoryItem = { label, icon, route ->
        CategoryItem(
            label = label,
            icon = icon,
            route = route,
            count = countByRoute[route] ?: 0,
            artworkUrls = artworkByRoute[route].orEmpty(),
            roundCovers = route == "library_artists",
        )
    }
    val items = remember(isOffline, showLibraryPlaylists, showLibraryAlbums, showLibraryArtists, showLibrarySongs, showUploads, showLocalSongs, showDownloadedPlaylists, showDownloadedAlbums, showDownloadedSongs, albumsStr, artistsStr, playlistsStr, allTracksStr, localSongsStr, uploadedStr, artworkByRoute, countByRoute) {
        buildList {
            val playlistsRoute = if (isOffline) "library_playlists_offline" else "library_playlists"
            val albumsRoute = if (isOffline) "library_albums_offline" else "library_albums"
            val songsRoute = if (isOffline) "library_songs_offline" else "library_songs"
            if (if (isOffline) showDownloadedPlaylists else showLibraryPlaylists) {
                add(categoryItem(playlistsStr, R.drawable.playlist_play, playlistsRoute))
            }
            if (if (isOffline) showDownloadedAlbums else showLibraryAlbums) {
                add(categoryItem(albumsStr, R.drawable.album, albumsRoute))
            }
            if (!isOffline && showLibraryArtists) {
                add(categoryItem(artistsStr, R.drawable.artist, "library_artists"))
            }
            if (if (isOffline) showDownloadedSongs || showLocalSongs else showLibrarySongs) {
                add(categoryItem(allTracksStr, if (isOffline) R.drawable.track_downloaded else R.drawable.music_note, songsRoute))
            }
            if (!isOffline && showLocalSongs) {
                add(categoryItem(localSongsStr, R.drawable.library_music_outlined, "library_songs_local"))
            }
            if (isOffline && showUploads) {
                add(categoryItem(uploadedStr, R.drawable.upload, "auto_playlist/uploaded"))
            }
        }
    }

    fun openCategory(item: CategoryItem) {
        val destination = when (item.route) {
            "library_playlists", "library_playlists_offline" -> LibraryCategory.PLAYLISTS
            "library_albums", "library_albums_offline" -> LibraryCategory.ALBUMS
            "library_artists", "library_artists_offline" -> LibraryCategory.ARTISTS
            "library_songs", "library_songs_offline" -> LibraryCategory.SONGS
            "library_songs_local" -> LibraryCategory.LOCAL_SONGS
            "cache_playlist/cached" -> LibraryCategory.CACHE
            else -> null
        }
        if (destination != null && onSelectCategory != null) {
            onSelectCategory(destination, isOffline && destination != LibraryCategory.LOCAL_SONGS)
        } else {
            navController.navigate(item.route)
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { item ->
                    LibraryCategoryCard(
                        item = item,
                        useIrideStyle = useIrideStyle,
                        modifier = Modifier.weight(1f),
                        onClick = { openCategory(item) },
                    )
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LibraryCategoryCard(
    item: CategoryItem,
    useIrideStyle: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .height(92.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.fillSubtle)
            .clickable(onClick = onClick),
    ) {
        LibraryCategoryCoverStack(
            covers = item.artworkUrls,
            icon = item.icon,
            round = item.roundCovers,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 8.dp, y = 8.dp),
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.66f)
                .padding(start = 12.dp, top = 9.dp, end = 8.dp),
        ) {
            Text(
                text = item.label,
                style = if (useIrideStyle) {
                    MaterialTheme.typography.labelLarge.copy(
                        fontFamily = IBMPlexMonoFontFamily,
                        fontSize = 16.sp,
                        letterSpacing = 0.2.sp,
                    )
                } else {
                    MaterialTheme.typography.bodyLarge
                },
                fontWeight = if (useIrideStyle) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.count.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = if (useIrideStyle) IBMPlexMonoFontFamily else MaterialTheme.typography.headlineMedium.fontFamily,
                    fontSize = 37.sp,
                    lineHeight = 39.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.2).sp,
                ),
                color = MaterialTheme.colorScheme.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
        }
        IrideCategoryArrow(Modifier.align(Alignment.TopEnd).padding(8.dp))
    }
}

@Composable
private fun LibraryCategoryCoverStack(
    covers: List<String?>,
    icon: Int,
    round: Boolean,
    modifier: Modifier = Modifier,
) {
    val shown = remember(covers) { covers.filterNotNull().distinct().take(2) }
    val tile = 54.dp
    val coverShape = if (round) CircleShape else RoundedCornerShape(11.dp)

    Box(modifier = modifier.size(width = tile * 1.55f, height = tile)) {
        val back = shown.getOrNull(1)
        if (back != null) {
            AsyncImage(
                model = back,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(tile)
                    .clip(coverShape)
                    .then(if (round) Modifier else Modifier.rotate(-9f))
                    .alpha(0.56f),
            )
        }
        val front = shown.firstOrNull()
        if (front != null) {
            AsyncImage(
                model = front,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(tile)
                    .clip(coverShape)
                    .then(if (round) Modifier else Modifier.rotate(7f)),
            )
        } else {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.textPrimary.copy(alpha = 0.16f),
                modifier = Modifier.align(Alignment.CenterEnd).size(44.dp),
            )
        }
    }
}
