package com.metrolist.music.playback.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.metrolist.music.playback.playbackFadeInGain
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/** Shapes the beginning and end of the local welcome excerpt. */
@UnstableApi
internal class OnboardingDissolveAudioProcessor(
    private val excerptMillis: Long,
) : BaseAudioProcessor() {
    private var frameInExcerpt = 0

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return

        val sampleRate = inputAudioFormat.sampleRate
        val framesPerExcerpt = (sampleRate * excerptMillis / 1000).toInt()
        val edgeFrames = sampleRate * 0.018f
        val fadeInFrames = sampleRate * 0.760f

        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)
        val output = replaceOutputBuffer(inputBuffer.remaining()).order(ByteOrder.LITTLE_ENDIAN)
        while (inputBuffer.hasRemaining() && frameInExcerpt < framesPerExcerpt) {
            val fadeIn = playbackFadeInGain(frameInExcerpt / fadeInFrames)
            val remaining = framesPerExcerpt - 1 - frameInExcerpt
            val fadeOut = if (remaining < edgeFrames) playbackFadeInGain(remaining / edgeFrames) else 1f
            val gain = minOf(fadeIn, fadeOut)
            repeat(inputAudioFormat.channelCount) {
                output.putShort((inputBuffer.short * gain).roundToInt().toShort())
            }
            frameInExcerpt++
        }
        output.put(inputBuffer).flip()
    }
}
