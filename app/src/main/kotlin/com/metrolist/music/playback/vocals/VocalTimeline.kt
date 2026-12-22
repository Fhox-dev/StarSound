package com.metrolist.music.playback.vocals

/** Platform publication point; the immutable window rules are shared with other audio targets. */
internal class VocalTimeline {
    @Volatile
    var chunks: List<VocalTimelineChunk> = emptyList()
        private set

    fun publish(chunk: VocalTimelineChunk, positionFrame: Long) {
        chunks = VocalTimelinePolicy.publish(chunks, chunk, positionFrame)
    }

    fun clear() {
        chunks = emptyList()
    }

    fun covers(positionFrame: Long): Boolean = VocalTimelinePolicy.covers(chunks, positionFrame)

    fun hasReadyAhead(positionFrame: Long, durationFrames: Long, aheadFrames: Long): Boolean =
        VocalTimelinePolicy.hasReadyAhead(chunks, positionFrame, durationFrames, aheadFrames)

    companion object {
        const val SAMPLE_RATE = VocalTimelinePolicy.SAMPLE_RATE
        const val FADE_FRAMES = VocalTimelinePolicy.FADE_FRAMES
        const val MAX_CHUNKS = VocalTimelinePolicy.MAX_CHUNKS

        fun sample(chunks: List<VocalTimelineChunk>, frame: Double, channel: Int): Float =
            VocalTimelinePolicy.sample(chunks, frame, channel)

        fun sample(chunks: List<VocalTimelineChunk>, chunkIndex: Int, frame: Double, channel: Int): Float =
            VocalTimelinePolicy.sample(chunks, chunkIndex, frame, channel)

        fun sample(samples: FloatArray, frame: Double): Float = VocalTimelinePolicy.sample(samples, frame)

        fun coverageEnd(chunks: List<VocalTimelineChunk>, chunkIndex: Int): Long =
            VocalTimelinePolicy.coverageEnd(chunks, chunkIndex)
    }
}
