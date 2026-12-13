/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils.spotify.account

import com.metrolist.music.constants.FavoriteSourcePriority
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

object FavoriteOrderPolicy {
    fun mergeOrders(
        youtube: List<String>,
        spotify: List<String>,
        priority: FavoriteSourcePriority,
    ): List<String> = when (priority) {
        FavoriteSourcePriority.SPOTIFY -> spotify + youtube
        FavoriteSourcePriority.AUTOMATIC,
        FavoriteSourcePriority.YOUTUBE_MUSIC -> youtube + spotify
    }.distinct()

    fun initialLibraryDate(spotify: Boolean, index: Int): LocalDateTime =
        LocalDateTime(2000, if (spotify) 2 else 1, 25, 0, 0)
            .toInstant(TimeZone.UTC)
            .minus(index.toLong(), DateTimeUnit.SECOND)
            .toLocalDateTime(TimeZone.UTC)

    fun libraryOrderDate(date: LocalDateTime?, spotifyFirst: Boolean): LocalDateTime? =
        if (!spotifyFirst && date?.year == 2000) {
            when (date.month.ordinal + 1) {
                1 -> date.withMonthAndDay(Month.FEBRUARY, minOf(date.day, 29))
                2 -> date.withMonthAndDay(Month.JANUARY)
                else -> date
            }
        } else {
            date
        }

    private fun LocalDateTime.withMonthAndDay(month: Month, day: Int = this.day): LocalDateTime =
        LocalDateTime(year, month.ordinal + 1, day, hour, minute, second, nanosecond)
}
