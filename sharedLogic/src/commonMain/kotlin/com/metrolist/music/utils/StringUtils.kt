package com.metrolist.music.utils

import okio.ByteString.Companion.encodeUtf8

fun makeTimeString(duration: Long?): String {
    if (duration == null || duration < 0) return ""
    var seconds = duration / 1000
    val days = seconds / 86_400
    seconds %= 86_400
    val hours = seconds / 3_600
    seconds %= 3_600
    val minutes = seconds / 60
    seconds %= 60
    return when {
        days > 0 -> "$days:${hours.twoDigits()}:${minutes.twoDigits()}:${seconds.twoDigits()}"
        hours > 0 -> "$hours:${minutes.twoDigits()}:${seconds.twoDigits()}"
        else -> "$minutes:${seconds.twoDigits()}"
    }
}

/** Human-readable duration like "1h 20min" / "45min" / "30sec", English format. */
fun makeReadableTimeString(durationMs: Long): String {
    val totalSeconds = durationMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}min"
        hours > 0 -> "${hours}h"
        minutes > 0 -> "${minutes}min"
        else -> "${seconds}sec"
    }
}

fun md5(str: String): String = str.encodeUtf8().md5().hex()

fun joinByBullet(vararg str: String?): String = str
    .filterNot { it.isNullOrEmpty() }
    .joinToString(separator = " • ")

private fun Long.twoDigits(): String = if (this < 10) "0$this" else toString()
