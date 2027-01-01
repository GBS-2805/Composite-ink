package com.example.inkstudio

import com.example.inkstudio.engine.FlatKeyframeProperty
import com.example.inkstudio.engine.Interpolator
import com.example.inkstudio.engine.PreparedKey
import com.example.inkstudio.engine.PreparedTrack
import com.example.inkstudio.model.EasingType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Job 468: a moving keyframe cursor resumes forward sampling and resets only on a backward move. */
class KeyframeCursorTest {

    private fun key(timeMs: Long, value: Float) =
        PreparedKey(timeMs, value, EasingType.EXPO_OUT, Interpolator { it })

    private val keys = listOf(
        key(0L, 0f),
        key(100L, 10f),
        key(200L, 40f),
        key(300L, 50f)
    )

    @Test
    fun forwardSamplingResumesFromTheCursorAndMatchesAFreshSearch() {
        val property = FlatKeyframeProperty(PreparedTrack(keys))
        // Values are the same as a linear reference over the keys.
        assertEquals(5f, property.sample(50L), 0.001f)
        assertEquals(1, property.cursorResets) // first sample searches from zero
        assertEquals(0, property.cursorResumes)

        assertEquals(25f, property.sample(150L), 0.001f)
        assertEquals(50f, property.sample(300L), 0.001f)
        assertEquals(50f, property.sample(350L), 0.001f)
        assertEquals(0f, property.sample(0L), 0.001f)
        // Forward samples resume from the cursor; 300 and 350 clamped at the last key.
        assertEquals(10f, property.sample(100L), 0.001f)
        assertEquals(16f, property.sample(120L), 0.001f)
        assertEquals(1, property.cursorResets)
        assertEquals(3, property.cursorResumes) // 150, 100 and 120
        assertEquals(1, property.cursorIndex) // bracket for 120ms is key 1 (100..200)

        // Same frames from a fresh property that always searches from zero.
        repeat(8) { i ->
            val frame = 120f + i * 23f
            val fresh = FlatKeyframeProperty(PreparedTrack(keys))
            assertEquals(fresh.sample(frame), property.sample(frame), 0f)
        }
    }

    @Test
    fun backwardSamplingResetsTheCursorAndForwardResumesAgain() {
        val property = FlatKeyframeProperty(PreparedTrack(keys))
        assertEquals(45f, property.sample(250L), 0.001f)
        assertEquals(1, property.cursorResets) // first sample searches from zero
        assertEquals(0, property.cursorResumes)
        // Backward: cursor resets, binary search runs, value is still exact.
        assertEquals(25f, property.sample(150L), 0.001f)
        assertEquals(2, property.cursorResets)
        assertEquals(0, property.cursorResumes)
        // Forward from the new position resumes from the cursor again.
        assertEquals(48f, property.sample(280L), 0.001f)
        assertEquals(1, property.cursorResumes)
        assertEquals(2, property.cursorResets)
        // Sampling the same frame again does not reset the cursor.
        property.sample(280L)
        assertEquals(2, property.cursorResets)
        assertEquals(2, property.cursorResumes)
        // An explicit reset forces the next sample to search from zero.
        property.resetCursor()
        assertEquals(-1, property.cursorIndex)
        property.sample(50L)
        assertEquals(3, property.cursorResets)
    }

    @Test
    fun exactKeysAndEqualTimesKeepTheFirstDuplicate() {
        val dup = listOf(key(0L, 0f), key(100L, 10f), key(100L, 20f), key(300L, 30f))
        val property = FlatKeyframeProperty(PreparedTrack(dup))
        assertEquals(10f, property.sample(100L), 0f)
        assertEquals(10f, property.sample(100L), 0f)
        // Past the duplicate time the last key at 100 is the bracket start: 20 + (30 - 20) / 2.
        assertEquals(25f, property.sample(200L), 0.001f)
        val fresh = FlatKeyframeProperty(PreparedTrack(dup))
        for (f in listOf(0L, 100L, 100L, 200L, 50L, 250L, 300L, 400L)) {
            assertEquals(fresh.sample(f), property.sample(f), 0f)
        }
    }

    @Test
    fun preparedTrackLookupMovesTheCursorToo() {
        val track = PreparedTrack(keys)
        assertEquals(0, track.indexAt(50f))
        assertEquals(1, track.cursorResets) // first lookup searches from zero
        assertEquals(0, track.cursorResumes)
        assertEquals(1, track.indexAt(150f))
        assertEquals(2, track.indexAt(250f))
        assertEquals(1, track.cursorResets)
        assertEquals(2, track.cursorResumes)
        // Backward move resets and searches from zero.
        assertEquals(0, track.indexAt(10f))
        assertEquals(2, track.cursorResets)
        assertEquals(2, track.cursorResumes)
        // Forward again from the reset cursor, landing on the exact key 200.
        assertEquals(2, track.indexAt(200f))
        assertEquals(2, track.cursorResets)
        assertEquals(3, track.cursorResumes)
        assertTrue(track.cursorResumes >= 3)
    }

    @Test
    fun sharedTrackLookupsFromSeveralThreadsStayExact() {
        // LottieTrackCache shares one PreparedTrack between samplers. Concurrent
        // lookups must return the exact key and must not lose counter updates.
        val track = PreparedTrack(keys)
        val threads = 4
        val lookupsPerThread = 5_000
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(threads)
        try {
            val futures = (0 until threads).map { id ->
                pool.submit<Int> {
                    start.await()
                    var sum = 0
                    for (i in 0 until lookupsPerThread) {
                        val frame = ((i * 7 + id * 31) % 400).toFloat()
                        val expected = keys.indexOfLast { it.timeMs.toFloat() <= frame }.coerceAtLeast(0)
                        assertEquals(expected, track.indexAt(frame))
                        sum += expected
                    }
                    sum
                }
            }
            start.countDown()
            futures.forEach { it.get(30, TimeUnit.SECONDS) }
        } finally {
            pool.shutdownNow()
        }
        assertEquals(threads * lookupsPerThread, track.cursorResumes + track.cursorResets)
    }

    @Test
    fun sharedFlatPropertySamplesFromSeveralThreadsStayExact() {
        // LottieTrackCache.scalar shares one FlatKeyframeProperty between
        // samplers. Concurrent samples must return the exact value and keep
        // the cursor and sample counters exact.
        val property = FlatKeyframeProperty(PreparedTrack(keys))
        val threads = 4
        val samplesPerThread = 5_000
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(threads)
        try {
            val futures = (0 until threads).map { id ->
                pool.submit<Int> {
                    start.await()
                    var sum = 0
                    for (i in 0 until samplesPerThread) {
                        // Interior frames only, so every sample moves the cursor.
                        val frame = 10f + ((i * 7 + id * 31) % 280)
                        val expected = expectedValue(frame)
                        assertEquals(expected, property.sample(frame), 0.001f)
                        sum += expected.toInt()
                    }
                    sum
                }
            }
            start.countDown()
            futures.forEach { it.get(30, TimeUnit.SECONDS) }
        } finally {
            pool.shutdownNow()
        }
        assertEquals(threads * samplesPerThread, property.sampleCount)
        assertEquals(threads * samplesPerThread, property.cursorResumes + property.cursorResets)
    }

    private fun expectedValue(frame: Float): Float {
        val i = keys.indexOfLast { it.timeMs.toFloat() <= frame }.coerceAtLeast(0)
        if (i >= keys.size - 1) return keys.last().value
        val a = keys[i]
        val b = keys[i + 1]
        val t = (frame - a.timeMs) / (b.timeMs - a.timeMs).toFloat()
        return a.value + (b.value - a.value) * t
    }
}
