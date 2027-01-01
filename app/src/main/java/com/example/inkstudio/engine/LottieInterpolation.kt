package com.example.inkstudio.engine

import com.example.inkstudio.model.EasingType
import com.example.inkstudio.model.Keyframe
import com.example.inkstudio.model.PathAnchor
import kotlin.math.abs

/*
 * Adapted from ThorVG, src/modules/lottie/tvgLottieProperty.h
 * (LottieScalarFrame, LottieVectorFrame, prepare, angle),
 * src/modules/lottie/tvgLottieCommon.h (LottieInterpolator, holdInterpolator),
 * src/common/tvgInterpolator.h (Interpolator, BezierInterpolator, HoldInterpolator)
 * and src/common/tvgMath.h (Bezier::Easing, Bezier::lengthApprox, atApprox, split),
 * lottie-web player/js/utils/bez.js (pointOnLine2D, buildBezierData straight-line
 * shortcut) and player/js/utils/PropertyFactory.js (slerp).
 *
 * Copyright (c) 2020 - 2026 the ThorVG project. All rights reserved.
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

/** A point in the motion space, used by spatial Bezier keyframe segments. */
data class MotionPoint(val x: Float, val y: Float) {
    operator fun plus(other: MotionPoint) = MotionPoint(x + other.x, y + other.y)
    operator fun minus(other: MotionPoint) = MotionPoint(x - other.x, y - other.y)
    operator fun times(k: Float) = MotionPoint(x * k, y * k)
    operator fun div(k: Float) = MotionPoint(x / k, y / k)

    /** ThorVG's fast point distance (alpha max plus beta min, 3/8). */
    fun approxDistance(other: MotionPoint): Float {
        var dx = other.x - x
        var dy = other.y - y
        if (dx < 0f) dx = -dx
        if (dy < 0f) dy = -dy
        return if (dx > dy) dx + 0.375f * dy else dy + 0.375f * dx
    }
}

/** Maps normalized keyframe progress to eased progress, as ThorVG's Interpolator::map. */
fun interface Interpolator {
    fun map(t: Float): Float
}

/** One shared hold interpolator; a held key keeps its start value until the next key. */
object HoldInterpolator : Interpolator {
    override fun map(t: Float): Float = if (t < 1f) 0f else 1f
}

/**
 * Cubic bezier easing with the control points (outX, outY) and (inX, inY).
 * Port of Bezier::Easing from tvgMath.h: eleven x samples, then Newton steps
 * or bisection to solve the curve for the given progress.
 */
class BezierInterpolator(outX: Float, outY: Float, inX: Float, inY: Float) : Interpolator {
    private val linear = outX == outY && inX == inY
    private val aX = 1f - inX * 3f + outX * 3f
    private val bX = inX * 3f - outX * 6f
    private val cX = outX * 3f
    private val aY = 1f - inY * 3f + outY * 3f
    private val bY = inY * 3f - outY * 6f
    private val cY = outY * 3f
    private val samples = FloatArray(SAMPLE_CNT)

    init {
        if (!linear) {
            for (i in 0 until SAMPLE_CNT) {
                val t = i * SAMPLE_STEP
                samples[i] = cubic(t, aX, bX, cX)
            }
        }
    }

    constructor(out: MotionPoint, inPoint: MotionPoint) : this(out.x, out.y, inPoint.x, inPoint.y)

    override fun map(t: Float): Float {
        if (linear) return t
        val curveT = solve(t)
        return cubic(curveT, aY, bY, cY)
    }

    private fun solve(x: Float): Float {
        var lo = 0f
        var sample = 1
        while (sample != SAMPLE_CNT - 1 && samples[sample] <= x) {
            lo += SAMPLE_STEP
            sample++
        }
        var t = lo + (x - samples[sample - 1]) / (samples[sample] - samples[sample - 1]) * SAMPLE_STEP
        var slope = 3f * aX * t * t + 2f * bX * t + cX
        if (slope == 0f) return t
        if (slope >= 0.02f) {
            for (i in 0 until 4) {
                if (slope == 0f) break
                val error = cubic(t, aX, bX, cX) - x
                t -= error / slope
                slope = 3f * aX * t * t + 2f * bX * t + cX
            }
            return t
        }
        var hi = lo + SAMPLE_STEP
        for (i in 0 until 10) {
            t = lo + (hi - lo) * 0.5f
            val error = cubic(t, aX, bX, cX) - x
            if (!(abs(error) > 1e-7f)) break
            if (error > 0f) hi = t else lo = t
        }
        return t
    }

    private fun cubic(t: Float, a: Float, b: Float, c: Float): Float = ((a * t + b) * t + c) * t

    companion object {
        const val SAMPLE_CNT = 11
        const val SAMPLE_STEP = 1f / (SAMPLE_CNT - 1)
    }
}

/**
 * Adapter for the app's named easing curves. One is built per key, as the Lottie
 * parser stores an interpolator on each keyframe. Calls the same easing maths as
 * [MotionEngine.evalEasing], so existing motion gives the same values.
 */
class EasingInterpolator(val easing: EasingType) : Interpolator {
    override fun map(t: Float): Float = MotionEngine.evalEasing(easing, t)
}

object LottieInterpolators {
    fun forEasing(easing: EasingType): Interpolator = EasingInterpolator(easing)

    fun bezier(outX: Float, outY: Float, inX: Float, inY: Float): Interpolator =
        BezierInterpolator(outX, outY, inX, inY)
}

/**
 * A cubic Bezier motion segment with a precomputed arc length. [length] is
 * computed once when the frame is parsed; sampling maps progress through the
 * interpolator and then walks the curve by arc length, so speed is constant.
 */
class SpatialBezier(
    val start: MotionPoint,
    val ctrl1: MotionPoint,
    val ctrl2: MotionPoint,
    val end: MotionPoint
) {
    /**
     * True when the tangents lie on the straight line from start to end, or
     * the endpoints coincide. The curve then drops its tangents and uses
     * linear interpolation, as the lottie-web buildBezierData shortcut does.
     */
    val isLinear: Boolean = isStraightSegment(start, ctrl1, ctrl2, end)

    /** Approximate arc length, computed once for this segment when first needed. */
    val length: Float by lazy(LazyThreadSafetyMode.NONE) {
        if (isLinear) start.approxDistance(end) else bezLength(this)
    }

    fun at(t: Float): MotionPoint {
        if (isLinear) return start + (end - start) * t
        val it = 1f - t
        val a = start * it + ctrl1 * t
        val b = ctrl1 * it + ctrl2 * t
        val c = ctrl2 * it + end * t
        val ab = a * it + b * t
        val bc = b * it + c * t
        return ab * it + bc * t
    }

    /** Splits the curve at [t] into the part before and after that parameter. */
    fun split(t: Float): Pair<SpatialBezier, SpatialBezier> {
        val c1 = start + (ctrl1 - start) * t
        val c2 = ctrl1 + (ctrl2 - ctrl1) * t
        val c3 = ctrl2 + (end - ctrl2) * t
        val c21 = c1 + (c2 - c1) * t
        val c32 = c2 + (c3 - c2) * t
        val mid = c21 + (c32 - c21) * t
        return SpatialBezier(start, c1, c21, mid) to SpatialBezier(mid, c32, c3, end)
    }

    /** Cubic parameter for arc distance [at], as Bezier::atApprox in tvgMath.cpp. */
    fun parameterAtArcLength(at: Float, arcLength: Float = length): Float {
        if (at <= 0f) return 0f
        if (at >= arcLength) return 1f
        if (isLinear) return if (arcLength <= 0f) 0f else (at / arcLength).coerceIn(0f, 1f)
        var biggest = 1f
        var smallest = 0f
        var t = 0.5f
        var guard = 0
        while (guard++ < 64) {
            val left = split(t).first
            val leftLength = bezLength(left)
            if (abs(leftLength - at) < BEZIER_EPSILON || abs(smallest - biggest) < 1e-3f) break
            if (leftLength < at) {
                smallest = t
                t = (t + biggest) * 0.5f
            } else {
                biggest = t
                t = (smallest + t) * 0.5f
            }
        }
        return t
    }

    /** Point at arc distance [distance] from the start. */
    fun atArcLength(distance: Float, arcLength: Float = length): MotionPoint =
        at(parameterAtArcLength(distance, arcLength))

    /**
     * Point at [progress] (0..1 time). The progress goes through [interpolator]
     * first, then the eased value selects the arc length to sample.
     */
    fun sample(progress: Float, interpolator: Interpolator? = null): MotionPoint {
        val eased = interpolator?.map(progress) ?: progress
        if (isLinear) return start + (end - start) * eased
        return at(parameterAtArcLength(eased * length))
    }

    companion object {
        private const val BEZIER_EPSILON = 1e-2f
        private const val LINE_EPSILON = 0.001f

        private fun pointOnLine2D(a: MotionPoint, b: MotionPoint, p: MotionPoint): Boolean {
            val det = (a.x * b.y) + (a.y * p.x) + (b.x * p.y) -
                (p.x * b.y) - (p.y * a.x) - (b.x * a.y)
            return det > -LINE_EPSILON && det < LINE_EPSILON
        }

        private fun isStraightSegment(
            start: MotionPoint,
            ctrl1: MotionPoint,
            ctrl2: MotionPoint,
            end: MotionPoint
        ): Boolean {
            if (start.approxDistance(end) <= 1e-6f) return true
            return pointOnLine2D(start, end, ctrl1) && pointOnLine2D(start, end, ctrl2)
        }

        private fun bezLength(cur: SpatialBezier): Float {
            val len = cur.start.approxDistance(cur.ctrl1) +
                cur.ctrl1.approxDistance(cur.ctrl2) +
                cur.ctrl2.approxDistance(cur.end)
            val chord = cur.start.approxDistance(cur.end)
            if (abs(len - chord) > BEZIER_EPSILON) {
                val (left, right) = cur.split(0.5f)
                return bezLength(left) + bezLength(right)
            }
            return len
        }
    }
}

/**
 * One keyframe with its easing object built once. A held key points at the one
 * shared [HoldInterpolator].
 */
class PreparedKey(
    val timeMs: Long,
    val value: Float,
    val easing: EasingType,
    val interpolator: Interpolator,
    val morphAnchors: List<PathAnchor>? = null
) {
    fun isHeld(): Boolean = interpolator === HoldInterpolator

    companion object {
        /** A held key: zero progress holds the start value; progress 1 jumps to the end value. */
        fun hold(
            timeMs: Long,
            value: Float,
            easing: EasingType = EasingType.EXPO_OUT,
            morphAnchors: List<PathAnchor>? = null
        ): PreparedKey = PreparedKey(timeMs, value, easing, HoldInterpolator, morphAnchors)
    }
}

/** Keyframes with their easing objects, built when the track is prepared. */
class PreparedTrack(val keys: List<PreparedKey>) {
    // Moving keyframe cursor (lottie-web PropertyFactory): the last bracketing
    // key is reused while the frame moves forward. A backward move resets it.
    // The track is shared through LottieTrackCache, so the cursor and its
    // counters are guarded by a lock for concurrent samplers.
    private val cursorLock = Any()
    private var cursorKey: Int = -1
    private var cursorFrame: Float = Float.NaN
    private var resumeCount: Int = 0
    private var resetCount: Int = 0

    /** Forward lookups that resumed from the cursor. */
    val cursorResumes: Int get() = synchronized(cursorLock) { resumeCount }
    /** Lookups that reset the cursor and searched from zero (backward move or first lookup). */
    val cursorResets: Int get() = synchronized(cursorLock) { resetCount }
    /** Key index the cursor sits on after the last lookup, or -1 before the first. */
    val cursorIndex: Int get() = synchronized(cursorLock) { cursorKey }

    /** Forgets the cursor; the next lookup searches from zero. */
    fun resetCursor() {
        synchronized(cursorLock) {
            cursorKey = -1
            cursorFrame = Float.NaN
        }
    }

    /** Last key with time at or before [frameMs] (cursor while moving forward, else binary search). */
    fun indexAt(frameMs: Float): Int {
        if (keys.isEmpty()) return 0
        synchronized(cursorLock) {
            val low: Int
            if (cursorKey >= 0 && frameMs >= cursorFrame) {
                var resumed = cursorKey
                while (resumed + 1 < keys.size && keys[resumed + 1].timeMs.toFloat() <= frameMs) resumed++
                low = resumed
                resumeCount++
            } else {
                var lo = 0
                var high = keys.size - 1
                while (lo <= high) {
                    val mid = lo + (high - lo) / 2
                    if (frameMs < keys[mid].timeMs) high = mid - 1 else lo = mid + 1
                }
                if (high < lo) lo = high
                if (lo < 0) lo = 0
                low = lo
                resetCount++
            }
            // At an exact key with equal times, keep the first key, as the old scan did.
            var key = low
            if (keys[key].timeMs.toFloat() == frameMs) {
                while (key > 0 && keys[key - 1].timeMs == keys[key].timeMs) key--
            }
            cursorKey = key
            cursorFrame = frameMs
            return key
        }
    }

    /** Maps raw progress through the end key's interpolation function before mixing. */
    fun mix(a: Float, b: Float, rawT: Float, endKeyIndex: Int): Float {
        val eased = keys[endKeyIndex].interpolator.map(rawT)
        return VectorMath.lerp(a, b, eased)
    }

    companion object {
        /**
         * Sorts [keys] by time and builds the easing object once per key. Keys
         * whose id is in [holdIds] use the shared [HoldInterpolator].
         */
        fun prepare(keys: List<Keyframe>, holdIds: Set<String> = emptySet()): PreparedTrack {
            val prepared = keys.sortedBy { it.timeMs }.map { key ->
                val interpolator = if (key.id in holdIds) HoldInterpolator
                else LottieInterpolators.forEasing(key.easing)
                PreparedKey(key.timeMs, key.value, key.easing, interpolator, key.morphAnchors)
            }
            return PreparedTrack(prepared)
        }
    }
}
