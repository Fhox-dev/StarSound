package com.metrolist.music.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.metrolist.music.shared.ui.IrideDesignTokens

data class SharedCategoryPill(
    val id: String,
    val label: String,
    val indicator: Color?,
)

@Composable
fun SharedCategoryPillsRow(
    items: List<SharedCategoryPill>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    pill: @Composable (
        item: SharedCategoryPill,
        selected: Boolean,
        onClick: () -> Unit,
        modifier: Modifier,
    ) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = IrideDesignTokens.FolioHorizontalPadding),
        modifier = modifier.selectableGroup(),
    ) {
        items(items, key = { it.id }) { item ->
            pill(
                item,
                selectedId == item.id,
                { onSelect(item.id) },
                Modifier.animateItem(),
            )
        }
    }
}
