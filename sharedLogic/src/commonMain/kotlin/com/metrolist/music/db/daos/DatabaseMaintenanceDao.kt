package com.metrolist.music.db.daos

import androidx.room3.Dao
import androidx.room3.RawQuery
import androidx.room3.RoomRawQuery

@Dao
interface DatabaseMaintenanceDao {
    @RawQuery
    suspend fun raw(query: RoomRawQuery): Int

    suspend fun checkpoint() {
        raw(RoomRawQuery(sql = "PRAGMA wal_checkpoint(FULL)", onBindStatement = {}))
    }
}
