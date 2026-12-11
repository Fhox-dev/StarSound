package com.metrolist.music.db.entities

internal expect fun generatePlatformPlaylistCategoryId(): String

internal fun generatePlaylistCategoryIdSuffix(): String {
    val letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
    return buildString {
        repeat(8) {
            append(letters[kotlin.random.Random.nextInt(letters.length)])
        }
    }
}
