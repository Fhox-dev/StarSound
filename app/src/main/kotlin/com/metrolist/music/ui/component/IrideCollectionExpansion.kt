package com.metrolist.music.ui.component

import com.metrolist.music.discovery.WelcomeGenre

import com.metrolist.music.ui.screens.libraryTileRoute
import com.metrolist.music.navigation.AppRoutes
import android.os.SystemClock
import android.view.ViewConfiguration
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.metrolist.music.constants.GridThumbnailHeight
import com.metrolist.music.constants.IrideBaseBorderWidth
import com.metrolist.music.db.entities.PlaylistEntity
import com.metrolist.music.ui.utils.rememberReducedMotion
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import com.metrolist.music.repository.ChartPlaylistIdentity
import com.metrolist.music.ui.theme.CollectionArtworkShape
import com.metrolist.music.ui.theme.strokeCard
import com.metrolist.music.ui.utils.drawIrideArtworkBorder
import com.metrolist.music.ui.utils.resize

internal enum class CollectionExpansionKind { Album, Playlist }

private fun NavBackStackEntry.routePattern(): String? = destination.route?.substringBefore('?')

private fun NavBackStackEntry.collectionKind(): CollectionExpansionKind? = when (routePattern()) {
    "album/{albumId}" -> CollectionExpansionKind.Album
    "artist_mix/{playlistId}", "local_playlist/{playlistId}", "online_playlist/{playlistId}", "auto_playlist/{playlist}",
    "top_playlist/{top}", "cache_playlist/{playlist}", "daily_chart/{market}",
    "new_releases_chart/{market}" -> CollectionExpansionKind.Playlist
    else -> null
}

internal fun NavBackStackEntry.isIrideArtworkDetailPage(): Boolean =
    collectionKind() != null || routePattern() == "artist/{artistId}"

internal fun NavBackStackEntry.isIrideLibrarySectionPage(): Boolean = when (routePattern()) {
    "library_playlists", "library_songs", "library_songs_local", "library_albums", "library_artists",
    "library_playlists_offline", "library_songs_offline", "library_albums_offline", "library_artists_offline" -> true
    else -> false
}

internal class CollectionExpansionSource(
    val kind: CollectionExpansionKind,
    val id: String,
    val entryId: String?,
    val alternateId: String? = null,
    val key: String = UUID.randomUUID().toString(),
    var bounds: Rect = Rect.Zero,
    var layer: GraphicsLayer? = null,
    val artworkUrl: String? = null,
    val title: String = "",
    val borderColor: Color? = null,
    var visibleBounds: Rect = bounds,
) {
    val anchor = IrideExpansionAnchor(key, IrideArtworkBounds(bounds, visibleBounds))
    var coverCoordinates: LayoutCoordinates? = null
    var panelCoordinates: LayoutCoordinates? = null
    var pageArtworkMostlyVisible = false
    var returnWithDissolve by mutableStateOf(false)
    // A synthetic opening point or a stale tile is never a landing destination.
    val heldFraction = mutableStateOf<Float?>(null)
    var returnArtwork by mutableStateOf<ImageBitmap?>(null)
    var captureRequested by mutableStateOf(false)
    var artwork by mutableStateOf<GraphicsLayer?>(null)
    var albumPreload: coil3.request.Disposable? = null
    var coverLayer: GraphicsLayer? = null
    var coverRevision by mutableIntStateOf(0)
    var coverArtworkKey: Any? = null
    var returnArtworkRevision = 0
    var returnTileRecorded = false
    var palette: ArtworkHeaderPalette? = null
    var coverBounds = Rect.Zero
    var badgePainter by mutableStateOf<PlaylistBadges?>(null)

    fun matchesTile(tile: CollectionExpansionSource): Boolean =
        key == tile.key && entryId == tile.entryId && kind == tile.kind && id == tile.id

    fun beginReturn(interruptedAt: Float?) {
        returnTileRecorded = false
        // A genuine opening can reverse along the path still on screen. Otherwise
        // hold the released geometry until the original tile is measured again.
        heldFraction.value = when {
            kind != CollectionExpansionKind.Album -> null
            id.isBlank() -> interruptedAt ?: 1f
            interruptedAt == null -> 1f
            else -> null
        }
    }

    fun restoreTile(tile: CollectionExpansionSource, progress: Float): Boolean {
        if (!matchesTile(tile) || id.isBlank() || !tile.bounds.isFinite || !tile.visibleBounds.isFinite ||
            tile.bounds.intersect(tile.visibleBounds).isEmpty
        ) return false
        // Never switch from an in-place fade to a moving panel partway through.
        if (heldFraction.value != null && progress < 1f) return false
        heldFraction.value = null
        return true
    }
}

internal class CollectionExpansionNavigation(
    private val navController: NavController,
    private val backdrop: IrideExpansionBackdrop,
    private val graphicsContext: GraphicsContext,
    private val density: Density,
    private val layoutDirection: LayoutDirection,
) {
    var source by mutableStateOf<CollectionExpansionSource?>(null)
        private set
    private val flights = linkedMapOf<String, CollectionExpansionSource>()
    private val retiredEntries = mutableSetOf<String>()
    private val retiredSources = mutableListOf<CollectionExpansionSource>()
    private var pendingAt = 0L
    private var pending = false
    private var pendingSource: CollectionExpansionSource? = null
    private val visited = mutableSetOf<String>().apply { navController.currentBackStackEntry?.id?.let(::add) }
    var fallbackBounds: Rect = Rect.Zero
    var motionEnabled = true

    private fun fallbackMatch(from: NavBackStackEntry, to: NavBackStackEntry): Boolean = motionEnabled && fallbackBounds.width > 0f &&
        to.id !in visited && to.collectionKind() != null &&
        !(from.routePattern() == AppRoutes.Library && to.libraryTileRoute() != null) &&
        !(to.routePattern() == "auto_playlist/{playlist}" && to.arguments?.getString("playlist") == "all_tracks")

    fun select(tile: CollectionExpansionSource, preload: coil3.request.Disposable?) {
        if (!motionEnabled || tile.bounds.width <= 0f || tile.bounds.height <= 0f) return
        pendingSource?.takeIf { it !in flights.values }?.let(::release)
        // Each opening owns its layers and geometry; a reused lazy tile is never a flight.
        pendingSource = CollectionExpansionSource(
            tile.kind, tile.id, tile.entryId, tile.alternateId, tile.key, tile.bounds, tile.layer,
            tile.artworkUrl, tile.title, tile.borderColor, tile.visibleBounds,
        ).also { flight ->
            if (tile.kind == CollectionExpansionKind.Album) flight.albumPreload = preload
            flight.badgePainter = tile.badgePainter
            flight.palette = ArtworkHeaderPalettes.cached(tile.artworkUrl)
            tile.layer?.takeIf { !it.isReleased && it.size.width > 0f && it.size.height > 0f }?.let { original ->
                flight.artwork = graphicsContext.createGraphicsLayer().apply {
                    record(density, layoutDirection, original.size) { drawLayer(original) }
                }
            }
        }
        tile.captureRequested = true
        pending = true
        pendingAt = SystemClock.uptimeMillis()
    }

    private fun matches(entry: NavBackStackEntry, tile: CollectionExpansionSource): Boolean = when (tile.kind) {
        CollectionExpansionKind.Album -> entry.routePattern() == "album/{albumId}" && entry.arguments?.getString("albumId") == tile.id
        CollectionExpansionKind.Playlist -> when (entry.routePattern()) {
            "artist_mix/{playlistId}", "local_playlist/{playlistId}", "online_playlist/{playlistId}" -> entry.arguments?.getString("playlistId")?.let {
                it.removePrefix("VL") == tile.id.removePrefix("VL") || tile.alternateId?.removePrefix("VL") == it.removePrefix("VL")
            } == true
            "auto_playlist/{playlist}", "cache_playlist/{playlist}" -> entry.arguments?.getString("playlist") == when (tile.id) {
                PlaylistEntity.LIKED_PLAYLIST_ID -> "liked"
                PlaylistEntity.STARRED_PLAYLIST_ID -> "starred"
                PlaylistEntity.DOWNLOADED_PLAYLIST_ID -> "downloaded"
                else -> tile.id
            }
            "top_playlist/{top}" -> entry.arguments?.getString("top") == tile.id
            "daily_chart/{market}", "new_releases_chart/{market}" -> entry.arguments?.getString("market") == tile.id
            else -> false
        }
    }

    private fun pendingMatch(from: NavBackStackEntry, to: NavBackStackEntry): Boolean {
        val tile = pendingSource ?: return false
        return pending && SystemClock.uptimeMillis() - pendingAt < 1500L && tile.entryId == from.id && matches(to, tile)
    }

    fun isPair(from: NavBackStackEntry, to: NavBackStackEntry): Boolean = motionEnabled &&
        !usesSimpleSearchSectionMotion(from, to) &&
        (pendingMatch(from, to) || flights[from.id]?.entryId == to.id || flights[to.id]?.entryId == from.id || fallbackMatch(from, to))

    fun transition(from: NavBackStackEntry?, to: NavBackStackEntry?): Boolean {
        if (from == null || to == null) return false
        if (usesSimpleSearchSectionMotion(from, to)) {
            pendingSource?.let(::release)
            pendingSource = null
            pending = false
            return false
        }
        val entering = motionEnabled && pendingMatch(from, to)
        val returning = motionEnabled && flights[from.id]?.entryId == to.id
        val fallback = !entering && !returning && fallbackMatch(from, to)
        pending = false
        if (entering) {
            source = pendingSource
            flights[to.id] = source!!
            backdrop.capture(from.id)
        } else {
            pendingSource?.let(::release)
        }
        pendingSource = null
        if (returning) {
            source = flights[from.id]?.also {
                it.returnWithDissolve = !isPageArtworkMostlyVisible(it)
                val reversing = backdrop.inFlight && !backdrop.returning && source === it
                it.beginReturn(if (reversing) backdrop.flightProgress else null)
            }
            retiredEntries.add(from.id)
            backdrop.show(to.id)
        }
        if (fallback) {
            source = CollectionExpansionSource(to.collectionKind()!!, "", from.id, bounds = fallbackBounds)
            flights[to.id] = source!!
            backdrop.capture(from.id)
        }
        visited.add(from.id)
        visited.add(to.id)
        while (flights.size > 8) {
            val removed = flights.remove(flights.keys.first())
            if (removed != null && removed !in flights.values) release(removed)
        }
        return entering || returning || fallback
    }

    private fun isPageArtworkMostlyVisible(source: CollectionExpansionSource): Boolean {
        val cover = source.coverCoordinates?.takeIf { it.isAttached } ?: return false
        val panel = source.panelCoordinates?.takeIf { it.isAttached } ?: return source.pageArtworkMostlyVisible
        val bounds = panel.localBoundingBoxOf(cover, clipBounds = false)
        val clipped = panel.localBoundingBoxOf(cover, clipBounds = true)
            .intersect(Rect(Offset.Zero, panel.size.toSize()))
        return IrideExpansionMotion.isArtworkMostlyVisible(bounds, clipped)
    }

    fun destination(entry: NavBackStackEntry): CollectionExpansionSource? = flights[entry.id]
    fun record(tile: CollectionExpansionSource, layer: GraphicsLayer) {
        val flight = (pendingSource ?: source)?.takeIf { it.key == tile.key && it.artwork == null } ?: return
        flight.artwork = graphicsContext.createGraphicsLayer().apply {
            record(density, layoutDirection, layer.size) { drawLayer(layer) }
        }
    }

    fun recordReturnTile(layer: GraphicsLayer, flight: CollectionExpansionSource) {
        val artwork = flight.artwork?.takeUnless { it.isReleased } ?: graphicsContext.createGraphicsLayer()
        artwork.record(density, layoutDirection, layer.size) { drawLayer(layer) }
        flight.artwork = artwork
        flight.returnTileRecorded = true
    }
    fun coverLayer(source: CollectionExpansionSource): GraphicsLayer = source.coverLayer
        ?: graphicsContext.createGraphicsLayer().also { source.coverLayer = it }

    private fun release(source: CollectionExpansionSource) {
        source.artwork?.let(graphicsContext::releaseGraphicsLayer)
        source.coverLayer?.let(graphicsContext::releaseGraphicsLayer)
        source.artwork = null
        source.coverLayer = null
        source.albumPreload?.dispose()
        source.albumPreload = null
        source.returnArtwork = null
    }

    fun dispose() {
        (flights.values + retiredSources + listOfNotNull(pendingSource)).distinct().forEach(::release)
        flights.clear()
        retiredSources.clear()
    }
    fun popBackStack(): Boolean = navController.popBackStack()

    fun settle(entry: NavBackStackEntry?): Boolean {
        source = entry?.let { flights[it.id] }
        retiredEntries.toList().forEach { id ->
            if (id != entry?.id) {
                flights.remove(id)?.let(retiredSources::add)
                retiredEntries.remove(id)
            }
        }
        return source != null
    }

    fun releaseRetired() {
        retiredSources.forEach(::release)
        retiredSources.clear()
    }

}

internal val LocalCollectionExpansionNavigation = staticCompositionLocalOf<CollectionExpansionNavigation?> { null }
internal val LocalCollectionExpansionActive = staticCompositionLocalOf { false }
internal val LocalCollectionExpansionProgress = staticCompositionLocalOf<State<Float>?> { null }
internal val LocalCollectionExpansionSource = staticCompositionLocalOf<CollectionExpansionSource?> { null }
internal val LocalCollectionSourceEntry = staticCompositionLocalOf<String?> { null }

/** Waits for the opening flight before starting work unrelated to its rendering. */
internal suspend fun State<Float>?.awaitSettled() {
    val progress = this ?: return
    snapshotFlow { progress.value >= 1f }.first { it }
}

private class CollectionExpansionTarget(val layer: GraphicsLayer, val source: CollectionExpansionSource) {
    var panelCoordinates: LayoutCoordinates? = null
    var opening: CollectionArtworkPath? = null
    var closingBounds: Rect? = null
    var offsetX: () -> Float = { 0f }
    var showArtworkInPanelWhileClosing = false
    var artworkLoading by mutableStateOf(false)
    var bounds by mutableStateOf(source.coverBounds)
    var recorded by mutableStateOf(layer.size.width > 0 && layer.size.height > 0)
    val recordedReadyArtwork: Boolean get() = source.coverRevision > 0
    var stroke by mutableStateOf<Color?>(null)
    var badgePainter by mutableStateOf<PlaylistBadges?>(source.badgePainter)
    val fallback: GraphicsLayer? get() = source.artwork
    val retainedArtwork: ImageBitmap?
        get() = source.returnArtwork?.takeIf { artworkLoading && source.returnArtworkRevision == source.coverRevision }
    val artwork: GraphicsLayer?
        get() = layer.takeIf { recordedReadyArtwork && !it.isReleased }
            ?: fallback?.takeUnless { it.isReleased }
            ?: layer.takeIf { recorded && !it.isReleased }
}

private val LocalCollectionExpansionTarget = staticCompositionLocalOf<CollectionExpansionTarget?> { null }

/** Press prefetch and page rendering share the decoded size and cache entry. */
@Composable
internal fun rememberCollectionArtworkRequest(url: String?, size: Dp = 240.dp): ImageRequest {
    val context = LocalContext.current
    val pixels = with(LocalDensity.current) { size.roundToPx().coerceAtLeast(1) }
    return remember(context, url, pixels) {
        ImageRequest.Builder(context).data(url?.resize(pixels, pixels)).size(pixels, pixels)
            .precision(Precision.EXACT).crossfade(false).build()
    }
}

/** A stable key selects one occurrence even when several shelves contain the same collection. */
@Composable
internal fun rememberCollectionExpansionTile(
    kind: CollectionExpansionKind,
    id: String,
    alternateId: String? = null,
    artworkUrl: String? = null,
    title: String = "",
    showPlaylistBadge: Boolean = true,
    chartCode: String? = ChartPlaylistIdentity.market(id)?.code,
    branded: Boolean = false,
): Pair<Modifier, Modifier> {
    val playlist = kind == CollectionExpansionKind.Playlist
    val badgePainter = if (playlist && showPlaylistBadge) rememberPlaylistBadges(chartCode, branded || WelcomeGenre.fromId(id) != null) else null
    val navigation = LocalCollectionExpansionNavigation.current
        ?: return Modifier to if (badgePainter != null) Modifier.playlistArtworkBadge(badgePainter) else Modifier
    val reducedMotion = rememberReducedMotion()
    val borderColor = MaterialTheme.colorScheme.strokeCard
    val entryId = LocalCollectionSourceEntry.current
    val key = rememberSaveable(kind, id, entryId) { UUID.randomUUID().toString() }
    val tile = remember(key, alternateId, artworkUrl, title, borderColor) {
        CollectionExpansionSource(
            kind, id, entryId, alternateId, key,
            artworkUrl = artworkUrl,
            title = title,
            borderColor = borderColor,
        )
    }
    SideEffect { tile.badgePainter = badgePainter }
    val layer = rememberGraphicsLayer()
    val context = LocalContext.current
    val artworkRequest = rememberCollectionArtworkRequest(artworkUrl, albumCoverSize())
    val backdrop = LocalIrideExpansionBackdrop.current
    val flight = navigation.source?.takeIf { it.matchesTile(tile) && LocalCollectionExpansionActive.current && !reducedMotion }
    val visibility = LocalAnimatedVisibilityScope.current
    // Keep the outgoing source alive long enough to hide exactly the selected tile in
    // its retained scene, even though NavHost uses ExitTransition.None for this pair.
    if (flight != null && visibility != null) {
        visibility.transition.animateFloat(
            transitionSpec = { IrideExpansionMotion.flightSpec(opening = targetState != EnterExitState.Visible) },
            label = "collectionTileVisibility",
        ) { if (it == EnterExitState.Visible) 1f else 0f }
    }
    val tap = Modifier.pointerInput(tile, reducedMotion, artworkRequest) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val preload = if (artworkUrl != null) context.imageLoader.enqueue(artworkRequest) else null
            tile.captureRequested = !reducedMotion
            val up = waitForUpOrCancellation(PointerEventPass.Initial)
            if (up != null && !reducedMotion && up.uptimeMillis - down.uptimeMillis < ViewConfiguration.getLongPressTimeout()) {
                navigation.select(tile, preload)
            } else {
                tile.captureRequested = false
                preload?.dispose()
            }
        }
    }
    val cover = Modifier.onGloballyPositioned {
        tile.bounds = it.irideUnclippedBoundsInWindow()
        tile.layer = layer
        tile.visibleBounds = it.boundsInWindow()
        if (backdrop?.returning == true && flight != null && backdrop.returnAnchor === flight.anchor &&
            flight.restoreTile(tile, backdrop.flightProgress)
        ) {
            backdrop.reattachAnchor(key, IrideArtworkBounds(tile.bounds, tile.visibleBounds))
            if (!flight.returnTileRecorded) backdrop.returnTileCapturePending = true
        }
    }.drawWithContent {
        val hidden = flight != null && backdrop?.artworkInFlight == true
        val refresh = flight?.takeIf { backdrop?.returning == true && !it.returnTileRecorded }
        if (tile.captureRequested || refresh != null) {
            layer.record { this@drawWithContent.drawContent() }
            if (refresh != null) navigation.recordReturnTile(layer, refresh)
            else navigation.record(tile, layer)
            tile.captureRequested = false
            if (!hidden) drawLayer(layer)
        } else if (hidden) {
            // Keep the hidden painter advancing; otherwise its fade starts after landing.
            layer.record { this@drawWithContent.drawContent() }
        } else {
            drawContent()
        }
        if (!hidden && playlist) drawPlaylistArtworkBadgeForCover(Rect(Offset.Zero, size), badgePainter)
    }
    return tap to cover
}

@Composable
internal fun Modifier.playlistExpansionTarget(
    ready: Boolean = true,
    artworkKey: Any? = null,
    showBadge: Boolean = true,
    chartCode: String? = null,
    branded: Boolean = false,
): Modifier =
    collectionExpansionTarget(
        ready,
        playlist = true,
        badgePainter = if (showBadge) rememberPlaylistBadges(chartCode, branded) else null,
        artworkKey = artworkKey,
    )

@Composable
internal fun Modifier.collectionExpansionTarget(ready: Boolean = true, artworkKey: Any? = null, offsetX: () -> Float = { 0f }): Modifier =
    collectionExpansionTarget(ready, playlist = false, badgePainter = null, offsetX = offsetX, artworkKey = artworkKey)

@Composable
private fun Modifier.collectionExpansionTarget(
    ready: Boolean,
    playlist: Boolean,
    badgePainter: PlaylistBadges? = null,
    offsetX: () -> Float = { 0f },
    artworkKey: Any? = null,
): Modifier {
    val target = LocalCollectionExpansionTarget.current
    val progress = LocalCollectionExpansionProgress.current
    val motion = LocalIrideExpansionContentMotion.current
    val stroke = MaterialTheme.colorScheme.strokeCard
    if (target == null || progress == null || motion == null) return graphicsLayer {
        translationX = offsetX()
    }.drawWithContent {
        drawContent()
        drawCollectionArtworkBorder(size, stroke)
        if (playlist) drawPlaylistArtworkBadgeForCover(Rect(Offset.Zero, size), badgePainter, brandAlpha = 0f)
    }
    target.stroke = stroke
    target.badgePainter = badgePainter
    var placement by remember(target) { mutableStateOf<LayoutCoordinates?>(null) }
    SideEffect {
        target.artworkLoading = !ready
        if (placement != null && target.source.coverCoordinates === placement) target.offsetX = offsetX
    }
    DisposableEffect(target) {
        onDispose {
            if (target.source.coverCoordinates === placement) {
                target.source.coverCoordinates = null
                target.source.pageArtworkMostlyVisible = false
            }
        }
    }
    return onGloballyPositioned { coordinates ->
        val panel = target.panelCoordinates
        if (panel != null && panel.isAttached && coordinates.isAttached) {
            // Measure in the panel's resting coordinate system, independent of its scale.
            val bounds = panel.localBoundingBoxOf(coordinates, clipBounds = false)
            placement = coordinates
            target.offsetX = offsetX
            target.source.coverCoordinates = coordinates
            target.bounds = bounds
            target.source.coverBounds = bounds
            val clipped = panel.localBoundingBoxOf(coordinates, clipBounds = true)
                .intersect(Rect(Offset.Zero, panel.size.toSize()))
            target.source.pageArtworkMostlyVisible = IrideExpansionMotion.isArtworkMostlyVisible(bounds, clipped)
        }
    }.layout { measurable, constraints ->
        val inner = measurable.measure(constraints)
        layout(inner.width, inner.height) {
            inner.placeWithLayer(0, 0) { translationX = offsetX() }
        }
    }.drawWithContent {
        // Keep the last complete cover while a painter or mosaic is loading its replacement.
        if (ready || !target.recordedReadyArtwork) {
            target.layer.record { this@drawWithContent.drawContent() }
            target.recorded = true
            if (ready && (!target.recordedReadyArtwork || target.source.coverArtworkKey != artworkKey)) {
                target.source.coverArtworkKey = artworkKey
                target.source.coverRevision++
            }
        }
        if (motion.fraction >= 1f || target.showArtworkInPanelWhileClosing) {
            val bounds = Rect(Offset.Zero, size)
            val snapshot = target.retainedArtwork
            val artwork = target.artwork
            when {
                snapshot != null -> {
                    drawCollectionArtworkImage(snapshot, bounds)
                    drawCollectionArtworkBorder(size, stroke)
                }
                artwork === target.layer -> {
                    drawLayer(target.layer)
                    drawCollectionArtworkBorder(size, stroke)
                }
                artwork != null -> drawCollectionCover(artwork, bounds)
            }
            if (playlist) {
                drawPlaylistArtworkBadgeForCover(
                    bounds,
                    badgePainter,
                    visualScale = 1f - motion.gesture.shrink,
                    brandAlpha = motion.playlistBrandAlpha,
                )
            }
        }
    }
}

@Composable
internal fun CollectionExpansionPage(entry: NavBackStackEntry, content: @Composable () -> Unit) {
    val navigation = LocalCollectionExpansionNavigation.current
    val visibility = LocalAnimatedVisibilityScope.current
    val source = navigation?.destination(entry)
    if (source == null || visibility == null || rememberReducedMotion()) {
        if (entry.routePattern()?.startsWith("artist/{artistId}") == true) {
            // ArtistScreen records inside its own moving panel, just like collection pages.
            content()
        } else {
            Box(Modifier.fillMaxSize().then(irideExpansionBackdropModifier(entry.id))) { content() }
        }
        return
    }
    val pageActive = source === navigation.source && LocalCollectionExpansionActive.current
    val playlist = source.kind == CollectionExpansionKind.Playlist
    val stroke = MaterialTheme.colorScheme.strokeCard
    val backdrop = LocalIrideExpansionBackdrop.current
    val returning = pageActive && backdrop?.returning == true
    val reversingOpening = returning && visibility.transition.currentState == EnterExitState.PreEnter
    val closing = returning && !reversingOpening
    val returnWithDissolve = closing && source.returnWithDissolve
    val motion = rememberIrideExpansionMotion(
        source.anchor, visibility, pageActive, navigation::popBackStack, heldFraction = source.heldFraction,
    ) ?: return
    val progress = motion.progress
    val layer = remember(source) { navigation.coverLayer(source) }
    val target = remember(entry.id, layer) { CollectionExpansionTarget(layer, source) }
    SideEffect { target.showArtworkInPanelWhileClosing = returnWithDissolve }
    LaunchedEffect(target) {
        snapshotFlow { source.coverRevision }.collectLatest { revision ->
            if (revision == 0 || revision == source.returnArtworkRevision) return@collectLatest
            // A lazy header or painter replacement can retire nodes from the display list.
            try {
                val image = layer.toImageBitmap()
                if (revision == source.coverRevision && !layer.isReleased) {
                    source.returnArtworkRevision = revision
                    source.returnArtwork = image
                }
            } catch (_: IllegalStateException) {
                // A rapid navigation can retire the layer during readback.
            }
        }
    }
    val density = LocalDensity.current
    val artworkSize = albumCoverSize()
    val titleGap = AlbumTitleGap
    val coverSize = with(density) { artworkSize.toPx() }
    val artworkInset = 12.dp
    val topPadding = iridePageStatusBarTopPadding() + StarSoundFolio.TitleAfterControls + artworkInset
    val coverTop = with(density) { topPadding.toPx() }
    val opacity = remember { Paint() }
    Box(Modifier.fillMaxSize().measureIrideExpansion(motion)) {
        Box(
            Modifier.fillMaxSize()
                .then(irideExpansionOverlayModifier {
                    pageActive && (visibility.transition.isRunning || backdrop?.visible == true)
                })
                .graphicsLayer { alpha = motion.pageAlpha }
                .clipIrideExpansion(motion),
        ) {
            Box(
                Modifier.fillMaxSize()
                    .then(irideExpansionPanelModifier(motion, IrideExpansionMotion.ArtworkCornerFraction))
                    .then(irideExpansionBackdropModifier(entry.id))
                    .onPlaced {
                        target.panelCoordinates = it
                        source.panelCoordinates = it
                    },
            ) {
                CompositionLocalProvider(
                    LocalCollectionExpansionTarget provides target,
                    LocalCollectionExpansionProgress provides progress,
                    LocalCollectionExpansionSource provides source,
                    LocalIrideExpansionContentMotion provides motion,
                ) {
                    Box(Modifier.fillMaxSize().graphicsLayer {
                        val contentAlpha = motion.contentAlpha(closing)
                        // Draw the first header even if it is still hidden by the opening tile.
                        alpha = if (closing) contentAlpha else contentAlpha.coerceAtLeast(0.001f)
                    }) {
                        content()
                    }
                    if (!target.recorded && source.title.isNotBlank()) {
                        Column(
                            Modifier.fillMaxWidth().graphicsLayer {
                                alpha = motion.contentAlpha(closing)
                            }
                                .drawWithContent { if (!target.recorded) drawContent() }
                                .padding(top = topPadding + artworkSize + titleGap)
                                .padding(horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AlbumTitle(source.title)
                        }
                    }
                }
                if (returnWithDissolve) {
                    Box(Modifier.matchParentSize().irideExpansionReturnArtwork(motion) { bounds, panelScale ->
                        val tile = target.fallback?.takeUnless { it.isReleased }
                        val image = source.returnArtwork
                        val artwork = target.artwork
                        // Keep the landing artwork available even when the lazy header is gone.
                        when {
                            tile != null -> drawCollectionCover(tile, bounds)
                            image != null -> drawCollectionArtworkImage(image, bounds)
                            artwork != null -> drawCollectionCover(artwork, bounds)
                        }
                        if (playlist) {
                            drawPlaylistArtworkBadgeForCover(
                                bounds,
                                source.badgePainter,
                                panelScale,
                                brandAlpha = motion.playlistBrandAlpha,
                            )
                        }
                        if (tile == null) {
                            val border = (target.stroke ?: stroke).let {
                                it.copy(alpha = it.alpha * IrideExpansionMotion.closingContentAlpha(motion.detail))
                            }
                            drawCollectionArtworkBorder(bounds.size, border)
                        }
                    })
                }
            }
            Box(Modifier.matchParentSize().drawWithContent {
                val p = motion.fraction
                val frame = motion.frame
                if (frame.isEmpty || p <= 0f || returnWithDissolve || (p >= 1f && target.recorded)) {
                    return@drawWithContent
                }
                val resting = Rect(Offset.Zero, frame.size)
                val dragged = motion.draggedFrame.translate(-frame.topLeft)
                val origin = motion.source.translate(-frame.topLeft)
                val fallback = Rect(
                    (frame.width - coverSize) / 2f, coverTop,
                    (frame.width + coverSize) / 2f, coverTop + coverSize,
                )
                val measured = target.bounds.takeUnless { it.isEmpty }
                val header = measured ?: fallback
                val rect = if (closing) {
                    val start = target.closingBounds ?: header.also { target.closingBounds = it }
                    val artwork = start.translate(target.offsetX(), 0f)
                    IrideExpansionMotion.cover(origin, IrideExpansionMotion.mapToPanel(artwork, resting, dragged), p)
                } else {
                    val path = target.opening ?: CollectionArtworkPath(origin, header).also { target.opening = it }
                    if (!returning && measured != null && measured != path.destination) {
                        path.resolveDestination(measured, p)
                    }
                    val artwork = path.frame(p).translate(target.offsetX() * p, 0f)
                    val initial = path.frame(0f)
                    val rebased = Rect(
                        artwork.topLeft + (origin.topLeft - initial.topLeft) * (1f - p),
                        artwork.bottomRight + (origin.bottomRight - initial.bottomRight) * (1f - p),
                    )
                    IrideExpansionMotion.mapArtworkToDraggedPanel(rebased, origin, resting, dragged, p)
                }

                val tile = target.fallback?.takeUnless { it.isReleased }
                val artwork = target.artwork
                val retainedArtwork = target.retainedArtwork
                val tileAlpha = when {
                    tile == null -> 0f
                    retainedArtwork == null && (artwork == null || artwork === tile) -> 1f
                    else -> IrideExpansionMotion.tileArtworkAlpha(motion.detail)
                }
                if (tileAlpha < 1f && (retainedArtwork != null || artwork != null)) {
                    if (retainedArtwork != null) drawCollectionArtworkImage(retainedArtwork, rect)
                    else if (artwork != null) drawCollectionCover(artwork, rect)
                    val border = androidx.compose.ui.graphics.lerp(source.borderColor ?: stroke, target.stroke ?: stroke, p)
                    val width = androidx.compose.ui.util.lerp(
                        StarSoundFolio.PanelBorderWidth.toPx(),
                        collectionArtworkBorderWidthPx(header.size) * dragged.width / frame.width,
                        p,
                    )
                    translate(rect.left, rect.top) {
                        drawCollectionArtworkBorder(rect.size, border, width)
                    }
                }
                if (tile != null) {
                    drawWithArtworkAlpha(rect, opacity, tileAlpha) { drawCollectionCover(tile, rect) }
                }
                if (playlist) {
                    drawPlaylistArtworkBadgeForCover(
                        rect,
                        target.badgePainter ?: source.badgePainter,
                        brandAlpha = motion.playlistBrandAlpha,
                    )
                }
            })
        }
    }
}

private fun DrawScope.drawCollectionCover(layer: GraphicsLayer, bounds: Rect) {
    if (bounds.isEmpty || layer.isReleased || layer.size.width <= 0 || layer.size.height <= 0) return
    translate(bounds.left, bounds.top) {
        val outline = CollectionArtworkShape.createOutline(bounds.size, layoutDirection, this)
        clipPath(Path().apply { addOutline(outline) }) {
            drawCollectionArtworkLayer(layer, Rect(Offset.Zero, bounds.size))
        }
    }
}

private fun DrawScope.drawCollectionArtworkImage(image: ImageBitmap, bounds: Rect) {
    if (bounds.isEmpty) return
    translate(bounds.left, bounds.top) {
        val localBounds = Rect(Offset.Zero, bounds.size)
        val outline = CollectionArtworkShape.createOutline(bounds.size, layoutDirection, this)
        clipPath(Path().apply { addOutline(outline) }) {
            drawIrideReturnArtwork(image, localBounds)
        }
    }
}

private fun DrawScope.drawCollectionArtworkLayer(layer: GraphicsLayer, bounds: Rect) {
    if (layer.isReleased || layer.size.width <= 0 || layer.size.height <= 0) return
    val coverScale = maxOf(bounds.width / layer.size.width, bounds.height / layer.size.height)
    val x = bounds.center.x - layer.size.width * coverScale / 2f
    val y = bounds.center.y - layer.size.height * coverScale / 2f
    translate(x, y) { scale(coverScale, pivot = Offset.Zero) { drawLayer(layer) } }
}

private fun DrawScope.drawCollectionArtworkBorder(size: Size, stroke: Color, width: Float = collectionArtworkBorderWidthPx(size)) {
    drawIrideArtworkBorder(width, stroke, CollectionArtworkShape, size)
}

internal fun collectionArtworkBorderWidthPx(size: Size): Float =
    size.minDimension * (IrideBaseBorderWidth / GridThumbnailHeight)
