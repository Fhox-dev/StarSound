package com.metrolist.music.ui.screens.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.shared.ui.sharedArtworkOverlayBorder
import com.metrolist.music.ui.component.IrideIconTile
import com.metrolist.music.ui.theme.CollectionArtworkShape
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.strokeHairline
import com.metrolist.music.ui.theme.strokeItemSoft
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.ui.theme.fillSubtle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private class StatsSuperellipseShape(
    private val cornerRadiusFraction: Float,
    private val exponent: Double,
) : Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: LayoutDirection,
        density: androidx.compose.ui.unit.Density,
    ): Outline = Outline.Generic(statsSuperellipsePath(size, cornerRadiusFraction, exponent))
}

private fun statsSuperellipsePath(
    size: androidx.compose.ui.geometry.Size,
    cornerFraction: Float,
    exponent: Double,
): Path {
    val width = size.width
    val height = size.height
    val radius = min(width, height) * cornerFraction.coerceIn(0.05f, 0.5f)
    val path = Path()
    val segmentsPerCorner = 18
    val corners = listOf(
        Triple(radius, radius, PI),
        Triple(width - radius, radius, 3 * PI / 2),
        Triple(width - radius, height - radius, 0.0),
        Triple(radius, height - radius, PI / 2),
    )

    var first = true
    for ((centerX, centerY, startAngle) in corners) {
        for (index in 0..segmentsPerCorner) {
            val angle = startAngle + (PI / 2) * (index.toDouble() / segmentsPerCorner)
            val cosine = cos(angle)
            val sine = sin(angle)
            val x = centerX + radius.toDouble() * sign(cosine) * abs(cosine).pow(2.0 / exponent)
            val y = centerY + radius.toDouble() * sign(sine) * abs(sine).pow(2.0 / exponent)
            if (first) {
                path.moveTo(x.toFloat(), y.toFloat())
                first = false
            } else {
                path.lineTo(x.toFloat(), y.toFloat())
            }
        }
    }
    path.close()
    return path
}

private fun sign(value: Double): Double = if (value >= 0.0) 1.0 else -1.0

private val StatsCardShape = StatsSuperellipseShape(cornerRadiusFraction = 0.25f, exponent = 7.0)
private val StatsBadgeShape = StatsSuperellipseShape(cornerRadiusFraction = 0.35f, exponent = 6.0)

@Composable
fun <T> SharedTopItemsCarousel(
    items: List<T>,
    content: @Composable (index: Int, item: T) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    ) {
        itemsIndexed(items) { index, item -> content(index, item) }
    }
}

@Composable
fun SharedStatsTopItemCard(
    rank: Int,
    title: String,
    subtitle: String?,
    width: Dp,
    imageHeight: Dp,
    onClick: () -> Unit,
    artwork: @Composable (Modifier) -> Unit,
    tapModifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier,
    artworkShape: Shape = StatsCardShape,
) {
    Column(
        modifier = Modifier.width(width).then(tapModifier).clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(),
            onClick = onClick,
        ),
    ) {
        Box(Modifier.fillMaxWidth()) {
            artwork(
                Modifier.fillMaxWidth().height(imageHeight).then(coverModifier)
                    .sharedArtworkOverlayBorder(1.dp, MaterialTheme.colorScheme.strokeItemSoft, artworkShape)
                    .clip(artworkShape),
            )
            Box(
                Modifier.padding(8.dp).background(Color.Black.copy(alpha = 0.55f), StatsBadgeShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp).align(Alignment.TopStart),
            ) {
                Text(
                    text = "#$rank",
                    style = TextStyle(
                        fontFamily = IBMPlexMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = (-0.1).sp,
                    ),
                    color = Color.White,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = TextStyle(
                fontFamily = IBMPlexMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = (-0.1).sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = TextStyle(fontFamily = IBMPlexMonoFontFamily, fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SharedStatsSectionHeader(title: String) {
    Text(
        text = title,
        style = TextStyle(fontFamily = IBMPlexMonoFontFamily, fontSize = 13.sp, letterSpacing = (-0.1).sp),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.textSecondary,
        modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 8.dp, end = 16.dp),
    )
}

@Composable
fun SharedStatsEmptyState(icon: Painter, text: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        IrideIconTile(size = 48.dp, color = MaterialTheme.colorScheme.fillSubtle) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.textSecondary,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = IBMPlexMonoFontFamily,
                lineHeight = 22.sp,
                letterSpacing = 0.sp,
            ),
            color = MaterialTheme.colorScheme.textSecondary,
            textAlign = TextAlign.Start,
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
        )
    }
}

data class SharedStatsMetric(
    val value: String,
    val label: String,
    val icon: Painter,
)

@Composable
fun SharedStatsDataBox(title: String, metrics: List<SharedStatsMetric>) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(
            text = title,
            style = TextStyle(
                fontFamily = IBMPlexMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = (-0.1).sp,
            ),
            color = MaterialTheme.colorScheme.textSecondary,
            modifier = Modifier.padding(bottom = 14.dp),
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            metrics.forEachIndexed { index, metric ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                ) {
                    Icon(
                        painter = metric.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.textSecondary,
                        modifier = Modifier.size(20.dp).padding(bottom = 6.dp),
                    )
                    Text(
                        text = metric.value,
                        style = TextStyle(
                            fontFamily = IBMPlexMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = metric.label.uppercase(),
                        style = TextStyle(fontFamily = IBMPlexMonoFontFamily, fontSize = 10.sp, letterSpacing = 0.5.sp),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    )
                }
                if (index != metrics.lastIndex) {
                    Box(Modifier.width(1.dp).height(40.dp).background(MaterialTheme.colorScheme.strokeHairline))
                }
            }
        }
    }
}

/** Common section ordering for the statistics page; adapters supply localized rows and actions. */
fun LazyListScope.sharedStatsContent(
    hasMonthSelector: Boolean,
    monthSelector: @Composable LazyItemScope.() -> Unit,
    hasSongs: Boolean,
    emptyState: @Composable LazyItemScope.() -> Unit,
    artistSectionTitle: @Composable () -> String,
    hasArtists: Boolean,
    artistCarousel: @Composable LazyItemScope.() -> Unit,
    albumSectionTitle: @Composable () -> String,
    hasAlbums: Boolean,
    albumCarousel: @Composable LazyItemScope.() -> Unit,
    songSectionTitle: @Composable () -> String,
    songCarousel: @Composable LazyItemScope.() -> Unit,
    summary: @Composable LazyItemScope.() -> Unit,
) {
    if (hasMonthSelector) item(key = "monthly_selector", content = monthSelector)
    if (!hasSongs) {
        item(key = "empty_stats", content = emptyState)
        return
    }
    if (hasArtists) {
        item { SharedStatsSectionHeader(artistSectionTitle()) }
        item(content = artistCarousel)
    }
    if (hasAlbums) {
        item { SharedStatsSectionHeader(albumSectionTitle()) }
        item(content = albumCarousel)
    }
    item { SharedStatsSectionHeader(songSectionTitle()) }
    item(content = songCarousel)
    item(content = summary)
}
