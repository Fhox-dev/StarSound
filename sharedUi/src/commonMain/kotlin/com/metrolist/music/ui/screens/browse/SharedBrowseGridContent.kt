package com.metrolist.music.ui.screens.browse

import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class SharedBrowseGridSection<T>(
    val keyPrefix: String,
    val items: List<T>,
    val title: String? = null,
)

object SharedBrowseGridMetrics {
    fun minimumCellSize(thumbnailHeight: Dp, largeItems: Boolean): Dp =
        if (largeItems) thumbnailHeight + 24.dp else thumbnailHeight - 24.dp
}

/** Shared section, placeholder, key, and item animation behavior for browse grids. */
fun <T : Any> LazyGridScope.sharedBrowseGridContent(
    sections: List<SharedBrowseGridSection<T>>,
    showPlaceholders: Boolean,
    itemKey: (T) -> String,
    animateItems: Boolean = true,
    placeholderContent: @Composable LazyGridItemScope.() -> Unit,
    sectionHeading: @Composable LazyGridItemScope.(String) -> Unit = {},
    itemContent: @Composable LazyGridItemScope.(T, Modifier) -> Unit,
) {
    if (showPlaceholders) {
        items(8) {
            placeholderContent()
        }
    }

    sections.forEach { section ->
        section.title
            ?.takeIf(String::isNotBlank)
            ?.let { title ->
                item(span = { GridItemSpan(maxCurrentLineSpan) }) {
                    sectionHeading(title)
                }
            }

        items(
            items = section.items,
            key = { item -> "${section.keyPrefix}_${itemKey(item)}" },
        ) { item ->
            itemContent(item, if (animateItems) Modifier.animateItem() else Modifier)
        }
    }
}
