package com.metrolist.music.ui.screens.search

import com.metrolist.music.ui.component.isExplicitSong
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.size
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.YouTubeListItem
import com.metrolist.music.ui.component.TrackOverflowIcon
import com.metrolist.music.ui.component.starSoundFolioCombinedClickable
import com.metrolist.music.ui.menu.YouTubeSongMenu
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.metrolist.music.LocalDatabase
import com.metrolist.innertube.models.YTItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.music.R
import com.metrolist.music.ui.component.StarSoundFolioScrollbar
import com.metrolist.music.ui.component.StarSoundFolioSecondaryButton
import com.metrolist.music.ui.component.rubberBandOverscroll
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.utils.distinctSearchHistoryEntries
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.music.ui.component.ArtistArtworkRequest
import com.metrolist.music.ui.component.artistArtworkDownloadUrl
import com.metrolist.music.ui.component.rememberArtistArtworkLoader
import com.metrolist.music.ui.utils.resize

/** Artwork recap with the same edge resistance and scrollbar as Folio pages. */
@Composable
internal fun SearchRecallPanel(
    navController: NavController,
    query: String,
    resultQuery: String,
    suggestions: List<String>,
    recommendedItems: List<YTItem>,
    availableHeight: Float,
    onComplete: (String, Boolean) -> Unit,
    onOpenArtist: (String, String, String?) -> Unit,
    onOpenAlbum: (String, String?) -> Unit,
    onOpenItem: (YTItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val database = LocalDatabase.current
    val coroutineScope = rememberCoroutineScope()
    val historyFlow = remember(database) { database.searchHistoryRepository.observe() }
    val history by historyFlow.collectAsState(initial = emptyList())
    val recentHistory = history.distinctSearchHistoryEntries().take(5)
    var displayedResults by remember { androidx.compose.runtime.mutableStateOf<SearchRecallSnapshot?>(null) }
    val context = LocalContext.current
    val artists = rememberArtistArtworkLoader()
    val state = rememberLazyListState()
    var touching by remember { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(query, resultQuery, suggestions, recommendedItems) {
        if (query.isBlank()) {
            displayedResults = null
            return@LaunchedEffect
        }
        if (query != resultQuery) return@LaunchedEffect
        val previous = displayedResults
        val rows = recommendedItems.take(5)
        // Keep surviving rows in their slots when the leading result is unchanged.
        val ordered = if (previous != null && rows.firstOrNull()?.id == previous.recommendedItems.firstOrNull()?.id) {
            val byId = rows.associateBy { it.id }.toMutableMap()
            val retained = previous.recommendedItems.take(rows.size).map { byId.remove(it.id) }
            val remaining = byId.values.iterator()
            retained.map { it ?: remaining.next() } + remaining.asSequence().toList()
        } else rows
        val artwork = ordered.mapIndexed { index, item ->
            async {
                val retained = previous?.artwork?.get(item.id)
                if (retained != null) return@async item.id to retained
                val url = if (item is ArtistItem) {
                    val request = ArtistArtworkRequest(item.id, item.title, item.thumbnail, item.channelId, !item.isProfile)
                    val selected = artists.cachedUrl(request) ?: item.thumbnail
                        ?: withTimeoutOrNull(450) { artists.loadForDisplay(request)?.url }
                    selected?.let { artistArtworkDownloadUrl(it, 192) }
                } else item.thumbnail?.resize(448, 448)
                if (url == null) return@async null
                // Let the primary portrait finish even when the network is slower than the debounce.
                val timeout = if (index == 0 && item is ArtistItem && previous != null) 2_500L else 550L
                val image = withTimeoutOrNull(timeout) {
                    val request = ImageRequest.Builder(context).data(url).size(192, 192).build()
                    (context.imageLoader.execute(request) as? SuccessResult)?.image
                } ?: return@async null
                item.id to BitmapPainter(image.toBitmap().asImageBitmap())
            }
        }.awaitAll().filterNotNull().toMap()
        // A press must complete against the row that was visible on pointer down.
        snapshotFlow { !touching && !state.isScrollInProgress }.first { it }
        displayedResults = SearchRecallSnapshot(resultQuery, suggestions, ordered, artwork)
    }
    val resultSnapshot = displayedResults
    val displayedQuery = resultSnapshot?.query.orEmpty()
    val displayedSuggestions = resultSnapshot?.suggestions.orEmpty()
    val showHistory = query.isBlank()
    val matchingQuery = displayedQuery
    val matchingHistory = remember(matchingQuery, recentHistory) {
        if (matchingQuery.isBlank()) emptyList() else recentHistory.filter { searchPredictionScore(matchingQuery, it.title ?: it.query, it.query) != null }.take(3)
    }
    val previews = remember(resultSnapshot?.recommendedItems) { resultSnapshot?.recommendedItems.orEmpty().take(5) }
    val completions = remember(displayedQuery, displayedSuggestions, previews, matchingHistory) {
        displayedSuggestions.distinct().filter { candidate ->
            searchPredictionScore(displayedQuery, candidate) != null &&
                previews.none { it.title.equals(candidate, ignoreCase = true) } &&
                matchingHistory.none { it.query.equals(candidate, ignoreCase = true) }
        }.take(6)
    }
    val entryCount = when {
        showHistory -> recentHistory.size
        previews.isNotEmpty() -> previews.size
        else -> matchingHistory.size + completions.size
    }
    val rowHeight = com.metrolist.music.constants.ListItemHeight
    val rowHeightPx = with(LocalDensity.current) { rowHeight.toPx() }
    val visibleRows = searchRecallVisibleRows(availableHeight, rowHeightPx, entryCount)
    if (visibleRows == 0) return
    val playerConnection = LocalPlayerConnection.current ?: return
    val metadata by playerConnection.mediaMetadata.collectAsState()
    val playing by playerConnection.isEffectivelyPlaying.collectAsState()
    val menu = LocalMenuState.current
    val reducedMotion = rememberReducedMotion()

    SearchResultsStyle {
        Box(modifier.height(rowHeight * visibleRows).clipToBounds().pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                touching = true
                try {
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                    } while (event.changes.any { it.pressed })
                } finally {
                    touching = false
                }
            }
        }) {
            LazyColumn(
                state = state,
                overscrollEffect = null,
                modifier = Modifier.fillMaxSize().then(
                    if (reducedMotion) Modifier else Modifier.rubberBandOverscroll(Orientation.Vertical, state),
                ),
            ) {
                if (showHistory) {
                    items(recentHistory, key = { "history_${it.query}" }) { entry ->
                        SuggestionItem(
                            query = entry.title ?: entry.query,
                            online = false,
                            showDelete = false,
                            thumbnailUrl = entry.thumbnailUrl,
                            isArtistThumbnail = entry.itemType == "artist",
                            historyItemId = entry.itemId,
                            historyItemType = entry.itemType,
                            isCollectionThumbnail = entry.itemType == "album" || entry.itemType == "playlist",
                            playlistId = entry.itemId.takeIf { entry.itemType == "playlist" },
                            onClick = {
                                val artistId = entry.itemId
                                when {
                                    entry.itemType == "artist" && !artistId.isNullOrBlank() -> onOpenArtist(
                                        artistId,
                                        entry.title?.takeIf(String::isNotBlank) ?: entry.query,
                                        entry.thumbnailUrl,
                                    )
                                    entry.itemType == "album" && !artistId.isNullOrBlank() -> onOpenAlbum(
                                        artistId,
                                        entry.title?.takeIf(String::isNotBlank) ?: entry.query,
                                    )
                                    entry.itemType == "playlist" && !artistId.isNullOrBlank() -> onOpenItem(
                                        PlaylistItem(artistId, entry.title ?: entry.query, null, null, entry.thumbnailUrl, null, null, null),
                                    )
                                    else -> onComplete(entry.query, true)
                                }
                            },
                            onFillTextField = {
                                onComplete(entry.query, false)
                            },
                            pureBlack = false,
                            useIrideStyle = true,
                            modifier = Modifier.height(rowHeight),
                        )
                    }
                } else {
                    if (previews.isEmpty()) items(matchingHistory, key = { "matched_history_${it.id}" }) { entry ->
                        SuggestionItem(
                            query = entry.title ?: entry.query,
                            online = true,
                            thumbnailUrl = entry.thumbnailUrl,
                            isArtistThumbnail = entry.itemType == "artist",
                            historyItemId = entry.itemId,
                            historyItemType = entry.itemType,
                            isCollectionThumbnail = entry.itemType == "album" || entry.itemType == "playlist",
                            playlistId = entry.itemId.takeIf { entry.itemType == "playlist" },
                            onClick = {
                                val artistId = entry.itemId
                                when {
                                    entry.itemType == "artist" && !artistId.isNullOrBlank() -> onOpenArtist(
                                        artistId,
                                        entry.title?.takeIf(String::isNotBlank) ?: entry.query,
                                        entry.thumbnailUrl,
                                    )
                                    entry.itemType == "album" && !artistId.isNullOrBlank() -> onOpenAlbum(
                                        artistId,
                                        entry.title?.takeIf(String::isNotBlank) ?: entry.query,
                                    )
                                    entry.itemType == "playlist" && !artistId.isNullOrBlank() -> onOpenItem(
                                        PlaylistItem(artistId, entry.title ?: entry.query, null, null, entry.thumbnailUrl, null, null, null),
                                    )
                                    else -> onComplete(entry.query, true)
                                }
                            },
                            onFillTextField = { onComplete(entry.query, false) },
                            pureBlack = false,
                            useIrideStyle = true,
                            modifier = Modifier.height(rowHeight),
                        )
                    }
                    items(previews, key = { "preview_${it.id}" }) { item ->
                        val showMenu = {
                            if (item is SongItem) menu.show(anchored = true) {
                                YouTubeSongMenu(
                                    song = item,
                                    navController = navController,
                                    onDismiss = menu::dismiss,
                                    onOpenAlbum = onOpenAlbum,
                                    popupFocusable = false,
                                )
                            }
                        }
                        YouTubeListItem(
                            item = item,
                            previewArtwork = resultSnapshot?.artwork?.get(item.id),
                            subtitleOverride = item.searchSubtitle(),
                            isActive = metadata?.id == item.id,
                            isPlaying = playing,
                            isSwipeable = item is SongItem,
                            showDivider = false,
                            modifier = Modifier.starSoundFolioCombinedClickable(
                                explicitTrack = item.isExplicitSong(),
                                onClick = { onOpenItem(item) }, onLongClick = showMenu,
                            ).padding(end = 20.dp),
                            trailingContent = {
                                if (item is SongItem) {
                                    IconButton(onClick = showMenu) { TrackOverflowIcon() }
                                } else {
                                    IconButton(onClick = { onOpenItem(item) }) {
                                        Icon(painterResource(R.drawable.arrow_forward), null,
                                            modifier = Modifier.size(20.dp).rotate(-45f))
                                    }
                                }
                            },
                        )
                    }
                    if (previews.isEmpty()) items(completions, key = { "suggestion_$it" }) { entry ->
                        SuggestionItem(
                            query = entry,
                            online = true,
                            onClick = { onComplete(entry, true) },
                            onFillTextField = { onComplete(entry, false) },
                            pureBlack = false,
                            useIrideStyle = true,
                            modifier = Modifier.height(rowHeight),
                        )
                    }
                }
                if (query.isBlank() && history.isNotEmpty()) {
                    item(key = "clear_search_history") {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                            StarSoundFolioSecondaryButton(
                                onClick = { coroutineScope.launch { database.searchHistoryRepository.clear() } },
                                modifier = Modifier.fillMaxWidth().requiredHeight(40.dp),
                            ) {
                                Text(stringResource(R.string.iride_clear_search_history))
                            }
                        }
                    }
                }
            }
            StarSoundFolioScrollbar(state, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
        }
    }
}

private data class SearchRecallSnapshot(
    val query: String,
    val suggestions: List<String>,
    val recommendedItems: List<YTItem>,
    val artwork: Map<String, Painter>,
)
