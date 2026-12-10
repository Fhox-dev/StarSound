package com.metrolist.music.ui.screens.performance

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.component.IrideSwitch
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.strokeHairline
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary

/** Shared renderer for the onboarding and performance-settings load preview. */
@Composable
fun SharedMemoryLoadCard(
    load: Float,
    fullMotion: Boolean,
    onFullMotionChange: (Boolean) -> Unit,
    loadLabel: String,
    fullMotionLabel: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = FolioShape(IrideDesignTokens.PerformanceCardCornerRadius)
    val trackShape = FolioShape(IrideDesignTokens.PerformanceLoadTrackCornerRadius)
    MaterialTheme(
        colorScheme = colors.copy(
            background = Color.Black,
            surface = Color.Black,
            onSurface = Color.White,
            onSurfaceVariant = Color.White.copy(alpha = 0.72f),
        ),
    ) {
        Column(
            modifier
                .fillMaxWidth(IrideDesignTokens.PerformanceCardWidthFraction)
                .graphicsLayer { rotationZ = IrideDesignTokens.PerformanceCardRotationDegrees }
                .clip(shape)
                .background(Color.Black)
                .border(
                    IrideDesignTokens.PerformanceCardBorderWidth,
                    MaterialTheme.colorScheme.strokeHairline,
                    shape,
                )
                .padding(
                    horizontal = IrideDesignTokens.PerformanceCardHorizontalPadding,
                    vertical = IrideDesignTokens.PerformanceCardVerticalPadding,
                ),
        ) {
            Text(
                loadLabel,
                color = MaterialTheme.colorScheme.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(
                    top = IrideDesignTokens.PerformanceCardLabelTopPadding,
                    bottom = IrideDesignTokens.PerformanceCardLabelBottomPadding,
                ),
            )
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(IrideDesignTokens.PerformanceLoadTrackHeight)
                    .clip(trackShape)
                    .semantics {
                        progressBarRangeInfo = ProgressBarRangeInfo(load, 0f..1f)
                    },
            ) {
                val radius = CornerRadius(size.height / 2f)
                drawRoundRect(Color.White, cornerRadius = radius)
                val fillWidth = size.width * load.coerceIn(0f, 1f)
                val warningStart = size.width * IrideDesignTokens.PerformanceLoadWarningThreshold
                if (fillWidth > 0f) {
                    val normalWidth = minOf(fillWidth, warningStart)
                    drawRect(
                        IrideDesignTokens.PerformanceLoadNormalColor,
                        size = Size(normalWidth, size.height),
                    )
                    if (fillWidth > warningStart) {
                        drawRect(
                            color = IrideDesignTokens.PerformanceLoadWarningColor,
                            topLeft = Offset(warningStart, 0f),
                            size = Size(fillWidth - warningStart, size.height),
                        )
                    }
                    drawCircle(
                        color = if (fillWidth > warningStart) {
                            IrideDesignTokens.PerformanceLoadWarningColor
                        } else {
                            IrideDesignTokens.PerformanceLoadNormalColor
                        },
                        radius = radius.x,
                        center = Offset(fillWidth - radius.x, radius.y),
                    )
                }
            }
            Row(
                Modifier
                    .padding(top = IrideDesignTokens.PerformanceModeRowTopPadding)
                    .fillMaxWidth()
                    .heightIn(min = IrideDesignTokens.PerformanceModeRowMinimumHeight)
                    .toggleable(
                        fullMotion,
                        role = Role.Switch,
                        onValueChange = onFullMotionChange,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(IrideDesignTokens.PerformanceModeRowSpacing),
            ) {
                Text(
                    fullMotionLabel,
                    Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.textPrimary,
                )
                IrideSwitch(
                    checked = fullMotion,
                    onCheckedChange = null,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
        }
    }
}
