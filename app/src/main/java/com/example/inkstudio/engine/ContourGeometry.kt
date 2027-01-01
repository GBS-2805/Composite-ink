package com.example.inkstudio.engine

import androidx.compose.ui.geometry.Offset
import com.example.inkstudio.model.PathAnchor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure geometry for closed contours: nonzero-fill boundary extraction, closed
 * loop simplification, miter offset and fake-bold expansion. No Android classes.
 */
object ContourGeometry {

    private data class Pt(val x: Float, val y: Float)
    private data class Seg(val ax: Float, val ay: Float, val bx: Float, val by: Float)

    private const val CELL_SIZE = 8f
    private const val EDGE_TOLERANCE = 0.02f
    private const val JOIN_TOLERANCE = 0.05f
    private const val MITER_LIMIT = 4f
    private const val ARC_STEP = PI / 10.0

    /**
     * Grows the filled area of closed [contours] by half [strokeWidth] (miter
     * join), the same shape Skia fill-and-stroke fake bold makes. The nonzero
     * filled area is found first, so overlapping and self-intersecting contours
     * expand as one shape and holes shrink while outer edges grow.
     * Returns null when nothing can expand.
     */
    fun expandNonzeroFill(contours: List<List<PathAnchor>>, strokeWidth: Float): List<List<PathAnchor>>? {
        if (strokeWidth <= 0.01f) return contours
        val polys = contours.mapNotNull { flattenCubicContour(it) }
        if (polys.isEmpty()) return null
        val loops = fillBoundaryLoops(polys)
        if (loops.isEmpty()) return null
        val hw = strokeWidth / 2f
        val out = ArrayList<List<PathAnchor>>(loops.size)
        for (loop in loops) {
            // Kept boundary loops have the filled side on their left. A positive
            // left offset moves the edge to the right, into the empty side: outer
            // edges grow and hole edges shrink the hole.
            val ring = offsetClosedRaw(loop, hw, "miter")
            if (ring.size >= 3) {
                val simplified = simplifyClosedLoopRaw(ring, 0.15f).map { Offset(it.x, it.y) }
                val fitted = VectorMath.fitLoopAnchors(simplified, 0f, 0f, "tb")
                if (fitted.size >= 3) out += fitted
            }
        }
        return out.ifEmpty { null }
    }

    /** Left offset of a closed loop by [distance]. Join: "miter", "bevel" or "round". */
    fun offsetClosed(loop: List<Offset>, distance: Float, join: String = "miter"): List<Offset> =
        offsetClosedRaw(loop.map { Pt(it.x, it.y) }, distance, join).map { Offset(it.x, it.y) }

    /** Left offset of an open polyline by [distance]. Join: "miter", "bevel" or "round". */
    fun offsetOpen(path: List<Offset>, distance: Float, join: String = "round"): List<Offset> =
        offsetOpenRaw(path.map { Pt(it.x, it.y) }, distance, join).map { Offset(it.x, it.y) }

    /** Douglas-Peucker simplification of a closed loop. Corners stay; dense points go. */
    fun simplifyClosedLoop(loop: List<Offset>, epsilon: Float): List<Offset> =
        simplifyClosedLoopRaw(loop.map { Pt(it.x, it.y) }, epsilon).map { Offset(it.x, it.y) }

    /** Boundary loops of the nonzero-filled area, filled side on the left. */
    private fun fillBoundaryLoops(polys: List<List<Pt>>): List<List<Pt>> {
        val segs = ArrayList<Seg>()
        for (poly in polys) {
            val n = poly.size
            for (i in 0 until n) {
                val a = poly[i]
                val b = poly[(i + 1) % n]
                if (hypot(b.x - a.x, b.y - a.y) > 1e-4f) segs.add(Seg(a.x, a.y, b.x, b.y))
            }
        }
        if (segs.isEmpty()) return emptyList()
        val splits = List(segs.size) { mutableListOf(0f, 1f) }
        // Only segments in the same grid cell can cross. This keeps intersections local
        // instead of testing every segment against every other segment in the paragraph.
        val grid = HashMap<Long, MutableList<Int>>()
        for (i in segs.indices) {
            val s = segs[i]
            val x0 = floor(min(s.ax, s.bx) / CELL_SIZE).toLong()
            val x1 = floor(max(s.ax, s.bx) / CELL_SIZE).toLong()
            val y0 = floor(min(s.ay, s.by) / CELL_SIZE).toLong()
            val y1 = floor(max(s.ay, s.by) / CELL_SIZE).toLong()
            var gx = x0
            while (gx <= x1) {
                var gy = y0
                while (gy <= y1) {
                    grid.getOrPut(cellKey(gx, gy)) { ArrayList() }.add(i)
                    gy++
                }
                gx++
            }
        }
        for (cell in grid.values) {
            val size = cell.size
            for (a in 0 until size) {
                val i = cell[a]
                val s = segs[i]
                val dax = s.bx - s.ax
                val day = s.by - s.ay
                for (b in a + 1 until size) {
                    val j = cell[b]
                    if (i == j) continue
                    val t = segs[j]
                    val dbx = t.bx - t.ax
                    val dby = t.by - t.ay
                    val denom = dax * dby - day * dbx
                    if (abs(denom) < 1e-8f) continue
                    val qpx = t.ax - s.ax
                    val qpy = t.ay - s.ay
                    val ta = (qpx * dby - qpy * dbx) / denom
                    val tb = (qpx * day - qpy * dax) / denom
                    if (ta in -1e-4f..1.0001f && tb in -1e-4f..1.0001f) {
                        if (ta > 1e-4f && ta < 1f - 1e-4f) splits[i].add(ta.coerceIn(0f, 1f))
                        if (tb > 1e-4f && tb < 1f - 1e-4f) splits[j].add(tb.coerceIn(0f, 1f))
                    }
                }
            }
        }
        val bounds = polys.map { poly ->
            var bx0 = Float.MAX_VALUE
            var bx1 = -Float.MAX_VALUE
            var by0 = Float.MAX_VALUE
            var by1 = -Float.MAX_VALUE
            for (p in poly) {
                if (p.x < bx0) bx0 = p.x
                if (p.x > bx1) bx1 = p.x
                if (p.y < by0) by0 = p.y
                if (p.y > by1) by1 = p.y
            }
            floatArrayOf(bx0, bx1, by0, by1)
        }
        val kept = ArrayList<Seg>()
        val keptCells = HashMap<Long, MutableList<Int>>()
        for (i in segs.indices) {
            val s = segs[i]
            val list = splits[i].sorted()
            var prev = list[0]
            for (k in 1 until list.size) {
                val cur = list[k]
                if (cur - prev <= 1e-4f) continue
                val ax = s.ax + (s.bx - s.ax) * prev
                val ay = s.ay + (s.by - s.ay) * prev
                val bx = s.ax + (s.bx - s.ax) * cur
                val by = s.ay + (s.by - s.ay) * cur
                prev = cur
                val len = hypot(bx - ax, by - ay)
                if (len < 1e-4f) continue
                val mx = (ax + bx) / 2f
                val my = (ay + by) / 2f
                val nx = -(by - ay) / len
                val ny = (bx - ax) / len
                // Keep the probe inside a short piece near an intersection.
                val eps = min(0.05f, len * 0.2f)
                val left = windingAt(mx + nx * eps, my + ny * eps, polys, bounds) != 0
                val right = windingAt(mx - nx * eps, my - ny * eps, polys, bounds) != 0
                if (left == right) continue
                val d = if (left) Seg(ax, ay, bx, by) else Seg(bx, by, ax, ay)
                if (!isDuplicateEdge(d, kept, keptCells)) {
                    val index = kept.size
                    kept.add(d)
                    val key = cellKey((d.ax + d.bx) / 2f, (d.ay + d.by) / 2f, JOIN_TOLERANCE)
                    keptCells.getOrPut(key) { ArrayList() }.add(index)
                }
            }
        }
        return assembleLoops(kept)
    }

    private fun cellKey(gx: Long, gy: Long): Long = (gx shl 32) xor (gy and 0xffffffffL)

    private fun cellKey(x: Float, y: Float, cell: Float): Long =
        cellKey(floor(x / cell).toLong(), floor(y / cell).toLong())

    /** Hash-bucket duplicate check: only segments with a nearby midpoint can match. */
    private fun isDuplicateEdge(d: Seg, kept: List<Seg>, cells: HashMap<Long, MutableList<Int>>): Boolean {
        val mx = (d.ax + d.bx) / 2f
        val my = (d.ay + d.by) / 2f
        val gx = floor(mx / JOIN_TOLERANCE).toLong()
        val gy = floor(my / JOIN_TOLERANCE).toLong()
        for (dx in -1L..1L) {
            for (dy in -1L..1L) {
                val bucket = cells[cellKey(gx + dx, gy + dy)] ?: continue
                for (idx in bucket) {
                    val k = kept[idx]
                    if ((hypot(k.ax - d.ax, k.ay - d.ay) < EDGE_TOLERANCE && hypot(k.bx - d.bx, k.by - d.by) < EDGE_TOLERANCE) ||
                        (hypot(k.ax - d.bx, k.ay - d.by) < EDGE_TOLERANCE && hypot(k.bx - d.ax, k.by - d.ay) < EDGE_TOLERANCE)) {
                        return true
                    }
                }
            }
        }
        return false
    }

    /** Douglas-Peucker on a closed loop: dense curves shrink, corners stay. */
    private fun simplifyClosedLoopRaw(src: List<Pt>, epsilon: Float): List<Pt> {
        val n = src.size
        if (n <= 3 || epsilon <= 0f) return src
        var start = 0
        for (i in 1 until n) {
            if (src[i].x + src[i].y < src[start].x + src[start].y) start = i
        }
        var end = start
        var far = -1f
        for (i in 0 until n) {
            val dx = src[i].x - src[start].x
            val dy = src[i].y - src[start].y
            val d = dx * dx + dy * dy
            if (d > far) { far = d; end = i }
        }
        if (end == start) return src
        val keep = BooleanArray(n)
        keep[start] = true
        keep[end] = true
        fun segment(i0: Int, i1: Int) {
            val steps = ((i1 - i0) % n + n) % n
            if (steps <= 1) return
            val a = src[i0]
            val b = src[i1]
            val dx = b.x - a.x
            val dy = b.y - a.y
            val len = hypot(dx, dy)
            var bestIdx = -1
            var bestD = 0f
            for (s in 1 until steps) {
                val idx = (i0 + s) % n
                val p = src[idx]
                val d = if (len < 1e-6f) hypot(p.x - a.x, p.y - a.y)
                else abs(dy * p.x - dx * p.y + b.x * a.y - b.y * a.x) / len
                if (d > bestD) { bestD = d; bestIdx = idx }
            }
            if (bestIdx >= 0 && bestD > epsilon) {
                keep[bestIdx] = true
                segment(i0, bestIdx)
                segment(bestIdx, i1)
            }
        }
        segment(start, end)
        segment(end, start)
        val out = ArrayList<Pt>(n)
        for (i in 0 until n) if (keep[i]) out.add(src[i])
        return if (out.size >= 3) out else src
    }

    /** Nonzero winding number of [polys] around a point. Contours that do not hold the point give 0. */
    private fun windingAt(px: Float, py: Float, polys: List<List<Pt>>, bounds: List<FloatArray>): Int {
        var winding = 0
        for (pi in polys.indices) {
            val b = bounds[pi]
            if (px < b[0] || px > b[1] || py < b[2] || py > b[3]) continue
            val poly = polys[pi]
            val n = poly.size
            for (i in 0 until n) {
                val a = poly[i]
                val b2 = poly[(i + 1) % n]
                if (a.y <= py) {
                    if (b2.y > py) {
                        val cross = (b2.x - a.x) * (py - a.y) - (px - a.x) * (b2.y - a.y)
                        if (cross > 0f) winding++
                    }
                } else if (b2.y <= py) {
                    val cross = (b2.x - a.x) * (py - a.y) - (px - a.x) * (b2.y - a.y)
                    if (cross < 0f) winding--
                }
            }
        }
        return winding
    }

    /** Walks directed boundary segments into closed loops. Starts are found by a point grid. */
    private fun assembleLoops(kept: List<Seg>): List<List<Pt>> {
        if (kept.size < 3) return emptyList()
        val starts = HashMap<Long, MutableList<Int>>()
        for (i in kept.indices) {
            val key = cellKey(kept[i].ax, kept[i].ay, JOIN_TOLERANCE)
            starts.getOrPut(key) { ArrayList() }.add(i)
        }
        val used = BooleanArray(kept.size)
        val loops = ArrayList<List<Pt>>()
        for (i in kept.indices) {
            if (used[i]) continue
            used[i] = true
            val loop = ArrayList<Pt>()
            loop.add(Pt(kept[i].ax, kept[i].ay))
            loop.add(Pt(kept[i].bx, kept[i].by))
            var guard = 0
            while (guard++ < kept.size + 2) {
                val tail = loop.last()
                if (loop.size > 3 && hypot(tail.x - loop.first().x, tail.y - loop.first().y) < JOIN_TOLERANCE) {
                    loop.removeAt(loop.lastIndex)
                    break
                }
                var best = -1
                var bestDist = JOIN_TOLERANCE
                val gx = floor(tail.x / JOIN_TOLERANCE).toLong()
                val gy = floor(tail.y / JOIN_TOLERANCE).toLong()
                for (dx in -1L..1L) {
                    for (dy in -1L..1L) {
                        val bucket = starts[cellKey(gx + dx, gy + dy)] ?: continue
                        for (j in bucket) {
                            if (used[j]) continue
                            val d = hypot(kept[j].ax - tail.x, kept[j].ay - tail.y)
                            if (d < bestDist) {
                                bestDist = d
                                best = j
                            }
                        }
                    }
                }
                if (best == -1) break
                used[best] = true
                loop.add(Pt(kept[best].bx, kept[best].by))
            }
            if (loop.size >= 3 && abs(signedArea(loop)) > 0.01f) loops.add(loop)
        }
        return loops
    }

    /** Flattens cubic anchors into a fine closed polyline for offsetting. */
    private fun flattenCubicContour(anchors: List<PathAnchor>): List<Pt>? {
        if (anchors.size < 2) return null
        val out = ArrayList<Pt>()
        fun add(x: Float, y: Float) {
            if (out.isEmpty() || hypot(x - out.last().x, y - out.last().y) > 0.02f) out.add(Pt(x, y))
        }
        val n = anchors.size
        add(anchors[0].x, anchors[0].y)
        for (i in 0 until n) {
            val a = anchors[i]
            val b = anchors[(i + 1) % n]
            if (VectorMath.isStraightSegment(a, b)) {
                add(b.x, b.y)
            } else {
                val p1x = a.outX; val p1y = a.outY
                val p2x = b.inX; val p2y = b.inY
                val len = hypot(p1x - a.x, p1y - a.y) + hypot(p2x - p1x, p2y - p1y) + hypot(b.x - p2x, b.y - p2y)
                val steps = ceil(len / 0.8f).toInt().coerceIn(4, 96)
                for (k in 1..steps) {
                    val t = k.toFloat() / steps
                    val mt = 1f - t
                    val x = mt * mt * mt * a.x + 3f * mt * mt * t * p1x + 3f * mt * t * t * p2x + t * t * t * b.x
                    val y = mt * mt * mt * a.y + 3f * mt * mt * t * p1y + 3f * mt * t * t * p2y + t * t * t * b.y
                    add(x, y)
                }
            }
        }
        if (out.size > 1 && hypot(out.first().x - out.last().x, out.first().y - out.last().y) < 0.05f) {
            out.removeAt(out.size - 1)
        }
        return if (out.size >= 3) out else null
    }

    private fun cleanRing(raw: List<Pt>): List<Pt> {
        val out = ArrayList<Pt>(raw.size)
        fun add(p: Pt) {
            if (out.isEmpty() || hypot(p.x - out.last().x, p.y - out.last().y) > 0.01f) out.add(p)
        }
        raw.forEach { add(it) }
        if (out.size > 1 && hypot(out.first().x - out.last().x, out.first().y - out.last().y) < 0.01f) {
            out.removeAt(out.size - 1)
        }
        return out
    }

    private fun dirOf(a: Pt, b: Pt): Pt {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val l = hypot(dx, dy).coerceAtLeast(1e-6f)
        return Pt(dx / l, dy / l)
    }

    private fun addPoint(out: ArrayList<Pt>, p: Pt) {
        if (out.isEmpty() || hypot(p.x - out.last().x, p.y - out.last().y) > 0.01f) out.add(p)
    }

    private fun offsetVec(d: Pt, hw: Float): Pt = Pt(d.y * hw, -d.x * hw)

    /** Intersection of the line through [p1] along [d1] with the line through [p2] along [d2]. */
    private fun lineIntersection(p1: Pt, d1: Pt, p2: Pt, d2: Pt): Pt? {
        val cross = d1.x * d2.y - d1.y * d2.x
        if (abs(cross) < 1e-5f) return null
        val t = ((p2.x - p1.x) * d2.y - (p2.y - p1.y) * d2.x) / cross
        return Pt(p1.x + d1.x * t, p1.y + d1.y * t)
    }

    private fun joinPoint(vertex: Pt, d1: Pt, d2: Pt, hw: Float, join: String, out: ArrayList<Pt>) {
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
        fun bevel() {
            addPoint(out, p1)
            addPoint(out, p2)
        }
        // A negative-offset inward corner meets at the line intersection. Bevel
        // and round cuts only belong on the outside of a negative-offset turn.
        if (hw < 0f && cross > 0f) {
            val meet = lineIntersection(p1, d1, p2, d2)
            if (meet == null) bevel() else addPoint(out, meet)
            return
        }
        when (join) {
            "bevel" -> bevel()
            "miter" -> {
                val meet = lineIntersection(p1, d1, p2, d2)
                if (meet == null) {
                    bevel()
                } else {
                    val ratio = hypot(meet.x - vertex.x, meet.y - vertex.y) / abs(hw).coerceAtLeast(1e-5f)
                    if (ratio > MITER_LIMIT) {
                        // Past the miter limit the join falls back to a bevel.
                        bevel()
                    } else {
                        addPoint(out, meet)
                    }
                }
            }
            else -> {
                // Round join: arc around the vertex from n1 to n2 on radius |hw|.
                val a1 = atan2(n1.y, n1.x)
                val sweep = atan2(cross, dot)
                val steps = max(2, ceil(abs(sweep) / ARC_STEP).toInt())
                val radius = abs(hw)
                addPoint(out, p1)
                for (k in 1 until steps) {
                    val a = a1 + sweep * (k.toFloat() / steps)
                    addPoint(out, Pt(vertex.x + (cos(a) * radius).toFloat(), vertex.y + (sin(a) * radius).toFloat()))
                }
                addPoint(out, p2)
            }
        }
    }

    /** Closed polygon offset at signed distance [hw]. Positive grows outward for clockwise loops. */
    private fun offsetClosedRaw(raw: List<Pt>, hw: Float, join: String): List<Pt> {
        val p = cleanRing(raw)
        val n = p.size
        val out = ArrayList<Pt>(n)
        if (n < 3) return out
        val j = join.lowercase().let { if (it == "miter" || it == "bevel") it else "round" }
        for (i in 0 until n) {
            val prev = p[(i - 1 + n) % n]
            val curr = p[i]
            val next = p[(i + 1) % n]
            joinPoint(curr, dirOf(prev, curr), dirOf(curr, next), hw, j, out)
        }
        return out
    }

    /** Open polyline left offset at signed distance [hw], with joins at inner bends. */
    private fun offsetOpenRaw(raw: List<Pt>, hw: Float, join: String): List<Pt> {
        val p = cleanRing(raw)
        val out = ArrayList<Pt>()
        if (p.size < 2) return out
        val j = join.lowercase().let { if (it == "miter" || it == "bevel") it else "round" }
        val dirs = (0 until p.size - 1).map { dirOf(p[it], p[it + 1]) }
        val first = offsetVec(dirs[0], hw)
        addPoint(out, Pt(p[0].x + first.x, p[0].y + first.y))
        for (i in 1 until p.size - 1) joinPoint(p[i], dirs[i - 1], dirs[i], hw, j, out)
        val last = offsetVec(dirs.last(), hw)
        addPoint(out, Pt(p.last().x + last.x, p.last().y + last.y))
        return out
    }

    private fun signedArea(pts: List<Pt>): Float {
        var a = 0f
        val n = pts.size
        for (i in 0 until n) {
            val p = pts[i]
            val q = pts[(i + 1) % n]
            a += p.x * q.y - q.x * p.y
        }
        return a / 2f
    }
}
