/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.wrapped.pages

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.ui.screens.wrapped.components.AnimatedBackground
import com.metrolist.music.ui.screens.wrapped.components.AutoResizingText
import com.metrolist.music.ui.screens.wrapped.components.ShapeType
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.bbh_bartle
import kotlinx.coroutines.delay

enum class WrappedPlaylistCreationUiState {
    Idle,
    Creating,
    Success,
}

@Composable
fun SharedWrappedPlaylistPage(
    readyText: String,
    playlistTitle: String,
    createLabel: String,
    savedLabel: String,
    artworkDescription: String,
    creationState: WrappedPlaylistCreationUiState,
    artwork: @Composable (Modifier, String) -> Unit,
    onCreate: () -> Unit,
) {
    var startAnimation by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(200)
        startAnimation = true
    }
    val contentAlpha by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 800, delayMillis = 200),
    )

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedBackground(shapeTypes = listOf(ShapeType.Circle))
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp).alpha(contentAlpha),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AutoResizingText(
                text = readyText,
                style = TextStyle(
                    fontFamily = bbh_bartle,
                    fontSize = 40.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    lineHeight = 48.sp,
                ),
            )
            Spacer(modifier = Modifier.height(32.dp))
            artwork(Modifier.size(256.dp).clip(FolioShape(3.dp)), artworkDescription)
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = playlistTitle,
                style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White),
            )
            Spacer(modifier = Modifier.height(48.dp))
            Button(
                onClick = { if (creationState == WrappedPlaylistCreationUiState.Idle) onCreate() },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                modifier = Modifier.height(50.dp),
            ) {
                when (creationState) {
                    WrappedPlaylistCreationUiState.Idle -> Text(
                        text = createLabel,
                        style = TextStyle(color = Color.Black, fontWeight = FontWeight.Bold),
                    )

                    WrappedPlaylistCreationUiState.Creating -> CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.Black,
                        strokeWidth = 2.dp,
                    )

                    WrappedPlaylistCreationUiState.Success -> Text(
                        text = savedLabel,
                        style = TextStyle(color = Color.Black, fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}
