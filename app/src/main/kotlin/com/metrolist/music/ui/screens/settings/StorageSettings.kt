/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import com.metrolist.music.ui.component.IrideCheckbox
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.formatFileSize
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import java.util.Locale
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.navigation.NavController
import coil3.annotation.DelicateCoilApi
import coil3.annotation.ExperimentalCoilApi
import coil3.imageLoader
import com.metrolist.music.LocalDownloadUtil
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.constants.EnableSongCacheKey
import com.metrolist.music.constants.MaxSongCacheSizeKey
import com.metrolist.music.extensions.tryOrNull
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.component.StarSoundFolioAlertDialog
import com.metrolist.music.ui.component.StarSoundFolioPrimaryButton
import com.metrolist.music.ui.component.StarSoundFolioSecondaryButton
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageFrame
import com.metrolist.music.ui.component.IrideSlider
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.utils.rememberReducedMotion
import com.metrolist.music.utils.OfflineArtwork
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.rememberPreference
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MiB = 1024L * 1024L
private const val Unlimited = -1

private data class DownloadUsage(val bytes: Long, val count: Int)

@OptIn(ExperimentalCoilApi::class, DelicateCoilApi::class)
@Composable
fun StorageSettings(navController: NavController) {
    val context = LocalContext.current
    val imageLoader = context.imageLoader
    val service = LocalPlayerConnection.current?.service
    val playerCache = service?.playerCache
    val downloadUtil = LocalDownloadUtil.current
    val downloadCache = downloadUtil.downloadCache
    val scope = rememberCoroutineScope()
    var deleting by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var celebrated by remember { mutableStateOf(false) }
    var audio by remember { mutableLongStateOf(0L) }
    var images by remember { mutableLongStateOf(0L) }
    var downloads by remember(service) { mutableStateOf<DownloadUsage?>(null) }
    var covers by remember { mutableStateOf<DownloadUsage?>(null) }

    LaunchedEffect(playerCache, downloadCache, imageLoader, deleting) {
        if (deleting) return@LaunchedEffect
        while (isActive) {
            val usage = withContext(Dispatchers.IO) {
                Triple(
                    tryOrNull { playerCache?.cacheSpace } ?: 0L,
                    imageLoader.diskCache?.size ?: 0L,
                    tryOrNull { DownloadUsage(downloadCache.cacheSpace, downloadCache.keys.size) },
                )
            }
            audio = usage.first
            images = usage.second
            downloads = usage.third
            delay(1000)
        }
    }
    LaunchedEffect(context, deleting) {
        if (deleting) return@LaunchedEffect
        while (isActive) {
            covers = withContext(Dispatchers.IO) {
                val files = OfflineArtwork.downloadedFiles(context)
                DownloadUsage(files.sumOf { it.length() }, files.size)
            }
            delay(5000)
        }
    }

    LaunchedEffect(celebrated) {
        if (celebrated) {
            delay(2200)
            celebrated = false
        }
    }

    fun deleteSelection(selection: Set<StorageKind>) {
        if (selection.isEmpty() || deleting) return
        deleting = true
        failed = false
        celebrated = false
        scope.launch {
            try {
                // Finish the confirmed selection even if the user leaves this screen.
                val temporaryUsage = withContext(Dispatchers.IO + NonCancellable) {
                    if (StorageKind.Images in selection) {
                        imageLoader.memoryCache?.clear()
                        imageLoader.diskCache?.clear()
                    }
                    if (StorageKind.Audio in selection) {
                        val cache = checkNotNull(playerCache)
                        cache.keys.forEach { cache.removeResource(it) }
                    }
                    if (StorageKind.Download in selection) downloadUtil.removeOfflineDownloads()
                    (playerCache?.cacheSpace ?: 0L) to (imageLoader.diskCache?.size ?: 0L)
                }
                val clearedTemporary = audio + images > 0L &&
                    (StorageKind.Audio in selection || StorageKind.Images in selection) &&
                    temporaryUsage.first + temporaryUsage.second == 0L
                audio = temporaryUsage.first
                images = temporaryUsage.second
                if (StorageKind.Download in selection) {
                    downloads = DownloadUsage(0L, 0)
                    covers = DownloadUsage(0L, 0)
                }
                celebrated = clearedTemporary
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                timber.log.Timber.e(error, "Unable to clear selected storage")
                failed = true
            } finally {
                deleting = false
            }
        }
    }

    IridePageFrame(
        title = stringResource(R.string.storage_heading),
        scrollState = rememberScrollState(),
        navigationIcon = if (gestureNavigationEnabled()) null else ({ IridePageBackButton(navController) }),
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            val tracks = downloads
            val artwork = covers
            if (tracks != null && artwork != null && playerCache != null) {
                StorageOverview(
                    downloads = DownloadUsage(tracks.bytes + artwork.bytes, tracks.count + artwork.count),
                    images = images,
                    audio = audio,
                    deleting = deleting,
                    celebrated = celebrated,
                    failed = failed,
                    onSelectionChanged = { celebrated = false },
                    onDelete = ::deleteSelection,
                )
            } else {
                Box(Modifier.fillMaxWidth().height(214.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                TemporaryMemoryLimit()
            }
        }
    }
}

@Composable
private fun TemporaryMemoryLimit() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val (savedLimit, _) = rememberPreference(MaxSongCacheSizeKey, 512)
    val (enabled, _) = rememberPreference(EnableSongCacheKey, true)
    val limit = if (enabled) savedLimit else 0
    // Keep an existing limit as a stop without silently rounding it to a new preset.
    val initialLimit = rememberSaveable { limit }
    val limits = remember(initialLimit) {
        // The player stores whole MiB. Keep preset labels and measured usage in decimal GB.
        val presets = listOf(5, 16, 32).map { (it * 1_000_000_000.0 / MiB).roundToInt() }
        (presets + initialLimit).filter { it >= 0 }.distinctBy(::limitLabel).sorted() + Unlimited
    }
    var preview by remember(limit) { mutableStateOf<Int?>(null) }
    val current = preview ?: limit
    val title = stringResource(R.string.storage_temporary_memory)
    val index = limits.indexOfFirst { limitLabel(it) == limitLabel(current) }.coerceAtLeast(0)
    val currentLabel = if (current == Unlimited) stringResource(R.string.storage_unlimited) else limitLabel(current)

    fun save(value: Int) {
        preview = value
        scope.launch {
            context.dataStore.edit {
                it[MaxSongCacheSizeKey] = value
                it[EnableSongCacheKey] = value != 0
            }
        }
    }

    Surface(shape = FolioShape(22.dp), color = Color(0xFF191919)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(Modifier.height(18.dp))
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val labelWidth = maxWidth / limits.size
                val inset = ((labelWidth - IrideDesignTokens.SettingsSliderThumbSize) / 2).coerceAtLeast(0.dp)
                Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        limits.forEachIndexed { position, value ->
                            val active = position == index
                            Text(
                                text = limitLabel(value),
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) Color.White else Color(0xFFAAAAAA),
                            )
                        }
                    }
                    IrideSlider(
                        value = index.toFloat(),
                        controlColor = Color.White,
                        valueRange = 0f..limits.lastIndex.toFloat(),
                        steps = limits.size - 2,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = inset).semantics {
                            contentDescription = title
                            stateDescription = currentLabel
                        },
                        animateInteraction = true,
                        onValueChange = { preview = limits[it.roundToInt()] },
                        onValueChangeFinished = {
                            val value = preview
                            preview = null
                            if (value != null && value != limit) save(value)
                        },
                    )
                }
            }
        }
    }
}

private fun limitLabel(megabytes: Int): String =
    if (megabytes == Unlimited) "∞" else formatFileSize(megabytes * MiB)

private enum class StorageKind(val label: Int, val color: Color) {
    Download(R.string.storage_permanent, Color(0xFF689AFF)),
    Images(R.string.storage_image_cache, Color(0xFFFFB654)),
    Audio(R.string.storage_audio_cache, Color(0xFF41C6B3)),
}

private data class StorageCategory(val kind: StorageKind, val bytes: Long)

@Composable
private fun StorageOverview(
    downloads: DownloadUsage,
    images: Long,
    audio: Long,
    deleting: Boolean,
    celebrated: Boolean,
    failed: Boolean,
    onSelectionChanged: () -> Unit,
    onDelete: (Set<StorageKind>) -> Unit,
) {
    val categories = listOf(
        StorageCategory(StorageKind.Download, downloads.bytes),
        StorageCategory(StorageKind.Images, images),
        StorageCategory(StorageKind.Audio, audio),
    )
    val total = categories.sumOf { it.bytes }
    val reduced = rememberReducedMotion()
    var selection by remember { mutableStateOf(setOf(StorageKind.Images, StorageKind.Audio)) }
    var pending by remember { mutableStateOf<Set<StorageKind>?>(null) }
    val selectedBytes = categories.sumOf { if (it.kind in selection) it.bytes else 0L }

    pending?.let { confirmedSelection ->
        StarSoundFolioAlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.storage_download_confirm_title)) },
            text = { Text(stringResource(R.string.storage_download_confirm_body)) },
            dismissButton = {
                StarSoundFolioSecondaryButton(onClick = { pending = null }) {
                    Text(stringResource(R.string.storage_download_cancel))
                }
            },
            confirmButton = {
                StarSoundFolioPrimaryButton(
                    onClick = {
                        pending = null
                        onDelete(confirmedSelection)
                    },
                ) {
                    Text(stringResource(R.string.storage_download_delete))
                }
            },
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        AnimatedContent(
            targetState = celebrated || total == 0L,
            transitionSpec = {
                (fadeIn(tween(if (reduced) 0 else 240)) +
                    scaleIn(tween(if (reduced) 0 else 320, easing = IrideMotion.EaseOutQuart), initialScale = 0.9f))
                    .togetherWith(fadeOut(tween(if (reduced) 0 else 160)))
            },
            contentAlignment = Alignment.Center,
            label = "Storage summary",
        ) { cleared ->
            if (cleared) ClearedMemory(celebrated) else StorageRing(categories, selection, selectedBytes)
        }
        AnimatedVisibility(
            visible = total > 0L,
            enter = fadeIn(tween(if (reduced) 0 else 180)) + androidx.compose.animation.expandVertically(
                animationSpec = tween(if (reduced) 0 else 300, easing = IrideMotion.EaseOutQuart),
            ),
            exit = fadeOut(tween(if (reduced) 0 else 160)) + androidx.compose.animation.shrinkVertically(
                animationSpec = tween(if (reduced) 0 else 320, easing = IrideMotion.EaseOutQuart),
            ),
        ) {
            Surface(shape = FolioShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    categories.forEach { category ->
                        val checked = category.kind in selection
                        val presses = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .toggleable(
                                    value = checked,
                                    enabled = !deleting,
                                    interactionSource = presses,
                                    indication = null,
                                    role = Role.Checkbox,
                                ) { selected ->
                                    onSelectionChanged()
                                    selection = if (selected) selection + category.kind else selection - category.kind
                                }
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            IrideCheckbox(
                                checked = checked,
                                enabled = !deleting,
                                onCheckedChange = null,
                                color = category.kind.color,
                                interactionSource = presses,
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(category.kind.label),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                if (category.kind == StorageKind.Download) {
                                    Text(
                                        text = pluralStringResource(
                                            R.plurals.storage_download_items, downloads.count, downloads.count,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            val percent = category.bytes * 100.0 / total.coerceAtLeast(1L)
                            Text(
                                text = when {
                                    category.bytes == 0L -> "0%"
                                    percent < 0.1 -> "<0.1%"
                                    else -> String.format(Locale.ENGLISH, "%.1f%%", percent)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(formatFileSize(category.bytes), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
        TemporaryMemoryLimit()
        if (failed) {
            Text(
                text = stringResource(R.string.storage_delete_failed),
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
        StarSoundFolioPrimaryButton(
            enabled = !deleting && selection.isNotEmpty() && selectedBytes > 0L,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(horizontal = 16.dp),
            onClick = {
                if (StorageKind.Download in selection) pending = selection
                else onDelete(selection)
            },
        ) {
            Text(stringResource(R.string.storage_free_space), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun StorageRing(categories: List<StorageCategory>, selection: Set<StorageKind>, selectedBytes: Long) {
    val reducedMotion = rememberReducedMotion()
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val sweeps = categories.map { category ->
        val fraction = if (shown && selectedBytes > 0 && category.kind in selection) {
            category.bytes.toFloat() / selectedBytes
        } else 0f
        animateFloatAsState(
            targetValue = 360f * fraction,
            animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 1f, stiffness = 210f),
            label = "Storage share",
        )
    }
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(Modifier.size(214.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(166.dp)) {
            val stroke = Stroke(26.dp.toPx())
            drawCircle(track, style = stroke)
            var angle = -90f
            sweeps.forEachIndexed { index, state ->
                val sweep = state.value.coerceIn(0f, 360f)
                val gap = if (sweep > 359.9f) 0f else minOf(2f, sweep * .15f)
                if (sweep > 0f) drawArc(categories[index].kind.color, angle, sweep - gap, false, style = stroke)
                angle += sweep
            }
        }
        AnimatedContent(
            targetState = if (selection.isEmpty()) "0" else formatFileSize(selectedBytes),
            transitionSpec = {
                fadeIn(tween(if (reducedMotion) 0 else 180))
                    .togetherWith(fadeOut(tween(if (reducedMotion) 0 else 100)))
            },
            contentAlignment = Alignment.Center,
            label = "Selected storage",
        ) { amount ->
            Text(
                text = amount,
                modifier = Modifier.padding(horizontal = 38.dp),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ClearedMemory(celebrate: Boolean) {
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(if (celebrate && !reduced) 0f else 1f) }
    LaunchedEffect(celebrate, reduced) {
        if (celebrate && !reduced) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1050, easing = androidx.compose.animation.core.LinearEasing))
        } else progress.snapTo(1f)
    }
    val mint = Color(0xFF4FCE9B)
    val sparks = remember { listOf(mint, Color(0xFFFFC45C), Color(0xFF89ABFF), Color(0xFFCD94FF)) }
    Column(
        modifier = Modifier.height(214.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(176.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val time = progress.value
                val sweep = IrideMotion.EaseOutQuart.transform((time / 0.55f).coerceIn(0f, 1f))
                val radius = size.minDimension * 0.32f
                drawArc(
                    color = mint, startAngle = -90f, sweepAngle = 360f * sweep,
                    useCenter = false, topLeft = center - Offset(radius, radius),
                    size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                )
                if (time < 1f) {
                    repeat(16) { i ->
                        val t = ((time - 0.14f - (i % 3) * 0.04f) / 0.76f).coerceIn(0f, 1f)
                        val angle = 2 * PI * i / 16
                        val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                        val distance = radius + (24 + i % 4 * 5).dp.toPx() * (1f - (1f - t) * (1f - t))
                        val tip = center + direction * distance + Offset(0f, 12.dp.toPx() * t * t)
                        val alpha = sin(PI * t).toFloat().coerceIn(0f, 1f)
                        drawLine(
                            sparks[i % sparks.size].copy(alpha = alpha), tip,
                            tip + direction * (alpha * 7.dp.toPx()), 3.dp.toPx(), StrokeCap.Round,
                        )
                    }
                }
            }
            Icon(
                painterResource(R.drawable.check), null, tint = mint,
                modifier = Modifier.size(66.dp).graphicsLayer {
                    val t = ((progress.value - 0.1f) / 0.45f).coerceIn(0f, 1f)
                    val scale = IrideMotion.EaseOutQuart.transform(t) + 0.12f * sin(PI * t).toFloat()
                    scaleX = scale
                    scaleY = scale
                    rotationZ = -16f * (1f - t)
                    alpha = (t * 3f).coerceAtMost(1f)
                },
            )
        }
        Text(
            text = stringResource(if (celebrate) R.string.storage_memory_cleared else R.string.storage_empty_label),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
    }
}
