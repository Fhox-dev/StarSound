package com.metrolist.music.ui.component

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.DisposableEffect
import androidx.navigation.NavController
import androidx.navigation.NavBackStackEntry
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import java.util.UUID
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.theme.strokeCard
import com.metrolist.music.viewmodels.prefetchArtistPage
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.onGloballyPositioned
import com.metrolist.music.ui.utils.rememberReducedMotion
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import kotlinx.coroutines.flow.first
import com.metrolist.music.constants.ArtworkExpansionKey
import com.metrolist.music.utils.rememberPreference

internal data class ArtistPortraitSeed(
    val sourceKey: String,
    val artistId: String,
    val name: String,
    val artwork: IrideArtistArtwork,
    val thumbnailUrl: String?,
    val anchor: IrideExpansionAnchor,
    val borderColor: Color,
    val sourceEntryId: String?,
    val sourceControls: Map<String, Rect>,
)

internal class ArtistPortraitNavigation(
    private val navController: NavController,
    private val backdrop: IrideExpansionBackdrop,
) {
    var motionEnabled = true
    var seed: ArtistPortraitSeed? by mutableStateOf(null)
        private set
    private val flights = mutableMapOf<String, ArtistPortraitSeed>()
    private val controls = mutableMapOf<Any, Pair<String, Rect>>()
    fun updateControl(key: Any, kind: String, bounds: Rect) { controls[key] = kind to bounds }
    fun removeControl(key: Any) { controls.remove(key) }
    private var pending = false
    private var selectedAtMillis = 0L
    private fun hasPendingSelection(): Boolean = pending &&
        android.os.SystemClock.uptimeMillis() - selectedAtMillis < 1500L

    fun upgrade(artistId: String, artwork: IrideArtistArtwork) {
        val current = seed ?: return
        if (current.artistId == artistId && current.artwork != artwork) {
            seed = current.copy(artwork = artwork)
            flights.entries.filter { it.value.sourceKey == current.sourceKey }.forEach { it.setValue(seed!!) }
        }
    }

    fun select(
        sourceKey: String,
        artistId: String,
        name: String,
        artwork: IrideArtistArtwork,
        thumbnailUrl: String?,
        bounds: IrideArtworkBounds,
        borderColor: Color,
    ) {
        if (!motionEnabled) return
        backdrop.capture(navController.currentBackStackEntry?.id)
        seed = ArtistPortraitSeed(sourceKey, artistId, name, artwork, thumbnailUrl, IrideExpansionAnchor(sourceKey, bounds), borderColor, navController.currentBackStackEntry?.id,
            controls.values.associate { it.first to it.second })
        pending = true
        selectedAtMillis = android.os.SystemClock.uptimeMillis()
    }

    fun transition(from: NavBackStackEntry?, to: NavBackStackEntry?): Boolean {
        if (!motionEnabled) {
            pending = false
            return false
        }
        if (usesSimpleSearchSectionMotion(from, to)) {
            pending = false
            return false
        }
        if (from == null || to == null) return false
        val entering = hasPendingSelection() && to.destination.route?.startsWith("artist/{artistId}?") == true &&
            seed?.sourceEntryId == from.id && to.arguments?.getString("artistId") == seed?.artistId
        val exiting = flights[from.id]?.sourceEntryId == to.id
        pending = false
        if (entering) {
            flights[to.id] = seed!!
            return true
        }
        if (exiting) {
            seed = flights[from.id]
            backdrop.show(to.id)
            return true
        }
        return false
    }

    fun settle(entry: NavBackStackEntry?): Boolean {
        val current = entry?.let { flights[it.id] } ?: return false
        seed = current
        return true
    }

    fun retain(entryIds: Set<String>) {
        flights.keys.retainAll(entryIds)
        if (flights.values.none { it.sourceKey == seed?.sourceKey }) seed = null
    }

    fun isPair(from: NavBackStackEntry, to: NavBackStackEntry): Boolean = motionEnabled &&
        !usesSimpleSearchSectionMotion(from, to) && (
        (hasPendingSelection() && to.destination.route?.startsWith("artist/{artistId}?") == true &&
            seed?.sourceEntryId == from.id && to.arguments?.getString("artistId") == seed?.artistId) ||
            flights[from.id]?.sourceEntryId == to.id ||
            flights[to.id]?.sourceEntryId == from.id
        )
}

internal val LocalArtistPortraitTransitionActive = staticCompositionLocalOf { false }

internal val LocalArtistPortraitNavigation =
    staticCompositionLocalOf<ArtistPortraitNavigation?> { null }

@Composable
internal fun IrideArtistNavigationTransitions(
    navController: NavController,
    onTransitionLockChanged: (touchLocked: Boolean, backLocked: Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    val graphicsContext = LocalGraphicsContext.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()
    val artworkExpansion by rememberPreference(ArtworkExpansionKey, defaultValue = false)
    val simplified by rememberSimplifiedFolioEffect(FolioEffect.DetailOpening)
    val reducedMotion = rememberReducedMotion()
    val lightweightMode = !artworkExpansion || simplified || reducedMotion
    val backdrop = remember(navController, graphicsContext, density, layoutDirection, lightweightMode) {
        IrideExpansionBackdrop(graphicsContext, scope, density, layoutDirection, lightweightMode)
    }
    val portraits = remember(navController, backdrop) { ArtistPortraitNavigation(navController, backdrop) }
    val collections = remember(navController, backdrop, graphicsContext, density, layoutDirection) {
        CollectionExpansionNavigation(navController, backdrop, graphicsContext, density, layoutDirection)
    }
    val backdropBlurs = rememberExpansionBackdropBlurs(enabled = !backdrop.lightweightMode)
    DisposableEffect(backdrop) { onDispose { backdrop.dispose() } }
    DisposableEffect(collections) { onDispose { collections.dispose() } }

    var active by remember(backdrop) { mutableStateOf(false) }
    var collectionActive by remember(backdrop) { mutableStateOf(false) }
    var flight by remember(backdrop) { mutableStateOf(0) }
    var outgoingEntryId by remember(backdrop) { mutableStateOf<String?>(null) }
    val fallbackWidth = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val fallbackSize = with(LocalDensity.current) { 40.dp.toPx() }
    val fallbackTop = with(LocalDensity.current) { 24.dp.toPx() }
    collections.fallbackBounds = Rect(fallbackWidth / 2f - fallbackSize / 2f, fallbackTop,
        fallbackWidth / 2f + fallbackSize / 2f, fallbackTop + fallbackSize)
    collections.motionEnabled = !lightweightMode
    portraits.motionEnabled = !lightweightMode
    LaunchedEffect(flight) {
        if (flight > 0) {
            val runningFlight = flight
            val outgoing = outgoingEntryId
            try {
                // NavHost starts its animation after composition; keep the final artwork until
                // its outgoing entry actually finishes, including the first layout frame.
                if (backdrop.inFlight) withFrameNanos { }
                navController.visibleEntries.first { entries -> entries.none { it.id == outgoing } }
                // A back gesture can outlast the opening flight. Its preview owns the source until release.
                backdrop.endFlight(keepGesturePreview = !backdrop.returning)
                active = portraits.settle(navController.currentBackStackEntry)
                collectionActive = collections.settle(navController.currentBackStackEntry)
                // The visible page's parent snapshot is used by its next predictive gesture.
                backdrop.show(if (collectionActive) collections.source?.entryId else if (active) portraits.seed?.sourceEntryId else null)
                val retainedEntries = navController.currentBackStack.value.map { it.id }.toSet()
                backdrop.retain(retainedEntries)
                portraits.retain(retainedEntries)
                // Retire GPU resources after the final visible artwork has left the display list.
                repeat(2) { withFrameNanos { } }
                collections.releaseRetired()
                backdrop.releaseRetiredScenes()
            } finally {
                if (flight == runningFlight) onTransitionLockChanged(false, false)
            }
        }
    }
    DisposableEffect(navController, portraits, collections, reducedMotion) {
        if (lightweightMode) return@DisposableEffect onDispose { }
        var previous = navController.currentBackStackEntry
        val listener = NavController.OnDestinationChangedListener { controller, _, _ ->
            val next = controller.currentBackStackEntry
            if (next?.id != previous?.id) {
                outgoingEntryId = previous?.id
                active = portraits.transition(previous, next)
                collectionActive = collections.transition(previous, next)
                val returning = !reducedMotion && ((active && next?.id == portraits.seed?.sourceEntryId) ||
                    (collectionActive && next?.id == collections.source?.entryId))
                backdrop.returnAnchor = when {
                    returning && collectionActive -> collections.source?.anchor
                    returning && active -> portraits.seed?.anchor
                    else -> null
                }
                // The restored tile requests its offscreen draw once it has valid bounds.
                backdrop.returnTileCapturePending = false
                if ((active || collectionActive) && !reducedMotion) {
                    backdrop.beginFlight(if (returning) previous?.id else next?.id, returning)
                    onTransitionLockChanged(true, active && returning)
                } else {
                    backdrop.endFlight()
                    onTransitionLockChanged(false, false)
                }
                flight++
                previous = next
            }
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose {
            navController.removeOnDestinationChangedListener(listener)
            onTransitionLockChanged(false, false)
        }
    }
    Box {
        // Isolate the retained scene from NavHost. Only the layer's effect changes on
        // animation frames; its full-resolution display list is reused by the renderer.
        Box(Modifier.matchParentSize().graphicsLayer {
            renderEffect = if (backdrop.useRetainedScene && !backdrop.hasFrozenScene) {
                backdropBlurs[(backdrop.blurProgress.coerceIn(0f, 1f) * backdropBlurs.lastIndex).toInt()]
            } else null
        }.drawWithContent {
            if (backdrop.useRetainedScene && !backdrop.drawFrozenScene(this)) {
                backdrop.layer?.takeUnless { it.isReleased }?.let { drawLayer(it) }
            }
        })
        SharedTransitionLayout {
            CompositionLocalProvider(
                LocalSharedTransitionScope provides this,
                LocalArtistPortraitNavigation provides portraits.takeUnless { lightweightMode },
                LocalArtistPortraitTransitionActive provides active,
                LocalCollectionExpansionNavigation provides collections.takeUnless { lightweightMode },
                LocalCollectionExpansionActive provides collectionActive,
                LocalIrideExpansionBackdrop provides backdrop.takeUnless { lightweightMode },
            ) { content() }
        }
    }
}

internal data class ArtistControlMotion(val source: Rect, val progress: State<Float>, val sourceControls: Map<String, Rect> = emptyMap())

internal val LocalArtistControlMotion = compositionLocalOf<ArtistControlMotion?> { null }

/** Each control follows the tapped portrait independently, with a small depth offset. */
@Composable
internal fun Modifier.artistControlMotion(kind: String): Modifier {
    val motion = LocalArtistControlMotion.current ?: return this
    val maxTravel = with(LocalDensity.current) { 10.dp.toPx() }
    val closing = LocalIrideExpansionBackdrop.current?.returning == true
    var center by remember { mutableStateOf<Offset?>(null) }
    return onGloballyPositioned { coordinates ->
        // Position callbacks include layer translation; remove it to retain the resting center.
        val current = coordinates.boundsInWindow().center
        val previous = center
        if (previous == null || motion.progress.value >= 0.999f) center = current
    }.graphicsLayer {
        val target = center ?: motion.source.center
        val progress = motion.progress.value
        val matching = motion.sourceControls[kind]?.let {
            kotlin.math.abs(it.center.x - target.x) < maxTravel && kotlin.math.abs(it.center.y - target.y) < maxTravel
        } == true
        val factor = if (matching) 0f else (1f - progress).coerceIn(0f, 1f) * 0.10f
        translationX = ((motion.source.center.x - target.x) * factor).coerceIn(-maxTravel, maxTravel)
        translationY = ((motion.source.center.y - target.y) * factor).coerceIn(-maxTravel, maxTravel)
        alpha = if (closing) 1f else IrideExpansionMotion.controlsAlpha(progress)
    }
}

internal class ArtistPortraitTileState(
    val key: String,
    var bounds: IrideArtworkBounds = IrideArtworkBounds(Rect.Zero),
)

@Composable
internal fun rememberArtistPortraitTile(
    artistId: String,
    name: String,
    url: String?,
    channelId: String?,
    externalEnabled: Boolean,
): Pair<Modifier, Modifier> {
    val navigation = LocalArtistPortraitNavigation.current ?: return Modifier to Modifier
    val reducedMotion = rememberReducedMotion()
    val entryId = LocalCollectionSourceEntry.current
    val key = rememberSaveable(artistId, entryId) { UUID.randomUUID().toString() }
    val tile = remember(key) { ArtistPortraitTileState(key) }
    val borderColor = MaterialTheme.colorScheme.strokeCard
    val hiddenPortrait = rememberGraphicsLayer()
    val artwork by rememberIrideArtistArtwork(artistId, url, name, channelId, externalEnabled, highResolution = false)
    val currentArtwork by rememberUpdatedState(artwork)
    val artworkLoader = rememberArtistArtworkLoader()
    val artworkRequest = remember(artistId, name, url, channelId, externalEnabled) {
        ArtistArtworkRequest(artistId, name, url, channelId, externalEnabled)
    }
    val scope = LocalAnimatedVisibilityScope.current
    val transition = scope?.transition
    val backdrop = LocalIrideExpansionBackdrop.current
    val inFlight = !reducedMotion && LocalArtistPortraitTransitionActive.current &&
        navigation.seed?.sourceKey == tile.key && transition != null
    if (inFlight) {
        transition.animateFloat(
            transitionSpec = { IrideExpansionMotion.flightSpec(opening = targetState != EnterExitState.Visible) },
            label = "artistTileVisibility",
        ) { if (it == EnterExitState.Visible) 1f else 0f }
    }
    val tap = Modifier.pointerInput(tile, artworkRequest, reducedMotion) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val detailPreload = artworkLoader.prefetchHighResolution(artworkRequest)
            if (externalEnabled && artistId.startsWith("UC")) prefetchArtistPage(artistId)
            val up = waitForUpOrCancellation(PointerEventPass.Initial)
            if (up != null && up.uptimeMillis - down.uptimeMillis < android.view.ViewConfiguration.getLongPressTimeout() &&
                !reducedMotion && currentArtwork != null && !tile.bounds.bounds.isEmpty) {
                navigation.select(tile.key, artistId, name, currentArtwork!!, url, tile.bounds, borderColor)
            } else detailPreload?.cancel()
        }
    }
    val portrait = Modifier.onGloballyPositioned {
        tile.bounds = IrideArtworkBounds(it.irideUnclippedBoundsInWindow(), it.boundsInWindow())
        backdrop?.reattachAnchor(tile.key, tile.bounds)
    }
        .drawWithContent {
            if (inFlight && backdrop?.artworkInFlight == true) {
                hiddenPortrait.record { this@drawWithContent.drawContent() }
            } else drawContent()
        }
    return tap to portrait
}
