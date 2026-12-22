/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.metrolist.music.db.entities.PlaylistCategoryWithCount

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
    val items = remember(state.categories) {
        state.categories.map { entry ->
            SharedCategoryPill(
                id = entry.category.id,
                label = entry.category.name,
                indicator = parseCategoryColor(entry.category.colorHex),
            )
        }
    }
    SharedCategoryPillsRow(items, state.selectedCategoryId, state.onSelect, modifier) { item, selected, onClick, pillModifier ->
        PlaylistFilterLabel(
            label = item.label,
            indicator = item.indicator,
            selected = selected,
            onClick = onClick,
            modifier = pillModifier,
        )
    }
}

/** Preset swatches offered when creating a category — no color-picker UI exists in the app yet. */
val CategoryColorPresets = listOf(
    "#FFFFFF", "#EF4444", "#F97316", "#EAB308", "#22C55E", "#14B8A6", "#3B82F6", "#A855F7", "#EC4899",
)

fun parseCategoryColor(colorHex: String?): Color? =
    colorHex?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
