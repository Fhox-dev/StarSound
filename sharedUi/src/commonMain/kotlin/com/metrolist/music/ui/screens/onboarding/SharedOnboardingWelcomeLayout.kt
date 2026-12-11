package com.metrolist.music.ui.screens.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.screens.welcomeEntrance
import com.metrolist.music.ui.theme.textSecondary

@Composable
fun SharedOnboardingWelcomeLayout(
    entrance: Animatable<Float, *>,
    floatPhase: Animatable<Float, *>?,
    visible: Boolean,
    caption: String,
    viewportModifier: Modifier = Modifier,
    trackVisibilityModifier: Modifier = Modifier,
    wordmark: @Composable (Modifier) -> Unit,
    record: @Composable (recordSize: Dp, visible: Boolean, entranceCompleted: Boolean, modifier: Modifier) -> Unit,
    lyrics: @Composable (modifier: Modifier) -> Unit,
    track: @Composable (sceneReady: Boolean, modifier: Modifier) -> Unit,
    continueButton: @Composable (sceneReady: Boolean, modifier: Modifier) -> Unit,
) {
    val recordEntering by remember(entrance) { derivedStateOf { entrance.value >= 0.35f } }
    val sceneReady by remember(entrance) { derivedStateOf { entrance.value >= 0.94f } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 720.dp
        val sceneWidth = (minOf(maxWidth, 520.dp) - 56.dp).coerceAtLeast(1.dp)
        val recordSize = (maxHeight * (if (compact) 0.25f else 0.27f)).coerceIn(112.dp, 216.dp)
            .coerceAtMost(sceneWidth * 0.66f)
        val lyricsHeight = (maxHeight * 0.22f).coerceIn(132.dp, 166.dp)
        Column(
            Modifier.align(Alignment.TopCenter).widthIn(max = 520.dp).fillMaxSize()
                .padding(horizontal = 28.dp, vertical = if (compact) 12.dp else 24.dp),
        ) {
            Column(
                Modifier.weight(1f).fillMaxWidth().then(viewportModifier)
                    .verticalScroll(rememberScrollState()).padding(top = if (compact) 8.dp else 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                wordmark(
                    Modifier.width(minOf(sceneWidth * 0.86f, 288.dp)).aspectRatio(3.3427f)
                        .welcomeEntrance(entrance, start = 0.02f, end = 0.42f, tilt = -2f),
                )
                Text(
                    caption,
                    color = MaterialTheme.colorScheme.textSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp)
                        .welcomeEntrance(entrance, start = 0.14f, end = 0.51f, tilt = -1f),
                )
                Column(
                    Modifier.fillMaxWidth().padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    record(
                        recordSize,
                        visible && recordEntering,
                        entrance.value >= 1f,
                        Modifier.width(recordSize * 1.45f)
                            .welcomeEntrance(entrance, start = 0.25f, end = 0.69f, tilt = -6f, floatPhase = floatPhase),
                    )
                    lyrics(
                        Modifier.fillMaxWidth(0.96f).height(lyricsHeight)
                            .welcomeEntrance(entrance, start = 0.39f, end = 0.81f, tilt = 3f, floatPhase = floatPhase),
                    )
                    track(
                        sceneReady,
                        Modifier.fillMaxWidth().then(trackVisibilityModifier)
                            .welcomeEntrance(
                                entrance,
                                start = 0.53f,
                                end = 0.93f,
                                tilt = -1.5f,
                                floatPhase = floatPhase,
                                floatIndex = 1,
                            ),
                    )
                }
            }
            continueButton(
                sceneReady,
                Modifier.padding(top = 12.dp).welcomeEntrance(entrance, start = 0.70f, end = 1f),
            )
        }
    }
}
