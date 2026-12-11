/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.datetime.LocalDateTime

@Entity(
    tableName = "event",
    foreignKeys = [
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["songId"]),
        Index(value = ["timestamp"]),
        Index(value = ["songId", "timestamp"]),
    ],
)
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo val songId: String,
    @ColumnInfo(defaultValue = "0") val timestamp: LocalDateTime,
    val playTime: Long,
)

data class RotationSongStats(
    val songId: String,
    val playTime: Long,
)

data class AlbumPlayEvent(
    val songId: String,
    val songIndex: Int,
    val timestamp: LocalDateTime,
)

data class GlobalAlbumPlayEvent(
    val songId: String,
    val albumId: String,
    val timestamp: LocalDateTime,
)
