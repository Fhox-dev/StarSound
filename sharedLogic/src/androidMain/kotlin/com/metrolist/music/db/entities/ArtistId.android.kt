package com.metrolist.music.db.entities

import org.apache.commons.lang3.RandomStringUtils

internal actual fun generatePlatformArtistId(): String =
    "LA" + RandomStringUtils.insecure().next(8, true, false)
