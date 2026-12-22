package com.metrolist.music.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.size.Precision
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.IrideTabEntrance
import com.metrolist.music.ui.utils.irideDepthEnter
import com.metrolist.music.ui.utils.rememberReducedMotion
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withTimeoutOrNull

/** Home reveals stable shelves immediately while warming artwork in the background. */
val LocalFolioSectionFastReveal = staticCompositionLocalOf { false }
internal val LocalFolioSectionEffect = staticCompositionLocalOf { FolioEffect.DetailOpening }

// Loading wave adapted from realidkroo/Mochy-Music (GPL-3.0).
private const val BonesWaveMs = 2000

@Composable
private fun BonesHost(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val wave = rememberInfiniteTransition(label = "bones")
    val phase = wave.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(BonesWaveMs, easing = LinearEasing)),
        label = "bonesPhase",
    )

    Column(
        modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val h = size.height
                val band = h * 0.8f + 1f
                val center = -band + phase.value * (h + band * 2f)
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.45f),
                        0.5f to Color.Black,
                        1f to Color.Black.copy(alpha = 0.45f),
                        startY = center - band,
                        endY = center + band,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            },
        content = content,
    )
}

@Composable
private fun HomeShelf(
    entrance: HomeEntrance,
    sectionKey: String,
    ready: Boolean,
    seen: MutableSet<String>,
    modifier: Modifier,
    placeholder: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    // A refresh keeps its controls and heading. Only a first load replaces a skeleton.
    val loaded = ready || sectionKey in seen
    val needsPlaceholder = remember(sectionKey) { !loaded }
    if (ready) SideEffect { seen.add(sectionKey) }
    Box(modifier.fillMaxWidth()) {
        if (entrance.reduced || !needsPlaceholder) {
            if (loaded) Column(Modifier.fillMaxWidth(), content = content) else placeholder()
        } else {
            AnimatedContent(
                targetState = loaded,
                transitionSpec = {
                    fadeIn(tween(IrideMotion.Short, easing = IrideMotion.EaseOutQuart))
                        .togetherWith(fadeOut(tween(110)))
                        .using(SizeTransform(clip = false) { _, _ ->
                            tween(IrideMotion.Short, easing = IrideMotion.EaseOutQuart)
                        })
                },
                modifier = Modifier.fillMaxWidth(),
                label = "homeShelfLoaded",
            ) { visible ->
                if (visible) Column(Modifier.fillMaxWidth(), content = content)
                else BonesHost { Box(Modifier.fillMaxWidth()) { placeholder() } }
            }
        }
    }
}

/**
 * Warm artwork while composing. Home and detail pages reveal individual items as they scroll in.
 */
@Composable
fun StarSoundFolioSection(
    sectionKey: String,
    ready: Boolean = true,
    entranceReady: Boolean = true,
    presentedSections: MutableSet<String>? = null,
    artwork: List<String?> = emptyList(),
    modifier: Modifier = Modifier,
    placeholder: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LocalDetailMotion.current != null) {
        // Titles, individual tracks and tiles join the page stagger as they become visible.
        if (ready && entranceReady) {
            Column(modifier.fillMaxWidth(), content = content)
        } else {
            Box(modifier.fillMaxWidth()) { placeholder() }
        }
        return
    }
    val entranceOrder = LocalFolioSectionEntranceOrder.current
    val fastReveal = LocalFolioSectionFastReveal.current
    val reducedMotion = rememberReducedMotion()
    val context = LocalContext.current
    val sectionEffect = LocalFolioSectionEffect.current
    val limitImages = LocalPerformance.current.limitImages
    val lightweightEntrances by rememberSimplifiedFolioEffect(sectionEffect)
    val defaultSeen = remember { IrideTabEntrance.sectionsFor("home_blocks") }
    val seen = presentedSections ?: defaultSeen
    LaunchedEffect(sectionKey, ready, fastReveal, artwork, limitImages) {
        if (!fastReveal || !ready) return@LaunchedEffect
        // Warm visible Home artwork before the user reaches each shelf; never gate its layout.
        val artworkLimit = if (limitImages) 2 else if (sectionKey == "for_you_section") 8 else 4
        val artworkSize = if (limitImages) 256 else if (sectionKey == "for_you_section") 300 else 384
        artwork.filterNotNull().filter(String::isNotBlank).distinct().take(artworkLimit).map { url ->
            async {
                context.imageLoader.execute(
                    ImageRequest.Builder(context).data(url).size(artworkSize, artworkSize)
                        .precision(Precision.INEXACT).build()
                )
            }
        }.awaitAll()
    }
    val home = LocalHomeEntrance.current
    if (home != null) {
        HomeShelf(home, sectionKey, ready && entranceReady, seen, modifier, placeholder, content)
        return
    }
    val blurRadius =
        with(LocalDensity.current) { StarSoundFolioContextMotionSpec.PanelBlurRadius.toPx() }
    val blurEffects = remember(blurRadius) { ArtistPhotoBlurEffects(blurRadius, TileMode.Decal) }
    val wasPresented = remember(sectionKey) { sectionKey in seen }
    val view = LocalView.current
    var inViewport by remember(sectionKey) { mutableStateOf(false) }
    var imagesReady by
        remember(sectionKey) {
            mutableStateOf(
                fastReveal || wasPresented || reducedMotion ||
                    (ready && artwork.all { it.isNullOrBlank() }),
            )
        }
    val progress =
        remember(sectionKey) { Animatable(if (wasPresented || reducedMotion) 1f else 0f) }
    DisposableEffect(entranceOrder, sectionKey) {
        onDispose { entranceOrder?.remove(sectionKey) }
    }
    SideEffect {
        if (wasPresented || reducedMotion) entranceOrder?.presented(sectionKey)
        entranceOrder?.readiness(sectionKey, ready && imagesReady && entranceReady)
    }
    LaunchedEffect(sectionKey, ready, inViewport, limitImages, fastReveal) {
        if (fastReveal) {
            imagesReady = true
            return@LaunchedEffect
        }
        if (!ready || wasPresented || !inViewport || imagesReady) return@LaunchedEffect
        // Bound first presentation, not the downloads. Slow artwork continues in the same slots.
        val artworkLimit = if (limitImages) 2 else 4
        val artworkSize = if (limitImages) 256 else 384
        withTimeoutOrNull(IrideMotion.SectionArtworkBudgetMillis) {
            artwork.filterNotNull().filter(String::isNotBlank).distinct().take(artworkLimit).map { url ->
                async {
                    context.imageLoader.execute(
                        ImageRequest.Builder(context).data(url).size(artworkSize, artworkSize)
                            .precision(Precision.INEXACT).build()
                    )
                }
            }.awaitAll()
        }
        imagesReady = true
    }
    LaunchedEffect(
        sectionKey,
        ready,
        imagesReady,
        reducedMotion,
        inViewport,
        entranceReady,
        lightweightEntrances,
    ) {
        if (!ready || !imagesReady || !inViewport || !entranceReady) return@LaunchedEffect
        if (reducedMotion || wasPresented) progress.snapTo(1f)
        else {
            entranceOrder?.awaitTurn(sectionKey)
            progress.animateTo(
                1f,
                when {
                    lightweightEntrances -> tween(160)
                    else -> tween(IrideEntrance.itemMs, easing = IrideEntrance.easing)
                },
            )
        }
        seen.add(sectionKey)
        entranceOrder?.presented(sectionKey)
    }
    val blockModifier =
        modifier.fillMaxWidth().onGloballyPositioned { coordinates ->
            val bounds = coordinates.boundsInWindow()
            inViewport = bounds.height > 0f && bounds.bottom > 0f && bounds.top < view.height
            entranceOrder?.position(sectionKey, bounds.top, inViewport, ready && imagesReady && entranceReady)
        }
    val sectionContent: @Composable () -> Unit = {
        val contentVisible by remember(progress) {
            derivedStateOf { imagesReady && progress.value >= 0.95f }
        }
        val entranceModifier = when {
            lightweightEntrances -> {
                // Reduced mode uses a classic alpha dissolve without moving or filtering the section.
                Modifier.graphicsLayer {
                    alpha = progress.value.coerceIn(0f, 1f)
                }
            }
            else -> Modifier.irideDepthEnter(
                progress = { if (imagesReady) progress.value else 0f },
                effect = {
                    if (reducedMotion) null
                    else blurEffects.at(
                        StarSoundFolioContextMotionSpec.panelBlurProgress(progress.value)
                    )
                },
            )
        }
        Box(Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth()
                    .then(if (contentVisible) Modifier else Modifier.clearAndSetSemantics { })
                    .then(entranceModifier),
                content = content,
            )
            if (!imagesReady) {
                Box(Modifier.matchParentSize().clipToBounds()) { placeholder() }
            }
            if (!contentVisible) {
                Box(
                    Modifier.matchParentSize().pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) awaitPointerEvent()
                        }
                    }
                )
            }
        }
    }

    Box(blockModifier) {
        if (!ready && sectionKey !in seen) placeholder() else sectionContent()
    }
}
