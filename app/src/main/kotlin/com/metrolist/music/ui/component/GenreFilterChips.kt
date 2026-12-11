/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.foundation.shape.CircleShape

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.metrolist.music.utils.GenreProvider
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import androidx.compose.foundation.selection.selectableGroup

data class GenreSongInfo(
    val id: String,
    val title: String,
    val artist: String?,
)

data class GenreFilterState(
    val genreBySongId: Map<String, List<String>>,
    val selectedGenre: String?,
    val isLoading: Boolean,
    val onSelect: (String) -> Unit,
    private val displayOrder: List<String> = emptyList(),
) {
    private val genreCounts: Map<String, Int>
        get() = genreBySongId.values.flatten().groupingBy { it }.eachCount()

    val sortedGenres: List<String>
        get() {
            if (isLoading) return displayOrder
            val counts = genreCounts
            return displayOrder.filter { (counts[it] ?: 0) > 0 }
        }

    fun matches(songId: String): Boolean =
        selectedGenre == null || genreBySongId[songId]?.contains(selectedGenre) == true
}

private const val PILL_SNAPSHOT_INTERVAL_MS = 400L

private const val INITIAL_PILL_RENDER_DELAY_MS = 120L

private fun genreOrder(genreBySongId: Map<String, List<String>>): List<String> =
    genreBySongId.values.flatten().groupingBy { it }.eachCount()
        .entries
        .sortedByDescending { it.value }
        .map { it.key }

/**
 * Fetches genre/style tags for [songs] from [GenreProvider] (no genre data
 * exists anywhere else in Iride) and exposes selection/filter state for
 * [GenrePillsRow]. Resets the selected genre whenever the song list changes.
 *
 * [cacheKey] (playlist id, or a fixed key for screens with no id) is what the pill
 * *order* remembers between visits: on entry the last saved order renders immediately
 * and stays frozen all session — genres still resolve live in the background (so
 * `matches()` filtering is always correct), but the row itself doesn't reorder while
 * that happens. The freshly computed order is saved at the end for the next visit.
 * With no [cacheKey] (or no order saved yet) it falls back to the old live-resorting
 * behavior for that one visit.
 */
@Composable
fun rememberGenreFilter(songs: List<GenreSongInfo>, cacheKey: String? = null): GenreFilterState {
    var genres by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }
    var stableGenres by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }
    var selectedGenre by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    val ids = remember(songs) { songs.map { it.id } }
    val savedOrder = remember(ids, cacheKey) { cacheKey?.let(GenreProvider::getSavedOrder)?.takeIf { it.isNotEmpty() } }
    var displayOrder by remember(ids) { mutableStateOf(savedOrder ?: emptyList()) }

    LaunchedEffect(ids) {
        selectedGenre = null
        val cached = songs.mapNotNull { info ->
            GenreProvider.cachedGenres(info.id)?.takeIf { it.isNotEmpty() }?.let { info.id to it }
        }.toMap()
        genres = cached
        stableGenres = cached
        val initialOrder = genreOrder(cached)
        if (savedOrder == null && initialOrder.isNotEmpty()) displayOrder = initialOrder
        val missing = songs.filter { it.id !in cached }
        if (missing.isEmpty()) {
            isLoading = false
            val finalOrder = savedOrder ?: initialOrder
                    displayOrder = finalOrder
            cacheKey?.let { GenreProvider.saveOrder(it, finalOrder) }
            return@LaunchedEffect
        }

        isLoading = true
        delay(INITIAL_PILL_RENDER_DELAY_MS)
        val semaphore = Semaphore(4)
        val fetchJob =
            launch {
                missing
                    .map { info ->
                        async {
                            semaphore.withPermit {
                                val songGenres = GenreProvider.getGenres(info.id, info.title, info.artist)
                                if (songGenres.isNotEmpty()) {
                                    genres = genres + (info.id to songGenres)
                                }
                            }
                        }
                    }.awaitAll()
            }

        while (fetchJob.isActive) {
            delay(PILL_SNAPSHOT_INTERVAL_MS)
            stableGenres = genres
        }
        stableGenres = genres
        isLoading = false
        val finalOrder = genreOrder(genres)
        displayOrder = if (displayOrder.isEmpty()) finalOrder else displayOrder + finalOrder.filterNot(displayOrder::contains)
        cacheKey?.let { GenreProvider.saveOrder(it, finalOrder) }
    }

    return GenreFilterState(
        genreBySongId = stableGenres,
        selectedGenre = selectedGenre,
        isLoading = isLoading,
        onSelect = { genre -> selectedGenre = if (selectedGenre == genre) null else genre },
        displayOrder = displayOrder,
    )
}

@Composable
fun GenrePillsRow(
    state: GenreFilterState,
    modifier: Modifier = Modifier,
    showLoadingPlaceholder: Boolean = false,
) {
    val genres = state.sortedGenres
    val showPlaceholder = genres.size <= 1 && (state.isLoading || showLoadingPlaceholder)

    AnimatedVisibility(
        visible = genres.size > 1 || showPlaceholder,
        enter = fadeIn() + expandHorizontally(expandFrom = Alignment.Start),
        exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.Start),
        modifier = modifier,
    ) {
        if (genres.size > 1) {
            LazyRow(
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = IrideFolio.HorizontalPadding),
            ) {
                items(genres, key = { it }) { genre ->
                    IrideFolioFilter(
                        label = genre,
                        selected = state.selectedGenre == genre,
                        onClick = { state.onSelect(genre) },
                    )
                }
            }
        } else {
            GenrePillsPlaceholder()
        }
    }
}

/** Skeleton pills shown while genres are still being resolved, so the row doesn't look broken. */
@Composable
private fun GenrePillsPlaceholder(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "genrePillsShimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(700),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "genrePillsShimmerAlpha",
    )

    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = IrideFolio.HorizontalPadding),
    ) {
        items(listOf(56.dp, 84.dp, 68.dp)) { width ->
            Box(
                modifier =
                    Modifier
                        .height(32.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha * 0.7f)),
            )
        }
    }
}
