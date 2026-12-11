package com.metrolist.music.db.entities

internal actual fun generatePlatformPlaylistCategoryId(): String =
    "PC" + generateRandomAlphabeticIdSuffix()
