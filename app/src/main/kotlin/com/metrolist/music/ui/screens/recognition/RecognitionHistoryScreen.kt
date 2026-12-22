/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.screens.recognition

import com.metrolist.music.navigation.AppRoutes
import java.time.format.FormatStyle
import java.time.LocalDateTime
import androidx.compose.ui.platform.LocalConfiguration
import com.metrolist.music.ui.component.StarSoundFolioPrimaryButton
import com.metrolist.music.ui.component.StarSoundFolioSecondaryButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.metrolist.music.LocalDatabase
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.db.entities.RecognitionHistory
import com.metrolist.music.ui.component.DefaultDialog
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageLayout
import com.metrolist.music.ui.component.detailItemEntrance
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.screens.recognition.RecognitionHistoryRowPresentation
import com.metrolist.music.ui.screens.recognition.sharedRecognitionHistoryContent
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecognitionHistoryScreen(navController: NavController) {
    val database = LocalDatabase.current
    val menuState = LocalMenuState.current
    val coroutineScope = rememberCoroutineScope()

    val historyItems by database.recognitionHistory().collectAsState(initial = emptyList())
    var showClearDialog by remember { mutableStateOf(false) }
    var itemToDelete by remember { mutableStateOf<RecognitionHistory?>(null) }
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)
    }
    val rows = historyItems.map { item ->
        val date = item.recognizedAt
        RecognitionHistoryRowPresentation(
            key = item.id.toString(),
            title = item.title,
            artist = item.artist,
            recognizedAtLabel = LocalDateTime.of(
                date.year,
                date.month.ordinal + 1,
                date.day,
                date.hour,
                date.minute,
                date.second,
                date.nanosecond,
            ).format(dateFormatter),
            coverArtUrl = item.coverArtUrl,
        )
    }

    if (showClearDialog) {
        DefaultDialog(
            onDismiss = { showClearDialog = false },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.delete),
                    contentDescription = null,
                )
            },
            title = { Text(stringResource(R.string.clear_recognition_history)) },
            buttons = {
                StarSoundFolioSecondaryButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
                StarSoundFolioPrimaryButton(
                    onClick = {
                        coroutineScope.launch(Dispatchers.IO) {
                            database.clearRecognitionHistory()
                        }
                        showClearDialog = false
                    }
                ) {
                    Text(stringResource(R.string.clear))
                }
            },
        ) {
            Text(
                text = stringResource(R.string.clear_recognition_history_confirm),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    itemToDelete?.let { item ->
        DefaultDialog(
            onDismiss = { itemToDelete = null },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.delete),
                    contentDescription = null,
                )
            },
            title = { Text(stringResource(R.string.delete)) },
            buttons = {
                StarSoundFolioSecondaryButton(onClick = { itemToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
                StarSoundFolioPrimaryButton(
                    onClick = {
                        coroutineScope.launch(Dispatchers.IO) {
                            database.deleteRecognitionHistoryById(item.id)
                        }
                        itemToDelete = null
                    }
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
        ) {
            Text(
                text = stringResource(R.string.delete_playlist_confirm, item.title),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    val windowInsets = LocalPlayerAwareWindowInsets.current
    val emptyHistoryLabel = stringResource(R.string.recognition_history_empty)
    val emptyHistoryIcon = painterResource(R.drawable.history)
    val deleteHistoryIcon = painterResource(R.drawable.delete)
    val deleteHistoryDescription = stringResource(R.string.delete_from_history)

    Box(modifier = Modifier.fillMaxSize()) {
        IridePageLayout(
            titleRes = R.string.recognition_history,
            showTopBar = true,
            navigationIcon = if (gestureNavigationEnabled()) null else ({ IridePageBackButton(navController) }),
            bottomPadding = windowInsets.asPaddingValues().calculateBottomPadding(),
            actions = {
                if (historyItems.isNotEmpty()) {
                    IconButton(onClick = { showClearDialog = true }, onLongClick = { showClearDialog = true }) {
                        Icon(
                            painter = painterResource(R.drawable.clear_all),
                            contentDescription = stringResource(R.string.clear_recognition_history),
                        )
                    }
                }
            },
        ) {
            sharedRecognitionHistoryContent(
                rows = rows,
                emptyLabel = emptyHistoryLabel,
                emptyIcon = emptyHistoryIcon,
                deleteIcon = deleteHistoryIcon,
                deleteContentDescription = deleteHistoryDescription,
                itemModifier = { Modifier.detailItemEntrance() },
                artworkContent = { row, artworkModifier ->
                    AsyncImage(
                        model = row.coverArtUrl,
                        contentDescription = null,
                        modifier = artworkModifier,
                        contentScale = ContentScale.Crop,
                    )
                },
                onItemClick = { row ->
                    val searchQuery = "${row.title} ${row.artist}"
                    navController.navigate(AppRoutes.search(searchQuery))
                },
                onDelete = { row ->
                    itemToDelete = historyItems.firstOrNull { it.id.toString() == row.key }
                }
            )
        }
    }
}
