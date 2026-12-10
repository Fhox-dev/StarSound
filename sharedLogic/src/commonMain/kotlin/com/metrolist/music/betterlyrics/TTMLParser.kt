package com.metrolist.music.betterlyrics

import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.nodes.Node
import com.fleeksoft.ksoup.nodes.TextNode
import com.fleeksoft.ksoup.parser.Parser

object TTMLParser {
    data class ParsedLine(
        val text: String,
        val startTime: Double,
        val words: List<ParsedWord>,
        val agent: String? = null,
        val isBackground: Boolean = false,
        val backgroundLines: List<ParsedLine> = emptyList()
    )
    data class ParsedWord(
        val text: String,
        val startTime: Double,
        val endTime: Double,
        val hasTrailingSpace: Boolean = true
    )
    private data class SpanInfo(
        val text: String,
        val startTime: Double,
        val endTime: Double,
        val hasTrailingSpace: Boolean
    )

    private fun getAttr(el: Element, localName: String): String {
        val qualifiedAttribute = el.attributes()
            .firstOrNull { it.key.substringAfterLast(':') == localName }
            ?.value
            .orEmpty()
        return el.attr("ttm:$localName")
            .ifEmpty { qualifiedAttribute }
            .ifEmpty { el.attr("xml:$localName") }
            .ifEmpty { el.attr(localName) }
    }

    private fun nodeText(node: Node): String {
        return when (node) {
            is TextNode -> node.getWholeText()
            else -> buildString {
                node.childNodes().forEach { append(nodeText(it)) }
            }
        }
    }

    fun parseTTML(ttml: String): List<ParsedLine> {
        val lines = mutableListOf<ParsedLine>()
        try {
            val doc = Ksoup.parse(ttml, Parser.xmlParser())
            val root = doc.children().firstOrNull() ?: return emptyList()

            var globalOffset = 0.0
            val head = findChild(root, "head")
            if (head != null) {
                val meta = findChild(head, "metadata")
                if (meta != null) {
                    val audio = findChild(meta, "audio")
                    if (audio != null) {
                        globalOffset = audio.attr("lyricOffset").toDoubleOrNull() ?: 0.0
                    }
                }
            }

            val body = findChild(root, "body")
            if (body != null) {
                walk(body, lines, globalOffset, null)
            }
        } catch (e: Exception) {
            logLyricsError("TTMLParser", "TTMLParser.parseTTML: Failed to parse TTML: ${e.message}", e)
            return emptyList()
        }
        return lines
    }

    private fun findChild(parent: Element, localName: String): Element? {
        return parent.children().firstOrNull { it.tagName().substringAfterLast(':') == localName }
    }

    private fun walk(element: Element, lines: MutableList<ParsedLine>, offset: Double, parentAgent: String?) {
        val name = element.tagName().substringAfterLast(':')
        var currentAgent = parentAgent

        when (name) {
            "div" -> {
                val a = getAttr(element, "agent")
                if (a.isNotEmpty()) currentAgent = a
            }
            "p" -> {
                parseP(element, lines, offset, currentAgent)
                return
            }
        }

        element.children().forEach { walk(it, lines, offset, currentAgent) }
    }

    private fun parseP(p: Element, lines: MutableList<ParsedLine>, offset: Double, divAgent: String?) {
        val begin = p.attr("begin")
        if (begin.isEmpty()) return
        val startTime = parseTime(begin) + offset
        val spanInfos = mutableListOf<SpanInfo>()
        val backgroundLines = mutableListOf<ParsedLine>()
        val agent = getAttr(p, "agent").ifEmpty { divAgent }
        val isPBackground = getAttr(p, "role") == "x-bg"
        val children = p.childNodes()
        children.forEachIndexed { index, child ->
            if (child is Element) {
                val name = child.tagName().substringAfterLast(':')
                if (name == "span") {
                    val role = getAttr(child, "role")
                    when (role) {
                        "x-bg" -> {
                            if (isPBackground) parseWordSpan(child, offset, spanInfos, children.getOrNull(index + 1))
                            else parseBackgroundSpan(child, startTime, offset)?.let { backgroundLines.add(it) }
                        }
                        "x-translation", "x-roman" -> {}
                        else -> parseWordSpan(child, offset, spanInfos, children.getOrNull(index + 1))
                    }
                }
            }
        }
        val words = mergeSpansIntoWords(spanInfos)
        val lineText = if (words.isEmpty()) getDirectText(p).trim() else buildLineText(words)
        if (lineText.isNotEmpty()) {
            val bgLines = if (backgroundLines.isNotEmpty()) {
                listOf(ParsedLine(
                    text = backgroundLines.joinToString(" ") { it.text },
                    startTime = backgroundLines.minOf { it.startTime },
                    words = backgroundLines.flatMap { it.words },
                    isBackground = true
                ))
            } else emptyList()
            lines.add(ParsedLine(lineText, startTime, words, agent, isPBackground, bgLines))
        } else if (backgroundLines.isNotEmpty()) {
            lines.add(ParsedLine(
                text = backgroundLines.joinToString(" ") { it.text },
                startTime = backgroundLines.minOf { it.startTime },
                words = backgroundLines.flatMap { it.words },
                isBackground = true
            ))
        }
    }

    private fun parseWordSpan(span: Element, offset: Double, spanInfos: MutableList<SpanInfo>, nextNode: Node?) {
        val begin = span.attr("begin")
        val end = span.attr("end")
        val text = nodeText(span)
        if (begin.isNotEmpty() && end.isNotEmpty()) {
            val space = (text.isNotEmpty() && text.last().isWhitespace()) || 
                        (nextNode is TextNode && nextNode.getWholeText().firstOrNull()?.isWhitespace() == true)
            spanInfos.add(SpanInfo(text, parseTime(begin) + offset, parseTime(end) + offset, space))
        }
    }

    private fun parseBackgroundSpan(span: Element, parentStart: Double, offset: Double): ParsedLine? {
        val begin = span.attr("begin")
        val start = if (begin.isNotEmpty()) parseTime(begin) + offset else parentStart
        val spanInfos = mutableListOf<SpanInfo>()
        var hasSpans = false
        span.childNodes().forEach { child ->
            if (child is Element) {
                val name = child.tagName().substringAfterLast(':')
                if (name == "span") {
                    hasSpans = true
                    val role = getAttr(child, "role")
                    if (role != "x-translation" && role != "x-roman") parseWordSpan(child, offset, spanInfos, null)
                }
            }
        }
        if (!hasSpans) {
            val text = nodeText(span).trim()
            return ParsedLine(text, start, emptyList(), isBackground = true)
        }
        val words = mergeSpansIntoWords(spanInfos)
        val text = if (words.isEmpty()) getDirectText(span).trim() else buildLineText(words)
        return ParsedLine(text, start, words, isBackground = true)
    }

    private fun getDirectText(el: Element): String {
        val sb = StringBuilder()
        el.childNodes().forEach { child ->
            if (child is TextNode) sb.append(child.getWholeText())
            else if (child is Element) {
                val name = child.tagName().substringAfterLast(':')
                val role = getAttr(child, "role")
                if (name == "span" && role != "x-bg" && role != "x-translation" && role != "x-roman") {
                    sb.append(nodeText(child))
                }
            }
        }
        return sb.toString()
    }

    private fun buildLineText(words: List<ParsedWord>) = buildString {
        words.forEachIndexed { i, w ->
            append(w.text)
            if (w.hasTrailingSpace && !w.text.endsWith('-') && i < words.lastIndex) append(" ")
        }
    }.trim()

    private fun mergeSpansIntoWords(spanInfos: List<SpanInfo>): List<ParsedWord> {
        if (spanInfos.isEmpty()) return emptyList()
        val words = mutableListOf<ParsedWord>()
        var text = StringBuilder(spanInfos[0].text)
        var start = spanInfos[0].startTime
        var end = spanInfos[0].endTime
        for (i in 1 until spanInfos.size) {
            val prev = spanInfos[i - 1]
            val curr = spanInfos[i]
            if (prev.hasTrailingSpace && !prev.text.endsWith('-')) {
                words.add(ParsedWord(text.toString(), start, end, true))
                text = StringBuilder(curr.text)
                start = curr.startTime
                end = curr.endTime
            } else {
                text.append(curr.text)
                end = curr.endTime
            }
        }
        words.add(ParsedWord(text.toString(), start, end, spanInfos.last().hasTrailingSpace))
        return words.map { it.copy(text = it.text.trim()) }.filter { it.text.isNotEmpty() }
    }

    fun toLRC(lines: List<ParsedLine>): String {
        val agentMap = mutableMapOf<String, String>()
        lines.forEach { line ->
            line.agent?.lowercase()?.let { raw ->
                if (raw == "v1" || raw == "v2" || raw == "v1000") agentMap[raw] = raw
            }
        }
        var nextNum = 1
        lines.forEach { line ->
            line.agent?.lowercase()?.let { raw ->
                if (!agentMap.containsKey(raw)) {
                    while (nextNum <= 2 && (agentMap.containsKey("v$nextNum") || agentMap.values.contains("v$nextNum"))) nextNum++
                    agentMap[raw] = if (nextNum <= 2) "v$nextNum" else "v1"
                }
            }
        }
        val multi = agentMap.size > 1 || (agentMap.size == 1 && !agentMap.containsKey("v1"))
        val sb = StringBuilder(lines.size * 128)
        var lastBg = false

        fun appendLrcLine(line: ParsedLine, isBgLine: Boolean) {
            val agentId = if (!isBgLine) agentMap[line.agent?.lowercase()] else null
            val tag = when {
                isBgLine -> if (lastBg) "" else "{bg}"
                multi && agentId != null -> "{agent:$agentId}"
                else -> ""
            }
            if (isBgLine) lastBg = true
            sb.append(formatLrcTime(line.startTime)).append(tag)
            if (line.words.isNotEmpty()) {
                line.words.forEachIndexed { i, w ->
                    sb.append(formatWordTime(w.startTime)).append(w.text)
                    if (i < line.words.lastIndex && w.hasTrailingSpace && !w.text.endsWith('-')) sb.append(' ')
                }
                sb.append(formatWordTime(line.words.last().endTime))
            } else {
                sb.append(line.text)
            }
            sb.append('\n')
        }

        lines.forEach { line ->
            val isBg = line.isBackground
            if (!isBg) lastBg = false
            appendLrcLine(line, isBg)
            line.backgroundLines.forEach { bg -> appendLrcLine(bg, true) }
        }
        return sb.toString()
    }

    private fun formatWordTime(time: Double): String {
        val ms = (time * 1000).toLong()
        val m = ms / 60000
        val s = (ms % 60000) / 1000
        val c = (ms % 1000) / 10
        return buildString(10) {
            append('<')
            if (m < 10) append('0')
            append(m).append(':')
            if (s < 10) append('0')
            append(s).append('.')
            if (c < 10) append('0')
            append(c).append('>')
        }
    }

    private fun formatLrcTime(time: Double): String {
        val ms = (time * 1000).toLong()
        val m = ms / 60000
        val s = (ms % 60000) / 1000
        val c = (ms % 1000) / 10
        val sb = StringBuilder(10)
        sb.append('[')
        if (m < 10) sb.append('0')
        sb.append(m).append(':')
        if (s < 10) sb.append('0')
        sb.append(s).append('.')
        if (c < 10) sb.append('0')
        sb.append(c).append(']')
        return sb.toString()
    }

    private fun parseTime(time: String): Double {
        val t = time.trim()
        val c1 = t.indexOf(':')
        if (c1 != -1) {
            val c2 = t.lastIndexOf(':')
            return if (c1 == c2) {
                (t.substring(0, c1).toIntOrNull() ?: 0) * 60.0 + (t.substring(c1 + 1).toDoubleOrNull() ?: 0.0)
            } else {
                (t.substring(0, c1).toIntOrNull() ?: 0) * 3600.0 + (t.substring(c1 + 1, c2).toIntOrNull() ?: 0) * 60.0 + (t.substring(c2 + 1).toDoubleOrNull() ?: 0.0)
            }
        }
        if (t.endsWith("ms")) return (t.substring(0, t.length - 2).toDoubleOrNull() ?: 0.0) / 1000.0
        val s = if (t.endsWith("s") || t.endsWith("m") || t.endsWith("h")) t.substring(0, t.length - 1) else t
        val v = s.toDoubleOrNull() ?: 0.0
        return when {
            t.endsWith("m") -> v * 60.0
            t.endsWith("h") -> v * 3600.0
            else -> v
        }
    }
}
