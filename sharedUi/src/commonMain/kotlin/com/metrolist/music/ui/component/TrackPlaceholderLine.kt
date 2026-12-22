package com.metrolist.music.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.metrolist.music.shared.ui.IrideDesignTokens

@Composable
fun PlaceholderTextLines() {
    Text(
        text = "",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.clearAndSetSemantics { }.trackPlaceholderLine("", isTitle = true),
    )
    Text(
        text = "",
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.clearAndSetSemantics { }.trackPlaceholderLine("", isTitle = false),
    )
}

/** Let Text measure the actual line, then draw only its placeholder. */
@Composable
fun Modifier.trackPlaceholderLine(text: String, isTitle: Boolean, pulse: State<Float>? = null): Modifier {
    val color = if (isTitle) IrideTitlePlaceholderColor else IrideSubtitlePlaceholderColor
    val line = if (text.isBlank()) fillMaxWidth(if (isTitle) 0.68f else 0.43f) else this
    return line.drawWithContent {
        val height = size.height * 0.65f
        drawRoundRect(
            color = color,
            topLeft = Offset(0f, (size.height - height) / 2f),
            size = Size(size.width, height),
            cornerRadius = CornerRadius(IrideDesignTokens.TextPlaceholderCorner.toPx()),
            alpha = pulse?.value ?: 1f,
        )
    }
}
