package com.metrolist.desktop

import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.metrolist.music.db.LibrarySortRepository
import com.metrolist.music.db.buildInternalDatabase
import com.metrolist.music.repository.GlobalTop50Service
import com.metrolist.music.ui.screens.library.SharedLibraryApp

fun main() = application {
    val database = remember { buildInternalDatabase() }
    val library = remember(database) { LibrarySortRepository(database) }
    val chartService = remember { GlobalTop50Service(resolveSong = { _, _ -> null }) }

    Window(
        onCloseRequest = {
            database.close()
            exitApplication()
        },
        title = "Iride",
        state = rememberWindowState(width = 1120.dp, height = 780.dp),
    ) {
        SharedLibraryApp(library = library, chartService = chartService)
    }
}
