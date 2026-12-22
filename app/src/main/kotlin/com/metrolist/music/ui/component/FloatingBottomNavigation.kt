package com.metrolist.music.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.metrolist.music.ui.screens.Screens
import com.metrolist.music.ui.player.irideMp3ShellScale
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.utils.rememberReducedMotion
import kotlin.math.abs
import kotlin.math.roundToInt

val FloatingBottomNavigationHeight = IrideBottomDockTouchTargetSize + IrideMiniPlayerContentInset * 2
private val BottomDockSelectionInset = 2.dp
private val BottomDockPressedSelectionInset = 4.5.dp
// Leading/trailing springs adapted from Mochy Music NavPill (GPL-3.0), pinned upstream commit 52c1026.
private val BottomDockHighlightLead = spring<Float>(dampingRatio = 0.82f, stiffness = 700f)
private val BottomDockHighlightTrail = spring<Float>(dampingRatio = 0.82f, stiffness = 320f)

@Composable
fun FloatingBottomNavigation(
    navigationItems: List<Screens>,
    currentRoute: String?,
    onItemClick: (Screens, Boolean) -> Unit,
    visible: Boolean = true,
    modifier: Modifier = Modifier,
    contentColor: Color = Color.White,
    expansionProgress: Float = 0f,
    dockBottomSpacing: Dp = 0.dp,
    dockSurfaceHeight: Dp = FloatingBottomNavigationHeight,
) {
    if (navigationItems.isEmpty()) return
    val activeScreen = navigationItems.firstOrNull {
        isRouteSelected(currentRoute, it.route, navigationItems)
    }
    var rememberedScreenRoute by rememberSaveable { mutableStateOf(Screens.Home.route) }
    LaunchedEffect(activeScreen) {
        if (activeScreen != null) rememberedScreenRoute = activeScreen.route
    }
    val selectedRoute = activeScreen?.route
        ?: rememberedScreenRoute.takeIf { route -> navigationItems.any { it.route == route } }
        ?: navigationItems.first().route
    val selectedIndex = navigationItems.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)
    var dragPosition by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var dragTarget by remember { mutableIntStateOf(-1) }
    val isDragging = dragTarget >= 0
    var pressedTabIndex by remember { mutableIntStateOf(-1) }
    var indicatorDirection by remember { mutableIntStateOf(1) }
    var previousIndicatorIndex by remember { mutableIntStateOf(selectedIndex) }
    val reducedMotion = rememberReducedMotion()
    val entrance = LocalDockEntrance.current?.navigation
    val haptics = LocalHapticFeedback.current
    val held = pressedTabIndex == selectedIndex || isDragging
    val selectionInset by animateDpAsState(
        targetValue = if (held) BottomDockPressedSelectionInset else BottomDockSelectionInset,
        animationSpec = when {
            reducedMotion -> snap()
            held -> spring(dampingRatio = 1f, stiffness = 1450f)
            else -> spring(dampingRatio = 0.68f, stiffness = 720f)
        },
        label = "bottomNavigationSelectionInset",
    )
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val expansion = iridePlayerExpansionPhase(expansionProgress)
    val contentScale = (irideMp3ShellScale(expansionProgress) / 0.85f).coerceAtMost(1f)
    val currentOnItemClick by rememberUpdatedState(onItemClick)
    val canDrag = expansionProgress <= 0f
    LaunchedEffect(selectedIndex) {
        if (previousIndicatorIndex != selectedIndex) {
            indicatorDirection = selectedIndex.compareTo(previousIndicatorIndex)
            previousIndicatorIndex = selectedIndex
        }
    }
    LaunchedEffect(visible, canDrag) {
        if (!visible || !canDrag) {
            dragTarget = -1
            pressedTabIndex = -1
        }
    }
    // A faster front edge and a softer trailing edge naturally stretch with velocity,
    // independent of how many pointer samples a device sends per second.
    val position = if (isDragging) dragPosition else selectedIndex.toFloat()
    val direction = if (!isDragging && previousIndicatorIndex != selectedIndex) {
        selectedIndex.compareTo(previousIndicatorIndex)
    } else indicatorDirection
    fun edgeSpring(leading: Boolean) = when {
        reducedMotion -> snap<Float>()
        isDragging -> spring(dampingRatio = 1f, stiffness = if (leading) 4800f else 1050f)
        leading -> BottomDockHighlightLead
        else -> BottomDockHighlightTrail
    }
    val indicatorLeft by animateFloatAsState(
        position, edgeSpring(direction < 0), label = "bottomNavigationIndicatorLeadingEdge",
    )
    val indicatorRight by animateFloatAsState(
        position + 1f, edgeSpring(direction > 0), label = "bottomNavigationIndicatorTrailingEdge",
    )
    // Keep selection while hidden without leaving pointer targets above the expanded player.
    if (!visible) return
    val horizontalInset = irideBottomDockHorizontalInset() * (1f - expansion)
    val dockShape = rememberIrideMinimalDockShape(horizontalInset, dockBottomSpacing, expansionProgress)
    val panelShape = remember(dockShape, dockSurfaceHeight) {
        object : Shape {
            override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
                val panelHeight = maxOf(size.height, with(density) { dockSurfaceHeight.roundToPx().toFloat() })
                val outline = dockShape.createOutline(Size(size.width, panelHeight), layoutDirection, density)
                return Outline.Generic(Path().apply {
                    addOutline(outline)
                    translate(Offset(0f, size.height - panelHeight))
                })
            }
        }
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalInset)
            .height(FloatingBottomNavigationHeight)
            .pointerInput(selectedRoute, navigationItems, canDrag, reducedMotion, layoutDirection) {
                if (!canDrag) return@pointerInput
                val segmentWidthPx = (size.width - 2 * IrideMiniPlayerContentInset.toPx()) / navigationItems.size
                if (segmentWidthPx <= 0f) return@pointerInput
                val last = navigationItems.lastIndex
                val sign = if (isRtl) -1f else 1f
                var horizontal: Boolean? = null
                var travel = Offset.Zero
                var anchor = selectedIndex
                fun finish() {
                    dragTarget = -1
                }
                try {
                    detectDragGestures(
                        onDragStart = { start ->
                            horizontal = null
                            travel = Offset.Zero
                            val x = if (isRtl) size.width - start.x else start.x
                            anchor = ((x - IrideMiniPlayerContentInset.toPx()) / segmentWidthPx)
                                .toInt().coerceIn(0, last)
                        },
                        onDragEnd = {
                            val target = dragTarget
                            finish()
                            if (target in 0..last && target != selectedIndex) {
                                currentOnItemClick(navigationItems[target], false)
                            }
                        },
                        onDragCancel = { finish() },
                        onDrag = { change, amount ->
                            travel += amount
                            if (horizontal == null) horizontal = abs(travel.x) > abs(travel.y)
                            if (horizontal == true) {
                                val raw = anchor + sign * travel.x / segmentWidthPx
                                dragPosition = raw.coerceIn(0f, last.toFloat())
                                if (amount.x != 0f) indicatorDirection = if (sign * amount.x > 0f) 1 else -1
                                val previous = if (dragTarget >= 0) dragTarget else anchor
                                dragTarget = dockTabAt(dragPosition, previous, last)
                                if (dragTarget != previous && !reducedMotion) {
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                }
                            }
                            change.consume()
                        },
                    )
                } finally {
                    finish()
                }
            }
            .clip(panelShape)
            .padding(IrideMiniPlayerContentInset)
            .selectableGroup(),
    ) {
        val contentWidthPx = with(LocalDensity.current) { maxWidth.roundToPx() }
        // Layout and drawing share integer edges so weighted rounding cannot shift the highlight.
        val tabEdges = remember(contentWidthPx, navigationItems.size) {
            IntArray(navigationItems.size + 1) { index ->
                (contentWidthPx.toLong() * index / navigationItems.size).toInt()
            }
        }
        val density = LocalDensity.current
        val indicatorInsetPx = with(density) { selectionInset.toPx() }
        val contentInsetPx = with(density) { IrideMiniPlayerContentInset.roundToPx().toFloat() }
        val selectionRadius = StarSoundFolio.ControlsCornerRadius - IrideMiniPlayerContentInset - selectionInset
        val contentHeightPx = with(density) { maxHeight.roundToPx().toFloat() }
        val selectionClip = remember(panelShape, contentWidthPx, contentHeightPx, contentInsetPx, indicatorInsetPx, layoutDirection, density) {
            val outline = panelShape.createOutline(
                Size(contentWidthPx + contentInsetPx * 2, contentHeightPx + contentInsetPx * 2),
                layoutDirection,
                density,
            )
            val outlinePath = Path().apply { addOutline(outline) }
            // Offset the backdrop's continuous bottom corners by the same gap as its straight edges.
            outlinePath.parallelInset(contentInsetPx + indicatorInsetPx).apply {
                translate(Offset(-contentInsetPx, -contentInsetPx))
            }
        }
        fun edgePosition(position: Float): Float {
            val boundedPosition = position.coerceIn(0f, navigationItems.size.toFloat())
            val fromIndex = boundedPosition.toInt().coerceIn(0, tabEdges.lastIndex)
            val toIndex = (fromIndex + 1).coerceAtMost(tabEdges.lastIndex)
            val fraction = (boundedPosition - fromIndex).coerceIn(0f, 1f)
            return tabEdges[fromIndex] + (tabEdges[toIndex] - tabEdges[fromIndex]) * fraction
        }
        // Bound the deformation during abrupt reversals, including jumps over two tabs.
        val center = (indicatorLeft + indicatorRight) / 2f
        val halfWidth = ((indicatorRight - indicatorLeft) / 2f).coerceIn(0.43f, 0.68f)
        val indicatorStart = edgePosition(center - halfWidth) + indicatorInsetPx
        val indicatorEnd = edgePosition(center + halfWidth) - indicatorInsetPx
        val indicatorShape = FolioShape(selectionRadius)
        Canvas(Modifier.fillMaxSize().dockEntry(entrance, 0.08f)) {
            // The shared inset contour keeps a constant gap at either outer corner, including
            // during a tab slide. Inner corners retain the regular selection rounding.
            clipPath(selectionClip) {
                translate(
                    if (isRtl) size.width - indicatorEnd else indicatorStart,
                    indicatorInsetPx,
                ) {
                    drawOutline(
                        outline = indicatorShape.createOutline(
                            Size(indicatorEnd - indicatorStart, size.height - indicatorInsetPx * 2),
                            layoutDirection,
                            this,
                        ),
                        color = contentColor.copy(alpha = 0.10f),
                    )
                }
            }
        }
        Layout(
            modifier = Modifier.fillMaxSize(),
            content = {
                navigationItems.forEachIndexed { index, screen ->
                    key(screen.route, currentRoute != null) {
                        // Relative placement mirrors each tab in RTL, but clipping uses physical pixels.
                        val start = tabEdges[index]
                        val end = tabEdges[index + 1]
                        NavigationButton(
                            screen = screen,
                            selected = selectedRoute == screen.route,
                            maskStart = if (isRtl) end - indicatorEnd else indicatorStart - start,
                            maskEnd = if (isRtl) end - indicatorStart else indicatorEnd - start,
                            contentScale = contentScale,
                            reducedMotion = reducedMotion,
                            onPressedChanged = { pressed ->
                                if (pressed) pressedTabIndex = index
                                else if (pressedTabIndex == index) pressedTabIndex = -1
                            },
                            onItemClick = onItemClick,
                            dragFocus = dragTarget == index,
                            modifier = Modifier.dockEntry(entrance, 0.13f + index.coerceAtMost(4) * 0.055f),
                            contentColor = contentColor,
                        )
                    }
                }
            },
        ) { measurables, constraints ->
            val placeables = measurables.mapIndexed { index, measurable ->
                measurable.measure(
                    Constraints.fixed(tabEdges[index + 1] - tabEdges[index], constraints.maxHeight),
                )
            }
            layout(constraints.maxWidth, constraints.maxHeight) {
                placeables.forEachIndexed { index, placeable ->
                    placeable.placeRelative(tabEdges[index], 0)
                }
            }
        }
    }
}

@Composable
private fun NavigationButton(
    screen: Screens,
    selected: Boolean,
    maskStart: Float,
    maskEnd: Float,
    onPressedChanged: (Boolean) -> Unit,
    dragFocus: Boolean,
    onItemClick: (Screens, Boolean) -> Unit,
    contentColor: Color,
    contentScale: Float,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val currentSelected by rememberUpdatedState(selected)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var lastReportedPressed by remember { mutableStateOf(false) }
    SideEffect {
        if (lastReportedPressed != pressed) {
            lastReportedPressed = pressed
            onPressedChanged(pressed)
        }
    }
    val description = stringResource(screen.titleId)
    val pressMotion = Modifier.dockTabPress(interactionSource, reducedMotion)
    val focusScale by animateFloatAsState(
        targetValue = if (dragFocus && !reducedMotion) 0.94f else 1f,
        animationSpec = when {
            reducedMotion -> snap()
            dragFocus -> spring(dampingRatio = 1f, stiffness = 1450f)
            else -> spring(dampingRatio = if (selected) 0.62f else 1f, stiffness = 720f)
        },
        label = "navigationDragFocus",
    )
    Box(
        modifier = modifier
            .fillMaxHeight()
            .semantics { contentDescription = description }
            .selectable(
                selected = selected,
                role = Role.Tab,
                interactionSource = interactionSource,
                indication = null,
                onClick = { onItemClick(screen, currentSelected) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Clip outside the moving layers so the two faces meet exactly at the slider edge.
        repeat(2) { layer ->
            val filled = layer == 1
            val color = if (filled) contentColor else contentColor.copy(alpha = contentColor.alpha * 0.72f)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        clipRect(
                            left = maskStart,
                            right = maskEnd,
                            clipOp = if (filled) ClipOp.Intersect else ClipOp.Difference,
                        ) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    .graphicsLayer {
                        scaleX = contentScale * focusScale
                        scaleY = scaleX
                    }
                    .padding(horizontal = 3.dp)
                    .clearAndSetSemantics { },
            ) {
                DockNavigationIcon(screen, filled, color, modifier = pressMotion)
                Text(
                    text = description,
                    modifier = pressMotion,
                    fontFamily = IBMPlexMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    lineHeight = 12.sp,
                    letterSpacing = (-0.2).sp,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

internal fun Modifier.frostedNavigationSurface(
    backdrop: FrostBackdrop?,
    surface: Color,
    shape: androidx.compose.ui.graphics.Shape,
    progress: Float = 1f,
    surfaceAlpha: Float? = null,
    observeBackdrop: Boolean = false,
    backdropOpacity: Float = 1f,
    opaqueBackground: Boolean = true,
    lowPerformanceSurface: Color? = null,
    lowPerformanceSurfaceAlpha: Float = 1f,
    expandingPlayer: Boolean = false,
): Modifier = composed {
    val lightweightMode = !expandingPlayer && LocalPerformance.current.glass
    var position by remember { mutableStateOf(Offset.Zero) }
    val revealPaint = remember { Paint() }
    val density = LocalDensity.current.density
    val grain = remember(density, lightweightMode) {
        if (lightweightMode) null else irideGrainBrush(density)
    }
    this
        .then(
            if (lightweightMode) Modifier
            else Modifier.onGloballyPositioned { position = it.positionOnScreen() },
        )
        .clip(shape)
        // The observer must share the blur's clipped layer. Invalidating a node outside this
        // clip only replays the inner cached layer, which can still contain the unblurred fallback.
        .then(if (observeBackdrop && !lightweightMode) Modifier.observeFrostBackdrop(backdrop) else Modifier)
        .drawBehind {
            if (lightweightMode && lowPerformanceSurface != null) {
                drawRect(lowPerformanceSurface.copy(alpha = lowPerformanceSurfaceAlpha.coerceIn(0f, 1f)))
                return@drawBehind
            }
            val reveal = progress.coerceIn(0f, 1f)
            if (reveal <= 0f) return@drawBehind
            if (lightweightMode) {
                drawRect(surface, alpha = reveal * (surfaceAlpha ?: StarSoundFolio.FrostedFallbackOpacity))
                return@drawBehind
            }
            val backdropReady = backdrop != null && backdrop.content.size.width > 0 &&
                backdrop.content.size.height > 0
            if (backdropReady) {
                // Fade each control locally; mutating the shared layer's alpha also changes menus
                // and other controls that reference it in the same frame.
                val sampleOpacity = backdropOpacity.coerceIn(0f, 1f)
                val sampleAlpha = reveal * sampleOpacity
                if (sampleAlpha < 1f) {
                    revealPaint.alpha = sampleAlpha
                    drawContext.canvas.saveLayer(Rect(Offset.Zero, size), revealPaint)
                }
                // Opaque panels replace the page; glass blends the blur over the visible content.
                if (opaqueBackground && sampleOpacity == 1f) drawRect(surface.copy(alpha = 1f))
                drawFrostedBackdrop(backdrop, position)
                if (sampleAlpha < 1f) drawContext.canvas.restore()
            }
            drawRect(
                surface,
                alpha = reveal * (surfaceAlpha ?: if (backdropReady) {
                    StarSoundFolio.FrostedSurfaceOpacity
                } else {
                    StarSoundFolio.FrostedFallbackOpacity
                }),
            )
            // Blur replaces the sharp backdrop grain. Restore it only on a ready blurred surface;
            // the unblurred fallback already inherits the background's texture.
            if (backdropReady) {
                // Sample in the same coordinates as the backdrop, not the moving control's local
                // origin. Scrolling/dragging reveals another part of the field beneath the clip.
                val sampleOffset = position - backdrop.positionOnScreen
                drawIrideSurfaceGrain(grain!!, reveal * StarSoundFolio.SurfaceGrainOpacity, sampleOffset)
            }
        }
}
