package com.metrolist.music.ui.component

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.utils.drawIrideArtworkBorder

/** The artist and square-artwork pages share the same panel, ink depth and controls. */
internal class IrideExpansionContentMotion(
    val anchor: IrideExpansionAnchor,
    val progress: State<Float>,
    val gesture: IridePanelGestureMotion,
    private val artistPortrait: Boolean,
    private val heldFraction: State<Float?>? = null,
) {
    var frame by mutableStateOf(Rect.Zero)
    val fraction: Float get() = heldFraction?.value ?: progress.value.coerceIn(0f, 1f)
    val pageAlpha: Float get() {
        val held = heldFraction?.value ?: return 1f
        return if (held > 0f) (progress.value / held).coerceIn(0f, 1f) else 0f
    }
    val detail: Float get() = IrideExpansionMotion.detailProgress(fraction, gesture.progress)
    val playlistBrandAlpha: Float get() = 1f - IrideExpansionMotion.smoothstep(0f, 1f, fraction)
    val source: Rect get() = anchor.at(fraction).bounds
    val draggedFrame: Rect get() = gesture.frame(frame)
    val aperture: Rect get() = if (artistPortrait) {
        IrideExpansionMotion.artistAperture(source, draggedFrame, fraction)
    } else {
        IrideExpansionMotion.aperture(source, draggedFrame, fraction)
    }

    fun contentAlpha(closing: Boolean): Float = when {
        !closing -> IrideExpansionMotion.contentAlpha(fraction)
        artistPortrait -> IrideExpansionMotion.artistClosingContentAlpha(detail)
        else -> IrideExpansionMotion.closingContentAlpha(detail)
    }
}

internal val LocalIrideExpansionContentMotion = staticCompositionLocalOf<IrideExpansionContentMotion?> { null }

@Composable
internal fun rememberIrideExpansionMotion(
    anchor: IrideExpansionAnchor?,
    visibility: AnimatedVisibilityScope?,
    active: Boolean,
    onDismiss: () -> Boolean,
    artistPortrait: Boolean = false,
    heldFraction: State<Float?>? = null,
): IrideExpansionContentMotion? {
    val gesture = rememberIridePanelGesture(
        enabled = active && anchor != null && visibility?.transition?.targetState == EnterExitState.Visible,
        onDismiss = onDismiss,
    )
    if (anchor == null || visibility == null) return null
    val progress = visibility.transition.animateFloat(
        transitionSpec = {
            IrideExpansionMotion.flightSpec(opening = targetState == EnterExitState.Visible)
        },
        label = "artworkExpansion",
    ) { if (!active || it == EnterExitState.Visible) 1f else 0f }
    val backdrop = LocalIrideExpansionBackdrop.current
    val pageEntryId = LocalCollectionSourceEntry.current
    SideEffect { if (active) backdrop?.bindProgress(pageEntryId, progress) }
    return remember(anchor, progress, gesture, artistPortrait, heldFraction) {
        IrideExpansionContentMotion(anchor, progress, gesture, artistPortrait, heldFraction)
    }
}

internal fun Modifier.measureIrideExpansion(motion: IrideExpansionContentMotion?): Modifier =
    if (motion == null) this else onGloballyPositioned { motion.frame = it.irideUnclippedBoundsInWindow() }

internal fun Modifier.clipIrideExpansion(motion: IrideExpansionContentMotion?): Modifier =
    if (motion == null) this else drawWithContent {
        val frame = motion.frame
        if (frame.isEmpty) return@drawWithContent
        val p = motion.fraction
        if (p >= 1f && !motion.gesture.backActive) {
            drawContent()
            return@drawWithContent
        }
        val clip = IrideExpansionMotion.viewportClip(motion.anchor.at(p), frame, p).translate(-frame.topLeft)
        if (!clip.isEmpty) clipRect(clip.left, clip.top, clip.right, clip.bottom) { this@drawWithContent.drawContent() }
    }

@Composable
internal fun irideExpansionOverlayModifier(renderInOverlay: () -> Boolean): Modifier {
    val scope = LocalSharedTransitionScope.current ?: return Modifier
    return with(scope) {
        Modifier.renderInSharedTransitionScopeOverlay(renderInOverlay = renderInOverlay, zIndexInOverlay = 1f)
    }
}

/** Window bounds without clipping by a shelf or by the display's edge. */
internal fun LayoutCoordinates.irideUnclippedBoundsInWindow(): Rect = Rect(
    localToWindow(Offset.Zero),
    localToWindow(Offset(size.width.toFloat(), size.height.toFloat())),
)

private data class ExpansionPanelShape(
    val width: Float,
    val height: Float,
    val radius: Float,
    val continuousCorners: Boolean,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val panelSize = Size(width, height)
        if (!continuousCorners || radius >= panelSize.minDimension / 2f) {
            return Outline.Rounded(RoundRect(Rect(Offset.Zero, panelSize), CornerRadius(radius)))
        }
        return FolioShape(with(density) { radius.toDp() }).createOutline(panelSize, layoutDirection, density)
    }
}

/** The portrait tile uses a native round-rect outline. */
internal data class ArtistReturnPhotoShape(val roundness: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(Rect(Offset.Zero, size), CornerRadius(size.minDimension * roundness)))
}

@Composable
internal fun rememberIrideExpansionCornerRadius(): Dp {
    val corners = rememberDeviceCornerInfo()
    val radius = maxOf(corners.bottomLeftRadiusPx, corners.bottomRightRadiusPx)
    return if (radius > 0f) with(LocalDensity.current) { radius.toDp() } else 24.dp
}

@Composable
internal fun irideExpansionPanelModifier(
    motion: IrideExpansionContentMotion,
    sourceRoundness: Float,
    continuousCorners: Boolean = true,
    tileBorder: Color? = null,
): Modifier {
    val cornerRadius = rememberIrideExpansionCornerRadius()
    val deviceRadius = with(LocalDensity.current) { cornerRadius.toPx() }
    val layer = Modifier.graphicsLayer {
        val frame = motion.frame
        if (frame.width <= 0f || frame.height <= 0f) {
            alpha = 0f
            shape = RectangleShape
            clip = false
            return@graphicsLayer
        }
        val fraction = motion.fraction
        alpha = if (fraction <= 0f) 0f else 1f
        val source = motion.source
        val aperture = motion.aperture
        val scale = (aperture.width / frame.width).coerceAtLeast(0.001f)
        transformOrigin = TransformOrigin(0f, 0f)
        scaleX = scale
        scaleY = scale
        translationX = aperture.left - frame.left
        translationY = aperture.top - frame.top
        val width = aperture.width / scale
        val height = aperture.height / scale
        val sourceRadius = minOf(source.width, source.height) * sourceRoundness
        val radius = (IrideExpansionMotion.cornerRadius(source, frame, aperture, sourceRadius, deviceRadius, fraction) / scale)
            .coerceAtMost(minOf(width, height) / 2f)
        shape = ExpansionPanelShape(width, height, radius, continuousCorners)
        clip = true
    }
    if (tileBorder == null) return layer
    return layer.drawWithContent {
        drawContent()
        val p = motion.fraction
        val alpha = 1f - IrideExpansionMotion.smoothstep(0f, 0.66f, motion.detail)
        val frame = motion.frame
        if (alpha <= 0f || frame.isEmpty || p <= 0f) return@drawWithContent
        val source = motion.source
        val aperture = motion.aperture
        val panelScale = (aperture.width / frame.width).coerceAtLeast(0.001f)
        val bounds = aperture.size / panelScale
        val radius = IrideExpansionMotion.cornerRadius(
            source, frame, aperture, source.size.minDimension * sourceRoundness, deviceRadius, p,
        ) / panelScale
        val roundness = radius / bounds.minDimension.coerceAtLeast(1f)
        val width = StarSoundFolio.PanelBorderWidth.toPx() / panelScale
        drawIrideArtworkBorder(width, tileBorder.copy(alpha = tileBorder.alpha * alpha), ArtistReturnPhotoShape(roundness), bounds)
    }
}

internal fun irideExpansionContentModifier(motion: IrideExpansionContentMotion, closing: Boolean): Modifier =
    Modifier.graphicsLayer {
        val p = motion.fraction
        alpha = motion.contentAlpha(closing)
        val frame = motion.frame
        if (frame.width > 0f && frame.height > 0f) {
            val aperture = motion.aperture
            val panelScale = (aperture.width / frame.width).coerceAtLeast(0.001f)
            val contentScale = minOf(panelScale, aperture.height / frame.height, 1f)
            scaleX = contentScale / panelScale
            scaleY = contentScale / panelScale
            transformOrigin = TransformOrigin(0f, 0f)
            translationX = (aperture.width - frame.width * contentScale) / (2f * panelScale)
            translationY = ((aperture.height - frame.height * contentScale) / 2f +
                frame.height * 0.35f * (1f - p)) / panelScale
        }
    }

internal fun irideExpansionControlsModifier(motion: IrideExpansionContentMotion?, closing: Boolean): Modifier = Modifier.graphicsLayer {
    alpha = motion?.contentAlpha(closing) ?: 1f
}

/** Draw inside the panel's own clip, in its unscaled coordinates. */
internal fun Modifier.irideExpansionReturnArtwork(
    motion: IrideExpansionContentMotion,
    alphaAt: (Float) -> Float = IrideExpansionMotion::returnArtworkAlpha,
    drawArtwork: DrawScope.(bounds: Rect, panelScale: Float) -> Unit,
): Modifier {
    val opacity = Paint()
    return drawBehind {
        val alpha = alphaAt(motion.detail)
        val restingFrame = motion.frame
        if (alpha <= 0f || restingFrame.isEmpty) return@drawBehind
        val panel = motion.aperture
        val panelScale = (panel.width / restingFrame.width).coerceAtLeast(0.001f)
        val bounds = Rect(Offset.Zero, Size(panel.width / panelScale, panel.height / panelScale))
        drawWithArtworkAlpha(bounds, opacity, alpha) { drawArtwork(bounds, panelScale) }
    }
}

internal inline fun DrawScope.drawWithArtworkAlpha(bounds: Rect, paint: Paint, alpha: Float, draw: () -> Unit) {
    if (alpha <= 0f) return
    if (alpha >= 1f) {
        draw()
        return
    }
    val canvas = drawContext.canvas
    paint.alpha = alpha
    canvas.saveLayer(bounds, paint)
    try {
        draw()
    } finally {
        canvas.restore()
    }
}

internal fun DrawScope.drawIrideReturnArtwork(image: ImageBitmap, bounds: Rect) {
    val coverScale = maxOf(bounds.width / image.width, bounds.height / image.height)
    val x = bounds.center.x - image.width * coverScale / 2f
    val y = bounds.center.y - image.height * coverScale / 2f
    translate(x, y) { scale(coverScale, pivot = Offset.Zero) { drawImage(image) } }
}
