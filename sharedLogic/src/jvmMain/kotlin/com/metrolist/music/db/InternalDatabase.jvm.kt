package com.metrolist.music.db

import androidx.room3.Room
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import java.io.File

internal actual fun internalDatabaseSQLiteDriver(): SQLiteDriver = BundledSQLiteDriver()

fun buildInternalDatabase(): InternalDatabase {
    val home = File(requireNotNull(System.getProperty("user.home")))
    val appDataDirectory = when {
        System.getProperty("os.name").orEmpty().contains("win", ignoreCase = true) -> {
            val roaming = System.getenv("APPDATA")?.let(::File)
                ?: File(home, "AppData/Roaming")
            File(roaming, "Iride")
        }

        System.getProperty("os.name").orEmpty().contains("mac", ignoreCase = true) ->
            File(home, "Library/Application Support/Iride")

        else -> {
            val dataHome = System.getenv("XDG_DATA_HOME")?.let(::File)
                ?: File(home, ".local/share")
            File(dataHome, "iride")
        }
    }
    check(appDataDirectory.isDirectory || appDataDirectory.mkdirs()) {
        "Unable to create Iride database directory: $appDataDirectory"
    }
    return buildInternalDatabase(
        Room.databaseBuilder<InternalDatabase>(
            name = File(appDataDirectory, InternalDatabase.DB_NAME).absolutePath,
        ),
    )
}
