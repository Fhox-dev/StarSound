/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:JvmName("AppStatPeriod")

package com.metrolist.music.constants

import com.metrolist.music.ui.screens.OptionStats

fun statToPeriod(
    selection: OptionStats,
    test: Int,
): Long =
    statsPeriodStartMillis(
        selection =
            when (selection) {
                OptionStats.WEEKS -> StatsPeriodSelection.WEEKS
                OptionStats.MONTHS -> StatsPeriodSelection.MONTHS
                OptionStats.YEARS -> StatsPeriodSelection.YEARS
                OptionStats.CONTINUOUS -> StatsPeriodSelection.CONTINUOUS
            },
        test = test,
    )
