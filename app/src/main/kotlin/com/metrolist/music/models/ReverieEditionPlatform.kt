package com.metrolist.music.models

import java.time.YearMonth

/** Android calendar adapter for the shared deterministic edition policy. */
fun reverieEdition(month: YearMonth): ReverieEdition = reverieEdition(month.year, month.monthValue)

fun reverieChapterOrder(month: YearMonth, available: List<ReverieChapter>): List<ReverieChapter> =
    reverieChapterOrder(month.year, month.monthValue, available)
