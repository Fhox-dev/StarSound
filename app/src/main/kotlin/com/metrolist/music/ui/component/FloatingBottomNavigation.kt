package com.metrolist.music.ui.component

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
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
import com.metrolist.music.ui.utils.pressScale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

val FloatingBottomNavigationHeight = IrideBottomDockTouchTargetSize + IrideMiniPlayerContentInset * 2
private val BottomDockSelectionInset = 2.dp
private val BottomDockPressedSelectionInset = 4.dp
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
    val selectedRoute = activeScreen?.route ?: rememberedScreenRoute
    val selectedIndex = navigationItems.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)
    var visualIndex by remember { mutableIntStateOf(selectedIndex) }
    var dragPosition by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var dragStretch by remember { mutableFloatStateOf(0f) }
    var dragDirection by remember { mutableIntStateOf(1) }
    var isDragging by remember { mutableStateOf(false) }
    var pressedTabIndex by remember { mutableIntStateOf(-1) }
    var indicatorDirection by remember { mutableIntStateOf(1) }
    var previousIndicatorIndex by remember { mutableIntStateOf(selectedIndex) }
    val reducedMotion = rememberReducedMotion()
    val selectionInset by animateDpAsState(
        targetValue = if (pressedTabIndex >= 0 || isDragging) {
            BottomDockPressedSelectionInset
        } else {
            BottomDockSelectionInset
        },
        animationSpec = when {
            reducedMotion -> snap()
            pressedTabIndex >= 0 || isDragging -> spring(dampingRatio = 0.55f, stiffness = 420f)
            else -> spring(dampingRatio = 0.7f, stiffness = 300f)
        },
        label = "bottomNavigationSelectionInset",
    )
    val dockMotion = LocalIrideBottomDockMotion.current
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val expansion = iridePlayerExpansionPhase(expansionProgress)
    val contentScale = (irideMp3ShellScale(expansionProgress) / 0.85f).coerceAtMost(1f)
    val coroutineScope = rememberCoroutineScope()
    val currentOnItemClick by rememberUpdatedState(onItemClick)
    var navigationJob by remember { mutableStateOf<Job?>(null) }
    val selectScreen: (Screens, Boolean) -> Unit = { screen, selected ->
        navigationJob?.cancel()
        val targetIndex = navigationItems.indexOf(screen)
        indicatorDirection = if (targetIndex >= visualIndex) 1 else -1
        visualIndex = targetIndex
        navigationJob = coroutineScope.launch {
            if (!selected && !reducedMotion) {
                // Start the indicator before composing the destination.
                repeat(3) { withFrameNanos { } }
            }
            currentOnItemClick(screen, selected)
        }
    }
    LaunchedEffect(selectedIndex) {
        if (!isDragging) visualIndex = selectedIndex
    }
    LaunchedEffect(visualIndex) {
        if (visualIndex != previousIndicatorIndex) {
            indicatorDirection = if (visualIndex > previousIndicatorIndex) 1 else -1
            previousIndicatorIndex = visualIndex
        }
    }
    LaunchedEffect(visible) {
        if (!visible) {
            navigationJob?.cancel()
            isDragging = false
            pressedTabIndex = -1
            dragStretch = 0f
            visualIndex = selectedIndex
            dockMotion?.reset()
        }
    }
    val indicatorLeft by animateFloatAsState(
        targetValue = if (isDragging) {
            dragPosition - if (dragDirection > 0) dragStretch else 0f
        } else {
            visualIndex.toFloat()
        },
        animationSpec = when {
            reducedMotion -> snap()
            indicatorDirection > 0 -> BottomDockHighlightTrail
            else -> BottomDockHighlightLead
        },
        label = "bottomNavigationIndicatorLeadingEdge",
    )
    val indicatorRight by animateFloatAsState(
        targetValue = if (isDragging) {
            dragPosition + 1f + if (dragDirection < 0) dragStretch else 0f
        } else {
            visualIndex.toFloat() + 1f
        },
        animationSpec = when {
            reducedMotion -> snap()
            indicatorDirection > 0 -> BottomDockHighlightLead
            else -> BottomDockHighlightTrail
        },
        label = "bottomNavigationIndicatorTrailingEdge",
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
            .clip(panelShape)
            .padding(IrideMiniPlayerContentInset)
            .selectableGroup()
            .pointerInput(selectedRoute, navigationItems, reducedMotion, dockMotion, layoutDirection) {
                val segmentWidthPx = size.width.toFloat() / navigationItems.size
                if (segmentWidthPx <= 0f) return@pointerInput
                val activationThresholdPx = 12.dp.toPx()
                val resistancePx = 120.dp.toPx()
                var horizontalNavigation: Boolean? = null
                var rawDragPosition = selectedIndex.toFloat()
                var travel = Offset.Zero
                try {
                    detectDragGestures(
                        onDragStart = {
                            navigationJob?.cancel()
                            dragPosition = selectedIndex.toFloat()
                            dragStretch = 0f
                            rawDragPosition = dragPosition
                            horizontalNavigation = null
                            travel = Offset.Zero
                            dockMotion?.reset()
                        },
                        onDragEnd = {
                            if (isDragging) {
                                val targetIndex = dragPosition.roundToInt()
                                isDragging = false
                                dragStretch = 0f
                                val targetScreen = navigationItems[targetIndex]
                                if (selectedRoute != targetScreen.route) {
                                    selectScreen(targetScreen, false)
                                } else {
                                    visualIndex = targetIndex
                                }
                            }
                            dockMotion?.reset()
                        },
                        onDragCancel = {
                            isDragging = false
                            dragStretch = 0f
                            visualIndex = selectedIndex
                            dockMotion?.reset()
                        },
                        onDrag = { change, amount ->
                            travel += amount
                            if (horizontalNavigation == null) {
                                horizontalNavigation = abs(travel.x) > abs(travel.y)
                                isDragging = horizontalNavigation == true
                            }
                            if (isDragging) {
                                val logicalDelta = (if (isRtl) -amount.x else amount.x) / segmentWidthPx
                                rawDragPosition += logicalDelta
                                dragPosition = rawDragPosition.coerceIn(0f, navigationItems.lastIndex.toFloat())
                                if (logicalDelta != 0f) {
                                    dragDirection = if (logicalDelta > 0f) 1 else -1
                                    indicatorDirection = dragDirection
                                    dragStretch = (abs(logicalDelta) * 1.35f).coerceIn(0f, 0.22f)
                                }
                            }
                            if (!reducedMotion) {
                                // Tab selection follows horizontal travel; only excess travel pulls the box.
                                val resistedTravel = if (isDragging) {
                                    Offset((rawDragPosition - dragPosition) * segmentWidthPx, travel.y)
                                } else travel
                                val distance = resistedTravel.getDistance()
                                val pull = if (distance > activationThresholdPx) {
                                    resistedTravel * ((distance - activationThresholdPx) / (distance * resistancePx))
                                } else Offset.Zero
                                dockMotion?.updateDrag(pull / sqrt(1f + pull.getDistanceSquared()), true)
                            }
                            change.consume()
                        },
                    )
                } finally {
                    isDragging = false
                    dragStretch = 0f
                    dockMotion?.reset()
                }
            },
    ) {
        val contentWidthPx = with(LocalDensity.current) { maxWidth.roundToPx() }
        // Layout and drawing share integer edges so weighted rounding cannot shift the highlight.
        val tabEdges = remember(contentWidthPx, navigationItems.size) {
            IntArray(navigationItems.size + 1) { index ->
                (contentWidthPx.toLong() * index / navigationItems.size).toInt()
            }
        }
        val density = LocalDensity.current
        val indicatorInsetPx = with(density) { selectionInset.roundToPx().toFloat() }
        val contentInsetPx = with(density) { IrideMiniPlayerContentInset.roundToPx().toFloat() }
        val selectionRadius = IrideFolio.ControlsCornerRadius - IrideMiniPlayerContentInset - selectionInset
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
        val indicatorStart = edgePosition(indicatorLeft) + indicatorInsetPx
        val indicatorEnd = edgePosition(indicatorRight) - indicatorInsetPx
        val indicatorShape = FolioShape(selectionRadius)
        Canvas(Modifier.fillMaxSize()) {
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
                    val buttonLeft = tabEdges[index].toFloat()
                    val buttonWidth = (tabEdges[index + 1] - tabEdges[index]).toFloat()
                    val maskStart = (indicatorStart - buttonLeft).coerceIn(0f, buttonWidth)
                    val maskEnd = (indicatorEnd - buttonLeft).coerceIn(0f, buttonWidth)
                    NavigationButton(
                        screen = screen,
                        selected = selectedRoute == screen.route,
                        maskStart = if (isRtl) buttonWidth - maskEnd else maskStart,
                        maskEnd = if (isRtl) buttonWidth - maskStart else maskEnd,
                        contentScale = contentScale,
                        reducedMotion = reducedMotion,
                        onPressedChanged = { pressed ->
                            if (pressed) pressedTabIndex = index
                            else if (pressedTabIndex == index) pressedTabIndex = -1
                        },
                        onItemClick = { screen, selected -> selectScreen(screen, selected) },
                        contentColor = contentColor,
                    )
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
    onPressedChanged: (Boolean) -> Unit,
    onItemClick: (Screens, Boolean) -> Unit,
    contentColor: Color,
    maskStart: Float,
    maskEnd: Float,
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
    val selectionBounce = remember { Animatable(1f) }
    var previousSelected by remember { mutableStateOf(selected) }
    LaunchedEffect(selected, reducedMotion) {
        if (selected && !previousSelected && !reducedMotion) {
            selectionBounce.snapTo(0.88f)
            selectionBounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.52f, stiffness = 650f),
            )
        } else if (reducedMotion) {
            selectionBounce.snapTo(1f)
        }
        previousSelected = selected
    }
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
        NavigationButtonContent(
            screen = screen,
            active = false,
            color = contentColor.copy(alpha = contentColor.alpha * 0.72f),
            contentScale = contentScale,
            selectionBounce = { selectionBounce.value },
            interactionSource = interactionSource,
        )
        NavigationButtonContent(
            screen = screen,
            active = true,
            color = contentColor,
            maskStart = maskStart,
            maskEnd = maskEnd,
            contentScale = contentScale,
            selectionBounce = { selectionBounce.value },
            interactionSource = interactionSource,
            modifier = Modifier.drawWithContent {
                if (maskEnd > maskStart) {
                    clipRect(left = maskStart, right = maskEnd) {
                        this@drawWithContent.drawContent()
                    }
                }
            },
        )
    }
}

@Composable
private fun NavigationButtonContent(
    screen: Screens,
    active: Boolean,
    color: Color,
    maskStart: Float = 0f,
    maskEnd: Float = 0f,
    contentScale: Float,
    selectionBounce: () -> Float,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
        modifier = modifier
            .graphicsLayer {
                val bounce = selectionBounce().coerceIn(0f, 1f)
                val selectedScale = 0.92f + bounce * 0.08f
                scaleX = contentScale * selectedScale
                scaleY = contentScale * selectedScale
            }
            .pressScale(interactionSource, pressedScale = 0.85f)
            .fillMaxSize()
            .padding(horizontal = 3.dp)
            .clearAndSetSemantics { },
    ) {
        Icon(
            painter = painterResource(if (active) screen.iconIdActive else screen.iconIdInactive),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = stringResource(screen.titleId),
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
    effect: FolioEffect = FolioEffect.ActionButtons,
): Modifier = composed {
    val lightweightMode by rememberSimplifiedFolioEffect(effect)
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
                drawRect(surface, alpha = reveal * (surfaceAlpha ?: IrideFolio.FrostedFallbackOpacity))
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
                    IrideFolio.FrostedSurfaceOpacity
                } else {
                    IrideFolio.FrostedFallbackOpacity
                }),
            )
            // Blur replaces the sharp backdrop grain. Restore it only on a ready blurred surface;
            // the unblurred fallback already inherits the background's texture.
            if (backdropReady) {
                // Sample in the same coordinates as the backdrop, not the moving control's local
                // origin. Scrolling/dragging reveals another part of the field beneath the clip.
                val sampleOffset = position - backdrop.positionOnScreen
                drawIrideSurfaceGrain(grain!!, reveal * IrideFolio.SurfaceGrainOpacity, sampleOffset)
            }
        }
}
