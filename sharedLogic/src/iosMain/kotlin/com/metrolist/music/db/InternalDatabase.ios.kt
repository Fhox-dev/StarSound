package com.metrolist.music.db

import androidx.room3.Room
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

internal actual fun internalDatabaseSQLiteDriver(): SQLiteDriver = BundledSQLiteDriver()

fun buildInternalDatabase(): InternalDatabase =
    buildInternalDatabase(
        Room.databaseBuilder<InternalDatabase>(name = databasePath()),
    )

@OptIn(ExperimentalForeignApi::class)
private fun databasePath(): String {
    val documentsDirectory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return requireNotNull(documentsDirectory?.path) + "/${InternalDatabase.DB_NAME}"
}
