package com.metrolist.music.models

import java.time.YearMonth

/** Preserves Android's java.time callsites while using shared color and edition policies. */
fun reverieMonthPalette(month: YearMonth): ReveriePalette = reverieMonthPalette(month.year, month.monthValue)

fun reverieChapterPalettes(
    month: YearMonth,
    chapters: List<ReverieChapter>,
    artworkColors: Map<ReverieChapter, Int>,
): Map<ReverieChapter, ReveriePalette> =
    reverieChapterPalettes(month.year, month.monthValue, chapters, artworkColors)
