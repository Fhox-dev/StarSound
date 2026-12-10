@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package com.metrolist.music.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutBoundsHolder
import androidx.compose.ui.layout.layoutBounds
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.media3.common.PlaybackException
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.metrolist.music.R
import com.metrolist.music.constants.ListThumbnailSize
import com.metrolist.music.constants.PlayerBackgroundStyle
import com.metrolist.music.db.entities.LYRICS_OFFSET_BIAS_MS
import com.metrolist.music.lyrics.LyricsEntry
import com.metrolist.music.lyrics.BetterLyricsSillabaProvider
import com.metrolist.music.lyrics.LyricsUtils
import com.metrolist.music.ui.component.AlbumSleeve
import com.metrolist.music.ui.component.IrideFolioContextMenu
import com.metrolist.music.ui.component.ItemThumbnail
import com.metrolist.music.ui.component.ListItem
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.LyricsLine
import com.metrolist.music.ui.component.Material3MenuItemData
import com.metrolist.music.ui.component.SongMenuIconButton
import com.metrolist.music.ui.component.SwipeToSongBox
import com.metrolist.music.ui.component.TopScreenGradientBackground
import com.metrolist.music.ui.component.TrackOverflowIcon
import com.metrolist.music.ui.component.VinylPeekDisc
import com.metrolist.music.ui.component.irideFolioCombinedClickable
import com.metrolist.music.ui.component.limitArtworkLuminance
import com.metrolist.music.ui.component.lyricsStaggeredScrollSpec
import com.metrolist.music.ui.component.FolioEffect
import com.metrolist.music.ui.component.rememberSimplifiedFolioEffect
import com.metrolist.music.ui.player.IrideMp3BackgroundColor
import com.metrolist.music.ui.player.Mp3LyricsBackground
import com.metrolist.music.ui.screens.settings.LyricsPosition
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.strokeHairline
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.fadingEdge
import com.metrolist.music.ui.utils.rememberReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

private const val PreviewTitle = "Blinding Lights"
private const val PreviewArtist = "The Weeknd"
private const val PreviewTrackDurationSeconds = 200
private const val WelcomeSceneMillis = 4000
private const val WelcomeBlackHoldMillis = 100
private val PreviewTint = Color(0xFFC18428)
private val WelcomeEaseInOut = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

@Composable
internal fun rememberWelcomeEntrance(reducedMotion: Boolean, startsOnWelcome: Boolean): Animatable<Float, *> {
    var hasPlayed by rememberSaveable { mutableStateOf(false) }
    val entrance = remember { Animatable(if (reducedMotion || !startsOnWelcome || hasPlayed) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            hasPlayed = true
            entrance.snapTo(1f)
        } else if (!hasPlayed && entrance.value < 1f) {
            hasPlayed = true
            delay(WelcomeBlackHoldMillis.toLong())
            entrance.animateTo(1f, tween(WelcomeSceneMillis - WelcomeBlackHoldMillis, easing = LinearEasing))
        }
    }
    return entrance
}

@Composable
internal fun OnboardingWelcomeBackdrop(visible: Boolean, reducedMotion: Boolean) {
    var hasPresented by rememberSaveable { mutableStateOf(false) }
    val opacity = remember { Animatable(if (reducedMotion && visible) 1f else 0f) }
    LaunchedEffect(visible, reducedMotion) {
        if (reducedMotion) {
            opacity.snapTo(if (visible) 1f else 0f)
            if (visible) hasPresented = true
        } else if (visible) {
            val duration = if (hasPresented) 440 else WelcomeSceneMillis
            hasPresented = true
            opacity.animateTo(1f, tween(duration, easing = WelcomeEaseInOut))
        } else if (opacity.value > 0f) {
            opacity.animateTo(0f, tween(440, easing = WelcomeEaseInOut))
        }
    }
    val showing by remember { derivedStateOf { opacity.value > 0f } }
    if (!visible && !showing) return

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        TopScreenGradientBackground(
            mediaMetadata = null,
            playerBackground = PlayerBackgroundStyle.GRADIENT,
            modifier = Modifier.graphicsLayer { alpha = opacity.value },
            artworkTint = PreviewTint.limitArtworkLuminance(0.16f),
            sharedBackground = true,
        )
    }
}

@Composable
internal fun OnboardingWelcomePage(
    entrance: Animatable<Float, *>,
    audio: WelcomePlayback?,
    leaving: Boolean,
    onNext: () -> Unit,
) {
    val player = audio?.player
    val context = LocalContext.current
    val visible = LocalExperienceVisible.current
    val reducedMotion = rememberReducedMotion()
    val colors = MaterialTheme.colorScheme
    val cover = remember(context.resources) {
        BitmapFactory.decodeResource(context.resources, R.drawable.onboarding_blinding_lights_cover)
    }
    val lines by produceState(emptyList<LyricsEntry>(), context.resources) {
        val localLyrics = withContext(Dispatchers.Default) {
            context.resources.openRawResource(R.raw.onboarding_blinding_lights_lyrics).bufferedReader().use {
                LyricsUtils.parseLyrics(it.readText())
            }
        }
        value = localLyrics
        if (!context.hasWelcomeNetwork()) return@produceState
        val remaining = withTimeoutOrNull(8_000L) {
            BetterLyricsSillabaProvider.getLyrics(
                context, WelcomeTrackId, PreviewTitle, PreviewArtist, PreviewTrackDurationSeconds, "After Hours",
            ).getOrNull()?.let { raw ->
                withContext(Dispatchers.Default) { LyricsUtils.parseLyrics(raw) }
            }
        } ?: return@produceState
        value = localLyrics + remaining.filter {
            it.time >= WelcomeExcerptStartMillis + WelcomeExcerptLengthMillis && it.words?.isNotEmpty() == true && !it.isBackground
        }.map { line ->
            line.copy(time = line.time - WelcomeExcerptStartMillis, words = line.words?.map {
                val shiftSeconds = WelcomeExcerptStartMillis / 1000.0
                it.copy(startTime = it.startTime - shiftSeconds, endTime = it.endTime - shiftSeconds)
            })
        }
    }
    var trackVisible by remember { mutableStateOf(false) }
    val welcomeViewport = remember { LayoutBoundsHolder() }
    var unavailable by remember(player) { mutableStateOf(player?.playerError != null) }
    val position = remember(audio) { mutableLongStateOf(audio?.positionMillis ?: 0L) }
    var playing by remember(player) { mutableStateOf(player?.isPlaying == true) }
    val pageLeaving by rememberUpdatedState(leaving)

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }

            override fun onPlayerError(error: PlaybackException) {
                unavailable = true
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                position.longValue = audio?.positionMillis ?: 0L
            }
        }
        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }

    fun enqueue(next: Boolean) {
        val current = player ?: return
        if (pageLeaving) return
        val item = audio?.excerptItem ?: return
        if (next) {
            current.addMediaItem(current.currentMediaItemIndex + 1, item)
        } else {
            current.addMediaItem(item)
        }
    }

    LaunchedEffect(audio, playing) {
        if (audio == null || !playing) return@LaunchedEffect
        while (isActive) {
            position.longValue = audio.positionMillis
            delay(32)
        }
    }

    val floatPhase = rememberNavigationIllustrationPhase().takeUnless { reducedMotion }
    val recordEntering by remember(entrance) { derivedStateOf { entrance.value >= 0.35f } }
    val sceneReady by remember(entrance) { derivedStateOf { entrance.value >= 0.94f } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 720.dp
        val sceneWidth = (minOf(maxWidth, 520.dp) - 56.dp).coerceAtLeast(1.dp)
        val recordSize = (maxHeight * (if (compact) 0.25f else 0.27f)).coerceIn(112.dp, 216.dp)
            .coerceAtMost(sceneWidth * 0.66f)
        val lyricsHeight = (maxHeight * 0.22f).coerceIn(132.dp, 166.dp)
        Column(
            Modifier.align(Alignment.TopCenter).widthIn(max = 520.dp).fillMaxSize()
                .padding(horizontal = 28.dp, vertical = if (compact) 12.dp else 24.dp),
        ) {
            Column(
                Modifier.weight(1f).fillMaxWidth().layoutBounds(welcomeViewport)
                    .verticalScroll(rememberScrollState()).padding(top = if (compact) 8.dp else 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painterResource(R.drawable.starsound_wordmark),
                    contentDescription = "StarSound",
                    modifier = Modifier.width(minOf(sceneWidth * 0.86f, 288.dp)).aspectRatio(3.3427f)
                        .welcomeEntrance(entrance, start = 0.02f, end = 0.42f, tilt = -2f),
                )
                Text(
                    stringResource(R.string.onboarding_first_play_caption),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp)
                        .welcomeEntrance(entrance, start = 0.14f, end = 0.51f, tilt = -1f),
                )
                Column(
                    Modifier.fillMaxWidth().padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PreviewRecord(
                        cover, recordSize, visible && recordEntering, playing, reducedMotion,
                        entranceAlreadyCompleted = entrance.value >= 1f,
                        modifier = Modifier.width(recordSize * 1.45f)
                            .welcomeEntrance(entrance, start = 0.25f, end = 0.69f, tilt = -6f, floatPhase = floatPhase),
                    )
                    PreviewLyrics(
                        cover, lines, position, reducedMotion, visible,
                        modifier = Modifier.fillMaxWidth(0.96f).height(lyricsHeight)
                            .welcomeEntrance(entrance, start = 0.39f, end = 0.81f, tilt = 3f, floatPhase = floatPhase),
                    )
                    PreviewTrack(
                        playing = playing,
                        previewActive = visible && sceneReady && trackVisible && !pageLeaving,
                        unavailable = unavailable,
                        onTogglePlayback = togglePlayback@{
                            if (pageLeaving) return@togglePlayback
                            val current = player ?: return@togglePlayback
                            if (current.playWhenReady && current.playerError == null && current.playbackState != Player.STATE_ENDED) current.pause()
                            else {
                                if (current.playbackState == Player.STATE_ENDED) audio?.replay()
                                if (current.playerError != null) {
                                    unavailable = false
                                    current.prepare()
                                }
                                current.play()
                            }
                        },
                        onPlayNext = { enqueue(next = true) },
                        onQueue = { enqueue(next = false) },
                        modifier = Modifier.fillMaxWidth()
                            .onVisibilityChanged(minFractionVisible = 0.7f, viewportBounds = welcomeViewport) { trackVisible = it }
                            .welcomeEntrance(entrance, start = 0.53f, end = 0.93f,
                                tilt = -1.5f, floatPhase = floatPhase, floatIndex = 1),
                    )
                }
            }
            Box(Modifier.padding(top = 12.dp).welcomeEntrance(entrance, start = 0.70f, end = 1f)) {
                ExperienceButton(
                    stringResource(R.string.onboarding_continue),
                    onClick = onNext,
                    enabled = sceneReady && !pageLeaving,
                )
            }
        }
    }
}

private fun Modifier.welcomeEntrance(
    phase: Animatable<Float, *>,
    start: Float,
    end: Float,
    tilt: Float = 0f,
    floatPhase: Animatable<Float, *>? = null,
    floatIndex: Int = 0,
) =
    graphicsLayer {
        val progress = WelcomeEaseInOut.transform(((phase.value - start) / (end - start)).coerceIn(0f, 1f))
        val depth = 1f - progress
        alpha = progress
        translationY = depth * 22.dp.toPx()
        rotationZ = tilt * (1f + depth)
        rotationX = 22f * depth
        cameraDistance = 16.dp.toPx()
        scaleX = 0.24f + 0.76f * progress
        scaleY = scaleX
        if (floatPhase != null) applyAccountTileMotion(floatPhase.value, floatIndex, (1f - 5f * depth).coerceAtLeast(0f))
    }

@Composable
private fun PreviewRecord(
    cover: Bitmap?,
    recordSize: Dp,
    visible: Boolean,
    playing: Boolean,
    reducedMotion: Boolean,
    entranceAlreadyCompleted: Boolean,
    modifier: Modifier = Modifier,
) {
    val reveal = remember { Animatable(if (reducedMotion || entranceAlreadyCompleted) 1f else 0f) }
    var rotation by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val description = stringResource(R.string.onboarding_preview_record)
    val accent = MaterialTheme.colorScheme.textPrimary
    val fallbackLabel = remember { Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).apply { eraseColor(PreviewTint.toArgb()) } }
    LaunchedEffect(visible, reducedMotion) {
        if (reducedMotion || entranceAlreadyCompleted) reveal.snapTo(1f)
        else if (visible) reveal.animateTo(1f, tween(AlbumDiscRevealMs, easing = IrideMotion.EaseOutExpo))
    }
    LaunchedEffect(playing, dragging, reducedMotion) {
        if (!playing || dragging || reducedMotion) return@LaunchedEffect
        var lastFrame = withFrameNanos { it }
        while (isActive) {
            withFrameNanos { now ->
                val seconds = (now - lastFrame).coerceAtMost(50_000_000L) / 1_000_000_000f
                rotation = (rotation + seconds * AlbumDiscDegreesPerSecond) % 360f
                lastFrame = now
            }
        }
    }
    Box(
        modifier.height(recordSize + 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        VinylPeekDisc(
            thumbnailUrl = null,
            size = recordSize,
            artwork = cover ?: fallbackLabel,
            rotationDegrees = rotation,
            modifier = Modifier.graphicsLayer {
                translationX = recordSize.toPx() * AlbumDiscPeekFraction * reveal.value
            }.semantics { contentDescription = description }.pointerInput(Unit) {
                var lastAngle = 0f
                val center = Offset(size.width / 2f, size.height / 2f)
                detectDragGestures(
                    onDragStart = {
                        dragging = true
                        lastAngle = angleOfTouch(it, center)
                    },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                ) { change, _ ->
                    change.consume()
                    val angle = angleOfTouch(change.position, center)
                    rotation = (rotation + angle - lastAngle + 360f) % 360f
                    lastAngle = angle
                }
            },
        )
        AlbumSleeve(
            albumId = "onboarding-blinding-lights",
            title = PreviewTitle,
            trackTitles = listOf(PreviewTitle),
            thumbnailUrl = null,
            accentColor = accent,
            isPlaying = playing,
            onArtworkState = {},
            artwork = cover,
            modifier = Modifier.size(recordSize).graphicsLayer {
                translationX = -recordSize.toPx() * AlbumCoverShiftFraction * reveal.value
            },
        )
    }
}

@Composable
private fun PreviewLyrics(
    cover: Bitmap?,
    lines: List<LyricsEntry>,
    position: State<Long>,
    reducedMotion: Boolean,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    val playbackPosition: () -> Long = remember(position) { { position.value + LYRICS_OFFSET_BIAS_MS } }
    val activeIndex by remember(lines, position) {
        derivedStateOf {
            val syncedPosition = position.value + LYRICS_OFFSET_BIAS_MS
            lines.indexOfLast { it.time <= syncedPosition }.coerceAtLeast(0)
        }
    }
    val lightweight by rememberSimplifiedFolioEffect(FolioEffect.HomeOpening)
    val artwork = remember(cover) { cover?.let { Bitmap.createScaledBitmap(it, 100, 100, true) } }
    val lineHeights = remember { mutableStateMapOf<Int, Int>() }
    val shape = FolioShape(22.dp)
    Box(
        modifier.clip(shape).background(IrideMp3BackgroundColor)
            .border(1.dp, MaterialTheme.colorScheme.strokeHairline, shape),
        contentAlignment = Alignment.CenterStart,
    ) {
        Mp3LyricsBackground(
            artwork = artwork,
            lightweight = lightweight || reducedMotion || !visible || artwork == null,
            fallbackColor = PreviewTint,
        )
        BoxWithConstraints(
            Modifier.fillMaxSize().fadingEdge(top = 22.dp, bottom = 18.dp).clipToBounds().padding(horizontal = 12.dp),
        ) {
            val density = LocalDensity.current
            val estimatedHeight = with(density) { 54.dp.roundToPx() }
            val anchor = with(density) { maxHeight.toPx() } / 2f - (lineHeights[activeIndex] ?: estimatedHeight) / 2f
            for (index in (activeIndex - 2).coerceAtLeast(0)..(activeIndex + 2).coerceAtMost(lines.lastIndex)) {
                val line = lines[index]
                key(line) {
                    val offsetFromActive = if (index < activeIndex) {
                        -(index until activeIndex).sumOf { lineHeights[it] ?: estimatedHeight }
                    } else {
                        (activeIndex until index).sumOf { lineHeights[it] ?: estimatedHeight }
                    }
                    val animatedOffset by animateFloatAsState(
                        targetValue = anchor + offsetFromActive,
                        animationSpec = if (reducedMotion || lineHeights[index] == null || lineHeights[activeIndex] == null) snap()
                        else lyricsStaggeredScrollSpec(abs(index - activeIndex)),
                        label = "welcomeLyricOffset",
                    )
                    LyricsLine(
                        index = index,
                        item = line,
                        isSynced = true,
                        isActiveLine = index == activeIndex,
                        bgVisible = false,
                        isSelected = false,
                        isSelectionModeActive = false,
                        playbackPosition = playbackPosition,
                        lyricsTextSize = 26.1f,
                        lyricsLineSpacing = 1.05f,
                        expressiveAccent = Color.White,
                        lyricsTextPosition = LyricsPosition.LEFT,
                        respectAgentPositioning = false,
                        isAutoScrollEnabled = true,
                        displayedCurrentLineIndex = activeIndex,
                        romanizeAsMain = false,
                        enabledLanguages = emptyList(),
                        romanizeLyrics = false,
                        onSizeChanged = { lineHeights[index] = it },
                        onClick = null,
                        onLongClick = null,
                        modifier = Modifier.offset { IntOffset(0, animatedOffset.roundToInt()) },
                        inactiveLyricsAlphaMultiplier = 1.2f,
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewTrack(
    playing: Boolean,
    previewActive: Boolean,
    unavailable: Boolean,
    onTogglePlayback: () -> Unit,
    onPlayNext: () -> Unit,
    onQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val menu = LocalMenuState.current
    val thumbnail = "android.resource://${LocalContext.current.packageName}/${R.drawable.onboarding_blinding_lights_cover}"
    val swipeDistance = with(LocalDensity.current) { 104.dp.toPx() }
    var starred by remember { mutableStateOf(true) }
    val unavailableDescription = stringResource(R.string.onboarding_preview_unavailable)
    val openMenu = {
        menu.show(anchored = true) {
            val starLabel = if (starred) R.string.action_remove_like else R.string.action_like
            IrideFolioContextMenu(
                items = listOf(
                    previewMenuAction(R.string.add_to_queue, R.drawable.queue_music, onQueue),
                    previewMenuAction(starLabel, R.drawable.favorite) { starred = !starred },
                ),
                onDismiss = menu::dismiss,
            )
        }
    }

    SwipeToSongBox(
        modifier = modifier.clipToBounds(),
        previewActive = previewActive && !menu.isVisible,
        threshold = swipeDistance,
        silentConfirmation = { true },
        onPlayNext = onPlayNext,
        onQueue = onQueue,
    ) {
        ListItem(
            title = PreviewTitle,
            subtitle = AnnotatedString(PreviewArtist),
            trackLiked = starred,
            showDivider = false,
            titleFontWeight = FontWeight.Normal,
            thumbnailContent = {
                ItemThumbnail(
                    thumbnailUrl = thumbnail,
                    isActive = true,
                    isPlaying = playing,
                    shape = FolioShape(9.dp),
                    modifier = Modifier.size(ListThumbnailSize + 8.dp),
                    contentScaleOverride = ContentScale.Crop,
                )
            },
            trailingContent = {
                SongMenuIconButton(onClick = openMenu, modifier = Modifier.padding(end = 7.dp).size(40.dp)) {
                    TrackOverflowIcon()
                }
            },
            modifier = Modifier.semantics {
                if (unavailable) stateDescription = unavailableDescription
            }.irideFolioCombinedClickable(
                onClickLabel = stringResource(
                    if (playing) R.string.onboarding_preview_pause else R.string.onboarding_preview_play,
                ),
                onLongClick = openMenu,
                onClick = onTogglePlayback,
            ),
        )
    }
}

private fun previewMenuAction(label: Int, icon: Int, onClick: () -> Unit) = Material3MenuItemData(
    actionId = label,
    title = { Text(stringResource(label)) },
    icon = { Icon(painterResource(icon), null) },
    onClick = onClick,
)
