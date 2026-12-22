package com.metrolist.music.repository

import com.metrolist.innertube.models.SongItem
import com.metrolist.music.data.remote.DailyChart
import kotlin.time.Clock

data class ChartState(
    val chart: DailyChart? = null,
    val refreshing: Boolean = false,
    val refreshFailed: Boolean = false,
    val sourceMissing: Boolean = false,
)

enum class ChartTrackStatus { LOADING, READY, UNAVAILABLE, FAILED }

data class ChartTrackState(
    val status: ChartTrackStatus,
    val song: SongItem? = null,
    val checkedAt: Long = Clock.System.now().toEpochMilliseconds(),
) {
    fun freshSong(now: Long): SongItem? = song?.takeIf { now - checkedAt in 0..30L * 86_400_000 }
}
