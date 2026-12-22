/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.entities

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.metrolist.music.db.currentLocalDateTime
import kotlinx.datetime.LocalDateTime

@Entity(tableName = "playlist_category")
data class PlaylistCategoryEntity(
    @PrimaryKey val id: String = generateCategoryId(),
    @ColumnInfo(index = true) val playlistId: String,
    val name: String,
    val colorHex: String? = null,
    val position: Int = 0,
    val isAuto: Boolean = false,
    val createdAt: LocalDateTime? = currentLocalDateTime(),
) {
    companion object {
        fun generateCategoryId() = "PC" + generateRandomAlphabeticIdSuffix()
    }
}
