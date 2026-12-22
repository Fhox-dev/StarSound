/**
 * Iride Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.foundation.shape.CircleShape

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import com.metrolist.music.viewmodels.LyricsMenuViewModel
import com.metrolist.music.viewmodels.LyricsSearchStatus
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import android.text.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.metrolist.music.LocalDatabase
import com.metrolist.music.LocalListenTogetherManager
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.AiProviderKey
import com.metrolist.music.constants.AiSystemPromptKey
import com.metrolist.music.constants.DeeplApiKey
import com.metrolist.music.constants.DeeplFormalityKey
import com.metrolist.music.constants.LyricsClickKey
import com.metrolist.music.constants.LyricsRomanizeAsMainKey
import com.metrolist.music.constants.LyricsRomanizeCyrillicByLineKey
import com.metrolist.music.constants.LyricsRomanizeList
import com.metrolist.music.constants.LyricsRomanizeToggleKey
import com.metrolist.music.constants.LyricsTextPositionKey
import com.metrolist.music.constants.OpenRouterApiKey
import com.metrolist.music.constants.OpenRouterBaseUrlKey
import com.metrolist.music.constants.OpenRouterDefaultBaseUrl
import com.metrolist.music.constants.OpenRouterDefaultModel
import com.metrolist.music.constants.OpenRouterModelKey
import com.metrolist.music.constants.PlayerBackgroundStyle
import com.metrolist.music.constants.PlayerBackgroundStyleKey
import com.metrolist.music.constants.RespectAgentPositioningKey
import com.metrolist.music.constants.ShowIntervalIndicatorKey
import com.metrolist.music.constants.GeminiSetupCompletedKey
import com.metrolist.music.constants.TranslateLanguageKey
import com.metrolist.music.constants.TranslateModeKey
import com.metrolist.music.db.entities.LYRICS_OFFSET_BIAS_MS
import com.metrolist.music.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import com.metrolist.music.lyrics.LyricsEntry
import com.metrolist.music.lyrics.LyricsTranslationHelper
import com.metrolist.music.lyrics.LyricsUtils.findActiveLineIndices
import com.metrolist.music.ui.component.shimmer.ShimmerHost
import com.metrolist.music.ui.component.shimmer.TextPlaceholder
import com.metrolist.music.ui.screens.settings.LyricsPosition
import com.metrolist.music.ui.screens.settings.defaultList
import com.metrolist.music.ui.utils.fadingEdge
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.utils.ComposeToImage
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.LyricsViewModel
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.withFrameMillis
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.metrolist.music.lyrics.LyricsDebugLog

class LyricsPillController {
    var canSelectLyrics by mutableStateOf(false)
    var hasTranslations by mutableStateOf(false)
    var isSelectionModeActive by mutableStateOf(false)
    var isRomanizeActive by mutableStateOf(false)
    var translateAction: () -> Unit = {}
    var selectionAction: () -> Unit = {}
    var romanizeAction: () -> Unit = {}
    var scrollAction: (Int) -> Unit = {}
}

@Composable
private fun LyricsPill(
    icon: Int,
    isActive: Boolean,
    enabled: Boolean = true,
    textButtonColor: Color,
    iconButtonColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (isActive) textButtonColor else Color.Transparent
    val iconTint = if (isActive) iconButtonColor else textButtonColor.copy(alpha = if (enabled) 0.8f else 0.4f)
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, textButtonColor.copy(alpha = if (enabled) 0.35f else 0.2f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(17.dp),
        )
    }
}

private const val LYRICS_ANCHOR_RATIO = 0.22f
private val LYRICS_ITEM_FALLBACK_HEIGHT_DP = 58.dp
private val LYRICS_ITEM_GAP_DP = 14.dp
private val LYRICS_FADE_TOP_DP = 130.dp
private val LYRICS_FADE_BOTTOM_DP = 160.dp
private const val LAST_LINE_TAIL_MS = 10000L
private const val LYRICS_POSITION_DISCONTINUITY_THRESHOLD_MS = 600L
private const val LYRICS_ENTRANCE_DURATION_MS = 480
private const val LYRICS_SEEK_TIMEOUT_MS = 1000L

private data class LyricsLineSeek(
    val positionMs: Long,
    val requestedAt: Long,
    val lineIndex: Int,
    val manualAnchorOffset: Float?,
)

// Once playback passes the last line, the whole block drifts down so that it rests in the
// lower part of the screen instead of hovering at the reading anchor.
private const val END_SETTLE_ANCHOR_RATIO = 0.60f
private const val END_SETTLE_DURATION_MS = 900

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@SuppressLint("UnusedBoxWithConstraintsScope", "StringFormatInvalid")
@Composable
fun ExperimentalLyrics(
    sliderPositionProvider: () -> Long?,
    modifier: Modifier = Modifier,
    showLyrics: Boolean,
    lyricsViewModel: LyricsViewModel = hiltViewModel(),
    onShowOptionsMenu: () -> Unit = {},
    isFullScreen: Boolean = false,
    onExitFullScreen: () -> Unit = {},
    showPills: Boolean = true,
    pillsController: LyricsPillController? = null,
    textScale: Float = 1f,
    singleLineOnly: Boolean = false,
    compactPresentation: Boolean = false,
    fullness: () -> Float = { if (isFullScreen) 1f else 0f },
    morphing: () -> Boolean = { false },
    rubberBandScroll: Boolean = false,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val currentSliderPositionProvider by rememberUpdatedState(sliderPositionProvider)
    val database = LocalDatabase.current
    val density = LocalDensity.current
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val listenTogetherManager = LocalListenTogetherManager.current
    val isGuest = listenTogetherManager?.isInRoom == true && !listenTogetherManager.isHost

    val preferredLyricsTextPosition by rememberEnumPreference(LyricsTextPositionKey, LyricsPosition.LEFT)
    val lyricsTextPosition = preferredLyricsTextPosition
    val changeLyrics by rememberPreference(LyricsClickKey, true)
    val romanizeLyricsList = rememberPreference(LyricsRomanizeList, "")
    val romanizeAsMain by rememberPreference(LyricsRomanizeAsMainKey, false)
    val romanizeCyrillicByLine by rememberPreference(LyricsRomanizeCyrillicByLineKey, false)
    var romanizeEnabled by rememberPreference(LyricsRomanizeToggleKey, false)
    val respectAgentPositioning by rememberPreference(RespectAgentPositioningKey, true)
    val showIntervalIndicator by rememberPreference(ShowIntervalIndicatorKey, true)

    var openRouterApiKey by rememberPreference(OpenRouterApiKey, "")
    val deeplApiKey by rememberPreference(DeeplApiKey, "")
    val aiProvider by rememberPreference(AiProviderKey, "Gemini")
    val openRouterBaseUrl by rememberPreference(OpenRouterBaseUrlKey, OpenRouterDefaultBaseUrl)
    val openRouterModel by rememberPreference(OpenRouterModelKey, OpenRouterDefaultModel)
    var translateLanguage by rememberPreference(TranslateLanguageKey, "en")
    val translateMode by rememberPreference(TranslateModeKey, "Literal")
    val deeplFormality by rememberPreference(DeeplFormalityKey, "default")
    val aiSystemPrompt by rememberPreference(AiSystemPromptKey, "")

    val scope = rememberCoroutineScope()
    val advancedLyricsEffects by rememberPreference(AdvancedLyricsEffectsKey, true)
    val simplifiedMotion = rememberReducedMotion()

    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val translationStatus by LyricsTranslationHelper.status.collectAsState()
    val currentLyricsEntity by playerConnection.currentLyrics.collectAsState(initial = null)
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val lyrics by lyricsViewModel.displayedLyrics.collectAsState()
    val lyricsText = lyrics?.trim()

    val lyricsEntity = currentLyricsEntity

    val lyricsMenuViewModel: LyricsMenuViewModel = hiltViewModel()
    val refetchRequested by lyricsMenuViewModel.refetchRequested.collectAsState()

    val playerBackground by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.BETTER_ANIMATED_GRADIENT
    )

    val enabledLanguages = remember(romanizeLyricsList.value) {
        if (romanizeLyricsList.value.isEmpty()) {
            defaultList
        } else {
            romanizeLyricsList.value.split(",").map { entry ->
                val (lang, checked) = entry.split(":")
                Pair(lang, checked.toBoolean())
            }
        }.filter { it.second }.map { it.first }
    }

    val rawLines by lyricsViewModel.lines.collectAsState()

    // ── TEST AID (flip to false before shipping) ────────────────────────────────────
    // Pads the fetched lyrics with placeholder lines up to 100% of the track duration so
    // the end-of-lyrics behavior (settle-down, no blur) can be observed on any song.
    // TODO(test): set to false once end-of-lyrics is verified on real catalogs.
    val fakeFullLyricsForTesting = false

    var sampledTrackDuration by remember { mutableLongStateOf(0L) }
    if (fakeFullLyricsForTesting) {
        LaunchedEffect(Unit) {
            while (true) {
                sampledTrackDuration = playerConnection.player.duration
                delay(1000)
            }
        }
    }
    val lines = remember(rawLines, sampledTrackDuration, fakeFullLyricsForTesting) {
        if (!fakeFullLyricsForTesting || sampledTrackDuration <= 0L) {
            rawLines
        } else {
            val padded = rawLines.toMutableList()
            val lastIdx = padded.indexOfLast { !it.isBackground }
            val lastEndMs = if (lastIdx >= 0) {
                val entry = padded[lastIdx]
                if (!entry.words.isNullOrEmpty()) {
                    entry.sungEndMs ?: entry.time
                } else {
                    entry.time + LAST_LINE_TAIL_MS
                }
            } else 0L
            var t = maxOf(lastEndMs, 0L)
            var n = 0
            while (t < sampledTrackDuration - 1000L && n < 500) {
                padded.add(LyricsEntry(t, "♪ test ${n + 1}"))
                t += 4000L
                n++
            }
            padded
        }
    }
    val mergedLyricsList by lyricsViewModel.mergedLyricsList.collectAsState()
    val lyricsSearchStatus by lyricsViewModel.lyricsSearchStatus.collectAsState()

    LaunchedEffect(refetchRequested) {
        if (refetchRequested) {
            lyricsMenuViewModel.clearRefetchRequest()
            val metadata = mediaMetadata ?: return@LaunchedEffect
            lyricsViewModel.loadProgressiveLyrics(
                metadata,
                enabledLanguages,
                romanizeCyrillicByLine,
                showIntervalIndicator,
                force = true,
            )
        }
    }

    val isSynced = remember(lyricsText) { !lyricsText.isNullOrEmpty() && lyricsText.startsWith("[") }

    DisposableEffect(Unit) {
        LyricsTranslationHelper.setCompositionActive(true)
        onDispose {
            LyricsTranslationHelper.setCompositionActive(false)
            LyricsTranslationHelper.cancelTranslation()
        }
    }

    LaunchedEffect(lines, lyricsEntity, translateLanguage, translateMode) {
        if (lines.isNotEmpty() && lyricsEntity != null) {
            LyricsTranslationHelper.loadTranslationsFromDatabase(
                lyrics = lines,
                lyricsEntity = lyricsEntity,
                targetLanguage = translateLanguage,
                mode = translateMode
            )
        }
    }

    var showApiSetupDialog by remember { mutableStateOf(false) }
    var showLanguagePickerDialog by remember { mutableStateOf(false) }
    var showDebugOverlay by remember { mutableStateOf(false) }
    var geminiSetupCompleted by rememberPreference(GeminiSetupCompletedKey, false)

    LaunchedEffect(Unit) {
        LyricsTranslationHelper.manualTrigger.collectLatest {
            val effectiveApiKey = if (aiProvider == "DeepL") deeplApiKey else openRouterApiKey
            if (showLyrics && lines.isNotEmpty() && effectiveApiKey.isNotBlank()) {
                LyricsTranslationHelper.translateLyrics(
                    lyrics = lines,
                    targetLanguage = translateLanguage,
                    apiKey = openRouterApiKey,
                    baseUrl = openRouterBaseUrl,
                    model = openRouterModel,
                    mode = translateMode,
                    scope = scope,
                    context = context,
                    provider = aiProvider,
                    deeplApiKey = deeplApiKey,
                    deeplFormality = deeplFormality,
                    useStreaming = true,
                    songId = currentSong?.id ?: "",
                    database = database,
                    systemPrompt = aiSystemPrompt,
                )
            } else if (effectiveApiKey.isBlank()) {
                showApiSetupDialog = true
            }
        }
    }

    LaunchedEffect(translationStatus) {
        if (translationStatus is LyricsTranslationHelper.TranslationStatus.Error) {
            showApiSetupDialog = true
        }
    }

    LaunchedEffect(lines) {
        LyricsTranslationHelper.clearTranslationsTrigger.collectLatest {
            lines.forEach { it.translatedTextFlow.value = null }
        }
    }

    val expressiveAccent = when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.primary
        else -> Color.White
    }

    var activeLineIndices by remember { mutableStateOf(emptySet<Int>()) }
    var scrollTargetIndex by rememberSaveable { mutableIntStateOf(-1) }
    // End-of-lyrics state: once playback passes the final main line, the block settles
    // toward the bottom of the screen and the fade masks are released.
    var lyricsEnded by remember { mutableStateOf(false) }
    val endSettleOffset = remember { Animatable(0f) }

    val lastLyricEndMs = remember(lines) {
        val idx = lines.indexOfLast { !it.isBackground }
        if (idx < 0) null
        else {
            val entry = lines[idx]
            val mainEnd = entry.sungEndMs ?: (entry.time + LAST_LINE_TAIL_MS)
            maxOf(mainEnd, lines.maxOf { it.sungEndMs ?: 0L })
        }
    }
    val lastMainIndex = remember(lines) { lines.indexOfLast { !it.isBackground } }
    val backingVocalOwners = remember(lines) {
        var leadIndex = -1
        IntArray(lines.size) { index ->
            val line = lines[index]
            if (line.isBackground) {
                leadIndex
            } else {
                if (line.text.isNotBlank()) leadIndex = index
                -1
            }
        }
    }
    val hasWordTiming = remember(lines) { lines.any { !it.words.isNullOrEmpty() } }

    var currentPositionState by remember { mutableLongStateOf(0L) }
    val lyricsOffset by rememberUpdatedState(
        if (hasWordTiming) currentSong?.song?.lyricsOffset?.toLong() ?: 0L
        else currentSong?.song?.effectiveLyricsOffset ?: LYRICS_OFFSET_BIAS_MS,
    )
    val readPlaybackPosition = remember { { currentPositionState + lyricsOffset } }
    var deferredCurrentLineIndex by rememberSaveable { mutableIntStateOf(0) }
    val scrollPause = remember { LyricsScrollPause() }
    var pendingLineSeek by remember(mediaMetadata?.id) { mutableStateOf<LyricsLineSeek?>(null) }
    var userManualOffset by remember { mutableFloatStateOf(0f) }
    var offsetAnimationRevision by remember { mutableIntStateOf(0) }
    var playheadReady by remember(mediaMetadata?.id, lyricsText, lines) { mutableStateOf(false) }
    var showProgressDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var showColorPickerDialog by remember { mutableStateOf(false) }
    var shareDialogData by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    var isSelectionModeActive by rememberSaveable { mutableStateOf(false) }
    val selectedIndices = remember { mutableStateListOf<Int>() }
    var showMaxSelectionToast by remember { mutableStateOf(false) }
    val isLyricsProviderShown = lyricsEntity != null && mergedLyricsList.isNotEmpty() && lyricsEntity.provider != "Unknown" && lyricsEntity.provider != "Manual" && !isSelectionModeActive
    var isAutoScrollEnabled by rememberSaveable { mutableStateOf(true) }
    var pillsVisible by remember { mutableStateOf(true) }
    val effectivePillsVisible by remember {
        derivedStateOf {
            if (!showPills && isSelectionModeActive) true else pillsVisible
        }
    }

    val hasTranslations by remember(lines) {
        derivedStateOf {
            lines.any { it.translatedTextFlow.value != null }
        }
    }

    val hasRomanizations by remember(lines) {
        derivedStateOf {
            lines.any { it.romanizedTextFlow.value != null }
        }
    }

    BackHandler(enabled = isSelectionModeActive) {
        isSelectionModeActive = false
        selectedIndices.clear()
    }

    SideEffect {
        if (pillsController != null) {
            pillsController.hasTranslations = hasTranslations
            pillsController.canSelectLyrics = lines.any { it.text.isNotBlank() }
            pillsController.isSelectionModeActive = isSelectionModeActive
            pillsController.isRomanizeActive = romanizeEnabled && hasRomanizations
            pillsController.romanizeAction = { romanizeEnabled = !romanizeEnabled }
            pillsController.translateAction = {
                if (hasTranslations) {
                    lyricsEntity?.let { entity ->
                        val clearedLyrics = LyricsTranslationHelper.clearTranslations(entity)
                        database.query { upsert(clearedLyrics) }
                        LyricsTranslationHelper.triggerClearTranslations()
                    }
                } else {
                    val effectiveApiKey = if (aiProvider == "DeepL") deeplApiKey else openRouterApiKey
                    if (effectiveApiKey.isBlank()) {
                        showApiSetupDialog = true
                    } else {
                        LyricsTranslationHelper.triggerManualTranslation()
                    }
                }
            }
            pillsController.selectionAction = {
                if (isSelectionModeActive) {
                    isSelectionModeActive = false
                    selectedIndices.clear()
                } else if (lines.isNotEmpty()) {
                    isSelectionModeActive = true
                    selectedIndices.clear()
                    val currentLine = deferredCurrentLineIndex.takeIf { it in lines.indices }
                        ?: lines.indexOfFirst { it.text.isNotBlank() }
                    if (currentLine >= 0 && currentLine < lines.size) {
                        selectedIndices.add(currentLine)
                    }
                }
            }
        }
    }

    val maxSelectionLimit = 5
    LaunchedEffect(showMaxSelectionToast) {
        if (showMaxSelectionToast) {
            Toast.makeText(context, context.getString(R.string.max_selection_limit, maxSelectionLimit), Toast.LENGTH_SHORT).show()
            showMaxSelectionToast = false
        }
    }

    LaunchedEffect(mediaMetadata?.id, lyricsText, lines) {
        scrollTargetIndex = -1
        if (!isSynced || lines.isEmpty()) {
            activeLineIndices = emptySet()
            deferredCurrentLineIndex = 0
            lyricsEnded = false
            return@LaunchedEffect
        }

        var lastPosition = playerConnection.player.currentPosition
        var lastSampleTime = SystemClock.elapsedRealtime()

        while (isActive) {
            val now = SystemClock.elapsedRealtime()
            val player = playerConnection.player
            val sliderPosition = currentSliderPositionProvider()
            val isSeeking = sliderPosition != null
            val cast = playerConnection.service.castConnectionHandler?.takeIf { it.isCasting.value }
            val position = sliderPosition ?: cast?.castPosition?.value ?: player.currentPosition
            val isPlaying = cast?.castIsPlaying?.value ?: player.isPlaying
            val expectedAdvance = if (isPlaying) {
                ((now - lastSampleTime) * player.playbackParameters.speed).toLong()
            } else 0L
            val discontinuity = abs(position - lastPosition - expectedAdvance) >
                LYRICS_POSITION_DISCONTINUITY_THRESHOLD_MS
            lastPosition = position
            lastSampleTime = now

            val requestedSeek = pendingLineSeek
            val seekArrived = !isSeeking && requestedSeek != null && abs(position - requestedSeek.positionMs) <= 120L
            if (requestedSeek != null && (isSeeking || seekArrived || now - requestedSeek.requestedAt >= LYRICS_SEEK_TIMEOUT_MS)) {
                pendingLineSeek = null
            }
            val effectivePosition = position + lyricsOffset
            val sungIndices = findActiveLineIndices(lines, effectivePosition)
            val newActiveIndices = sungIndices.toMutableSet()
            for (index in sungIndices) {
                if (lines[index].isBackground) {
                    val mainIndex = backingVocalOwners[index]
                    if (mainIndex >= 0) newActiveIndices.add(mainIndex)
                }
            }

            val moveToPlayhead = !playheadReady || isSeeking || seekArrived || discontinuity
            val sungMainIndex = sungIndices.lastOrNull { !lines[it].isBackground }
            val nextTarget = when {
                sungMainIndex != null -> sungMainIndex
                newActiveIndices.isNotEmpty() ->
                    newActiveIndices.asSequence().filter { !lines[it].isBackground }.maxOrNull()
                        ?: newActiveIndices.maxOrNull() ?: -1
                moveToPlayhead || activeLineIndices.isNotEmpty() ->
                    lines.indexOfFirst { !it.isBackground && it.time > effectivePosition }
                        .takeIf { it >= 0 } ?: lastMainIndex
                else -> scrollTargetIndex
            }
            if (requestedSeek != null && seekArrived && !isSelectionModeActive) {
                val manualAnchorOffset = requestedSeek.manualAnchorOffset
                if (manualAnchorOffset != null && requestedSeek.lineIndex == nextTarget) {
                    // Rebase the rows around the tapped line while keeping it at its current screen position.
                    userManualOffset = manualAnchorOffset
                    offsetAnimationRevision++
                }
                isAutoScrollEnabled = true
            }
            if (nextTarget >= 0 && (moveToPlayhead || nextTarget > scrollTargetIndex)) {
                scrollTargetIndex = nextTarget
                if (isAutoScrollEnabled) deferredCurrentLineIndex = nextTarget
            }

            currentPositionState = position
            lyricsEnded = !isSeeking && effectivePosition > (lastLyricEndMs ?: Long.MAX_VALUE)
            activeLineIndices = newActiveIndices
            playheadReady = true
            if (isPlaying) withFrameMillis { } else delay(80L)
        }
    }

    LaunchedEffect(scrollTargetIndex, isAutoScrollEnabled) {
        if (scrollTargetIndex != -1 && isAutoScrollEnabled) {
            deferredCurrentLineIndex = scrollTargetIndex
        }
    }

    var flingJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    LaunchedEffect(isSelectionModeActive) {
        if (isSelectionModeActive) {
            flingJob?.cancel()
            isAutoScrollEnabled = false
            scrollPause.manualScroll()
        }
    }

    LaunchedEffect(isAutoScrollEnabled, isSelectionModeActive) {
        if (!isAutoScrollEnabled && !isSelectionModeActive) {
            var anchorLineIndex = activeLineIndices
                .filter { lines.getOrNull(it)?.isBackground == false }.maxOrNull()
            snapshotFlow { activeLineIndices }
                .collectLatest { newActiveIndices ->
                    val maxMainIndex = newActiveIndices
                        .filter { lines.getOrNull(it)?.isBackground == false }
                        .maxOrNull() ?: return@collectLatest
                    val lineChanged = maxMainIndex != anchorLineIndex
                    anchorLineIndex = maxMainIndex
                    if (lineChanged && scrollPause.canResume()) {
                        flingJob?.cancel()
                        isAutoScrollEnabled = true
                    }
                }
        }
    }

    // Scroll state is reset only when the song changes: progressive tier upgrades
    // (plain → line → word) replace the text mid-song and must not interrupt playback
    // tracking, otherwise the lyrics would lose their constant progression.
    LaunchedEffect(mediaMetadata?.id) {
        isAutoScrollEnabled = true
        userManualOffset = 0f
        isSelectionModeActive = false
        selectedIndices.clear()
        pillsVisible = true
    }

    LaunchedEffect(isAutoScrollEnabled) {
        if (isAutoScrollEnabled) pillsVisible = true
    }

    // The host owns fullscreen sizing and keeps these controls outside the lyric viewport.
    LaunchedEffect(isFullScreen) {
        pillsVisible = !isFullScreen
    }

    val velocityTracker = remember { VelocityTracker() }
    val decayAnimSpec = remember { exponentialDecay<Float>(frictionMultiplier = 1.8f) }
    val itemHeights = remember(mediaMetadata?.id) { mutableStateMapOf<Int, Int>() }
    LaunchedEffect(mergedLyricsList.size) {
        val currentSize = mergedLyricsList.size
        itemHeights.keys.toList().forEach { key -> if (key >= currentSize) itemHeights.remove(key) }
    }
    var isInitialLayout by remember(mediaMetadata?.id, isSynced) { mutableStateOf(isSynced) }
    val entrance = remember(showLyrics) { Animatable(if (showLyrics) 0f else 1f) }
    var entranceAnchor by remember(showLyrics) { mutableIntStateOf(0) }

    val latestMergedLyricsList by rememberUpdatedState(mergedLyricsList)
    val activeListIndex by remember {
        derivedStateOf {
            latestMergedLyricsList.indexOfFirst {
                (it is LyricsListItem.Line && it.index == deferredCurrentLineIndex) ||
                        (it is LyricsListItem.Indicator && it.afterLineIndex == deferredCurrentLineIndex)
            }.coerceAtLeast(0)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(showLyrics) {
        val activity = context as? Activity
        if (showLyrics) activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    BoxWithConstraints(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 12.dp)
            .pointerInput("debugToggle") {
                detectTapGestures(onLongPress = { showDebugOverlay = !showDebugOverlay })
            }
    ) {
        val maxHeightPx = constraints.maxHeight.toFloat()
        val visualFullness = fullness().coerceIn(0f, 1f)
        val anchorY = maxHeightPx * LYRICS_ANCHOR_RATIO

        // End-of-lyrics settle: drift the whole block toward the lower part of the screen
        // once the final line has been sung, and release it again on seek back.
        val endSettleTargetPx = if (singleLineOnly || compactPresentation) 0f else (maxHeightPx * END_SETTLE_ANCHOR_RATIO - anchorY).coerceAtLeast(0f)
        LaunchedEffect(lyricsEnded, endSettleTargetPx) {
            endSettleOffset.animateTo(
                if (lyricsEnded) endSettleTargetPx else 0f,
                if (simplifiedMotion) snap() else tween(END_SETTLE_DURATION_MS, easing = FastOutSlowInEasing),
            )
        }

        val lineHeightPx = with(density) { LYRICS_ITEM_FALLBACK_HEIGHT_DP.toPx() }
        val indicatorHeightPx = with(density) { 72.dp.toPx() }
        val constraintLineHeightPx = with(density) { 120.dp.toPx() }

        val measuredHeights = itemHeights.toMap()
        val positions = remember(measuredHeights, activeListIndex, mergedLyricsList) {
            val map = mutableMapOf<Int, Float>()
            if (activeListIndex == -1 || mergedLyricsList.isEmpty()) return@remember map

            map[activeListIndex] = 0f
            var currentY = 0f
            for (i in activeListIndex - 1 downTo 0) {
                val item = mergedLyricsList[i]
                val height = measuredHeights[i]?.toFloat() ?: (if (item is LyricsListItem.Indicator) indicatorHeightPx else lineHeightPx)
                val noGap = (item as? LyricsListItem.Line)?.entry?.isBackground == true || item is LyricsListItem.Indicator
                currentY -= (height + if (noGap) 0f else with(density) { LYRICS_ITEM_GAP_DP.toPx() })
                map[i] = currentY
            }
            currentY = 0f
            for (i in activeListIndex until mergedLyricsList.size - 1) {
                val currentItem = mergedLyricsList[i]
                val nextItem = mergedLyricsList[i + 1]
                val height = measuredHeights[i]?.toFloat() ?: (if (currentItem is LyricsListItem.Indicator) indicatorHeightPx else lineHeightPx)
                val nextNoGap = (nextItem as? LyricsListItem.Line)?.entry?.isBackground == true || nextItem is LyricsListItem.Indicator
                currentY += (height + if (nextNoGap) 0f else with(density) { LYRICS_ITEM_GAP_DP.toPx() })
                map[i + 1] = currentY
            }
            map
        }

        val minOffset = remember(itemHeights.toMap(), mergedLyricsList, activeListIndex, anchorY) {
            if (mergedLyricsList.isEmpty() || activeListIndex == -1) return@remember 0f
            val totalBelow = (activeListIndex until mergedLyricsList.size - 1).sumOf { i ->
                val currentItem = mergedLyricsList[i]
                val nextItem = mergedLyricsList[i + 1]
                val height = itemHeights[i]?.toFloat() ?: (if (currentItem is LyricsListItem.Indicator) indicatorHeightPx else constraintLineHeightPx)
                val nextNoGap = (nextItem as? LyricsListItem.Line)?.entry?.isBackground == true || nextItem is LyricsListItem.Indicator
                (height + if (nextNoGap) 0f else with(density) { LYRICS_ITEM_GAP_DP.toPx() }).toDouble()
            }.toFloat()
            val lastItem = mergedLyricsList.last()
            val lastHeight = itemHeights[mergedLyricsList.size - 1]?.toFloat() ?: (if (lastItem is LyricsListItem.Indicator) indicatorHeightPx else constraintLineHeightPx)
            with(density) { 100.dp.toPx() } - anchorY - totalBelow - lastHeight
        }

        val maxOffset = remember(itemHeights.toMap(), mergedLyricsList, activeListIndex, maxHeightPx, anchorY) {
            if (mergedLyricsList.isEmpty() || activeListIndex == -1) return@remember 0f
            val totalAbove = (0 until activeListIndex).sumOf { i ->
                val item = mergedLyricsList[i]
                val height = itemHeights[i]?.toFloat() ?: (if (item is LyricsListItem.Indicator) indicatorHeightPx else constraintLineHeightPx)
                val noGap = (item as? LyricsListItem.Line)?.entry?.isBackground == true || item is LyricsListItem.Indicator
                (height + if (noGap) 0f else with(density) { LYRICS_ITEM_GAP_DP.toPx() }).toDouble()
            }.toFloat()
            maxHeightPx - with(density) { 150.dp.toPx() } - anchorY + totalAbove
        }

        val constraintBuffer = with(density) { 1000.dp.toPx() }
        val safeMinOffset = minOf(minOffset, maxOffset - maxHeightPx) - constraintBuffer
        val safeMaxOffset = maxOf(maxOffset, 0f) + constraintBuffer
        val scrollBounds by rememberUpdatedState(
            if (rubberBandScroll) {
                val firstLineOffset = -positions.getOrDefault(0, 0f)
                val lastLineOffset = -positions.getOrDefault(mergedLyricsList.lastIndex, 0f)
                lastLineOffset..firstLineOffset
            } else {
                safeMinOffset..safeMaxOffset
            },
        )
        val visibleLyricsItems = remember(
            activeListIndex,
            positions,
            userManualOffset,
            endSettleOffset.value,
            maxHeightPx,
            anchorY,
            itemHeights.toMap(),
            mergedLyricsList,
        ) {
            val overscan = maxHeightPx * 0.5f
            buildSet {
                mergedLyricsList.forEachIndexed { index, item ->
                    val relativeOffset = positions.getOrDefault(
                        index,
                        (index - activeListIndex) * lineHeightPx,
                    )
                    val top = anchorY + relativeOffset + userManualOffset + endSettleOffset.value
                    val height = itemHeights[index]?.toFloat()
                        ?: if (item is LyricsListItem.Indicator) indicatorHeightPx else lineHeightPx
                    if (top + height >= -overscan && top <= maxHeightPx + overscan) add(index)
                }
            }
        }

        SideEffect {
            pillsController?.scrollAction = { direction ->
                val lineIndices = mergedLyricsList.indices.filter { mergedLyricsList[it] is LyricsListItem.Line }
                val nearest = lineIndices.indices.minByOrNull { index ->
                    abs(positions.getOrDefault(lineIndices[index], 0f) + userManualOffset)
                }
                if (nearest != null) {
                    val target = lineIndices[(nearest + direction).coerceIn(lineIndices.indices)]
                    val offset = -positions.getOrDefault(target, 0f)
                    flingJob?.cancel()
                    isAutoScrollEnabled = false
                    scrollPause.manualScroll()
                    flingJob = scope.launch {
                        AnimationState(initialValue = userManualOffset).animateTo(
                            offset.coerceIn(scrollBounds), tween(220, easing = FastOutSlowInEasing),
                        ) { userManualOffset = value }
                    }
                }
            }
        }

        LaunchedEffect(isAutoScrollEnabled, lines) {
            if (isAutoScrollEnabled) {
                val start = userManualOffset
                if (simplifiedMotion || abs(start) < 1f) {
                    userManualOffset = 0f
                    return@LaunchedEffect
                }
                val anim = Animatable(start)
                var lastValue = start
                anim.animateTo(0f, tween((abs(start) / 4f).toInt().coerceIn(200, 600), easing = FastOutSlowInEasing)) {
                    userManualOffset += (value - lastValue)
                    lastValue = value
                }
                userManualOffset = 0f
            }
        }

        LaunchedEffect(mediaMetadata?.id, lines, isInitialLayout) {
            if (isInitialLayout) {
                snapshotFlow { playheadReady && itemHeights.containsKey(activeListIndex) }.first { it }
                isInitialLayout = false
            }
        }

        LyricsTranslationHeader(
            status = translationStatus,
            modifier = Modifier.align(Alignment.TopCenter).zIndex(5f).padding(top = 56.dp)
        )

        val iconButtonColor = when (playerBackground) {
            PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.onPrimary
            else -> Color.Black
        }

        AnimatedVisibility(
            visible = effectivePillsVisible && (!isFullScreen || isSelectionModeActive),
            enter = if (simplifiedMotion) EnterTransition.None else slideInVertically { -it } + fadeIn(),
            exit = if (simplifiedMotion) ExitTransition.None else slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(3f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top))
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp)
            ) {
                Spacer(Modifier.fillMaxHeight(0.10f))

                if (showPills) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp, horizontal = 12.dp)
                    ) {
                        LyricsPill(
                            icon = R.drawable.more_vert,
                            isActive = false,
                            textButtonColor = expressiveAccent,
                            iconButtonColor = iconButtonColor,
                            modifier = Modifier.weight(1f).observeSongMenuAnchor(LocalMenuState.current),
                            onClick = onShowOptionsMenu,
                        )
                        LyricsPill(
                            icon = R.drawable.translate,
                            isActive = hasTranslations,
                            textButtonColor = expressiveAccent,
                            iconButtonColor = iconButtonColor,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (hasTranslations) {
                                    lyricsEntity?.let { entity ->
                                        val clearedLyrics = LyricsTranslationHelper.clearTranslations(entity)
                                        database.query { upsert(clearedLyrics) }
                                        LyricsTranslationHelper.triggerClearTranslations()
                                    }
                                } else {
                                    val effectiveApiKey = if (aiProvider == "DeepL") deeplApiKey else openRouterApiKey
                                    if (effectiveApiKey.isBlank()) {
                                        showApiSetupDialog = true
                                    } else {
                                        LyricsTranslationHelper.triggerManualTranslation()
                                    }
                                }
                            },
                        )
                        LyricsPill(
                            icon = R.drawable.lyrics,
                            isActive = isSelectionModeActive,
                            textButtonColor = expressiveAccent,
                            iconButtonColor = iconButtonColor,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (isSelectionModeActive) {
                                    isSelectionModeActive = false
                                    selectedIndices.clear()
                                } else if (lines.isNotEmpty()) {
                                    isSelectionModeActive = true
                                    selectedIndices.clear()
                                    val currentLine = deferredCurrentLineIndex
                                    if (currentLine >= 0 && currentLine < lines.size) {
                                        selectedIndices.add(currentLine)
                                    }
                                }
                            },
                        )
                    }
                }

                val anySelected = selectedIndices.isNotEmpty()
                if (showPills) {
                    AnimatedVisibility(
                        visible = !isAutoScrollEnabled && isSynced && !isSelectionModeActive,
                        enter = if (simplifiedMotion) EnterTransition.None else slideInVertically { -it } + fadeIn(),
                        exit = if (simplifiedMotion) ExitTransition.None else slideOutVertically { -it } + fadeOut(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(42.dp)
                                    .clip(CircleShape)
                                    .background(Color.Transparent)
                                    .border(1.dp, expressiveAccent.copy(alpha = 0.35f), CircleShape)
                                    .clickable {
                                        flingJob?.cancel()
                                        var target = scrollTargetIndex
                                        if (target == -1) {
                                            target = findActiveLineIndices(lines, readPlaybackPosition()).maxOrNull() ?: -1
                                        }
                                        if (target != -1) {
                                            userManualOffset = 0f
                                            deferredCurrentLineIndex = target
                                            scrollTargetIndex = target
                                            isAutoScrollEnabled = true
                                        }
                                    }
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.sync),
                                        contentDescription = null,
                                        tint = expressiveAccent.copy(alpha = 0.8f),
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.auto_scroll),
                                        color = expressiveAccent.copy(alpha = 0.8f),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }
                }

                StarSoundFolioActionReveal(visible = isSelectionModeActive) {
                    StarSoundFolioFrostedButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        enabled = anySelected,
                        onClick = {
                            val text = selectedIndices.sorted().mapNotNull { lines.getOrNull(it)?.text }.joinToString("\n")
                            if (text.isNotBlank()) {
                                shareDialogData = Triple(text, mediaMetadata?.title ?: "", mediaMetadata?.artists?.joinToString { it.name } ?: "")
                                showShareDialog = true
                            }
                            isSelectionModeActive = false
                            selectedIndices.clear()
                        },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.arrow_upward),
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = stringResource(R.string.share_as_image),
                            )
                        }
                    }
                }
            }
        }

        val lyricsVisible = lyricsText != null && lyricsText != LYRICS_NOT_FOUND
        val lyricsContentReady = lyricsVisible && mergedLyricsList.isNotEmpty()
        LaunchedEffect(showLyrics, lyricsContentReady, isInitialLayout, simplifiedMotion) {
            if (showLyrics && lyricsContentReady && !isInitialLayout && entrance.value < 1f) {
                entranceAnchor = activeListIndex
                if (simplifiedMotion) entrance.snapTo(1f)
                else entrance.animateTo(1f, tween(LYRICS_ENTRANCE_DURATION_MS, easing = LinearEasing))
            }
        }
        // Fade masks collapse smoothly once the lyrics have finished so the resting text
        // stays crisp instead of dissolving into the background.
        val baseTopFade = if (showPills && pillsVisible && !isFullScreen) 200.dp else 80.dp
        val fadeTop by animateDpAsState(
            targetValue = if (lyricsEnded) 1.dp else baseTopFade,
            animationSpec = if (simplifiedMotion) snap() else tween(END_SETTLE_DURATION_MS),
            label = "lyricsFadeTop",
        )
        val fadeBottom by animateDpAsState(
            targetValue = if (lyricsEnded) 1.dp else 40.dp,
            animationSpec = if (simplifiedMotion) snap() else tween(END_SETTLE_DURATION_MS),
            label = "lyricsFadeBottom",
        )

        if (lyricsContentReady) {
            val layoutMorphing = morphing()
            val entranceLift = maxHeightPx * 0.50f
            val rubberBandModifier = if (rubberBandScroll) {
                val scrollState = rememberScrollableState { delta ->
                    pendingLineSeek = null
                    flingJob?.cancel()
                    isAutoScrollEnabled = false
                    scrollPause.manualScroll()
                    val start = userManualOffset.coerceIn(scrollBounds)
                    userManualOffset = (start + delta).coerceIn(scrollBounds)
                    userManualOffset - start
                }
                Modifier.starSoundFolioGestures(scrollState).scrollable(
                    state = scrollState,
                    orientation = Orientation.Vertical,
                    overscrollEffect = null,
                    enabled = !isInitialLayout,
                )
            } else Modifier
            Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
            Layout(
                modifier = Modifier
                    .fillMaxSize()
                    .fadingEdge(top = fadeTop, bottom = fadeBottom)
                    .clipToBounds()
                    .trackLyricsTouch(scrollPause)
                    .then(if (rubberBandScroll) rubberBandModifier else Modifier.pointerInput(mediaMetadata?.id, isSynced) {
                        var dragging = false
                        detectVerticalDragGestures(
                            onDragStart = {
                                dragging = !isInitialLayout
                                if (dragging) {
                                    pendingLineSeek = null
                                    flingJob?.cancel()
                                    velocityTracker.resetTracking()
                                    isAutoScrollEnabled = false
                                    scrollPause.manualScroll()
                                }
                            },
                            onVerticalDrag = { change, dy ->
                                if (dragging) {
                                    if (dy < -8f) pillsVisible = false
                                    else if (dy > 8f) pillsVisible = true
                                    userManualOffset = (userManualOffset + dy).coerceIn(scrollBounds)
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                }
                            },
                            onDragEnd = {
                                if (dragging) {
                                    val velocity = velocityTracker.calculateVelocity().y
                                    flingJob = scope.launch {
                                        AnimationState(initialValue = userManualOffset, initialVelocity = velocity)
                                            .animateDecay(decayAnimSpec) {
                                                val clamped = value.coerceIn(scrollBounds)
                                                userManualOffset = clamped
                                                if (value != clamped) cancelAnimation()
                                            }
                                    }
                                }
                                dragging = false
                            },
                            onDragCancel = { dragging = false },
                        )
                    }),
                content = {
                val lyricsOffsetVal = lyricsOffset

                mergedLyricsList.forEachIndexed { listIndex, listItem ->
                    if (listIndex in visibleLyricsItems) key(listItem) {
                        val distance = listIndex - activeListIndex
                        val compactOpacity by animateFloatAsState(
                            targetValue = if (!singleLineOnly || !isSynced ||
                                listIndex == activeListIndex || isSelectionModeActive) 1f else 0f,
                            animationSpec = if (simplifiedMotion) snap() else tween(350),
                            label = "compactLyricOpacity_$listIndex",
                        )
                        val targetOffset = anchorY + positions.getOrDefault(listIndex, (listIndex - activeListIndex) * lineHeightPx)
                        val animatedOffset by key(offsetAnimationRevision) {
                            animateFloatAsState(
                                targetValue = targetOffset,
                                animationSpec = if (simplifiedMotion || isInitialLayout || layoutMorphing) snap()
                                else tween(
                                    durationMillis = if (isFullScreen) 520 else 570,
                                    delayMillis = if (isFullScreen) (distance * 42).coerceIn(0, 250)
                                        else (abs(distance) * 18).coerceAtMost(140),
                                    easing = FastOutSlowInEasing,
                                ),
                                label = "lyricStaggeredOffset_$listIndex"
                            )
                        }
                        val lineOpacity = if (compactPresentation && isSynced &&
                            listIndex != activeListIndex && !isSelectionModeActive) fullness() else compactOpacity
                        Box(
                            modifier = Modifier.fillMaxWidth().layoutId(listIndex)
                                .graphicsLayer {
                                    val delay = ((listIndex - entranceAnchor).coerceIn(0, 5)) * 0.045f
                                    val progress = if (!showLyrics || (simplifiedMotion && !isInitialLayout)) 1f
                                        else ((entrance.value - delay) / (1f - delay)).coerceIn(0f, 1f)
                                    val eased = FastOutSlowInEasing.transform(progress)
                                    alpha = lineOpacity * eased
                                    val lineOffset = if (layoutMorphing) targetOffset else animatedOffset
                                    translationY = lineOffset + userManualOffset + endSettleOffset.value +
                                        entranceLift * (1f - eased)
                                }
                        ) {
                            when (listItem) {
                                is LyricsListItem.Indicator -> {
                                    val visible = currentPositionState > listItem.gapStartMs && currentPositionState < listItem.gapEndMs - 650L
                                    IntervalIndicator(
                                        listItem.gapStartMs,
                                        listItem.gapEndMs - 650L,
                                        currentPositionState,
                                        visible,
                                        expressiveAccent,
                                        Modifier.fillMaxWidth()
                                            .onSizeChanged { itemHeights[listIndex] = it.height }
                                            .padding(horizontal = 32.dp)
                                            .wrapContentWidth(
                                                when (lyricsTextPosition) {
                                                    LyricsPosition.CENTER -> Alignment.CenterHorizontally
                                                    LyricsPosition.RIGHT -> Alignment.End
                                                    else -> Alignment.Start
                                                }
                                            )
                                    )
                                }
                                is LyricsListItem.Line -> {
                                    val index = listItem.index
                                    val item = listItem.entry
                                    val isActiveLine = activeLineIndices.contains(index)
                                    val pairedMainLineIndex = backingVocalOwners.getOrElse(index) { -1 }
                                    val mainTime = lines.getOrNull(pairedMainLineIndex)?.time
                                    val isInGapWithMain = if (mainTime != null) {
                                        val inGap by remember(mainTime, item.time, readPlaybackPosition) {
                                            derivedStateOf { readPlaybackPosition() in mainTime until item.time }
                                        }
                                        inGap
                                    } else false
                                    val bgVisible = item.isBackground && (
                                        !isSynced || !isAutoScrollEnabled || isActiveLine ||
                                            pairedMainLineIndex in activeLineIndices || isInGapWithMain
                                        )
                                    LyricsLine(
                                        index = index,
                                        item = item,
                                        isSynced = isSynced,
                                        isActiveLine = isActiveLine,
                                        bgVisible = bgVisible,
                                        isSelected = selectedIndices.contains(index),
                                        isSelectionModeActive = isSelectionModeActive,
                                        playbackPosition = readPlaybackPosition,
                                        // Font follows the panel↔fullscreen morph: the
                                        // container is the frame itself, so text always
                                        // lives inside it — no cross-surface math.
                                        lyricsTextSize = 34f * textScale * (0.85f + 0.15f * visualFullness),
                                        lyricsLineSpacing = 1.12f,
                                        expressiveAccent = expressiveAccent,
                                        lyricsTextPosition = lyricsTextPosition,
                                        respectAgentPositioning = respectAgentPositioning,
                                        isAutoScrollEnabled = isAutoScrollEnabled,
                                        displayedCurrentLineIndex = deferredCurrentLineIndex,
                                        romanizeAsMain = romanizeAsMain && romanizeEnabled,
                                        enabledLanguages = enabledLanguages,
                                        romanizeLyrics = (currentSong?.romanizeLyrics ?: true) && romanizeEnabled,
                                        lyricsBlurEnabled = advancedLyricsEffects,
                                        inactiveLyricsAlphaMultiplier = if (pillsController != null) 1.2f else 1f,
                                        simplifiedMotion = simplifiedMotion,
                                        providerText = if (isLyricsProviderShown && index == lastMainIndex) {
                                            stringResource(R.string.lyrics_from_provider, lyricsEntity?.provider.orEmpty())
                                        } else null,
                                        onSizeChanged = { itemHeights[listIndex] = it },
                                        onClick = {
                                            if (isSelectionModeActive) {
                                                if (selectedIndices.contains(index)) {
                                                    selectedIndices.remove(index)
                                                    if (selectedIndices.isEmpty()) isSelectionModeActive = false
                                                } else if (selectedIndices.size < maxSelectionLimit) {
                                                    selectedIndices.add(index)
                                                } else {
                                                    showMaxSelectionToast = true
                                                }
                                            } else if (isSynced && changeLyrics && !isGuest) {
                                                val seekPosition = (item.time - lyricsOffsetVal).coerceAtLeast(0L)
                                                val manualAnchorOffset = if (isAutoScrollEnabled) null
                                                    else userManualOffset + positions.getOrDefault(listIndex, 0f)
                                                pendingLineSeek = LyricsLineSeek(
                                                    seekPosition,
                                                    SystemClock.elapsedRealtime(),
                                                    index,
                                                    manualAnchorOffset,
                                                )
                                                flingJob?.cancel()
                                                playerConnection.seekTo(seekPosition)
                                            }
                                        },
                                        onLongClick = {
                                            if (!isSelectionModeActive) {
                                                isSelectionModeActive = true
                                                selectedIndices.add(index)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                },
            ) { measurables, constraints ->
                val rowConstraints = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
                val rows = measurables.map { (it.layoutId as Int) to it.measure(rowConstraints) }
                layout(constraints.maxWidth, constraints.maxHeight) {
                    if (pillsController == null || activeListIndex < 0) {
                        rows.forEach { (_, row) -> row.placeRelative(0, 0) }
                    } else {
                        // The scroll targets use cached heights. Correct for rows that rewrapped
                        // in this measure pass before drawing any of them at the new size.
                        var correction = 0f
                        for ((index, row) in rows.asReversed()) {
                            if (index >= activeListIndex) continue
                            val fallback = if (mergedLyricsList.getOrNull(index) is LyricsListItem.Indicator) indicatorHeightPx else lineHeightPx
                            correction -= row.height - (measuredHeights[index]?.toFloat() ?: fallback)
                            row.placeRelative(0, correction.roundToInt())
                        }
                        correction = 0f
                        for ((index, row) in rows) {
                            if (index < activeListIndex) continue
                            row.placeRelative(0, correction.roundToInt())
                            val fallback = if (mergedLyricsList.getOrNull(index) is LyricsListItem.Indicator) indicatorHeightPx else lineHeightPx
                            correction += row.height - (measuredHeights[index]?.toFloat() ?: fallback)
                        }
                    }
                }
            }
            }
        } else if (lyricsVisible) {
            Column(modifier = Modifier.padding(top = 160.dp)) {
                ShimmerHost {
                    repeat(10) {
                        Box(
                            contentAlignment = when (lyricsTextPosition) {
                                LyricsPosition.LEFT -> Alignment.CenterStart
                                LyricsPosition.CENTER -> Alignment.Center
                                else -> Alignment.CenterEnd
                            },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp)
                        ) { TextPlaceholder() }
                    }
                }
            }
        } else {
            when (lyricsSearchStatus) {
                LyricsSearchStatus.NotFoundFinal -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.lyrics_not_found),
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.alpha(0.5f)
                        )
                    }
                }
                LyricsSearchStatus.NotFoundTemporary -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.lyrics_not_found),
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.alpha(0.35f)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.lyrics_searching),
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.alpha(0.25f)
                            )
                        }
                    }
                }
                else -> {
                    Column(modifier = Modifier.padding(top = 160.dp)) {
                        ShimmerHost {
                            repeat(10) {
                                Box(
                                    contentAlignment = when (lyricsTextPosition) {
                                        LyricsPosition.LEFT -> Alignment.CenterStart
                                        LyricsPosition.CENTER -> Alignment.Center
                                        else -> Alignment.CenterEnd
                                    },
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp)
                                ) { TextPlaceholder() }
                            }
                        }
                    }
                }
            }
        }

        if (showProgressDialog) {
            StarSoundFolioDialog(onDismissRequest = {}, backGestureEnabled = false) {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Box(Modifier.padding(32.dp)) {
                        Text(stringResource(R.string.generating_image_please_wait))
                    }
                }
            }
        }

        if (showShareDialog && shareDialogData != null) {
            val (txt, title, arts) = shareDialogData!!
            LyricsShareDialog(
                txt = txt,
                title = title,
                arts = arts,
                songId = mediaMetadata?.id ?: "",
                onDismiss = { showShareDialog = false },
                onShareAsImage = {
                    showShareDialog = false
                    showColorPickerDialog = true
                }
            )
        }

        if (showColorPickerDialog && shareDialogData != null) {
            val (txt, title, arts) = shareDialogData!!

            suspend fun renderLyricsImage(
                bgColor: Color,
                textColor: Color,
                secTextColor: Color,
                style: LyricsBackgroundStyle,
            ) = ComposeToImage.createLyricsImage(
                context,
                mediaMetadata?.thumbnailUrl,
                title,
                arts,
                txt,
                configuration.screenWidthDp * density.density.toInt(),
                configuration.screenHeightDp * density.density.toInt(),
                bgColor.toArgb(),
                style,
                textColor.toArgb(),
                secTextColor.toArgb(),
                when (lyricsTextPosition) {
                    LyricsPosition.LEFT -> Layout.Alignment.ALIGN_NORMAL
                    LyricsPosition.CENTER -> Layout.Alignment.ALIGN_CENTER
                    else -> Layout.Alignment.ALIGN_OPPOSITE
                }
            )

            LyricsColorPickerDialog(
                txt = txt,
                title = title,
                arts = arts,
                thumbnailUrl = mediaMetadata?.thumbnailUrl,
                lyricsTextPosition = lyricsTextPosition,
                onDismiss = { showColorPickerDialog = false },
                onShare = { bgColor, textColor, secTextColor, style ->
                    showColorPickerDialog = false
                    showProgressDialog = true
                    scope.launch {
                        try {
                            val image = renderLyricsImage(bgColor, textColor, secTextColor, style)
                            val uri = ComposeToImage.saveBitmapAsFile(context, image, "lyrics${System.currentTimeMillis()}")
                            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }, context.getString(R.string.share_lyrics)))
                        } catch (e: Exception) {
                            Toast.makeText(context, context.getString(R.string.failed_to_create_image, e.message.orEmpty()), Toast.LENGTH_SHORT).show()
                        } finally {
                            showProgressDialog = false
                        }
                    }
                },
                onCopyAsImage = { bgColor, textColor, secTextColor, style ->
                    showColorPickerDialog = false
                    showProgressDialog = true
                    scope.launch {
                        try {
                            val image = renderLyricsImage(bgColor, textColor, secTextColor, style)
                            val uri = ComposeToImage.saveBitmapAsFile(context, image, "lyrics${System.currentTimeMillis()}")
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newUri(context.contentResolver, "Lyrics image", uri))
                            Toast.makeText(context, context.getString(R.string.copied), Toast.LENGTH_SHORT).show()
                        } catch (e: Exception) {
                            Toast.makeText(context, context.getString(R.string.failed_to_create_image, e.message.orEmpty()), Toast.LENGTH_SHORT).show()
                        } finally {
                            showProgressDialog = false
                        }
                    }
                }
            )
        }

        if (showApiSetupDialog) {
            if (aiProvider == "Gemini") {
                GeminiSetupDialog(
                    currentApiKey = openRouterApiKey,
                    currentLanguage = translateLanguage,
                    onDismiss = {
                        showApiSetupDialog = false
                        LyricsTranslationHelper.clearErrorStatus()
                    },
                    onSave = { key: String ->
                        openRouterApiKey = key
                    },
                    onLanguageSelected = { lang: String ->
                        translateLanguage = lang
                    },
                    onSetupCompleted = {
                        geminiSetupCompleted = true
                        showApiSetupDialog = false
                        LyricsTranslationHelper.clearErrorStatus()
                        LyricsTranslationHelper.triggerManualTranslation()
                    },
                )
            } else {
                LyricsApiSetupDialog(
                    provider = aiProvider,
                    currentApiKey = openRouterApiKey,
                    currentLanguage = translateLanguage,
                    onDismiss = {
                        showApiSetupDialog = false
                        LyricsTranslationHelper.clearErrorStatus()
                    },
                    onSave = { key ->
                        openRouterApiKey = key
                    },
                    onLanguageSelected = { lang ->
                        translateLanguage = lang
                    },
                    onSetupCompleted = {
                        showApiSetupDialog = false
                        LyricsTranslationHelper.clearErrorStatus()
                        LyricsTranslationHelper.triggerManualTranslation()
                    },
                )
            }
        }

        if (showLanguagePickerDialog) {
            LyricsLanguagePickerDialog(
                currentLanguage = translateLanguage,
                onDismiss = { showLanguagePickerDialog = false },
                onConfirm = { selectedLanguage ->
                    translateLanguage = selectedLanguage
                    showLanguagePickerDialog = false
                    LyricsTranslationHelper.triggerManualTranslation()
                }
            )
        }

        if (LyricsDebugLog.ENABLED && showDebugOverlay) {
            val debugEntries by LyricsDebugLog.entries.collectAsStateWithLifecycle()
            if (debugEntries.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .background(Color.Black.copy(alpha = 0.82f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .zIndex(100f)
                ) {
                    LazyColumn(
                        reverseLayout = true,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(debugEntries.asReversed()) { entry ->
                            val relTime = if (debugEntries.isNotEmpty())
                                "+${entry.timeMs - debugEntries.first().timeMs}ms"
                            else ""
                            Text(
                                text = "$relTime  ${entry.message}",
                                fontSize = 9.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                color = when {
                                    entry.message.startsWith("SUCCESS") -> Color(0xFF66FF66)
                                    entry.message.startsWith("FAIL") || entry.message.startsWith("EXCEPTION") -> Color(0xFFFF6666)
                                    entry.message.startsWith("TIMEOUT") -> Color(0xFFFFAA00)
                                    entry.message.startsWith("EMIT") -> Color(0xFF66CCFF)
                                    entry.message.startsWith("SKIP") -> Color(0xFFAAAAAA)
                                    entry.message.startsWith("START") -> Color(0xFFFFFFFF)
                                    else -> Color(0xFFCCCCCC)
                                },
                                lineHeight = 11.sp,
                                modifier = Modifier.padding(vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
