package com.example.inkstudio.engine

import com.example.inkstudio.model.PlaybackLoopMode

/** One playback segment in absolute timeline milliseconds. */
data class PlaybackSegment(val startMs: Long, val endMs: Long) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(1L)
}

/** The result of one advance step: raw clock position, direction and events. */
data class PlaybackEvent(
    val timeMs: Long,
    val direction: Int,
    val segmentIndex: Int,
    val done: Boolean,
    val wrapped: Boolean,
    val loopsCompleted: Int
)

/**
 * One routine for wrap, completion, finite loop counts, direction and queued
 * segments. Play, stop and tick only feed it elapsed time and read the event.
 */
class PlaybackClock(
    startMs: Long,
    endMs: Long,
    var loopMode: PlaybackLoopMode = PlaybackLoopMode.LOOP,
    direction: Int = 1,
    var loopCount: Int? = null,
    queued: List<PlaybackSegment> = emptyList()
) {
    private val segments = ArrayDeque<PlaybackSegment>()
    private var segmentIndex = 0
    private var positionMs: Long = 0L
    private var directionSign: Int = if (direction < 0) -1 else 1
    private var doneFlag = false
    private var loops = 0
    private var lastWrapped = false

    init {
        segments.add(PlaybackSegment(startMs, endMs))
        segments.addAll(queued)
    }

    val current: PlaybackSegment get() = segments[segmentIndex]
    val timeMs: Long get() = current.startMs + positionMs
    val done: Boolean get() = doneFlag
    val direction: Int get() = directionSign
    val loopsCompleted: Int get() = loops

    fun seek(timeMs: Long) {
        val seg = current
        positionMs = (timeMs - seg.startMs).coerceIn(0L, seg.durationMs)
        doneFlag = false
    }

    fun setSegment(startMs: Long, endMs: Long) {
        segments.clear()
        segments.add(PlaybackSegment(startMs, endMs))
        segmentIndex = 0
        positionMs = 0L
        directionSign = 1
        doneFlag = false
        loops = 0
    }

    fun queue(segment: PlaybackSegment) {
        segments.add(segment)
    }

    fun playSegments(segmentsToPlay: List<PlaybackSegment>, reset: Boolean = true) {
        if (segmentsToPlay.isEmpty()) return
        if (reset) {
            segments.clear()
            segments.addAll(segmentsToPlay)
            segmentIndex = 0
            positionMs = 0L
            directionSign = 1
            doneFlag = false
            loops = 0
        } else {
            segments.addAll(segmentsToPlay)
        }
    }

    private fun event(): PlaybackEvent =
        PlaybackEvent(timeMs, directionSign, segmentIndex, doneFlag, lastWrapped, loops)

    fun advance(deltaMs: Long): PlaybackEvent {
        lastWrapped = false
        if (doneFlag || deltaMs <= 0L) return event()
        var remaining = deltaMs
        while (remaining > 0L && !doneFlag) {
            val seg = current
            val dur = seg.durationMs
            if (directionSign >= 0) {
                val room = dur - positionMs
                if (remaining < room) {
                    positionMs += remaining
                    remaining = 0L
                } else {
                    remaining -= room
                    positionMs = dur
                    onBoundary(reachedEnd = true)
                }
            } else {
                val room = positionMs
                if (remaining < room) {
                    positionMs -= remaining
                    remaining = 0L
                } else {
                    remaining -= room
                    positionMs = 0L
                    onBoundary(reachedEnd = false)
                }
            }
        }
        return event()
    }

    private fun onBoundary(reachedEnd: Boolean) {
        loops += 1
        // A queued segment takes over at its own start and does not wrap the old range.
        if (segmentIndex + 1 < segments.size) {
            segmentIndex += 1
            positionMs = 0L
            directionSign = 1
            lastWrapped = true
            return
        }
        val seg = current
        val dur = seg.durationMs
        when (loopMode) {
            PlaybackLoopMode.ONCE -> {
                doneFlag = true
                lastWrapped = false
                positionMs = if (reachedEnd) dur else 0L
            }
            PlaybackLoopMode.LOOP -> {
                val limit = loopCount
                if (limit != null && loops >= limit) {
                    doneFlag = true
                    lastWrapped = false
                    positionMs = if (reachedEnd) dur else 0L
                } else {
                    lastWrapped = true
                    positionMs = if (reachedEnd) 0L else dur
                }
            }
            PlaybackLoopMode.BOOMERANG -> {
                val limit = loopCount
                directionSign = if (reachedEnd) -1 else 1
                if (limit != null && loops >= limit) {
                    doneFlag = true
                    lastWrapped = false
                } else {
                    lastWrapped = true
                }
            }
        }
    }
}
