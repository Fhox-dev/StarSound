package com.metrolist.music.shared.logic

/** Stable Folio effect identifiers shared by settings and platform preference adapters. */
enum class FolioEffectPolicy(private val preferenceName: String) {
    FloatingBar("floatingBar"),
    ActionButtons("actionButtons"),
    Search("search"),
    DetailOpening("detailOpening"),
    PlayerOpening("playerOpening"),
    Menus("menus"),
    BackGesture("backGesture"),
    HomeOpening("homeOpening");

    val simplifyPreferenceKey: String
        get() = "folioSimplify_$preferenceName"
}
