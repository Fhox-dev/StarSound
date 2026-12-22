package com.metrolist.music.ui.screens

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.component.IrideCheckbox
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.music.R
import com.metrolist.music.discovery.onboardingRelatedArtists
import com.metrolist.music.ui.component.StarSoundFolioCollectionSearchBox
import com.metrolist.music.ui.component.ItemThumbnail
import com.metrolist.music.ui.screens.onboarding.SharedOnboardingArtistPage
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
    val resolvedArtists = remember { mutableStateMapOf<String, ArtistItem>() }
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

    val visibleArtists = if (search.isEmpty()) {
        (suggestions.orEmpty() + selected).distinctBy { it.id }
    } else results
    val selectedIds = remember(selected) { selected.mapTo(mutableSetOf()) { it.id } }

    SharedOnboardingArtistPage(
        title = stringResource(R.string.onboarding_artists_title),
        artists = visibleArtists,
        artistTitle = { artist -> resolvedArtists[artist.id]?.title ?: artist.title },
        selectedArtistIds = selectedIds,
        loading = search.isEmpty() && suggestions == null,
        enabled = enabled,
        gridState = grid,
        searchBox = { searchModifier ->
            StarSoundFolioCollectionSearchBox(
                query = query,
                onQueryChange = { query = it },
                placeholderText = stringResource(R.string.search_artists),
                focusRequester = focus,
                onFocusChanged = {},
                onSearch = { focusManager.clearFocus() },
                onClear = { query = TextFieldValue() },
                modifier = searchModifier,
            )
        },
        artwork = { artist, artworkModifier ->
            var resolved by remember(artist) { mutableStateOf(artist) }
            LaunchedEffect(artist) {
                if (artist.thumbnail.isNullOrBlank()) {
                    resolved = homeViewModel.onboardingArtistPage(artist.id)?.artist ?: artist
                    resolvedArtists[artist.id] = resolved
                }
            }
            ItemThumbnail(
                thumbnailUrl = resolved.thumbnail,
                isActive = false,
                isPlaying = false,
                modifier = artworkModifier,
                shape = CircleShape,
            )
        },
        selectedIndicator = { indicatorModifier ->
            IrideCheckbox(
                checked = true, onCheckedChange = null, modifier = indicatorModifier, color = Color.White, size = 28.dp,
            )
        },
        onArtistClick = { artist -> toggle(resolvedArtists[artist.id] ?: artist) },
        actions = {
            ExperienceButton(stringResource(R.string.onboarding_artists_next), { onContinue(selected) }, enabled = enabled)
        },
    )
}
