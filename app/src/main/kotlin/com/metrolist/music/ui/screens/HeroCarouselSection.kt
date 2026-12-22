/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.Image
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.request.transformations
import coil3.size.Size
import coil3.toBitmap
import com.metrolist.music.ui.component.LocalPerformance
import com.metrolist.music.ui.component.BlackBorderCropTransformation
import com.metrolist.music.R
import com.metrolist.music.models.HeroCarouselItem
import com.metrolist.music.models.stableKey
import com.metrolist.music.ui.component.CarouselPageIndicator
import com.metrolist.music.ui.component.StarSoundFolio
import com.metrolist.music.ui.component.StarSoundFolioShelfHeader
import com.metrolist.music.ui.component.LocalHomeEntrance
import com.metrolist.music.ui.component.folioTypewriterFontFamily
import com.metrolist.music.ui.component.TopScreenGradientBackground
import com.metrolist.music.ui.component.irideArtworkTint
import com.metrolist.music.ui.component.irideDimmed
import com.metrolist.music.ui.component.starSoundFolioCombinedClickable
import com.metrolist.music.ui.component.artworkBackdropTint
import com.metrolist.music.ui.component.rubberBandOverscroll
import com.metrolist.music.ui.component.rememberRubberBandPull
import com.metrolist.music.ui.component.IrideArtworkPlaceholderColor
import com.metrolist.music.ui.component.shimmer.ShimmerHost
import com.metrolist.music.ui.theme.SatoshiFontFamily
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.rememberReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import sv.lib.squircleshape.SquircleShape
import kotlin.math.abs
import kotlin.math.sign

private val HeroCardShape = SquircleShape(radius = 12.dp, cornerSmoothing = 0.48f)
private val HeroCardHeight = 156.dp
private val HeroPageEndInset = 32.dp

@Composable
internal fun FeaturedBackground(tint: Color, reducedMotion: Boolean) {
    val color by animateColorAsState(
        targetValue = tint,
        animationSpec = tween(if (reducedMotion) 0 else StarSoundFolio.FadeDurationMillis),
        label = "featuredBackground",
    )
    if (color != Color.Black) {
        TopScreenGradientBackground(color, height = 460.dp, middleBrightness = 0.68f)
    }
}

@Composable
fun HeroCarouselSection(
    items: List<HeroCarouselItem.MusicVideo>,
    onVideoClick: (HeroCarouselItem.MusicVideo) -> Unit,
    onVideoLongClick: (HeroCarouselItem.MusicVideo) -> Unit = {},
    modifier: Modifier = Modifier,
    pagerState: PagerState? = null,
    onCoverError: (String) -> Unit = {},
    onCoverTint: ((String, Color) -> Unit)? = null,
) {
    if (items.isEmpty()) return
    val activePagerState = pagerState ?: rememberPagerState(pageCount = { items.size })
    val pagerPull = rememberRubberBandPull()
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()
    val openingPage = remember(activePagerState) { activePagerState.currentPage }
    val pageDirection = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    val endInset = if (items.size > 1) HeroPageEndInset else StarSoundFolio.HorizontalPadding

    // Warm the same transformed requests used by cards so Coil can reuse both its
    // memory and persistent disk entries when the pager composes each page.
    val limitImages = LocalPerformance.current.limitImages
    LaunchedEffect(items, context, limitImages) {
        if (limitImages) return@LaunchedEffect
        items.asSequence()
            .map { it.coverUrl }
            .filter(String::isNotBlank)
            .distinct()
            .forEach { cover ->
                context.imageLoader.enqueue(
                    ImageRequest.Builder(context)
                        .data(cover)
                        .size(Size.ORIGINAL)
                        .allowHardware(false)
                        .transformations(BlackBorderCropTransformation)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .networkCachePolicy(CachePolicy.ENABLED)
                        .build(),
                )
            }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        VideoSectionTitle()
        HorizontalPager(
            state = activePagerState,
            key = { page -> items.getOrNull(page)?.stableKey() ?: "hero_page_$page" },
            contentPadding = PaddingValues(start = StarSoundFolio.HorizontalPadding, end = endInset),
            pageSpacing = 8.dp,
            overscrollEffect = null,
            modifier =
                Modifier.fillMaxWidth()
                    .rubberBandOverscroll(Orientation.Horizontal, activePagerState, pagerPull),
        ) { page ->
            items.getOrNull(page)?.let { item ->
                val pageVisible by remember(activePagerState, page) {
                    derivedStateOf { activePagerState.getOffsetDistanceInPages(page) > -1f }
                }
                val pageMotion = Modifier.graphicsLayer {
                    if (reducedMotion) {
                        alpha = if (pageVisible) 1f else 0f
                    } else {
                        val offset = activePagerState.getOffsetDistanceInPages(page)
                        val progress = EaseInOut.transform(abs(offset).coerceAtMost(1f))
                        val direction = offset.sign * pageDirection
                        // Pivot around the edge facing the active card to keep the preview in view.
                        transformOrigin = TransformOrigin(if (direction > 0f) 0f else 1f, 0.5f)
                        cameraDistance = size.width.coerceAtLeast(1f) * 2f
                        rotationY = -9f * direction * progress
                        scaleX = 1f - 0.03f * progress
                        scaleY = 1f - 0.06f * progress
                        alpha = if (offset < 0f) 1f - progress else 1f
                    }
                }
                val labelMotion = Modifier.graphicsLayer {
                    alpha = if (reducedMotion) {
                        if (page == activePagerState.currentPage) 1f else 0f
                    } else {
                        val distance = abs(activePagerState.getOffsetDistanceInPages(page))
                        1f - EaseInOut.transform(distance.coerceAtMost(1f))
                    }
                }
                HeroCard(
                    item,
                    onVideoClick,
                    onVideoLongClick,
                    onCoverError,
                    onCoverTint,
                    enabled = pageVisible,
                    openingPage = page == openingPage,
                    labelModifier = labelMotion,
                    modifier = pageMotion,
                )
            }
        }
        Box(
            Modifier.fillMaxWidth()
                .padding(start = StarSoundFolio.HorizontalPadding, end = endInset)
                .height(StarSoundFolio.ShelfPagerFooterHeight),
        ) {
            CarouselPageIndicator(
                items.size,
                activePagerState.currentPage,
                overscrollOffset = pagerPull.offset,
            )
        }
    }
}

@Composable
private fun VideoSectionTitle() {
    StarSoundFolioShelfHeader(
        title = stringResource(R.string.folio_videos_for_you),
        showNavigationArrow = false,
    )
}

@Composable
fun HeroCarouselSkeleton(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        VideoSectionTitle()
        ShimmerHost(modifier = Modifier.fillMaxWidth(), showGradient = false) {
            Box(
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(start = StarSoundFolio.HorizontalPadding, end = HeroPageEndInset)
                        .height(HeroCardHeight)
                        .clip(HeroCardShape)
                        .background(IrideArtworkPlaceholderColor)
            )
        }
        Spacer(Modifier.height(StarSoundFolio.ShelfPagerFooterHeight))
    }
}

@Composable
private fun HeroCard(
    item: HeroCarouselItem.MusicVideo,
    onVideoClick: (HeroCarouselItem.MusicVideo) -> Unit,
    onVideoLongClick: (HeroCarouselItem.MusicVideo) -> Unit,
    onCoverError: (String) -> Unit,
    onCoverTint: ((String, Color) -> Unit)?,
    enabled: Boolean,
    openingPage: Boolean,
    labelModifier: Modifier,
    modifier: Modifier = Modifier,
) {
    val title = item.artistName
    val subtitle = "Image taken from ${item.song.title}"
    var cover by remember(item.song.id, item.coverUrl) { mutableStateOf<Image?>(null) }
    val coverLoaded = cover != null
    val entrance = LocalHomeEntrance.current
    val intro = remember(entrance, openingPage) {
        if (openingPage && entrance?.play == true && !entrance.heroPresented) Animatable(0f) else null
    }
    LaunchedEffect(intro, coverLoaded) {
        if (intro == null || !coverLoaded) return@LaunchedEffect
        entrance?.heroPresented = true
        intro.animateTo(1f, tween(1150, easing = LinearEasing))
    }
    // Sample the very same cropped image Coil is displaying, including cached covers.
    LaunchedEffect(cover, item.coverUrl, onCoverTint) {
        val image = cover ?: return@LaunchedEffect
        if (onCoverTint == null) return@LaunchedEffect
        val tint = withContext(Dispatchers.Default) {
            image.toBitmap().irideArtworkTint(Color.Black).artworkBackdropTint(0.16f).irideDimmed(0.72f)
        }
        onCoverTint(item.coverUrl, tint)
    }
    val border = if (coverLoaded) Modifier.border(BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)), HeroCardShape) else Modifier

    Box(
        modifier =
            modifier.fillMaxWidth()
                .height(HeroCardHeight)
                .clip(HeroCardShape)
                .starSoundFolioCombinedClickable(
                    enabled = enabled,
                    role = Role.Button,
                    onClickLabel = title,
                    onLongClick = { onVideoLongClick(item) },
                    onClick = { onVideoClick(item) },
                )
                .then(border)
    ) {
        // The zoom and light pass live inside the rounded crop, below the caption.
        val image = if (intro == null) Modifier else Modifier
            .drawWithCache {
                val sweep = Brush.linearGradient(
                    0f to Color.Transparent,
                    0.46f to Color.White.copy(alpha = 0.05f),
                    0.66f to Color.White.copy(alpha = 0.19f),
                    1f to Color.Transparent,
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.65f, size.height * 0.48f),
                )
                onDrawWithContent {
                    drawContent()
                    val progress = ((intro.value - 0.16f) / 0.78f).coerceIn(0f, 1f)
                    if (progress > 0f && progress < 1f) {
                        translate(left = size.width * (2f * EaseInOut.transform(progress) - 1f)) {
                            drawRect(sweep)
                        }
                    }
                }
            }
            .graphicsLayer {
                val remaining = 1f - IrideMotion.EaseOutQuart.transform(intro.value)
                scaleX = 1f + 0.2f * remaining
                scaleY = scaleX
                translationY = -6.dp.toPx() * remaining
            }
        VideoCover(item, Modifier.fillMaxSize().then(image), onCoverError) { cover = it }
        if (coverLoaded) Column(
            modifier =
                Modifier.align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .then(labelModifier)
                    .graphicsLayer {
                        val phase = ((intro?.value ?: 1f) - 0.12f) / 0.48f
                        val progress = IrideMotion.EaseOutQuart.transform(phase.coerceIn(0f, 1f))
                        alpha = progress
                        translationY = (1f - progress) * 22.dp.toPx()
                    }
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.33f to Color.Black.copy(alpha = 0.70f),
                            1f to Color.Black.copy(alpha = 0.84f),
                        ),
                    )
                    .padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style =
                    MaterialTheme.typography.titleLarge.copy(
                        fontFamily = SatoshiFontFamily,
                        fontSize = 22.sp,
                        lineHeight = 25.sp,
                        letterSpacing = (-0.2).sp,
                    ),
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style =
                    MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = folioTypewriterFontFamily(),
                        fontSize = StarSoundFolio.ShelfDetailFontSize,
                        lineHeight = StarSoundFolio.ShelfDetailFontSize * 1.4f,
                        letterSpacing = 0.02.em,
                    ),
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun VideoCover(
    item: HeroCarouselItem.MusicVideo,
    modifier: Modifier,
    onCoverError: (String) -> Unit,
    onCoverLoaded: (Image) -> Unit,
) {
    val cover = item.coverUrl.takeIf { it.isNotBlank() }
    var attempt by remember(item.song.id, cover) { mutableIntStateOf(0) }
    var failed by remember(item.song.id, cover) { mutableStateOf(false) }
    val context = LocalContext.current
    val reducedMotion = rememberReducedMotion()
    val request =
        remember(context, cover, attempt, reducedMotion) {
            ImageRequest.Builder(context)
                .data(cover)
                .size(Size.ORIGINAL)
                .allowHardware(false)
                .transformations(BlackBorderCropTransformation)
                .crossfade(if (reducedMotion) 0 else IrideMotion.Short)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .networkCachePolicy(CachePolicy.ENABLED)
                .build()
        }
    LaunchedEffect(failed, attempt) {
        if (failed && attempt == 0) {
            delay(1_000)
            failed = false
            attempt = 1
        } else if (failed) {
            onCoverError(item.song.id)
        }
    }
    Box(
        modifier = modifier.background(IrideArtworkPlaceholderColor)
    ) {
        if (cover != null) {
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onSuccess = { onCoverLoaded(it.result.image) },
                onError = { failed = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
