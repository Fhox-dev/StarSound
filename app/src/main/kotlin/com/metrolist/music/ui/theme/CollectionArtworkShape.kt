package com.metrolist.music.ui.theme

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.component.IrideExpansionMotion
import sv.lib.squircleshape.SquircleShape

/** One proportional Folio contour for collection tiles, their flights and full-size covers. */
internal object CollectionArtworkShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        FolioShape(with(density) {
            (size.minDimension * IrideExpansionMotion.ArtworkCornerFraction).toDp()
        }).createOutline(size, layoutDirection, density)
}

/**
 * Insets nested artwork using Apple's concentric-corner rule: subtract the inset from each outer
 * corner radius, keeping the inner and outer curves centered on the same point.
 */
internal fun concentricInsetShape(shape: Shape, inset: Dp): Shape = when {
    inset <= 0.dp -> shape
    shape === CollectionArtworkShape -> ConcentricCollectionArtworkShape(inset)
    shape is SquircleShape -> ConcentricSquircleShape(shape, inset)
    else -> shape
}

private class ConcentricCollectionArtworkShape(private val inset: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val insetPx = with(density) { inset.toPx() }
        val outerSize = Size(size.width + insetPx * 2f, size.height + insetPx * 2f)
        val innerRadius = with(density) {
            (outerSize.minDimension * IrideExpansionMotion.ArtworkCornerFraction - insetPx)
                .coerceAtLeast(0f)
                .toDp()
        }
        return FolioShape(innerRadius).createOutline(size, layoutDirection, density)
    }
}

private class ConcentricSquircleShape(
    private val outerShape: SquircleShape,
    private val inset: Dp,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val insetPx = with(density) { inset.toPx() }
        val outerSize = Size(size.width + insetPx * 2f, size.height + insetPx * 2f)

        fun innerCorner(corner: CornerSize): Dp = with(density) {
            (corner.toPx(outerSize, this) - insetPx).coerceAtLeast(0f).toDp()
        }

        return SquircleShape(
            topStart = innerCorner(outerShape.topStart),
            topEnd = innerCorner(outerShape.topEnd),
            bottomEnd = innerCorner(outerShape.bottomEnd),
            bottomStart = innerCorner(outerShape.bottomStart),
            cornerSmoothing = outerShape.cornerSmoothing,
        ).createOutline(size, layoutDirection, density)
    }
}
