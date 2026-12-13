/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 * 
 * Snap utilities for Thumbnail grid navigation
 * Copyright (C) OuterTune Project - Custom SnapLayoutInfoProvider idea belongs to OuterTune
 */

package com.metrolist.music.ui.player

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridLayoutInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import com.metrolist.music.ui.player.sharedThumbnailSnapLayoutInfoProvider

/**
 * Custom SnapLayoutInfoProvider for horizontal grid snapping behavior.
 * Provides smooth snapping to items based on velocity and position.
 *
 * @param lazyGridState The state of the LazyHorizontalGrid
 * @param positionInLayout Function to calculate the desired snap position
 * @param velocityThreshold Minimum velocity required to trigger directional snap
 */
@ExperimentalFoundationApi
fun ThumbnailSnapLayoutInfoProvider(
    lazyGridState: LazyGridState,
    positionInLayout: (layoutSize: Float, itemSize: Float) -> Float = { layoutSize, itemSize ->
        (layoutSize / 2f - itemSize / 2f)
    },
    velocityThreshold: Float = 1000f,
): SnapLayoutInfoProvider = object : SnapLayoutInfoProvider {
    private val delegate = sharedThumbnailSnapLayoutInfoProvider(lazyGridState, positionInLayout, velocityThreshold)

    override fun calculateApproachOffset(velocity: Float, decayOffset: Float): Float =
        delegate.calculateApproachOffset(velocity, decayOffset)

    override fun calculateSnapOffset(velocity: Float): Float = delegate.calculateSnapOffset(velocity)
}

/**
 * Calculates the distance from an item's current position to its desired snap position.
 *
 * @param layoutInfo The layout information of the grid
 * @param item The item to calculate distance for
 * @param positionInLayout Function to determine the desired position
 * @return The distance in pixels to the desired snap position
 */
fun calculateDistanceToDesiredSnapPosition(
    layoutInfo: LazyGridLayoutInfo,
    item: LazyGridItemInfo,
    positionInLayout: (layoutSize: Float, itemSize: Float) -> Float,
): Float {
    return com.metrolist.music.ui.player.sharedDistanceToDesiredSnapPosition(layoutInfo, item, positionInLayout)
}
