package com.metrolist.music.ui.component

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
private fun rememberGradientElapsedTime(): State<Double> {
    val elapsed = remember { mutableStateOf(0.0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var previousFrame: Long? = null
            while (true) {
                withFrameNanos { frame ->
                    previousFrame?.let { previous ->
                        elapsed.value += (frame - previous) / 1_000_000_000.0
                    }
                    previousFrame = frame
                }
            }
        }
    }
    return elapsed
}

private fun gradientAngle(elapsedSeconds: Double, durationMillis: Int): Float {
    val cycleMillis = elapsedSeconds * 1_000.0 % (durationMillis * 2.0)
    val progress = if (cycleMillis <= durationMillis) {
        cycleMillis / durationMillis
    } else {
        (durationMillis * 2.0 - cycleMillis) / durationMillis
    }
    return (progress * PI * 2.0).toFloat()
}

internal data class GradientArtwork<T>(
    val displayed: T,
    val incoming: T? = null,
    val progress: () -> Float = { 0f },
)

internal data class GradientArtworkFrame<T>(
    val base: GradientArtwork<T>,
    val overlay: GradientArtwork<T>?,
    val progress: Float,
    val revealFromLeft: Boolean?,
)

@Composable
internal fun BetterAnimatedGradientBackground(
    thumbnail: Bitmap?,
    modifier: Modifier = Modifier,
    incomingThumbnail: Bitmap? = null,
    crossfadeProgress: () -> Float = { 0f },
    saturation: Float = 1.60f,
    artworkOpacity: Float = 1f,
    grainOpacity: Float = StarSoundFolio.BackgroundGrainOpacity,
    fallbackColor: Color = Color(0xFF39465D),
    pagerFrame: (() -> GradientArtworkFrame<ImageBitmap>?)? = null,
    renderScale: Float = 1f,
) {
    val albumImage = remember(thumbnail) { thumbnail?.asImageBitmap() }
    val incomingAlbumImage = remember(incomingThumbnail) { incomingThumbnail?.asImageBitmap() }
    val saturationFilter = remember(saturation) {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(saturation) })
    }

    val elapsedSeconds by rememberGradientElapsedTime()

    Box(
        modifier = modifier
            .fillMaxSize()
            .invalidateFrostOnChanges {
                elapsedSeconds
                crossfadeProgress()
                pagerFrame?.invoke()?.let {
                    it.base.progress()
                    it.overlay?.progress?.invoke()
                }
            }
            .graphicsLayer {
                alpha = artworkOpacity
                colorFilter = saturationFilter
            }
            .irideBackgroundGrain(opacity = grainOpacity),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (renderScale == 1f) Modifier else Modifier.layout { measurable, constraints ->
                        val width = constraints.maxWidth
                        val height = constraints.maxHeight
                        val layer = measurable.measure(
                            Constraints.fixed((width * renderScale).roundToInt(), (height * renderScale).roundToInt()),
                        )
                        layout(width, height) {
                            if (layer.width > 0 && layer.height > 0) {
                                layer.placeWithLayer(0, 0) {
                                    scaleX = width.toFloat() / layer.width
                                    scaleY = height.toFloat() / layer.height
                                    transformOrigin = TransformOrigin(0f, 0f)
                                }
                            }
                        }
                    },
                )
                .blur(120.dp * renderScale),
        ) {
            val w = size.width
            val h = size.height
            val maxDim = max(w, h)
            val elapsed = elapsedSeconds
            val angle0 = gradientAngle(elapsed, 174_533)
            val angle1 = gradientAngle(elapsed, 65_450)
            val angle2 = gradientAngle(elapsed, 87_268)
            val angle3 = gradientAngle(elapsed, 130_900)

            val baseColor = Color(0xFF0D0D0D)
            val frame = pagerFrame?.invoke()
            if (frame == null && albumImage == null) {
                drawRect(Brush.verticalGradient(listOf(lerp(baseColor, fallbackColor, 0.75f), baseColor)))
            } else {
                drawRect(baseColor)
            }

            fun drawArtwork(image: ImageBitmap) {
                val sz0 = (maxDim * 3.0f).toInt()
                withTransform({
                    translate(w / 2f, h / 2f)
                    rotate(Math.toDegrees(angle0.toDouble()).toFloat())
                }) {
                    drawImage(image, dstOffset = IntOffset(-sz0 / 2, -sz0 / 2), dstSize = IntSize(sz0, sz0), filterQuality = FilterQuality.Low)
                }

                val sz1 = (maxDim * 2.5f).toInt()
                withTransform({
                    translate(w / 2f, h / 2f)
                    rotate(-Math.toDegrees(angle1.toDouble()).toFloat())
                }) {
                    drawImage(image, dstOffset = IntOffset(-sz1 / 2, -sz1 / 2), dstSize = IntSize(sz1, sz1), filterQuality = FilterQuality.Low)
                }

                val oa2 = -(angle2 * 0.75f).toDouble()
                val cx2 = w / 2f + (maxDim * 0.18f) * cos(oa2).toFloat()
                val cy2 = h / 2f + (maxDim * 0.18f) * sin(oa2).toFloat()
                val sz2 = (maxDim * 2.2f).toInt()
                withTransform({
                    translate(cx2, cy2)
                    rotate(-Math.toDegrees(angle2.toDouble()).toFloat())
                }) {
                    drawImage(image, dstOffset = IntOffset(-sz2 / 2, -sz2 / 2), dstSize = IntSize(sz2, sz2), filterQuality = FilterQuality.Low)
                }

                val oa3 = (angle3 * 0.5f).toDouble()
                val cx3 = w / 2f + (maxDim * 0.22f) * cos(oa3).toFloat()
                val cy3 = h / 2f + (maxDim * 0.22f) * sin(oa3).toFloat()
                val sz3 = (maxDim * 2.0f).toInt()
                withTransform({
                    translate(cx3, cy3)
                    rotate(Math.toDegrees(angle3.toDouble()).toFloat())
                }) {
                    drawImage(image, dstOffset = IntOffset(-sz3 / 2, -sz3 / 2), dstSize = IntSize(sz3, sz3), filterQuality = FilterQuality.Low)
                }
            }

            if (frame != null) {
                // The canvas blur softens the split after both pages have been drawn.
                drawGradientArtworkFrame(
                    frame,
                    featherReveal = Build.VERSION.SDK_INT < Build.VERSION_CODES.S,
                    drawArtwork = ::drawArtwork,
                )
            } else {
                albumImage?.let(::drawArtwork)
                if (incomingAlbumImage != null) {
                    drawGradientCrossfade(crossfadeProgress()) { drawArtwork(incomingAlbumImage) }
                }
            }

            drawRect(Color.Black.copy(alpha = 0.30f))
        }
    }
}

internal fun <T> DrawScope.drawGradientArtworkFrame(
    frame: GradientArtworkFrame<T>,
    featherReveal: Boolean,
    drawArtwork: (T) -> Unit,
) {
    fun drawLayer(layer: GradientArtwork<T>) {
        val incoming = layer.incoming
        val progress = if (incoming == null) 0f else layer.progress()
        if (progress < 1f) drawArtwork(layer.displayed)
        if (incoming != null) drawGradientCrossfade(progress) { drawArtwork(incoming) }
    }

    val overlay = frame.overlay
    val progress = frame.progress
    val fromLeft = frame.revealFromLeft
    if (overlay == null || progress <= 0f) {
        drawLayer(frame.base)
    } else if (progress >= 1f) {
        drawLayer(overlay)
    } else if (fromLeft == null) {
        drawLayer(frame.base)
        drawGradientCrossfade(progress) { drawLayer(overlay) }
    } else if (featherReveal) {
        drawLayer(frame.base)
        drawArtworkReveal(progress, fromLeft) { drawLayer(overlay) }
    } else {
        // The blur repeats pixels at the canvas edge. Fade narrow strips before they exit.
        val edgeFadeRange = .10f
        if (progress > 1f - edgeFadeRange) {
            drawLayer(overlay)
            val remaining = 1f - progress
            clipArtworkReveal(remaining, !fromLeft) {
                drawGradientCrossfade(remaining / edgeFadeRange) { drawLayer(frame.base) }
            }
        } else {
            drawLayer(frame.base)
            clipArtworkReveal(progress, fromLeft) {
                drawGradientCrossfade(progress / edgeFadeRange) { drawLayer(overlay) }
            }
        }
    }
}

private inline fun DrawScope.clipArtworkReveal(progress: Float, fromLeft: Boolean, drawArtwork: () -> Unit) {
    if (fromLeft) clipRect(right = size.width * progress) { drawArtwork() }
    else clipRect(left = size.width * (1f - progress)) { drawArtwork() }
}

private inline fun DrawScope.drawGradientCrossfade(progress: Float, drawArtwork: () -> Unit) {
    if (progress <= 0f) return
    if (progress >= 1f) {
        drawArtwork()
        return
    }
    drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(0f, 0f, size.width, size.height), Paint().apply { alpha = progress })
        try {
            drawArtwork()
        } finally {
            canvas.restore()
        }
    }
}

internal fun DrawScope.drawArtworkReveal(progress: Float, fromLeft: Boolean, drawArtwork: DrawScope.() -> Unit) {
    if (progress <= 0f || size.width <= 0f || size.height <= 0f) return
    if (progress >= 1f) {
        drawArtwork()
        return
    }

    val width = size.width
    val split = width * if (fromLeft) progress else 1f - progress
    val feather = minOf(width * 0.07f, split, width - split)
    val start = split - feather
    val end = split + feather
    val left = if (fromLeft) 0f else start
    val right = if (fromLeft) end else width
    val mask = Brush.horizontalGradient(
        colors = if (fromLeft) listOf(Color.Black, Color.Transparent) else listOf(Color.Transparent, Color.Black),
        startX = start,
        endX = end,
    )
    drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(left, 0f, right, size.height), Paint())
        try {
            clipRect(left = left, right = right) {
                drawArtwork()
                drawRect(mask, blendMode = BlendMode.DstIn)
            }
        } finally {
            canvas.restore()
        }
    }
}
