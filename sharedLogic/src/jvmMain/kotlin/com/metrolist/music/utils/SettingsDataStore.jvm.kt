package com.metrolist.music.utils

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import okio.FileSystem
import okio.Path.Companion.toPath
import java.io.File

actual fun createSettingsDataStore(path: String?): DataStore<Preferences> {
    val storeFile = path?.let(::File) ?: defaultSettingsFile()
    check(storeFile.parentFile?.isDirectory == true || storeFile.parentFile?.mkdirs() == true) {
        "Unable to create Iride preferences directory: ${storeFile.parentFile}"
    }
    return DataStoreFactory.create(
        storage = OkioStorage(
            fileSystem = FileSystem.SYSTEM,
            serializer = PreferencesSerializer,
            producePath = { storeFile.absolutePath.toPath() },
        ),
    )
}

private fun defaultSettingsFile(): File {
    val userHome = File(requireNotNull(System.getProperty("user.home")))
    val directory = when {
        System.getProperty("os.name").orEmpty().contains("win", ignoreCase = true) -> {
            val roaming = System.getenv("APPDATA")?.let(::File) ?: File(userHome, "AppData/Roaming")
            File(roaming, "Iride")
        }

        System.getProperty("os.name").orEmpty().contains("mac", ignoreCase = true) ->
            File(userHome, "Library/Application Support/Iride")

        else -> {
            val dataHome = System.getenv("XDG_DATA_HOME")?.let(::File) ?: File(userHome, ".local/share")
            File(dataHome, "iride")
        }
    }
    return File(directory, "settings.preferences_pb")
}
