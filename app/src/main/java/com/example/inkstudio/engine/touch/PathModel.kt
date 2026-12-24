package com.example.inkstudio.engine.touch

import kotlin.math.max
import kotlin.math.min

/**
 * Phase 0 geometry kernel: one path model for every shape.
 *
 * A [PathShape] is an ordered list of [PathPoint] anchors. Each anchor carries
 * its incoming and outgoing cubic handles (equal to the anchor for a straight
 * corner). Rectangles, ellipses, lines and polygons are all built as paths by
 * [PathKernel], so downstream code (hit testing, spacing, snapping) only has
 * to understand one representation.
 */
data class PathPoint(
    val x: Float,
    val y: Float,
    val inX: Float = x,
    val inY: Float = y,
    val outX: Float = x,
    val outY: Float = y
)

data class PathShape(
    val points: List<PathPoint>,
    val closed: Boolean,
    val fill: String? = null,
    val stroke: String? = null,
    val strokeWidth: Float = 1f
)

/** Axis-aligned bounds in the same coordinate space as the points they wrap. */
data class TouchBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f

    fun contains(x: Float, y: Float, pad: Float = 0f): Boolean =
        x >= left - pad && x <= right + pad && y >= top - pad && y <= bottom + pad

    fun intersects(other: TouchBounds): Boolean =
        left <= other.right && right >= other.left && top <= other.bottom && bottom >= other.top

    companion object {
        fun of(x: Float, y: Float, width: Float, height: Float): TouchBounds =
            TouchBounds(x, y, x + width, y + height)

        fun fromPoints(x1: Float, y1: Float, x2: Float, y2: Float): TouchBounds =
            TouchBounds(min(x1, x2), min(y1, y2), max(x1, x2), max(y1, y2))

        fun union(a: TouchBounds, b: TouchBounds): TouchBounds = TouchBounds(
            min(a.left, b.left),
            min(a.top, b.top),
            max(a.right, b.right),
            max(a.bottom, b.bottom)
        )
    }
}

/** Builders that turn primitives into paths. Shapes are paths, never a second model. */
object PathKernel {
    /** Cubic handle ratio for a quarter ellipse. */
    private const val KAPPA = 0.5522848f

    fun rectPath(x: Float, y: Float, width: Float, height: Float): PathShape {
        val l = x
        val t = y
        val r = x + width
        val b = y + height
        return PathShape(
            points = listOf(
                PathPoint(l, t),
                PathPoint(r, t),
                PathPoint(r, b),
                PathPoint(l, b)
            ),
            closed = true
        )
    }

    fun ellipsePath(cx: Float, cy: Float, rx: Float, ry: Float): PathShape {
        val kx = rx * KAPPA
        val ky = ry * KAPPA
        return PathShape(
            points = listOf(
                PathPoint(cx, cy - ry, inX = cx - kx, inY = cy - ry, outX = cx + kx, outY = cy - ry),
                PathPoint(cx + rx, cy, inX = cx + rx, inY = cy - ky, outX = cx + rx, outY = cy + ky),
                PathPoint(cx, cy + ry, inX = cx + kx, inY = cy + ry, outX = cx - kx, outY = cy + ry),
                PathPoint(cx - rx, cy, inX = cx - rx, inY = cy + ky, outX = cx - rx, outY = cy - ky)
            ),
            closed = true
        )
    }

    fun linePath(x1: Float, y1: Float, x2: Float, y2: Float): PathShape = PathShape(
        points = listOf(PathPoint(x1, y1), PathPoint(x2, y2)),
        closed = false,
        fill = null,
        stroke = "#000000"
    )

    fun polygonPath(
        points: List<Pair<Float, Float>>,
        closed: Boolean = true,
        fill: String? = null
    ): PathShape = PathShape(
        points = points.map { PathPoint(it.first, it.second) },
        closed = closed,
        fill = fill
    )

    /** Bounds of the anchors only; control handles do not expand the shape box. */
    fun bounds(shape: PathShape): TouchBounds {
        val pts = shape.points
        if (pts.isEmpty()) return TouchBounds(0f, 0f, 0f, 0f)
        var l = Float.MAX_VALUE
        var t = Float.MAX_VALUE
        var r = -Float.MAX_VALUE
        var b = -Float.MAX_VALUE
        for (p in pts) {
            if (p.x < l) l = p.x
            if (p.x > r) r = p.x
            if (p.y < t) t = p.y
            if (p.y > b) b = p.y
        }
        return TouchBounds(l, t, r, b)
    }

    /** Anchor coordinates in path order. */
    fun flatPoints(shape: PathShape): List<Pair<Float, Float>> = shape.points.map { it.x to it.y }
}
