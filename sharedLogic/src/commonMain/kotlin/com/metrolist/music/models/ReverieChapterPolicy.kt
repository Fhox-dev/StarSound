package com.metrolist.music.models

const val REVERIE_CHAPTER_MILLIS = 10_000L
const val REVERIE_DISSOLVE_MILLIS = 800L

fun reverieChapterAt(positionMillis: Long, chapterCount: Int): Int =
    (positionMillis.coerceAtLeast(0) / REVERIE_CHAPTER_MILLIS)
        .coerceAtMost((chapterCount - 1).coerceAtLeast(0).toLong()).toInt()
