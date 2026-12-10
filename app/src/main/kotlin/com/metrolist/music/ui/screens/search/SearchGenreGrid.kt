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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.metrolist.music.R
import com.metrolist.music.data.remote.SearchGenreAccentSide
import com.metrolist.music.data.remote.SearchGenreArtistSide
import com.metrolist.music.data.remote.SearchGenreCardArtwork
import com.metrolist.music.data.remote.SearchGenreCardsEntryPoint
import com.metrolist.music.data.remote.SearchGenreCoverSide
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.fillSubtle
import com.metrolist.music.ui.theme.textPrimary
import dagger.hilt.android.EntryPointAccessors
import kotlin.math.roundToInt

// Each block stays level at the bottom, with the genres in reading order.
private val genreCardHeights = listOf(160, 100, 180, 90, 114, 184, 90)
private fun searchGenreCardHeight(index: Int): Int = genreCardHeights[index % genreCardHeights.size]
internal fun isLayeredSearchGenreCard(index: Int): Boolean = searchGenreCardHeight(index) >= 150

internal fun LazyListScope.searchGenreGrid(onGenreClick: (SearchGenre) -> Unit) {
    SearchGenrePersonalization.featured.chunked(genreCardHeights.size).forEachIndexed { index, genres ->
        item(key = "search_genre_grid_$index") { SearchGenreGridBlock(genres, onGenreClick) }
    }
}

@Composable
private fun SearchGenreGridBlock(genres: List<SearchGenre>, onGenreClick: (SearchGenre) -> Unit) {
    val context = LocalContext.current.applicationContext
    val repository = remember(context) {
        EntryPointAccessors.fromApplication(context, SearchGenreCardsEntryPoint::class.java).searchGenreCards()
    }
    val artwork by repository.artwork.collectAsStateWithLifecycle()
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
                SearchGenreCard(
                    genre = genre,
                    artwork = artwork[genre.name],
                    layered = isLayeredSearchGenreCard(index),
                    onClick = { onGenreClick(genre) },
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
private fun SearchGenreCard(
    genre: SearchGenre,
    artwork: SearchGenreCardArtwork?,
    layered: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val shape = remember { FolioShape(18.dp) }
    val coverShape = remember { FolioShape(10.dp) }
    val palette = remember(artwork) { artwork?.palette.orEmpty().map { Color(it) } }
    val variation = remember(genre) { genre.name.sumOf { it.code } % 3 }

    BoxWithConstraints(
        modifier.clip(shape)
            .background(MaterialTheme.colorScheme.fillSubtle)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        val coverSize = minOf(maxWidth * (if (layered) 0.68f else 0.70f), if (layered) 138.dp else 110.dp)
        val coverAnchor = Modifier.align(Alignment.TopEnd)
            .offset(
                x = coverSize * (if (layered) 0.20f else 0.24f),
                y = coverSize * (if (layered) 0.41f + variation * 0.04f else -0.07f + variation * 0.045f),
            )
            .size(coverSize)
            .rotate(10f + variation * 3f)

        if (palette.isNotEmpty()) {
            Box(Modifier.matchParentSize().genreArtworkGradient(palette, variation))
        }
        if (artwork != null) {
            if (layered) {
                if (artwork.hasArtist) {
                    GenreCover(
                        artwork, IntOffset(0, SearchGenreCoverSide), SearchGenreArtistSide, CircleShape,
                        Modifier.align(Alignment.TopEnd)
                            .offset(x = coverSize * (variation * 0.07f - 0.06f), y = coverSize * 0.02f)
                            .size(coverSize * 0.62f),
                    )
                }
                if (artwork.albumCount == 2) {
                    GenreCover(
                        artwork, IntOffset(SearchGenreArtistSide, SearchGenreCoverSide), SearchGenreAccentSide, coverShape,
                        Modifier.align(Alignment.BottomEnd)
                            .offset(x = coverSize * 0.09f, y = coverSize * (0.13f - variation * 0.04f))
                            .size(coverSize * 0.49f).rotate(-13f - variation * 3f),
                    )
                }
            }
            GenreCover(artwork, IntOffset.Zero, SearchGenreCoverSide, coverShape, coverAnchor)
        } else {
            val illustration = when (genre.family) {
                "rap" -> R.drawable.search_genre_berretto
                "rock", "metal", "punk", "country", "folk", "indie", "blues" -> R.drawable.search_genre_chitarra
                "latin", "reggae", "world" -> R.drawable.search_genre_maracas
                "jazz", "soul", "classical" -> R.drawable.search_genre_sassofono
                "electronic", "house", "techno" -> R.drawable.search_genre_batteria
                else -> R.drawable.search_genre_disco_ball
            }
            Image(
                painterResource(illustration), contentDescription = null,
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.textPrimary),
                alpha = 0.24f, contentScale = ContentScale.Inside, modifier = coverAnchor,
            )
        }

        Text(
            text = genre.name,
            style = if (layered) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).width(maxWidth * 0.67f)
                .padding(start = 13.dp, bottom = 10.dp),
        )
    }
}

private fun Modifier.genreArtworkGradient(palette: List<Color>, variation: Int): Modifier = drawWithCache {
    val fades = palette.mapIndexed { index, color ->
        val x = 1.02f + index * 0.025f
        val center = Offset(
            size.width * (if (layoutDirection == LayoutDirection.Ltr) x else 1f - x),
            size.height * (0.16f + index * 0.31f + variation * 0.045f),
        )
        val radius = (size.width * (0.64f - index * 0.045f - variation * 0.025f)).coerceAtLeast(1f)
        val opacity = if (index == 0) 0.66f else 0.50f
        val brush = Brush.radialGradient(
            0f to color.copy(alpha = opacity),
            0.28f to color.copy(alpha = opacity * 0.86f),
            0.56f to color.copy(alpha = opacity * 0.42f),
            0.80f to color.copy(alpha = opacity * 0.09f),
            1f to color.copy(alpha = 0f),
            center = center,
            radius = radius,
        )
        Triple(center, radius, brush)
    }
    onDrawBehind {
        fades.forEach { (center, radius, brush) ->
            val stretch = (size.height * 0.63f / radius).coerceIn(0.65f, 1.5f)
            scale(scaleX = 1f, scaleY = stretch, pivot = center) {
                drawCircle(brush, radius, center)
            }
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
    Canvas(modifier.clip(shape)) {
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
