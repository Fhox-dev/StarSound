/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.entities

import androidx.room3.Embedded
import androidx.room3.Relation

data class PlaylistSong(
    @Embedded val map: PlaylistSongMap,
    @Relation(
        parentColumns = ["songId"],
        entityColumns = ["id"],
        entity = SongEntity::class,
    )
    val song: Song,
)
