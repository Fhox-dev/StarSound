/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.utils

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridLayoutInfo
import com.metrolist.music.ui.player.sharedDistanceToDesiredSnapPosition
import com.metrolist.music.ui.player.sharedLazyGridSnapLayoutInfoProvider

@ExperimentalFoundationApi
fun SnapLayoutInfoProvider(
    lazyGridState: LazyGridState,
    positionInLayout: (layoutSize: Float, itemSize: Float) -> Float = { layoutSize, itemSize ->
        (layoutSize / 2f - itemSize / 2f)
    },
): SnapLayoutInfoProvider = object : SnapLayoutInfoProvider {
    private val delegate = sharedLazyGridSnapLayoutInfoProvider(lazyGridState, positionInLayout)

    override fun calculateApproachOffset(velocity: Float, decayOffset: Float): Float =
        delegate.calculateApproachOffset(velocity, decayOffset)

    override fun calculateSnapOffset(velocity: Float): Float = delegate.calculateSnapOffset(velocity)
}

fun calculateDistanceToDesiredSnapPosition(
    layoutInfo: LazyGridLayoutInfo,
    item: LazyGridItemInfo,
    positionInLayout: (layoutSize: Float, itemSize: Float) -> Float,
): Float {
    return sharedDistanceToDesiredSnapPosition(layoutInfo, item, positionInLayout)
}
