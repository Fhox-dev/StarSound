package com.metrolist.music.betterlyrics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TTMLParserCommonTest {
    @Test
    fun keepsWordTimingLrcFormat() {
        val ttml = """
            <tt xmlns="http://www.w3.org/ns/ttml">
              <body><div>
                <p begin="4.284"><span begin="4.284" end="4.392">Yeah,</span> <span begin="4.392" end="4.618">they</span></p>
                <p begin="1:00.402"><span begin="1:00.402" end="1:00.563">And</span> <span begin="1:00.563" end="1:01.179">still</span></p>
              </div></body>
            </tt>
        """.trimIndent()

        val lines = TTMLParser.parseTTML(ttml)

        assertEquals(2, lines.size)
        assertTrue(lines.all { it.words.isNotEmpty() })
        val lrc = TTMLParser.toLRC(lines)
        assertTrue(lrc.contains("<00:04.28>Yeah,"))
        assertTrue(lrc.contains("<01:00.40>And"))
    }

    @Test
    fun readsNamespacedBackgroundRole() {
        val ttml = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:metadata="http://www.w3.org/ns/ttml#metadata">
              <body><div><p begin="00:05.000"><span metadata:role="x-bg">Background role</span></p></div></body>
            </tt>
        """.trimIndent()

        val lrc = TTMLParser.toLRC(TTMLParser.parseTTML(ttml))

        assertTrue(lrc.contains("{bg}Background role"))
    }

    @Test
    fun supportsTimeUnitAttributesAndGlobalOffset() {
        val ttml = """
            <tt xmlns="http://www.w3.org/ns/ttml">
              <head><metadata><audio lyricOffset="10.5"/></metadata></head>
              <body><div><p begin="00:01.000"><span begin="00:01.000" end="00:02.000">Hello</span></p></div></body>
            </tt>
        """.trimIndent()

        val lrc = TTMLParser.toLRC(TTMLParser.parseTTML(ttml))

        assertTrue(lrc.contains("[00:11.50]"))
        assertTrue(lrc.contains("<00:11.50>Hello<00:12.50>"))
    }
}
