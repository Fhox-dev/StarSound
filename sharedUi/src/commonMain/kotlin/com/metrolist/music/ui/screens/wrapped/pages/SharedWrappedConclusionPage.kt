/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.wrapped.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.ui.screens.wrapped.components.AnimatedBackground
import com.metrolist.music.ui.screens.wrapped.components.ShapeType

@Composable
fun SharedWrappedConclusionPage(
    logoContentDescription: String,
    thankYouText: String,
    specialThanksText: String,
    closeLabel: String,
    logo: @Composable (Modifier, String) -> Unit,
    onClose: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedBackground(elementCount = 30, shapeTypes = listOf(ShapeType.Circle, ShapeType.Line))
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            logo(Modifier.size(96.dp), logoContentDescription)
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = thankYouText,
                style = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = specialThanksText, style = TextStyle(fontSize = 16.sp, color = Color.Gray))
            Spacer(modifier = Modifier.height(48.dp))
            Button(
                onClick = onClose,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
            ) {
                Text(text = closeLabel, style = TextStyle(color = Color.Black, fontWeight = FontWeight.Bold))
            }
        }
    }
}
