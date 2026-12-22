// Adapted for StarSound on 2026-12-20 from Mochy Music (GPL-3.0), realidkroo and contributors.
// https://github.com/realidkroo/Mochy-Music/tree/bb90ad3f0577347d4fffff4115501c94669076bc/app/src/main/kotlin/com/mochyy/mochymusic
// ui/player/BackdropBlurTransformation.kt, ui/component/detail/PlaylistDetail.kt,
// ui/theme/CoverThemeColor.kt and ui/theme/ArtworkPaletteRepository.kt
package com.metrolist.music.ui.component

import androidx.compose.animation.core.animateFloatAsState
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import coil3.imageLoader
import coil3.toBitmap
import coil3.request.SuccessResult
import coil3.request.crossfade
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.palette.graphics.Palette
import coil3.request.ImageRequest
import coil3.request.allowHardware
import com.metrolist.music.ui.utils.resize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

@Composable
internal fun albumCoverSize(): Dp = (LocalConfiguration.current.screenWidthDp * 0.72f).dp.coerceAtMost(340.dp)

internal data class CollectionBackdrop(val image: ImageBitmap, val surface: Color, val status: Color)

// One small decode per tile supplies the blur and both tints in the same frame.
private val backdrops = LruCache<List<Any>, CollectionBackdrop>(40)

@Composable
internal fun rememberCollectionBackdrop(models: List<Any>, albumCover: Bitmap? = null, fromCoverOnly: Boolean = false): CollectionBackdrop? {
    val context = LocalContext.current
    val keys = remember(models) { models.take(4).map { if (it is String) it.resize(544, 544) else it } }
    val state = remember(keys) { mutableStateOf(backdrops.get(keys)) }
    LaunchedEffect(keys, albumCover, fromCoverOnly) {
        if (keys.isEmpty() || state.value != null || (fromCoverOnly && albumCover == null)) return@LaunchedEffect
        val backdrop = withContext(Dispatchers.IO) {
            val edge = 96
            val bitmap = createBitmap(edge, edge)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            val tiles = if (keys.size == 1) keys else List(4) { keys[it % keys.size] }
            val tileEdge = if (tiles.size == 1) edge else edge / 2
            val decoded = mutableMapOf<Any, Bitmap>()
            tiles.forEachIndexed { index, model ->
                val source = decoded.getOrPut(model) {
                    if (albumCover != null) {
                        val sample = Bitmap.createScaledBitmap(albumCover, edge, edge, true)
                        return@getOrPut if (android.os.Build.VERSION.SDK_INT >= 26 && sample.config == Bitmap.Config.HARDWARE) {
                            sample.copy(Bitmap.Config.ARGB_8888, false) ?: return@forEachIndexed
                        } else sample
                    }
                    val request = ImageRequest.Builder(context).data(model).size(edge)
                        .allowHardware(false).crossfade(false).build()
                    (context.imageLoader.execute(request) as? SuccessResult)?.image?.toBitmap()
                        ?: return@forEachIndexed
                }
                val x = index % 2 * tileEdge
                val y = index / 2 * tileEdge
                val side = minOf(source.width, source.height)
                val left = (source.width - side) / 2
                val top = (source.height - side) / 2
                canvas.drawBitmap(source, Rect(left, top, left + side, top + side), Rect(x, y, x + tileEdge, y + tileEdge), paint)
            }
            if (decoded.isEmpty()) return@withContext null
            val bottom = Palette.from(bitmap).setRegion(0, (edge * 0.62f).toInt(), edge, edge)
                .maximumColorCount(12).generate().dominantSwatch?.rgb
            val pixels = IntArray(edge * edge)
            bitmap.getPixels(pixels, 0, edge, 0, 0, edge, edge)
            boxBlurPixels(pixels, edge, edge, 6)
            bitmap.setPixels(pixels, 0, edge, 0, 0, edge, edge)
            val surface = Color(darken(bottom ?: bitmap.getPixel(edge / 2, edge - 1)))
            val top = bitmap.getPixel(edge / 2, edge / 10)
            CollectionBackdrop(bitmap.asImageBitmap(), surface, Color(darken(top)))
        } ?: return@LaunchedEffect
        backdrops.put(keys, backdrop)
        state.value = backdrop
    }
    return state.value
}

private fun darken(argb: Int): Int {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(argb, hsl)
    hsl[1] = (hsl[1] * 0.9f).coerceAtMost(0.62f)
    hsl[2] = (hsl[2] * 0.5f).coerceIn(0.09f, 0.3f)
    return ColorUtils.HSLToColor(hsl)
}

// Both the cover and the status bar read this during drawing, including during search.
internal class CoverScroll(
    val height: Dp,
    private val heightPx: Float,
    private val list: LazyListState,
    private val searchFade: State<Float>,
) {
    val progress: Float
        get() = if (list.firstVisibleItemIndex > 0) 1f
        else maxOf(searchFade.value, (list.firstVisibleItemScrollOffset / heightPx).coerceIn(0f, 1f))

    fun fade(): Float = IrideExpansionMotion.smoothstep(0.2f, 0.85f, progress)
}

@Composable
internal fun rememberCoverScroll(
    list: LazyListState,
    coverSize: Dp,
    reducedMotion: Boolean,
    searching: Boolean = false,
): CoverScroll {
    val searchFade = animateFloatAsState(
        if (searching) 1f else 0f,
        if (reducedMotion) snap() else tween(300),
        label = "coverSearchFade",
    )
    val height = iridePageStatusBarTopPadding() + 78.dp + coverSize + AlbumTitleGap + 120.dp
    val heightPx = with(LocalDensity.current) { height.toPx() }
    return remember(list, height, heightPx, searchFade) { CoverScroll(height, heightPx, list, searchFade) }
}

@Composable
internal fun AlbumCoverBackground(
    backdrop: CollectionBackdrop,
    themeColor: Color,
    scroll: CoverScroll,
    reducedMotion: Boolean,
) {
    val background = animateColorAsState(
        targetValue = themeColor,
        animationSpec = if (reducedMotion) snap() else tween(600),
        label = "albumTheme",
    )

    Box(Modifier.fillMaxSize().drawBehind { drawRect(background.value) }) {
        PlaylistClassicBackdrop(backdrop, scroll, background, reducedMotion)
    }
}

private const val CoverFollow = 0.8f
private const val ClassicBackdropScrollZoom = 0.22f

// the squared style's backdrop: its own cover blurred big behind the square, fading down into the page colour and zooming as it scrolls away
@Composable
private fun PlaylistClassicBackdrop(
    backdrop: CollectionBackdrop,
    scroll: CoverScroll,
    background: State<Color>,
    reducedMotion: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(scroll.height)
            .invalidateFrostOnChanges {
                scroll.progress
                background.value
            }
            .graphicsLayer {
                val p = if (reducedMotion) 0f else scroll.progress
                translationY = -p * size.height * CoverFollow
                val zoom = 1f + p * ClassicBackdropScrollZoom
                scaleX = zoom
                scaleY = zoom
                transformOrigin = TransformOrigin(0.5f, 0.35f)
            }
            .drawWithContent {
                drawContent()
                // fading it by laying the page's own colour over it keeps it one layer, no offscreen pass while scrolling
                val fade = scroll.fade()
                if (fade > 0f) drawRect(background.value.copy(alpha = fade))
            }
            .artistPortraitFadeIntoBackground(fadeStart = 0.78f, fadeEnd = 1f),
    ) {
        Image(
            bitmap = backdrop.image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val top = Brush.verticalGradient(
                        0f to backdrop.status.copy(alpha = 0.38f),
                        1f to Color.Transparent,
                        endY = size.height * 0.25f,
                    )
                    // tinted a touch all the way down so the sharp square stands off it, then sinking into the page
                    val bottomMask = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.18f),
                        0.5f to Color.White.copy(alpha = 0.4f),
                        0.85f to Color.White.copy(alpha = 0.92f),
                        1f to Color.White,
                    )
                    onDrawBehind {
                        drawRect(
                            brush = bottomMask,
                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                                background.value,
                                androidx.compose.ui.graphics.BlendMode.Modulate,
                            ),
                        )
                        drawRect(top, size = Size(size.width, size.height * 0.25f))
                    }
                }
        )
    }
}

// three sliding-window box passes give a gaussian blur in o(w*h) regardless of radius, reusing one line buffer
private fun boxBlurPixels(pixels: IntArray, width: Int, height: Int, radius: Int) {
    if (radius <= 0 || width <= 1 || height <= 1) return
    val r = radius.coerceAtMost(max(width, height) - 1)
    val scratch = IntArray(max(width, height))
    repeat(3) {
        if (width > 1) boxBlurHorizontal(pixels, width, height, r.coerceAtMost(width - 1), scratch)
        if (height > 1) boxBlurVertical(pixels, width, height, r.coerceAtMost(height - 1), scratch)
    }
}

private fun boxBlurHorizontal(pixels: IntArray, width: Int, height: Int, radius: Int, row: IntArray) {
    if (radius <= 0) return
    val win = radius * 2 + 1
    val last = width - 1
    for (y in 0 until height) {
        val rowStart = y * width
        System.arraycopy(pixels, rowStart, row, 0, width)
        val first = row[0]
        var a = ((first ushr 24) and 0xFF) * (radius + 1)
        var r = ((first ushr 16) and 0xFF) * (radius + 1)
        var g = ((first ushr 8) and 0xFF) * (radius + 1)
        var b = (first and 0xFF) * (radius + 1)
        for (i in 1..radius) {
            val p = row[if (i <= last) i else last]
            a += (p ushr 24) and 0xFF
            r += (p ushr 16) and 0xFF
            g += (p ushr 8) and 0xFF
            b += p and 0xFF
        }
        for (x in 0 until width) {
            pixels[rowStart + x] = ((a / win) shl 24) or ((r / win) shl 16) or ((g / win) shl 8) or (b / win)
            val addIdx = x + radius + 1
            val subIdx = x - radius
            val add = row[if (addIdx <= last) addIdx else last]
            val sub = row[if (subIdx >= 0) subIdx else 0]
            a += ((add ushr 24) and 0xFF) - ((sub ushr 24) and 0xFF)
            r += ((add ushr 16) and 0xFF) - ((sub ushr 16) and 0xFF)
            g += ((add ushr 8) and 0xFF) - ((sub ushr 8) and 0xFF)
            b += (add and 0xFF) - (sub and 0xFF)
        }
    }
}

private fun boxBlurVertical(pixels: IntArray, width: Int, height: Int, radius: Int, col: IntArray) {
    if (radius <= 0) return
    val win = radius * 2 + 1
    val last = height - 1
    for (x in 0 until width) {
        for (y in 0 until height) col[y] = pixels[y * width + x]
        val first = col[0]
        var a = ((first ushr 24) and 0xFF) * (radius + 1)
        var r = ((first ushr 16) and 0xFF) * (radius + 1)
        var g = ((first ushr 8) and 0xFF) * (radius + 1)
        var b = (first and 0xFF) * (radius + 1)
        for (i in 1..radius) {
            val p = col[if (i <= last) i else last]
            a += (p ushr 24) and 0xFF
            r += (p ushr 16) and 0xFF
            g += (p ushr 8) and 0xFF
            b += p and 0xFF
        }
        for (y in 0 until height) {
            pixels[y * width + x] = ((a / win) shl 24) or ((r / win) shl 16) or ((g / win) shl 8) or (b / win)
            val addIdx = y + radius + 1
            val subIdx = y - radius
            val add = col[if (addIdx <= last) addIdx else last]
            val sub = col[if (subIdx >= 0) subIdx else 0]
            a += ((add ushr 24) and 0xFF) - ((sub ushr 24) and 0xFF)
            r += ((add ushr 16) and 0xFF) - ((sub ushr 16) and 0xFF)
            g += ((add ushr 8) and 0xFF) - ((sub ushr 8) and 0xFF)
            b += (add and 0xFF) - (sub and 0xFF)
        }
    }
}
