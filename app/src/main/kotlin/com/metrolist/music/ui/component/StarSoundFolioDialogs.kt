package com.metrolist.music.ui.component

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.metrolist.music.ui.theme.SatoshiFontFamily
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.rememberReducedMotion
import java.util.function.Consumer
import kotlin.math.roundToInt

/** Immersive editors own their viewport and keyboard insets, independently of the mini player. */
@Composable
fun StarSoundFolioEditorDialog(
    onDismiss: () -> Unit,
    dismissEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = { if (dismissEnabled) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = dismissEnabled,
            dismissOnClickOutside = false,
        ),
    ) {
        val backGesture = rememberStarSoundFolioBackGestureState()
        StarSoundFolioBackGestureHandler(
            state = backGesture,
            enabled = dismissEnabled,
            onBack = onDismiss,
        )
        Surface(
            modifier = Modifier.fillMaxSize().starSoundFolioBackMotion(backGesture),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.textPrimary,
        ) {
            Box(
                modifier = Modifier.fillMaxSize()
                    .irideSurfaceGrain(StarSoundFolio.BackgroundGrainOpacity)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                            .union(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                            .union(WindowInsets.ime),
                    ),
                contentAlignment = Alignment.TopCenter,
            ) {
                CompositionLocalProvider(
                    LocalPlayerAwareWindowInsets provides WindowInsets(0, 0, 0, 0),
                    LocalScreenFrostBackground provides null,
                    LocalScreenFrostBackdrop provides null,
                    LocalFolioButtonBackdrop provides null,
                    LocalArtworkContentColor provides MaterialTheme.colorScheme.textPrimary,
                    LocalStarSoundFolioScrimColor provides MaterialTheme.colorScheme.background,
                ) {
                    Box(Modifier.widthIn(max = StarSoundFolio.EditorMaxWidth).fillMaxSize()) { content() }
                }
            }
        }
    }
}

/** Shared window and surface for every IRIDE popup, including updates and input/list dialogs. */
@Composable
fun StarSoundFolioDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
    visible: Boolean = true,
    backGestureEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = visible
    val transition = rememberTransition(visibility, label = "Folio dialog")
    val reveal by transition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = when {
                    reducedMotion -> 0
                    targetState -> IrideMotion.Medium
                    else -> IrideMotion.Quick
                },
                easing = FastOutSlowInEasing,
            )
        },
        label = "Folio dialog reveal",
    ) { if (it) 1f else 0f }
    if (!visible && visibility.isIdle) return

    Dialog(
        onDismissRequest = { if (visible) onDismissRequest() },
        properties = properties,
    ) {
        val backGesture = rememberStarSoundFolioBackGestureState()
        StarSoundFolioBackGestureHandler(
            state = backGesture,
            enabled = visible && backGestureEnabled && properties.dismissOnBackPress,
            onBack = onDismissRequest,
        )
        FolioModalBackdrop(dimWithWindow = true, progress = { reveal })
        val typography = MaterialTheme.typography
        MaterialTheme(
            typography = typography.copy(
                headlineSmall = typography.headlineSmall.copy(fontFamily = SatoshiFontFamily, fontWeight = FontWeight.SemiBold),
                titleLarge = typography.titleLarge.copy(fontFamily = SatoshiFontFamily, fontWeight = FontWeight.SemiBold),
            ),
        ) {
            Surface(
                modifier = Modifier
                    .padding(StarSoundFolio.DialogOuterPadding)
                    .widthIn(max = StarSoundFolio.DialogMaxWidth)
                    .fillMaxWidth()
                    .then(modifier)
                    .starSoundFolioBackMotion(backGesture)
                    .graphicsLayer {
                        alpha = reveal
                        scaleX = 0.96f + 0.04f * reveal
                        scaleY = scaleX
                    },
                shape = StarSoundFolio.DialogShape,
                color = MaterialTheme.colorScheme.folioModalSurface,
                contentColor = MaterialTheme.colorScheme.textPrimary,
            ) {
                Box(
                    modifier = Modifier
                        .irideSurfaceGrain(StarSoundFolio.SurfaceGrainOpacity)
                        .starSoundFolioPanelBorder(StarSoundFolio.DialogShape),
                    propagateMinConstraints = true,
                ) {
                    ProvideTextStyle(MaterialTheme.typography.bodyMedium) { content() }
                }
            }
        }
    }
}

internal val ColorScheme.folioModalSurface
    get() = textPrimary.copy(alpha = StarSoundFolio.ModalSurfaceTintOpacity).compositeOver(background)

private const val FolioModalBlurRadiusPx = 24
private const val FolioModalBlurDim = 0.24f
internal const val FolioModalDim = 0.38f

/** The sheet draws its own animated scrim, while a dialog uses the window's dim layer. */
@Composable
internal fun FolioModalBackdrop(
    dimWithWindow: Boolean = false,
    progress: () -> Float,
) {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    val lightweight = LocalPerformance.current.glass
    val canBlur = !lightweight && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    if (!dimWithWindow && !canBlur) return

    val manager = window.windowManager
    var blurEnabled by remember(window, canBlur) {
        mutableStateOf(canBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && manager.isCrossWindowBlurEnabled)
    }
    val latestProgress by rememberUpdatedState(progress)

    DisposableEffect(window, canBlur, dimWithWindow) {
        val attributes = window.attributes
        val managedFlags =
            (if (dimWithWindow) WindowManager.LayoutParams.FLAG_DIM_BEHIND else 0) or
                (if (canBlur) WindowManager.LayoutParams.FLAG_BLUR_BEHIND else 0)
        val originalFlags = attributes.flags and managedFlags
        val originalDim = attributes.dimAmount
        val originalAnimations = attributes.windowAnimations
        val originalBlurRadius =
            if (canBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) attributes.blurBehindRadius else 0
        attributes.flags = attributes.flags or managedFlags
        if (dimWithWindow) {
            attributes.dimAmount = 0f
            attributes.windowAnimations = 0
        }
        val listener = Consumer<Boolean> { blurEnabled = it }
        if (canBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            attributes.blurBehindRadius = 0
            manager.addCrossWindowBlurEnabledListener(listener)
        }
        window.attributes = attributes

        onDispose {
            val current = window.attributes
            current.flags = (current.flags and managedFlags.inv()) or originalFlags
            if (dimWithWindow) {
                current.dimAmount = originalDim
                current.windowAnimations = originalAnimations
            }
            if (canBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                manager.removeCrossWindowBlurEnabledListener(listener)
                current.blurBehindRadius = originalBlurRadius
            }
            window.attributes = current
        }
    }

    LaunchedEffect(window, canBlur, dimWithWindow) {
        snapshotFlow {
            val fraction = latestProgress().coerceIn(0f, 1f)
            val radius = if (blurEnabled) (FolioModalBlurRadiusPx * fraction).roundToInt() else 0
            val dim = if (dimWithWindow) fraction * (if (blurEnabled) FolioModalBlurDim else FolioModalDim) else 0f
            radius to dim
        }.collect { (radius, dim) ->
            val attributes = window.attributes
            var changed = false
            if (canBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && attributes.blurBehindRadius != radius) {
                attributes.blurBehindRadius = radius
                changed = true
            }
            if (dimWithWindow && attributes.dimAmount != dim) {
                attributes.dimAmount = dim
                changed = true
            }
            if (changed) window.attributes = attributes
        }
    }
}

/** Material-style slots are adapted to the same Folio popup as [DefaultDialog]. */
@Composable
fun StarSoundFolioAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
) {
    DefaultDialog(
        onDismiss = onDismissRequest,
        modifier = modifier,
        icon = icon,
        title = title,
        properties = properties,
        horizontalAlignment = androidx.compose.ui.Alignment.Start,
        buttons = {
            dismissButton?.invoke()
            confirmButton()
        },
    ) { text?.invoke() }
}
