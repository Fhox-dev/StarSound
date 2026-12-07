package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.fillSelected
import com.metrolist.music.ui.theme.fillSubtle
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.utils.pressScale
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.rememberReducedMotion
import androidx.compose.foundation.layout.Arrangement
import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape

internal val LocalFolioButtonBackdrop = staticCompositionLocalOf<FrostBackdrop?> { null }

/** The same glass surface, press feedback and disabled state for text and icon actions. */
@Composable
internal fun IrideFolioFrostedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    grouped: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = IrideFolio.ButtonHorizontalPadding,
        vertical = IrideFolio.ButtonVerticalPadding,
    ),
    content: @Composable RowScope.() -> Unit,
) = IrideFolioButton(
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    secondary = false,
    frosted = true,
    grouped = grouped,
    contentPadding = contentPadding,
    content = content,
)

@Composable
internal fun Modifier.irideFolioGlassSurface(
    backdrop: FrostBackdrop?,
    shape: Shape = IrideFolio.ControlsShape,
    bordered: Boolean = true,
): Modifier =
    frostedNavigationSurface(
        backdrop ?: LocalFolioButtonBackdrop.current ?: LocalScreenFrostBackground.current, Color.White, shape,
        surfaceAlpha = IrideFolio.FrostedLightTintOpacity,
        observeBackdrop = true,
        opaqueBackground = false,
        lowPerformanceSurface = LocalArtworkBackgroundColor.current
            ?: LocalFloatingPanelAppearance.current.backgroundColor,
    ).then(
        if (bordered) Modifier.border(
            IrideFolio.ButtonBorderWidth,
            Color.White.copy(alpha = IrideFolio.ButtonBorderOpacity),
            shape,
        ) else Modifier,
    )

/** Reversible native reveal; newly added actions use the same timing and reduced-motion rules. */
@Composable
internal fun IrideFolioActionReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val duration = if (rememberReducedMotion()) 0 else IrideMotion.Long
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = expandHorizontally(tween(duration, easing = FastOutSlowInEasing), Alignment.End) +
            fadeIn(tween(duration)) + scaleIn(tween(duration), initialScale = 0.92f),
        exit = shrinkHorizontally(tween(duration, easing = FastOutSlowInEasing), Alignment.End) +
            fadeOut(tween(duration)) + scaleOut(tween(duration), targetScale = 0.92f),
    ) { content() }
}

/** Prominent actions use the page ink as their fill, including over artwork. */
@Composable
fun IrideFolioPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    prominent: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) = IrideFolioButton(
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    secondary = false,
    prominent = prominent,
    interactionSource = interactionSource,
    content = content,
)

/** Secondary actions use the library's subtle fill, without a stroke. */
@Composable
fun IrideFolioSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) = IrideFolioButton(
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    secondary = true,
    interactionSource = interactionSource,
    content = content,
)

/** Inline action for a disclosure, a link or a lower-priority dialog action. */
@Composable
internal fun IrideFolioTertiaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
) = IrideFolioButton(
    onClick = onClick,
    modifier = modifier,
    enabled = true,
    secondary = true,
    tertiary = true,
) {
    Text(label, modifier = Modifier.weight(1f, fill = false))
    if (icon != null) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.padding(start = 6.dp).size(16.dp))
    }
}

/** A filter preserves the same touch target and uses a stronger fill when selected. */
@Composable
internal fun IrideFolioFilter(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    indicator: Color? = null,
) {
    IrideFolioChoiceButton(selected = selected, onClick = onClick, modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (indicator != null) {
                Box(
                    Modifier.size(6.dp).background(indicator, CircleShape),
                )
            }
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Choice controls share the same fills at both sizes. */
@Composable
fun IrideFolioChoiceButton(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val fill = if (selected) colors.fillSelected else colors.fillSubtle
    val shape = if (compact) IrideFolio.CompactButtonShape else IrideFolio.ButtonShape
    val ink = LocalArtworkContentColor.current ?: colors.textPrimary
    val interactions = remember { MutableInteractionSource() }
    val opacity = if (enabled) 1f else IrideFolio.ButtonDisabledOpacity
    Row(
        modifier
            .heightIn(min = if (compact) IrideFolio.CompactButtonMinHeight else IrideFolio.ButtonMinHeight)
            .pressScale(interactions, pressedScale = IrideFolio.ButtonPressedScale)
            .clip(shape)
            .background(ink.copy(alpha = fill.alpha * opacity))
            .selectable(
                selected,
                enabled = enabled,
                role = Role.RadioButton,
                interactionSource = interactions,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = if (compact) IrideFolio.CompactButtonHorizontalPadding else IrideFolio.ButtonHorizontalPadding),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides ink.copy(alpha = opacity)) {
            val typography = MaterialTheme.typography
            ProvideTextStyle(
                (if (compact) typography.labelSmall else typography.labelLarge).copy(
                    fontFamily = IBMPlexMonoFontFamily,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                content = { content() },
            )
        }
    }
}

@Composable
internal fun IrideFolioPrimaryIconButton(
    onClick: () -> Unit,
    size: Dp,
    enabled: Boolean,
    shape: Shape = IrideFolio.ButtonShape,
    containerColor: Color? = null,
    prominent: Boolean = containerColor == null,
    grain: Float = 0f,
    content: @Composable RowScope.() -> Unit,
) = IrideFolioButton(
    onClick = onClick,
    modifier = Modifier.size(size),
    enabled = enabled,
    secondary = false,
    shape = shape,
    containerColor = containerColor,
    prominent = prominent,
    grain = grain,
    contentPadding = PaddingValues(0.dp),
    content = content,
)

@Composable
internal fun IrideFolioSecondaryIconButton(
    action: IrideFolioCollectionAction,
    pressedScale: Float = IrideFolio.ButtonPressedScale,
) {
    val colors = MaterialTheme.colorScheme
    val interactions = remember { MutableInteractionSource() }
    IrideOutlineIconButton(
        onClick = action.onClick,
        icon = action.icon,
        contentDescription = action.contentDescription,
        enabled = action.enabled,
        loading = action.loading,
        pressEffect = action.pressEffect,
        tint = colors.textPrimary.copy(alpha = if (action.enabled) 1f else IrideFolio.ButtonDisabledOpacity),
        size = IrideFolio.CollectionActionSize,
        iconSize = IrideFolio.CollectionActionIconSize,
        interactionSource = interactions,
        modifier = Modifier
            .pressScale(interactions, pressedScale = pressedScale)
            .clip(IrideFolio.CollectionButtonShape)
            .background(colors.textPrimary.copy(alpha = 0.05f))
            .border(
                IrideFolio.ButtonBorderWidth,
                colors.textPrimary.copy(alpha = IrideFolio.ButtonBorderOpacity * if (action.enabled) 1f else IrideFolio.ButtonDisabledOpacity),
                IrideFolio.CollectionButtonShape,
            ),
    )
}

@Composable
private fun IrideFolioButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    secondary: Boolean,
    shape: Shape = IrideFolio.ButtonShape,
    containerColor: Color? = null,
    frosted: Boolean = false,
    grouped: Boolean = false,
    prominent: Boolean = false,
    tertiary: Boolean = false,
    grain: Float = 0f,
    interactionSource: MutableInteractionSource? = null,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = IrideFolio.ButtonHorizontalPadding,
        vertical = IrideFolio.ButtonVerticalPadding,
    ),
    content: @Composable RowScope.() -> Unit,
) {
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val colors = MaterialTheme.colorScheme
    val pageInk = LocalArtworkContentColor.current ?: colors.textPrimary
    val solidFill = when {
        prominent -> pageInk
        tertiary -> Color.Transparent
        else -> containerColor
    }
    val ink = when {
        frosted -> Color.White
        prominent -> LocalArtworkBackgroundColor.current
            ?: if (pageInk.luminance() > 0.179f) Color.Black else Color.White
        else -> pageInk
    }
    Button(
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = IrideFolio.ButtonMinHeight)
            .then(
                if (frosted) Modifier
                    .pressScale(interactions, pressedScale = IrideFolio.ButtonPressedScale)
                    .clip(shape)
                    .then(
                        if (grouped) Modifier
                        else Modifier.irideFolioGlassSurface(LocalFolioButtonBackdrop.current),
                    )
                else Modifier.folioButtonSurface(secondary, enabled, interactions, shape, solidFill)
                    .then(
                        if (grain > 0f) Modifier.irideSurfaceGrain(
                            grain * if (enabled) 1f else IrideFolio.ButtonDisabledOpacity,
                            soft = false,
                        ) else Modifier,
                    ),
            ),
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = ink,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = (if (prominent) pageInk else ink).copy(alpha = IrideFolio.ButtonDisabledOpacity),
        ),
        contentPadding = contentPadding,
        interactionSource = interactions,
    ) {
        ProvideTextStyle(
            MaterialTheme.typography.labelLarge.copy(
                fontFamily = IBMPlexMonoFontFamily,
                fontWeight = if (secondary) FontWeight.Medium else FontWeight.SemiBold,
            ),
        ) {
            content()
        }
    }
}

/** Text and icon buttons share this single surface and press response. */
@Composable
private fun Modifier.folioButtonSurface(
    secondary: Boolean,
    enabled: Boolean,
    interactions: MutableInteractionSource,
    shape: Shape,
    containerColor: Color?,
): Modifier {
    val colors = MaterialTheme.colorScheme
    val opacity = if (enabled) 1f else IrideFolio.ButtonDisabledOpacity
    val background = containerColor ?: if (secondary) {
        colors.fillSubtle
    } else {
        colors.textPrimary.copy(alpha = IrideFolio.PrimaryActionFillOpacity)
    }
    return pressScale(interactions, pressedScale = IrideFolio.ButtonPressedScale)
        .clip(shape)
        .background(background.copy(alpha = background.alpha * opacity))
}
