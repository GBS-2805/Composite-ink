package com.example.inkstudio.engine

/*
 * Adapted from OpenToonz, toonz/sources/include/toonzqt/flipconsole.h (lines 51-75,
 * the playback timer members) and toonz/sources/toonzqt/flipconsole.cpp
 * (lines 221-236, the timer callback): playback frames come from a dedicated
 * timer thread, and a tick only moves the playhead. When the picture of the
 * current frame is not ready yet, the next tick still plays, so the missed
 * picture is dropped instead of slowing playback down.
 *
 * OpenToonz
 * All contributions by DWANGO:
 * Copyright (c) 2016 - 2026, DWANGO Co., Ltd.
 * All other contributions:
 * Copyright (c) 2016 - 2026, the respective contributors.
 *
 * BSD 3-Clause "New" or "Revised" License
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice,
 *    this list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright
 *    notice, this list of conditions and the following disclaimer in the
 *    documentation and/or other materials provided with the distribution.
 * 3. Neither the name of the copyright holder nor the names of its contributors
 *    may be used to endorse or promote products derived from this software
 *    without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 */

/** One playback frame tick: where the playhead must go and how many ticks were skipped. */
data class PlaybackTick(
    /** Time since the playback timer started, in milliseconds. */
    val elapsedMs: Long,
    /** Monotonic tick slot number. */
    val frame: Long,
    /** Ticks that collapsed into this one because the listener was still busy. */
    val droppedFrames: Int
)

/**
 * Collapses timer ticks while the listener is still busy with the last picture.
 *
 * The timer thread calls [tick]; the listener thread calls [take]. While a
 * wake-up is still pending, newer ticks replace the pending one, so the
 * listener always jumps to the newest elapsed time. [PlaybackTick.droppedFrames]
 * counts the ticks that were replaced.
 */
class PlaybackFrameGate {
    private val lock = Any()
    private var pendingFrame = 0L
    private var pendingElapsedMs = 0L
    private var scheduled = false
    private var deliveredFrame = 0L
    private var emittedCount = 0L

    /** Ticks recorded since the start, including collapsed ones. */
    val emitted: Long get() = synchronized(lock) { emittedCount }

    /** Timer side: records a tick. True means the listener must be woken with [take]. */
    fun tick(frame: Long, elapsedMs: Long): Boolean = synchronized(lock) {
        emittedCount += 1L
        pendingFrame = frame
        pendingElapsedMs = elapsedMs
        if (scheduled) {
            false
        } else {
            scheduled = true
            true
        }
    }

    /** Listener side: newest pending tick, or null when nothing is pending. */
    fun take(): PlaybackTick? = synchronized(lock) {
        if (!scheduled) return null
        scheduled = false
        val dropped = (pendingFrame - deliveredFrame - 1L).toInt().coerceAtLeast(0)
        deliveredFrame = pendingFrame
        PlaybackTick(pendingElapsedMs, pendingFrame, dropped)
    }

    fun reset() = synchronized(lock) {
        pendingFrame = 0L
        pendingElapsedMs = 0L
        scheduled = false
        deliveredFrame = 0L
        emittedCount = 0L
    }
}

/**
 * Dedicated playback timer thread. The thread wakes every [frameDelayMs] from
 * an elapsed timer; a tick only moves the playhead. [deliver] hands the drain
 * runnable to the listener thread (the main thread in the app). A listener that
 * is still busy with the last picture is not waited for: newer ticks replace
 * the pending one, the old picture stays, and the playhead moves to the elapsed
 * time on the next drain. Playback therefore stays on time while frames are
 * dropped.
 */
class PlaybackTicker(
    frameDelayMs: Long,
    private val onTick: (PlaybackTick) -> Unit,
    private val deliver: (Runnable) -> Unit
) {
    private val gapMs: Long = frameDelayMs.coerceAtLeast(1L)
    private val gate = PlaybackFrameGate()
    @Volatile private var running = false
    private var thread: Thread? = null
    private val drain = Runnable {
        val tick = gate.take() ?: return@Runnable
        if (running) onTick(tick)
    }

    val isRunning: Boolean get() = running

    /** Ticks produced by the timer thread so far, including collapsed ones. */
    val framesEmitted: Long get() = gate.emitted

    fun start() {
        if (running) return
        running = true
        thread = Thread({ loop() }, "ink-playback-timer").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        if (!running) return
        running = false
        thread?.interrupt()
        thread = null
    }

    private fun loop() {
        val startNs = System.nanoTime()
        var frame = 0L
        while (running) {
            frame += 1L
            val dueNs = startNs + frame * gapMs * 1_000_000L
            val nowNs = System.nanoTime()
            if (dueNs > nowNs) {
                val waitMs = ((dueNs - nowNs) + 999_999L) / 1_000_000L
                try {
                    Thread.sleep(waitMs)
                } catch (_: InterruptedException) {
                    break
                }
                if (!running) break
            } else if (nowNs - dueNs >= gapMs * 1_000_000L) {
                // The timer thread itself fell behind: jump to the live frame slot
                // instead of emitting the missed ticks one by one.
                val slot = ((nowNs - startNs) / (gapMs * 1_000_000L)).coerceAtLeast(frame)
                if (slot > frame) frame = slot
            }
            if (!running) break
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            if (gate.tick(frame, elapsedMs)) deliver(drain)
        }
    }
}
