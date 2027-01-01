package com.example.inkstudio.ui.canvas

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import com.example.inkstudio.engine.Affine2D
import com.example.inkstudio.engine.CanvasNative

/**
 * Android backend for [com.example.inkstudio.engine.CanvasContext]: applies the
 * wrapper's state changes to a real [Canvas] and its paint objects.
 *
 * The backend keeps its own copy of the canvas matrix so that an absolute
 * transform is applied as a delta and native save/restore frames stay paired.
 * Bind it to the native canvas of the current frame with [bind].
 */
class AndroidCanvasNative : CanvasNative {
    private var canvas: Canvas? = null
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    /** The paints that hold the cached fill and stroke style. */
    val fill: Paint get() = fillPaint
    val stroke: Paint get() = strokePaint

    private val current = Matrix()
    private val saved = ArrayDeque<Matrix>()
    private val delta = Matrix()
    private val inverse = Matrix()
    private val target = Matrix()
    private val values = FloatArray(9)

    /**
     * Points the backend at the native canvas of the current frame. [base] is
     * the transform the canvas already has; the backend tracks the native
     * matrix itself instead of reading it back from the canvas.
     */
    fun bind(targetCanvas: Canvas, base: Affine2D) {
        canvas = targetCanvas
        saved.clear()
        writeMatrix(current, base)
    }

    private fun writeMatrix(target: Matrix, transform: Affine2D) {
        // Android matrix layout: [scaleX, skewX, transX, skewY, scaleY, transY, persp0, persp1, persp2].
        values[0] = transform.a
        values[1] = transform.c
        values[2] = transform.e
        values[3] = transform.b
        values[4] = transform.d
        values[5] = transform.f
        values[6] = 0f
        values[7] = 0f
        values[8] = 1f
        target.setValues(values)
    }

    override fun save() {
        val c = canvas ?: return
        c.save()
        saved.addLast(Matrix(current))
    }

    override fun restore() {
        val c = canvas ?: return
        c.restore()
        saved.removeLastOrNull()?.let { current.set(it) }
    }

    override fun setTransform(transform: Affine2D) {
        val c = canvas ?: return
        writeMatrix(target, transform)
        // Absolute transform: delta = inverse(what the canvas has) * target,
        // then canvas.concat(delta) makes the native matrix equal to target.
        if (current.invert(inverse)) {
            delta.set(inverse)
            delta.preConcat(target)
            c.concat(delta)
        }
        current.set(target)
    }

    override fun setGlobalAlpha(alpha: Float) {
        fillPaint.alpha = (alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
        strokePaint.alpha = fillPaint.alpha
    }

    override fun setFillStyle(color: Int) {
        fillPaint.color = color
    }

    override fun setStrokeStyle(color: Int, width: Float) {
        strokePaint.color = color
        strokePaint.strokeWidth = width
    }
}
