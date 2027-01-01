package com.example.inkstudio.engine

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BooleanOp
import com.example.inkstudio.model.LayoutGrid
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SmartGuide
import com.example.inkstudio.model.ToolId
import java.util.UUID
import com.example.inkstudio.model.NodeClip
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object VectorMath {

    fun uid(prefix: String = "node"): String =
        "${prefix}_${UUID.randomUUID().toString().take(7)}"

    fun clamp(value: Float, minVal: Float, maxVal: Float): Float =
        max(minVal, min(maxVal, value))

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun degToRad(deg: Float): Double = deg * PI / 180.0

    fun isStraightSegment(a: PathAnchor, b: PathAnchor): Boolean =
        abs(a.outX - a.x) <= 0.05f &&
            abs(a.outY - a.y) <= 0.05f &&
            abs(b.inX - b.x) <= 0.05f &&
            abs(b.inY - b.y) <= 0.05f

    private data class RoundedCornerItem(
        val rounded: Boolean,
        val pIn: Offset,
        val pOut: Offset,
        val anchor: PathAnchor
    )

    fun buildComposePath(
        anchors: List<PathAnchor>,
        closed: Boolean,
        cornerRadius: Float = 0f,
        into: Path = Path()
    ): Path {
        val path = into
        path.reset()
        if (anchors.isEmpty()) return path
        val n = anchors.size

        if (closed && cornerRadius > 0.5f && n >= 3) {
            val cornerPts = anchors.mapIndexed { i, curr ->
                val prev = anchors[(i - 1 + n) % n]
                val next = anchors[(i + 1) % n]
                val straightIn = isStraightSegment(prev, curr)
                val straightOut = isStraightSegment(curr, next)
                if (!straightIn || !straightOut) {
                    RoundedCornerItem(false, Offset(curr.x, curr.y), Offset(curr.x, curr.y), curr)
                } else {
                    val vPrevX = prev.x - curr.x
                    val vPrevY = prev.y - curr.y
                    val vNextX = next.x - curr.x
                    val vNextY = next.y - curr.y
                    val lenPrev = hypot(vPrevX, vPrevY)
                    val lenNext = hypot(vNextX, vNextY)
                    if (lenPrev < 1f || lenNext < 1f) {
                        RoundedCornerItem(false, Offset(curr.x, curr.y), Offset(curr.x, curr.y), curr)
                    } else {
                        val r = min(cornerRadius, min(lenPrev * 0.45f, lenNext * 0.45f))
                        RoundedCornerItem(
                            rounded = true,
                            pIn = Offset(curr.x + (vPrevX / lenPrev) * r, curr.y + (vPrevY / lenPrev) * r),
                            pOut = Offset(curr.x + (vNextX / lenNext) * r, curr.y + (vNextY / lenNext) * r),
                            anchor = curr
                        )
                    }
                }
            }

            path.moveTo(cornerPts[0].pIn.x, cornerPts[0].pIn.y)
            for (i in 0 until n) {
                val currItem = cornerPts[i]
                val nextItem = cornerPts[(i + 1) % n]
                if (currItem.rounded) {
                    path.quadraticTo(
                        currItem.anchor.x,
                        currItem.anchor.y,
                        currItem.pOut.x,
                        currItem.pOut.y
                    )
                }
                val curr = currItem.anchor
                val next = nextItem.anchor
                if (isStraightSegment(curr, next)) {
                    path.lineTo(nextItem.pIn.x, nextItem.pIn.y)
                } else {
                    path.cubicTo(
                        curr.outX,
                        curr.outY,
                        next.inX,
                        next.inY,
                        nextItem.pIn.x,
                        nextItem.pIn.y
                    )
                }
            }
            path.close()
            return path
        }

        val first = anchors[0]
        path.moveTo(first.x, first.y)
        for (i in 1 until n) {
            val prev = anchors[i - 1]
            val curr = anchors[i]
            if (!isStraightSegment(prev, curr)) {
                path.cubicTo(prev.outX, prev.outY, curr.inX, curr.inY, curr.x, curr.y)
            } else {
                path.lineTo(curr.x, curr.y)
            }
        }
        if (closed && n > 1) {
            val last = anchors[n - 1]
            if (!isStraightSegment(last, first)) {
                path.cubicTo(last.outX, last.outY, first.inX, first.inY, first.x, first.y)
            }
            path.close()
        }
        return path
    }

    fun buildRegularPolygonAnchors(w: Float, h: Float, sidesInput: Int): List<PathAnchor> {
        val sides = sidesInput.coerceIn(3, 24)
        val rx = max(1f, w) / 2f
        val ry = max(1f, h) / 2f
        return (0 until sides).map { i ->
            val angle = (i.toDouble() / sides) * PI * 2.0 - PI / 2.0
            val px = (rx + cos(angle) * rx).toFloat()
            val py = (ry + sin(angle) * ry).toFloat()
            PathAnchor(uid("a"), px, py, px, py, px, py, AnchorMode.CORNER)
        }
    }

    fun getPolygonSidesHandleLocal(node: SceneNode): Offset {
        val rx = max(12f, node.width) / 2f
        val ry = max(12f, node.height) / 2f
        val angle = -PI / 4.0
        return Offset(
            (rx + cos(angle) * rx * 0.72).toFloat(),
            (ry + sin(angle) * ry * 0.72).toFloat()
        )
    }

    fun generateBlobAnchors(w: Float, h: Float, lobes: Int = 6, seed: Float = 1.7f): List<PathAnchor> {
        val rx = max(2f, w) / 2f
        val ry = max(2f, h) / 2f
        val pts = (0 until lobes).map { i ->
            val a = (i.toDouble() / lobes) * PI * 2.0
            val wave = 0.78 + 0.22 * sin(a * 2.0 + seed) * cos(a * 3.0 - seed * 0.5)
            Offset((rx + cos(a) * rx * wave).toFloat(), (ry + sin(a) * ry * wave).toFloat())
        }
        return fitCatmullRomAnchors(pts, closed = true)
    }

    fun fitCatmullRomAnchors(
        points: List<Offset>,
        closed: Boolean,
        tension: Float = 0.28f
    ): List<PathAnchor> {
        val n = points.size
        if (n == 0) return emptyList()
        if (n == 1) {
            val p = points[0]
            return listOf(PathAnchor(uid("a"), p.x, p.y, p.x, p.y, p.x, p.y, AnchorMode.SMOOTH))
        }
        return points.mapIndexed { i, p ->
            val prev = points[(i - 1 + n) % n]
            val next = points[(i + 1) % n]
            if (!closed && (i == 0 || i == n - 1)) {
                val neighbor = if (i == 0) next else prev
                val dx = (neighbor.x - p.x) * tension
                val dy = (neighbor.y - p.y) * tension
                PathAnchor(
                    id = uid("a"),
                    x = p.x,
                    y = p.y,
                    inX = if (i == 0) p.x else p.x + dx,
                    inY = if (i == 0) p.y else p.y + dy,
                    outX = if (i == 0) p.x + dx else p.x,
                    outY = if (i == 0) p.y + dy else p.y,
                    mode = AnchorMode.SMOOTH
                )
            } else {
                val dx = (next.x - prev.x) * tension
                val dy = (next.y - prev.y) * tension
                PathAnchor(
                    id = uid("a"),
                    x = p.x,
                    y = p.y,
                    inX = p.x - dx,
                    inY = p.y - dy,
                    outX = p.x + dx,
                    outY = p.y + dy,
                    mode = AnchorMode.SMOOTH
                )
            }
        }
    }

    fun nodeToAnchors(node: SceneNode): Pair<List<PathAnchor>, Boolean> {
        val existing = node.anchors
        if (!existing.isNullOrEmpty()) {
            return existing to node.closed
        }
        val w = max(1f, node.width)
        val h = max(1f, node.height)
        return when (node.type) {
            NodeType.ELLIPSE -> {
                val rx = w / 2f
                val ry = h / 2f
                val k = 0.55228475f
                val kx = rx * k
                val ky = ry * k
                listOf(
                    PathAnchor(uid("a"), rx, 0f, rx - kx, 0f, rx + kx, 0f, AnchorMode.SYMMETRIC),
                    PathAnchor(uid("a"), w, ry, w, ry - ky, w, ry + ky, AnchorMode.SYMMETRIC),
                    PathAnchor(uid("a"), rx, h, rx + kx, h, rx - kx, h, AnchorMode.SYMMETRIC),
                    PathAnchor(uid("a"), 0f, ry, 0f, ry + ky, 0f, ry - ky, AnchorMode.SYMMETRIC)
                ) to true
            }
            NodeType.LINE -> listOf(
                PathAnchor(uid("a"), 0f, h / 2f, 0f, h / 2f, 0f, h / 2f, AnchorMode.CORNER),
                PathAnchor(uid("a"), w, h / 2f, w, h / 2f, w, h / 2f, AnchorMode.CORNER)
            ) to false
            NodeType.POLYGON -> buildRegularPolygonAnchors(w, h, node.sides) to true
            NodeType.STAR -> {
                val pts = max(3, node.pointsCount)
                val innerRatio = clamp(node.innerRadius, 0.15f, 0.9f)
                val rx = w / 2f
                val ry = h / 2f
                val list = (0 until pts * 2).map { i ->
                    val rFactor = if (i % 2 == 0) 1f else innerRatio
                    val angle = (i.toDouble() / (pts * 2)) * PI * 2.0 - PI / 2.0
                    val px = (rx + cos(angle) * rx * rFactor).toFloat()
                    val py = (ry + sin(angle) * ry * rFactor).toFloat()
                    PathAnchor(uid("a"), px, py, px, py, px, py, AnchorMode.CORNER)
                }
                list to true
            }
            NodeType.BLOB -> generateBlobAnchors(w, h, 7) to true
            else -> listOf(
                PathAnchor(uid("a"), 0f, 0f, 0f, 0f, 0f, 0f, AnchorMode.CORNER),
                PathAnchor(uid("a"), w, 0f, w, 0f, w, 0f, AnchorMode.CORNER),
                PathAnchor(uid("a"), w, h, w, h, w, h, AnchorMode.CORNER),
                PathAnchor(uid("a"), 0f, h, 0f, h, 0f, h, AnchorMode.CORNER)
            ) to true
        }
    }

    /** Removes one anchor. A closed path with fewer than 3 anchors becomes open. */
    fun deleteAnchor(
        anchors: List<PathAnchor>,
        idx: Int,
        closed: Boolean
    ): Pair<List<PathAnchor>, Boolean> {
        if (idx !in anchors.indices) return anchors to closed
        val remaining = anchors.toMutableList().apply { removeAt(idx) }
        return remaining to (closed && remaining.size >= 3)
    }

    fun toggleAnchorCornerSmooth(
        anchors: List<PathAnchor>,
        idx: Int,
        closed: Boolean
    ): List<PathAnchor> {
        val n = anchors.size
        if (idx !in 0 until n) return anchors
        val curr = anchors[idx]
        val hasHandles = abs(curr.inX - curr.x) > 1f ||
            abs(curr.inY - curr.y) > 1f ||
            abs(curr.outX - curr.x) > 1f ||
            abs(curr.outY - curr.y) > 1f

        return anchors.mapIndexed { i, a ->
            if (i != idx) a
            else if (a.mode != AnchorMode.CORNER || hasHandles) {
                a.copy(inX = a.x, inY = a.y, outX = a.x, outY = a.y, mode = AnchorMode.CORNER)
            } else {
                val prev = anchors[(i - 1 + n) % n]
                val next = anchors[(i + 1) % n]
                val dx = when {
                    !closed && i == 0 -> next.x - a.x
                    !closed && i == n - 1 -> a.x - prev.x
                    else -> next.x - prev.x
                } * 0.24f
                val dy = when {
                    !closed && i == 0 -> next.y - a.y
                    !closed && i == n - 1 -> a.y - prev.y
                    else -> next.y - prev.y
                } * 0.24f
                a.copy(
                    inX = a.x - dx,
                    inY = a.y - dy,
                    outX = a.x + dx,
                    outY = a.y + dy,
                    mode = AnchorMode.SYMMETRIC
                )
            }
        }
    }

    fun insertAnchorAtSegment(
        anchors: List<PathAnchor>,
        segIdx: Int,
        closed: Boolean
    ): List<PathAnchor> {
        if (anchors.size < 2) return anchors
        val nextIdx = (segIdx + 1) % anchors.size
        if (!closed && segIdx >= anchors.size - 1) return anchors

        val p0 = anchors[segIdx]
        val p3 = anchors[nextIdx]
        val t = 0.5f

        val q0x = lerp(p0.x, p0.outX, t)
        val q0y = lerp(p0.y, p0.outY, t)
        val q1x = lerp(p0.outX, p3.inX, t)
        val q1y = lerp(p0.outY, p3.inY, t)
        val q2x = lerp(p3.inX, p3.x, t)
        val q2y = lerp(p3.inY, p3.y, t)

        val r0x = lerp(q0x, q1x, t)
        val r0y = lerp(q0y, q1y, t)
        val r1x = lerp(q1x, q2x, t)
        val r1y = lerp(q1y, q2y, t)

        val mx = lerp(r0x, r1x, t)
        val my = lerp(r0y, r1y, t)

        val updated = anchors.toMutableList()
        updated[segIdx] = updated[segIdx].copy(outX = q0x, outY = q0y)
        updated[nextIdx] = updated[nextIdx].copy(inX = q2x, inY = q2y)
        updated.add(
            segIdx + 1,
            PathAnchor(uid("a"), mx, my, r0x, r0y, r1x, r1y, AnchorMode.SMOOTH)
        )
        return updated
    }

    private fun sampleCubic(p0: Offset, p1: Offset, p2: Offset, p3: Offset, steps: Int = 12): List<Offset> {
        return (0 until steps).map { i ->
            val t = i.toFloat() / steps
            val mt = 1f - t
            val mt2 = mt * mt
            val t2 = t * t
            Offset(
                x = mt2 * mt * p0.x + 3f * mt2 * t * p1.x + 3f * mt * t2 * p2.x + t2 * t * p3.x,
                y = mt2 * mt * p0.y + 3f * mt2 * t * p1.y + 3f * mt * t2 * p2.y + t2 * t * p3.y
            )
        }
    }

    fun normalizeNodeFromAnchors(node: SceneNode): SceneNode {
        val list = node.anchors
        if (list.isNullOrEmpty()) return node
        val n = list.size
        val closed = node.closed
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY

        fun include(px: Float, py: Float) {
            if (px < minX) minX = px
            if (py < minY) minY = py
            if (px > maxX) maxX = px
            if (py > maxY) maxY = py
        }

        for (i in 0 until n) {
            val curr = list[i]
            include(curr.x, curr.y)
            if (i < n - 1 || closed) {
                val next = list[(i + 1) % n]
                if (!isStraightSegment(curr, next)) {
                    sampleCubic(
                        Offset(curr.x, curr.y),
                        Offset(curr.outX, curr.outY),
                        Offset(next.inX, next.inY),
                        Offset(next.x, next.y),
                        16
                    ).forEach { include(it.x, it.y) }
                }
            }
        }
        if (!minX.isFinite()) return node
        val nextW = max(4f, maxX - minX)
        val nextH = max(4f, maxY - minY)
        val shifted = list.map { a ->
            a.copy(
                x = a.x - minX,
                y = a.y - minY,
                inX = a.inX - minX,
                inY = a.inY - minY,
                outX = a.outX - minX,
                outY = a.outY - minY
            )
        }
        return node.copy(
            x = node.x + minX,
            y = node.y + minY,
            width = nextW,
            height = nextH,
            anchors = shifted
        )
    }

    fun localToWorld(node: SceneNode, pt: Offset): Offset {
        val cx = node.width / 2f
        val cy = node.height / 2f
        val sx = (pt.x - cx) * node.scaleX
        val sy = (pt.y - cy) * node.scaleY
        val rad = degToRad(node.rotation)
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        return Offset(
            x = node.x + cx + sx * c - sy * s,
            y = node.y + cy + sx * s + sy * c
        )
    }

    /** Maps a world-space handle offset into the node's local (unrotated, unscaled) space. */
    fun worldDeltaToLocal(node: SceneNode, dx: Float, dy: Float): Offset {
        val rad = degToRad(-node.rotation)
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        val sx = if (abs(node.scaleX) < 1e-4f) 1f else node.scaleX
        val sy = if (abs(node.scaleY) < 1e-4f) 1f else node.scaleY
        return Offset((dx * c - dy * s) / sx, (dx * s + dy * c) / sy)
    }

    /**
     * Turns the mask layer's outline into clip anchors in the target layer's local space.
     * Returns all contours: the first is the main loop, the rest are holes.
     */
    fun clipContoursFor(mask: SceneNode, target: SceneNode): List<List<PathAnchor>> {
        val contours = maskContours(mask)
        if (contours.isEmpty()) return emptyList()
        return contours.map { anchors ->
            anchors.map { a ->
                val p = worldToLocal(target, localToWorld(mask, Offset(a.x, a.y)))
                val inH = worldToLocal(target, localToWorld(mask, Offset(a.inX, a.inY)))
                val outH = worldToLocal(target, localToWorld(mask, Offset(a.outX, a.outY)))
                a.copy(x = p.x, y = p.y, inX = inH.x, inY = inH.y, outX = outH.x, outY = outH.y)
            }
        }
    }

    private fun maskContours(node: SceneNode): List<List<PathAnchor>> {
        val base: List<PathAnchor>
        if (!node.anchors.isNullOrEmpty()) {
            base = node.anchors
        } else {
            base = when (node.type) {
                NodeType.RECT, NodeType.ELLIPSE, NodeType.POLYGON, NodeType.STAR, NodeType.BLOB -> nodeToAnchors(node).first
                else -> return emptyList()
            }
        }
        if (base.size < 2) return emptyList()
        return listOf(base) + node.extraContours.orEmpty().filter { it.size >= 2 }
    }

    fun worldToLocal(node: SceneNode, world: Offset): Offset {
        val cx = node.width / 2f
        val cy = node.height / 2f
        val dx = world.x - (node.x + cx)
        val dy = world.y - (node.y + cy)
        val rad = degToRad(-node.rotation)
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        val rx = dx * c - dy * s
        val ry = dx * s + dy * c
        return Offset(
            x = rx / (if (abs(node.scaleX) < 1e-4f) 1f else node.scaleX) + cx,
            y = ry / (if (abs(node.scaleY) < 1e-4f) 1f else node.scaleY) + cy
        )
    }

    private fun signedArea(poly: List<Offset>): Float {
        var area = 0f
        for (i in poly.indices) {
            val a = poly[i]
            val b = poly[(i + 1) % poly.size]
            area += a.x * b.y - b.x * a.y
        }
        return area / 2f
    }

    private fun pointInPolygon(pt: Offset, poly: List<Offset>): Boolean {
        var inside = false
        var j = poly.size - 1
        for (i in poly.indices) {
            val xi = poly[i].x
            val yi = poly[i].y
            val xj = poly[j].x
            val yj = poly[j].y
            val intersect = (yi > pt.y) != (yj > pt.y) &&
                pt.x < ((xj - xi) * (pt.y - yi)) / (yj - yi + 1e-9f) + xi
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }

    private data class Seg(val ax: Float, val ay: Float, val bx: Float, val by: Float)

    /**
     * Phase H3: true when the node is a closed shape the boolean commands can use.
     * Text, images, lines and cards are not shapes for booleans.
     */
    fun supportsBoolean(node: SceneNode): Boolean {
        if (node.type == NodeType.TEXT || node.type == NodeType.IMAGE || node.type == NodeType.LINE) return false
        val (anchors, closed) = nodeToAnchors(node)
        return closed && anchors.size >= 3
    }

    private fun insideWithFlags(flags: List<Boolean>, op: BooleanOp): Boolean = when (op) {
        BooleanOp.UNION -> flags.any { it }
        BooleanOp.INTERSECT -> flags.all { it }
        BooleanOp.SUBTRACT -> flags.firstOrNull() == true && flags.drop(1).none { it }
        BooleanOp.EXCLUDE -> flags.count { it } % 2 == 1
        else -> false
    }

    /** Inside test per shape at [pt]: the flags are "inside shape i". */
    private fun insideFlags(regions: List<List<List<Offset>>>, pt: Offset): List<Boolean> =
        regions.map { polys ->
            var inside = false
            for (poly in polys) if (pointInPolygon(pt, poly)) inside = !inside
            inside
        }

    /** Directed boundary segments of the region { pt | inside(flags(pt)) }. */
    private fun boundarySegments(
        regions: List<List<List<Offset>>>,
        inside: (List<Boolean>) -> Boolean
    ): List<Seg> {
        val regionSegs = regions.map { polys ->
            polys.flatMap { poly ->
                poly.indices.map { i ->
                    val a = poly[i]
                    val b = poly[(i + 1) % poly.size]
                    Seg(a.x, a.y, b.x, b.y)
                }
            }
        }
        val kept = mutableListOf<Seg>()
        for (idx in regionSegs.indices) {
            var split = regionSegs[idx]
            for (other in regionSegs.indices) {
                if (other != idx) split = splitSegments(split, regionSegs[other])
            }
            for (s in split) {
                val mx = (s.ax + s.bx) / 2f
                val my = (s.ay + s.by) / 2f
                val dx = s.bx - s.ax
                val dy = s.by - s.ay
                val len = hypot(dx, dy)
                if (len < 1e-4f) continue
                val nx = (-dy / len) * 0.15f
                val ny = (dx / len) * 0.15f
                val leftRes = inside(insideFlags(regions, Offset(mx + nx, my + ny)))
                val rightRes = inside(insideFlags(regions, Offset(mx - nx, my - ny)))
                if (leftRes != rightRes) {
                    val directed = if (leftRes) s else Seg(s.bx, s.by, s.ax, s.ay)
                    val dup = kept.any { k ->
                        (hypot(k.ax - directed.ax, k.ay - directed.ay) < 0.2f &&
                            hypot(k.bx - directed.bx, k.by - directed.by) < 0.2f) ||
                            (hypot(k.ax - directed.bx, k.ay - directed.by) < 0.2f &&
                                hypot(k.bx - directed.ax, k.by - directed.ay) < 0.2f)
                    }
                    if (!dup) kept.add(directed)
                }
            }
        }
        return kept
    }

    /** Walks the directed segments into closed loops (world points, unsimplified). */
    private fun assembleLoops(kept: List<Seg>): List<List<Offset>> {
        if (kept.size < 3) return emptyList()
        val used = BooleanArray(kept.size)
        val loops = mutableListOf<List<Offset>>()
        for (i in kept.indices) {
            if (used[i]) continue
            used[i] = true
            val loop = mutableListOf(Offset(kept[i].ax, kept[i].ay), Offset(kept[i].bx, kept[i].by))
            var guard = 0
            while (guard++ < kept.size + 2) {
                val tail = loop.last()
                if (hypot(tail.x - loop.first().x, tail.y - loop.first().y) < 0.8f && loop.size > 3) {
                    loop.removeAt(loop.lastIndex)
                    break
                }
                var bestIdx = -1
                var bestDist = 1.5f
                for (j in kept.indices) {
                    if (used[j]) continue
                    val d = hypot(kept[j].ax - tail.x, kept[j].ay - tail.y)
                    if (d < bestDist) {
                        bestDist = d
                        bestIdx = j
                    }
                }
                if (bestIdx == -1) break
                used[bestIdx] = true
                loop.add(Offset(kept[bestIdx].bx, kept[bestIdx].by))
            }
            if (loop.size >= 3 && abs(signedArea(loop)) > 0.5f) loops.add(loop)
        }
        return loops
    }

    private fun loopsFor(regions: List<List<List<Offset>>>, inside: (List<Boolean>) -> Boolean): List<List<Offset>> =
        assembleLoops(boundarySegments(regions, inside))

    /** Two-shape boolean (kept for existing callers). */
    fun performBooleanOp(nodeA: SceneNode, nodeB: SceneNode, op: BooleanOp): SceneNode? =
        performBooleanOp(listOf(nodeA, nodeB), op)

    /**
     * Boolean of two or more shapes. Curves are sampled into fine polygons, every
     * result loop is kept (holes survive as [SceneNode.extraContours]) and loops
     * are fitted back to smooth curves where the outline turns gently.
     * Subtract removes every later shape from the first one.
     * Trim and Divide make several paths: use [performBooleanOpAll] for them.
     */
    fun performBooleanOp(shapes: List<SceneNode>, op: BooleanOp): SceneNode? {
        if (shapes.size < 2) return null
        if (op == BooleanOp.TRIM || op == BooleanOp.DIVIDE) return performBooleanOpAll(shapes, op).singleOrNull()
        val regions = shapes.map { nodeToWorldPolygons(it) }.filter { it.isNotEmpty() }
        if (regions.size < 2) return null
        val loops = loopsFor(regions) { flags -> insideWithFlags(flags, op) }
        if (loops.isEmpty()) return null

        val ordered = loops.sortedByDescending { abs(signedArea(it)) }
        val simplified = ordered.map { simplifyPolygon(it, 0.4f) }
        val all = simplified.flatMap { it }
        val minX = all.minOf { it.x }
        val minY = all.minOf { it.y }
        val maxX = all.maxOf { it.x }
        val maxY = all.maxOf { it.y }
        val w = max(4f, maxX - minX)
        val h = max(4f, maxY - minY)
        val fitted = simplified.mapIndexed { index, loop ->
            fitLoopAnchors(loop, minX, minY, if (index == 0) "a" else "h")
        }
        return shapes.first().copy(
            id = uid("path"),
            name = "${op.label} Path",
            type = NodeType.PATH,
            x = minX,
            y = minY,
            width = w,
            height = h,
            rotation = 0f,
            scaleX = 1f,
            scaleY = 1f,
            anchors = fitted.first(),
            anchorsModified = true,
            extraContours = fitted.drop(1).ifEmpty { null },
            evenOddFill = fitted.size > 1,
            closed = true,
            clip = null,
            keyframes = emptyMap()
        )
    }

    /**
     * Phase H3: the multi-path boolean commands.
     * - TRIM: each shape minus every other shape, as its own path (the overlap is removed).
     * - DIVIDE: every separate piece the shapes make together, each as its own path.
     * Every piece is a closed PATH with editable anchors; a piece with a hole keeps it
     * as an extra contour. Other operators return the single path of [performBooleanOp].
     */
    fun performBooleanOpAll(shapes: List<SceneNode>, op: BooleanOp): List<SceneNode> {
        if (shapes.size < 2) return emptyList()
        if (op != BooleanOp.TRIM && op != BooleanOp.DIVIDE) return listOfNotNull(performBooleanOp(shapes, op))
        val regions = shapes.map { nodeToWorldPolygons(it) }.filter { it.isNotEmpty() }
        if (regions.size < 2) return emptyList()
        val n = regions.size
        val out = mutableListOf<SceneNode>()
        if (op == BooleanOp.TRIM) {
            for (i in 0 until n) {
                val loops = loopsFor(regions) { flags -> flags[i] && flags.indices.all { j -> j == i || !flags[j] } }
                out += piecesFromLoops(loops, shapes.first(), op)
            }
        } else {
            if (n > 4) return emptyList()
            for (mask in 1 until (1 shl n)) {
                val loops = loopsFor(regions) { flags ->
                    var m = 0
                    flags.forEachIndexed { i, b -> if (b) m = m or (1 shl i) }
                    m == mask
                }
                out += piecesFromLoops(loops, shapes.first(), op)
            }
        }
        return out
    }

    /** Turns each outline loop of a region into one closed PATH; loops inside it become its holes. */
    private fun piecesFromLoops(loops: List<List<Offset>>, template: SceneNode, op: BooleanOp): List<SceneNode> {
        if (loops.isEmpty()) return emptyList()
        val simplified = loops.map { simplifyPolygon(it, 0.4f) }
        val areas = simplified.map { abs(signedArea(it)) }
        val parent = IntArray(simplified.size) { -1 }
        for (i in simplified.indices) {
            var best = -1
            var bestArea = Float.MAX_VALUE
            for (j in simplified.indices) {
                if (i == j || areas[j] <= areas[i]) continue
                if (pointInPolygon(simplified[i][0], simplified[j]) && areas[j] < bestArea) {
                    bestArea = areas[j]
                    best = j
                }
            }
            parent[i] = best
        }
        val holesOf = HashMap<Int, MutableList<Int>>()
        for (i in simplified.indices) {
            val p = parent[i]
            if (p >= 0) holesOf.getOrPut(p) { mutableListOf() }.add(i)
        }
        val out = mutableListOf<SceneNode>()
        for (i in simplified.indices) {
            if (parent[i] != -1) continue
            val outline = simplified[i]
            val minX = outline.minOf { it.x }
            val minY = outline.minOf { it.y }
            val maxX = outline.maxOf { it.x }
            val maxY = outline.maxOf { it.y }
            val holes = holesOf[i].orEmpty().sortedByDescending { areas[it] }
            val fitted = fitLoopAnchors(outline, minX, minY, "a")
            val holeAnchors = holes.map { h -> fitLoopAnchors(simplified[h], minX, minY, "h") }
            out += template.copy(
                id = uid("path"),
                name = "${op.label} Path",
                type = NodeType.PATH,
                x = minX,
                y = minY,
                width = max(4f, maxX - minX),
                height = max(4f, maxY - minY),
                rotation = 0f,
                scaleX = 1f,
                scaleY = 1f,
                anchors = fitted,
                anchorsModified = true,
                extraContours = holeAnchors.ifEmpty { null },
                evenOddFill = holeAnchors.isNotEmpty(),
                closed = true,
                clip = null,
                keyframes = emptyMap()
            )
        }
        return out
    }

    private fun segmentIntersectionT(a: Seg, b: Seg): Pair<Float, Float>? {
        val dax = a.bx - a.ax
        val day = a.by - a.ay
        val dbx = b.bx - b.ax
        val dby = b.by - b.ay
        val denom = dax * dby - day * dbx
        if (abs(denom) < 1e-7f) return null
        val qpx = b.ax - a.ax
        val qpy = b.ay - a.ay
        val ta = (qpx * dby - qpy * dbx) / denom
        val tb = (qpx * day - qpy * dax) / denom
        return if (ta in -1e-4f..1.0001f && tb in -1e-4f..1.0001f) {
            clamp(ta, 0f, 1f) to clamp(tb, 0f, 1f)
        } else null
    }

    private fun splitSegments(primary: List<Seg>, other: List<Seg>): List<Seg> {
        val out = mutableListOf<Seg>()
        for (s in primary) {
            val ts = mutableListOf(0f, 1f)
            for (o in other) {
                val hit = segmentIntersectionT(s, o)
                if (hit != null && hit.first > 1e-4f && hit.first < 1f - 1e-4f) {
                    ts.add(hit.first)
                }
            }
            ts.sort()
            val unique = mutableListOf(ts[0])
            for (i in 1 until ts.size) {
                if (ts[i] - unique.last() > 1e-4f) unique.add(ts[i])
            }
            for (i in 0 until unique.size - 1) {
                val t0 = unique[i]
                val t1 = unique[i + 1]
                val ax = lerp(s.ax, s.bx, t0)
                val ay = lerp(s.ay, s.by, t0)
                val bx = lerp(s.ax, s.bx, t1)
                val by = lerp(s.ay, s.by, t1)
                if (hypot(bx - ax, by - ay) > 1e-3f) out.add(Seg(ax, ay, bx, by))
            }
        }
        return out
    }

    /** Every closed contour of the node in world space (holes included). */
    private fun nodeToWorldPolygons(node: SceneNode): List<List<Offset>> {
        val (anchors, closed) = nodeToAnchors(node)
        if (!closed || anchors.size < 2) return emptyList()
        val contours = listOf(anchors) + node.extraContours.orEmpty().filter { it.size >= 2 }
        return contours.mapNotNull { contour ->
            val poly = mutableListOf<Offset>()
            for (i in contour.indices) {
                val curr = contour[i]
                val next = contour[(i + 1) % contour.size]
                if (isStraightSegment(curr, next)) {
                    poly.add(localToWorld(node, Offset(curr.x, curr.y)))
                } else {
                    sampleCubic(
                        Offset(curr.x, curr.y),
                        Offset(curr.outX, curr.outY),
                        Offset(next.inX, next.inY),
                        Offset(next.x, next.y),
                        10
                    ).forEach { poly.add(localToWorld(node, it)) }
                }
            }
            if (poly.size >= 3) (if (signedArea(poly) < 0f) poly.reversed() else poly) else null
        }
    }

    fun simplifyLoop(loop: List<Offset>, tolerance: Float = 0.3f): List<Offset> = simplifyPolygon(loop, tolerance)

    /** Simplifies and fits a sampled closed loop (for example a glyph outline). */
    fun fitFreeformLoop(
        loop: List<Offset>,
        originX: Float,
        originY: Float,
        idPrefix: String = "g"
    ): List<PathAnchor> = fitLoopAnchors(simplifyPolygon(loop, 0.3f), originX, originY, idPrefix)

    /** Fits a closed polygon loop with smooth anchors on gentle bends and corners on sharp turns. */
    fun fitLoopAnchors(
        loop: List<Offset>,
        originX: Float,
        originY: Float,
        idPrefix: String = "a"
    ): List<PathAnchor> {
        val n = loop.size
        if (n < 3) {
            return loop.map { p -> PathAnchor(uid(idPrefix), p.x - originX, p.y - originY, p.x - originX, p.y - originY, p.x - originX, p.y - originY, AnchorMode.CORNER) }
        }
        return loop.mapIndexed { i, p ->
            val prev = loop[(i - 1 + n) % n]
            val next = loop[(i + 1) % n]
            val v1x = p.x - prev.x
            val v1y = p.y - prev.y
            val v2x = next.x - p.x
            val v2y = next.y - p.y
            val len1 = hypot(v1x, v1y)
            val len2 = hypot(v2x, v2y)
            val x = p.x - originX
            val y = p.y - originY
            if (len1 < 0.05f || len2 < 0.05f) {
                PathAnchor(uid(idPrefix), x, y, x, y, x, y, AnchorMode.CORNER)
            } else {
                val turn = acos(clamp((v1x * v2x + v1y * v2y) / (len1 * len2), -1f, 1f))
                if (turn < 0.5f) {
                    val dx = (next.x - prev.x) / 6f
                    val dy = (next.y - prev.y) / 6f
                    PathAnchor(uid(idPrefix), x, y, x - dx, y - dy, x + dx, y + dy, AnchorMode.SMOOTH)
                } else {
                    PathAnchor(uid(idPrefix), x, y, x, y, x, y, AnchorMode.CORNER)
                }
            }
        }
    }

    private fun simplifyPolygon(pts: List<Offset>, tolerance: Float): List<Offset> {
        if (pts.size <= 4) return pts
        val out = mutableListOf<Offset>()
        for (i in pts.indices) {
            val prev = pts[(i - 1 + pts.size) % pts.size]
            val curr = pts[i]
            val next = pts[(i + 1) % pts.size]
            val dx = next.x - prev.x
            val dy = next.y - prev.y
            val len = hypot(dx, dy)
            if (len < 1e-4f) continue
            val dist = abs((curr.x - prev.x) * dy - (curr.y - prev.y) * dx) / len
            if (dist > tolerance) out.add(curr)
        }
        return if (out.size >= 3) out else pts
    }

    data class SnapResult(
        val x: Float,
        val y: Float,
        val guides: List<SmartGuide>,
        val snappedLabel: String?
    )

    private data class Candidate(val value: Float, val pos: Float, val label: String, val minSpan: Float, val maxSpan: Float)

    fun computeSnap(
        targetX: Float,
        targetY: Float,
        targetW: Float,
        targetH: Float,
        otherNodes: List<SceneNode>,
        artboard: Artboard,
        tool: ToolId,
        snapToGrid: Boolean,
        snapToPixel: Boolean,
        smartGuides: Boolean,
        gridSpacing: Float = 8f,
        snapThreshold: Float = 6f,
        pinnedGuides: List<com.example.inkstudio.model.PinnedGuide> = artboard.pinnedGuides,
        layoutGrids: List<LayoutGrid> = emptyList()
    ): SnapResult {
        var x = targetX
        var y = targetY
        val guides = mutableListOf<SmartGuide>()
        var snappedLabel: String? = null
        val threshold = snapThreshold.coerceIn(1f, 32f)

        if ((tool == ToolId.PEN || tool == ToolId.CURVATURE_PEN || tool == ToolId.DIRECT_SELECT) && smartGuides) {
            var bestDist = (threshold + 3f).coerceAtLeast(6f)
            var hit: Offset? = null
            for (n in otherNodes) {
                if (!n.visible) continue
                val (anchors, _) = nodeToAnchors(n)
                for (a in anchors) {
                    val wp = localToWorld(n, Offset(a.x, a.y))
                    val d = hypot(wp.x - x, wp.y - y)
                    if (d < bestDist) {
                        bestDist = d
                        hit = wp
                    }
                }
            }
            if (hit != null) {
                return SnapResult(
                    x = hit.x,
                    y = hit.y,
                    guides = listOf(
                        SmartGuide("anchor-snap", true, hit.x, hit.y - 12f, hit.y + 12f, "Anchor")
                    ),
                    snappedLabel = "Snapped to Anchor"
                )
            }
        }

        if (smartGuides) {
            val tl = x
            val tc = x + targetW / 2f
            val tr = x + targetW
            val tt = y
            val tm = y + targetH / 2f
            val tb = y + targetH

            val candX = mutableListOf(
                Candidate(artboard.x + artboard.width / 2f, artboard.x + artboard.width / 2f, "Artboard Center", artboard.y, artboard.y + artboard.height),
                Candidate(artboard.x, artboard.x, "Artboard Left", artboard.y, artboard.y + artboard.height),
                Candidate(artboard.x + artboard.width, artboard.x + artboard.width, "Artboard Right", artboard.y, artboard.y + artboard.height)
            )
            val candY = mutableListOf(
                Candidate(artboard.y + artboard.height / 2f, artboard.y + artboard.height / 2f, "Artboard Middle", artboard.x, artboard.x + artboard.width),
                Candidate(artboard.y, artboard.y, "Artboard Top", artboard.x, artboard.x + artboard.width),
                Candidate(artboard.y + artboard.height, artboard.y + artboard.height, "Artboard Bottom", artboard.x, artboard.x + artboard.width)
            )
            for (pg in pinnedGuides) {
                if (pg.isVertical) {
                    val gx = artboard.x + pg.position
                    candX.add(Candidate(gx, gx, "Pinned Guide", artboard.y, artboard.y + artboard.height))
                } else {
                    val gy = artboard.y + pg.position
                    candY.add(Candidate(gy, gy, "Pinned Guide", artboard.x, artboard.x + artboard.width))
                }
            }

            for (n in otherNodes) {
                if (!n.visible) continue
                val minY = min(tt, n.y)
                val maxY = max(tb, n.y + n.height)
                val minX = min(tl, n.x)
                val maxX = max(tr, n.x + n.width)
                candX.add(Candidate(n.x, n.x, "Edge", minY, maxY))
                candX.add(Candidate(n.x + n.width / 2f, n.x + n.width / 2f, "Center", minY, maxY))
                candX.add(Candidate(n.x + n.width, n.x + n.width, "Edge", minY, maxY))
                candY.add(Candidate(n.y, n.y, "Edge", minX, maxX))
                candY.add(Candidate(n.y + n.height / 2f, n.y + n.height / 2f, "Middle", minX, maxX))
                candY.add(Candidate(n.y + n.height, n.y + n.height, "Edge", minX, maxX))
            }

            var bestDx = threshold
            var offsetX = 0f
            var guideX: SmartGuide? = null
            for (c in candX) {
                for ((edgeVal, edgeName) in listOf(tl to "L", tc to "C", tr to "R")) {
                    val diff = c.value - edgeVal
                    if (abs(diff) < abs(bestDx)) {
                        bestDx = diff
                        offsetX = diff
                        guideX = SmartGuide("gx-${c.pos}", true, c.pos, c.minSpan, c.maxSpan, "${c.label} ($edgeName)")
                    }
                }
            }

            var bestDy = threshold
            var offsetY = 0f
            var guideY: SmartGuide? = null
            for (c in candY) {
                for ((edgeVal, edgeName) in listOf(tt to "T", tm to "M", tb to "B")) {
                    val diff = c.value - edgeVal
                    if (abs(diff) < abs(bestDy)) {
                        bestDy = diff
                        offsetY = diff
                        guideY = SmartGuide("gy-${c.pos}", false, c.pos, c.minSpan, c.maxSpan, "${c.label} ($edgeName)")
                    }
                }
            }

            if (guideX != null) {
                x += offsetX
                guides.add(guideX)
                snappedLabel = guideX.label
            }
            if (guideY != null) {
                y += offsetY
                guides.add(guideY)
                snappedLabel = guideY.label
            }

            val sortedX = otherNodes.filter { it.visible }.sortedBy { it.x }
            for (i in 0 until sortedX.size - 1) {
                val a = sortedX[i]
                val b = sortedX[i + 1]
                val gap = b.x - (a.x + a.width)
                if (gap > 4f && gap < 160f) {
                    val expectedRightX = b.x + b.width + gap
                    if (abs(x - expectedRightX) < threshold && guideX == null) {
                        x = expectedRightX
                        guides.add(
                            SmartGuide("eq-gap-x", false, y + targetH / 2f, b.x + b.width, x, "${gap.roundToInt()}pt")
                        )
                        snappedLabel = "Equal spacing · ${gap.roundToInt()}pt"
                    }
                }
            }
        }

        if (snapToGrid) {
            // Priority: smart guides (artboard, pinned guides, other nodes), then layout grid, then the background grid.
            val vWorld = mutableListOf<Float>()
            val hWorld = mutableListOf<Float>()
            for (g in layoutGrids) {
                if (!g.visible) continue
                val geo = LayoutGridMath.geometry(artboard.width, artboard.height, g)
                geo.verticalLines.forEach { vWorld.add(artboard.x + it) }
                geo.horizontalLines.forEach { hWorld.add(artboard.y + it) }
            }
            if (guides.none { it.isVertical }) {
                val hit = nearestLayoutLine(x, targetW, vWorld, threshold)
                if (hit != null) {
                    x += hit
                    if (snappedLabel == null) snappedLabel = "Layout grid"
                } else {
                    x = (x / gridSpacing).roundToInt() * gridSpacing
                }
            }
            if (guides.none { !it.isVertical }) {
                val hit = nearestLayoutLine(y, targetH, hWorld, threshold)
                if (hit != null) {
                    y += hit
                    if (snappedLabel == null) snappedLabel = "Layout grid"
                } else {
                    y = (y / gridSpacing).roundToInt() * gridSpacing
                }
            }
        }
        if (snapToPixel) {
            x = x.roundToInt().toFloat()
            y = y.roundToInt().toFloat()
        }

        return SnapResult(x, y, guides, snappedLabel)
    }

    /** Nearest layout grid line within [threshold] for the start, centre or end edge. Returns the delta, or null. */
    private fun nearestLayoutLine(pos: Float, size: Float, lines: List<Float>, threshold: Float): Float? {
        if (lines.isEmpty()) return null
        var best: Float? = null
        for (line in lines) {
            for (edge in floatArrayOf(pos, pos + size / 2f, pos + size)) {
                val d = line - edge
                if (abs(d) <= threshold && (best == null || abs(d) < abs(best))) best = d
            }
        }
        return best
    }

    fun snapAngle15(deg: Float): Float {
        val snapped = (deg / 15f).roundToInt() * 15f
        return if (abs(deg - snapped) <= 5f) snapped else (deg * 10f).roundToInt() / 10f
    }
}
