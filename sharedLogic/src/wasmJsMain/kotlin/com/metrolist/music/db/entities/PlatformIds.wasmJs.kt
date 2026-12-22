package com.metrolist.music.db.entities

internal actual fun generatePlatformArtistId(): String = "LA" + generateRandomAlphabeticIdSuffix()

internal actual fun generatePlatformPlaylistId(): String = "LP" + generateRandomAlphabeticIdSuffix()

internal actual fun generatePlatformPlaylistCategoryId(): String = "PC" + generateRandomAlphabeticIdSuffix()
