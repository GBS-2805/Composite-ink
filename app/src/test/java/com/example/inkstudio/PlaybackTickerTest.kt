package com.example.inkstudio

import com.example.inkstudio.engine.PlaybackFrameGate
import com.example.inkstudio.engine.PlaybackTick
import com.example.inkstudio.engine.PlaybackTicker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Job 143: playback ticks come from a timer thread and missed frames are dropped. */
class PlaybackTickerTest {

    @Test
    fun gateCollapsesTicksWhileTheListenerIsBusy() {
        val gate = PlaybackFrameGate()
        // The listener was woken for tick 1 and is still busy: ticks 2..4 collapse.
        assertTrue(gate.tick(1L, 16L))
        assertFalse(gate.tick(2L, 32L))
        assertFalse(gate.tick(3L, 48L))
        assertFalse(gate.tick(4L, 64L))
        val first = gate.take()
        assertNotNull(first)
        assertEquals(4L, first!!.frame)
        assertEquals(64L, first.elapsedMs)
        assertEquals(3, first.droppedFrames)
        assertEquals(4L, gate.emitted)
        // Nothing pending: the next drain does nothing.
        assertNull(gate.take())
        // After the listener is free again the next tick wakes it and drops nothing.
        assertTrue(gate.tick(5L, 80L))
        val second = gate.take()!!
        assertEquals(5L, second.frame)
        assertEquals(0, second.droppedFrames)
    }

    @Test
    fun timerThreadKeepsWallClockTimeWhenTheListenerIsBlocked() {
        val gapMs = 10L
        val executor = Executors.newSingleThreadExecutor()
        val firstIn = CountDownLatch(1)
        val release = CountDownLatch(1)
        val secondIn = CountDownLatch(1)
        val ticks = Collections.synchronizedList(mutableListOf<PlaybackTick>())
        val ticker = PlaybackTicker(
            frameDelayMs = gapMs,
            onTick = { tick ->
                ticks.add(tick)
                if (ticks.size == 1) {
                    firstIn.countDown()
                    release.await(2, TimeUnit.SECONDS)
                }
                if (ticks.size == 2) secondIn.countDown()
            },
            deliver = { runnable -> executor.execute(runnable) }
        )
        try {
            ticker.start()
            assertTrue("first tick arrives", firstIn.await(2, TimeUnit.SECONDS))
            // The listener is busy with the old picture for about 12 frame times.
            Thread.sleep(120L)
            release.countDown()
            assertTrue("second tick arrives after the listener is free", secondIn.await(2, TimeUnit.SECONDS))
            val second = ticks[1]
            // The playhead jumps to the elapsed wall-clock time, not to gapMs * 2.
            assertTrue("elapsed ${second.elapsedMs} follows wall time", second.elapsedMs >= 100L)
            // The ticks that came during the busy picture were dropped, not queued.
            assertTrue("dropped ${second.droppedFrames}", second.droppedFrames >= 1)
            assertTrue("timer produced more ticks than delivered", ticker.framesEmitted > ticks.size.toLong())
            assertTrue(ticker.isRunning)
        } finally {
            ticker.stop()
            executor.shutdownNow()
        }
        assertFalse(ticker.isRunning)
    }

    @Test
    fun stopEndsTheTimerThreadPromptly() {
        val ticker = PlaybackTicker(5_000L, onTick = {}, deliver = { it.run() })
        val startedAt = System.nanoTime()
        ticker.start()
        Thread.sleep(20L)
        ticker.stop()
        val stopMs = (System.nanoTime() - startedAt) / 1_000_000L
        assertFalse(ticker.isRunning)
        assertTrue("stop took ${stopMs}ms", stopMs < 1_500L)
    }
}
