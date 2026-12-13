/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.player

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridLayoutInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.util.fastForEach
import kotlin.math.abs

@ExperimentalFoundationApi
fun sharedThumbnailSnapLayoutInfoProvider(
    lazyGridState: LazyGridState,
    positionInLayout: (layoutSize: Float, itemSize: Float) -> Float = { layoutSize, itemSize ->
        layoutSize / 2f - itemSize / 2f
    },
    velocityThreshold: Float = 1000f,
): SnapLayoutInfoProvider = object : SnapLayoutInfoProvider {
    private val layoutInfo: LazyGridLayoutInfo
        get() = lazyGridState.layoutInfo

    override fun calculateApproachOffset(velocity: Float, decayOffset: Float): Float = 0f

    override fun calculateSnapOffset(velocity: Float): Float {
        val bounds = layoutInfo.snapBounds(positionInLayout)
        if (abs(velocity) < velocityThreshold) {
            return if (abs(bounds.start) < abs(bounds.endInclusive)) bounds.start else bounds.endInclusive
        }
        return when {
            velocity < 0f -> bounds.start
            velocity > 0f -> bounds.endInclusive
            else -> 0f
        }
    }
}

@ExperimentalFoundationApi
fun sharedLazyGridSnapLayoutInfoProvider(
    lazyGridState: LazyGridState,
    positionInLayout: (layoutSize: Float, itemSize: Float) -> Float = { layoutSize, itemSize ->
        layoutSize / 2f - itemSize / 2f
    },
): SnapLayoutInfoProvider = object : SnapLayoutInfoProvider {
    private val layoutInfo: LazyGridLayoutInfo
        get() = lazyGridState.layoutInfo

    override fun calculateApproachOffset(velocity: Float, decayOffset: Float): Float = 0f

    override fun calculateSnapOffset(velocity: Float): Float {
        val bounds = layoutInfo.snapBounds(positionInLayout)
        return when {
            velocity < 0f -> bounds.start
            velocity > 0f -> bounds.endInclusive
            else -> 0f
        }
    }
}

fun sharedDistanceToDesiredSnapPosition(
    layoutInfo: LazyGridLayoutInfo,
    item: LazyGridItemInfo,
    positionInLayout: (layoutSize: Float, itemSize: Float) -> Float,
): Float {
    val containerSize = layoutInfo.singleAxisViewportSize - layoutInfo.beforeContentPadding - layoutInfo.afterContentPadding
    val desiredDistance = positionInLayout(containerSize.toFloat(), item.size.width.toFloat())
    return item.offset.x.toFloat() - desiredDistance
}

private fun LazyGridLayoutInfo.snapBounds(
    positionInLayout: (layoutSize: Float, itemSize: Float) -> Float,
): ClosedFloatingPointRange<Float> {
    var lowerBoundOffset = Float.NEGATIVE_INFINITY
    var upperBoundOffset = Float.POSITIVE_INFINITY
    visibleItemsInfo.fastForEach { item ->
        val offset = sharedDistanceToDesiredSnapPosition(this, item, positionInLayout)
        if (offset <= 0f && offset > lowerBoundOffset) lowerBoundOffset = offset
        if (offset >= 0f && offset < upperBoundOffset) upperBoundOffset = offset
    }
    return lowerBoundOffset.rangeTo(upperBoundOffset)
}

private val LazyGridLayoutInfo.singleAxisViewportSize: Int
    get() = if (orientation == Orientation.Vertical) viewportSize.height else viewportSize.width
