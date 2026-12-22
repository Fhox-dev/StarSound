package com.iride.web

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.metrolist.music.db.InternalDatabase
import com.metrolist.music.db.LibrarySortRepository
import com.metrolist.music.db.buildInternalDatabase
import com.metrolist.music.repository.GlobalTop50Service
import com.metrolist.music.ui.screens.library.SharedLibraryApp
import com.metrolist.music.ui.theme.IrideSharedTheme
import com.metrolist.music.ui.utils.LocalReducedMotion

/** Web host for the existing shared Compose library app used by desktop and iOS. */
@Composable
fun IrideWebApp() {
    var database by remember { mutableStateOf<InternalDatabase?>(null) }
    var initializationError by remember { mutableStateOf<String?>(null) }
    val reducedMotion = remember { browserPrefersReducedMotion() }

    LaunchedEffect(Unit) {
        runCatching { buildInternalDatabase() }
            .onSuccess { database = it }
            .onFailure { initializationError = it.message ?: "Errore nell'archivio locale." }
    }

    DisposableEffect(database) {
        onDispose { database?.close() }
    }

    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        val activeDatabase = database
        if (activeDatabase != null) {
            val library = remember(activeDatabase) { LibrarySortRepository(activeDatabase) }
            val chartService = remember { GlobalTop50Service(resolveSong = { _, _ -> null }) }
            SharedLibraryApp(library = library, chartService = chartService)
        } else {
            IrideSharedTheme {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(initializationError ?: "Apertura dell'archivio locale…")
                }
            }
        }
    }
}

internal expect fun browserPrefersReducedMotion(): Boolean
