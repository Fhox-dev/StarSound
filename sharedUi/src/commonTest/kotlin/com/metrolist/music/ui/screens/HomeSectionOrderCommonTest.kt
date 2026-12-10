package com.metrolist.music.ui.screens

import kotlin.test.Test
import kotlin.test.assertEquals

class HomeSectionOrderCommonTest {
    private val sections = listOf(
        HomeSection.SpeedDial,
        HomeSection.QuickPicks,
        HomeSection.FromTheCommunity,
        HomeSection.DailyDiscover,
        HomeSection.KeepListening,
        HomeSection.AccountPlaylists,
        HomeSection.ForgottenFavorites,
        HomeSection.SimilarRecommendation(0),
        HomeSection.SimilarRecommendation(1),
        HomeSection.HomePageSection(0),
        HomeSection.HomePageSection(1),
    )

    @Test
    fun defaultOrderRetainsExistingSectionPriority() {
        assertEquals(
            listOf(
                HomeSection.QuickPicks,
                HomeSection.SpeedDial,
                HomeSection.FromTheCommunity,
                HomeSection.DailyDiscover,
                HomeSection.KeepListening,
                HomeSection.AccountPlaylists,
                HomeSection.ForgottenFavorites,
                HomeSection.SimilarRecommendation(0),
                HomeSection.SimilarRecommendation(1),
                HomeSection.HomePageSection(0),
                HomeSection.HomePageSection(1),
            ),
            orderHomeSections(sections, false, false, 0L, false),
        )
    }

    @Test
    fun cachedSpeedDialAndQuickPicksRemainPinnedBeforeRandomizedSections() {
        val ordered = orderHomeSections(sections, false, true, 413L, true)
        assertEquals(HomeSection.SpeedDial, ordered[0])
        assertEquals(HomeSection.QuickPicks, ordered[1])
        assertEquals(sections.size, ordered.size)
        assertEquals(sections.toSet(), ordered.toSet())
    }

    @Test
    fun activeMixtapeHomePageSectionsReceivePriority() {
        val input = listOf(
            HomeSection.SpeedDial,
            HomeSection.QuickPicks,
            HomeSection.HomePageSection(2),
            HomeSection.HomePageSection(4),
        )
        val active = orderHomeSections(input, true, false, 0L, false, setOf(2))
        val inactive = orderHomeSections(input, false, false, 0L, false, setOf(2))
        assertEquals(HomeSection.QuickPicks, active.first())
        assertEquals(HomeSection.QuickPicks, inactive.first())
        assertEquals(1, active.indexOf(HomeSection.HomePageSection(2)))
        assertEquals(2, active.indexOf(HomeSection.SpeedDial))
        assertEquals(1, inactive.indexOf(HomeSection.SpeedDial))
        assertEquals(2, inactive.indexOf(HomeSection.HomePageSection(2)))
    }

    @Test
    fun randomizedOrderIsStableForTheSameSeed() {
        assertEquals(
            orderHomeSections(sections, true, true, 4815162342L, false),
            orderHomeSections(sections, true, true, 4815162342L, false),
        )
    }
}
