package com.example.inkstudio.engine

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

/*
 * Adapted from lottie-web, player/js/animation/AnimationItem.js
 * (setSubframe, gotoFrame, renderFrame), player/js/renderers/SVGRendererBase.js
 * (renderFrame early return) and
 * player/js/renderers/CanvasRendererBase.js (renderFrame same-frame check).
 *
 * lottie-web
 * Copyright (c) 2018 the respective contributors
 * MIT License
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
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */

/**
 * Playback position with the raw floating frame kept apart from the frame that
 * is shown. [rawFrame] is the continuous clock position. [currentFrame] is the
 * frame handed to the renderer: truncated to an integer by default, or kept
 * fractional when [isSubframeEnabled] is true.
 *
 * [firstFrame] is the offset added for the renderer. [segmentStart] and
 * [segmentEnd] limit the visible range inside the animation, and [totalFrames]
 * limits the animation itself. [gotoFrame] returns null when the renderer is
 * asked for the frame it already shows, so the picture is not redrawn.
 */
class FramePosition(
    var firstFrame: Float = 0f,
    var segmentStart: Float = 0f,
    var segmentEnd: Float = Float.POSITIVE_INFINITY,
    var totalFrames: Float = Float.POSITIVE_INFINITY
) {
    var rawFrame: Float = 0f
    var isSubframeEnabled: Boolean = false

    /** Frame shown after truncation (or not) and clamping. */
    var currentFrame: Float = Float.NaN
        private set

    /** Last frame passed to the renderer, or NaN before the first render. */
    var renderedFrame: Float = Float.NaN
        private set

    /** Number of frames actually sent to the renderer. */
    var renderCalls: Int = 0
        private set

    /** Number of render requests skipped because the frame did not change. */
    var skippedRenders: Int = 0
        private set

    /** The subframe switch, as AnimationItem.setSubframe. */
    fun setSubframe(flag: Boolean) {
        isSubframeEnabled = flag
    }

    /** Moves the raw clock position without touching the displayed frame. */
    fun seek(raw: Float) {
        rawFrame = raw
    }

    fun advance(deltaFrames: Float) {
        rawFrame += deltaFrames
    }

    /**
     * Clamps the raw frame into the animation and segment range, truncates it
     * unless subframes are on, and returns the frame for the renderer. Returns
     * null when the renderer already shows that frame.
     */
    fun gotoFrame(): Float? {
        val animationEnd = if (totalFrames.isFinite()) max(0f, totalFrames) else Float.POSITIVE_INFINITY
        val segStart = segmentStart.coerceIn(0f, animationEnd)
        val segEnd = if (segmentEnd.isFinite()) {
            segmentEnd.coerceIn(segStart, animationEnd)
        } else animationEnd
        val clamped = rawFrame.coerceIn(segStart, segEnd)
        currentFrame = if (isSubframeEnabled) {
            clamped
        } else {
            val low = ceil(segStart)
            val high = floor(segEnd)
            if (low <= high) floor(clamped).coerceIn(low, high) else segStart
        }
        val request = currentFrame + firstFrame
        if (renderedFrame == request) {
            skippedRenders++
            return null
        }
        renderedFrame = request
        renderCalls++
        return request
    }

    /** Displayed frame converted to timeline milliseconds at [fps]. */
    fun timeMs(fps: Float): Long {
        if (fps <= 0f || currentFrame.isNaN()) return 0L
        return ((currentFrame / fps) * 1000f).roundToInt().toLong()
    }
}
