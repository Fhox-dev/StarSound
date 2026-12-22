package com.metrolist.music.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import com.metrolist.music.R
import com.metrolist.music.constants.LibraryViewType
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.utils.rememberPreference

internal val LibraryGridColumnRange = 1..6

/** Shared visual shell for resizable library grids. */
@Composable
fun LibraryGridPage(
    @StringRes titleRes: Int,
    state: LazyGridState,
    viewTypeKey: Preferences.Key<String>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
    titleSuffix: String = "",
    compactSpacingFrom: Int = 4,
    controls: (@Composable () -> Unit)? = null,
    menuActions: List<LibraryPageMenuAction> = emptyList(),
    menuSections: List<List<LibraryPageMenuAction>> = emptyList(),
    content: LazyGridScope.() -> Unit,
) {
    val (savedLayout, saveLayout) = rememberPreference(viewTypeKey, LibraryViewType.GRID.name)
    val savedColumns = when (savedLayout) {
        LibraryViewType.GRID_WIDE.name -> 3
        else -> savedLayout.toIntOrNull()?.coerceIn(LibraryGridColumnRange) ?: 2
    }
    var pendingColumns by remember(viewTypeKey) { mutableStateOf<Int?>(null) }
    val columns = pendingColumns ?: savedColumns
    LaunchedEffect(savedColumns, pendingColumns) {
        if (pendingColumns == savedColumns) pendingColumns = null
    }
    val changeColumns: (Int) -> Unit = { count ->
        pendingColumns = count
        saveLayout(when (count) {
            2 -> LibraryViewType.GRID.name
            3 -> LibraryViewType.GRID_WIDE.name
            else -> count.toString()
        })
    }
    val reducedMotion = rememberReducedMotion()
    val compact = columns >= compactSpacingFrom
    IridePageLayout(
        title = stringResource(titleRes).lowercase().replaceFirstChar { it.titlecase() } + titleSuffix,
        modifier = modifier,
        columns = GridCells.Fixed(columns),
        state = state,
        reducedMotion = reducedMotion,
        bottomPadding = bottomPadding,
        horizontalArrangement = Arrangement.spacedBy(if (compact) StarSoundFolio.ShelfMosaicGap else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) StarSoundFolio.ShelfMosaicGap else 8.dp),
        showTopBar = true,
        navigationIcon = if (gestureNavigationEnabled() && controls == null) null else ({ LibraryNavigationControls(onNavigateUp, controls) }),
        menuSections = listOf(menuActions, libraryGridMenuActions(columns, changeColumns)) + menuSections,
        content = {
            content()
        },
    )
}

@Composable
fun LibraryListPage(
    @StringRes titleRes: Int,
    state: LazyListState,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
    contentHorizontalPadding: androidx.compose.ui.unit.Dp = 20.dp,
    titleTopSpacing: androidx.compose.ui.unit.Dp = IridePageLayoutDefaults.ContentTopSpacing,
    showNavigationPill: Boolean = true,
    menuSections: List<List<LibraryPageMenuAction>> = emptyList(),
    overlay: @Composable BoxScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val pageModifier = modifier
    IridePageLayout(
        titleRes = titleRes,
        modifier = pageModifier,
        state = state,
        bottomPadding = bottomPadding,
        contentHorizontalPadding = contentHorizontalPadding,
        titleTopSpacing = titleTopSpacing,
        overlay = overlay,
        showTopBar = showNavigationPill,
        navigationIcon =
            if (showNavigationPill && !gestureNavigationEnabled()) ({ LibraryNavigationControls(onNavigateUp) }) else null,
        menuSections = if (showNavigationPill) menuSections else emptyList(),
        content = {
            content()
        },
    )
}

@Composable
private fun LibraryNavigationControls(
    onNavigateUp: () -> Unit,
    controls: (@Composable () -> Unit)? = null,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (!gestureNavigationEnabled()) IconButton(onClick = onNavigateUp) {
            Icon(
                painterResource(R.drawable.arrow_back),
                stringResource(R.string.back),
                tint = Color.White,
            )
        }
        if (controls != null) {
            if (!gestureNavigationEnabled()) StarSoundFolioControlDivider()
            controls()
        }
    }
}

typealias LibraryPageMenuAction = StarSoundFolioMenuAction

@Composable
private fun libraryGridMenuActions(
    columns: Int,
    onColumnsChange: (Int) -> Unit,
): List<LibraryPageMenuAction> =
    LibraryGridColumnRange.map { count ->
        LibraryPageMenuAction(
            label = pluralStringResource(R.plurals.library_grid_columns, count, count),
            icon = R.drawable.grid_view,
            onClick = { if (columns != count) onColumnsChange(count) },
            selected = columns == count,
        )
    }

fun <T> librarySortMenuActions(
    sortOptions: List<Pair<T, String>>,
    currentSort: T,
    onSortChange: (T) -> Unit,
    descending: Boolean? = null,
    onDirectionChange: ((Boolean) -> Unit)? = null,
): List<LibraryPageMenuAction> = sortOptions.map { (type, label) ->
    LibraryPageMenuAction(
        label = if (type != currentSort || descending == null) label else label + if (descending) " ↓" else " ↑",
        onClick = {
            if (type == currentSort && descending != null && onDirectionChange != null) {
                onDirectionChange(!descending)
            } else {
                onSortChange(type)
            }
        },
        selected = type == currentSort,
    )
}
