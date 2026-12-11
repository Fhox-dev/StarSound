package com.metrolist.music.db.entities

internal actual fun generatePlatformArtistId(): String =
    "LA" + generateRandomAlphabeticIdSuffix()
