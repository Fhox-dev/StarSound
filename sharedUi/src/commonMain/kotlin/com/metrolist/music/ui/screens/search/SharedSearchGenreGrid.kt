/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.search

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.shared.ui.drawSharedArtworkBorder
import com.metrolist.music.ui.component.irideArtworkGradient
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.fillSubtle
import com.metrolist.music.ui.theme.strokeCard
import com.metrolist.music.ui.theme.textPrimary
import kotlin.math.roundToInt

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
    backgroundDecoration: Modifier,
    cardModifier: @Composable (Int) -> Modifier = { Modifier },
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
                    backgroundDecoration = backgroundDecoration,
                    modifier = Modifier
                        .align(if (column == 0) Alignment.TopStart else Alignment.TopEnd)
                        .offset(y = top)
                        .width(columnWidth)
                        .height(nominalHeight.dp * scale)
                        .then(cardModifier(index)),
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
    backgroundDecoration: Modifier,
    modifier: Modifier,
) {
    val shape = remember { FolioShape(18.dp) }
    val coverShape = remember { FolioShape(10.dp) }
    val tint = artwork?.accent?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
    val variation = remember(genre) { genre.name.sumOf { it.code } % 3 }
    val reveal = animateFloatAsState(
        targetValue = if (artwork == null) 0f else 1f,
        animationSpec = tween(520, easing = FastOutSlowInEasing),
        label = "Genre artwork",
    )
    val titleStyle = if (tall) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium
    val titlePadding = 10.dp
    val titleSpace = with(LocalDensity.current) { titleStyle.lineHeight.toDp() } + titlePadding + 4.dp

    BoxWithConstraints(
        modifier.clip(shape)
            .background(MaterialTheme.colorScheme.fillSubtle)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        val inset = minOf(12.dp, maxWidth * 0.075f)
        val artHeight = if (tall) (maxHeight - titleSpace).coerceAtLeast(0.dp) else maxHeight
        val coverSize = if (tall) {
            minOf(maxWidth * 0.56f, (artHeight - inset * 2).coerceAtLeast(0.dp), 140.dp)
        } else {
            minOf(maxWidth * 0.46f, maxHeight * 0.76f, 120.dp)
        }
        val portraitSize = if (tall) {
            minOf(coverSize * 0.68f, (maxWidth - inset * 2 - coverSize * 0.8f).coerceAtLeast(0.dp))
        } else {
            0.dp
        }
        val coverEnd = if (tall) {
            (maxWidth - coverSize + portraitSize * 0.65f) / 2
        } else {
            minOf(12.dp, maxWidth * 0.06f)
        }
        val coverTop = if (tall) (artHeight - coverSize - inset).coerceAtLeast(0.dp) else 0.dp

        if (artwork != null) {
            Box(
                Modifier.matchParentSize()
                    .graphicsLayer { alpha = reveal.value }
                    .then(backgroundDecoration)
                    .irideArtworkGradient(tint, variation),
            )
        }
        GenreCover(
            artwork, IntOffset.Zero, SearchGenreCoverSide, coverShape,
            Modifier.align(if (tall) Alignment.TopEnd else Alignment.CenterEnd)
                .offset(x = -coverEnd, y = coverTop)
                .size(coverSize)
                .graphicsLayer { rotationZ = (if (tall) -4f else 6f) * (1.3f - 0.3f * reveal.value) },
            progress = { if (tall) (reveal.value / 0.88f).coerceAtMost(1f) else reveal.value },
        )
        if (tall) {
            val portraitEnd = coverEnd - portraitSize * 0.65f
            val portraitTop = maxOf(inset, coverTop - portraitSize * 0.32f)
            GenreCover(
                artwork, IntOffset(0, SearchGenreCoverSide), SearchGenreArtistSide, CircleShape,
                Modifier.align(Alignment.TopEnd)
                    .offset(x = -portraitEnd, y = portraitTop)
                    .size(portraitSize),
                progress = { ((reveal.value - 0.15f) / 0.85f).coerceIn(0f, 1f) },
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
                .width(if (tall) maxWidth else (maxWidth - coverSize - coverEnd).coerceAtLeast(0.dp))
                .padding(
                    start = 13.dp,
                    end = if (tall) 13.dp else maxOf(6.dp, coverSize * 0.09f),
                    bottom = titlePadding,
                ),
        )
    }
}

@Composable
private fun GenreCover(
    artwork: SearchGenreCardArtwork?,
    source: IntOffset,
    side: Int,
    shape: Shape,
    modifier: Modifier,
    progress: () -> Float,
) {
    val stroke = MaterialTheme.colorScheme.strokeCard
    val outline = MaterialTheme.colorScheme.textPrimary.copy(alpha = 0.28f)
    Canvas(modifier.clip(shape)) {
        if (size.minDimension < 1f) return@Canvas
        val amount = progress()
        if (artwork != null) {
            scale(1f + 0.06f * (1f - amount)) {
                drawImage(
                    image = artwork.image,
                    srcOffset = source,
                    srcSize = IntSize(side, side),
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    alpha = amount,
                    filterQuality = FilterQuality.High,
                )
            }
        }
        drawSharedArtworkBorder(IrideDesignTokens.PanelBorderWidth.toPx(), lerp(outline, stroke, amount), shape, size)
    }
}
