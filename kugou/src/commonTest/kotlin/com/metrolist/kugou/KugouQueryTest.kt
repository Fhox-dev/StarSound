package com.metrolist.kugou

import com.metrolist.kugou.models.Keyword
import kotlin.test.Test
import kotlin.test.assertEquals

class KugouQueryTest {
    @Test
    fun keywordNormalizationKeepsExistingLatinAndCjkRules() {
        assertEquals(Keyword("Song ", "Artist", "Album"), KuGou.generateKeyword("Song (Official Video)", "Artist feat. Guest", "Album"))
        assertEquals(Keyword("Song", "歌手一、歌手二", null), KuGou.generateKeyword("Song（Live）", "歌手一 & 歌手二"))
        assertEquals(Keyword("Album Title", "Solo Artist", "Album"), KuGou.generateKeyword("Album Title", "Solo Artist", "Album"))
    }
}
