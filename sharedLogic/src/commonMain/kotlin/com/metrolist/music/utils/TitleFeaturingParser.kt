package com.metrolist.music.utils

/** Detects common localized collaboration credits embedded in song titles. */
object TitleFeaturingParser {
    private const val bracketMarkers =
        "(?:feat(?:uring)?\\.?|ft\\.?|con la partecipazione di|con la participación de|" +
            "com a participação de|com participação de|junto com|junto a|avec|mit|" +
            "z gościnnym udziałem|z udziałem|gościnnie|при участии|совместно с|" +
            "بمشاركة|के साथ|with|con|com|met|cu|ile)"
    private const val trailingMarkers =
        "(?:feat(?:uring)?\\.?|ft\\.?|con la partecipazione di|con la participación de|" +
            "com a participação de|com participação de|junto com|junto a|avec|mit|" +
            "z gościnnym udziałem|z udziałem|gościnnie|при участии|совместно с|" +
            "بمشاركة|के साथ|con|com|met|cu|ile)"
    private val quickCheck = Regex("""$trailingMarkers|[(\[]\s*$bracketMarkers\b""", RegexOption.IGNORE_CASE)
    private val parenPattern =
        Regex("""[(\[]\s*$bracketMarkers\s+([^)]*?[^\s)])\s*[)\]]""", RegexOption.IGNORE_CASE)
    private val trailingPattern =
        Regex("""\s+$trailingMarkers\s+(.+)$""", RegexOption.IGNORE_CASE)
    private val nameSeparator =
        Regex("""\s*(?:,|&|/|，|、|\s+(?:and|und|et|y|e|и|و|以及)\s+)\s*""", RegexOption.IGNORE_CASE)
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
