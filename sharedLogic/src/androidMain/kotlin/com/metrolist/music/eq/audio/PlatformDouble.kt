package com.metrolist.music.eq.audio

internal actual class PlatformDouble actual constructor(initialValue: Double) {
    @Volatile actual var value: Double = initialValue
}