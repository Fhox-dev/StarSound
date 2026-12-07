/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.search

import com.metrolist.music.ui.component.CollectionExpansionKind
import com.metrolist.music.ui.component.PlaylistArtwork
import com.metrolist.music.ui.component.rememberCollectionExpansionTile
import com.metrolist.music.ui.component.rememberArtistPortraitTile

import androidx.compose.foundation.shape.CircleShape

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.metrolist.music.ui.component.irideFolioCombinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import com.metrolist.music.ui.theme.CollectionArtworkShape
import com.metrolist.music.ui.theme.FolioShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.EpisodeItem
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.models.PodcastItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.YTItem
import com.metrolist.innertube.models.WatchEndpoint
import com.metrolist.music.LocalDatabase
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.ListThumbnailSize
import com.metrolist.music.constants.MainTopGradientKey
import com.metrolist.music.constants.PauseSearchHistoryKey
import com.metrolist.music.constants.SuggestionItemHeight
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.playback.queues.YouTubeQueue
import com.metrolist.music.ui.component.IridePageLayout
import com.metrolist.music.ui.component.IrideFolio
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.LibraryListPage
import com.metrolist.music.ui.component.LocalArtworkBackgroundColor
import com.metrolist.music.ui.component.LibraryPageMenuAction
import com.metrolist.music.ui.component.SongMenuIconButton
import com.metrolist.music.ui.component.TrackOverflowIcon
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.YouTubeListItem
import com.metrolist.music.ui.menu.YouTubeAlbumMenu
import com.metrolist.music.ui.menu.YouTubeArtistMenu
import com.metrolist.music.ui.menu.YouTubePlaylistMenu
import com.metrolist.music.ui.menu.YouTubeSongMenu
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.fillSubtle
import com.metrolist.music.ui.theme.strokeCard
import com.metrolist.music.ui.theme.strokeHairline
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.ui.theme.textTertiary
import com.metrolist.music.ui.utils.resize
import com.metrolist.music.utils.recordSearchHistoryOpen
import com.metrolist.music.utils.recordArtistSearchHistoryOpen
import com.metrolist.music.utils.distinctSearchHistoryEntries
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.OnlineSearchSuggestionViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalComposeUiApi::class,
    ExperimentalMaterial3Api::class,
    FlowPreview::class,
)
@Composable
fun OnlineSearchScreen(
    query: String,
    onQueryChange: (TextFieldValue) -> Unit,
    navController: NavController,
    onSearch: (String) -> Unit,
    onDismiss: () -> Unit,
    pureBlack: Boolean,
    isFocused: Boolean = false,
    header: (@Composable () -> Unit)? = null,
    resultsContent: LazyListScope.() -> Unit = {},
    onScrollChanged: (Boolean) -> Unit = {},
    pageMenuSections: List<List<LibraryPageMenuAction>> = emptyList(),
    lazyListState: LazyListState = rememberLazyListState(),
    viewModel: OnlineSearchSuggestionViewModel? = null,
) {
    val database = LocalDatabase.current
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val coroutineScope = rememberCoroutineScope()

    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val suggestionModel = if (header == null) viewModel ?: hiltViewModel() else null
    val viewState = suggestionModel?.viewState?.collectAsState()?.value
        ?: remember { com.metrolist.music.viewmodels.SearchSuggestionViewState() }

    val searchGenres = remember { SearchGenrePersonalization.featured }
    val genreModules = remember(searchGenres) {
        searchGenres.chunked(7).filter { it.size == 7 }
    }

    val mainTopGradient by rememberPreference(MainTopGradientKey, defaultValue = true)
    val pauseSearchHistory by rememberPreference(PauseSearchHistoryKey, defaultValue = false)

    LaunchedEffect(lazyListState) {
        snapshotFlow { lazyListState.firstVisibleItemIndex > 0 }.collect(onScrollChanged)
    }

    LaunchedEffect(query, suggestionModel) {
        val model = suggestionModel ?: return@LaunchedEffect
        snapshotFlow { query }
            .debounce(300L)
            .collectLatest {
                model.query.value = it
            }
    }

    val suggestionContent: LazyListScope.() -> Unit = {
        if (header != null) {
            item(key = "search_header") { header() }
        }
        if (query.isNotEmpty() && !viewState.isUrlQuery) {
            resultsContent()
        } else if (query.isEmpty() && !isFocused) {
            if (header != null) {
                item(key = "search_genre_header_spacing") {
                    Spacer(Modifier.height(5.dp))
                }
            }
            genreModules.forEachIndexed { moduleIndex, module ->
                item(key = "search_genre_mosaic_$moduleIndex") {
                    SearchGenreMosaicModule(
                        genres = module,
                        onGenreClick = { genre ->
                            onQueryChange(
                                TextFieldValue(genre.name, TextRange(genre.name.length))
                            )
                            onSearch(genre.name)
                        },
                    )
                }
            }
        } else {

            if (viewState.isUrlQuery && viewState.parsedUrlItem != null) {
                item(key = "parsed_url_header") {
                    Column(
                        modifier =
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.parsed_from_link),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                }

                item(key = "parsed_url_item") {
                    val item = viewState.parsedUrlItem!!
                    YouTubeListItem(
                        item = item,
                        isActive =
                            when (item) {
                                is SongItem -> mediaMetadata?.id == item.id
                                is AlbumItem -> mediaMetadata?.album?.id == item.id
                                is EpisodeItem -> mediaMetadata?.id == item.id
                                else -> false
                            },
                        isPlaying = isPlaying,
                        trailingContent = {
                            SongMenuIconButton(
                                onClick = {
                                    menuState.show(
                                        anchored = true,
                                    ) {
                                        when (item) {
                                            is SongItem -> {
                                                YouTubeSongMenu(
                                                    song = item,
                                                    navController = navController,
                                                    onDismiss = {
                                                        menuState.dismiss()
                                                        onDismiss()
                                                    },
                                                )
                                            }

                                            is AlbumItem -> {
                                                YouTubeAlbumMenu(
                                                    albumItem = item,
                                                    navController = navController,
                                                    onDismiss = {
                                                        menuState.dismiss()
                                                        onDismiss()
                                                    },
                                                )
                                            }

                                            is ArtistItem -> {
                                                YouTubeArtistMenu(
                                                    artist = item,
                                                    onDismiss = {
                                                        menuState.dismiss()
                                                        onDismiss()
                                                    },
                                                )
                                            }

                                            is PlaylistItem -> {
                                                YouTubePlaylistMenu(
                                                    playlist = item,
                                                    coroutineScope = coroutineScope,
                                                    onDismiss = {
                                                        menuState.dismiss()
                                                        onDismiss()
                                                    },
                                                )
                                            }

                                            is PodcastItem -> {
                                                YouTubePlaylistMenu(
                                                    playlist = item.asPlaylistItem(),
                                                    coroutineScope = coroutineScope,
                                                    onDismiss = {
                                                        menuState.dismiss()
                                                        onDismiss()
                                                    },
                                                )
                                            }

                                            is EpisodeItem -> {
                                                YouTubeSongMenu(
                                                    song = item.asSongItem(),
                                                    navController = navController,
                                                    onDismiss = {
                                                        menuState.dismiss()
                                                        onDismiss()
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            ) {
                                TrackOverflowIcon()
                            }
                        },
                        modifier =
                            Modifier.irideFolioCombinedClickable(
                                    onClick = {
                                        if (!pauseSearchHistory)
                                            database.recordSearchHistoryOpen(query, item)
                                        when (item) {
                                            is SongItem -> {
                                                if (item.id == mediaMetadata?.id) {
                                                    playerConnection.togglePlayPause()
                                                } else {
                                                    playerConnection.playQueue(
                                                        YouTubeQueue.radio(item.toMediaMetadata())
                                                    )
                                                    onDismiss()
                                                }
                                            }

                                            is AlbumItem -> {
                                                navController.navigate("album/${item.id}")
                                                onDismiss()
                                            }

                                            is ArtistItem -> {
                                                navController.navigate("artist/${item.id}")
                                                onDismiss()
                                            }

                                            is PlaylistItem -> {
                                                navController.navigate("online_playlist/${item.id}")
                                                onDismiss()
                                            }

                                            is PodcastItem -> {
                                                navController.navigate("online_podcast/${item.id}")
                                                onDismiss()
                                            }

                                            is EpisodeItem -> {
                                                if (item.id == mediaMetadata?.id) {
                                                    playerConnection.togglePlayPause()
                                                } else {
                                                    playerConnection.playQueue(
                                                        YouTubeQueue.radio(item.toMediaMetadata())
                                                    )
                                                    onDismiss()
                                                }
                                            }
                                        }
                                    },
                                    onLongClick = {
                                        menuState.show(
                                            anchored = true,
                                        ) {
                                            when (item) {
                                                is SongItem -> {
                                                    YouTubeSongMenu(
                                                        song = item,
                                                        navController = navController,
                                                        onDismiss = {
                                                            menuState.dismiss()
                                                            onDismiss()
                                                        },
                                                    )
                                                }

                                                is AlbumItem -> {
                                                    YouTubeAlbumMenu(
                                                        albumItem = item,
                                                        navController = navController,
                                                        onDismiss = {
                                                            menuState.dismiss()
                                                            onDismiss()
                                                        },
                                                    )
                                                }

                                                is ArtistItem -> {
                                                    YouTubeArtistMenu(
                                                        artist = item,
                                                        onDismiss = {
                                                            menuState.dismiss()
                                                            onDismiss()
                                                        },
                                                    )
                                                }

                                                is PlaylistItem -> {
                                                    YouTubePlaylistMenu(
                                                        playlist = item,
                                                        coroutineScope = coroutineScope,
                                                        onDismiss = {
                                                            menuState.dismiss()
                                                            onDismiss()
                                                        },
                                                    )
                                                }

                                                is PodcastItem -> {
                                                    YouTubePlaylistMenu(
                                                        playlist = item.asPlaylistItem(),
                                                        coroutineScope = coroutineScope,
                                                        onDismiss = {
                                                            menuState.dismiss()
                                                            onDismiss()
                                                        },
                                                    )
                                                }

                                                is EpisodeItem -> {
                                                    YouTubeSongMenu(
                                                        song = item.asSongItem(),
                                                        navController = navController,
                                                        onDismiss = {
                                                            menuState.dismiss()
                                                            onDismiss()
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    },
                                )
                                .background(
                                    if (pureBlack) Color.Black
                                    else MaterialTheme.colorScheme.surface
                                )
                                .animateItem(),
                    )
                }

                item(key = "parsed_url_divider") {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.strokeHairline,
                        modifier = Modifier.padding(vertical = 8.dp).animateItem(),
                    )
                }
            }

            items(viewState.history.distinctSearchHistoryEntries(), key = { "history_${it.query}" }) { history ->
                val collectionTile = when {
                    history.itemId == null -> Modifier to Modifier
                    history.itemType == "album" -> rememberCollectionExpansionTile(
                        CollectionExpansionKind.Album, history.itemId,
                        artworkUrl = history.thumbnailUrl, title = history.title ?: history.query,
                    )
                    history.itemType == "playlist" -> rememberCollectionExpansionTile(
                        CollectionExpansionKind.Playlist, history.itemId,
                        artworkUrl = history.thumbnailUrl, title = history.title ?: history.query,
                    )
                    else -> Modifier to Modifier
                }
                SuggestionItem(
                    query = history.title ?: history.query,
                    online = false,
                    thumbnailUrl = history.thumbnailUrl,
                    isArtistThumbnail = history.itemType == "artist",
                    isCollectionThumbnail = history.itemType == "album",
                    playlistId = history.itemId.takeIf { history.itemType == "playlist" },
                    leadingIcon = when (history.itemType) {
                        "artist" -> R.drawable.artist
                        "album" -> R.drawable.album
                        "playlist" -> R.drawable.playlist_play
                        "song" -> R.drawable.music_note
                        else -> R.drawable.history
                    },
                    onClick = {
                        when (history.itemType) {
                            "song" -> {
                                if (history.itemId == mediaMetadata?.id) {
                                    playerConnection.togglePlayPause()
                                } else {
                                    playerConnection.playQueue(
                                        YouTubeQueue(WatchEndpoint(videoId = history.itemId!!))
                                    )
                                }
                                onDismiss()
                            }
                            "album" -> {
                                navController.navigate("album/${history.itemId}")
                                onDismiss()
                            }
                            "artist" -> {
                                val artistId = history.itemId
                                if (!artistId.isNullOrBlank()) {
                                    val artistName = history.title?.takeIf(String::isNotBlank) ?: history.query
                                    database.recordArtistSearchHistoryOpen(artistId, artistName, history.thumbnailUrl)
                                    onDismiss()
                                    onSearch(artistName)
                                    navController.navigate("artist/$artistId")
                                } else {
                                    onSearch(history.title ?: history.query)
                                    onDismiss()
                                }
                            }
                            "playlist" -> {
                                navController.navigate("online_playlist/${history.itemId}")
                                onDismiss()
                            }
                            else -> {
                                onSearch(history.query)
                                onDismiss()
                            }
                        }
                    },
                    onDelete = {
                        database.query {
                            delete(history)
                        }
                    },
                    onFillTextField = {
                        onQueryChange(
                            TextFieldValue(history.query, TextRange(history.query.length))
                        )
                    },
                    modifier = collectionTile.first.animateItem(),
                    thumbnailModifier = collectionTile.second,
                    pureBlack = pureBlack,
                    useIrideStyle = true,
                )
            }

            items(viewState.suggestions, key = { "suggestion_$it" }) { query ->
                SuggestionItem(
                    query = query,
                    online = true,
                    onClick = {
                        onSearch(query)
                        onDismiss()
                    },
                    onFillTextField = {
                        onQueryChange(TextFieldValue(query, TextRange(query.length)))
                    },
                    modifier = Modifier.animateItem(),
                    pureBlack = pureBlack,
                    useIrideStyle = true,
                )
            }

            if (
                viewState.items.isNotEmpty() &&
                    viewState.history.distinctSearchHistoryEntries().size + viewState.suggestions.size > 0
            ) {
                item(key = "search_divider") {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.strokeHairline,
                        modifier = Modifier.animateItem(),
                    )
                }
                item(key = "search_divider_spacer") {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            items(viewState.items, key = { "item_${it.id}" }) { item ->
                YouTubeListItem(
                    item = item,
                    isActive =
                        when (item) {
                            is SongItem -> mediaMetadata?.id == item.id
                            is AlbumItem -> mediaMetadata?.album?.id == item.id
                            is EpisodeItem -> mediaMetadata?.id == item.id
                            else -> false
                        },
                    isPlaying = isPlaying,
                    trailingContent = {
                        SongMenuIconButton(
                            onClick = {
                                menuState.show(
                                    anchored = true,
                                ) {
                                    when (item) {
                                        is SongItem -> {
                                            YouTubeSongMenu(
                                                song = item,
                                                navController = navController,
                                                onDismiss = {
                                                    menuState.dismiss()
                                                    onDismiss()
                                                },
                                            )
                                        }

                                        is AlbumItem -> {
                                            YouTubeAlbumMenu(
                                                albumItem = item,
                                                navController = navController,
                                                onDismiss = {
                                                    menuState.dismiss()
                                                    onDismiss()
                                                },
                                            )
                                        }

                                        is ArtistItem -> {
                                            YouTubeArtistMenu(
                                                artist = item,
                                                onDismiss = {
                                                    menuState.dismiss()
                                                    onDismiss()
                                                },
                                            )
                                        }

                                        is PlaylistItem -> {
                                            YouTubePlaylistMenu(
                                                playlist = item,
                                                coroutineScope = coroutineScope,
                                                onDismiss = {
                                                    menuState.dismiss()
                                                    onDismiss()
                                                },
                                            )
                                        }

                                        is PodcastItem -> {
                                            YouTubePlaylistMenu(
                                                playlist = item.asPlaylistItem(),
                                                coroutineScope = coroutineScope,
                                                onDismiss = {
                                                    menuState.dismiss()
                                                    onDismiss()
                                                },
                                            )
                                        }

                                        is EpisodeItem -> {
                                            YouTubeSongMenu(
                                                song = item.asSongItem(),
                                                navController = navController,
                                                onDismiss = {
                                                    menuState.dismiss()
                                                    onDismiss()
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        ) {
                            TrackOverflowIcon()
                        }
                    },
                    modifier =
                        Modifier.irideFolioCombinedClickable(
                                onClick = {
                                    if (!pauseSearchHistory)
                                        database.recordSearchHistoryOpen(query, item)
                                    when (item) {
                                        is SongItem -> {
                                            if (item.id == mediaMetadata?.id) {
                                                playerConnection.togglePlayPause()
                                            } else {
                                                playerConnection.playQueue(
                                                    YouTubeQueue.radio(item.toMediaMetadata())
                                                )
                                                onDismiss()
                                            }
                                        }

                                        is AlbumItem -> {
                                            navController.navigate("album/${item.id}")
                                            onDismiss()
                                        }

                                        is ArtistItem -> {
                                            navController.navigate("artist/${item.id}")
                                            onDismiss()
                                        }

                                        is PlaylistItem -> {
                                            navController.navigate("online_playlist/${item.id}")
                                            onDismiss()
                                        }

                                        is PodcastItem -> {
                                            navController.navigate("online_podcast/${item.id}")
                                            onDismiss()
                                        }

                                        is EpisodeItem -> {
                                            if (item.id == mediaMetadata?.id) {
                                                playerConnection.togglePlayPause()
                                            } else {
                                                playerConnection.playQueue(
                                                    YouTubeQueue.radio(item.toMediaMetadata())
                                                )
                                                onDismiss()
                                            }
                                        }
                                    }
                                },
                                onLongClick = {
                                    menuState.show(
                                        anchored = true,
                                    ) {
                                        when (item) {
                                            is SongItem -> {
                                                YouTubeSongMenu(
                                                    song = item,
                                                    navController = navController,
                                                    onDismiss = {
                                                        menuState.dismiss()
                                                        onDismiss()
                                                    },
                                                )
                                            }

                                            is AlbumItem -> {
                                                YouTubeAlbumMenu(
                                                    albumItem = item,
                                                    navController = navController,
                                                    onDismiss = {
                                                        menuState.dismiss()
                                                        onDismiss()
                                                    },
                                                )
                                            }

                                            is ArtistItem -> {
                                                YouTubeArtistMenu(
                                                    artist = item,
                                                    onDismiss = {
                                                        menuState.dismiss()
                                                        onDismiss()
                                                    },
                                                )
                                            }

                                            is PlaylistItem -> {
                                                YouTubePlaylistMenu(
                                                    playlist = item,
                                                    coroutineScope = coroutineScope,
                                                    onDismiss = {
                                                        menuState.dismiss()
                                                        onDismiss()
                                                    },
                                                )
                                            }

                                            is PodcastItem -> {
                                                YouTubePlaylistMenu(
                                                    playlist = item.asPlaylistItem(),
                                                    coroutineScope = coroutineScope,
                                                    onDismiss = {
                                                        menuState.dismiss()
                                                        onDismiss()
                                                    },
                                                )
                                            }

                                            is EpisodeItem -> {
                                                YouTubeSongMenu(
                                                    song = item.asSongItem(),
                                                    navController = navController,
                                                    onDismiss = {
                                                        menuState.dismiss()
                                                        onDismiss()
                                                    },
                                                )
                                            }
                                        }
                                    }
                                },
                            )
                            .background(
                                if (pureBlack) Color.Black else MaterialTheme.colorScheme.surface
                            )
                            .animateItem(),
                )
            }
        }

        if (header == null) {
            item(key = "pill_spacer") {
                Spacer(modifier = Modifier.height(136.dp))
            }
        }
    }
    val pageModifier =
        Modifier.fillMaxSize()
            .background(
                when {
                        header != null && LocalArtworkBackgroundColor.current != null -> Color.Transparent
                        pureBlack -> Color.Black
                        mainTopGradient -> Color.Transparent
                        else -> MaterialTheme.colorScheme.background
                }
            )
    if (header != null) {
        IridePageLayout(
            titleRes = R.string.search,
            state = lazyListState,
            showTopScrim = false,
            bottomPadding =
                LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding(),
            showTopBar = true,
            contentTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                if (gestureNavigationEnabled()) IrideFolio.TitleTopSpacing else IrideFolio.TitleAfterControls,
            modifier = pageModifier,
            contentHorizontalPadding = 0.dp,
            menuSections = pageMenuSections,
            content = suggestionContent,
        )
    } else {
        IridePageLayout(
            titleRes = R.string.search,
            state = lazyListState,
            showTopScrim = false,
            bottomPadding =
                LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding(),
            modifier = pageModifier,
            content = suggestionContent,
        )
    }
}

private object DiscoveryWeeklyPending

private val SearchGenreShortTile = 78.dp
private val SearchGenreSmallTile = 90.dp
private val SearchGenreMediumTile = 140.dp
private val SearchGenreTallTile = 190.dp
private val SearchGenreLargeTile = 264.dp

@Composable
private fun SearchGenreMosaicModule(
    genres: List<SearchGenre>,
    onGenreClick: (SearchGenre) -> Unit,
) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchGenreCard(
                genre = genres[4],
                onClick = { onGenreClick(genres[4]) },
                modifier = Modifier.fillMaxWidth().height(SearchGenreSmallTile),
            )
            SearchGenreCard(
                genre = genres[1],
                onClick = { onGenreClick(genres[1]) },
                modifier = Modifier.fillMaxWidth().height(SearchGenreLargeTile),
            )
            SearchGenreCard(
                genre = genres[2],
                onClick = { onGenreClick(genres[2]) },
                modifier = Modifier.fillMaxWidth().height(SearchGenreMediumTile),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchGenreCard(
                genre = genres[0],
                onClick = { onGenreClick(genres[0]) },
                modifier = Modifier.fillMaxWidth().height(SearchGenreTallTile),
            )
            SearchGenreCard(
                genre = genres[5],
                onClick = { onGenreClick(genres[5]) },
                modifier = Modifier.fillMaxWidth().height(SearchGenreShortTile),
            )
            SearchGenreCard(
                genre = genres[6],
                onClick = { onGenreClick(genres[6]) },
                modifier = Modifier.fillMaxWidth().height(SearchGenreShortTile),
            )
            SearchGenreCard(
                genre = genres[3],
                onClick = { onGenreClick(genres[3]) },
                modifier = Modifier.fillMaxWidth().height(SearchGenreMediumTile),
            )
        }
    }
}

@Composable
private fun SearchGenreCard(
    genre: SearchGenre,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val artwork = remember(genre.name) { searchGenreArtwork(genre.name) }
    BoxWithConstraints(
        contentAlignment = Alignment.BottomStart,
        modifier =
            modifier
                .clip(FolioShape(18.dp))
                .background(artwork?.background ?: MaterialTheme.colorScheme.fillSubtle)
                .clickable(onClick = onClick)
    ) {
        if (artwork != null) {
            Image(
                painter = painterResource(artwork.drawable),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier =
                    Modifier.align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(minOf(maxWidth * 0.8f, maxHeight * 0.74f))
                        .alpha(0.88f),
            )
            Box(
                modifier =
                    Modifier.align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(maxHeight * 0.62f)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.48f)),
                            ),
                        ),
            )
            SearchGenreCardAccents(genre)
        }
        Text(
            text = genre.name,
            style =
                MaterialTheme.typography.labelLarge.copy(
                    fontFamily = IBMPlexMonoFontFamily,
                    fontSize = 13.sp,
                    letterSpacing = (-0.1).sp,
                ),
            fontWeight = FontWeight.SemiBold,
            color = if (artwork != null) Color.White else MaterialTheme.colorScheme.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(12.dp),
        )
    }
}

private data class SearchGenreArtwork(
    val drawable: Int,
    val background: Color,
)

private fun searchGenreArtwork(name: String): SearchGenreArtwork? = when (name) {
    "Latin" -> SearchGenreArtwork(R.drawable.search_genre_maracas, Color(0xFFC64D32))
    "Jazz" -> SearchGenreArtwork(R.drawable.search_genre_sassofono, Color(0xFF305A80))
    "Reggae" -> SearchGenreArtwork(R.drawable.search_genre_berretto, Color(0xFF38754D))
    "Dance" -> SearchGenreArtwork(R.drawable.search_genre_disco_ball, Color(0xFF3766B5))
    "Rock" -> SearchGenreArtwork(R.drawable.search_genre_chitarra, Color(0xFF963B37))
    "Techno" -> SearchGenreArtwork(R.drawable.search_genre_batteria, Color(0xFF41478F))
    else -> null
}

@Composable
private fun SearchGenreCardAccents(genre: SearchGenre) {
    val accent = Color.White.copy(alpha = 0.72f)
    Box(Modifier.fillMaxSize()) {
        when (genre.name) {
            "Techno" -> {
                Text(
                    text = "✦",
                    color = accent,
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 9.dp),
                )
                Text(
                    text = "!",
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp).offset(x = (-16).dp),
                )
                Row(
                    modifier = Modifier.align(Alignment.TopStart).padding(start = 42.dp, top = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Box(Modifier.size(width = 11.dp, height = 3.dp).background(accent))
                    Box(Modifier.size(width = 6.dp, height = 3.dp).background(accent.copy(alpha = 0.55f)))
                    Box(Modifier.size(width = 3.dp, height = 3.dp).background(accent.copy(alpha = 0.4f)))
                }
            }
            "Dance" -> Text(
                text = "✦",
                color = accent,
                fontSize = 20.sp,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 14.dp),
            )
            "Rock" -> Row(
                modifier = Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                repeat(3) { index ->
                    Box(
                        Modifier.size(4.dp + index.dp)
                            .background(accent.copy(alpha = 0.7f - index * 0.14f), CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscoveryWeeklyCard(
    thumbnails: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useIrideStyle: Boolean = false,
    pendingLabel: String? = null,
) {
    val mosaicThumbnails = thumbnails.distinct().take(4)
    val height = if (useIrideStyle) 72.dp else 80.dp

    Box(
        modifier =
            modifier
                .height(height)
                .clip(FolioShape(18.dp))
                .background(
                    if (useIrideStyle) MaterialTheme.colorScheme.fillSubtle
                    else MaterialTheme.colorScheme.secondaryContainer
                )
                .then(
                    if (useIrideStyle) Modifier
                    else
                        Modifier.border(
                            1.dp,
                            MaterialTheme.colorScheme.strokeCard,
                            FolioShape(18.dp),
                        )
                )
                .clickable(onClick = onClick)
    ) {
        if (mosaicThumbnails.isNotEmpty()) {
            Box(
                modifier =
                    Modifier.matchParentSize()
                        .graphicsLayer(scaleX = 1.6f, scaleY = 1.6f)
                        .blur(height * 0.25f)
            ) {
                if (mosaicThumbnails.size == 1) {
                    AsyncImage(
                        model = mosaicThumbnails[0],
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Column(Modifier.fillMaxSize()) {
                        Row(Modifier.weight(1f).fillMaxWidth()) {
                            AsyncImage(
                                model = mosaicThumbnails.getOrElse(0) { mosaicThumbnails[0] },
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                            AsyncImage(
                                model = mosaicThumbnails.getOrElse(1) { mosaicThumbnails[0] },
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                        Row(Modifier.weight(1f).fillMaxWidth()) {
                            AsyncImage(
                                model = mosaicThumbnails.getOrElse(2) { mosaicThumbnails[0] },
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                            AsyncImage(
                                model = mosaicThumbnails.getOrElse(3) { mosaicThumbnails[0] },
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                }
            }
            Box(modifier = Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.45f)))
        }

        val onCardColor =
            if (mosaicThumbnails.isNotEmpty() || useIrideStyle) {
                Color.White
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            }

        if (pendingLabel != null) {
            CircularProgressIndicator(
                color = onCardColor.copy(alpha = 0.7f),
                strokeWidth = 2.dp,
                modifier =
                    Modifier.align(Alignment.Center).size(if (useIrideStyle) 18.dp else 22.dp),
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.language),
                contentDescription = null,
                tint =
                    onCardColor.copy(
                        alpha = if (mosaicThumbnails.isNotEmpty() || useIrideStyle) 0.9f else 1f
                    ),
                modifier =
                    Modifier.align(Alignment.Center)
                        .offset(x = 10.dp)
                        .size(if (useIrideStyle) 22.dp else 26.dp),
            )
        }

        Text(
            text = pendingLabel ?: stringResource(R.string.discovery_weekly),
            style =
                if (useIrideStyle) {
                    MaterialTheme.typography.labelLarge.copy(
                        fontFamily = IBMPlexMonoFontFamily,
                        fontSize = 13.sp,
                        letterSpacing = (-0.1).sp,
                    )
                } else {
                    MaterialTheme.typography.titleSmall
                },
            fontWeight = FontWeight.Bold,
            color = onCardColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
        )
    }
}

@Composable
fun SuggestionItem(
    modifier: Modifier = Modifier,
    query: String,
    online: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit = {},
    onFillTextField: () -> Unit,
    pureBlack: Boolean,
    useIrideStyle: Boolean = false,
    thumbnailUrl: String? = null,
    subtitle: String? = null,
    isArtistThumbnail: Boolean = false,
    isCollectionThumbnail: Boolean = false,
    playlistId: String? = null,
    searchItem: YTItem? = null,
    historyItemId: String? = null,
    historyItemType: String? = null,
    leadingIcon: Int = if (online) R.drawable.search else R.drawable.history,
    showDelete: Boolean = !online && !useIrideStyle,
    thumbnailModifier: Modifier = Modifier,
) {
    val artistItem = searchItem as? ArtistItem
    val transitionArtistId = artistItem?.id ?: historyItemId.takeIf { historyItemType == "artist" }
    val artistTile = if (transitionArtistId != null) {
        rememberArtistPortraitTile(
            artistId = transitionArtistId,
            name = artistItem?.title ?: query,
            url = artistItem?.thumbnail ?: thumbnailUrl,
            channelId = artistItem?.channelId,
            externalEnabled = artistItem?.let { !it.isProfile } ?: transitionArtistId.startsWith("UC"),
        )
    } else Modifier to Modifier
    val albumItem = searchItem as? AlbumItem
    val songAlbum = (searchItem as? SongItem)?.album
    val transitionAlbumId = albumItem?.id ?: songAlbum?.id
        ?: historyItemId.takeIf { historyItemType == "album" }
    val albumTile = if (transitionAlbumId != null) {
        rememberCollectionExpansionTile(
            kind = CollectionExpansionKind.Album,
            id = transitionAlbumId,
            artworkUrl = albumItem?.thumbnail ?: (searchItem as? SongItem)?.thumbnail ?: thumbnailUrl,
            title = albumItem?.title ?: songAlbum?.name ?: query,
        )
    } else Modifier to Modifier
    val playlistItem = searchItem as? PlaylistItem
    val transitionPlaylistId = playlistItem?.id ?: historyItemId.takeIf { historyItemType == "playlist" }
    val playlistTile = if (transitionPlaylistId != null) {
        rememberCollectionExpansionTile(
            kind = CollectionExpansionKind.Playlist,
            id = transitionPlaylistId,
            artworkUrl = playlistItem?.thumbnail ?: thumbnailUrl,
            title = playlistItem?.title ?: query,
        )
    } else Modifier to Modifier
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .height(SuggestionItemHeight)
                .background(
                    when {
                        pureBlack -> Color.Black
                        useIrideStyle -> Color.Transparent
                        else -> MaterialTheme.colorScheme.surface
                    }
                )
                .then(artistTile.first)
                .then(albumTile.first)
                .then(playlistTile.first)
                .clickable(onClick = onClick)
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)),
    ) {
        if (playlistId != null) {
            PlaylistArtwork(
                title = query,
                thumbnailUrl = thumbnailUrl,
                playlistId = playlistId,
                modifier = Modifier.padding(start = if (useIrideStyle) 20.dp else 12.dp, end = 12.dp)
                    .size(ListThumbnailSize)
                    .then(thumbnailModifier)
                    .then(playlistTile.second),
                showBadge = false,
            )
        } else if (thumbnailUrl != null) {
            AsyncImage(
                model =
                    ImageRequest.Builder(LocalContext.current)
                        .data(thumbnailUrl.resize(192, 192))
                        .memoryCachePolicy(coil3.request.CachePolicy.ENABLED)
                        .diskCachePolicy(coil3.request.CachePolicy.ENABLED)
                        .networkCachePolicy(coil3.request.CachePolicy.ENABLED)
                        .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier.padding(start = if (useIrideStyle) 20.dp else 12.dp, end = 12.dp)
                        .size(ListThumbnailSize)
                        .then(thumbnailModifier)
                    .clip(if (isArtistThumbnail) CircleShape else if (isCollectionThumbnail) CollectionArtworkShape else FolioShape(4.dp))
                    .then(artistTile.second)
                    .then(albumTile.second)
                    .then(playlistTile.second),
            )
        } else if (useIrideStyle) {
            Icon(
                painter = painterResource(leadingIcon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.textSecondary,
                modifier = Modifier.padding(start = 20.dp, end = 12.dp)
                    .size(ListThumbnailSize)
                    .padding(4.dp)
                    .alpha(0.7f),
            )
        } else {
            Icon(
                painterResource(if (online) R.drawable.search else R.drawable.history),
                contentDescription = null,
                tint = LocalContentColor.current,
                modifier = Modifier.padding(horizontal = 16.dp).alpha(0.5f),
            )
        }

        Column(Modifier.weight(1f).padding(end = if (useIrideStyle) 12.dp else 0.dp)) {
            Text(
                text = query,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style =
                    if (useIrideStyle) {
                        MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = IBMPlexMonoFontFamily,
                            fontSize = 13.sp,
                        )
                    } else {
                        MaterialTheme.typography.bodyLarge
                    },
                color =
                    if (useIrideStyle) MaterialTheme.colorScheme.textSecondary
                    else MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.textTertiary,
                )
            }
        }

        if (showDelete) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier.alpha(if (useIrideStyle) 1f else 0.5f),
            ) {
                Icon(
                    painter = painterResource(R.drawable.close),
                    contentDescription = null,
                    tint =
                        if (useIrideStyle) MaterialTheme.colorScheme.textTertiary
                        else LocalContentColor.current,
                )
            }
        }

        IconButton(
            onClick = onFillTextField,
            modifier = Modifier.alpha(if (useIrideStyle) 1f else 0.5f),
        ) {
            Icon(
                painter = painterResource(R.drawable.navigate_next),
                contentDescription = null,
                tint =
                    if (useIrideStyle) MaterialTheme.colorScheme.textTertiary
                    else LocalContentColor.current,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
