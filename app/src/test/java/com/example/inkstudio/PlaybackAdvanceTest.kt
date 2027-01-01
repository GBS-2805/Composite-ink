package com.example.inkstudio

import com.example.inkstudio.engine.PlaybackClock
import com.example.inkstudio.engine.PlaybackSegment
import com.example.inkstudio.engine.PreviewPlayback
import com.example.inkstudio.model.PlaybackLoopMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackAdvanceTest {
    @Test
    fun loopWrapsOnceCompletesAndBoomerangReversesDirection() {
        val loop = PlaybackClock(100L, 1100L, PlaybackLoopMode.LOOP)
        val wrapped = loop.advance(1250L)
        assertEquals(350L, wrapped.timeMs)
        assertTrue(wrapped.wrapped)
        assertFalse(wrapped.done)
        assertEquals(1, wrapped.loopsCompleted)

        val once = PlaybackClock(0L, 1000L, PlaybackLoopMode.ONCE)
        val ended = once.advance(1800L)
        assertEquals(1000L, ended.timeMs)
        assertTrue(ended.done)
        assertTrue(once.advance(500L).done)

        val bounce = PlaybackClock(0L, 1000L, PlaybackLoopMode.BOOMERANG)
        assertEquals(750L, bounce.advance(1250L).timeMs)
        assertEquals(-1, bounce.direction)
        val back = bounce.advance(500L)
        assertEquals(250L, back.timeMs)
        assertEquals(-1, back.direction)
        val forward = bounce.advance(1000L)
        assertEquals(750L, forward.timeMs)
        assertEquals(1, forward.direction)
    }

    @Test
    fun finiteLoopCountAndQueuedSegmentsAdvanceInOneRoutine() {
        val finite = PlaybackClock(0L, 1000L, PlaybackLoopMode.LOOP, loopCount = 2)
        val done = finite.advance(2500L)
        assertTrue(done.done)
        assertEquals(1000L, done.timeMs)
        assertEquals(2, done.loopsCompleted)

        val queued = PlaybackClock(0L, 1000L, PlaybackLoopMode.ONCE)
        queued.queue(PlaybackSegment(2000L, 2500L))
        val first = queued.advance(1200L)
        assertFalse(first.done)
        assertEquals(1, first.segmentIndex)
        assertEquals(2200L, first.timeMs)
        val second = queued.advance(400L)
        assertTrue(second.done)
        assertEquals(2500L, second.timeMs)

        val segmented = PlaybackClock(0L, 100L, PlaybackLoopMode.LOOP)
        segmented.playSegments(listOf(PlaybackSegment(500L, 700L), PlaybackSegment(900L, 1000L)))
        val ev = segmented.advance(250L)
        assertEquals(950L, ev.timeMs)
        assertEquals(1, ev.segmentIndex)
        assertFalse(ev.done)
    }

    @Test
    fun previewTimeAndMotionSamplingUseTheSameAdvanceRules() {
        val preview = PreviewPlayback(100L, 1000L, 24, 1, 42L, legacyDefaults = false)
        val midway = preview.timeAt(1250L, PlaybackLoopMode.BOOMERANG)
        assertEquals(100L + 750L, midway.timeMs)
        assertFalse(midway.stop)
        val end = preview.timeAt(3000L, PlaybackLoopMode.ONCE)
        assertEquals(100L + 1000L, end.timeMs)
        assertTrue(end.stop)
        assertEquals(250L, com.example.inkstudio.engine.MotionEngine.sampleMotionTime(1250L, 1000L, PlaybackLoopMode.LOOP))
    }
}
