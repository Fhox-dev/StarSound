package com.metrolist.music.shared.logic

/** Counts slow frames for one Home scroll sample without depending on Android frame APIs. */
class HomeScrollFrameSampler(
    private val framesPerSample: Int = FramesPerSample,
    private val minimumSlowFrames: Int = MinimumSlowFrames,
) {
    private var frameCount = 0
    private var slowFrameCount = 0

    var isComplete: Boolean = false
        private set

    /** Returns whether the sample was slow once enough valid frames have been recorded. */
    fun record(durationNanos: Long, budgetNanos: Long): Boolean? {
        if (isComplete || durationNanos <= 0L || budgetNanos <= 0L) return null
        if (durationNanos >= 2 * budgetNanos) slowFrameCount++
        frameCount++
        if (frameCount != framesPerSample) return null

        isComplete = true
        return slowFrameCount >= minimumSlowFrames
    }

    private companion object {
        const val FramesPerSample = 90
        const val MinimumSlowFrames = 18
    }
}
