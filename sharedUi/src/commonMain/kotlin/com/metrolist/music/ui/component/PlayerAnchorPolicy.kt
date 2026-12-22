package com.metrolist.music.ui.component

const val expandedAnchor = 2
const val collapsedAnchor = 1
const val dismissedAnchor = 0

fun persistablePlayerAnchor(anchor: Int): Int =
    if (anchor == expandedAnchor) collapsedAnchor else anchor
