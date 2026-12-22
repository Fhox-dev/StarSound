package com.metrolist.music.recognition

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max

/**
 * Pure Kotlin implementation of the Shazam audio fingerprinting algorithm.
 *
 * Ported from the vibra C++ library (https://github.com/marin-m/SongRec) which implements
 * the Shazam signature algorithm using FFT-based audio fingerprinting.
 *
 * This replaces the native C++ + FFTW3 implementation with shared Kotlin code.
 */
object ShazamSignatureGenerator {

    private const val SAMPLE_RATE = 16_000
    private const val FFT_SIZE = 2048
    private const val FFT_OUTPUT_SIZE = FFT_SIZE / 2 + 1
    private const val MAX_PEAKS = 255
    private const val MAX_TIME_SECONDS = 12.0

    private const val RING_BUF_SIZE = 256

    private const val BAND_250_520 = 0
    private const val BAND_520_1450 = 1
    private const val BAND_1450_3500 = 2
    private const val BAND_3500_5500 = 3

    /**
     * Hanning window: w[i] = 0.5 * (1 - cos(2π*(i+1)/2049)) for i=0..2047.
     *
     * This matches the precomputed HANNIG_MATRIX values in the C++ hanning.h header.
     */
    private val HANNING = DoubleArray(FFT_SIZE) { i ->
        0.5 * (1.0 - cos(2.0 * PI * (i + 1).toDouble() / 2049.0))
    }

    /**
     * Generates a Shazam-compatible audio fingerprint from raw 16-bit PCM samples.
     *
     * @param samples ByteArray of mono PCM audio (16-bit signed little-endian, 16kHz)
     * @return Signature URI string (data:audio/vnd.shazam.sig;base64,...)
     */
    fun fromI16(samples: ByteArray): String {
        require(samples.size >= 2 && samples.size % 2 == 0) {
            "samples must be a non-empty byte array with even length (16-bit PCM)"
        }
        val pcm = ShortArray(samples.size / 2)
        for (index in pcm.indices) {
            val offset = index * 2
            val value = (samples[offset].toInt() and 0xFF) or (samples[offset + 1].toInt() shl 8)
            pcm[index] = value.toShort()
        }
        return SignatureGeneratorState().process(pcm)
    }

    private class SignatureGeneratorState {
        private val samplesRing = IntArray(FFT_SIZE)
        private var samplesPos = 0

        private val fftOutputs = Array(RING_BUF_SIZE) { DoubleArray(FFT_OUTPUT_SIZE) }
        private var fftPos = 0
        private var fftNumWritten = 0

        private val spreadFfts = Array(RING_BUF_SIZE) { DoubleArray(FFT_OUTPUT_SIZE) }
        private var spreadPos = 0
        private var spreadNumWritten = 0

        private var numSamples = 0

        private val bandPeaks = Array(4) { mutableListOf<FrequencyPeak>() }
        private var totalPeaks = 0

        fun process(pcm: ShortArray): String {
            var offset = 0
            while (offset + 128 <= pcm.size) {
                val elapsedSec = numSamples.toDouble() / SAMPLE_RATE
                if (elapsedSec >= MAX_TIME_SECONDS && totalPeaks >= MAX_PEAKS) break

                numSamples += 128
                feedSamples(pcm, offset, 128)
                doFFT()
                doPeakSpreadingAndRecognition()
                offset += 128
            }
            return encodeSignature()
        }

        private fun feedSamples(pcm: ShortArray, start: Int, count: Int) {
            for (k in start until start + count) {
                samplesRing[samplesPos] = pcm[k].toInt()
                samplesPos = (samplesPos + 1) % FFT_SIZE
            }
        }

        private fun doFFT() {
            val windowed = DoubleArray(FFT_SIZE) { i ->
                samplesRing[(samplesPos + i) % FFT_SIZE].toDouble() * HANNING[i]
            }
            val result = computeRfft(windowed)
            result.copyInto(fftOutputs[fftPos])
            fftPos = (fftPos + 1) % RING_BUF_SIZE
            fftNumWritten++
        }

        private fun doPeakSpreadingAndRecognition() {
            doPeakSpreading()
            if (spreadNumWritten >= 47) {
                doPeakRecognition()
            }
        }

        private fun doPeakSpreading() {
            val lastFftIdx = (fftPos - 1 + RING_BUF_SIZE) % RING_BUF_SIZE
            val spread = fftOutputs[lastFftIdx].copyOf()

            for (pos in 0 until FFT_OUTPUT_SIZE - 2) {
                spread[pos] = maxOf(spread[pos], spread[pos + 1], spread[pos + 2])
            }

            for (pos in 0 until FFT_OUTPUT_SIZE) {
                var maxVal = spread[pos]
                for (offset in intArrayOf(-1, -3, -6)) {
                    val idx = ((spreadPos + offset) % RING_BUF_SIZE + RING_BUF_SIZE) % RING_BUF_SIZE
                    val oldVal = spreadFfts[idx][pos]
                    if (oldVal > maxVal) maxVal = oldVal
                    spreadFfts[idx][pos] = maxVal
                }
            }

            spread.copyInto(spreadFfts[spreadPos])
            spreadPos = (spreadPos + 1) % RING_BUF_SIZE
            spreadNumWritten++
        }

        private fun doPeakRecognition() {
            val fftMinus46 = fftOutputs[(fftPos - 46 + RING_BUF_SIZE * 2) % RING_BUF_SIZE]
            val spreadMinus49 = spreadFfts[(spreadPos - 49 + RING_BUF_SIZE * 2) % RING_BUF_SIZE]

            val otherOffsets = intArrayOf(-53, -45, 165, 172, 179, 186, 193, 200, 214, 221, 228, 235, 242, 249)

            for (binPos in 10 until FFT_OUTPUT_SIZE - 8) {
                val fftVal = fftMinus46[binPos]
                if (fftVal < 1.0 / 64.0 || fftVal < spreadMinus49[binPos]) continue

                var maxNeighborSpread49 = 0.0
                for (neighborOffset in intArrayOf(-10, -7, -4, -3, 1, 2, 5, 8)) {
                    val v = spreadMinus49[binPos + neighborOffset]
                    if (v > maxNeighborSpread49) maxNeighborSpread49 = v
                }
                if (fftVal <= maxNeighborSpread49) continue

                var maxNeighborOther = maxNeighborSpread49
                for (otherOffset in otherOffsets) {
                    val spreadIdx = ((spreadPos + otherOffset) % RING_BUF_SIZE + RING_BUF_SIZE) % RING_BUF_SIZE
                    val v = spreadFfts[spreadIdx][binPos - 1]
                    if (v > maxNeighborOther) maxNeighborOther = v
                }
                if (fftVal <= maxNeighborOther) continue

                val fftNumber = spreadNumWritten - 46

                val peakMag = ln(max(1.0 / 64.0, fftVal)) * 1477.3 + 6144
                val peakMagBefore = ln(max(1.0 / 64.0, fftMinus46[binPos - 1])) * 1477.3 + 6144
                val peakMagAfter = ln(max(1.0 / 64.0, fftMinus46[binPos + 1])) * 1477.3 + 6144

                val peakVariation1 = peakMag * 2 - peakMagBefore - peakMagAfter
                val peakVariation2 = (peakMagAfter - peakMagBefore) * 32 / peakVariation1

                val correctedBin = binPos * 64.0 + peakVariation2
                val frequencyHz = correctedBin * (16000.0 / 2.0 / 1024.0 / 64.0)

                val band = when {
                    frequencyHz < 250.0  -> continue
                    frequencyHz < 520.0  -> BAND_250_520
                    frequencyHz < 1450.0 -> BAND_520_1450
                    frequencyHz < 3500.0 -> BAND_1450_3500
                    frequencyHz <= 5500.0 -> BAND_3500_5500
                    else -> continue
                }

                bandPeaks[band].add(
                    FrequencyPeak(
                        fftPassNumber = fftNumber,
                        peakMagnitude = peakMag.toInt(),
                        correctedPeakFrequencyBin = correctedBin.toInt()
                    )
                )
                totalPeaks++
            }
        }

        private fun encodeSignature(): String {
            val contentsStream = ByteArrayBuilder()

            for (bandId in 0..3) {
                val peaks = bandPeaks[bandId]
                if (peaks.isEmpty()) continue

                val peakBuf = ByteArrayBuilder()
                var prevFftPassNumber = 0
                for (peak in peaks) {
                    val diff = peak.fftPassNumber - prevFftPassNumber
                    if (diff >= 255) {
                        peakBuf.write(0xFF)
                        writeLittleEndian32(peakBuf, peak.fftPassNumber)
                        prevFftPassNumber = peak.fftPassNumber
                    }
                    peakBuf.write(peak.fftPassNumber - prevFftPassNumber)
                    writeLittleEndian16(peakBuf, peak.peakMagnitude)
                    writeLittleEndian16(peakBuf, peak.correctedPeakFrequencyBin)
                    prevFftPassNumber = peak.fftPassNumber
                }

                val peakBytes = peakBuf.toByteArray()
                writeLittleEndian32(contentsStream, 0x60030040 + bandId)
                writeLittleEndian32(contentsStream, peakBytes.size)
                contentsStream.write(peakBytes)
                repeat((4 - peakBytes.size % 4) % 4) { contentsStream.write(0) }
            }

            val contents = contentsStream.toByteArray()
            val samplesAndOffset = (numSamples + SAMPLE_RATE * 0.24).toInt()
            val header = ByteArrayBuilder(48).apply {
                writeLittleEndian32(this, 0xcafe2580.toInt())
                writeLittleEndian32(this, 0)
                writeLittleEndian32(this, contents.size + 8)
                writeLittleEndian32(this, 0x94119c00.toInt())
                writeLittleEndian32(this, 0)
                writeLittleEndian32(this, 0)
                writeLittleEndian32(this, 0)
                writeLittleEndian32(this, 3 shl 27)
                writeLittleEndian32(this, 0)
                writeLittleEndian32(this, 0)
                writeLittleEndian32(this, samplesAndOffset)
                writeLittleEndian32(this, (15 shl 19) + 0x40000)
            }.toByteArray()

            val fullBuffer = ByteArrayBuilder(56 + contents.size)
            fullBuffer.write(header)
            writeLittleEndian32(fullBuffer, 0x40000000)
            writeLittleEndian32(fullBuffer, contents.size + 8)
            fullBuffer.write(contents)
            val fullBytes = fullBuffer.toByteArray()

            val crc32Value = crc32(fullBytes, startIndex = 8)
            fullBytes[4] = crc32Value.toByte()
            fullBytes[5] = (crc32Value ushr 8).toByte()
            fullBytes[6] = (crc32Value ushr 16).toByte()
            fullBytes[7] = (crc32Value ushr 24).toByte()
            return "data:audio/vnd.shazam.sig;base64,${encodeBase64(fullBytes)}"
        }
    }
    private data class FrequencyPeak(
        val fftPassNumber: Int,
        val peakMagnitude: Int,
        val correctedPeakFrequencyBin: Int
    )

    private fun writeLittleEndian32(out: ByteArrayBuilder, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 24) and 0xFF)
    }

    private fun writeLittleEndian16(out: ByteArrayBuilder, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }

    /**
     * Computes the real-input FFT of [windowed] (size 2048) using an iterative
     * Cooley-Tukey radix-2 DIT algorithm.
     *
     * Returns FFT_OUTPUT_SIZE (1025) magnitude values:
     *   magnitude[k] = max((re[k]² + im[k]²) / 2^17, 1e-10)
     *
     * This matches the FFTW3 r2c output format used in the C++ vibra library.
     */
    private fun computeRfft(windowed: DoubleArray): DoubleArray {
        val n = windowed.size
        val re = windowed.copyOf()
        val im = DoubleArray(n)

        var j = 0
        for (i in 1 until n) {
            var bit = n ushr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit ushr 1
            }
            j = j xor bit
            if (i < j) {
                var tmp = re[i]; re[i] = re[j]; re[j] = tmp
                tmp = im[i]; im[i] = im[j]; im[j] = tmp
            }
        }

        var len = 2
        while (len <= n) {
            val halfLen = len ushr 1
            val ang = -PI / halfLen
            val wBaseRe = cos(ang)
            val wBaseIm = kotlin.math.sin(ang)
            var i = 0
            while (i < n) {
                var wRe = 1.0
                var wIm = 0.0
                for (k in 0 until halfLen) {
                    val u = i + k
                    val v = u + halfLen
                    val evenRe = re[u]
                    val evenIm = im[u]
                    val oddRe = re[v] * wRe - im[v] * wIm
                    val oddIm = re[v] * wIm + im[v] * wRe
                    re[u] = evenRe + oddRe
                    im[u] = evenIm + oddIm
                    re[v] = evenRe - oddRe
                    im[v] = evenIm - oddIm
                    val newWRe = wRe * wBaseRe - wIm * wBaseIm
                    wIm = wRe * wBaseIm + wIm * wBaseRe
                    wRe = newWRe
                }
                i += len
            }
            len = len shl 1
        }

        val scaleFactor = 1.0 / (1 shl 17)
        val minVal = 1e-10
        return DoubleArray(FFT_OUTPUT_SIZE) { idx ->
            val r = re[idx]
            val img = im[idx]
            val mag = (r * r + img * img) * scaleFactor
            if (mag < minVal) minVal else mag
        }
    }
private fun crc32(bytes: ByteArray, startIndex: Int): Int {
    var crc = -1
    for (index in startIndex until bytes.size) {
        crc = crc xor (bytes[index].toInt() and 0xFF)
        repeat(8) {
            crc = if (crc and 1 != 0) (crc ushr 1) xor 0xEDB88320.toInt() else crc ushr 1
        }
    }
    return crc.inv()
}

private fun encodeBase64(bytes: ByteArray): String {
    val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    val result = StringBuilder(((bytes.size + 2) / 3) * 4)
    var index = 0
    while (index < bytes.size) {
        val first = bytes[index].toInt() and 0xFF
        val hasSecond = index + 1 < bytes.size
        val hasThird = index + 2 < bytes.size
        val second = if (hasSecond) bytes[index + 1].toInt() and 0xFF else 0
        val third = if (hasThird) bytes[index + 2].toInt() and 0xFF else 0
        result.append(alphabet[first ushr 2])
        result.append(alphabet[((first and 0x03) shl 4) or (second ushr 4)])
        result.append(if (hasSecond) alphabet[((second and 0x0F) shl 2) or (third ushr 6)] else '=')
        result.append(if (hasThird) alphabet[third and 0x3F] else '=')
        index += 3
    }
    return result.toString()
}

private class ByteArrayBuilder(initialCapacity: Int = 32) {
    private var bytes = ByteArray(initialCapacity.coerceAtLeast(1))
    private var size = 0

    fun write(value: Int) {
        ensureCapacity(size + 1)
        bytes[size++] = value.toByte()
    }

    fun write(values: ByteArray) {
        ensureCapacity(size + values.size)
        values.copyInto(bytes, destinationOffset = size)
        size += values.size
    }

    fun toByteArray(): ByteArray = bytes.copyOf(size)

    private fun ensureCapacity(required: Int) {
        if (required <= bytes.size) return
        var capacity = bytes.size
        while (capacity < required) capacity = maxOf(capacity * 2, required)
        bytes = bytes.copyOf(capacity)
    }
}
}
