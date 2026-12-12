package com.metrolist.music.playback.vocals

/** Prioritizes audible and upcoming samples, including seeks after reaching the track's end. */
class VocalWindowScheduler(private val durationFrames: Long, positionFrame: Long, revision: Long) {
    var nextFrame = positionFrame.coerceAtLeast(0)
        private set
    private var revision = revision

    fun select(positionFrame: Long, seekRevision: Long, processingMs: Long): Long? {
        val position = positionFrame.coerceAtLeast(0)
        if (revision != seekRevision) {
            revision = seekRevision
            nextFrame = position
        } else if (nextFrame + STEP_FRAMES <= position ||
            (processingMs > STEP_FRAMES * 1000L / SAMPLE_RATE && nextFrame < position + processingMs * SAMPLE_RATE / 1000)) {
            nextFrame = position + processingMs * SAMPLE_RATE / 1000
        }
        return nextFrame.takeIf { it < durationFrames && it <= position + SAMPLE_RATE * 30 }
    }

    fun advance(startFrame: Long, emittedFrames: Int, ended: Boolean) {
        nextFrame = if (ended) durationFrames else startFrame + emittedFrames
    }

    companion object {
        const val SAMPLE_RATE = 44100
        // Spleeter pads every call to 512 STFT hops. Smaller windows cost the same inference.
        const val STEP_FRAMES = SAMPLE_RATE * 10
        const val OVERLAP_FRAMES = SAMPLE_RATE
    }
}
