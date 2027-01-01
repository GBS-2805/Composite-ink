package com.example.inkstudio.engine

import com.example.inkstudio.model.Keyframe
import com.example.inkstudio.model.SceneNode
import java.util.IdentityHashMap
import kotlin.math.abs

/*
 * Adapted from ThorVG, src/modules/lottie/tvgLottieProperty.h
 * (LottieGenericProperty::operator(), loop, nearest, prepare) and
 * src/modules/lottie/tvgLottieProperty.cpp (bsearch, nearest, loop).
 *
 * Copyright (c) 2023 - 2026 ThorVG project. All rights reserved.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING
 * FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS
 * IN THE SOFTWARE.
 */

/** Loop ranges as ThorVG's LottieProperty::Loop. */
enum class LottieLoopMode {
    IN_CYCLE,
    IN_PING_PONG,
    OUT_CYCLE,
    OUT_PING_PONG
}

/**
 * Flat-array sampling helpers. Times and values sit in one flat array with a
 * stride of two ([time, value] pairs), so the binary search walks one array.
 */
object LottiePropertyMath {
    const val STRIDE = 2
    const val TIME_OFFSET = 0
    const val VALUE_OFFSET = 1
    const val EPSILON = 1.0e-6f

    fun equal(a: Float, b: Float): Boolean = abs(a - b) <= EPSILON

    /** Last key whose time is at or before [frameNo], clamped to 0..count-1. */
    fun bsearch(frames: FloatArray, count: Int, frameNo: Float): Int {
        var low = 0
        var high = count - 1
        while (low <= high) {
            val mid = low + (high - low) / 2
            if (frameNo < frames[STRIDE * mid + TIME_OFFSET]) high = mid - 1 else low = mid + 1
        }
        if (high < low) low = high
        if (low < 0) low = 0
        return low
    }

    /** Key nearest to [frameNo]; ties go to the later key, as ThorVG does. */
    fun nearest(frames: FloatArray, count: Int, frameNo: Float): Int {
        val key = bsearch(frames, count, frameNo)
        if (key == count - 1) return key
        val a = abs(frames[STRIDE * key + TIME_OFFSET] - frameNo)
        val b = abs(frames[STRIDE * (key + 1) + TIME_OFFSET] - frameNo)
        return if (a < b) key else key + 1
    }

    /** Time of key [index], or the first/last time when out of range. */
    fun frameNo(frames: FloatArray, count: Int, index: Int): Float {
        val i = index.coerceIn(0, count - 1)
        return frames[STRIDE * i + TIME_OFFSET]
    }

    /**
     * Port of LottieProperty::loop. [firstNo] is the first key time and [inNo] /
     * [outNo] bound the in/out range; [inOut] is the matching endpoint.
     */
    fun loop(
        frameNo: Float,
        mode: LottieLoopMode,
        inOut: Float,
        firstNo: Float,
        inNo: Float,
        outNo: Float
    ): Float {
        val frame = frameNo - firstNo
        return when (mode) {
            LottieLoopMode.IN_CYCLE -> {
                val range = inOut - firstNo
                if (range == 0f) frameNo else (frame % range) + inNo
            }
            LottieLoopMode.IN_PING_PONG -> {
                val range = inOut - inNo
                if (range == 0f) frameNo else {
                    val forward = ((frame / range).toInt() % 2) == 0
                    val rem = frame % range
                    (if (forward) rem else range - rem) + inNo
                }
            }
            LottieLoopMode.OUT_CYCLE -> {
                val range = outNo - firstNo
                if (range == 0f) frameNo else (frame % range) + firstNo
            }
            LottieLoopMode.OUT_PING_PONG -> {
                val range = outNo - firstNo
                if (range == 0f) frameNo else {
                    val forward = ((frame / range).toInt() % 2) == 0
                    val rem = frame % range
                    (if (forward) rem else range - rem) + firstNo
                }
            }
        }
    }

    /** Cycles a frame value through [start]..[end]. */
    fun cycle(frame: Float, start: Float, end: Float): Float =
        loop(frame, LottieLoopMode.OUT_CYCLE, end, start, end, end)

    /** Ping-pongs a frame value through [start]..[end]. */
    fun pingPong(frame: Float, start: Float, end: Float): Float =
        loop(frame, LottieLoopMode.OUT_PING_PONG, end, start, end, end)
}

/**
 * A keyframed scalar property stored as one flat array of [time, value] pairs.
 * Sampling clamps at both ends, returns the exact key value at a key time, and
 * otherwise interpolates the bracketing pair with one scalar parameter mapped
 * through the end key's interpolator.
 */
class FlatKeyframeProperty(private val track: PreparedTrack) {
    val count: Int = track.keys.size
    /** Flat key data: key i is [frames[2*i] time, frames[2*i + 1] value]. */
    val frames: FloatArray = FloatArray(count * LottiePropertyMath.STRIDE).also { array ->
        track.keys.forEachIndexed { i, key ->
            array[i * LottiePropertyMath.STRIDE + LottiePropertyMath.TIME_OFFSET] = key.timeMs.toFloat()
            array[i * LottiePropertyMath.STRIDE + LottiePropertyMath.VALUE_OFFSET] = key.value
        }
    }

    // LottieTrackCache.scalar shares one FlatKeyframeProperty between samplers,
    // so the guarded sample, cursor and counters are guarded by a lock.
    private val stateLock = Any()
    private var guardedFrameId: Int = FrameProperty.UNSET
    private var guardedFrameNo: Float = Float.NaN
    private var guardedValue: Float = 0f
    private var guardedHasValue: Boolean = false

    // Moving keyframe cursor (lottie-web PropertyFactory interpolateValue:
    // _lastKeyframeIndex / lastIndex). The last bracketing key and the last
    // sampled frame are kept so a forward frame resumes from there instead of
    // searching from zero. Only a backward frame resets the cursor.
    private var cursorKey: Int = -1
    private var cursorFrame: Float = Float.NaN
    private var sampleCountValue: Int = 0
    private var resumeCount: Int = 0
    private var resetCount: Int = 0
    private var modifiedValue: Boolean = false

    /** Number of raw samples computed by [sample]. */
    val sampleCount: Int get() = synchronized(stateLock) { sampleCountValue }
    /** Number of forward samples that resumed from the cursor. */
    val cursorResumes: Int get() = synchronized(stateLock) { resumeCount }
    /** Number of cursor resets that fell back to the binary search (backward move or first sample). */
    val cursorResets: Int get() = synchronized(stateLock) { resetCount }
    /** Key index the cursor sits on after the last sample, or -1 before the first. */
    val cursorIndex: Int get() = synchronized(stateLock) { cursorKey }

    /** Forgets the cursor; the next sample searches from zero. */
    fun resetCursor() {
        synchronized(stateLock) {
            cursorKey = -1
            cursorFrame = Float.NaN
        }
    }
    /** True when the latest guarded sample moved the value. */
    val modified: Boolean get() = synchronized(stateLock) { modifiedValue }

    fun timeAt(index: Int): Float = LottiePropertyMath.frameNo(frames, count, index)
    fun valueAt(index: Int): Float = frames[index * LottiePropertyMath.STRIDE + LottiePropertyMath.VALUE_OFFSET]

    fun nearestIndex(frameNo: Float): Int = LottiePropertyMath.nearest(frames, count, frameNo)

    /**
     * Samples once per frame identifier for the same frame time. A second
     * consumer in the same frame gets the stored value. [modified] is set only
     * when the sampled value moved past the Lottie epsilon.
     */
    fun sample(frameNo: Float, frameId: Int): Float = synchronized(stateLock) {
        if (guardedHasValue && guardedFrameId == frameId && guardedFrameNo == frameNo) {
            modifiedValue = false
            return guardedValue
        }
        val next = sample(frameNo)
        modifiedValue = !guardedHasValue || abs(next - guardedValue) > LottiePropertyMath.EPSILON
        guardedValue = next
        guardedFrameId = frameId
        guardedFrameNo = frameNo
        guardedHasValue = true
        next
    }

    fun sample(timeMs: Long, frameId: Int): Float = sample(timeMs.toFloat(), frameId)

    fun invalidateFrame() {
        synchronized(stateLock) {
            guardedFrameId = FrameProperty.UNSET
            guardedFrameNo = Float.NaN
            guardedHasValue = false
            modifiedValue = false
        }
    }

    /** Samples at [frameNo] (milliseconds as a float, matching the key times). */
    fun sample(frameNo: Float): Float = synchronized(stateLock) {
        sampleCountValue++
        require(count > 0) { "FlatKeyframeProperty needs at least one key" }
        if (count == 1 || frameNo <= timeAt(0)) {
            cursorKey = 0
            cursorFrame = frameNo
            return valueAt(0)
        }
        if (frameNo >= timeAt(count - 1)) {
            cursorKey = count - 1
            cursorFrame = frameNo
            return valueAt(count - 1)
        }
        val key = resumeKey(frameNo)
        if (key >= count - 1) return valueAt(count - 1)
        if (LottiePropertyMath.equal(timeAt(key), frameNo)) {
            var k = key
            // Equal times: keep the first key at that time, as the old scan did.
            while (k > 0 && LottiePropertyMath.equal(timeAt(k - 1), frameNo)) k--
            cursorKey = k
            return valueAt(k)
        }
        val t0 = timeAt(key)
        val t1 = timeAt(key + 1)
        val rawT = if (t1 == t0) 0f else (frameNo - t0) / (t1 - t0)
        val eased = track.keys[key + 1].interpolator.map(rawT)
        VectorMath.lerp(valueAt(key), valueAt(key + 1), eased)
    }

    /**
     * Bracketing key for [frameNo], clamped to 0..count-1. Moving forward
     * (or sampling the same frame again) steps on from the cached key; a
     * backward move resets the cursor and searches from zero again.
     */
    private fun resumeKey(frameNo: Float): Int {
        var key: Int
        if (cursorKey >= 0 && frameNo >= cursorFrame) {
            key = cursorKey
            while (key + 1 < count && timeAt(key + 1) <= frameNo) key++
            resumeCount++
        } else {
            key = LottiePropertyMath.bsearch(frames, count, frameNo)
            resetCount++
        }
        cursorKey = key
        cursorFrame = frameNo
        return key
    }

    fun sample(timeMs: Long): Float = sample(timeMs.toFloat())
}

/**
 * Prepared keyframe tracks kept by list identity, so each track's easing objects
 * and flat arrays are built once (at parse time for loaded board files).
 */
object LottieTrackCache {
    private const val MAX_TRACKS = 512
    private val lock = Any()
    private val tracks = IdentityHashMap<List<Keyframe>, PreparedTrack>()
    private val scalars = IdentityHashMap<List<Keyframe>, FlatKeyframeProperty>()

    /** Number of tracks prepared since the last [clear]. */
    var prepareCount: Int = 0
        private set

    fun prepared(track: List<Keyframe>): PreparedTrack = synchronized(lock) {
        tracks[track]?.let { return it }
        if (tracks.size >= MAX_TRACKS) {
            tracks.clear()
            scalars.clear()
        }
        prepareCount++
        PreparedTrack.prepare(track).also { tracks[track] = it }
    }

    fun scalar(track: List<Keyframe>): FlatKeyframeProperty = synchronized(lock) {
        scalars[track] ?: FlatKeyframeProperty(prepared(track)).also { scalars[track] = it }
    }

    /** Warms the prepared tracks of one node, called when a board file is parsed. */
    fun prepareNode(node: SceneNode) {
        node.keyframes.values.forEach { prepared(it) }
    }

    fun clear() {
        synchronized(lock) {
            tracks.clear()
            scalars.clear()
            prepareCount = 0
        }
    }
}
