package com.metrolist.music.discovery

enum class NewReleaseSectionLabelKind {
    COUNTRY,
    WORLD,
    LATEST_EPS,
    NEXT_DISCOVERY,
    GENRE_ALBUMS,
    GENRE_TRACKS,
}

data class NewReleaseSectionLabel(
    val kind: NewReleaseSectionLabelKind,
    val subject: String = "",
    val genreFamily: String? = null,
)

/** Resolves stable section IDs to localized-string keys and their data, independent of Android resources. */
object NewReleaseSectionLabelPolicy {
    fun label(section: NewReleaseSection): NewReleaseSectionLabel = when (section.id) {
        "local" -> NewReleaseSectionLabel(NewReleaseSectionLabelKind.COUNTRY, subject = section.subject)
        "world" -> NewReleaseSectionLabel(NewReleaseSectionLabelKind.WORLD)
        "eps" -> NewReleaseSectionLabel(NewReleaseSectionLabelKind.LATEST_EPS)
        "discovery" -> NewReleaseSectionLabel(NewReleaseSectionLabelKind.NEXT_DISCOVERY)
        else -> NewReleaseSectionLabel(
            kind = if (section.id.startsWith("songs_")) NewReleaseSectionLabelKind.GENRE_TRACKS
            else NewReleaseSectionLabelKind.GENRE_ALBUMS,
            subject = section.subject,
            genreFamily = section.id.substringAfter('_'),
        )
    }
}
