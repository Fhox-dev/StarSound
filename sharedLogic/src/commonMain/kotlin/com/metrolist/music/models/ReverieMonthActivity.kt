package com.metrolist.music.models

const val REVERIE_MIN_TRACKS = 9
const val REVERIE_MIN_MILLIS = 30 * 60_000L
const val REVERIE_MIN_DAYS = 3

fun hasEnoughReverieData(tracks: Int, milliseconds: Long, days: Int): Boolean =
    tracks >= REVERIE_MIN_TRACKS && milliseconds >= REVERIE_MIN_MILLIS && days >= REVERIE_MIN_DAYS

data class ReverieMonthActivity(val month: String, val tracks: Int, val milliseconds: Long, val days: Int) {
    val eligible: Boolean get() = hasEnoughReverieData(tracks, milliseconds, days)
}
