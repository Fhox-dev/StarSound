package com.metrolist.music.recognition

/** Shared input contract for the Shazam-compatible signature encoder. */
object VibraSignature {
    const val REQUIRED_SAMPLE_RATE = 16_000

    fun fromI16(samples: ByteArray): String = ShazamSignatureGenerator.fromI16(samples)
}