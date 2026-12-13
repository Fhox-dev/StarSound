package com.metrolist.music.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.YTItem
import com.metrolist.music.ui.utils.IrideTabEntrance
import com.metrolist.music.ui.utils.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlin.math.min

// Reveal timing copied from realidkroo/Mochy-Music (GPL-3.0).
private const val RevealFadeInMs = 520
private val RevealEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val RevealSlideDistance = 20.dp

/**
 * Audio always uses compact rows. Only collections, artists and real videos occupy artwork tiles.
 */
@Composable
fun IrideFolioMediaShelf(
    items: List<YTItem>,
    sectionKey: String,
    contentPadding: Dp = IrideFolio.HorizontalPadding,
    songContent: @Composable (SongItem, Dp) -> Unit,
    tileContent: @Composable (YTItem) -> Unit,
) {
    val songs = remember(items) { items.filterIsInstance<SongItem>().filterNot { it.isVideoSong } }
    val tiles = remember(items) { items.filterNot { it is SongItem && !it.isVideoSong } }
    Column(Modifier.fillMaxWidth()) {
        if (songs.isNotEmpty()) {
            SharedQuickPicksCarousel(
                items = songs,
                key = { it.id },
                loading = false,
                contentPadding = contentPadding,
                usePager = true,
                minimumRows = 1,
                itemContent = songContent,
            )
        }
        if (tiles.isNotEmpty()) {
            val state = rememberLazyListState()
            LazyRow(
                state = state,
                contentPadding = PaddingValues(horizontal = contentPadding),
                horizontalArrangement = Arrangement.spacedBy(IrideFolio.ShelfItemSpacing),
                overscrollEffect = null,
                modifier =
                    Modifier.fillMaxWidth().rubberBandOverscroll(Orientation.Horizontal, state),
            ) {
                itemsIndexed(tiles, key = { _, tile -> tile.id }) { index, tile ->
                    Box(
                        Modifier.revealHomeMediaTile(
                            key = "$sectionKey/${tile.id}",
                            index = index,
                        ),
                    ) {
                        tileContent(tile)
                    }
                }
            }
        }
    }
}

@Composable
internal fun Modifier.revealHomeMediaTile(key: String, index: Int): Modifier {
    val seen = remember { IrideTabEntrance.sectionsFor("home_media_items") }
    val reducedMotion = rememberReducedMotion()
    if (key in seen || reducedMotion) {
        SideEffect { seen.add(key) }
        return this
    }

    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        seen.add(key)
        delay(min(index, 4) * 60L)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(RevealFadeInMs, easing = RevealEasing),
        )
    }
    val slideDistance = with(LocalDensity.current) { RevealSlideDistance.toPx() }
    return graphicsLayer {
        val fraction = progress.value.coerceIn(0f, 1f)
        alpha = fraction
        translationY = (1f - fraction) * slideDistance
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }
}
