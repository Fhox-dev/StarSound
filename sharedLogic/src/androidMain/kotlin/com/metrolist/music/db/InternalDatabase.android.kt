package com.metrolist.music.db

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

internal actual fun internalDatabaseSQLiteDriver(): SQLiteDriver = BundledSQLiteDriver()

fun buildInternalDatabase(context: Context): InternalDatabase {
    val appContext = context.applicationContext
    val databaseFile = appContext.getDatabasePath(InternalDatabase.DB_NAME)
    return buildInternalDatabase(
        Room.databaseBuilder<InternalDatabase>(
            context = appContext,
            name = databaseFile.absolutePath,
        ),
    )
}
