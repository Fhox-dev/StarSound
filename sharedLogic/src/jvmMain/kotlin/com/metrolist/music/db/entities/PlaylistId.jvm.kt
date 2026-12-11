package com.metrolist.music.db.entities

internal actual fun generatePlatformPlaylistId(): String =
    "LP" + generateRandomAlphabeticIdSuffix()
