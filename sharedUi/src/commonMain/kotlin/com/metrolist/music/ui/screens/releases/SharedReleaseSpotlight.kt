package com.metrolist.music.ui.screens.releases

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.discovery.NewRelease
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.component.rememberRubberBandPull
import com.metrolist.music.ui.component.rubberBandOverscroll
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.drawFolioRoundRect
import com.metrolist.music.ui.utils.LocalReducedMotion
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sign
import sv.lib.squircleshape.SquircleShape

/** Visual values shared by every platform's release spotlight and its Android adapter. */
object ReleaseSpotlightMetrics {
    val Height = 176.dp
    val CoverSize = 72.dp
    val Padding = 14.dp
    val CornerRadius = 12.dp
    val TitleSize = 14.sp
    val TitleLineHeight = 17.sp
    val ArtistSize = 11.sp
    val MetadataSize = 9.sp
    val AlbumTileSize = 156.dp
    val AlbumTileCornerRadius = 7.dp
}

/** Shared release spotlight. Image fetching, localized strings, and release resolution stay in adapters. */
@Composable
fun SharedReleaseSpotlight(
    releases: List<NewRelease>,
    resolvingId: String?,
    artworkEpoch: Long,
    artwork: suspend (NewRelease) -> String?,
    details: @Composable (NewRelease) -> String,
    onClick: (NewRelease) -> Unit,
    sectionHeader: @Composable () -> Unit,
    justReleasedLabel: String,
    artworkImage: @Composable (
        url: String,
        modifier: Modifier,
        contentScale: ContentScale,
        crossfade: Boolean,
        onError: (() -> Unit)?,
    ) -> Unit,
) {
    val pager = rememberPagerState(pageCount = { releases.size })
    val pagerPull = rememberRubberBandPull()
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val coverSize = ReleaseSpotlightMetrics.CoverSize * fontScale
    Column {
        sectionHeader()
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = IrideDesignTokens.FolioHorizontalPadding),
            pageSpacing = 12.dp,
            key = { releases[it].id },
            overscrollEffect = null,
            modifier = Modifier.fillMaxWidth().rubberBandOverscroll(Orientation.Horizontal, pager, pagerPull),
        ) { index ->
            val release = releases[index]
            val photo by produceState<String?>(null, release.id, release.artistName, artworkEpoch) {
                value = artwork(release)
            }
            var photoFailed by remember(photo) { mutableStateOf(false) }
            val imageUrl = if (photoFailed) release.artworkUrl else photo ?: release.artworkUrl
            Box(
                modifier = Modifier.fillMaxWidth()
                    .height(maxOf(
                        ReleaseSpotlightMetrics.Height,
                        108.dp * fontScale + ReleaseSpotlightMetrics.Padding * 2,
                    ))
                    .clip(SquircleShape(ReleaseSpotlightMetrics.CornerRadius, cornerSmoothing = .48f))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable { onClick(release) },
            ) {
                artworkImage(imageUrl, Modifier.matchParentSize(), ContentScale.Crop, true) {
                    photoFailed = true
                }
                Box(
                    Modifier.matchParentSize().background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = .12f),
                            .35f to Color.Black.copy(alpha = .16f),
                            1f to Color.Black.copy(alpha = .94f),
                        ),
                    ),
                )
                Row(
                    modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()
                        .padding(ReleaseSpotlightMetrics.Padding),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(coverSize).clip(FolioShape(6.dp))) {
                        artworkImage(release.artworkUrl, Modifier.fillMaxSize(), ContentScale.Crop, false, null)
                        if (resolvingId == release.id) {
                            Box(
                                Modifier.fillMaxSize().background(Color.Black.copy(alpha = .4f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    Modifier.size(22.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                )
                            }
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                        Text(
                            justReleasedLabel,
                            fontFamily = IBMPlexMonoFontFamily,
                            fontSize = ReleaseSpotlightMetrics.MetadataSize,
                            lineHeight = ReleaseSpotlightMetrics.MetadataSize * 1.25f,
                            color = Color.White.copy(alpha = .75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            release.title,
                            fontFamily = IBMPlexMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = ReleaseSpotlightMetrics.TitleSize,
                            lineHeight = ReleaseSpotlightMetrics.TitleLineHeight,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            release.artistName,
                            fontFamily = IBMPlexMonoFontFamily,
                            fontSize = ReleaseSpotlightMetrics.ArtistSize,
                            lineHeight = ReleaseSpotlightMetrics.ArtistSize * 1.25f,
                            color = Color.White.copy(alpha = .85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            details(release),
                            fontFamily = IBMPlexMonoFontFamily,
                            fontSize = ReleaseSpotlightMetrics.MetadataSize,
                            lineHeight = ReleaseSpotlightMetrics.MetadataSize * 1.25f,
                            color = Color.White.copy(alpha = .7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        SharedCarouselPageIndicator(releases.size, pager.currentPage, overscrollOffset = pagerPull.offset)
    }
}

@Composable
fun SharedCarouselPageIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier,
    overscrollOffset: Float = 0f,
) {
    if (pageCount <= 1) return

    val reducedMotion = LocalReducedMotion.current
    val visibleCount = minOf(pageCount, 5)
    val centerSlot = visibleCount / 2
    val slotSize = 10.dp
    val selectedWidth = 9.dp
    val density = LocalDensity.current
    val slotPx = with(density) { slotSize.toPx() }
    val selectedWidthPx = with(density) { selectedWidth.toPx() }
    val initialPosition = currentPage.toFloat()
    val animatedPage = remember(pageCount) { Animatable(initialPosition) }
    val inactiveColor = MaterialTheme.colorScheme.onSurface
    val activeColor = MaterialTheme.colorScheme.onSurface
    val endPull = with(density) { 4.dp.toPx() }

    LaunchedEffect(currentPage, pageCount, reducedMotion) {
        if (reducedMotion) animatedPage.snapTo(currentPage.toFloat())
        else animatedPage.animateTo(currentPage.toFloat(), spring(dampingRatio = .86f, stiffness = 540f))
    }

    Box(modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(width = slotSize * visibleCount, height = 7.dp)) {
            val centerY = size.height / 2f
            val firstVisiblePage = if (pageCount > visibleCount) {
                (animatedPage.value - centerSlot).coerceIn(0f, (pageCount - visibleCount).toFloat())
            } else 0f
            val selectedX = (animatedPage.value - firstVisiblePage) * slotPx + slotPx / 2f
            val pullProgress = if (reducedMotion || overscrollOffset == 0f) 0f
                else (abs(overscrollOffset) / size.width).coerceIn(0f, 1f)
            val pullShift = sign(overscrollOffset) * endPull * pullProgress
            val pullScale = 1f - .08f * pullProgress

            withTransform({
                translate(left = pullShift)
                scale(scaleX = pullScale, scaleY = 1f, pivot = Offset(
                    if (overscrollOffset > 0f) 0f else size.width,
                    centerY,
                ))
            }) {
                if (pageCount > visibleCount) {
                    val firstCandidate = floor(firstVisiblePage).toInt() - 1
                    val lastCandidate = firstCandidate + visibleCount + 1
                    val hasHiddenBefore = firstVisiblePage > 0f
                    val hasHiddenAfter = firstVisiblePage < pageCount - visibleCount
                    for (index in firstCandidate..lastCandidate) {
                        if (index !in 0 until pageCount) continue
                        val x = (index - firstVisiblePage + .5f) * slotPx
                        if (x !in 0f..size.width) continue
                        val leadingProgress = if (hasHiddenBefore) ((slotPx - x) / slotPx).coerceIn(0f, 1f) else 0f
                        val trailingProgress = if (hasHiddenAfter) ((x - (size.width - slotPx)) / slotPx).coerceIn(0f, 1f) else 0f
                        val edgeProgress = smoothstep(maxOf(leadingProgress, trailingProgress))
                        val radius = lerp(1.5.dp.toPx(), .75.dp.toPx(), edgeProgress)
                        val alpha = lerp(.52f, .18f, edgeProgress)
                        drawCircle(inactiveColor.copy(alpha = alpha), radius, Offset(x, centerY))
                    }
                } else {
                    for (slot in 0 until visibleCount) {
                        val x = slot * slotPx + slotPx / 2f
                        drawCircle(inactiveColor.copy(alpha = .52f), 1.5.dp.toPx(), Offset(x, centerY))
                    }
                }
                val pillHeight = 4.dp.toPx()
                drawFolioRoundRect(
                    color = activeColor,
                    topLeft = Offset(selectedX - selectedWidthPx / 2f, centerY - pillHeight / 2f),
                    size = Size(selectedWidthPx, pillHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillHeight / 2f),
                )
            }
        }
    }
}

private fun lerp(start: Float, end: Float, fraction: Float): Float = start + (end - start) * fraction

private fun smoothstep(fraction: Float): Float {
    val value = fraction.coerceIn(0f, 1f)
    return value * value * (3f - 2f * value)
}
