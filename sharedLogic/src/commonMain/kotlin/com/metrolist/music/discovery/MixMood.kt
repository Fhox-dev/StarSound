package com.metrolist.music.discovery

/** Mood taxonomy shared by mix discovery, recommendations, and release ranking. */
enum class MixMood(
    val label: String,
    val color: Int,
    val petals: Int,
    val sharpness: Float,
    vararg val aliases: String,
) {
    CHILL("Chill", 0xFF00C2CB.toInt(), 8, 0.15f, "Relax", "Relaxed", "Rilassante", "Relaxante"),
    FOCUS("Focus", 0xFF2D6CDF.toInt(), 6, 0.90f, "Concentrazione"),
    ENERGY("Energy", 0xFFFF5A36.toInt(), 10, 0.95f, "Energize", "Energise", "Energia", "Energico"),
    FEEL_GOOD("Feel Good", 0xFFFFC94A.toInt(), 7, 0.25f, "Feel-Good", "Buonumore"),
    PARTY("Party", 0xFFC724B1.toInt(), 9, 0.85f, "Festive", "Festa"),
    WORKOUT("Workout", 0xFFB6FF3C.toInt(), 5, 1f, "Gym", "Allenamento"),
    ROMANTIC("Romantic", 0xFFFF4D8D.toInt(), 8, 0.20f, "Romance", "Love", "Romantico", "Amore"),
    SAD("Sad", 0xFF5A6B9C.toInt(), 6, 0.10f, "Melancholic", "Malinconico", "Triste", "Tristezza"),
    SLEEP("Sleep", 0xFFDDE65A.toInt(), 12, 0.05f, "Sonno", "Dormire");

    private val mixTitlePatterns = (listOf(label) + aliases).map { title ->
        val name = Regex.escape(title.lowercase().replace('-', ' '))
        Regex("(?<!\\p{L})$name(?!\\p{L})")
    }

    companion object {
        fun fromChip(title: String?): MixMood? = entries.firstOrNull { mood ->
            title != null && (mood.label.equals(title.trim(), true) ||
                mood.aliases.any { it.equals(title.trim(), true) })
        }

        fun fromMixTitle(title: String): MixMood? {
            if (!MoodMixes.hasMixTitle(title)) return null
            val normalized = title.lowercase().replace('-', ' ')
            return entries.firstOrNull { mood -> mood.mixTitlePatterns.any { it.containsMatchIn(normalized) } }
        }
    }
}
