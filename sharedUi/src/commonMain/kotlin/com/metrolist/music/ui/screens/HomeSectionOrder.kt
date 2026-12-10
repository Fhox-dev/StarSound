package com.metrolist.music.ui.screens

import kotlin.random.Random

/** Orders populated Home sections while keeping cached and quick-pick shelves anchored. */
fun orderHomeSections(
    sections: List<HomeSection>,
    chipActive: Boolean,
    randomize: Boolean,
    randomSeed: Long,
    hasCachedSpeedDial: Boolean,
    mixtapeSectionIndices: Set<Int> = emptySet(),
): List<HomeSection> {
    val sorted =
        if (randomize) {
            sections.sortedByDescending { section ->
                val sectionRandom = Random(randomSeed + section.id.hashCode())
                val base =
                    when (section) {
                        HomeSection.SpeedDial,
                        HomeSection.QuickPicks,
                        HomeSection.DailyDiscover,
                        -> 500
                        HomeSection.KeepListening,
                        HomeSection.AccountPlaylists,
                        HomeSection.ForgottenFavorites,
                        HomeSection.FromTheCommunity,
                        -> 300
                        is HomeSection.HomePageSection -> {
                            if (chipActive && section.index in mixtapeSectionIndices) 1000 else 100
                        }
                        else -> 100
                    }
                val modifier =
                    when (section) {
                        HomeSection.SpeedDial,
                        HomeSection.QuickPicks,
                        HomeSection.DailyDiscover,
                        -> sectionRandom.nextInt(-200, 400)
                        HomeSection.KeepListening,
                        HomeSection.AccountPlaylists,
                        HomeSection.ForgottenFavorites,
                        HomeSection.FromTheCommunity,
                        -> sectionRandom.nextInt(-100, 400)
                        is HomeSection.HomePageSection -> sectionRandom.nextInt(-50, 50)
                        else -> sectionRandom.nextInt(-50, 50)
                    }
                base + modifier
            }
        } else {
            val defaultOrder =
                mapOf(
                    HomeSection.SpeedDial to 100,
                    HomeSection.QuickPicks to 90,
                    HomeSection.FromTheCommunity to 80,
                    HomeSection.DailyDiscover to 70,
                    HomeSection.KeepListening to 60,
                    HomeSection.AccountPlaylists to 50,
                    HomeSection.ForgottenFavorites to 40,
                )
            sections.sortedByDescending { section ->
                when (section) {
                    is HomeSection.SimilarRecommendation -> 30 - section.index
                    is HomeSection.HomePageSection -> {
                        if (chipActive && section.index in mixtapeSectionIndices) {
                            1000 - section.index
                        } else {
                            20 - section.index
                        }
                    }
                    else -> defaultOrder[section] ?: 0
                }
            }
        }

    return buildList(sections.size) {
        if (hasCachedSpeedDial && HomeSection.SpeedDial in sections) add(HomeSection.SpeedDial)
        if (HomeSection.QuickPicks in sections) add(HomeSection.QuickPicks)
        addAll(
            sorted.filter { section ->
                !(hasCachedSpeedDial && section == HomeSection.SpeedDial) &&
                    section != HomeSection.QuickPicks
            },
        )
    }
}
