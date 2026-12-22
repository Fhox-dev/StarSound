/**
 * Iride Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.constants

enum class MiniPlayerBackgroundStyle {
    DEFAULT,
    TRANSPARENT,
    GRADIENT,
    PURE_BLACK,
}

enum class DensityScale(
    val value: Float,
    val label: String,
) {
    NATIVE(1.0f, "Native (100%)"),
    SLIGHTLY_COMPACT(0.85f, "Slightly Compact (85%)"),
    COMPACT(0.75f, "Compact (75%)"),
    VERY_COMPACT(0.65f, "Very Compact (65%)"),
    ULTRA_COMPACT(0.55f, "Ultra Compact (55%)"),
    ;

    companion object {
        fun fromValue(value: Float): DensityScale = entries.find { it.value == value } ?: NATIVE
    }
}

enum class SliderStyle {
    DEFAULT,
    WAVY,
    SLIM,
}

/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 * AudioQuality adapted for Iride, 2026-10-25.
 */
enum class AudioQuality {
    AUTO,
    HIGH,
    HIGHEST,
    LOW,
}

// Adapted for Iride (2026-10-25), SimpMusic GPL-3.0:
// https://github.com/maxrave-dev/SimpMusic/blob/068d74435f0cf0e8552af3da07879eafd328fea7/core/common/src/main/kotlin/com/maxrave/common/Config.kt
// VIDEO_QUALITY: extended from 1080p/720p/360p to include 4K.
enum class VideoQuality(val maxHeight: Int) {
    P144(144),
    P240(240),
    P360(360),
    P480(480),
    P720(720),
    P1080(1080),
    P1440(1440),
    P2160(2160),
}

/**
 * How much already-decoded audio the turntable read head can scrub back over, i.e. how far a
 * scratch on the album disc can reach. [FULL] sizes the window to the track itself so the whole
 * song stays manipulable, at the cost of holding it all as PCM.
 */
enum class ScratchBufferSize(val seconds: Int) {
    SHORT(15),
    MEDIUM(60),
    LONG(180),
    FULL(0),
}

/** Persisted player backdrop modes. Keep enum names stable for existing preferences. */
enum class PlayerBackgroundStyle {
    DEFAULT,
    GRADIENT,
    ANIMATED_GRADIENT,
    BLUR,
    BETTER_ANIMATED_GRADIENT,
}

enum class PlayerButtonsStyle {
    DEFAULT,
    PRIMARY,
    TERTIARY,
}

enum class PlayerWheelAction(val preferenceValue: String) {
    RADIO("radio"),
    SHUFFLE("shuffle"),
    REPEAT("repeat");

    companion object {
        fun fromPreferenceValue(value: String): PlayerWheelAction =
            entries.firstOrNull { it.preferenceValue == value } ?: RADIO
    }
}

enum class LyricsAnimationStyle {
    NONE,
    FADE,
    GLOW,
    SLIDE,
    KARAOKE,
    APPLE,
}

enum class QuickPicks {
    QUICK_PICKS,
    LAST_LISTEN,
}

enum class FavoriteSource { STARSOUND, YOUTUBE_MUSIC, SPOTIFY }

// Retain the original preference names for existing installations.
enum class FavoriteSourcePriority(val spotifyFirst: Boolean, localIndex: Int) {
    AUTOMATIC(true, 0),
    YOUTUBE_MUSIC(false, 0),
    SPOTIFY(true, 0),
    YOUTUBE_STARSOUND_SPOTIFY(false, 1),
    SPOTIFY_STARSOUND_YOUTUBE(true, 1),
    YOUTUBE_SPOTIFY_STARSOUND(false, 2),
    SPOTIFY_YOUTUBE_STARSOUND(true, 2);

    val sources = buildList {
        add(if (spotifyFirst) FavoriteSource.SPOTIFY else FavoriteSource.YOUTUBE_MUSIC)
        add(if (spotifyFirst) FavoriteSource.YOUTUBE_MUSIC else FavoriteSource.SPOTIFY)
        add(localIndex, FavoriteSource.STARSOUND)
    }

    companion object {
        fun fromOrder(order: List<FavoriteSource>) = entries.first { it != AUTOMATIC && it.sources == order }
    }
}

enum class PreferredLyricsProvider {
    LRCLIB,
    KUGOU,
    BETTER_LYRICS,
    PAXSENIX,
}

enum class LibraryViewType {
    LIST,
    GRID,
    GRID_WIDE,
    ;

    fun toggle() =
        when (this) {
            LIST -> GRID
            GRID -> GRID_WIDE
            GRID_WIDE -> LIST
        }
}

enum class SearchSource {
    LOCAL,
    ONLINE,
    ;

    fun toggle() =
        when (this) {
            LOCAL -> ONLINE
            ONLINE -> LOCAL
        }
}
