package com.metrolist.music.models

data class ReverieEdition(val primary: Int, val figureVariant: Int, val typographyVariant: Int)

private val reveriePigments = intArrayOf(
    0xFF6A8BA9.toInt(), 0xFFB77587.toInt(), 0xFF819D79.toInt(), 0xFF9DA56F.toInt(),
    0xFF6B9C8A.toInt(), 0xFFCC9276.toInt(), 0xFFC79D55.toInt(), 0xFFC7816E.toInt(),
    0xFF92965B.toInt(), 0xFFB47A4F.toInt(), 0xFF886C9D.toInt(), 0xFF628F89.toInt(),
)

/** Calendar-based art direction stays identical when a month is reopened. */
fun reverieEdition(year: Int, monthNumber: Int): ReverieEdition {
    require(monthNumber in 1..12)
    val serial = year.toLong() * 12 + monthNumber - 1
    return ReverieEdition(
        primary = reveriePigments[monthNumber - 1],
        figureVariant = positiveModulo(serial, 9),
        typographyVariant = positiveModulo(serial, 3),
    )
}

fun reverieChapterOrder(
    year: Int,
    monthNumber: Int,
    available: List<ReverieChapter>,
): List<ReverieChapter> {
    require(monthNumber in 1..12)
    val serial = year.toLong() * 12 + monthNumber - 1
    val data = listOf(ReverieChapter.TIME, ReverieChapter.RHYTHM, ReverieChapter.GENRES, ReverieChapter.COLOURS)
    val ordered = data.drop(positiveModulo(serial, data.size)) + data.take(positiveModulo(serial, data.size))
    val highlights = if (serial % 2L == 0L) listOf(ReverieChapter.ALBUM, ReverieChapter.ARTIST)
        else listOf(ReverieChapter.ARTIST, ReverieChapter.ALBUM)
    return (listOf(ReverieChapter.OVERTURE) + ordered + highlights + ReverieChapter.SONG + ReverieChapter.POSTER)
        .filter { it in available }
}

internal fun positiveModulo(value: Long, modulus: Int): Int =
    (((value % modulus) + modulus) % modulus).toInt()

internal fun positiveModulo(value: Int, modulus: Int): Int =
    (((value % modulus) + modulus) % modulus)
