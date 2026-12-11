package com.metrolist.music.utils

/** Detects English featuring credits embedded in song titles without platform text APIs. */
object TitleFeaturingParser {
    private val quickCheck = Regex("""\bfeat\b|\bft\b|\bfeaturing\b""", RegexOption.IGNORE_CASE)
    private val parenPattern =
        Regex("""[(\[]\s*(?:feat\.?|featuring|ft\.?)\s+([^)\]]+?)\s*[)\]]""", RegexOption.IGNORE_CASE)
    private val trailingPattern =
        Regex("""\s+(?:feat\.?|featuring|ft\.?)\s+(.+)$""", RegexOption.IGNORE_CASE)
    private val nameSeparator = Regex("""\s*(?:,|&|/)\s*""")
    private val repeatedSpaces = Regex("""\s{2,}""")

    private fun splitNames(raw: String): List<String> =
        nameSeparator.split(raw).map { it.trim() }.filter(String::isNotEmpty)

    fun looksFeatured(title: String): Boolean = quickCheck.containsMatchIn(title)

    fun extract(title: String): Pair<String, List<String>>? {
        parenPattern.find(title)?.let { match ->
            val artists = splitNames(match.groupValues[1])
            if (artists.isEmpty()) return null
            val clean = title.replace(match.value, "").trim().replace(repeatedSpaces, " ")
            return clean to artists
        }
        trailingPattern.find(title)?.let { match ->
            val artists = splitNames(match.groupValues[1])
            if (artists.isEmpty()) return null
            val clean = title.substring(0, match.range.first).trim()
            return clean to artists
        }
        return null
    }
}
