package com.metrolist.music.ui.utils

/** Decimal GB with one fractional digit at most, independent of the device locale. */
fun formatFileSize(sizeBytes: Long): String {
    if (sizeBytes <= 0L) return "0 GB"
    val tenth = 100_000_000L
    if (sizeBytes < tenth) return "<0.1 GB"
    val tenths = sizeBytes / tenth + if (sizeBytes % tenth >= tenth / 2) 1 else 0
    val whole = tenths / 10
    val digit = tenths % 10
    return if (digit == 0L) "$whole GB" else "$whole.$digit GB"
}

fun numberFormatter(n: Int): String = numberFormatter(n.toLong())

fun numberFormatter(n: Long): String {
    val value = n.toString()
    val digitStart = if (value.startsWith('-')) 1 else 0
    return buildString(value.length + value.length / 3) {
        value.forEachIndexed { index, char ->
            if (index > digitStart && (value.length - index) % 3 == 0) append('.')
            append(char)
        }
    }
}
