/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.search

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.shared.ui.sharedArtworkOverlayBorder
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.fillSubtle
import com.metrolist.music.ui.theme.strokeCard
import com.metrolist.music.ui.theme.textPrimary
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.ui.graphics.Canvas as BitmapCanvas

const val SearchGenreCoverSide = 384
const val SearchGenreArtistSide = 216
const val SearchGenreGridBlockSize = 7

data class SearchGenreCardArtwork(
    val image: ImageBitmap,
    val accent: Int?,
)

private val genreCardHeights = listOf(160, 100, 180, 90, 114, 184, 90)

internal fun searchGenreCardHeight(index: Int): Int = genreCardHeights[index % genreCardHeights.size]

@Composable
fun SharedSearchGenreGridBlock(
    genres: List<SearchGenre>,
    artwork: Map<String, SearchGenreCardArtwork>,
    onGenreClick: (SearchGenre) -> Unit,
    fallbackArtwork: @Composable (SearchGenre) -> Painter,
) {
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val gap = 10.dp * scale

    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = gap / 2)) {
        val columnWidth = ((maxWidth - gap) / 2).coerceAtLeast(0.dp)
        val starts = remember(genres, scale) {
            val ends = FloatArray(2)
            genres.mapIndexed { index, _ ->
                val column = if (ends[0] <= ends[1]) 0 else 1
                val top = ends[column]
                ends[column] += searchGenreCardHeight(index) * scale + gap.value
                column to top.dp
            }
        }
        val height = starts.indices.maxOf { starts[it].second + searchGenreCardHeight(it).dp * scale }
        Box(Modifier.fillMaxWidth().height(height)) {
            genres.forEachIndexed { index, genre ->
                val (column, top) = starts[index]
                val nominalHeight = searchGenreCardHeight(index)
                SharedSearchGenreCard(
                    genre = genre,
                    artwork = artwork[genre.name],
                    tall = nominalHeight >= 150,
                    onClick = { onGenreClick(genre) },
                    fallbackArtwork = { fallbackArtwork(genre) },
                    modifier = Modifier
                        .align(if (column == 0) Alignment.TopStart else Alignment.TopEnd)
                        .offset(y = top)
                        .width(columnWidth)
                        .height(nominalHeight.dp * scale),
                )
            }
        }
    }
}

@Composable
private fun SharedSearchGenreCard(
    genre: SearchGenre,
    artwork: SearchGenreCardArtwork?,
    tall: Boolean,
    onClick: () -> Unit,
    fallbackArtwork: @Composable () -> Painter,
    modifier: Modifier,
) {
    val shape = remember { FolioShape(18.dp) }
    val coverShape = remember { FolioShape(10.dp) }
    val tint = artwork?.accent?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
    val variation = remember(genre) { genre.name.sumOf { it.code } % 3 }
    val titleStyle = if (tall) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium
    val titlePadding = 10.dp
    val titleSpace = with(LocalDensity.current) { titleStyle.lineHeight.toDp() } + titlePadding + 4.dp

    BoxWithConstraints(
        modifier.clip(shape)
            .background(MaterialTheme.colorScheme.fillSubtle)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        val inset = minOf(10.dp, maxWidth * 0.06f)
        val tallArtworkHeight = (maxHeight - titleSpace).coerceAtLeast(0.dp)
        val coverSize = if (tall) {
            minOf(maxWidth * 0.58f, (tallArtworkHeight - inset * 2).coerceAtLeast(0.dp), 140.dp)
        } else {
            minOf(maxWidth * 0.53f, maxHeight * 0.59f, 130.dp)
        }
        val portraitSize = if (tall) {
            minOf(coverSize * 0.76f, (maxWidth - coverSize - inset * 2).coerceAtLeast(0.dp))
        } else {
            coverSize * 0.58f
        }
        val overlap = minOf(9.dp, portraitSize * 0.20f)
        val tallCoverTop = (tallArtworkHeight - coverSize - inset).coerceAtLeast(0.dp)
        val portraitTop = if (tall) {
            (tallCoverTop - portraitSize * 0.28f).coerceAtLeast(inset)
        } else {
            (maxHeight - coverSize * 1.07f - portraitSize + overlap).coerceAtLeast(0.dp)
        }
        val coverAnchor = if (tall) {
            Modifier.align(Alignment.TopEnd)
                .offset(x = -(inset + portraitSize - overlap), y = tallCoverTop)
                .size(coverSize)
        } else {
            Modifier.align(Alignment.BottomEnd)
                .offset(x = -coverSize * 0.06f, y = -coverSize * 0.07f)
                .size(coverSize)
                .rotate(6f)
        }

        if (artwork != null) {
            Box(Modifier.matchParentSize().genreArtworkGradient(tint, variation))
            GenreCover(artwork, IntOffset.Zero, SearchGenreCoverSide, coverShape, coverAnchor)
            GenreCover(
                artwork, IntOffset(0, SearchGenreCoverSide), SearchGenreArtistSide, CircleShape,
                Modifier.align(Alignment.TopEnd)
                    .offset(x = -inset, y = portraitTop)
                    .size(portraitSize),
            )
        } else {
            Image(
                painter = fallbackArtwork(),
                contentDescription = null,
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.textPrimary),
                alpha = 0.24f,
                contentScale = ContentScale.Inside,
                modifier = coverAnchor,
            )
        }

        BasicText(
            text = genre.name,
            style = titleStyle.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.textPrimary),
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = titleStyle.fontSize, stepSize = 0.5.sp),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart)
                .width(if (tall) maxWidth else maxWidth - coverSize * 1.12f)
                .padding(start = 13.dp, end = if (tall) 13.dp else 4.dp, bottom = titlePadding),
        )
    }
}

private fun Modifier.genreArtworkGradient(color: Color, variation: Int): Modifier = drawWithCache {
    val width = 192
    val height = 96
    val gradient = ImageBitmap(width, height)
    val canvas = BitmapCanvas(gradient)
    val paint = Paint().apply { isAntiAlias = false }
    val ltr = layoutDirection == LayoutDirection.Ltr
    val colors = List(17) { stop ->
        val progress = stop / 16f
        val eased = progress * progress * (3f - 2f * progress)
        color.copy(alpha = eased * 0.72f)
    }
    // Warp one continuous fade across the height, then interpolate the rows when drawing it.
    for (row in 0 until height) {
        val y = (row + 0.5f) / height
        val wave = sin(2.0 * PI * (y * 0.85 + variation * 0.14)).toFloat()
        val start = width * (0.16f + wave * 0.09f)
        val end = width * (0.98f + wave * 0.05f + y * y * y * 0.09f)
        paint.shader = LinearGradientShader(
            from = Offset(if (ltr) start else width - start, 0f),
            to = Offset(if (ltr) end else width - end, 0f),
            colors = colors,
        )
        canvas.drawRect(Rect(0f, row.toFloat(), width.toFloat(), row + 1f), paint)
    }
    val target = IntSize(size.width.roundToInt(), size.height.roundToInt())
    onDrawBehind {
        if (target.width > 0 && target.height > 0) {
            drawImage(gradient, dstSize = target, filterQuality = FilterQuality.Low)
        }
    }
}

@Composable
private fun GenreCover(
    artwork: SearchGenreCardArtwork,
    source: IntOffset,
    side: Int,
    shape: Shape,
    modifier: Modifier,
) {
    val stroke = MaterialTheme.colorScheme.strokeCard
    Canvas(modifier.clip(shape).sharedArtworkOverlayBorder(IrideDesignTokens.PanelBorderWidth, stroke, shape)) {
        if (size.minDimension < 1f) return@Canvas
        drawImage(
            image = artwork.image,
            srcOffset = source,
            srcSize = IntSize(side, side),
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            filterQuality = FilterQuality.High,
        )
    }
}
