package com.example.inkstudio.data

import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Phase G4: one shape that text wraps around. Coordinates are world units (the shape's box).
 * [mode] is "box" (the bounding box) or "shape" (the real outline: ellipse, star, polygon;
 * other shapes use their box). [offset] is the wrap offset in px: the free space kept between
 * the shape and the text. For "shape" the offset is also the tolerance that lets text hug curves.
 */
data class WrapObstacle(
    val id: String,
    val mode: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val offset: Float = 0f,
    /** Outline family: "rect", "ellipse", "star" or "polygon". */
    val kind: String = "rect",
    val pointsCount: Int = 5,
    val innerRadius: Float = 0.44f,
    val sides: Int = 6
) {
    /** Everything that changes the blocked area. */
    val signature: String
        get() = "$id|$mode|$x|$y|$width|$height|$offset|$kind|$pointsCount|$innerRadius|$sides"

    /** World-space vertices of the outline for "star" and "polygon"; empty for other kinds. */
    fun vertices(): List<Pair<Float, Float>> {
        val cx = x + width / 2f
        val cy = y + height / 2f
        val radius = min(width, height) / 2f
        if (radius <= 0f) return emptyList()
        return when (kind) {
            "star" -> {
                val n = pointsCount.coerceIn(3, 24)
                val inner = radius * innerRadius.coerceIn(0.1f, 0.95f)
                (0 until n * 2).map { i ->
                    val r = if (i % 2 == 0) radius else inner
                    val a = -PI / 2.0 + i * PI / n
                    (cx + r * cos(a)).toFloat() to (cy + r * sin(a)).toFloat()
                }
            }
            "polygon" -> {
                val n = sides.coerceIn(3, 24)
                (0 until n).map { i ->
                    val a = -PI / 2.0 + i * 2.0 * PI / n
                    (cx + radius * cos(a)).toFloat() to (cy + radius * sin(a)).toFloat()
                }
            }
            else -> emptyList()
        }
    }

    /**
     * Horizontal span (world x) blocked by this obstacle in the vertical band [top, bottom],
     * or null when the band misses it. The offset widens the blocked span on both sides.
     */
    fun blockedX(top: Float, bottom: Float): ClosedFloatingPointRange<Float>? {
        val off = offset.coerceAtLeast(0f)
        if (mode == "shape" && kind == "ellipse") {
            val cx = x + width / 2f
            val cy = y + height / 2f
            val rx = width / 2f + off
            val ry = height / 2f + off
            if (rx <= 0f || ry <= 0f) return null
            if (bottom < cy - ry || top > cy + ry) return null
            // Widest point of the band: the y nearest to the centre.
            val yNear = when {
                cy < top -> top
                cy > bottom -> bottom
                else -> cy
            }
            val t = ((yNear - cy) / ry).coerceIn(-1f, 1f)
            val half = rx * sqrt((1f - t * t).coerceAtLeast(0f))
            return (cx - half)..(cx + half)
        }
        val verts = if (mode == "shape") vertices() else emptyList()
        if (verts.isNotEmpty()) {
            var lo = Float.POSITIVE_INFINITY
            var hi = Float.NEGATIVE_INFINITY
            val n = verts.size
            for (i in 0 until n) {
                val a = verts[i]
                val b = verts[(i + 1) % n]
                if (a.second == b.second) {
                    if (a.second in top..bottom) {
                        lo = min(lo, min(a.first, b.first))
                        hi = max(hi, max(a.first, b.first))
                    }
                    continue
                }
                val t0 = (top - a.second) / (b.second - a.second)
                val t1 = (bottom - a.second) / (b.second - a.second)
                val tLo = max(0f, min(t0, t1))
                val tHi = min(1f, max(t0, t1))
                if (tLo <= tHi) {
                    val x0 = a.first + (b.first - a.first) * tLo
                    val x1 = a.first + (b.first - a.first) * tHi
                    lo = min(lo, min(x0, x1))
                    hi = max(hi, max(x0, x1))
                }
            }
            if (lo > hi) return null
            return (lo - off)..(hi + off)
        }
        // Box wrap, and the fallback for shapes without an outline family.
        if (bottom < y - off || top > y + height + off) return null
        return (x - off)..(x + width + off)
    }
}

object TextWrap {
    /** Wrap obstacle for a shape node, or null when the node does not wrap text. */
    fun obstacleOf(node: SceneNode): WrapObstacle? {
        val mode = node.wrapMode
        if (mode != "box" && mode != "shape") return null
        if (node.type == NodeType.TEXT || node.type == NodeType.IMAGE) return null
        if (node.width <= 0f || node.height <= 0f) return null
        val kind = when (node.type) {
            NodeType.ELLIPSE -> "ellipse"
            NodeType.STAR -> "star"
            NodeType.POLYGON -> "polygon"
            else -> "rect"
        }
        return WrapObstacle(
            id = node.id,
            mode = mode,
            x = node.x,
            y = node.y,
            width = node.width,
            height = node.height,
            offset = node.wrapOffset.coerceAtLeast(0f),
            kind = kind,
            pointsCount = node.pointsCount,
            innerRadius = node.innerRadius,
            sides = node.sides
        )
    }

    /** Obstacles drawn above the node at [frameIndex] on the same page (later in the layer list). */
    fun obstaclesBehind(nodes: List<SceneNode>, frameIndex: Int): List<WrapObstacle> {
        if (frameIndex < 0 || frameIndex >= nodes.size) return emptyList()
        val frame = nodes[frameIndex]
        val page = frame.artboardId
        val out = ArrayList<WrapObstacle>()
        for (i in frameIndex + 1 until nodes.size) {
            val n = nodes[i]
            if (n.artboardId.isNotBlank() && page.isNotBlank() && n.artboardId != page) continue
            obstacleOf(n)?.let { out += it }
        }
        return out
    }

    /**
     * Free horizontal interval of [left, right] on the band [top, bottom] after the obstacles
     * take their share. Returns null when no usable gap is left (the band is fully blocked).
     * Text goes to the widest free gap: beside a shape over the left part of a frame the gap
     * is on the right, and the other way round.
     */
    fun freeInterval(
        left: Float,
        right: Float,
        obstacles: List<WrapObstacle>,
        top: Float,
        bottom: Float
    ): Pair<Float, Float>? {
        if (obstacles.isEmpty()) return left to right
        val blocked = ArrayList<ClosedFloatingPointRange<Float>>()
        for (o in obstacles) o.blockedX(top, bottom)?.let { blocked += it }
        if (blocked.isEmpty()) return left to right
        blocked.sortBy { it.start }
        var bestLo = 0f
        var bestHi = 0f
        var bestW = -1f
        var cur = left
        for (b in blocked) {
            if (b.endInclusive <= cur) continue
            if (b.start >= right) break
            val gapHi = min(b.start, right)
            if (gapHi - cur > bestW) {
                bestW = gapHi - cur
                bestLo = cur
                bestHi = gapHi
            }
            cur = max(cur, b.endInclusive)
            if (cur >= right) break
        }
        if (cur < right && right - cur > bestW) {
            bestW = right - cur
            bestLo = cur
            bestHi = right
        }
        return if (bestW > 0f) bestLo to bestHi else null
    }
}
