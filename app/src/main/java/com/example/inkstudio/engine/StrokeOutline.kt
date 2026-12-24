package com.example.inkstudio.engine

import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import java.util.Locale

/**
 * Phase D: Outline stroke. Turns a node's stroke (width, join, cap, dash pattern) into
 * filled path contours in node-local coordinates. Closed paths give an outer and an
 * inner contour (even-odd fill = a ring); open paths and each dash give one closed
 * polygon around the line. Pure math: no Compose or Android calls.
 */
object StrokeOutline {

    data class Result(val contours: List<List<PathAnchor>>, val message: String? = null) {
        val ok: Boolean get() = contours.isNotEmpty()
        /** True when the contours form a ring (closed source path) and need even-odd fill. */
        val evenOdd: Boolean get() = contours.size > 1
    }

    private data class Pt(val x: Float, val y: Float)

    private const val MITER_LIMIT = 4f
    private const val ARC_STEP = PI / 10.0

    fun outline(
        node: SceneNode,
        join: String = node.strokeJoin,
        cap: String = node.strokeCap,
        dashOn: Float = node.dashOn,
        dashOff: Float = node.dashOff
    ): Result {
        when (node.type) {
            NodeType.TEXT, NodeType.CARD, NodeType.IMAGE, NodeType.COMPONENT ->
                return Result(emptyList(), "Only shapes, lines and paths can be outlined")
            else -> Unit
        }
        val coloured = !node.strokeHex.isBlank() && !node.strokeHex.equals("transparent", true) &&
            !node.strokeHex.equals("#00000000", true)
        val lineFallback = node.type == NodeType.LINE
        val width = when {
            node.strokeWidth > 0f -> node.strokeWidth
            lineFallback && (coloured || node.fill.solidHex.isNotBlank()) -> 3f
            else -> 0f
        }
        if (width <= 0f || (!coloured && !(lineFallback && node.fill.solidHex.isNotBlank()))) {
            return Result(emptyList(), "No stroke to outline (stroke width is 0)")
        }
        if (width < 0.5f) {
            return Result(emptyList(), "Stroke is a hairline (under 0.5 px); nothing to outline")
        }
        if (node.width <= 0.01f && node.height <= 0.01f) {
            return Result(emptyList(), "Shape is empty; nothing to outline")
        }
        val hw = width / 2f
        val j = join.lowercase().let { if (it == "miter" || it == "bevel") it else "round" }
        val c = cap.lowercase().let { if (it == "butt" || it == "square") it else "round" }

        val subs = sourceSubpaths(node)
        if (subs.isEmpty()) return Result(emptyList(), "Shape is empty; nothing to outline")

        val dashed = dashOn > 0.1f
        val pieces: List<Pair<List<Pt>, Boolean>> = if (dashed) {
            subs.flatMap { sub -> splitDashes(sub, dashOn, max(0.1f, dashOff)).map { d -> d.pts to false } }
        } else {
            subs.map { it.pts to it.closed }
        }

        val contours = ArrayList<List<Pt>>()
        for ((pts, closed) in pieces) {
            if (pts.size < 2) continue
            if (closed) {
                val outer = offsetClosed(pts, hw, j)
                val inner = offsetClosed(pts, -hw, j)
                if (outer.size < 3) continue
                val ao = area(outer)
                val ai = area(inner)
                if (inner.size >= 3 && abs(ai) > 1f && abs(ai) < abs(ao)) {
                    // Inner ring is reversed so it is a hole under even-odd and non-zero fill.
                    contours.add(outer)
                    contours.add(inner.reversed())
                } else {
                    contours.add(outer)
                }
            } else {
                val poly = outlineOpen(pts, hw, j, c)
                if (poly.size >= 3) contours.add(poly)
            }
        }
        if (contours.isEmpty()) return Result(emptyList(), "Stroke is too thin to outline")
        val anchors = contours.mapIndexed { ci, pts -> toAnchors(pts, ci) }
        return Result(anchors, null)
    }

    // ---- Phase E: offset path (one side, signed delta) -------------------------------

    data class OffsetResult(
        val contours: List<List<PathAnchor>>,
        val appliedDelta: Float,
        val message: String? = null
    ) {
        val ok: Boolean get() = contours.isNotEmpty()
        /** True when the contours form a ring (a hole plus an outer contour). */
        val evenOdd: Boolean get() = contours.size > 1
    }

    /**
     * Offset path: the one-side offset math above with a signed [delta] in document
     * units. Positive grows a closed shape outward, negative shrinks it. Open paths
     * (including LINE) give a band centred on the path, width = |delta|.
     * A shrink that would fold a tiny shape over itself is clamped and explained in
     * [OffsetResult.message]. "sharp" (or "miter") keeps square corners; "round" arcs them.
     */
    fun offsetPath(node: SceneNode, delta: Float, join: String = "round"): OffsetResult {
        val j = join.lowercase().let { if (it == "miter" || it == "sharp") "miter" else "round" }
        when (node.type) {
            NodeType.TEXT -> return OffsetResult(emptyList(), 0f, "Outline text first")
            NodeType.CARD, NodeType.IMAGE, NodeType.COMPONENT ->
                return OffsetResult(emptyList(), 0f, "Only shapes, lines and paths can be offset")
            else -> Unit
        }
        val subs = sourceSubpaths(node)
        if (subs.isEmpty() || (node.width <= 0.01f && node.height <= 0.01f)) {
            return OffsetResult(emptyList(), 0f, "Shape is empty")
        }
        val allClosed = subs.all { it.closed }
        var d = delta
        var message: String? = null
        if (allClosed && d < 0f) {
            // Clamp a shrink at the tiny-shape limit: a closed shape can not shrink past its centre.
            val limit = (min(node.width, node.height) / 2f - 0.5f).coerceAtLeast(0f)
            if (-d >= limit) {
                if (limit < 0.5f) return OffsetResult(emptyList(), 0f, "Shape is too small to shrink")
                d = -limit
                message = "Shrink clamped to ${if (limit == limit.toInt().toFloat()) limit.toInt().toString() else String.format(Locale.US, "%.1f", limit)} px: shape is tiny"
            }
        }
        if (abs(d) < 0.05f) return OffsetResult(emptyList(), 0f, "Offset is 0")

        val contours = ArrayList<List<Pt>>()
        for (sub in subs) {
            if (sub.closed) {
                // Positive delta grows outward whatever way round the points wind.
                val sign = if (area(sub.pts) >= 0f) 1f else -1f
                val ring = offsetClosed(sub.pts, d * sign, j)
                if (ring.size >= 3) contours.add(ring)
            } else {
                // An open path makes a band centred on the path, width = |delta|.
                val band = outlineOpen(sub.pts, abs(d) / 2f, j, "butt")
                if (band.size >= 3) contours.add(band)
            }
        }
        if (contours.isEmpty()) return OffsetResult(emptyList(), d, message ?: "Offset is too large for this shape")
        val anchors = contours.mapIndexed { ci, pts -> toAnchors(pts, ci) }
        return OffsetResult(anchors, d, message)
    }

    // ---- geometry source -------------------------------------------------------------

    private data class Sub(val pts: List<Pt>, val closed: Boolean)

    private fun sourceSubpaths(node: SceneNode): List<Sub> {
        val w = max(1f, node.width)
        val h = max(1f, node.height)
        if (node.type == NodeType.LINE) {
            // The renderer draws a LINE across the middle of its box; ignore any stored anchors.
            return listOf(Sub(listOf(Pt(0f, h / 2f), Pt(w, h / 2f)), false))
        }
        if (node.type == NodeType.RECT) {
            val anchors = CornerMath.roundRectAnchors(w, h, CornerMath.radiiOf(node), node.cornerMode)
            return listOf(Sub(flatten(anchors, true), true))
        }
        val (anchors, closed) = VectorMath.nodeToAnchors(node.copy(width = w, height = h))
        if (anchors.size < 2) return emptyList()
        val pts = flatten(anchors, closed)
        return if (pts.size >= 2) listOf(Sub(pts, closed)) else emptyList()
    }

    /** Flattens cubic segments into a polyline. Closed paths do not repeat the first point. */
    private fun flatten(anchors: List<PathAnchor>, closed: Boolean): List<Pt> {
        if (anchors.isEmpty()) return emptyList()
        val out = ArrayList<Pt>()
        val n = anchors.size
        val segs = if (closed) n else n - 1
        val first = anchors[0]
        out.add(Pt(first.x, first.y))
        for (i in 0 until segs) {
            val a = anchors[i]
            val b = anchors[(i + 1) % n]
            if (VectorMath.isStraightSegment(a, b)) {
                addPoint(out, Pt(b.x, b.y))
            } else {
                val p0 = Pt(a.x, a.y)
                val p1 = Pt(a.outX, a.outY)
                val p2 = Pt(b.inX, b.inY)
                val p3 = Pt(b.x, b.y)
                val approxLen = dist(p0, p1) + dist(p1, p2) + dist(p2, p3)
                val steps = ceil(approxLen / 6f).toInt().coerceIn(6, 32)
                for (k in 1..steps) {
                    val t = k.toFloat() / steps
                    val mt = 1f - t
                    val x = mt * mt * mt * p0.x + 3f * mt * mt * t * p1.x + 3f * mt * t * t * p2.x + t * t * t * p3.x
                    val y = mt * mt * mt * p0.y + 3f * mt * mt * t * p1.y + 3f * mt * t * t * p2.y + t * t * t * p3.y
                    addPoint(out, Pt(x, y))
                }
            }
        }
        if (closed && out.size > 1 && dist(out.first(), out.last()) < 0.05f) out.removeAt(out.size - 1)
        return out
    }

    private fun addPoint(list: ArrayList<Pt>, p: Pt) {
        if (list.isEmpty() || dist(list.last(), p) > 0.02f) list.add(p)
    }

    // ---- dashes ----------------------------------------------------------------------

    private fun splitDashes(sub: Sub, on: Float, off: Float): List<Sub> {
        val pts = sub.pts
        val ptsWithClose = if (sub.closed) pts + pts.first() else pts
        val total = polylineLength(ptsWithClose)
        if (total <= 0.01f) return emptyList()
        val out = ArrayList<Sub>()
        var cursor = 0f
        var guard = 0
        while (cursor < total - 0.01f && guard < 4000) {
            guard++
            val dashEnd = min(total, cursor + on)
            out.add(Sub(samplePolyline(ptsWithClose, cursor, dashEnd), false))
            cursor = dashEnd + off
        }
        return out
    }

    private fun polylineLength(pts: List<Pt>): Float {
        var len = 0f
        for (i in 1 until pts.size) len += dist(pts[i - 1], pts[i])
        return len
    }

    private fun samplePolyline(pts: List<Pt>, from: Float, to: Float): List<Pt> {
        val out = ArrayList<Pt>()
        if (pts.isEmpty() || to <= from) return out
        var walked = 0f
        for (i in 1 until pts.size) {
            val a = pts[i - 1]
            val b = pts[i]
            val segLen = dist(a, b)
            if (segLen < 1e-5f) continue
            val segStart = walked
            val segEnd = walked + segLen
            if (segEnd >= from && segStart <= to) {
                val t0 = ((from - segStart) / segLen).coerceIn(0f, 1f)
                val t1 = ((to - segStart) / segLen).coerceIn(0f, 1f)
                if (t1 > t0) {
                    addPoint(out, Pt(a.x + (b.x - a.x) * t0, a.y + (b.y - a.y) * t0))
                    addPoint(out, Pt(a.x + (b.x - a.x) * t1, a.y + (b.y - a.y) * t1))
                }
            }
            walked = segEnd
            if (walked >= to) break
        }
        return out
    }

    // ---- offsetting ------------------------------------------------------------------

    private fun dist(a: Pt, b: Pt): Float = hypot(b.x - a.x, b.y - a.y)

    private fun clean(pts: List<Pt>): List<Pt> {
        val out = ArrayList<Pt>(pts.size)
        for (p in pts) addPoint(out, p)
        return out
    }

    private fun dirOf(a: Pt, b: Pt): Pt {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val l = hypot(dx, dy).coerceAtLeast(1e-6f)
        return Pt(dx / l, dy / l)
    }

    /** Left offset vector of a direction (y-down canvas): rotate the direction by -90 degrees. */
    private fun offsetVec(d: Pt, hw: Float): Pt = Pt(d.y * hw, -d.x * hw)

    private fun joinPoints(vertex: Pt, d1: Pt, d2: Pt, hw: Float, join: String, out: ArrayList<Pt>) {
        val n1 = offsetVec(d1, hw)
        val n2 = offsetVec(d2, hw)
        val p1 = Pt(vertex.x + n1.x, vertex.y + n1.y)
        val p2 = Pt(vertex.x + n2.x, vertex.y + n2.y)
        val cross = d1.x * d2.y - d1.y * d2.x
        val dot = d1.x * d2.x + d1.y * d2.y
        if (abs(cross) < 1e-4f && dot > 0f) {
            addPoint(out, p1)
            return
        }
        when (join) {
            "bevel" -> {
                addPoint(out, p1)
                addPoint(out, p2)
            }
            "miter" -> {
                val denom = d1.x * d2.y - d1.y * d2.x
                if (abs(denom) < 1e-5f) {
                    addPoint(out, p1)
                    addPoint(out, p2)
                } else {
                    val t = ((p2.x - p1.x) * d2.y - (p2.y - p1.y) * d2.x) / denom
                    val mx = p1.x + d1.x * t
                    val my = p1.y + d1.y * t
                    val ratio = hypot(mx - vertex.x, my - vertex.y) / abs(hw).coerceAtLeast(1e-5f)
                    if (ratio > MITER_LIMIT) {
                        // Past the miter limit the join falls back to a bevel.
                        addPoint(out, p1)
                        addPoint(out, p2)
                    } else {
                        // A miter join turns at the intersection point alone.
                        addPoint(out, Pt(mx, my))
                    }
                }
            }
            else -> {
                // Round join: arc around the vertex from n1 to n2 on radius hw.
                val a1 = atan2(n1.y, n1.x)
                val sweep = atan2(cross, dot)
                val steps = max(2, ceil(abs(sweep) / ARC_STEP).toInt())
                addPoint(out, p1)
                for (k in 1 until steps) {
                    val a = a1 + sweep * (k.toFloat() / steps)
                    addPoint(out, Pt(vertex.x + (cos(a) * hw).toFloat(), vertex.y + (sin(a) * hw).toFloat()))
                }
                addPoint(out, p2)
            }
        }
    }

    /** Open path side offset (left of travel). */
    private fun offsetOpen(pts: List<Pt>, hw: Float, join: String): List<Pt> {
        val p = clean(pts)
        val out = ArrayList<Pt>()
        if (p.size < 2) return out
        val dirs = (0 until p.size - 1).map { dirOf(p[it], p[it + 1]) }
        val firstOff = offsetVec(dirs[0], hw)
        addPoint(out, Pt(p[0].x + firstOff.x, p[0].y + firstOff.y))
        for (i in 1 until p.size - 1) {
            joinPoints(p[i], dirs[i - 1], dirs[i], hw, join, out)
        }
        val lastOff = offsetVec(dirs.last(), hw)
        addPoint(out, Pt(p.last().x + lastOff.x, p.last().y + lastOff.y))
        return out
    }

    /** Closed path offset ring at distance [hw] (positive or negative). */
    private fun offsetClosed(raw: List<Pt>, hw: Float, join: String): List<Pt> {
        val p = clean(raw)
        val n = p.size
        val out = ArrayList<Pt>()
        if (n < 3) return out
        for (i in 0 until n) {
            val prev = p[(i - 1 + n) % n]
            val curr = p[i]
            val next = p[(i + 1) % n]
            val d1 = dirOf(prev, curr)
            val d2 = dirOf(curr, next)
            joinPoints(curr, d1, d2, hw, join, out)
        }
        return out
    }

    /** Outline of an open polyline: left side, end cap, right side back, start cap. */
    private fun outlineOpen(raw: List<Pt>, hw: Float, join: String, cap: String): List<Pt> {
        val pts = clean(raw)
        if (pts.size < 2) return emptyList()
        val left = offsetOpen(pts, hw, join)
        val rightRev = offsetOpen(pts.reversed(), hw, join)
        val out = ArrayList<Pt>()
        left.forEach { addPoint(out, it) }
        // End cap at the last point.
        val endP = pts.last()
        val dEnd = dirOf(pts[pts.size - 2], endP)
        val nEnd = offsetVec(dEnd, hw)
        when (cap) {
            "square" -> {
                addPoint(out, Pt(endP.x + nEnd.x + dEnd.x * hw, endP.y + nEnd.y + dEnd.y * hw))
                addPoint(out, Pt(endP.x - nEnd.x + dEnd.x * hw, endP.y - nEnd.y + dEnd.y * hw))
            }
            "round" -> {
                val a1 = atan2(nEnd.y, nEnd.x)
                val steps = 8
                for (k in 1 until steps) {
                    val a = a1 + PI * k / steps
                    addPoint(out, Pt(endP.x + (cos(a) * hw).toFloat(), endP.y + (sin(a) * hw).toFloat()))
                }
            }
            else -> Unit
        }
        // Right side back (already ends at the right side of the first point).
        rightRev.forEach { addPoint(out, it) }
        // Start cap at the first point.
        val startP = pts.first()
        val dStart = dirOf(pts[0], pts[1])
        val nStart = offsetVec(dStart, hw)
        when (cap) {
            "square" -> {
                addPoint(out, Pt(startP.x - nStart.x - dStart.x * hw, startP.y - nStart.y - dStart.y * hw))
                addPoint(out, Pt(startP.x + nStart.x - dStart.x * hw, startP.y + nStart.y - dStart.y * hw))
            }
            "round" -> {
                val a1 = atan2(nStart.y, nStart.x)
                val steps = 8
                for (k in 1 until steps) {
                    val a = a1 + PI + PI * k / steps
                    addPoint(out, Pt(startP.x + (cos(a) * hw).toFloat(), startP.y + (sin(a) * hw).toFloat()))
                }
            }
            else -> Unit
        }
        return out
    }

    private fun area(pts: List<Pt>): Float {
        var a = 0f
        val n = pts.size
        for (i in 0 until n) {
            val p = pts[i]
            val q = pts[(i + 1) % n]
            a += p.x * q.y - q.x * p.y
        }
        return a / 2f
    }

    private fun toAnchors(pts: List<Pt>, contourIndex: Int): List<PathAnchor> =
        clean(pts).mapIndexed { i, p ->
            PathAnchor(
                id = "ol_${contourIndex}_$i",
                x = p.x, y = p.y,
                inX = p.x, inY = p.y,
                outX = p.x, outY = p.y,
                mode = AnchorMode.CORNER
            )
        }
}
