package com.metrolist.music.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.utils.LocalReducedMotion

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

    if (genres.size <= 1 && !showPlaceholder) return

    LazyRow(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = PaddingValues(horizontal = IrideDesignTokens.PlaylistFilterInset),
    ) {
        if (showPlaceholder) {
            items(listOf(64.dp, 40.dp, 54.dp)) { width ->
                Box(Modifier.height(FilterHeight), contentAlignment = Alignment.Center) {
                    Box(Modifier.width(width).height(7.dp).background(
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f), CircleShape,
                    ))
                }
            }
        } else {
            items(genres, key = { it }) { genre ->
                PlaylistFilterLabel(
                    label = genre,
                    selected = state.selectedGenre == genre,
                    onClick = { state.onSelect(genre) },
                )
            }
        }
    }
}

private val FilterHeight = 36.dp

@Composable
fun PlaylistFilterLabel(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    indicator: Color? = null,
) {
    val ink = LocalArtworkContentColor.current ?: MaterialTheme.colorScheme.textPrimary
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val emphasis by animateFloatAsState(
        targetValue = if (selected || pressed) 1f else 0f,
        animationSpec = tween(if (LocalReducedMotion.current) 0 else 120),
        label = "playlistFilterEmphasis",
    )
    Row(
        modifier = modifier.heightIn(min = FilterHeight)
            .selectable(
                selected = selected,
                interactionSource = interactions,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .drawBehind {
                val y = size.height - 5.dp.toPx()
                drawLine(ink.copy(alpha = emphasis), Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx())
            },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (indicator != null) Box(Modifier.size(6.dp).background(indicator, CircleShape))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ink.copy(alpha = 0.62f + 0.38f * emphasis),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
