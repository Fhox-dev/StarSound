package com.metrolist.music.ui.menu

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.metrolist.music.R
import com.metrolist.music.constants.ListItemHeight
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.component.ListDialog
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.utils.SharePlatform
import com.metrolist.music.utils.SongLinkResolver

@Composable
internal fun ShareSongDialog(
    mediaMetadata: MediaMetadata,
    onDismiss: () -> Unit,
    onPlatformSelected: () -> Unit,
) {
    val context = LocalContext.current
    val sharePlatforms =
        listOf(
            SharePlatform.YOUTUBE_MUSIC to R.string.share_platform_youtube_music,
            SharePlatform.SPOTIFY to R.string.share_platform_spotify,
            SharePlatform.APPLE_MUSIC to R.string.share_platform_apple_music,
            SharePlatform.SOUNDCLOUD to R.string.share_platform_soundcloud,
        )
    val notFoundMessage = stringResource(R.string.share_link_not_found)

    ListDialog(onDismiss = onDismiss) {
        item {
            Text(
                text = stringResource(R.string.share_choose_platform),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.textSecondary,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.textSecondary.copy(alpha = 0.18f),
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
        items(sharePlatforms) { (platform, labelRes) ->
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier =
                    Modifier.fillMaxWidth()
                        .height(ListItemHeight)
                        .clickable {
                            val youtubeMusicUrl =
                                "https://music.youtube.com/watch?v=${mediaMetadata.id}"
                            val fallbackQuery =
                                listOf(mediaMetadata.title, mediaMetadata.artists.firstOrNull()?.name)
                                    .filterNotNull()
                                    .joinToString(" ")
                            onPlatformSelected()
                            SongLinkResolver.shareLink(
                                context = context,
                                youtubeMusicUrl = youtubeMusicUrl,
                                platform = platform,
                                fallbackQuery = fallbackQuery,
                                notFoundMessage = notFoundMessage,
                            )
                        }
                        .padding(horizontal = 24.dp),
            ) {
                Text(text = stringResource(labelRes), fontSize = 18.sp)
            }
        }
    }
}
