/**
 * Iride Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.LocalReducedMotion
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * How the button answers a tap. Each one is a single 0→1 run that ends at rest — nothing here
 * loops, and nothing plays unless the finger asked for it.
 */
enum class IridePressEffect {
    /** Ripple only. */
    None,

    /** Scale punch with a soft overshoot, for a state that just turned on (favourite). */
    Punch,

    /** One full turn, so the icon lands back where it started and a second tap doesn't snap
     *  (shuffle). */
    Spin,

    /** Two rings travelling outward once, like a signal leaving (radio). */
    Pulse,

    /** Damped wobble (game). */
    Shake,

    /** A short hop upward and back (share). */
    Hop,
}

private fun effectDuration(effect: IridePressEffect) = when (effect) {
    IridePressEffect.None -> 0
    IridePressEffect.Punch -> IrideDesignTokens.OutlinePunchDurationMillis
    IridePressEffect.Spin -> IrideDesignTokens.OutlineSpinDurationMillis
    IridePressEffect.Pulse -> IrideDesignTokens.OutlinePulseDurationMillis
    IridePressEffect.Shake -> IrideDesignTokens.OutlineShakeDurationMillis
    IridePressEffect.Hop -> IrideDesignTokens.OutlineHopDurationMillis
}

/**
 * Secondary action button for the New Iride UI's album/playlist headers: a bare icon with a
 * circular ripple, no filled surface and no border — Iride's headers are meant to feel like a
 * tech console, not a Material tonal-button row.
 *
 * [pressEffect] adds a one-shot reaction on top of the ripple; it is skipped entirely under
 * reduced motion, leaving the plain ripple.
 */
@Composable
fun IrideSharedOutlineIconButton(
    onClick: () -> Unit,
    icon: @Composable (contentDescription: String?, tint: Color, modifier: Modifier) -> Unit,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    loading: Boolean = false,
    size: Dp = IrideDesignTokens.OutlineIconButtonSize,
    iconSize: Dp = IrideDesignTokens.OutlineIconSize,
    pressEffect: IridePressEffect = IridePressEffect.None,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    iconOffsetY: Dp = IrideDesignTokens.OutlineIconOffsetY,
) {
    val reducedMotion = LocalReducedMotion.current
    val animated = pressEffect != IridePressEffect.None && !reducedMotion
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    val punchAnimation = rememberIridePunchAnimation(reducedMotion = reducedMotion)

    Box(
        modifier = modifier
            .size(size)
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource ?: remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    if (animated) {
                        if (pressEffect == IridePressEffect.Punch) {
                            punchAnimation.play()
                        } else {
                            scope.launch {
                                progress.snapTo(0f)
                                progress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(
                                        effectDuration(pressEffect),
                                        easing = IrideMotion.EaseOutExpo,
                                    ),
                                )
                            }
                        }
                    }
                    onClick()
                },
            )
            .then(
                if (animated && pressEffect == IridePressEffect.Spin) {
                    Modifier.graphicsLayer {
                        val scale = 1f + sin(PI * progress.value).toFloat() * IrideDesignTokens.OutlineSpinScale
                        scaleX = scale
                        scaleY = scale
                    }
                } else {
                    Modifier
                },
            )
            .then(
                if (animated && pressEffect == IridePressEffect.Pulse) {
                    Modifier.drawBehind {
                        val t = progress.value
                        if (t <= 0f || t >= 1f) return@drawBehind
                        listOf(
                            t,
                            (t - IrideDesignTokens.OutlinePulseSecondRingDelayFraction).coerceAtLeast(0f),
                        ).forEach { ring ->
                            if (ring <= 0f) return@forEach
                            drawCircle(
                                color = tint,
                                radius = this.size.minDimension / 2f * (
                                    IrideDesignTokens.OutlinePulseInitialRadiusFraction +
                                        ring * IrideDesignTokens.OutlinePulseRadiusGrowthFraction
                                ),
                                alpha = (1f - ring) * IrideDesignTokens.OutlinePulseRingOpacity,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = IrideDesignTokens.OutlinePulseStrokeWidth.toPx(),
                                ),
                            )
                        }
                    }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                strokeWidth = IrideDesignTokens.OutlineLoadingStrokeWidth,
                modifier = Modifier.size(iconSize - IrideDesignTokens.OutlineLoadingInset),
                color = tint,
            )
        } else {
            icon(
                contentDescription,
                tint,
                Modifier
                    .size(iconSize)
                    .offset(y = iconOffsetY)
                    .then(
                        if (!animated) {
                            Modifier
                        } else {
                            Modifier.graphicsLayer {
                                val t = progress.value
                                val arc = sin(PI * t).toFloat()
                                when (pressEffect) {
                                    IridePressEffect.Punch -> {
                                        val s = punchAnimation.scale
                                        scaleX = s
                                        scaleY = s
                                    }

                                    IridePressEffect.Spin -> {
                                        rotationZ = IrideDesignTokens.OutlineSpinDegrees * t
                                        val scale = 1f - sin(2f * PI.toFloat() * t) * IrideDesignTokens.OutlineSpinIconScale
                                        scaleX = scale
                                        scaleY = scale
                                    }

                                    IridePressEffect.Shake ->
                                        rotationZ = sin(t * PI.toFloat() * IrideDesignTokens.OutlineShakeCycles) *
                                            IrideDesignTokens.OutlineShakeRotationDegrees * (1f - t)

                                    IridePressEffect.Hop -> translationY =
                                        -arc * IrideDesignTokens.OutlineHopHeight.toPx()

                                    IridePressEffect.Pulse, IridePressEffect.None -> Unit
                                }
                            }
                        },
                    ),
            )
        }
    }
}
