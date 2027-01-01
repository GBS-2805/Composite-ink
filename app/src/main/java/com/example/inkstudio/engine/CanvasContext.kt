package com.example.inkstudio.engine

import kotlin.math.cos
import kotlin.math.sin

/*
 * Adapted from lottie-web, player/js/elements/canvasElements/CVContextData.js
 * (reset, restore, save, transform, opacity and the fill / stroke / line width
 * setters) and the bound helpers in player/js/renderers/CanvasRenderer.js.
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
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING
 * FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS
 * IN THE SOFTWARE.
 */

/**
 * Absolute 2D affine transform: x' = a*x + c*y + e, y' = b*x + d*y + f.
 * Matches the 3x2 native canvas matrix layout.
 */
data class Affine2D(
    val a: Float = 1f,
    val b: Float = 0f,
    val c: Float = 0f,
    val d: Float = 1f,
    val e: Float = 0f,
    val f: Float = 0f
) {
    /** Transform that applies [other] first and then this one. */
    fun concat(other: Affine2D): Affine2D = Affine2D(
        a = a * other.a + c * other.b,
        b = b * other.a + d * other.b,
        c = a * other.c + c * other.d,
        d = b * other.c + d * other.d,
        e = a * other.e + c * other.f + e,
        f = b * other.e + d * other.f + f
    )

    fun mapX(x: Float, y: Float): Float = a * x + c * y + e
    fun mapY(x: Float, y: Float): Float = b * x + d * y + f

    companion object {
        val IDENTITY = Affine2D()

        fun translate(tx: Float, ty: Float): Affine2D = Affine2D(1f, 0f, 0f, 1f, tx, ty)

        fun scale(sx: Float, sy: Float = sx): Affine2D = Affine2D(sx, 0f, 0f, sy, 0f, 0f)

        fun scaleAround(sx: Float, sy: Float, pivotX: Float, pivotY: Float): Affine2D =
            translate(pivotX, pivotY).concat(scale(sx, sy)).concat(translate(-pivotX, -pivotY))

        fun rotate(degrees: Float, pivotX: Float = 0f, pivotY: Float = 0f): Affine2D {
            val r = Math.toRadians(degrees.toDouble())
            val cs = cos(r).toFloat()
            val sn = sin(r).toFloat()
            val rot = Affine2D(cs, sn, -sn, cs, 0f, 0f)
            return if (pivotX == 0f && pivotY == 0f) rot else {
                translate(pivotX, pivotY).concat(rot).concat(translate(-pivotX, -pivotY))
            }
        }

        /** Camera transform of the canvas world layer: translate, scale, then rotate around [pivotX], [pivotY]. */
        fun camera(
            originX: Float,
            originY: Float,
            scale: Float,
            rotationDegrees: Float,
            pivotX: Float,
            pivotY: Float
        ): Affine2D {
            val base = translate(originX, originY).concat(Affine2D.scale(scale, scale))
            return if (kotlin.math.abs(rotationDegrees) > 0.01f) {
                base.concat(rotate(rotationDegrees, pivotX, pivotY))
            } else base
        }
    }
}

/** The native drawing calls the wrapper emits, already reduced to state changes. */
interface CanvasNative {
    fun save()
    fun restore()

    /** Replaces the current transform with [transform] (absolute). */
    fun setTransform(transform: Affine2D)
    fun setGlobalAlpha(alpha: Float)
    fun setFillStyle(color: Int)
    fun setStrokeStyle(color: Int, width: Float)
}

/**
 * Canvas context wrapper that keeps its own stack of transform, opacity and
 * style values and calls the native context only when a value really changes.
 *
 * - A native save/restore pair is pushed only for a real stack boundary
 *   ([saveNative]); a plain [save] / [restore] is handled by the wrapper's own
 *   stack and needs no native save. When a native restore runs, the wrapper
 *   knows the native state again from the saved frame, so it makes no extra calls.
 * - Transforms are set absolutely ([setTransform]).
 * - Global alpha, fill style and stroke style (colour and line width) are
 *   emitted only when they differ from the cached native value.
 * - [resetForFrame] starts a new frame with no native calls at all; the native
 *   shadow values become unknown, so the first use of each value is emitted.
 */
class CanvasContext(val native: CanvasNative) {
    private data class State(
        val transform: Affine2D = Affine2D.IDENTITY,
        val opacity: Float = 1f,
        val fillColor: Int? = null,
        val strokeColor: Int? = null,
        val lineWidth: Float = 1f
    )

    private class Frame(val state: State, val nativeSave: Boolean)

    private var current = State()
    private val stack = ArrayList<Frame>()

    // What the native context currently holds; null means unknown.
    private var nativeTransform: Affine2D? = null
    private var nativeOpacity: Float? = null
    private var nativeFillColor: Int? = null
    private var nativeStrokeColor: Int? = null
    private var nativeLineWidth: Float? = null

    val transform: Affine2D get() = current.transform
    val opacity: Float get() = current.opacity
    val fillColor: Int? get() = current.fillColor
    val strokeColor: Int? get() = current.strokeColor
    val lineWidth: Float get() = current.lineWidth
    val depth: Int get() = stack.size

    /**
     * Starts a new frame with [base] as the transform the native context
     * already has. Makes no native calls: every cached native value is
     * forgotten so the next setter emits it.
     */
    fun resetForFrame(base: Affine2D = Affine2D.IDENTITY) {
        stack.clear()
        current = State(transform = base)
        nativeTransform = null
        nativeOpacity = null
        nativeFillColor = null
        nativeStrokeColor = null
        nativeLineWidth = null
    }

    /** Wrapper-only save: pushes the current values, no native call. */
    fun save() {
        stack.add(Frame(current, nativeSave = false))
    }

    /**
     * Real stack boundary: pushes a native save and the current values. On
     * [restore] the native context is restored too and the wrapper resyncs
     * its cached native values from the saved frame.
     */
    fun saveNative() {
        native.save()
        stack.add(Frame(current, nativeSave = true))
    }

    /** Pops the last [save] or [saveNative] frame. Unmatched calls do nothing. */
    fun restore() {
        val frame = stack.removeLastOrNull() ?: return
        current = frame.state
        if (frame.nativeSave) {
            native.restore()
            nativeTransform = frame.state.transform
            nativeOpacity = frame.state.opacity
            nativeFillColor = frame.state.fillColor
            nativeStrokeColor = frame.state.strokeColor
            nativeLineWidth = frame.state.lineWidth
        } else {
            emitChanges()
        }
    }

    /** Sets the absolute transform; emits only when the native matrix differs. */
    fun setTransform(transform: Affine2D) {
        if (current.transform == transform) return
        current = current.copy(transform = transform)
        if (nativeTransform != transform) {
            native.setTransform(transform)
            nativeTransform = transform
        }
    }

    /** Appends a local transform on top of the current one. */
    fun concat(local: Affine2D) {
        setTransform(current.transform.concat(local))
    }

    /** Sets global alpha (clamped to 0..1); emits only when it differs. */
    fun setOpacity(alpha: Float) {
        val clamped = alpha.coerceIn(0f, 1f)
        if (current.opacity == clamped) return
        current = current.copy(opacity = clamped)
        if (nativeOpacity != clamped) {
            native.setGlobalAlpha(clamped)
            nativeOpacity = clamped
        }
    }

    /** Sets the fill colour (ARGB); emits only when it differs. */
    fun setFillStyle(color: Int) {
        if (current.fillColor == color) return
        current = current.copy(fillColor = color)
        if (nativeFillColor != color) {
            native.setFillStyle(color)
            nativeFillColor = color
        }
    }

    /** Sets stroke colour and line width; emits only when either differs. */
    fun setStrokeStyle(color: Int, width: Float) {
        val changed = current.strokeColor != color || current.lineWidth != width
        if (!changed) return
        current = current.copy(strokeColor = color, lineWidth = width)
        if (nativeStrokeColor != color || nativeLineWidth != width) {
            native.setStrokeStyle(color, width)
            nativeStrokeColor = color
            nativeLineWidth = width
        }
    }

    /** Emits every value that differs from the cached native value. */
    fun emitChanges() {
        if (nativeTransform != current.transform) {
            native.setTransform(current.transform)
            nativeTransform = current.transform
        }
        if (nativeOpacity != current.opacity) {
            native.setGlobalAlpha(current.opacity)
            nativeOpacity = current.opacity
        }
        val fill = current.fillColor
        if (fill != null && nativeFillColor != fill) {
            native.setFillStyle(fill)
            nativeFillColor = fill
        }
        val stroke = current.strokeColor
        if (stroke != null && (nativeStrokeColor != stroke || nativeLineWidth != current.lineWidth)) {
            native.setStrokeStyle(stroke, current.lineWidth)
            nativeStrokeColor = stroke
            nativeLineWidth = current.lineWidth
        }
    }
}
