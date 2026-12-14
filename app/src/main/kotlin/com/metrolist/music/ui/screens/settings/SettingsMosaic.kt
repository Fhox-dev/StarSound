/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings

import android.text.format.Formatter
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.imageLoader
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.ui.component.IrideExpansionMotion
import com.metrolist.music.ui.component.IrideFolio
import com.metrolist.music.ui.component.irideSurfaceGrain
import com.metrolist.music.ui.component.rememberIrideFolioPressIndication
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.SatoshiFontFamily
import com.metrolist.music.ui.theme.fillSubtle
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Gap = 12.dp

@Composable
internal fun Modifier.settingsCardSurface(): Modifier {
    val shape = remember { FolioShape(18.dp) }
    return clip(shape)
        .background(MaterialTheme.colorScheme.fillSubtle)
        .irideSurfaceGrain(IrideFolio.BackgroundGrainOpacity)
}

private enum class Category(
    val route: String,
    @StringRes val title: Int,
    @DrawableRes val symbol: Int,
    val accent: Color,
) {
    Playback("settings/player", R.string.playback, R.drawable.play, Color(0x75628DD1)),
    Interface(INTERFACE_SETTINGS_ROUTE, R.string.interface_settings, R.drawable.palette, Color(0x75F2BB66)),
    Content("settings/content", R.string.content, R.drawable.library_music, Color(0x7564CCA1)),
    Storage("settings/storage", R.string.storage, R.drawable.hard_drive, Color.Unspecified),
}

internal fun String?.isSettingsTileRoute(): Boolean = Category.entries.any { it.route == this }

@Composable
internal fun SettingsMosaic(
    entrance: State<Float>,
    reducedMotion: Boolean,
    navigate: (String) -> Unit,
) {
    @Composable
    fun Tile(category: Category, modifier: Modifier = Modifier) {
        SettingsTile(category, modifier, entrance, reducedMotion) { navigate(category.route) }
    }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Keep the reading order when accessible text would leave too little room for two columns.
        val singleColumn = maxWidth < 280.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        Column(verticalArrangement = Arrangement.spacedBy(Gap)) {
            if (singleColumn) {
                Category.entries.forEach { Tile(it) }
            } else {
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(Gap),
                ) {
                    Tile(Category.Playback, Modifier.weight(1.05f).fillMaxHeight())
                    Column(
                        Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(Gap),
                    ) {
                        Tile(Category.Interface, Modifier.weight(1f))
                        Tile(Category.Content, Modifier.weight(1f))
                    }
                }
                Tile(Category.Storage)
            }
        }
    }
}

@Composable
private fun SettingsTile(
    category: Category,
    modifier: Modifier,
    entrance: State<Float>,
    reducedMotion: Boolean,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val start = category.ordinal * 0.075f
    val isPlayer = category == Category.Playback
    val heading = settingsSharedBounds(category.route, reducedMotion, title = true)
    val labelEntrance = Modifier.graphicsLayer {
        val progress = IrideExpansionMotion.smoothstep(start + 0.17f, start + 0.71f, entrance.value)
        alpha = progress
        translationY = 5.dp.toPx() * (1f - progress)
    }
    val symbolScale = animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.92f else 1f,
        animationSpec = tween(if (pressed) 100 else 220),
        label = "settingsSymbolPress",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(
                min = when (category) {
                    Category.Playback -> 172.dp
                    Category.Storage -> 124.dp
                    Category.Interface, Category.Content -> 94.dp
                },
            )
            .graphicsLayer {
                val progress = IrideExpansionMotion.smoothstep(start, start + 0.46f, entrance.value)
                alpha = progress
                translationY = 8.dp.toPx() * (1f - progress)
            }
            .then(settingsSharedBounds(category.route, reducedMotion))
            .clickable(
                interactionSource = interactions,
                indication = rememberIrideFolioPressIndication(),
                role = Role.Button,
                onClick = onClick,
            )
            .settingsCardSurface(),
    ) {
        val title = stringResource(category.title)
        val symbolMotion = Modifier.graphicsLayer {
            val progress = IrideExpansionMotion.smoothstep(start + 0.18f, start + 0.75f, entrance.value)
            alpha = progress
            translationY = 6.dp.toPx() * (1f - progress)
            scaleX = symbolScale.value
            scaleY = scaleX
        }
        if (category == Category.Storage) {
            StorageContent(heading, labelEntrance, symbolMotion)
            return@Box
        }
        Box(Modifier.matchParentSize().then(symbolMotion)) {
            Icon(
                painter = painterResource(category.symbol),
                contentDescription = null,
                tint = category.accent,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .wrapContentSize(Alignment.TopEnd, unbounded = true)
                    .offset(
                        x = if (isPlayer) 55.dp else 9.dp,
                        y = if (isPlayer) (-58).dp else (-12).dp,
                    )
                    .size(if (isPlayer) 236.dp else 80.dp)
                    .graphicsLayer { rotationZ = if (category == Category.Interface) 12f else -12f },
            )
        }
        Text(
            text = title,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 12.dp, top = if (isPlayer) 132.dp else 56.dp, bottom = 15.dp)
                .then(heading)
                .then(labelEntrance),
            style = settingsTitleStyle(),
            color = MaterialTheme.colorScheme.textPrimary,
        )
    }
}

@Composable
internal fun settingsTitleStyle() = MaterialTheme.typography.titleMedium.copy(
    fontFamily = SatoshiFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 18.sp,
    lineHeight = 21.sp,
    letterSpacing = (-0.55).sp,
)

@Composable
private fun BoxScope.StorageContent(heading: Modifier, labelEntrance: Modifier, symbolMotion: Modifier) {
    val service = LocalPlayerConnection.current?.service
    val context = LocalContext.current
    // Snapshot the same three stores as StorageSettings, without polling or opening caches on the UI thread.
    val used by produceState<Long?>(null, service, context) {
        if (service == null) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            try {
                service.playerCache.cacheSpace + service.downloadCache.cacheSpace +
                    (context.imageLoader.diskCache?.size ?: 0L)
            } catch (_: IllegalStateException) {
                null // The player service may already have released its caches.
            } catch (_: UninitializedPropertyAccessException) {
                null
            }
        }
    }
    val amount = used?.let { Formatter.formatShortFileSize(context, it) }
    val colors = MaterialTheme.colorScheme
    val unit = amount?.filter { it.isLetter() }.orEmpty()
    if (unit.isNotEmpty()) {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val style = settingsTitleStyle().copy(
            fontSize = with(density) { 100.dp.toSp() },
            lineHeight = 1.04.em,
            letterSpacing = (-0.07).em,
        )
        val width = measurer.measure(unit, style, softWrap = false).size.width
        BoxWithConstraints(Modifier.matchParentSize().then(symbolMotion).clearAndSetSemantics {}) {
            // Keep the decorative unit on the trailing half, including for longer localized units.
            val scale = constraints.maxWidth * 0.56f / width.coerceAtLeast(1)
            val typeSize = minOf(136.dp, maxWidth * 0.4f, 100.dp * scale)
            Text(
                text = unit,
                style = style.copy(fontSize = with(density) { typeSize.toSp() }),
                color = colors.fillSubtle,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .wrapContentSize(Alignment.BottomEnd, unbounded = true)
                    .offset(x = typeSize * 0.155f, y = typeSize * 0.30f),
            )
        }
    }
    Column(
        modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 19.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = labelEntrance,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                painterResource(Category.Storage.symbol),
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(Category.Storage.title),
                modifier = heading,
                style = settingsTitleStyle().copy(fontSize = 16.sp, letterSpacing = (-0.3).sp),
                color = colors.textSecondary,
            )
        }
        val usage = amount?.let { stringResource(R.string.space_used, it) }
        Text(
            text = amount ?: "\u2014",
            modifier = labelEntrance.clearAndSetSemantics {
                if (usage != null) contentDescription = usage
            },
            style = settingsTitleStyle().copy(
                fontSize = 44.sp,
                lineHeight = 49.sp,
                letterSpacing = (-1.6).sp,
            ),
            color = colors.textPrimary,
        )
    }
}
