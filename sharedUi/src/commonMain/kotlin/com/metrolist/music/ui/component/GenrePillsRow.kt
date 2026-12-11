package com.metrolist.music.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.metrolist.music.shared.ui.IrideDesignTokens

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
                contentPadding = PaddingValues(horizontal = IrideDesignTokens.FolioHorizontalPadding),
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

@Composable
private fun GenrePillsPlaceholder(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "genrePillsShimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "genrePillsShimmerAlpha",
    )

    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = IrideDesignTokens.FolioHorizontalPadding),
    ) {
        items(listOf(56.dp, 84.dp, 68.dp)) { width ->
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha * 0.7f)),
            )
        }
    }
}
