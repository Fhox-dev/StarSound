/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.search

import com.metrolist.music.db.entities.GeneratedPlaylist
import com.metrolist.music.discovery.WelcomeGenre
import com.metrolist.music.discovery.welcomeFirst

import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.ui.component.isExplicitSong
import com.metrolist.music.ui.component.starSoundFolioCombinedClickable
import com.metrolist.music.ui.component.navigateSearchSection
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavController
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.YouTube.SearchFilter.Companion.FILTER_ALBUM
import com.metrolist.innertube.YouTube.SearchFilter.Companion.FILTER_ARTIST
import com.metrolist.innertube.YouTube.SearchFilter.Companion.FILTER_COMMUNITY_PLAYLIST
import com.metrolist.innertube.YouTube.SearchFilter.Companion.FILTER_EPISODE
import com.metrolist.innertube.YouTube.SearchFilter.Companion.FILTER_FEATURED_PLAYLIST
import com.metrolist.innertube.YouTube.SearchFilter.Companion.FILTER_PODCAST
import com.metrolist.innertube.YouTube.SearchFilter.Companion.FILTER_PROFILE
import com.metrolist.innertube.YouTube.SearchFilter.Companion.FILTER_SONG
import com.metrolist.innertube.YouTube.SearchFilter.Companion.FILTER_VIDEO
import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.EpisodeItem
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.models.PodcastItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.WatchEndpoint
import com.metrolist.innertube.models.YTItem
import com.metrolist.innertube.utils.YouTubeUrlParser
import com.metrolist.music.LocalDatabase
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.ListThumbnailSize
import com.metrolist.music.constants.MiniPlayerBottomSpacing
import com.metrolist.music.constants.MiniPlayerHeight
import com.metrolist.music.constants.NavigationBarHeight
import com.metrolist.music.constants.PauseSearchHistoryKey
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.playback.queues.YouTubeQueue
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.component.EmptyPlaceholder
import com.metrolist.music.ui.component.IridePageLayout
import com.metrolist.music.ui.component.StarSoundFolio
import com.metrolist.music.ui.component.StarSoundFolioFilter
import com.metrolist.music.ui.component.StarSoundFolioSection
import com.metrolist.music.ui.component.StarSoundFolioSectionSkeleton
import com.metrolist.music.ui.component.StarSoundFolioSectionEntranceOrder
import com.metrolist.music.ui.component.LocalFolioSectionEntranceOrder
import com.metrolist.music.ui.component.FolioEffect
import com.metrolist.music.ui.component.LocalFolioSectionEffect
import com.metrolist.music.ui.component.LocalFolioSectionFastReveal
import com.metrolist.music.ui.component.LocalArtworkContentColor
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.rememberStarSoundFolioFlingBehavior
import com.metrolist.music.ui.component.rubberBandOverscroll
import androidx.compose.foundation.gestures.Orientation
import com.metrolist.music.ui.component.LibraryPageMenuAction
import com.metrolist.music.ui.component.LocalItemHorizontalPadding
import com.metrolist.music.ui.component.LocalLibraryTextColor
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.NavigationTitle
import com.metrolist.music.ui.component.YouTubeGridItem
import com.metrolist.music.ui.component.YouTubeListItem
import com.metrolist.music.ui.component.TrackOverflowIcon
import com.metrolist.music.ui.menu.YouTubeAlbumMenu
import com.metrolist.music.ui.menu.YouTubeArtistMenu
import com.metrolist.music.ui.menu.YouTubePlaylistMenu
import com.metrolist.music.ui.menu.YouTubeSongMenu
import com.metrolist.music.utils.recordSearchHistoryOpen
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.OnlineSearchViewModel
import java.net.URLDecoder
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

internal fun PlaylistItem.searchPlaylistRoute() =
    if (WelcomeGenre.fromId(id) != null) AppRoutes.localPlaylist(id) else AppRoutes.onlinePlaylist(id)

private fun filterSectionTitleRes(filter: YouTube.SearchFilter): Int =
    when (filter) {
        FILTER_SONG -> R.string.filter_songs
        FILTER_VIDEO -> R.string.filter_videos
        FILTER_ALBUM -> R.string.filter_albums
        FILTER_ARTIST -> R.string.filter_artists
        FILTER_COMMUNITY_PLAYLIST -> R.string.filter_community_playlists
        FILTER_FEATURED_PLAYLIST -> R.string.filter_featured_playlists
        FILTER_PODCAST -> R.string.filter_podcasts
        FILTER_EPISODE -> R.string.filter_episodes
        FILTER_PROFILE -> R.string.filter_profiles
        else -> R.string.filter_all
    }

private enum class SearchCategory(val label: Int, val sections: List<YouTube.SearchFilter>) {
    Discovery(R.string.filter_discovery, emptyList()),
    All(R.string.filter_all, emptyList()),
    Songs(R.string.filter_songs, listOf(FILTER_SONG)),
    Artists(R.string.filter_artists, listOf(FILTER_ARTIST)),
    Albums(R.string.filter_albums, listOf(FILTER_ALBUM)),
    Playlists(R.string.filter_playlists, listOf(FILTER_COMMUNITY_PLAYLIST, FILTER_FEATURED_PLAYLIST));

    fun accepts(item: YTItem): Boolean = when (this) {
        Discovery -> false
        All -> true
        Songs -> item is SongItem && !item.isVideoSong && !item.isEpisode
        Artists -> item is ArtistItem && !item.isProfile
        Albums -> item is AlbumItem
        Playlists -> item is PlaylistItem
    }
}

@Composable
internal fun YTItem.searchSubtitle(): String? = when (this) {
    is AlbumItem -> {
        val artist = artists.orEmpty().take(2).joinToString { it.name }
        if (artist.isBlank()) stringResource(R.string.album)
        else "$artist · ${stringResource(R.string.album)}"
    }
    is PlaylistItem -> if (WelcomeGenre.fromId(id) != null) {
        "StarSound · ${stringResource(R.string.search_result_playlist)}"
    } else {
        stringResource(R.string.search_result_playlist)
    }
    is ArtistItem -> stringResource(if (isProfile) R.string.search_result_profile else R.string.search_result_artist)
    is PodcastItem -> stringResource(R.string.search_result_podcast)
    is EpisodeItem -> stringResource(R.string.search_result_episode)
    is SongItem -> if (isVideoSong) stringResource(R.string.search_result_video) else null
}

@Composable
private fun SearchFilters(
    categories: List<SearchCategory>,
    selected: SearchCategory,
    onSelect: (SearchCategory) -> Unit,
) {
    LazyRow(
        modifier = searchResultBackPullModifier().selectableGroup(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        flingBehavior = rememberStarSoundFolioFlingBehavior(),
    ) {
        items(categories, key = { it.name }) { category ->
            StarSoundFolioFilter(
                label = stringResource(category.label),
                selected = category == selected,
                onClick = { onSelect(category) },
            )
        }
    }
}

@Composable
internal fun SearchSectionTitle(title: String, useIrideStyle: Boolean) {
    NavigationTitle(
        title = title,
        modifier = Modifier.semantics { heading() },
        useIrideStyle = useIrideStyle,
        prominentTitle = true,
        showDivider = false,
        topPadding = 28.dp,
        bottomPadding = 12.dp,
    )
}

@Composable
internal fun SearchResultsStyle(featured: Boolean = false, content: @Composable () -> Unit) {
    val secondary = Color.White.copy(alpha = 0.68f)
    val typography = MaterialTheme.typography
    MaterialTheme(
        typography = typography.copy(
            bodyLarge = typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 22.sp),
            bodyMedium = typography.bodyMedium.copy(
                fontSize = if (featured) 20.sp else 16.sp,
                lineHeight = if (featured) 25.sp else 21.sp,
            ),
            bodySmall = typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
        ),
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = Color.White,
            secondary = secondary,
            tertiary = Color.White,
            onSurface = Color.White,
            onSurfaceVariant = secondary,
        ),
    ) {
        CompositionLocalProvider(
            LocalArtworkContentColor provides Color.White,
            LocalContentColor provides Color.White,
            LocalLibraryTextColor provides secondary,
            content = content,
        )
    }
}

@Composable
fun OnlineSearchResult(
    navController: NavController,
    viewModel: OnlineSearchViewModel = hiltViewModel(),
    pureBlack: Boolean = false,
    savedStateHandle: SavedStateHandle? = null,
) {
    val encodedQuery = navController.currentBackStackEntry?.arguments?.getString("query").orEmpty()
    val decodedQuery = remember(encodedQuery) {
        runCatching { URLDecoder.decode(encodedQuery, "UTF-8") }.getOrDefault(encodedQuery)
    }
    SearchScreen(
        navController = navController,
        pureBlack = pureBlack,
        savedStateHandle = savedStateHandle ?: navController.currentBackStackEntry?.savedStateHandle ?: return,
        initialQuery = decodedQuery,
        onlineSearchResultViewModel = viewModel,
    )
}

/** Original Smart Search results shared by the search tab and the query route. */
@Composable
fun OnlineSearchResultsBody(
    navController: NavController,
    viewModel: OnlineSearchViewModel,
    pureBlack: Boolean,
    useIrideStyle: Boolean,
    isSearchFocused: Boolean,
    queryText: String,
    onQueryChange: (TextFieldValue) -> Unit,
    onSearch: (String) -> Unit,
    onDismissSuggestions: () -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    onScrollChanged: (Boolean) -> Unit = {},
    pageMenuSections: List<List<LibraryPageMenuAction>> = emptyList(),
    lazyListState: LazyListState = rememberLazyListState(),
    submittedQuery: String = queryText,
) {
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val database = LocalDatabase.current
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    var lastScrollResetQuery by rememberSaveable { mutableStateOf<String?>(null) }
    var lastScrollResetRevision by rememberSaveable { mutableIntStateOf(Int.MIN_VALUE) }
    LaunchedEffect(lazyListState) {
        snapshotFlow { lazyListState.firstVisibleItemIndex > 0 }.collect(onScrollChanged)
    }
    val pauseSearchHistory by rememberPreference(PauseSearchHistoryKey, defaultValue = false)

    val searchQuery = submittedQuery.trim()
    val isUrlQuery = remember(searchQuery) { YouTubeUrlParser.parse(searchQuery) != null }
    LaunchedEffect(searchQuery, isUrlQuery) {
        if (isUrlQuery) return@LaunchedEffect
        if (searchQuery != viewModel.query) viewModel.search(searchQuery)
        viewModel.loadSmartSearch()
    }
    LaunchedEffect(viewModel.query, viewModel.searchRevision) {
        if (lastScrollResetQuery == viewModel.query &&
            lastScrollResetRevision == viewModel.searchRevision
        ) return@LaunchedEffect
        lazyListState.scrollToItem(0)
        lastScrollResetQuery = viewModel.query
        lastScrollResetRevision = viewModel.searchRevision
    }
    fun itemMenu(item: YTItem): (() -> Unit)? {
        if (item is PlaylistItem && WelcomeGenre.fromId(item.id) != null) return null
        return {
            menuState.show(
                anchored = true,
            ) {
                when (item) {
                    is SongItem ->
                        YouTubeSongMenu(
                            song = item,
                            navController = navController,
                            onDismiss = menuState::dismiss,
                        )
                    is AlbumItem ->
                        YouTubeAlbumMenu(
                            albumItem = item,
                            navController = navController,
                            onDismiss = menuState::dismiss,
                        )
                    is ArtistItem ->
                        YouTubeArtistMenu(artist = item, onDismiss = menuState::dismiss)
                    is PlaylistItem ->
                        YouTubePlaylistMenu(
                            playlist = item,
                            coroutineScope = coroutineScope,
                            onDismiss = menuState::dismiss,
                        )
                    is PodcastItem ->
                        YouTubePlaylistMenu(
                            playlist = item.asPlaylistItem(),
                            coroutineScope = coroutineScope,
                            onDismiss = menuState::dismiss,
                        )
                    is EpisodeItem ->
                        YouTubeSongMenu(
                            song = item.asSongItem(),
                            navController = navController,
                            onDismiss = menuState::dismiss,
                        )
                }
            }
        }
    }
    val ytItemContent: @Composable (YTItem, Boolean) -> Unit = { item, featured ->
        val artworkInset = IrideDesignTokens.ListThumbnailPadding
        val verticalPadding = if (featured) 12.dp else 5.dp
        val longClick = itemMenu(item)
        CompositionLocalProvider(LocalItemHorizontalPadding provides false) {
            YouTubeListItem(
                item = item,
                subtitleOverride = item.searchSubtitle(),
                badges = {
                    if (item is PlaylistItem && WelcomeGenre.fromId(item.id) != null) {
                        Image(
                            painter = painterResource(R.drawable.ic_starsound_verified),
                            contentDescription = stringResource(R.string.playlist_verified),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                },
                thumbnailSize = if (featured) 84.dp else ListThumbnailSize,
                titleMaxLines = 2,
                isActive =
                    when (item) {
                        is SongItem -> mediaMetadata?.id == item.id
                        is AlbumItem -> mediaMetadata?.album?.id == item.id
                        is EpisodeItem -> mediaMetadata?.id == item.id
                        else -> false
                    },
                isPlaying = isPlaying,
                isSwipeable = item is SongItem,
                showDivider = false,
                trailingContent = {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        if (item is ArtistItem || item is AlbumItem || item is PlaylistItem) {
                            Icon(
                                painter = painterResource(R.drawable.arrow_forward),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp).rotate(-45f),
                            )
                        } else {
                            IconButton(onClick = requireNotNull(longClick)) {
                                TrackOverflowIcon()
                            }
                        }
                    }
                },
                modifier =
                    Modifier.starSoundFolioCombinedClickable(
                            explicitTrack = item.isExplicitSong(),
                            onClick = {
                                    if (!pauseSearchHistory) {
                                        coroutineScope.launch {
                                            database.recordSearchHistoryOpen(viewModel.query, item)
                                        }
                                    }
                                when (item) {
                                    is SongItem -> {
                                        if (item.isVideoSong)
                                            playerConnection.videoPlayback.playSearchResultVideo(item.toMediaMetadata(), "search")
                                        else if (item.id == mediaMetadata?.id)
                                            playerConnection.togglePlayPause()
                                        else
                                            playerConnection.playQueue(
                                                YouTubeQueue(
                                                    WatchEndpoint(videoId = item.id),
                                                    item.toMediaMetadata(),
                                                )
                                            )
                                    }
                                    is AlbumItem -> navController.navigateSearchSection(AppRoutes.album(item.id))
                                    is ArtistItem -> navController.navigateSearchSection(AppRoutes.artist(item.id), simpleMotion = false)
                                    is PlaylistItem ->
                                        navController.navigateSearchSection(item.searchPlaylistRoute(), simpleMotion = false)
                                    is PodcastItem ->
                                        navController.navigate(AppRoutes.onlinePodcast(item.id))
                                    is EpisodeItem -> {
                                        if (item.id == mediaMetadata?.id)
                                            playerConnection.togglePlayPause()
                                        else
                                            playerConnection.playQueue(
                                                YouTubeQueue(
                                                    WatchEndpoint(videoId = item.id),
                                                    item.toMediaMetadata(),
                                                )
                                            )
                                    }
                                }
                            },
                            onLongClick = longClick,
                        ).padding(
                            start = (if (featured) 16.dp else 20.dp) - artworkInset,
                            end = if (featured) 12.dp else 20.dp,
                            top = verticalPadding,
                            bottom = verticalPadding,
                        ),
            )
        }
    }

    val searchResultRow: @Composable (List<YTItem>) -> Unit = { rowItems ->
        val orderedItems = rememberSearchRowItems(rowItems) { it.id }
        val rowState = rememberLazyListState()
        val overscan = LocalSearchResultBackPull.current != null
        CompositionLocalProvider(LocalItemHorizontalPadding provides false) {
        LazyRow(
            state = rowState,
            flingBehavior = rememberStarSoundFolioFlingBehavior(),
            overscrollEffect = null,
            modifier = (if (overscan) Modifier.searchBackRowOverscan() else Modifier)
                .rubberBandOverscroll(Orientation.Horizontal, rowState),
            contentPadding = PaddingValues(horizontal = 20.dp + if (overscan) SearchBackRowOverscan else 0.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(
                items = orderedItems,
                key = { it.id },
            ) { rowItem ->
                val isAlbum = rowItem is AlbumItem
                val isVideo = rowItem is SongItem && rowItem.isVideoSong
                YouTubeGridItem(
                    item = rowItem,
                    subtitleOverride = rowItem.searchSubtitle(),
                    badges = if (rowItem is PlaylistItem && WelcomeGenre.fromId(rowItem.id) != null) {
                        {
                            Image(
                                painter = painterResource(R.drawable.ic_starsound_verified),
                                contentDescription = stringResource(R.string.playlist_verified),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else null,
                    isActive =
                        when (rowItem) {
                            is SongItem -> mediaMetadata?.id == rowItem.id
                            is AlbumItem -> mediaMetadata?.album?.id == rowItem.id
                            is EpisodeItem -> mediaMetadata?.id == rowItem.id
                            else -> false
                        },
                    isPlaying = isPlaying,
                    coroutineScope = coroutineScope,
                    thumbnailRatio = if (isVideo) 16f / 9f else 1f,
                    thumbnailCornerRadius = if (isVideo) 8.dp else 3.dp,
                    size =
                        when {
                            isAlbum -> 180.dp
                            isVideo -> 110.dp
                            else -> 148.dp
                        },
                    modifier =
                        Modifier.starSoundFolioCombinedClickable(
                                explicitTrack = rowItem.isExplicitSong(),
                                onClick = {
                                    if (!pauseSearchHistory) {
                                        coroutineScope.launch {
                                            database.recordSearchHistoryOpen(viewModel.query, rowItem)
                                        }
                                    }
                                    when (rowItem) {
                                        is SongItem -> {
                                            if (rowItem.isVideoSong)
                                                playerConnection.videoPlayback.playSearchResultVideo(rowItem.toMediaMetadata(), "search")
                                            else if (rowItem.id == mediaMetadata?.id)
                                                playerConnection.togglePlayPause()
                                            else
                                                playerConnection.playQueue(
                                                    YouTubeQueue(
                                                        WatchEndpoint(videoId = rowItem.id),
                                                        rowItem.toMediaMetadata(),
                                                    )
                                                )
                                        }
                                        is AlbumItem ->
                                            navController.navigateSearchSection(AppRoutes.album(rowItem.id), simpleMotion = false)
                                        is ArtistItem ->
                                            navController.navigateSearchSection(AppRoutes.artist(rowItem.id), simpleMotion = false)
                                        is PlaylistItem ->
                                            navController.navigateSearchSection(rowItem.searchPlaylistRoute(), simpleMotion = false)
                                        is PodcastItem ->
                                            navController.navigate(AppRoutes.onlinePodcast(rowItem.id))
                                        is EpisodeItem -> {
                                            if (rowItem.id == mediaMetadata?.id)
                                                playerConnection.togglePlayPause()
                                            else
                                                playerConnection.playQueue(
                                                    YouTubeQueue(
                                                        WatchEndpoint(videoId = rowItem.id),
                                                        rowItem.toMediaMetadata(),
                                                    )
                                                )
                                        }
                                    }
                                },
                                onLongClick = itemMenu(rowItem),
                            ),
                )
            }
        }
        }
    }

    val presentedSections = remember { mutableSetOf<String>() }
    val entranceOrder = remember { StarSoundFolioSectionEntranceOrder() }
    val revision = "${viewModel.query}:${viewModel.searchRevision}"
    val rap = GeneratedPlaylist.GENRE_DISCOVERY_ENABLED && searchQuery.equals("Rap", ignoreCase = true)
    var selectedCategory by rememberSaveable(searchQuery) {
        mutableStateOf(if (rap) SearchCategory.Discovery else SearchCategory.All)
    }
    val order = viewModel.smartSearchOrder
    val welcome = remember(searchQuery) { WelcomeGenre.forQuery(searchQuery)?.asPlaylistItem() }
    val top = welcomeFirst(welcome, viewModel.topResult?.items.orEmpty())
    val categories = SearchCategory.entries.filter { category ->
        (rap && category == SearchCategory.Discovery) || category == SearchCategory.All || category.sections.any { it in order }
    }
    val category = selectedCategory.takeIf { it in categories } ?: SearchCategory.All
    val sections = if (category == SearchCategory.All) order else category.sections.filter { it in order }
    // Include promoted results, which are omitted from the section pages.
    val candidates = (top + sections.flatMap(viewModel::sectionItems)).filter(category::accepts).distinctBy { it.id }
    val resultsListContent: LazyListScope.() -> Unit = content@{
        if (rap || (viewModel.query == searchQuery && (order.isNotEmpty() || top.isNotEmpty()))) {
            item(key = "search_filters_$revision") {
                SearchResultsStyle {
                    SearchFilters(categories, category) { selectedCategory = it }
                }
            }

            if (category == SearchCategory.Discovery) {
                item(key = "rap_discovery_$revision") {
                    SearchResultsStyle { RapDiscoveryRows(navController, useIrideStyle) }
                }
                if (header == null) item(key = "bottom_spacer") {
                    Spacer(Modifier.height(MiniPlayerHeight + MiniPlayerBottomSpacing + NavigationBarHeight))
                }
                return@content
            }
            val showAll = category == SearchCategory.All
            val ranked = when {
                !showAll -> candidates
                // welcomeFirst puts the official genre playlist before the four matches.
                welcome != null -> candidates.filterIsInstance<PlaylistItem>().take(5)
                // Generic text searches must not turn the Matches list into playlist results.
                else -> top.filterNot { it is PlaylistItem }
            }
            val loading = sections.any { viewModel.viewStateMap[it.value] == null }
            val primary = ranked.firstOrNull()
            if (primary != null) {
                item(key = "smart_top") {
                    SearchResultsStyle(featured = true) {
                        StarSoundFolioSection(
                            sectionKey = "search:top",
                            presentedSections = presentedSections,
                            artwork = listOf(primary.thumbnail),
                            modifier = searchResultBackPullModifier(travelScale = 1.12f),
                        ) {
                            SearchSectionTitle(stringResource(R.string.search_top_result), useIrideStyle)
                            Box(
                                Modifier.padding(horizontal = 20.dp)
                                    .clip(StarSoundFolio.ControlsShape)
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)),
                            ) {
                                key(primary.id) { ytItemContent(primary, true) }
                            }
                        }
                    }
                }
                if (ranked.size > 1) {
                    item(key = "search_matches") {
                        SearchResultsStyle {
                            Box(searchResultBackPullModifier()) {
                                SearchSectionTitle(stringResource(R.string.search_matches), useIrideStyle)
                            }
                        }
                    }
                    items(ranked.drop(1), key = { "match_${it.id}" }) { match ->
                        SearchResultsStyle {
                            Box(searchResultBackPullModifier()) { ytItemContent(match, false) }
                        }
                    }
                }
            } else if (loading) {
                item { StarSoundFolioSectionSkeleton(148.dp, songs = true, songRows = 5) }
            } else if (!showAll || order.all { viewModel.sectionItems(it).isEmpty() }) {
                item { SearchResultsStyle { EmptyPlaceholder(R.drawable.search, stringResource(R.string.no_results_found)) } }
            }

            val showFollowingSections = showAll && (welcome != null || top.size >= MAIN_SEARCH_RESULT_LIMIT ||
                viewModel.viewStateMap[FILTER_SONG.value] != null)
            if (showFollowingSections) order.filter { it != FILTER_SONG }.forEach { sectionFilter ->
                val page = viewModel.viewStateMap[sectionFilter.value]
                val discovery = viewModel.songDiscovery
                val sectionItems = welcomeFirst(
                    welcome.takeIf { sectionFilter == FILTER_FEATURED_PLAYLIST },
                    viewModel.sectionItems(sectionFilter),
                )
                if (page != null && sectionItems.isEmpty()) return@forEach
                val titleRes = when {
                    sectionFilter == FILTER_ARTIST && discovery != null -> R.string.search_similar_artists
                    sectionFilter == FILTER_ALBUM && discovery != null -> R.string.search_albums_to_explore
                    sectionFilter == FILTER_COMMUNITY_PLAYLIST && discovery != null -> R.string.search_playlists_to_explore
                    else -> filterSectionTitleRes(sectionFilter)
                }
                item(key = "smart_section_$revision:${sectionFilter.value}") {
                    SearchResultsStyle {
                        StarSoundFolioSection(
                            sectionKey = "search:${sectionFilter.value}",
                            ready = sectionItems.isNotEmpty(), presentedSections = presentedSections,
                            artwork = sectionItems.take(4).map { it.thumbnail },
                            placeholder = { StarSoundFolioSectionSkeleton(if (sectionFilter == FILTER_ALBUM) 180.dp else 148.dp) },
                            modifier = searchResultBackPullModifier(),
                        ) {
                            SearchSectionTitle(stringResource(titleRes), useIrideStyle)
                            searchResultRow(sectionItems)
                        }
                    }
                }
            }
        } else {
            item { StarSoundFolioSectionSkeleton(148.dp, songs = true, songRows = 5) }
        }
        if (header == null) item(key = "bottom_spacer") {
            Spacer(Modifier.height(MiniPlayerHeight + MiniPlayerBottomSpacing + NavigationBarHeight))
        }
    }

    CompositionLocalProvider(
        LocalFolioSectionFastReveal provides true,
        LocalFolioSectionEffect provides FolioEffect.Search,
        LocalFolioSectionEntranceOrder provides entranceOrder,
    ) {
    if (header != null && searchQuery.isNotBlank()) {
        IridePageLayout(
            titleRes = R.string.search,
            state = lazyListState,
            showTopBar = true,
            showTopScrim = true,
            contentTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                if (gestureNavigationEnabled()) StarSoundFolio.TitleTopSpacing else StarSoundFolio.TitleAfterControls,
            contentHorizontalPadding = 0.dp,
            bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding(),
            modifier = modifier,
            menuSections = pageMenuSections,
        ) {
            item(key = "search_header") { header() }
            resultsListContent()
        }
    } else if (header != null) {
        OnlineSearchScreen(
            query = submittedQuery, onQueryChange = onQueryChange, navController = navController,
            onSearch = onSearch, onDismiss = onDismissSuggestions, pureBlack = pureBlack,
            isFocused = isSearchFocused, header = header, pageMenuSections = pageMenuSections,
            lazyListState = lazyListState,
        )
    } else if (searchQuery.isEmpty() || isUrlQuery) {
        OnlineSearchScreen(
            query = queryText,
            onQueryChange = onQueryChange,
            navController = navController,
            onSearch = onSearch,
            onDismiss = onDismissSuggestions,
            pureBlack = pureBlack,
            pageMenuSections = pageMenuSections,
        )
    } else {
        IridePageLayout(
            titleRes = R.string.search,
            state = lazyListState,
            modifier = modifier,
            bottomPadding =
                LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding(),
            menuSections = pageMenuSections,
        ) {
            resultsListContent()
        }
    }
    }
}
