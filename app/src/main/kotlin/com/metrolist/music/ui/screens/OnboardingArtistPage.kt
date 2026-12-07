package com.metrolist.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.music.R
import com.metrolist.music.discovery.onboardingRelatedArtists
import com.metrolist.music.ui.component.IrideFolioCollectionSearchBox
import com.metrolist.music.ui.component.ItemThumbnail
import com.metrolist.music.ui.component.iridePageTitleTextStyle
import com.metrolist.music.ui.component.rubberBandOverscroll
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.viewmodels.HomeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json

private val SelectedArtistsSaver = listSaver<List<ArtistItem>, String>(
    save = { artists -> artists.map { Json.encodeToString(ArtistItem.serializer(), it) } },
    restore = { artists -> artists.map { Json.decodeFromString(ArtistItem.serializer(), it) } },
)

@Composable
internal fun OnboardingArtistPage(
    homeViewModel: HomeViewModel,
    enabled: Boolean,
    onContinue: (List<ArtistItem>) -> Unit,
) {
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val grid = rememberLazyGridState()
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    var selected by rememberSaveable(stateSaver = SelectedArtistsSaver) { mutableStateOf(emptyList<ArtistItem>()) }
    var suggestions by remember { mutableStateOf<List<ArtistItem>?>(null) }
    var results by remember { mutableStateOf(emptyList<ArtistItem>()) }
    val expanded = remember { mutableSetOf<String>() }
    val search = query.text.trim()

    LaunchedEffect(homeViewModel) {
        val initial = homeViewModel.onboardingArtistSuggestions()
        suggestions = (suggestions.orEmpty() + initial).distinctBy { it.id }
    }

    LaunchedEffect(search) {
        results = emptyList()
        grid.scrollToItem(0)
        if (search.isNotEmpty()) {
            delay(300)
            results = YouTube.search(search, YouTube.SearchFilter.FILTER_ARTIST)
                .getOrNull()?.items.orEmpty().filterIsInstance<ArtistItem>()
                .filter { it.id.startsWith("UC") && !it.isProfile }.distinctBy { it.id }
        }
    }

    fun toggle(artist: ArtistItem) {
        if (selected.any { it.id == artist.id }) {
            selected = selected.filterNot { it.id == artist.id }
            return
        }
        selected = selected + artist
        if (!expanded.add(artist.id)) return
        scope.launch {
            val page = homeViewModel.onboardingArtistPage(artist.id)
            val related = withTimeoutOrNull(8_000) { page?.onboardingRelatedArtists() }.orEmpty()
            val existing = suggestions.orEmpty()
            val known = existing.mapTo(mutableSetOf(artist.id)) { it.id }
            val fresh = related.filter { known.add(it.id) }.take(6)
            val index = existing.indexOfFirst { it.id == artist.id }
            val point = if (index < 0) existing.size else index + 1
            suggestions = existing.take(point) + fresh + existing.drop(point)
        }
    }

    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxSize().padding(horizontal = 28.dp, vertical = 24.dp)) {
            Text(
                stringResource(R.string.onboarding_artists_title),
                style = iridePageTitleTextStyle().copy(fontSize = 46.sp, lineHeight = 48.sp, letterSpacing = (-1.4).sp),
                color = MaterialTheme.colorScheme.textPrimary,
                modifier = Modifier.padding(top = 12.dp, bottom = 16.dp).semantics { heading() },
            )
            IrideFolioCollectionSearchBox(
                query = query,
                onQueryChange = { query = it },
                placeholderText = stringResource(R.string.search_artists),
                focusRequester = focus,
                onFocusChanged = {},
                onSearch = { focusManager.clearFocus() },
                onClear = { query = TextFieldValue() },
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                val visibleArtists = if (search.isEmpty()) {
                    (suggestions.orEmpty() + selected).distinctBy { it.id }
                } else results
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(88.dp),
                    modifier = Modifier.fillMaxSize().rubberBandOverscroll(Orientation.Vertical, grid),
                    state = grid,
                    overscrollEffect = null,
                    contentPadding = PaddingValues(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(visibleArtists, key = { it.id }) { artist ->
                        var resolved by remember(artist) { mutableStateOf(artist) }
                        LaunchedEffect(artist) {
                            if (artist.thumbnail.isNullOrBlank()) {
                                resolved = homeViewModel.onboardingArtistPage(artist.id)?.artist ?: artist
                            }
                        }
                        val checked = selected.any { it.id == artist.id }
                        Column(
                            Modifier.fillMaxWidth().toggleable(checked, enabled = enabled, role = Role.Checkbox) {
                                toggle(resolved)
                            },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                ItemThumbnail(
                                    thumbnailUrl = resolved.thumbnail,
                                    isActive = false,
                                    isPlaying = false,
                                    modifier = Modifier.size(72.dp),
                                    shape = CircleShape,
                                )
                                if (checked) {
                                    Box(
                                        Modifier.matchParentSize()
                                            .background(Color.Black.copy(alpha = 0.32f), CircleShape)
                                            .border(2.dp, Color.White, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(painterResource(R.drawable.check), null, Modifier.size(32.dp), tint = Color.White)
                                    }
                                }
                            }
                            Text(
                                resolved.title,
                                modifier = Modifier.padding(top = 6.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.textPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
                if (search.isEmpty() && suggestions == null) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center).size(28.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.textPrimary,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            ExperienceButton(stringResource(R.string.onboarding_artists_next), { onContinue(selected) }, enabled = enabled)
        }
    }
}
