package com.metrolist.music.ui.screens

import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.pages.ChartsPage

/** Keep the same server heading lookup and song-only projection used by Android Explore. */
fun ChartsPage.topMusicVideoSongs(): List<SongItem>? =
    sections
        .find { it.title == "Top music videos" }
        ?.items
        ?.filterIsInstance<SongItem>()
