package com.metrolist.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.textPrimary

@Composable
fun SharedGestureWelcomePeek(
    message: String,
    reducedMotion: Boolean,
    amount: Float,
    recovery: Float,
    verticalTravel: Float,
    direction: Float,
    content: @Composable () -> Unit,
) {
    val outlineColor = MaterialTheme.colorScheme.outline
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val hint: @Composable () -> Unit = {
            Text(
                text = message,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, lineHeight = 28.sp),
                color = MaterialTheme.colorScheme.textPrimary,
                modifier = Modifier.align(Alignment.TopCenter).safeDrawingPadding()
                    .padding(top = if (reducedMotion) 0.dp else 18.dp)
                    .graphicsLayer {
                        val hintProgress = (amount * recovery / 0.20f).coerceIn(0f, 1f)
                        alpha = hintProgress
                        translationY = if (reducedMotion) 0f else (1f - hintProgress) * 8.dp.toPx()
                    }.clearAndSetSemantics {},
            )
        }
        if (!reducedMotion) hint()
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val shrink = if (reducedMotion) 0f else amount * recovery
                scaleX = 1f - shrink
                scaleY = 1f - shrink
                translationX = direction * size.width * shrink * 0.65f
                translationY = verticalTravel.coerceIn(-size.height * 0.18f, size.height * 0.18f) *
                    recovery * if (reducedMotion) 0f else 1f
                shape = FolioShape(32.dp * (shrink / 0.12f).coerceIn(0f, 1f))
                clip = true
            }.drawWithContent {
                drawContent()
                val shrink = if (reducedMotion) 0f else amount * recovery
                val visibility = (shrink / 0.12f).coerceIn(0f, 1f)
                if (visibility > 0f) {
                    drawOutline(
                        outline = FolioShape(32.dp * visibility).createOutline(size, layoutDirection, this),
                        color = outlineColor.copy(alpha = 0.55f * visibility),
                        style = Stroke(2.dp.toPx()),
                    )
                }
            },
        ) {
            content()
        }
        if (reducedMotion) hint()
    }
}
