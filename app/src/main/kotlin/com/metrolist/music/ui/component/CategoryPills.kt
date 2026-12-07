/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.metrolist.music.db.entities.PlaylistCategoryWithCount
import androidx.compose.foundation.selection.selectableGroup

/** Filter state for the persisted, user-created playlist category pills (see [CategoryPillsRow]). */
data class CategoryFilterState(
    val categories: List<PlaylistCategoryWithCount>,
    val songCategoryIds: Map<String, List<String>>,
    val selectedCategoryId: String?,
    val onSelect: (String) -> Unit,
) {
    fun matches(songId: String): Boolean =
        selectedCategoryId == null || songCategoryIds[songId]?.contains(selectedCategoryId) == true
}

/**
 * Pill row for user-created playlist categories. Unlike [GenrePillsRow] this data is a persisted
 * Room table, not fetched from an external API, so there is no loading/skeleton state — the row
 * renders whatever [state] already holds the instant it's composed.
 */
@Composable
fun CategoryPillsRow(
    state: CategoryFilterState,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = IrideFolio.HorizontalPadding),
        modifier = modifier.selectableGroup(),
    ) {
        items(state.categories, key = { it.category.id }) { entry ->
            IrideFolioFilter(
                label = entry.category.name,
                indicator = parseCategoryColor(entry.category.colorHex),
                selected = state.selectedCategoryId == entry.category.id,
                onClick = { state.onSelect(entry.category.id) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

/** Preset swatches offered when creating a category — no color-picker UI exists in the app yet. */
val CategoryColorPresets = listOf(
    "#FFFFFF", "#EF4444", "#F97316", "#EAB308", "#22C55E", "#14B8A6", "#3B82F6", "#A855F7", "#EC4899",
)

fun parseCategoryColor(colorHex: String?): Color? =
    colorHex?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
