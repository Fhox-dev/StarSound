package com.metrolist.music.db

import androidx.room3.Room
import androidx.sqlite.SQLiteDriver
import com.iride.database.createSQLiteWasmWorker

internal actual fun internalDatabaseSQLiteDriver(): SQLiteDriver = createSQLiteWasmWorker()

/** Opens the same Room schema in browser OPFS through the project's SQLite worker. */
fun buildInternalDatabase(): InternalDatabase =
    buildInternalDatabase(Room.databaseBuilder<InternalDatabase>(name = InternalDatabase.DB_NAME))
