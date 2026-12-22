/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.search

import com.metrolist.music.ui.theme.drawFolioRoundRect

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.navigation.NavController
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.metrolist.music.R
import com.metrolist.music.constants.SearchSource
import com.metrolist.music.ui.component.IridePageTopBar
import com.metrolist.music.ui.component.FrostBackdrop
import com.metrolist.music.ui.component.LocalScreenFrostBackdrop
import com.metrolist.music.ui.component.LocalScreenFrostBackground
import com.metrolist.music.ui.component.rememberFrostBackdrop
import com.metrolist.music.ui.component.recordFrostBackdrop
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.StarSoundFolio
import com.metrolist.music.ui.component.FolioLowPerformanceSurfaceColor
import com.metrolist.music.ui.component.starSoundFolioControlSurface
import com.metrolist.music.ui.component.StarSoundFolioContextMotionSpec
import com.metrolist.music.ui.component.IrideArtistArtwork
import com.metrolist.music.ui.component.ArtistPhotoBlurEffects
import com.metrolist.music.ui.component.RubberBandPull
import com.metrolist.music.ui.component.IrideTypewriterCursorBlinkMillis
import com.metrolist.music.ui.component.artistPhotoBlurProgress
import com.metrolist.music.ui.component.LocalStarSoundFolioScrimColor
import com.metrolist.music.ui.component.LocalIridePageOverscrollPull
import com.metrolist.music.ui.component.LocalIridePageTitleVisible
import com.metrolist.music.ui.component.LocalIridePageFrostBackdrop
import com.metrolist.music.ui.component.LocalTabWelcome
import com.metrolist.music.ui.component.LocalDetailMotion
import com.metrolist.music.ui.component.rememberDetailMotion
import com.metrolist.music.ui.component.TabWelcome
import com.metrolist.music.ui.component.iridePageTitleTextStyle
import com.metrolist.music.ui.component.rememberStarSoundFolioFade
import com.metrolist.music.ui.component.rememberRubberBandPull
import com.metrolist.music.ui.component.rememberTabWelcome
import com.metrolist.music.ui.component.tabHeaderEntrance
import com.metrolist.music.ui.screens.Screens
import com.metrolist.music.ui.utils.irideEnter
import com.metrolist.innertube.models.YTItem
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.viewmodels.OnlineSearchSuggestionViewModel
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import com.metrolist.music.ui.component.starSoundFolioInputSurface

/** The same field moves between the page header and the keyboard without losing focus. */
@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun SearchScene(
    navController: NavController,
    query: TextFieldValue,
    submittedQuery: String,
    event: SearchSceneEvent,
    backPull: State<SearchBackPull?>?,
    lightweightMode: Boolean,
    reducedMotion: Boolean,
    keyboardRequestRevision: Int,
    onMotionComplete: (Int) -> Unit,
    landingColor: Color,
    resultBackground: Color,
    landingInk: Color,
    landingSecondary: Color,
    textState: TextFieldState,
    searchSource: SearchSource,
    focusRequester: FocusRequester,
    listState: LazyListState,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    onSubmit: (String) -> Unit,
    onComplete: (String, Boolean) -> Unit,
    onOpenArtist: (String, String, String?) -> Unit,
    onOpenAlbum: (String, String?) -> Unit,
    onOpenItem: (YTItem) -> Unit,
    artistArtwork: IrideArtistArtwork? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    landingContent: @Composable (header: @Composable () -> Unit) -> Unit,
    content: @Composable (header: @Composable () -> Unit) -> Unit,
) {
    val editing = event.mode == SearchSceneMode.Editing
    val density = LocalDensity.current
    val simpleSearchRendering = lightweightMode || reducedMotion
    val initialLanding = event.revision == 0 && event.mode == SearchSceneMode.Landing && submittedQuery.isBlank()
    val welcome = rememberTabWelcome(
        Screens.Search,
        skip = simpleSearchRendering || !initialLanding,
        reduceItems = simpleSearchRendering,
    ) {
        listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
    }
    // The field and its separately drawn icon must travel together until the editor takes over.
    val fieldWelcome = if (welcome.finished.value) Modifier else Modifier.irideEnter(welcome.control, 14.dp)
    val fieldBackdrop = rememberFrostBackdrop(
        background = LocalScreenFrostBackground.current, backgroundColor = Color.Black, blurredScale = 0.5f,
    )
    val titleStyle = iridePageTitleTextStyle()
    val title = stringResource(R.string.search)
    val artworkInk = MaterialTheme.colorScheme.textPrimary
    val artworkSecondary = MaterialTheme.colorScheme.textSecondary
    val result = searchSceneHasResult(event, submittedQuery)
    val resultPull = rememberRubberBandPull()
    val landingPull = rememberRubberBandPull()
    val pagePull = if (submittedQuery.isBlank()) landingPull else resultPull
    val interactions = remember { MutableInteractionSource() }
    var confirmationCursorVisible by remember { mutableStateOf(false) }
    LaunchedEffect(event.revision, simpleSearchRendering) {
        confirmationCursorVisible = false
        if (event.confirmsSearch && !simpleSearchRendering) {
            repeat(3) {
                confirmationCursorVisible = true
                delay(IrideTypewriterCursorBlinkMillis)
                confirmationCursorVisible = false
                delay(IrideTypewriterCursorBlinkMillis)
            }
        }
    }
    var sceneSize by remember { mutableStateOf(Size.Zero) }
    var sceneTop by remember { mutableFloatStateOf(0f) }
    val imeTargetBottom = WindowInsets.imeAnimationTarget.getBottom(density)
    val imeTarget = WindowInsets.imeAnimationTarget
    val ime = WindowInsets.ime
    val imeVisibleBottom = ime.getBottom(density)
    val currentDismiss by rememberUpdatedState(onDismiss)
    val currentMotionComplete by rememberUpdatedState(onMotionComplete)
    LaunchedEffect(event.revision, editing, keyboardRequestRevision) {
        if (!editing || keyboardRequestRevision != event.revision) return@LaunchedEffect
        val keyboardSession = SearchKeyboardSession()
        // The IME can consume Android Back before the activity's BackHandler sees it.
        snapshotFlow { ime.getBottom(density) to imeTarget.getBottom(density) }
            .collect { (visibleBottom, targetBottom) ->
                if (keyboardSession.dismissesEditor(visibleBottom, targetBottom)) currentDismiss()
            }
    }
    val windowSize = LocalWindowInfo.current.containerSize
    val windowHeight = windowSize.height
    val visibleHeader = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "search_header" }
    val headerVisible = visibleHeader != null
    val headerStart = with(density) {
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        listState.layoutInfo.beforeContentPadding.takeIf { it > 0 }?.toFloat()
            ?: (statusTop + if (gestureNavigationEnabled()) StarSoundFolio.TitleTopSpacing else StarSoundFolio.TitleAfterControls).toPx()
    }
    // Page motion is immediate and never changes the animation's destination.
    val pageOffset = searchArtworkPageOffset(
        visibleHeader?.offset,
        maxOf((windowHeight - sceneTop).coerceAtLeast(0f), sceneSize.width),
        listState.firstVisibleItemIndex,
    )
    val fullHeight = (windowHeight - sceneTop).coerceAtLeast(0f)
    val stickyTop = with(density) {
        (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + StarSoundFolio.ControlsTopSpacing +
            (StarSoundFolio.ControlsHeight - StarSoundFolio.ControlSurfaceSize) / 2).toPx()
    }
    val titleHeight = with(density) { titleStyle.lineHeight.toDp() }
    val titleGap = titleHeight + 14.dp
    val resultHeight = StarSoundFolio.ControlSurfaceSize
    val resultHeightPx = with(density) { resultHeight.toPx() }
    val marginPx = with(density) { 20.dp.toPx() }
    val titleGapPx = with(density) { titleGap.toPx() }
    val editorHeightPx = with(density) { 52.dp.toPx() }
    val keyboardGapPx = with(density) { 24.dp.toPx() }
    var knownKeyboardBottom by remember { mutableIntStateOf(0) }
    SideEffect {
        if (imeTargetBottom > 0) knownKeyboardBottom = imeTargetBottom
    }
    // Use the IME's destination, never its changing animation frames. The field has one motion.
    val placement = searchScenePlacement(
        viewportHeight = fullHeight,
        initialFieldTop = headerStart + titleGapPx,
        editing = editing && !lightweightMode,
        hasResult = result,
        keyboardTargetBottom = imeTargetBottom.takeIf { it > 0 } ?: knownKeyboardBottom,
        keyboardFallbackReady = false,
        fieldHeight = with(density) { 52.dp.toPx() },
        resultHeight = if (lightweightMode) editorHeightPx else resultHeightPx,
        gap = with(density) { (if (lightweightMode) 0.dp else 24.dp).toPx() },
    )
    val restingTop = if (result) placement.resultTop else headerStart + titleGapPx
    val restingHeightPx = if (result && !lightweightMode) resultHeightPx else editorHeightPx
    val returningToRoot = event.returnsToRoot && submittedQuery.isNotBlank()
    val restingScrollOffset = when {
        result -> pageOffset.coerceAtLeast(stickyTop - restingTop)
        returningToRoot -> 0f
        else -> pageOffset
    }
    val targetPose = SearchScenePose(
        centerY = if (editing) placement.fieldTop + editorHeightPx * 0.5f else restingTop + restingHeightPx * 0.5f,
        lift = if (editing) 1f else 0f,
        result = if (result) 1f else 0f,
        funnel = if (editing || result) 1f else 0f,
    )
    val rendered = remember {
        SearchSceneSnapshot(targetPose.copy(centerY = restingTop + restingHeightPx * 0.5f + pageOffset + pagePull.offset, lift = 0f))
    }
    val confirming = event.confirmsSearch
    val motionFrom = remember(event.revision) { rendered.pose }
    val motion = remember(event.revision) {
        Animatable(
            SearchSceneFrame(motionFrom.centerY, if (event.revision == 0) 1f else 0f),
            TwoWayConverter<SearchSceneFrame, AnimationVector2D>(
                convertToVector = { AnimationVector2D(it.centerY, it.progress) },
                convertFromVector = { SearchSceneFrame(it.v1, it.v2) },
            ),
            visibilityThreshold = SearchSceneFrame(0.5f, 0.002f),
        )
    }
    val visibleBackPull = if (backPull != null) {
        remember(backPull, event, motion) {
            derivedStateOf {
                backPull.value?.takeIf { it.revision == event.revision && !it.fromEditor }?.let { pull ->
                    if (returningToRoot) {
                        pull.copy(exitProgress = motion.value.progress.coerceIn(0f, 1f))
                    } else pull
                }
            }
        }
    } else null
    val backBlurEffects = remember(density) {
        ArtistPhotoBlurEffects(with(density) { StarSoundFolio.FrostedBlurRadius.toPx() }, TileMode.Decal)
    }
    fun editorPull() = backPull?.value?.takeIf { it.revision == event.revision && it.fromEditor }
    val closingEditor = !editing && motionFrom.lift > 0f && editorPull() != null
    val editorReturn = if (editing) 0f else motion.value.progress.coerceIn(0f, 1f)
    var settledRevision by remember { mutableIntStateOf(-1) }
    val pageReveal = remember { Animatable(1f) }
    val restingCenter = targetPose.centerY + restingScrollOffset + (if (returningToRoot) 0f else pagePull.offset)
    val currentRestingCenter = rememberUpdatedState(restingCenter)
    val destinationCenter = when {
        !editing && settledRevision == event.revision -> motion.value.centerY
        editing -> targetPose.centerY
        else -> searchSceneKeyboardSafeTop(
            restingCenter - restingHeightPx * 0.5f, imeVisibleBottom > 0,
            fullHeight, fullHeight, imeVisibleBottom, restingHeightPx, 1f, 0f,
        ) + restingHeightPx * 0.5f
    }
    val redirectVelocity = remember(motion, destinationCenter) { motion.velocity }
    LaunchedEffect(motion, simpleSearchRendering, destinationCenter) {
        if (!editing && settledRevision == event.revision) return@LaunchedEffect
        val destination = SearchSceneFrame(destinationCenter, 1f)
        if (simpleSearchRendering) {
            // Reduced motion still communicates a return through a short crossfade.
            if (event.returnsToRoot) motion.animateTo(destination, tween(180))
            else motion.snapTo(destination)
            return@LaunchedEffect
        }
        // The same spring owns position and visual progress. A late first IME target redirects
        // it with its current velocity, without a timeout, held phase, or second eased path.
        motion.animateTo(
            destination,
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = SearchMotionStiffness,
                visibilityThreshold = SearchSceneFrame(0.5f, 0.002f),
            ),
            initialVelocity = redirectVelocity,
        )
    }
    val progress = motion.value.progress.coerceIn(0f, 1f)
    val pose = searchScenePose(motionFrom, targetPose, progress, editing, confirming)
    val lift = pose.lift
    val frost = lift
    val resultProgress = pose.result
    val renderedArtwork = remember { SearchSceneArtworkSnapshot(artistArtwork) }
    val previousArtwork = remember(event.revision) { renderedArtwork.artwork }
    val sceneArtwork = if (simpleSearchRendering) null else {
        artistArtwork ?: previousArtwork?.takeIf { targetPose.result == 0f && resultProgress > 0f }
    }
    SideEffect { renderedArtwork.artwork = sceneArtwork }
    val primary = lerpColor(landingInk, artworkInk, resultProgress)
    val secondary = lerpColor(landingSecondary, artworkSecondary, resultProgress)
    val funnel = pose.funnel
    val collapsed = if (lightweightMode) 0f else resultProgress * (1f - lift)
    val fieldHeightPx = with(density) { lerp(52.dp.toPx(), resultHeight.toPx(), collapsed) }
    // Only the header returns to the landing position. Keep the outgoing artwork scrolled.
    val headerOffset = if (returningToRoot) pageOffset.coerceAtLeast(-titleGapPx) * (1f - progress) else pageOffset
    val anchorTop = headerStart + (headerOffset + pagePull.offset) * (1f - lift)
    val titleScroll = (-headerOffset / titleGapPx).coerceIn(0f, 1f)
    val controlsBottom = with(density) {
        (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + StarSoundFolio.ControlsTopSpacing + StarSoundFolio.ControlsHeight).toPx()
    }
    val pageIsScrolled by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }
    val fieldSurfaceProgress by animateFloatAsState(
        targetValue = if (result && (lightweightMode || !editing && pageIsScrolled)) 1f else 0f,
        animationSpec = tween(if (reducedMotion) 0 else 180),
        label = "searchFieldSurface",
    )
    val menuMeetsContent by remember(listState, controlsBottom) {
        derivedStateOf {
            val layout = listState.layoutInfo
            layout.visibleItemsInfo.firstOrNull()?.let {
                it.offset + layout.beforeContentPadding <= controlsBottom
            } ?: false
        }
    }
    val menuSurfaceProgress = rememberStarSoundFolioFade(
        if (pageIsScrolled && menuMeetsContent) 1f else 0f,
        reducedMotion,
    )
    val artworkBlur = with(density) {
        if (simpleSearchRendering) 0f else artistPhotoBlurProgress(
            if (headerVisible) placement.resultTop + pageOffset else if (listState.firstVisibleItemIndex > 0) Float.NEGATIVE_INFINITY else placement.resultTop,
            placement.resultTop,
            controlsBottom,
            StarSoundFolio.ArtistPhotoBlurLead.toPx(),
            StarSoundFolio.TopScrimFadeHeight.toPx(),
        )
    }
    val initialHeaderHeight = titleGap + 52.dp
    // Moving the editor must not remeasure the complete results list on every animation frame.
    val headerHeight = if (submittedQuery.isNotBlank() || result) {
        titleGap + (if (lightweightMode) 52.dp else resultHeight) + 16.dp
    } else initialHeaderHeight
    val currentHeaderHeight = rememberUpdatedState(headerHeight)
    val currentContent = rememberUpdatedState(content)
    val currentLandingContent = rememberUpdatedState(landingContent)
    val centerY = if (!editing && settledRevision == event.revision) {
        restingCenter
    } else motion.value.centerY
    val proposedFieldTop = centerY - fieldHeightPx * 0.5f
    // Make room for Back only as the field approaches the pinned controls.
    val fieldInset = if (navigationIcon == null) marginPx else {
        lerp(marginPx, with(density) { 80.dp.toPx() }, titleScroll * resultProgress * (1f - lift))
    }
    val fieldWidth = (sceneSize.width - fieldInset - marginPx).coerceAtLeast(1f)
    val iconAlpha = ((funnel - 0.48f) / 0.52f).coerceIn(0f, 1f)
    val fieldInk = Color.White
    val fieldSecondary = Color.White.copy(alpha = 0.72f)
    val queryStyle = TextStyle(
        color = fieldInk.copy(alpha = fieldInk.alpha * if (event.returnsToRoot) 1f - progress else 1f),
        fontFamily = IBMPlexMonoFontFamily,
        fontSize = 16.sp,
        fontWeight = FontWeight(lerp(400f, 700f, collapsed).roundToInt()),
        textAlign = TextAlign.Start,
    )
    val titleTextLeft = with(density) { 52.dp.toPx() }
    val textStart = lerp(with(density) { (16.dp + 36.dp * iconAlpha).toPx() }, titleTextLeft, collapsed)
    val impact = if (confirming) searchScenePressure(progress) else 0f
    val fieldScale = if (simpleSearchRendering) 1f else pose.scale
    // Insets are read at placement time, not from the previous composition frame.
    fun safeFieldTop(): Float = searchSceneKeyboardSafeTop(
        proposedFieldTop,
        editing || ime.getBottom(density) > 0,
        fullHeight,
        if (editing) sceneSize.height else fullHeight,
        ime.getBottom(density),
        fieldHeightPx,
        fieldScale,
        keyboardGapPx * lift * lift * lift * lift,
    )
    val fieldTop = safeFieldTop()
    SideEffect {
        rendered.pose = pose.copy(centerY = fieldTop + fieldHeightPx * 0.5f)
    }
    LaunchedEffect(event.revision, editing) {
        if (editing) return@LaunchedEffect
        snapshotFlow {
            searchSceneCanAttach(
                motion.value.progress, motion.isRunning, ime.getBottom(density),
                motion.value.centerY, currentRestingCenter.value,
            )
        }.first { it }
        settledRevision = event.revision
        currentMotionComplete(event.revision)
    }
    val iconSizePx = with(density) { 48.dp.toPx() }
    val iconTop = fieldTop + (fieldHeightPx - iconSizePx) * 0.5f
    val iconLeft = fieldInset + with(density) { 4.dp.toPx() }
    val titleConvergence = if (simpleSearchRendering) 0f else ((lift - 0.12f) / 0.88f).coerceIn(0f, 1f)
    val titleScale = lerp(1f, 0.12f, titleConvergence)
    val titleVisibility = when {
        editing && reducedMotion && !lightweightMode -> 0f
        navigationIcon != null -> ((anchorTop - controlsBottom) / (headerStart - controlsBottom).coerceAtLeast(1f))
            .coerceIn(0f, 1f)
        else -> 1f - titleScroll
    }

    val suggestionsModel: OnlineSearchSuggestionViewModel =
        hiltViewModel(key = "searchSceneSuggestions")
    val suggestions by suggestionsModel.viewState.collectAsState()
    LaunchedEffect(query.text, editing, searchSource) {
        suggestionsModel.previewResultsEnabled = editing && searchSource == SearchSource.ONLINE
        suggestionsModel.query.value = if (suggestionsModel.previewResultsEnabled) query.text else ""
    }
    val sceneBackground = if (lightweightMode && submittedQuery.isNotBlank()) resultBackground else landingColor
    Box(
        Modifier.fillMaxSize().background(sceneBackground)
            .onSizeChanged { sceneSize = Size(it.width.toFloat(), it.height.toFloat()) }
            .onGloballyPositioned { sceneTop = it.positionInWindow().y },
    ) {
        SearchScenePage(
            sceneArtwork, pageOffset, artworkBlur, resultPull, landingPull, editing, motion,
            motionFrom.lift, targetPose.lift, motionFrom.result, targetPose.result,
            submittedQuery.isNotBlank(), returningToRoot, simpleSearchRendering, visibleBackPull, backBlurEffects,
            pageReveal, currentHeaderHeight, currentContent,
            if (lightweightMode) null else fieldBackdrop, currentLandingContent, initialHeaderHeight, welcome,
        )
        if (lift > 0f || editing || frost > 0f) {
            Box(
                Modifier.fillMaxSize().background(
                    Color.Black.copy(
                        alpha = when {
                            lightweightMode -> frost
                            simpleSearchRendering -> 0.55f * frost
                            else -> 0.20f * frost
                        },
                    ),
                )
                    .clickable(
                        enabled = editing,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }
        if (navigationIcon != null) {
            Box(Modifier.graphicsLayer { alpha = resultProgress }) {
                IridePageTopBar(
                    title = if (lightweightMode) "" else title,
                    progress = 0f,
                    navigationIcon = navigationIcon,
                )
            }
        }
        // Both resting headers follow the page; only the open editor detaches from it.
        // Keep the native field and FocusRequester attached even when its lazy header is recycled.
        Box(Modifier.fillMaxSize().graphicsLayer {
            alpha = if (simpleSearchRendering || result || returningToRoot || headerVisible || editing || lift > 0f || motion.isRunning || progress < 1f) 1f else 0f
        }) {
            Text(
                text = title,
                style = titleStyle,
                color = primary,
                modifier = Modifier.offset {
                    IntOffset(
                        lerp(marginPx, iconLeft, titleConvergence).roundToInt(),
                        lerp(anchorTop, iconTop + with(density) { 4.dp.toPx() }, titleConvergence)
                            .roundToInt(),
                    )
                }.then(if (simpleSearchRendering) Modifier else Modifier.blur((3f * titleConvergence).dp)).graphicsLayer {
                    transformOrigin = TransformOrigin(0.12f, 0.5f)
                    scaleX = if (simpleSearchRendering) 1f else titleScale
                    scaleY = if (simpleSearchRendering) 1f else titleScale * (1f - 0.3f * titleConvergence)
                    alpha = (1f - titleConvergence) * titleVisibility * welcome.header.value
                }.drawWithContent {
                    if (simpleSearchRendering) {
                        drawContent()
                        return@drawWithContent
                    }
                    val throat = size.width * (1f - 0.88f * titleConvergence)
                    val funnelPath = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, 0f)
                        lineTo(throat, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    clipPath(funnelPath) { this@drawWithContent.drawContent() }
                }.then(
                    if (result || editing || titleVisibility == 0f) Modifier
                    else Modifier.clickable(interactionSource = interactions, indication = null, onClick = onOpen),
                ).then(
                    if (titleVisibility == 0f || (!simpleSearchRendering && editing)) Modifier.clearAndSetSemantics {}
                    else Modifier.semantics { heading() },
                ),
            )
            Box(
                Modifier.offset {
                    val top = safeFieldTop()
                    rendered.pose = pose.copy(centerY = top + fieldHeightPx * 0.5f)
                    IntOffset(fieldInset.roundToInt(), top.roundToInt())
                }
                    .width(with(density) { fieldWidth.toDp() })
                    .height(with(density) { fieldHeightPx.toDp() })
                    .then(fieldWelcome)
                    .graphicsLayer {
                        val pull = editorPull()
                        val remaining = 1f - editorReturn
                        translationX = if (pull == null) 0f else pull.direction * SearchBackTravel.toPx() * pull.progress * remaining
                        renderEffect = if (pull == null) null else backBlurEffects.at(searchBackBlur(pull.progress) * remaining)
                        translationY = safeFieldTop().let { it - it.roundToInt() }
                        scaleX = fieldScale
                        scaleY = fieldScale
                        shape = StarSoundFolio.ControlsShape
                        clip = false
                    }.starSoundFolioInputSurface()
                        .starSoundFolioControlSurface(
                            progress = fieldSurfaceProgress,
                            backdrop = fieldBackdrop,
                            forceArtworkSurface = false,
                            shape = StarSoundFolio.ControlsShape,
                            lowPerformanceSurface = FolioLowPerformanceSurfaceColor,
                        )
                    .drawWithContent {
                        drawContent()
                        if (impact > 0f) {
                            drawFolioRoundRect(
                                color = Color.Black.copy(alpha = 0.05f * impact),
                                cornerRadius = CornerRadius(StarSoundFolio.ControlsCornerRadius.toPx()),
                            )
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                SearchTextField(
                    state = textState,
                    editing = editing,
                    confirmationCursorVisible = confirmationCursorVisible,
                    textStyle = queryStyle,
                    placeholder = if (collapsed < 0.5f) stringResource(
                        if (searchSource == SearchSource.LOCAL) R.string.search_library
                        else R.string.iride_search_online_hint,
                    ) else "",
                    placeholderStyle = TextStyle(
                        color = fieldSecondary, fontFamily = IBMPlexMonoFontFamily, fontSize = 16.sp,
                    ),
                    onSubmit = onSubmit,
                    modifier = Modifier.fillMaxWidth()
                        .padding(
                            start = with(density) { textStart.toDp() },
                            end = if (editing || textState.text.isNotEmpty()) 52.dp else 16.dp,
                        )
                        .focusRequester(focusRequester)
                        .focusProperties { canFocus = editing && keyboardRequestRevision == event.revision }
                        .then(if (result && !editing) Modifier.semantics { heading() } else Modifier),
                )
                if (!editing) {
                    Box(Modifier.matchParentSize().clickable(
                        interactionSource = interactions, indication = null, onClick = onOpen,
                    ))
                }
                if (textState.text.isNotEmpty()) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.align(Alignment.CenterEnd).size(48.dp),
                    ) {
                        Icon(painterResource(R.drawable.close), stringResource(R.string.iride_clear_search),
                            tint = fieldInk, modifier = Modifier.size(22.dp))
                    }
                }
            }
            Box(
                modifier = Modifier.offset {
                    IntOffset(iconLeft.roundToInt(), (safeFieldTop() + (fieldHeightPx - iconSizePx) * 0.5f).roundToInt())
                }.size(48.dp).then(fieldWelcome).graphicsLayer {
                    val pull = editorPull()
                    val remaining = 1f - editorReturn
                    val backOffset = if (pull == null) 0f else pull.direction * SearchBackTravel.toPx() * pull.progress * remaining
                    renderEffect = if (pull == null) null else backBlurEffects.at(searchBackBlur(pull.progress) * remaining)
                    translationY = (safeFieldTop() + (fieldHeightPx - iconSizePx) * 0.5f).let { it - it.roundToInt() }
                    alpha = iconAlpha
                    translationX = backOffset + (iconLeft + iconSizePx * 0.5f - fieldInset - fieldWidth * 0.5f) * (fieldScale - 1f)
                    scaleX = lerp(0.78f, 1f, iconAlpha) * fieldScale
                    scaleY = scaleX
                }.clickable(
                    enabled = iconAlpha > 0.8f,
                    interactionSource = interactions,
                    indication = null,
                    role = Role.Button,
                    onClick = onOpen,
                ).then(if (iconAlpha < 0.8f) Modifier.clearAndSetSemantics {} else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.search),
                    contentDescription = title,
                    tint = fieldSecondary.copy(alpha = fieldSecondary.alpha * lerp(0.95f, 0.72f, collapsed)),
                    modifier = Modifier.size(24.dp),
                )
            }
            if ((editing || closingEditor) && searchSource == SearchSource.ONLINE && lift > 0.65f) {
                val recallGapPx = with(density) { (if (lightweightMode) 0.dp else 12.dp).toPx() }
                val recallKeyboardBottom = if (imeTargetBottom > 0 || imeVisibleBottom > 0) {
                    maxOf(imeTargetBottom, imeVisibleBottom)
                } else 0
                val recallTop: Float
                val availableRecallHeight: Float
                if (lightweightMode) {
                    recallTop = fieldTop + fieldHeightPx + recallGapPx
                    val keyboardTop = fullHeight - recallKeyboardBottom
                    availableRecallHeight = (keyboardTop - recallTop - recallGapPx).coerceAtLeast(0f)
                } else {
                    availableRecallHeight = (fieldTop - headerStart - recallGapPx * 2f).coerceAtLeast(0f)
                    recallTop = fieldTop - recallGapPx - availableRecallHeight
                }
                Box(
                    Modifier.offset {
                        IntOffset(0, recallTop.roundToInt())
                    }.fillMaxWidth().height(with(density) { availableRecallHeight.toDp() })
                        .graphicsLayer {
                            val pull = editorPull()
                            val exit = (editorReturn / 0.35f).coerceIn(0f, 1f)
                            alpha = ((lift - 0.65f) / 0.35f).coerceIn(0f, 1f)
                            if (pull != null) {
                                val travel = lerp(pull.progress, SearchBackExitTravel, exit)
                                translationX = pull.direction * SearchBackTravel.toPx() * travel
                                renderEffect = backBlurEffects.at(searchBackBlur(pull.progress, exit))
                            }
                        },
                ) {
                    SearchRecallPanel(
                        navController = navController,
                        query = query.text,
                        resultQuery = suggestions.resultsQuery,
                        suggestions = suggestions.suggestions,
                        recommendedItems = suggestions.recommendedItems,
                        availableHeight = availableRecallHeight,
                        onComplete = onComplete,
                        onOpenArtist = onOpenArtist,
                        onOpenAlbum = onOpenAlbum,
                        onOpenItem = onOpenItem,
                        modifier = Modifier.align(
                            if (lightweightMode) Alignment.TopCenter else Alignment.BottomCenter,
                        ),
                    )
                }
            }
        }
        // The landing field scrolls through the pinned menu's position.
        if (submittedQuery.isBlank()) CompositionLocalProvider(LocalScreenFrostBackdrop provides fieldBackdrop) {
            IridePageTopBar(
                title = title,
                progress = menuSurfaceProgress,
                modifier = Modifier.tabHeaderEntrance(welcome).then(
                    if (searchSource == SearchSource.LOCAL && windowSize.width > windowHeight) {
                        Modifier.windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                    } else Modifier,
                ),
                reducedMotion = reducedMotion,
            )
        }
    }
}

/** Reopening during a return must keep fading the photo already visible, even after data clears. */
private class SearchSceneArtworkSnapshot(var artwork: IrideArtistArtwork?)

/** Changing foreground frames invalidates only the page's render layer and header spacer. */
@Composable
private fun SearchScenePage(
    artwork: IrideArtistArtwork?,
    pageOffset: Float,
    artworkBlur: Float,
    pagePull: RubberBandPull,
    landingPull: RubberBandPull,
    editing: Boolean,
    motion: Animatable<SearchSceneFrame, AnimationVector2D>,
    fromLift: Float,
    toLift: Float,
    fromResult: Float,
    toResult: Float,
    hasResults: Boolean,
    returningToRoot: Boolean,
    lightweightMode: Boolean,
    backPull: State<SearchBackPull?>?,
    backBlurEffects: ArtistPhotoBlurEffects,
    pageReveal: Animatable<Float, *>,
    headerHeight: State<Dp>,
    content: State<@Composable (header: @Composable () -> Unit) -> Unit>,
    backdrop: FrostBackdrop?,
    landingContent: State<@Composable (header: @Composable () -> Unit) -> Unit>,
    landingHeaderHeight: Dp,
    welcome: TabWelcome,
) {
    val density = LocalDensity.current
    val reveal = pageReveal.value.coerceIn(0f, 1f)
    val pageBlurEffects = remember(density) {
        ArtistPhotoBlurEffects(with(density) { 28.dp.toPx() })
    }
    val pageLift = lerp(fromLift, toLift, motion.value.progress.coerceIn(0f, 1f))
    val pageBlur = searchSceneBlurRadius(editing, pageLift)
    val header = remember(headerHeight) {
        @Composable { Spacer(Modifier.fillMaxWidth().height(headerHeight.value)) }
    }
    val landingHeader = remember(landingHeaderHeight) {
        @Composable { Spacer(Modifier.fillMaxWidth().height(landingHeaderHeight)) }
    }
    Box(
        Modifier.fillMaxSize().graphicsLayer {
            val lift = lerp(fromLift, toLift, motion.value.progress.coerceIn(0f, 1f))
            renderEffect = if (lightweightMode) null else pageBlurEffects.at(pageBlur / 28f)
            alpha = 1f - 0.28f * lift
            scaleX = if (lightweightMode) 1f else 1f - 0.025f * lift
            scaleY = scaleX
        }.then(if (editing) Modifier.clearAndSetSemantics {} else Modifier),
    ) {
        artwork?.let {
            Box(Modifier.fillMaxSize().graphicsLayer {
                alpha = lerp(fromResult, toResult, motion.value.progress.coerceIn(0f, 1f))
            }) { SearchArtistBackdrop(it, pageOffset, artworkBlur, pagePull) }
        }
        CompositionLocalProvider(
            LocalIridePageTitleVisible provides false,
            LocalIridePageFrostBackdrop provides backdrop,
            LocalIridePageOverscrollPull provides pagePull,
            LocalStarSoundFolioScrimColor provides (artwork?.tint ?: Color.Black),
        ) {
            if (hasResults) Box(Modifier.fillMaxSize().graphicsLayer {
                val exit = when {
                    !returningToRoot -> 0f
                    lightweightMode -> 1f
                    else -> motion.value.progress.coerceIn(0f, 1f)
                }
                val pull = backPull?.value
                // One transform for the whole page, independent of lazy row recycling and bounds.
                translationX = if (pull == null) 0f else pull.direction * SearchBackTravel.toPx() * pull.travelProgress
                val travel = pull?.travelProgress?.coerceAtMost(1f) ?: 0f
                alpha = reveal * if (pull == null) 1f - exit else {
                    StarSoundFolioContextMotionSpec.panelOpacity(1f - exit) * (1f - 0.14f * travel)
                }
                renderEffect = if (pull == null) null else backBlurEffects.at(searchBackBlur(pull.progress, exit))
                clip = true
            }) {
                CompositionLocalProvider(
                    LocalDetailMotion provides rememberDetailMotion(com.metrolist.music.ui.component.FolioEffect.Search),
                ) {
                    content.value(header)
                }
            }
            if (!hasResults || returningToRoot || reveal < 1f) {
                Box(Modifier.fillMaxSize().graphicsLayer {
                    alpha = when {
                        returningToRoot && !lightweightMode -> motion.value.progress.coerceIn(0f, 1f)
                        hasResults -> 1f - reveal
                        else -> 1f
                    }
                    translationY = if (returningToRoot && !lightweightMode) {
                        with(density) { 12.dp.toPx() } * (1f - alpha)
                    } else 0f
                }) {
                    CompositionLocalProvider(
                        LocalTabWelcome provides welcome,
                        LocalIridePageOverscrollPull provides landingPull,
                    ) {
                        landingContent.value(landingHeader)
                    }
                }
            }
        }
    }
}
