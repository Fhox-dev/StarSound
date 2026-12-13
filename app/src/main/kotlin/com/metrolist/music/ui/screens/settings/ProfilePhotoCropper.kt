/*
 * Adapted from PhotoCropperOverlay.kt in Mochy Music.
 * Mochy Music source is licensed under GPL-3.0.
 * Source: https://github.com/realidkroo/Mochy-Music/blob/52c102646089e7ccbbbf7193ec00f6d73bd9a4a8/app/src/main/kotlin/com/mochyy/mochymusic/ui/screens/setup/PhotoCropperOverlay.kt
 */

package com.metrolist.music.ui.screens.settings

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.ui.component.IrideFolioPrimaryButton
import com.metrolist.music.ui.component.IrideFolioSecondaryButton
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary
import kotlinx.coroutines.launch

private val PhotoCropInset = 20.dp
private val PhotoCropCorner = 28.dp

@Composable
internal fun ProfilePhotoCropper(
    bitmap: Bitmap,
    onCancel: () -> Unit,
    onSelectNewImage: () -> Unit,
    onDone: suspend (Bitmap) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val playerAwareBottomPadding = LocalPlayerAwareWindowInsets.current
        .asPaddingValues()
        .calculateBottomPadding()
    val insetPx = with(density) { PhotoCropInset.toPx() }
    val scope = rememberCoroutineScope()
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var cropCenter by remember { mutableStateOf(Offset.Zero) }
    var cropRadius by remember { mutableStateOf(0f) }
    var saving by remember { mutableStateOf(false) }
    val minRadius = 100f

    LaunchedEffect(containerSize) {
        if (containerSize.width > 0 && cropRadius == 0f) {
            cropCenter = Offset(containerSize.width / 2f, containerSize.height / 2f)
            cropRadius = (minOf(containerSize.width, containerSize.height) / 2f - insetPx)
                .coerceAtLeast(minRadius) * 0.92f
        }
    }
    BackHandler(onBack = onCancel)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF09090A))
            .padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = playerAwareBottomPadding + 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancel) {
                Icon(painterResource(R.drawable.arrow_back), stringResource(R.string.back), tint = Color.White)
            }
            Text(
                text = stringResource(R.string.account_profile_photo_adjust),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = IBMPlexMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .onSizeChanged { containerSize = it }
                .pointerInput(bitmap, containerSize) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        if (containerSize.width == 0 || containerSize.height == 0) return@detectTransformGestures
                        val maxRadius = minOf(
                            containerSize.width / 2f - insetPx,
                            containerSize.height / 2f - insetPx,
                        ).coerceAtLeast(minRadius)
                        val newRadius = (cropRadius * zoom).coerceIn(minRadius, maxRadius)
                        val newCenter = cropCenter + pan
                        fun clamp(value: Float, extent: Int): Float {
                            val low = insetPx + newRadius
                            val high = extent - insetPx - newRadius
                            return if (low >= high) extent / 2f else value.coerceIn(low, high)
                        }
                        cropCenter = Offset(
                            clamp(newCenter.x, containerSize.width),
                            clamp(newCenter.y, containerSize.height),
                        )
                        cropRadius = newRadius
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize().clipToBounds()) {
                val image = bitmap.asImageBitmap()
                val inset = PhotoCropInset.toPx()
                val availableWidth = size.width - inset * 2f
                val availableHeight = size.height - inset * 2f
                val imageScale = minOf(availableWidth / bitmap.width, availableHeight / bitmap.height)
                val scaledWidth = bitmap.width * imageScale
                val scaledHeight = bitmap.height * imageScale
                val left = inset + (availableWidth - scaledWidth) / 2f
                val top = inset + (availableHeight - scaledHeight) / 2f

                clipPath(
                    Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(left, top, left + scaledWidth, top + scaledHeight),
                                cornerRadius = CornerRadius(PhotoCropCorner.toPx(), PhotoCropCorner.toPx()),
                            ),
                        )
                    },
                ) {
                    drawImage(
                        image = image,
                        dstOffset = androidx.compose.ui.unit.IntOffset(left.toInt(), top.toInt()),
                        dstSize = IntSize(scaledWidth.toInt(), scaledHeight.toInt()),
                    )
                }
                drawPath(
                    path = Path().apply {
                        addRect(Rect(0f, 0f, size.width, size.height))
                        addOval(Rect(cropCenter, cropRadius))
                        fillType = PathFillType.EvenOdd
                    },
                    color = Color.Black.copy(alpha = 0.7f),
                )
                drawCircle(
                    color = Color.White,
                    radius = cropRadius,
                    center = cropCenter,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }

        Text(
            text = stringResource(R.string.account_profile_photo_description),
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = IBMPlexMonoFontFamily),
            color = MaterialTheme.colorScheme.textSecondary,
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            IrideFolioSecondaryButton(
                onClick = onSelectNewImage,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(stringResource(R.string.account_profile_photo_select_another))
            }
            IrideFolioPrimaryButton(
                onClick = {
                    if (containerSize.width > 0 && cropRadius > 0f && !saving) {
                        saving = true
                        val center = cropCenter
                        val radius = cropRadius
                        scope.launch {
                            val cropped = runCatching {
                                cropProfileBitmap(bitmap, containerSize, center, radius, insetPx)
                            }.getOrNull()
                            if (cropped != null) onDone(cropped)
                            saving = false
                        }
                    }
                },
                enabled = !saving && cropRadius > 0f,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(
                    text = stringResource(
                        if (saving) R.string.account_profile_photo_saving else R.string.account_profile_photo_done,
                    ),
                    color = MaterialTheme.colorScheme.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

private fun cropProfileBitmap(
    bitmap: Bitmap,
    containerSize: IntSize,
    cropCenter: Offset,
    cropRadius: Float,
    insetPx: Float,
): Bitmap {
    val availableWidth = containerSize.width - insetPx * 2f
    val availableHeight = containerSize.height - insetPx * 2f
    val imageScale = minOf(availableWidth / bitmap.width, availableHeight / bitmap.height)
    val scaledWidth = bitmap.width * imageScale
    val scaledHeight = bitmap.height * imageScale
    val left = insetPx + (availableWidth - scaledWidth) / 2f
    val top = insetPx + (availableHeight - scaledHeight) / 2f
    val normalizedCenterX = (cropCenter.x - left) / imageScale
    val normalizedCenterY = (cropCenter.y - top) / imageScale
    val normalizedRadius = cropRadius / imageScale
    val cropLeft = (normalizedCenterX - normalizedRadius).toInt().coerceIn(0, bitmap.width - 1)
    val cropTop = (normalizedCenterY - normalizedRadius).toInt().coerceIn(0, bitmap.height - 1)
    val cropSize = (normalizedRadius * 2).toInt()
        .coerceAtMost(bitmap.width - cropLeft)
        .coerceAtMost(bitmap.height - cropTop)
        .coerceAtLeast(1)
    return Bitmap.createBitmap(bitmap, cropLeft, cropTop, cropSize, cropSize)
}
