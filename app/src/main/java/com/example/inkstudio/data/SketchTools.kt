package com.example.inkstudio.data

import androidx.compose.ui.geometry.Offset
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Phase H1 item 13: lasso selection (pure geometry).
 * A loop selects every object of the active page that it touches or encloses.
 */
object Lasso {
    /** Ids of the visible, unlocked nodes of [pageId] that the closed [loop] touches or encloses. */
    fun hits(nodes: List<SceneNode>, firstBoardId: String, pageId: String, loop: List<Offset>): List<String> {
        if (loop.size < 3) return emptyList()
        return nodes.filter { n ->
            n.visible && !n.locked &&
                n.artboardId.ifBlank { firstBoardId } == pageId &&
                touchesRect(loop, n.x, n.y, n.width, n.height)
        }.map { it.id }
    }

    /** True when a vertex of the loop is inside the box, a box corner is inside the loop, or an edge crosses. */
    fun touchesRect(loop: List<Offset>, x: Float, y: Float, w: Float, h: Float): Boolean {
        val l = x
        val t = y
        val r = x + w
        val b = y + h
        if (loop.any { it.x >= l && it.x <= r && it.y >= t && it.y <= b }) return true
        val corners = listOf(Offset(l, t), Offset(r, t), Offset(r, b), Offset(l, b))
        if (corners.any { insidePolygon(it, loop) }) return true
        for (i in loop.indices) {
            val a = loop[i]
            val c = loop[(i + 1) % loop.size]
            for (k in 0 until 4) {
                if (segmentsCross(a, c, corners[k], corners[(k + 1) % 4])) return true
            }
        }
        return false
    }

    /** Even-odd point in polygon. */
    fun insidePolygon(p: Offset, poly: List<Offset>): Boolean {
        if (poly.size < 3) return false
        var inside = false
        var j = poly.size - 1
        for (i in poly.indices) {
            val a = poly[i]
            val b = poly[j]
            if (((a.y > p.y) != (b.y > p.y)) &&
                (p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x)
            ) inside = !inside
            j = i
        }
        return inside
    }

    private fun orientation(a: Offset, b: Offset, c: Offset): Float =
        (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)

    private fun onSegment(a: Offset, b: Offset, p: Offset): Boolean =
        p.x >= min(a.x, b.x) - 1e-4f && p.x <= max(a.x, b.x) + 1e-4f &&
            p.y >= min(a.y, b.y) - 1e-4f && p.y <= max(a.y, b.y) + 1e-4f

    fun segmentsCross(a: Offset, b: Offset, c: Offset, d: Offset): Boolean {
        val o1 = orientation(a, b, c)
        val o2 = orientation(a, b, d)
        val o3 = orientation(c, d, a)
        val o4 = orientation(c, d, b)
        if (((o1 > 0 && o2 < 0) || (o1 < 0 && o2 > 0)) && ((o3 > 0 && o4 < 0) || (o3 < 0 && o4 > 0))) return true
        if (abs(o1) < 1e-5f && onSegment(a, b, c)) return true
        if (abs(o2) < 1e-5f && onSegment(a, b, d)) return true
        if (abs(o3) < 1e-5f && onSegment(c, d, a)) return true
        if (abs(o4) < 1e-5f && onSegment(c, d, b)) return true
        return false
    }

    /** Selection after a lasso: action "new" replaces, "add" unions, "subtract" removes the hits. */
    fun apply(hits: List<String>, current: List<String>, action: String): List<String> = when (action) {
        "add" -> (current + hits).distinct()
        "subtract" -> current.filterNot { it in hits }
        else -> hits
    }
}

/**
 * Phase H1 item 14: freehand pencil and brush (pure geometry).
 * A pencil stroke is an open smoothed path with anchors; a brush stroke is a closed,
 * tapered outline. Both are fitted so the smoothed line stays within 2 dp of the drawn points.
 */
object Freehand {
    /** The plan limit: the smoothed path passes within 2 dp of the drawn line. */
    const val MAX_DEVIATION_DP = 2f

    /** Drops repeated points closer than [minDist] to the last kept point. */
    fun clean(points: List<Offset>, minDist: Float = 1.2f): List<Offset> {
        val out = ArrayList<Offset>(points.size)
        for (p in points) {
            if (out.isEmpty() || hypot(p.x - out.last().x, p.y - out.last().y) >= minDist) out += p
        }
        if (out.size >= 2) {
            val last = points.last()
            if (hypot(last.x - out.last().x, last.y - out.last().y) > 0.01f) out += last
        }
        return out
    }

    /** Ramer-Douglas-Peucker simplify for an open polyline. */
    fun simplify(points: List<Offset>, tolerance: Float): List<Offset> {
        if (points.size <= 2) return points
        var maxD = 0f
        var idx = 0
        val a = points.first()
        val b = points.last()
        for (i in 1 until points.size - 1) {
            val d = pointSegmentDistance(points[i], a, b)
            if (d > maxD) {
                maxD = d
                idx = i
            }
        }
        if (maxD <= tolerance) return listOf(a, b)
        val left = simplify(points.subList(0, idx + 1), tolerance)
        val right = simplify(points.subList(idx, points.size), tolerance)
        return left.dropLast(1) + right
    }

    /**
     * Pencil: cleans, simplifies and fits a Catmull-Rom path through the drawn points (open).
     * Closed strokes reuse [VectorMath.fitFreeformLoop]. Anchors come back in world coordinates.
     */
    fun fitStroke(
        points: List<Offset>,
        closed: Boolean = false,
        originX: Float = 0f,
        originY: Float = 0f
    ): List<PathAnchor> {
        val c = clean(points)
        if (c.size < 2) return emptyList()
        if (closed) {
            return VectorMath.fitFreeformLoop(c, originX, originY, "fh")
        }
        val s = simplify(c, 0.8f)
        return VectorMath.fitCatmullRomAnchors(s, closed = false)
    }

    /** True when the fitted path through [anchors] stays within [Freehand.MAX_DEVIATION_DP] of every drawn point. */
    fun withinTolerance(anchors: List<PathAnchor>, closed: Boolean, drawn: List<Offset>, tolerance: Float = MAX_DEVIATION_DP): Boolean {
        if (drawn.isEmpty()) return true
        if (anchors.isEmpty()) return false
        val curve = sampleCurve(anchors, closed)
        if (curve.isEmpty()) return false
        return drawn.all { p -> nearest(curve, p) <= tolerance }
    }

    /** Largest distance from a drawn point to the fitted path (world px). */
    fun maxDeviation(anchors: List<PathAnchor>, closed: Boolean, drawn: List<Offset>): Float {
        if (anchors.isEmpty()) return Float.POSITIVE_INFINITY
        val curve = sampleCurve(anchors, closed)
        if (curve.isEmpty()) return Float.POSITIVE_INFINITY
        // Measure against the drawn polyline too, so the curve between two samples counts.
        val line = clean(drawn, 0.5f)
        return drawn.maxOf { p -> distanceToPath(line, curve, p) }
    }

    private fun distanceToPath(polyline: List<Offset>, curve: List<Offset>, p: Offset): Float {
        var best = nearest(curve, p)
        if (polyline.size >= 2) {
            for (i in 0 until polyline.size - 1) {
                best = min(best, pointSegmentDistance(p, polyline[i], polyline[i + 1]))
            }
        }
        return best
    }

    private fun nearest(pts: List<Offset>, p: Offset): Float {
        var best = Float.MAX_VALUE
        for (q in pts) {
            val d = hypot(q.x - p.x, q.y - p.y)
            if (d < best) best = d
        }
        return best
    }

    private fun sampleCurve(anchors: List<PathAnchor>, closed: Boolean): List<Offset> {
        val out = ArrayList<Offset>()
        val n = anchors.size
        for (i in 0 until n) {
            val a = anchors[i]
            if (i == n - 1 && !closed) {
                out += Offset(a.x, a.y)
                break
            }
            val b = anchors[(i + 1) % n]
            val p0 = Offset(a.x, a.y)
            val p1 = Offset(a.outX, a.outY)
            val p2 = Offset(b.inX, b.inY)
            val p3 = Offset(b.x, b.y)
            val straight = hypot(p1.x - p0.x, p1.y - p0.y) < 0.01f && hypot(p2.x - p3.x, p2.y - p3.y) < 0.01f
            if (straight) {
                out += p0
            } else {
                val steps = 16
                for (s in 0 until steps) {
                    val t = s / steps.toFloat()
                    val u = 1f - t
                    val x = u * u * u * p0.x + 3f * u * u * t * p1.x + 3f * u * t * t * p2.x + t * t * t * p3.x
                    val y = u * u * u * p0.y + 3f * u * u * t * p1.y + 3f * u * t * t * p2.y + t * t * t * p3.y
                    out += Offset(x, y)
                }
            }
        }
        return out
    }

    private fun pointSegmentDistance(p: Offset, a: Offset, b: Offset): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val len2 = dx * dx + dy * dy
        if (len2 < 1e-6f) return hypot(p.x - a.x, p.y - a.y)
        val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / len2).coerceIn(0f, 1f)
        return hypot(p.x - (a.x + t * dx), p.y - (a.y + t * dy))
    }

    /** Resamples a polyline at even steps (world px). */
    fun resample(points: List<Offset>, step: Float): List<Offset> {
        if (points.size < 2) return points
        val out = ArrayList<Offset>()
        out += points.first()
        var carry = 0f
        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            val segLen = hypot(b.x - a.x, b.y - a.y)
            if (segLen < 1e-4f) continue
            var d = step - carry
            while (d <= segLen) {
                val t = d / segLen
                out += Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
                d += step
            }
            carry = segLen - (d - step)
        }
        val last = points.last()
        if (hypot(last.x - out.last().x, last.y - out.last().y) > 0.01f) out += last
        return out
    }

    /**
     * Brush: a closed outline around the stroke. [width] is the full width at the middle.
     * With [taper] the width fades in over the first 18% and out over the last 28% of the stroke.
     */
    fun brushOutline(points: List<Offset>, width: Float, taper: Boolean = true): List<Offset> {
        val c = clean(points)
        if (c.size < 2) return c
        val w = width.coerceIn(1f, 200f)
        val dense = resample(c, max(2f, w / 3f))
        val n = dense.size
        if (n < 2) return c
        val left = ArrayList<Offset>(n)
        val right = ArrayList<Offset>(n)
        for (i in 0 until n) {
            val p = dense[i]
            val prev = dense[if (i == 0) 0 else i - 1]
            val next = dense[if (i == n - 1) n - 1 else i + 1]
            var tx = next.x - prev.x
            var ty = next.y - prev.y
            val len = hypot(tx, ty)
            if (len < 1e-3f) {
                tx = 1f
                ty = 0f
            } else {
                tx /= len
                ty /= len
            }
            val nx = -ty
            val ny = tx
            val t = i / (n - 1).toFloat()
            val factor = if (!taper) {
                1f
            } else {
                val a = (t / 0.18f).coerceAtMost(1f)
                val b = ((1f - t) / 0.28f).coerceAtMost(1f)
                sqrt(a * b).coerceAtLeast(0.06f)
            }
            val hw = w * 0.5f * factor
            left += Offset(p.x + nx * hw, p.y + ny * hw)
            right += Offset(p.x - nx * hw, p.y - ny * hw)
        }
        return left + right.reversed()
    }
}

/**
 * Phase H1 item 15: magic wand and paint bucket (pure colour and region math).
 */
object ToolColor {
    data class Rgb(val r: Int, val g: Int, val b: Int)

    /** Parses "#RRGGBB"; null for transparent or invalid colours. */
    fun parse(hex: String?): Rgb? {
        val h = hex?.trim().orEmpty()
        if (h.length != 7 || !h.startsWith("#")) return null
        val v = h.substring(1).toIntOrNull(16) ?: return null
        return Rgb((v shr 16) and 0xFF, (v shr 8) and 0xFF, v and 0xFF)
    }

    fun rgbToArgb(c: Rgb): Int = (0xFF shl 24) or (c.r shl 16) or (c.g shl 8) or c.b

    fun argbToHex(argb: Int): String = String.format(java.util.Locale.US, "#%06X", argb and 0xFFFFFF)

    fun distance(a: Rgb, b: Rgb): Float {
        val dr = (a.r - b.r).toFloat()
        val dg = (a.g - b.g).toFloat()
        val db = (a.b - b.b).toFloat()
        return sqrt(dr * dr + dg * dg + db * db)
    }

    /** Colour distance for a tolerance value 0..100 (0 = exact colour, 100 = everything). */
    fun threshold(tolerance: Int): Float = tolerance.coerceIn(0, 100) / 100f * 441.673f

    fun similar(aHex: String?, bHex: String?, tolerance: Int): Boolean {
        val a = parse(aHex) ?: return false
        val b = parse(bHex) ?: return false
        return distance(a, b) <= threshold(tolerance)
    }

    /** The fill colour of a node, or null when it has none. */
    fun fillHex(node: SceneNode): String? =
        node.fill.gradient?.stops?.firstOrNull()?.colorHex?.takeIf { parse(it) != null }
            ?: node.fill.solidHex.takeIf { parse(it) != null }

    /** Topmost visible, unlocked node of [pageId] under the point. */
    fun hitNode(nodes: List<SceneNode>, firstBoardId: String, pageId: String, x: Float, y: Float): SceneNode? =
        nodes.lastOrNull { n ->
            n.visible && !n.locked &&
                n.artboardId.ifBlank { firstBoardId } == pageId &&
                x >= n.x && x <= n.x + n.width && y >= n.y && y <= n.y + n.height
        }

    private fun boxesTouch(a: SceneNode, b: SceneNode): Boolean {
        val eps = 1f
        return a.x <= b.x + b.width + eps && b.x <= a.x + a.width + eps &&
            a.y <= b.y + b.height + eps && b.y <= a.y + a.height + eps
    }

    /**
     * Magic wand. Starts at [seedId] with the colour [targetHex] (the fill of the seed, or the
     * pixel colour under the finger when the seed is an image). Adds every node of the page that
     * touches the growing selection and whose fill colour is within [tolerance] of the target.
     * Other images join only when they show the same image as the seed.
     */
    fun wandSelected(
        nodes: List<SceneNode>,
        firstBoardId: String,
        pageId: String,
        seedId: String,
        targetHex: String,
        tolerance: Int
    ): List<String> {
        val page = nodes.filter { it.visible && !it.locked && it.artboardId.ifBlank { firstBoardId } == pageId }
        val seed = page.firstOrNull { it.id == seedId } ?: return emptyList()
        val chosen = LinkedHashSet<String>()
        chosen += seed.id
        var grew = true
        while (grew) {
            grew = false
            for (n in page) {
                if (n.id in chosen) continue
                if (!page.any { it.id in chosen && boxesTouch(it, n) }) continue
                val colour = if (n.type == NodeType.IMAGE) {
                    if (n.imageUri != null && n.imageUri == seed.imageUri) targetHex else null
                } else fillHex(n)
                if (colour != null && similar(colour, targetHex, tolerance)) {
                    chosen += n.id
                    grew = true
                }
            }
        }
        return page.filter { it.id in chosen }.map { it.id }
    }

    /** True for shapes that hold a closed region a bucket can fill. */
    fun isClosedShape(node: SceneNode): Boolean = when (node.type) {
        NodeType.RECT, NodeType.ELLIPSE, NodeType.POLYGON, NodeType.STAR, NodeType.BLOB, NodeType.CARD, NodeType.COMPONENT -> true
        NodeType.PATH -> node.closed
        else -> false
    }

    /** Closed vector shape under the point (anchors decide, else the box). Null on an image or empty space. */
    fun closedShapeAt(nodes: List<SceneNode>, firstBoardId: String, pageId: String, x: Float, y: Float): SceneNode? {
        for (n in nodes.asReversed()) {
            if (!n.visible || n.locked) continue
            if (n.artboardId.ifBlank { firstBoardId } != pageId) continue
            if (!isClosedShape(n)) continue
            if (x < n.x || x > n.x + n.width || y < n.y || y > n.y + n.height) continue
            val anchors = n.anchors
            if (anchors == null || anchors.size < 3) return n
            val world = anchors.map { Offset(n.x + it.x, n.y + it.y) }
            if (Lasso.insidePolygon(Offset(x, y), world)) return n
        }
        return null
    }

    /**
     * Flood fill on an ARGB pixel array. Replaces the 4-neighbour region around ([sx], [sy]) whose
     * colour is within [tolerance] of the clicked pixel with [newArgb]. Returns the pixels changed.
     */
    fun replaceRegion(pixels: IntArray, w: Int, h: Int, sx: Int, sy: Int, newArgb: Int, tolerance: Int): Int {
        if (w <= 0 || h <= 0 || sx !in 0 until w || sy !in 0 until h) return 0
        val target = pixels[sy * w + sx]
        val tr = (target shr 16) and 0xFF
        val tg = (target shr 8) and 0xFF
        val tb = target and 0xFF
        val limit = threshold(tolerance)
        fun fits(argb: Int): Boolean {
            val dr = ((argb shr 16) and 0xFF) - tr
            val dg = ((argb shr 8) and 0xFF) - tg
            val db = (argb and 0xFF) - tb
            return sqrt((dr * dr + dg * dg + db * db).toFloat()) <= limit
        }
        val seen = BooleanArray(w * h)
        val stack = IntArray(w * h)
        var top = 0
        stack[top++] = sy * w + sx
        seen[sy * w + sx] = true
        var changed = 0
        while (top > 0) {
            val idx = stack[--top]
            if (!fits(pixels[idx])) continue
            val old = pixels[idx]
            pixels[idx] = newArgb
            if (old != newArgb) changed++
            val x = idx % w
            val y = idx / w
            if (x > 0 && !seen[idx - 1]) { seen[idx - 1] = true; stack[top++] = idx - 1 }
            if (x < w - 1 && !seen[idx + 1]) { seen[idx + 1] = true; stack[top++] = idx + 1 }
            if (y > 0 && !seen[idx - w]) { seen[idx - w] = true; stack[top++] = idx - w }
            if (y < h - 1 && !seen[idx + w]) { seen[idx + w] = true; stack[top++] = idx + w }
        }
        return changed
    }
}
