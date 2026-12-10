package com.metrolist.music.ui.player


import com.metrolist.music.constants.IrideSoftBorderWidth
import com.metrolist.music.ui.theme.strokeItemSoft
import com.metrolist.music.ui.utils.irideArtworkOverlayBorder
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import com.metrolist.music.ui.theme.FolioShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.metrolist.music.LocalDatabase
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.extensions.getCurrentQueueIndex
import com.metrolist.music.extensions.getQueueWindows
import com.metrolist.music.extensions.metadata
import com.metrolist.music.extensions.toMediaItem
import com.metrolist.music.extensions.isManualQueueItem
import com.metrolist.music.extensions.withManualQueueItem
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.db.entities.ArtistEntity
import com.metrolist.music.db.entities.Song
import com.metrolist.music.ui.component.*
import com.metrolist.music.ui.menu.SongMenu
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.viewmodels.LyricsViewModel
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Stable
internal class IrideMp3QueueControls {
    val order = IrideMp3QueueOrder<Any>()
    val manualQueueOverrides = mutableStateMapOf<Any, Boolean>()
}

private const val MP3_HISTORY_DIVIDER = "history_divider"
private const val MP3_HISTORY_TITLE = "history_title"
private const val MP3_UP_NEXT_DIVIDER = "up_next_divider"
private const val MP3_CURRENT_TRACK = "current_track"

private sealed interface Mp3QueueEntry {
    val key: String

    data class Track(
        override val key: String,
        val metadata: MediaMetadata,
        val windowUid: Any? = null,
        val manualQueue: Boolean = false,
    ) : Mp3QueueEntry

    data object HistoryDivider : Mp3QueueEntry {
        override val key = MP3_HISTORY_DIVIDER
    }

    data object EmptyHistory : Mp3QueueEntry {
        override val key = "history_empty"
    }

    data object HistoryTitle : Mp3QueueEntry {
        override val key = MP3_HISTORY_TITLE
    }

    data object UpNextDivider : Mp3QueueEntry {
        override val key = MP3_UP_NEXT_DIVIDER
    }

    data object EmptyQueue : Mp3QueueEntry {
        override val key = "queue_empty"
    }

    data object CurrentTrack : Mp3QueueEntry {
        override val key = MP3_CURRENT_TRACK
    }
}

private data class Mp3QueueDrag(
    val track: Mp3QueueEntry.Track,
    val initialRows: List<Mp3QueueEntry>,
)

// Resolve at the time of an action: timeline indices can change during a drag or network request.
private fun Player.indexOfWindow(uid: Any): Int {
    val window = Timeline.Window()
    for (index in 0 until currentTimeline.windowCount) {
        if (currentTimeline.getWindow(index, window).uid == uid) return index
    }
    return -1
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun IrideMp3Queue(
    controls: IrideMp3QueueControls,
    remaining: Long,
    isGuest: Boolean,
    sheetState: BottomSheetState,
    navController: NavController,
    onNowPlaying: () -> Unit,
    textScale: Float = 1f,
    showCurrentTrackHeader: Boolean = true,
    active: Boolean = true,
    focusRequest: Int = 0,
) {
    val connection = LocalPlayerConnection.current ?: return
    val database = LocalDatabase.current
    val menuState = LocalMenuState.current
    val reducedMotion = rememberReducedMotion()
    val canEdit by rememberUpdatedState(!isGuest)
    val windows by connection.queueWindows.collectAsState()
    val currentIndex by connection.currentWindowIndex.collectAsState()
    val minimal = !showCurrentTrackHeader
    val currentWindowUid = windows.getOrNull(currentIndex)?.uid
    val currentTrack =
        if (showCurrentTrackHeader) windows.getOrNull(currentIndex)?.mediaItem?.metadata else null
    val shuffleModeEnabled by connection.shuffleModeEnabled.collectAsState()
    val radioActive by connection.service.isAutoMixQueueActive.collectAsState()
    val promotedRadioItems by connection.service.promotedRadioItems.collectAsState()
    val radioItemIds = remember(radioActive, promotedRadioItems) {
        if (radioActive) promotedRadioItems.mapTo(mutableSetOf()) { it.mediaId } else emptySet()
    }
    val events by remember(database) { database.recentEventsPerSong(80) }.collectAsState(initial = null)
    val history = remember(events) { events.orEmpty().map { it.song.toMediaMetadata() } }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = 2)
    var positionedQueue by remember(currentWindowUid.takeIf { minimal }, active, focusRequest) {
        mutableStateOf(false)
    }
    val scope = rememberCoroutineScope()
    val queueItemHeights = remember { mutableStateMapOf<String, Int>() }
    val rows = remember { mutableStateListOf<Mp3QueueEntry>(Mp3QueueEntry.HistoryDivider) }
    var drag by remember { mutableStateOf<Mp3QueueDrag?>(null) }
    val draggedRowBounds = remember { mutableStateOf<Mp3DraggedRow?>(null) }
    val draggingFromQueue = drag?.track?.windowUid != null
    val historyOrder = remember { mutableListOf<String>() }
    val promotedHistory = remember { mutableStateMapOf<String, Any>() }
    val manualQueueOverrides = controls.manualQueueOverrides.toMap()
    // ExoPlayer UIDs are opaque objects; LazyColumn keys must be saveable in an Android Bundle.
    val windowKeys = remember { mutableMapOf<Any, String>() }
    var nextWindowKey by remember { mutableIntStateOf(0) }
    fun windowKey(uid: Any): String = windowKeys.getOrPut(uid) { "queued_${nextWindowKey++}" }
    val reorder =
        rememberReorderableLazyListState(listState) { from, to ->
            val activeDrag = drag ?: return@rememberReorderableLazyListState
            if (!canEdit || from.key != activeDrag.track.key) return@rememberReorderableLazyListState
            val source = rows.indexOfFirst { it.key == from.key }
            val target = rows.indexOfFirst { it.key == to.key }
            val divider = rows.indexOf(Mp3QueueEntry.HistoryDivider)
            if (source >= 0 && target >= 0 && source != target &&
                (activeDrag.track.windowUid == null || target > divider)
            ) {
                // With no manual heading, dropping from history onto Up next starts a manual queue.
                val destination = if (source < divider && target == divider + 1 &&
                    rows[target] == Mp3QueueEntry.UpNextDivider
                ) {
                    divider
                } else {
                    target
                }
                Snapshot.withMutableSnapshot {
                    rows.add(destination, rows.removeAt(source))
                }
            }
        }
    fun finishDrag() {
        val initialRows = drag?.initialRows
        drag = null
        draggedRowBounds.value = null
        if (initialRows == null) return
        if (!canEdit) return

        val afterHistory = rows.dropWhile { it != Mp3QueueEntry.HistoryDivider }.drop(1)
        val queueRows = afterHistory.filterIsInstance<Mp3QueueEntry.Track>()
        val manualKeys =
            afterHistory.takeWhile { it != Mp3QueueEntry.UpNextDivider }
                .filterIsInstance<Mp3QueueEntry.Track>()
                .map { it.key }
                .toSet()
        val previousKeys =
            initialRows.dropWhile { it != Mp3QueueEntry.HistoryDivider }.drop(1)
                .filterIsInstance<Mp3QueueEntry.Track>()
                .map { it.key }
        val orderChanged = queueRows.map { it.key } != previousKeys
        val sectionChanged = queueRows.any { it.manualQueue != (it.key in manualKeys) }
        // Moving the first Up next track over its header can change its section at the same index.
        if (orderChanged || sectionChanged) {
            val player = connection.player
            val playbackOrder = player.getQueueWindows()
            val futureUids = playbackOrder.drop(player.getCurrentQueueIndex() + 1)
                .filter { it.mediaItem.metadata != null }.map { it.uid }
            val moveMediaItems = queueRows.map { it.windowUid } != futureUids
            if (moveMediaItems && player.shuffleModeEnabled) {
                // Preserve the visible playback order before switching to a manual order.
                playbackOrder.forEachIndexed { target, window ->
                    val source = player.indexOfWindow(window.uid)
                    if (source >= 0 && source != target) player.moveMediaItem(source, target)
                }
                player.shuffleModeEnabled = false
            }
            var offset = 0
            queueRows.forEach { track ->
                val isManual = track.key in manualKeys
                val uid = track.windowUid
                val target =
                    (player.currentMediaItemIndex + 1 + offset).coerceAtMost(player.mediaItemCount)
                if (uid == null) {
                    player.addMediaItem(
                        target,
                        track.metadata.toMediaItem().withManualQueueItem(isManual),
                    )
                    val insertedUid = player.currentTimeline.getWindow(target, Timeline.Window()).uid
                    // Keep the row key stable across the history-to-queue transition.
                    windowKeys[insertedUid] = track.key
                    promotedHistory[track.metadata.id] = insertedUid
                    controls.manualQueueOverrides[insertedUid] = isManual
                } else {
                    val source = player.indexOfWindow(uid)
                    // Playback can advance while the list is being dragged.
                    if (source < 0 || (moveMediaItems && source <= player.currentMediaItemIndex)) {
                        return@forEach
                    }
                    if (moveMediaItems && source != target) player.moveMediaItem(source, target)
                    if (track.manualQueue != isManual) controls.manualQueueOverrides[uid] = isManual
                }
                offset++
            }
            if (moveMediaItems) {
                val liveKeys = (player.currentMediaItemIndex + 1 until player.mediaItemCount).map {
                    player.currentTimeline.getWindow(it, Timeline.Window()).uid
                }
                controls.order.setManualOrder(liveKeys)
            }
        }
        historyOrder.clear()
        historyOrder.addAll(
            rows.takeWhile { it != Mp3QueueEntry.HistoryDivider }
                .filterIsInstance<Mp3QueueEntry.Track>()
                .map { it.metadata.id }
        )
    }
    LaunchedEffect(
        windows,
        currentIndex,
        shuffleModeEnabled,
        manualQueueOverrides,
        history,
        events != null,
        radioItemIds,
        promotedHistory.toMap(),
        drag,
        isGuest,
        active,
        focusRequest,
    ) {
        if (drag != null) return@LaunchedEffect
        val live =
            connection.queueWindows.value.drop(
                (connection.currentWindowIndex.value + 1).coerceAtLeast(0)
            )
        val keys = live.map { it.uid }
        controls.order.synchronize(keys)
        val windowsByKey = live.associateBy { it.uid }
        val manualUids =
            live.filter { window ->
                manualQueueOverrides[window.uid]
                    ?: (window.mediaItem.mediaId !in radioItemIds && window.mediaItem.isManualQueueItem)
            }.map { it.uid }.toSet()
        val ordered = controls.order.ordered(keys, preferred = manualUids)
        val shufflePlaybackOrder = connection.player.shuffleModeEnabled
        if (!isGuest && !shufflePlaybackOrder && ordered != keys) {
            ordered.forEachIndexed { offset, uid ->
                val source = connection.player.indexOfWindow(uid)
                val target = connection.player.currentMediaItemIndex + 1 + offset
                if (
                    source > connection.player.currentMediaItemIndex &&
                        target < connection.player.mediaItemCount &&
                        source != target
                ) {
                    connection.player.shuffleModeEnabled = false
                    connection.player.moveMediaItem(source, target)
                }
            }
        }
        val visibleOrder = if (shufflePlaybackOrder) keys else ordered
        val orderedWindows = visibleOrder.mapNotNull(windowsByKey::get)
        val liveUids = live.map { it.uid }.toSet()
        windowKeys.keys.retainAll(liveUids)
        controls.manualQueueOverrides.keys.retainAll(liveUids)
        promotedHistory.entries.removeAll { it.value !in liveUids }
        val currentId = connection.player.currentMediaItem?.mediaId
        val historyById = history.filterNot { it.id == currentId || it.id in promotedHistory }
            .associateBy { it.id }
        val historyRows =
            queueHistoryOldestFirst(historyById.keys.toList(), historyOrder)
                .map { Mp3QueueEntry.Track("history_$it", historyById.getValue(it)) }
        val manualQueueRows =
            orderedWindows.filter { it.uid in manualUids }.mapNotNull { window ->
                window.mediaItem.metadata?.let {
                    Mp3QueueEntry.Track(windowKey(window.uid), it, window.uid, manualQueue = true)
                }
            }
        val upNextRows =
            orderedWindows.filterNot { it.uid in manualUids }.mapNotNull { window ->
                window.mediaItem.metadata?.let {
                    Mp3QueueEntry.Track(windowKey(window.uid), it, window.uid)
                }
            }
        val historySection = historyRows.ifEmpty { listOf(Mp3QueueEntry.EmptyHistory) } + Mp3QueueEntry.HistoryTitle
        val showUpNextTitle = upNextRows.isNotEmpty() || (minimal && manualQueueRows.isEmpty())
        val updated =
            historySection +
                (if (currentTrack != null) listOf(Mp3QueueEntry.CurrentTrack) else emptyList()) +
                Mp3QueueEntry.HistoryDivider + manualQueueRows +
                (if (showUpNextTitle) listOf(Mp3QueueEntry.UpNextDivider) else emptyList()) +
                upNextRows +
                (if (manualQueueRows.isEmpty() && upNextRows.isEmpty()) listOf(Mp3QueueEntry.EmptyQueue) else emptyList())
        if (rows.toList() != updated) {
            Snapshot.withMutableSnapshot {
                rows.clear()
                rows.addAll(updated)
            }
        }
        queueItemHeights.keys.retainAll(updated.map { it.key }.toSet())
        if (active && !positionedQueue && (minimal || events != null)) {
            val anchorIndex = when {
                currentTrack != null -> updated.indexOf(Mp3QueueEntry.CurrentTrack)
                minimal -> updated.indexOf(Mp3QueueEntry.HistoryTitle)
                else -> updated.indexOf(Mp3QueueEntry.HistoryDivider)
            }
            listState.requestScrollToItem(anchorIndex.coerceAtLeast(0))
            positionedQueue = true
        }
    }
    fun clearManualQueue() {
        if (isGuest || drag != null) return
        val player = connection.player
        rows.dropWhile { it != Mp3QueueEntry.HistoryDivider }.drop(1)
            .takeWhile { it != Mp3QueueEntry.UpNextDivider }
            .filterIsInstance<Mp3QueueEntry.Track>()
            .mapNotNull { it.windowUid }
            .forEach { uid ->
                val index = player.indexOfWindow(uid)
                if (index > player.currentMediaItemIndex) player.removeMediaItem(index)
                controls.manualQueueOverrides.remove(uid)
            }
    }
    val queueRows = (drag?.initialRows ?: rows).dropWhile { it != Mp3QueueEntry.HistoryDivider }.drop(1)
    val manualQueueCount =
        queueRows.takeWhile { it != Mp3QueueEntry.UpNextDivider }.count { it is Mp3QueueEntry.Track }
    val visibleRows = if (manualQueueCount > 0) rows else rows.filterNot { it == Mp3QueueEntry.HistoryDivider }
    val showHistory: () -> Unit = {
        val historyIndex = (visibleRows.indexOf(Mp3QueueEntry.HistoryTitle) -
            listState.layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)).coerceAtLeast(0)
        scope.launch {
            if (reducedMotion) listState.scrollToItem(historyIndex)
            else listState.animateScrollToItem(historyIndex)
        }
    }
    val currentTrackListIndex = rows.indexOf(Mp3QueueEntry.CurrentTrack)
    val density = LocalDensity.current
    val currentTrackPlacement by remember(
        listState,
        currentTrackListIndex,
        positionedQueue,
        currentTrack,
        queueItemHeights,
        density,
    ) {
        derivedStateOf {
            if (!positionedQueue || currentTrack == null || currentTrackListIndex < 0) {
                null
            } else {
                val layout = listState.layoutInfo
                val visibleItems = layout.visibleItemsInfo
                val rowHeight = queueItemHeights[MP3_CURRENT_TRACK]
                    ?: with(density) { IrideMp3CurrentTrackEstimatedHeight.roundToPx() }
                val top = layout.viewportStartOffset
                val bottom = (layout.viewportEndOffset - rowHeight).coerceAtLeast(top)
                val currentItem = visibleItems.firstOrNull { it.key == MP3_CURRENT_TRACK }
                when {
                    currentItem != null -> {
                        val offset = currentItem.offset
                        (offset.coerceIn(top, bottom) to (offset < top || offset > bottom))
                    }
                    visibleItems.firstOrNull()?.index?.let { currentTrackListIndex < it } == true ->
                        top to true
                    visibleItems.lastOrNull()?.index?.let { currentTrackListIndex > it } == true ->
                        bottom to true
                    else -> null
                }
            }
        }
    }
    val gestureLock = LocalPlayerSheetGestureLock.current
    val scrollConnection =
        remember(sheetState, listState, density, gestureLock, reorder) {
            Mp3QueueScrollConnection(sheetState, with(density) { 56.dp.toPx() }) {
                gestureLock.value || reorder.isAnyItemDragging
            }
        }
    DisposableEffect(scrollConnection) { onDispose { scrollConnection.cancel() } }
    Column(Modifier.fillMaxSize().padding(1.dp)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val queueSectionStart =
                when {
                    minimal -> Mp3QueueEntry.HistoryTitle
                    Mp3QueueEntry.CurrentTrack in rows -> Mp3QueueEntry.CurrentTrack
                    else -> rows.dropWhile { it != Mp3QueueEntry.HistoryDivider }
                        .firstOrNull { it in visibleRows }
                }
            val queueSection = visibleRows.dropWhile { it != queueSectionStart }
            val spacingPx = with(density) { 5.dp.roundToPx() }
            val queueHeight = queueSection.sumOf { entry ->
                queueItemHeights[entry.key] ?: when (entry) {
                    is Mp3QueueEntry.Track -> with(density) { 64.dp.roundToPx() }
                    Mp3QueueEntry.CurrentTrack -> with(density) { IrideMp3CurrentTrackEstimatedHeight.roundToPx() }
                    Mp3QueueEntry.HistoryTitle, Mp3QueueEntry.HistoryDivider, Mp3QueueEntry.UpNextDivider ->
                        with(density) { 32.dp.roundToPx() }
                    Mp3QueueEntry.EmptyQueue -> with(density) { 40.dp.roundToPx() }
                    else -> 0
                }
            } + spacingPx * (queueSection.size - 1).coerceAtLeast(0)
            // Short queues need enough trailing space to align their heading with the viewport top.
            val bottomSpace = with(density) {
                (constraints.maxHeight - queueHeight).coerceAtLeast(0).toDp()
            }
            Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = bottomSpace),
                    modifier =
                        Modifier.fillMaxSize()
                            .clipToBounds()
                            .nestedScroll(scrollConnection)
                            .irideFolioGestures(listState)
                            .drawWithContent {
                                val placement = currentTrackPlacement
                                if (placement?.second == true) {
                                    val top = placement.first.toFloat()
                                    val rowHeight = queueItemHeights[MP3_CURRENT_TRACK]
                                        ?.toFloat() ?: with(density) { IrideMp3CurrentTrackEstimatedHeight.toPx() }
                                    clipRect(
                                        left = 0f,
                                        top = top,
                                        right = size.width,
                                        bottom = top + rowHeight,
                                        clipOp = ClipOp.Difference,
                                    ) {
                                        this@drawWithContent.drawContent()
                                    }
                                } else {
                                    drawContent()
                                }
                            }
                            .pointerInput(scrollConnection) {
                                awaitEachGesture {
                                    awaitFirstDown(
                                        requireUnconsumed = false,
                                        pass = PointerEventPass.Initial,
                                    )
                                    scrollConnection.reset()
                                    do {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                    } while (event.changes.any { it.pressed })
                                }
                            },
                    overscrollEffect = null,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                visibleRows.forEach { entry ->
                    when (entry) {
                        Mp3QueueEntry.EmptyHistory, Mp3QueueEntry.EmptyQueue -> {
                            item(key = entry.key) {
                                val message = if (entry == Mp3QueueEntry.EmptyHistory) {
                                    R.string.mp3_history_empty
                                } else {
                                    R.string.mp3_queue_empty
                                }
                                Box(
                                    Modifier.animateItem()
                                        .onSizeChanged { queueItemHeights[entry.key] = it.height }
                                        .maskQueueRowBehindDrag(draggedRowBounds, isDragged = false),
                                ) {
                                    if (entry == Mp3QueueEntry.EmptyQueue) {
                                        ReorderableItem(reorder, key = entry.key, enabled = !isGuest && !draggingFromQueue) {
                                            Mp3EmptyText(stringResource(message))
                                        }
                                    } else {
                                        Mp3EmptyText(stringResource(message))
                                    }
                                }
                            }
                        }
                        Mp3QueueEntry.HistoryTitle -> {
                            item(key = entry.key) {
                                Box(
                                    Modifier.animateItem()
                                        .onSizeChanged { queueItemHeights[entry.key] = it.height }
                                        .maskQueueRowBehindDrag(draggedRowBounds, isDragged = false),
                                ) {
                                    Mp3QueueSectionTitle(
                                        stringResource(R.string.history),
                                        showDivider = !minimal,
                                        onShowHistory = showHistory.takeIf { minimal },
                                    )
                                }
                            }
                        }
                        Mp3QueueEntry.HistoryDivider -> {
                            item(key = entry.key) {
                                ReorderableItem(
                                    reorder,
                                    key = entry.key,
                                    enabled = !isGuest && !draggingFromQueue,
                                    modifier = Modifier
                                        .onSizeChanged { queueItemHeights[entry.key] = it.height }
                                        .maskQueueRowBehindDrag(draggedRowBounds, isDragged = false),
                                ) {
                                    Mp3QueueSectionTitle(
                                        stringResource(R.string.mp3_manual_queue),
                                        actionText = if (manualQueueCount > 0 && !isGuest) {
                                            stringResource(R.string.mp3_clear_queue)
                                        } else null,
                                        onAction = ::clearManualQueue,
                                    )
                                }
                            }
                        }
                        Mp3QueueEntry.UpNextDivider -> {
                            item(key = entry.key) {
                                ReorderableItem(
                                    reorder,
                                    key = entry.key,
                                    enabled = !isGuest,
                                    modifier = Modifier
                                        .onSizeChanged { queueItemHeights[entry.key] = it.height }
                                        .maskQueueRowBehindDrag(draggedRowBounds, isDragged = false),
                                ) {
                                    Mp3QueueSectionTitle(
                                        stringResource(
                                            if (minimal && manualQueueCount == 0) R.string.mp3_manual_queue
                                            else R.string.mp3_up_next,
                                        ),
                                        showDivider = !minimal || manualQueueCount == 0,
                                    )
                                }
                            }
                        }
                        Mp3QueueEntry.CurrentTrack -> {
                            item(key = entry.key) {
                                Box(
                                    Modifier.animateItem()
                                        .fillMaxWidth()
                                        .onSizeChanged { queueItemHeights[entry.key] = it.height }
                                        .maskQueueRowBehindDrag(draggedRowBounds, isDragged = false),
                                ) {
                                    if (currentTrackPlacement?.second == true || currentTrack == null) {
                                        val height = queueItemHeights[entry.key]
                                        Spacer(Modifier.height(height?.let { with(density) { it.toDp() } } ?: IrideMp3CurrentTrackEstimatedHeight))
                                    } else {
                                        IrideMp3CurrentTrack(
                                            metadata = currentTrack,
                                            remaining = remaining,
                                            selected = false,
                                            onClick = onNowPlaying,
                                        )
                                    }
                                }
                            }
                        }
                        is Mp3QueueEntry.Track -> {
                            item(key = entry.key) {
                                ReorderableItem(
                                    reorder,
                                    key = entry.key,
                                    enabled = !isGuest && (!draggingFromQueue || entry.windowUid != null),
                                    modifier = Modifier.onSizeChanged { queueItemHeights[entry.key] = it.height },
                                    animateItemModifier = if (reducedMotion) Modifier else Modifier.animateItem(),
                                ) { isDragging ->
                                    val menuSong = remember(entry.metadata) {
                                        Song(
                                            song = entry.metadata.toSongEntity(),
                                            artists = entry.metadata.artists.mapNotNull { artist ->
                                                artist.id?.let { ArtistEntity(id = it, name = artist.name) }
                                            },
                                        )
                                    }
                                    val lock = LocalPlayerSheetGestureLock.current
                                    val handle =
                                        if (isGuest) Modifier
                                        else
                                            Modifier.pointerInput(lock) {
                                                    awaitEachGesture {
                                                        awaitFirstDown(
                                                            requireUnconsumed = false,
                                                            pass = PointerEventPass.Initial,
                                                        )
                                                        lock.value = true
                                                        try {
                                                            do {
                                                                val event =
                                                                    awaitPointerEvent(PointerEventPass.Initial)
                                                            } while (event.changes.any { it.pressed })
                                                        } finally {
                                                            lock.value = false
                                                        }
                                                    }
                                                }
                                                .draggableHandle(
                                                    onDragStarted = {
                                                        draggedRowBounds.value = null
                                                        drag = Mp3QueueDrag(entry, rows.toList())
                                                    },
                                                    onDragStopped = ::finishDrag,
                                                )
                                    val dismiss = rememberSwipeToDismissBoxState()
                                    LaunchedEffect(dismiss.settledValue, isGuest) {
                                        // currentValue changes while dragging; settledValue waits for release.
                                        if (
                                            dismiss.settledValue == SwipeToDismissBoxValue.StartToEnd &&
                                                !isGuest && entry.windowUid != null
                                        ) {
                                            val index = connection.player.indexOfWindow(entry.windowUid)
                                            if (index > connection.player.currentMediaItemIndex)
                                                connection.player.removeMediaItem(index)
                                            controls.manualQueueOverrides.remove(entry.windowUid)
                                            dismiss.reset()
                                        }
                                    }
                                    SwipeToDismissBox(
                                        state = dismiss,
                                        modifier = Modifier.clipToBounds(),
                                        gesturesEnabled = drag == null,
                                        enableDismissFromStartToEnd =
                                            !isGuest && entry.windowUid != null,
                                        enableDismissFromEndToStart = false,
                                        backgroundContent = {
                                            Box(
                                                Modifier.fillMaxSize()
                                                    .drawWithContent {
                                                        // Transparent rows expose the action only in the revealed strip.
                                                        if (
                                                            dismiss.dismissDirection ==
                                                                SwipeToDismissBoxValue.StartToEnd
                                                        ) {
                                                            val reveal =
                                                                abs(dismiss.requireOffset())
                                                                    .coerceIn(0f, size.width)
                                                            if (layoutDirection == LayoutDirection.Ltr) {
                                                                clipRect(right = reveal) {
                                                                    this@drawWithContent.drawContent()
                                                                }
                                                            } else {
                                                                clipRect(left = size.width - reveal) {
                                                                    this@drawWithContent.drawContent()
                                                                }
                                                            }
                                                        }
                                                    }
                                                    .clip(FolioShape(8.dp))
                                                    .background(Color.White.copy(alpha = 0.10f)),
                                                contentAlignment = Alignment.CenterStart,
                                            ) {
                                                Icon(
                                                    painterResource(R.drawable.delete),
                                                    stringResource(R.string.mp3_remove_queue),
                                                    tint = Color.White.copy(alpha = 0.85f),
                                                    modifier = Modifier.padding(start = 12.dp).size(24.dp),
                                                )
                                            }
                                        },
                                    ) {
                                        val addToQueueLabel = stringResource(R.string.add_to_queue)
                                        Mp3QueueRow(
                                            entry.metadata,
                                            modifier =
                                                Modifier.clip(FolioShape(8.dp))
                                                    .maskQueueRowBehindDrag(draggedRowBounds, isDragging)
                                                    .drawWithContent {
                                                        val swiping =
                                                            dismiss.dismissDirection != SwipeToDismissBoxValue.Settled
                                                        if (swiping) drawRect(Color.White.copy(alpha = 0.06f))
                                                        drawContent()
                                                    }
                                                    .semantics(mergeDescendants = true) {
                                                        if (!isGuest && entry.windowUid == null) {
                                                            customActions = listOf(
                                                                CustomAccessibilityAction(addToQueueLabel) {
                                                                    connection.addToQueue(
                                                                        entry.metadata.toMediaItem()
                                                                    )
                                                                    true
                                                                }
                                                            )
                                                        }
                                                    }
                                                    .irideFolioCombinedClickable(
                                                        onClick = {
                                                            if (!isGuest) {
                                                                if (entry.windowUid != null) {
                                                                    val index = connection.player.indexOfWindow(entry.windowUid)
                                                                    if (index > connection.player.currentMediaItemIndex)
                                                                        connection.playQueueItem(index)
                                                                } else {
                                                                    connection.playNext(entry.metadata.toMediaItem())
                                                                    val player = connection.player
                                                                    val next = player.currentMediaItemIndex + 1
                                                                    val index =
                                                                        if (
                                                                            next < player.mediaItemCount &&
                                                                                player.getMediaItemAt(next).mediaId == entry.metadata.id
                                                                        ) next
                                                                        else player.currentMediaItemIndex
                                                                    connection.playQueueItem(index)
                                                                }
                                                            }
                                                        },
                                                        onLongClick = {
                                                            menuState.show(anchored = true) {
                                                                SongMenu(
                                                                    originalSong = menuSong,
                                                                    navController = navController,
                                                                    onDismiss = menuState::dismiss,
                                                                    sourceMetadata = entry.metadata,
                                                                )
                                                            }
                                                        },
                                                    ),
                                            handle = handle,
                                            showReorderHandle = !isGuest,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
                currentTrackPlacement?.takeIf { it.second }?.let { (offset, _) ->
                    currentTrack?.let {
                        Box(
                            Modifier.fillMaxWidth()
                                .offset { IntOffset(0, offset) }
                                .onSizeChanged { queueItemHeights[MP3_CURRENT_TRACK] = it.height }
                                .maskQueueRowBehindDrag(draggedRowBounds, isDragged = false),
                        ) {
                            IrideMp3CurrentTrack(
                                metadata = it,
                                remaining = remaining,
                                selected = false,
                                onClick = onNowPlaying,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class Mp3DraggedRow(
    val coordinates: LayoutCoordinates,
    val bounds: Rect,
)

private fun Modifier.maskQueueRowBehindDrag(
    draggedBounds: androidx.compose.runtime.MutableState<Mp3DraggedRow?>,
    isDragged: Boolean,
): Modifier = composed {
    var rowCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    onGloballyPositioned { coordinates ->
        rowCoordinates = coordinates
        if (isDragged && coordinates.isAttached) {
            draggedBounds.value = Mp3DraggedRow(coordinates, coordinates.boundsInRoot())
        }
    }.drawWithContent {
        val dragged = draggedBounds.value
        val coordinates = rowCoordinates
        if (isDragged || dragged == null || coordinates == null || !coordinates.isAttached) {
            drawContent()
        } else {
            val topLeft = coordinates.localPositionOf(dragged.coordinates, Offset.Zero)
            val bottomRight = coordinates.localPositionOf(
                dragged.coordinates,
                Offset(dragged.coordinates.size.width.toFloat(), dragged.coordinates.size.height.toFloat()),
            )
            clipRect(
                left = minOf(topLeft.x, bottomRight.x),
                top = minOf(topLeft.y, bottomRight.y),
                right = maxOf(topLeft.x, bottomRight.x),
                bottom = maxOf(topLeft.y, bottomRight.y),
                clipOp = ClipOp.Difference,
            ) {
                this@drawWithContent.drawContent()
            }
        }
    }
}

private class Mp3QueueScrollConnection(
    private val sheet: BottomSheetState,
    private val threshold: Float,
    private val isLocked: () -> Boolean,
) : NestedScrollConnection {
    private var overflow = 0f
    private var direction = 0f
    private var movingSheet = false

    fun reset() {
        overflow = 0f
        direction = 0f
        movingSheet = false
    }

    fun cancel() {
        if (movingSheet && !sheet.isExpanded) sheet.expandSoft()
        reset()
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || isLocked() || !movingSheet) return Offset.Zero
        // Reversing the same drag raises the player again before returning control to the list.
        if (sheet.isExpanded && available.y.sign != direction) {
            reset()
            return Offset.Zero
        }
        sheet.dispatchRawDelta(available.y * direction)
        return Offset(0f, available.y)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || isLocked()) return Offset.Zero
        if (consumed.y != 0f || (available.y != 0f && available.y.sign != direction)) overflow = 0f
        if (available.y == 0f) return Offset.Zero
        direction = available.y.sign
        val previousExcess = (overflow - threshold).coerceAtLeast(0f)
        overflow += abs(available.y)
        val delta = (overflow - threshold).coerceAtLeast(0f) - previousExcess
        if (delta > 0f) {
            movingSheet = true
            sheet.dispatchRawDelta(delta)
        }
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val close = movingSheet && !sheet.isExpanded && !isLocked()
        reset()
        if (!close) return Velocity.Zero
        sheet.collapseSoft()
        return available
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        reset()
        return Velocity.Zero
    }
}

@Composable
private fun Mp3QueueSectionTitle(
    text: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    showDivider: Boolean = true,
    onShowHistory: (() -> Unit)? = null,
) {
    Column(
        Modifier.fillMaxWidth().semantics { heading() }
    ) {
        if (showDivider) HorizontalDivider(color = Color.White.copy(alpha = .12f))
        Row(
            Modifier.fillMaxWidth().then(
                if (onShowHistory == null) Modifier else Modifier.clickable(onClick = onShowHistory),
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onShowHistory != null) {
                Icon(
                    painterResource(R.drawable.expand_more),
                    contentDescription = null,
                    tint = Color.White.copy(alpha = .65f),
                    modifier = Modifier.padding(start = 4.dp)
                        .size(16.dp).graphicsLayer { rotationZ = 180f },
                )
            }
            Text(
                text,
                modifier = Modifier.weight(1f).padding(start = 6.dp, top = 8.dp, bottom = 8.dp),
                color = Color.White.copy(alpha = .65f),
                fontFamily = IBMPlexMonoFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
            if (actionText != null && onAction != null) {
                Text(
                    actionText,
                    modifier =
                        Modifier.clickable(onClickLabel = actionText, onClick = onAction)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                    color = Color.White.copy(alpha = .55f),
                    fontFamily = IBMPlexMonoFontFamily,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                )
            }
        }
    }
}

@Composable
private fun Mp3QueueRow(
    metadata: MediaMetadata,
    modifier: Modifier = Modifier,
    handle: Modifier = Modifier,
    showReorderHandle: Boolean = false,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).clip(FolioShape(7.dp)).padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                irideFolioPlayerArtworkRequest(LocalContext.current, metadata.thumbnailUrl),
                null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier.size(52.dp)
                        .irideArtworkOverlayBorder(
                            IrideSoftBorderWidth,
                            MaterialTheme.colorScheme.strokeItemSoft,
                            IrideMp3ArtworkShape,
                        )
                        .clip(IrideMp3ArtworkShape),
            )
            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                ExplicitBadgeText(
                    title = metadata.title,
                    explicit = metadata.explicit,
                    color = Color.White,
                    fontFamily = IBMPlexMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    metadata.artists.joinToString { it.name },
                    fontFamily = IBMPlexMonoFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    color = Color.White.copy(alpha = .55f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (showReorderHandle) {
            Box(handle.size(width = 36.dp, height = 64.dp), contentAlignment = Alignment.Center) {
                Icon(
                    painterResource(R.drawable.drag_handle),
                    stringResource(R.string.mp3_reorder),
                    tint = Color.White.copy(alpha = .4f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun Mp3EmptyText(text: String) {
    Text(text, color = Color.White.copy(alpha = .5f), fontFamily = IBMPlexMonoFontFamily, fontSize = 11.sp, modifier = Modifier.padding(12.dp))
}

@Composable
internal fun IrideMp3Lyrics(
    position: Long,
    controller: LyricsPillController,
    expansion: Float,
    controlsOpacity: Float,
    onOptions: () -> Unit,
    onKeepControlsVisible: (Boolean) -> Unit,
    onInteraction: () -> Unit,
    separateControls: Boolean = false,
    usePlayerBackground: Boolean = false,
    fullscreen: Boolean = expansion == 1f,
    rubberBandScroll: Boolean = false,
) {
    val lyricsStyle by rememberEnumPreference(Mp3LyricsStyleKey, Mp3LyricsStyle.GRADIENT)
    val lyricsViewModel: LyricsViewModel = hiltViewModel()
    val connection = LocalPlayerConnection.current
    val metadata by connection?.mediaMetadata?.collectAsState() ?: remember { mutableStateOf(null) }
    val vocalState by
        connection?.service?.vocalSeparationState?.collectAsState()
            ?: remember {
                mutableStateOf(com.metrolist.music.playback.vocals.VocalSeparationState())
            }
    var showVocalPanel by remember(metadata?.id) { mutableStateOf(false) }
    LaunchedEffect(fullscreen) { if (!fullscreen) showVocalPanel = false }
    DisposableEffect(connection, showVocalPanel) {
        connection?.service?.setKaraokeControlsVisible(showVocalPanel)
        onDispose { connection?.service?.setKaraokeControlsVisible(false) }
    }
    val latestKeepControlsVisible by rememberUpdatedState(onKeepControlsVisible)
    SideEffect { onKeepControlsVisible(showVocalPanel || controller.isSelectionModeActive) }
    DisposableEffect(controller) {
        onDispose {
            latestKeepControlsVisible(false)
            controller.scrollAction = {}
        }
    }
    val backdrop = if (usePlayerBackground) LocalFolioButtonBackdrop.current
        else rememberFrostBackdrop(backgroundColor = IrideMp3BackgroundColor)
    val density = LocalDensity.current
    val cutoutTop = with(density) { WindowInsets.displayCutout.getTop(this).toDp() } * expansion
    val actionsOpacity = expansion * controlsOpacity
    val lyricsTopInset =
        if (separateControls) IrideFolio.PlayerOverlayHeight * actionsOpacity else 0.dp
    CompositionLocalProvider(LocalFolioButtonBackdrop provides backdrop) {
        Box(Modifier.fillMaxSize()) {
            if (!usePlayerBackground) {
                Box(
                    Modifier.fillMaxSize().background(IrideMp3BackgroundColor)
                        .recordFrostBackdrop(backdrop, enabled = (backdrop?.recordingRequests ?: 0) > 0)
                ) {
                    if (lyricsStyle == Mp3LyricsStyle.GRADIENT) {
                        val covers = connection?.playbackArtwork?.covers?.collectAsState()?.value
                        val cover = metadata?.let { track ->
                            covers?.get(track.id)?.takeIf { it.source == track.thumbnailUrl }?.url ?: track.thumbnailUrl
                        }
                        Mp3LyricsGradient(metadata, artworkUrl = cover)
                    }
                }
            }
            // Erase only the foreground text behind the actions, preserving the live background.
            Box(
                Modifier.fillMaxSize()
                    .padding(top = cutoutTop)
                    .graphicsLayer {
                        compositingStrategy =
                            androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        if (actionsOpacity > 0f)
                            drawRect(
                                brush =
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = actionsOpacity),
                                        .6f to Color.Black.copy(alpha = actionsOpacity),
                                        1f to Color.Transparent,
                                        endY = IrideFolio.PlayerOverlayHeight.toPx(),
                                    ),
                                blendMode = androidx.compose.ui.graphics.BlendMode.DstOut,
                            )
                    }
            ) {
                if (lyricsStyle == Mp3LyricsStyle.TV)
                    IrideTvLyrics(
                        position = position,
                        controller = controller,
                        viewModel = lyricsViewModel,
                        onOptions = onOptions,
                        modifier = Modifier.fillMaxSize().padding(top = lyricsTopInset),
                    )
                else
                    Lyrics(
                        sliderPositionProvider = { null },
                        modifier = Modifier.fillMaxSize().padding(horizontal = 9.dp).padding(top = lyricsTopInset),
                        showLyrics = true,
                        lyricsViewModel = lyricsViewModel,
                        showPills = false,
                        pillsController = controller,
                        isFullScreen = fullscreen,
                        onShowOptionsMenu = onOptions,
                        textScale = 1.15f - .15f * expansion,
                        fullness = { expansion },
                        morphing = { expansion > 0f && expansion < 1f },
                        rubberBandScroll = rubberBandScroll,
                    )
            }
            if (expansion > 0f)
                Box(
                    Modifier.align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(
                            top = cutoutTop + IrideFolio.PlayerOverlayTopSpacing,
                            start = 12.dp,
                            end = 12.dp,
                        )
                ) {
                    Row(
                        Modifier.fillMaxWidth().graphicsLayer { alpha = actionsOpacity },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        IconButton(
                            onClick = {
                                onInteraction()
                                controller.selectionAction()
                            },
                            enabled =
                                fullscreen && controlsOpacity > .5f && controller.canSelectLyrics,
                            modifier = Modifier.size(IrideFolio.ControlsTouchTargetSize),
                        ) {
                            Icon(
                                painterResource(R.drawable.share),
                                stringResource(R.string.share_lyrics),
                                tint =
                                    Color.White.copy(
                                        alpha = if (controller.canSelectLyrics) .75f else .25f
                                    ),
                                modifier = Modifier.size(IrideFolio.PlayerActionIconSize),
                            )
                        }
                        IconButton(
                            onClick = {
                                onInteraction()
                                controller.translateAction()
                            },
                            enabled = fullscreen && controlsOpacity > .5f,
                            modifier = Modifier.size(IrideFolio.ControlsTouchTargetSize),
                        ) {
                            Icon(
                                painterResource(R.drawable.translate),
                                stringResource(R.string.mp3_translate),
                                tint = Color.White.copy(alpha = .75f),
                                modifier = Modifier.size(IrideFolio.PlayerActionIconSize),
                            )
                        }
                        IconButton(
                            onClick = {
                                onInteraction()
                                showVocalPanel = !showVocalPanel
                            },
                            enabled = fullscreen && controlsOpacity > .5f,
                            modifier = Modifier.size(IrideFolio.ControlsTouchTargetSize),
                        ) {
                            Icon(
                                painterResource(R.drawable.mic),
                                stringResource(R.string.vocal_voice_level),
                                tint = Color.White.copy(alpha = .75f),
                                modifier = Modifier.size(IrideFolio.PlayerActionIconSize),
                            )
                        }
                    }
                    CompositionLocalProvider(
                        LocalArtworkContentColor provides Color.White,
                        LocalArtworkBackgroundColor provides IrideMp3BackgroundColor,
                    ) {
                        LyricsVocalPanel(
                            expanded = showVocalPanel,
                            state = vocalState,
                            onDismiss = {
                                showVocalPanel = false
                                onInteraction()
                            },
                            onLevelChange = { connection?.service?.setVoiceLevel(it) },
                            onPrepare = { connection?.service?.downloadKaraoke() },
                        )
                    }
                }
        }
    }
}
