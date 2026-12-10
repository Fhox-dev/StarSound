package com.metrolist.music.shared.logic

import kotlin.test.Test
import kotlin.test.assertEquals

class FolioEffectPolicyTest {
    @Test
    fun effectPreferenceKeysStayCompatibleWithExistingAndroidPreferences() {
        assertEquals(
            listOf(
                "folioSimplify_floatingBar",
                "folioSimplify_actionButtons",
                "folioSimplify_search",
                "folioSimplify_detailOpening",
                "folioSimplify_playerOpening",
                "folioSimplify_menus",
                "folioSimplify_backGesture",
                "folioSimplify_homeOpening",
            ),
            FolioEffectPolicy.entries.map(FolioEffectPolicy::simplifyPreferenceKey),
        )
    }
}
