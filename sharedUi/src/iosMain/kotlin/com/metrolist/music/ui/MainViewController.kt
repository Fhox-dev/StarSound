package com.metrolist.music.ui

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import com.metrolist.music.db.LibrarySortRepository
import com.metrolist.music.db.buildInternalDatabase
import com.metrolist.music.repository.GlobalTop50Service
import com.metrolist.music.ui.screens.library.SharedLibraryApp
import platform.UIKit.UIViewController

/** Native host entry point for the shared library and charts interface. */
fun MainViewController(): UIViewController = ComposeUIViewController {
    val database = remember { buildInternalDatabase() }
    val library = remember(database) { LibrarySortRepository(database) }
    val chartService = remember { GlobalTop50Service(resolveSong = { _, _ -> null }) }
    SharedLibraryApp(library = library, chartService = chartService)
}
