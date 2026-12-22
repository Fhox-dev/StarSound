package com.metrolist.music.eq.audio

/** Small cross-thread value holder for control parameters read by audio processors. */
internal expect class PlatformDouble(initialValue: Double) {
    var value: Double
}