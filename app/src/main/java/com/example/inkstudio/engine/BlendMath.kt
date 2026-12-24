package com.example.inkstudio.engine

import androidx.compose.ui.geometry.Offset
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.Keyframe
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.engine.CornerMath
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Phase E item 10: Blend. Pure math: no Compose or Android calls.
 *
 * Takes two closed shapes, resamples both outlines by arc length to the same point
 * count, picks the start-point shift with the smallest total travel, then builds
 * [steps] intermediate shapes between them. Position, both bezier handles, fill
 * colour, stroke colour and stroke width all interpolate linearly.
 */
object BlendMath {
    const val MAX_STEPS = 100
    const val WARN_STEPS = 60
    /** Points both outlines are resampled to before matching and interpolation. */
    const val SAMPLE_POINTS = 48

    data class Result(
        val nodes: List<SceneNode>,
        val message: String? = null,
        val ok: Boolean = true,
        /** Node that carries the MORPH keyframes when [animate] is true (the start shape). */
        val animationNode: SceneNode? = null,
        val groupId: String? = null
    )

    private data class Pt(val x: Float, val y: Float)

    fun supportsBlend(type: NodeType): Boolean = when (type) {
        NodeType.RECT, NodeType.POLYGON, NodeType.STAR, NodeType.PATH, NodeType.BLOB -> true
        else -> false
    }

    /** Blend between [a] (start) and [b] (end). Ends stay on the board and join the new group. */
    fun blend(
        a: SceneNode,
        b: SceneNode,
        steps: Int,
        durationMs: Long = 3000L,
        animate: Boolean = false,
        groupId: String? = null
    ): Result {
        if (!supportsBlend(a.type) || !supportsBlend(b.type)) {
            return Result(emptyList(), "Blend needs two closed shapes or paths", false)
        }
        if (a.id == b.id) return Result(emptyList(), "Select two different shapes", false)
        val n = steps.coerceIn(1, MAX_STEPS)
        val loopA = worldLoop(a)
        val loopB = worldLoop(b)
        if (loopA.size < 3 || loopB.size < 3) return Result(emptyList(), "Shape is too small to blend", false)
        val pa = resample(loopA, SAMPLE_POINTS)
        val pb = matchStart(pa, resample(loopB, SAMPLE_POINTS))
        if (pa.size != pb.size) return Result(emptyList(), "Could not match the two outlines", false)
        val gid = groupId ?: VectorMath.uid("blendgrp")
        val easing = com.example.inkstudio.model.EasingType.QUINT_OUT

        if (animate) {
            // The same steps become MORPH keyframes on the start shape across the duration.
            val dur = max(200L, durationMs)
            val track = ArrayList<Keyframe>(n + 2)
            for (i in 0..(n + 1)) {
                val t = i.toFloat() / (n + 1).toFloat()
                val local = lerpAnchors(pa, pb, t).mapIndexed { k, p ->
                    anchor(p.x - a.x, p.y - a.y, k)
                }
                val ms = (t * dur).toLong()
                track.add(
                    Keyframe(
                        id = VectorMath.uid("kf"),
                        timeMs = ms,
                        value = 1f,
                        easing = easing,
                        morphAnchors = local
                    )
                )
            }
            val tracks = LinkedHashMap(a.keyframes)
            tracks[KeyframeProperty.MORPH] = track
            val node = a.copy(
                keyframes = tracks,
                anchors = track.first().morphAnchors,
                anchorsModified = true,
                closed = true
            )
            return Result(emptyList(), null, true, node, null)
        }

        val out = ArrayList<SceneNode>(n)
        for (i in 1..n) {
            val t = i.toFloat() / (n + 1).toFloat()
            val world = lerpAnchors(pa, pb, t)
            val minX = world.minOf { it.x }
            val minY = world.minOf { it.y }
            val maxX = world.maxOf { it.x }
            val maxY = world.maxOf { it.y }
            val local = world.mapIndexed { k, p -> anchor(p.x - minX, p.y - minY, k) }
            val fillHex = lerpHex(a.fill.solidHex, b.fill.solidHex, t)
            val strokeHex = lerpStroke(a.strokeHex, b.strokeHex, t)
            val strokeW = a.strokeWidth + (b.strokeWidth - a.strokeWidth) * t
            val node = a.copy(
                id = VectorMath.uid("blend"),
                name = "${a.name} blend ${i}",
                type = NodeType.PATH,
                x = minX,
                y = minY,
                width = max(1f, maxX - minX),
                height = max(1f, maxY - minY),
                rotation = 0f,
                scaleX = 1f,
                scaleY = 1f,
                fill = FillValue(fillHex),
                strokeHex = strokeHex,
                strokeWidth = if (strokeW < 0.05f) 0f else strokeW,
                dashOn = 0f,
                dashOff = 0f,
                strokeAlign = "center",
                cornerRadius = 0f,
                cornerRadii = null,
                cornerLink = true,
                cornerMode = CornerMath.MODE_ROUND,
                anchors = local,
                anchorsModified = true,
                extraContours = null,
                evenOddFill = false,
                closed = true,
                clip = null,
                text = null,
                keyframes = emptyMap(),
                groupId = gid
            )
            out.add(node)
        }
        return Result(out, null, true, null, gid)
    }

    /** Closed world-space outline of a shape, flattened to a polygon. */
    private fun worldLoop(node: SceneNode): List<Pt> {
        val w = max(1f, node.width)
        val h = max(1f, node.height)
        if (node.type == NodeType.RECT) {
            val anchors = CornerMath.roundRectAnchors(w, h, CornerMath.radiiOf(node), node.cornerMode)
            return flatten(anchors, true).map { Pt(it.x + node.x, it.y + node.y) }
        }
        val (anchors, closed) = VectorMath.nodeToAnchors(node.copy(width = w, height = h))
        if (!closed || anchors.size < 3) return emptyList()
        return flatten(anchors, true).map { Pt(it.x + node.x, it.y + node.y) }
    }

    private fun flatten(anchors: List<PathAnchor>, closed: Boolean): List<Pt> {
        if (anchors.isEmpty()) return emptyList()
        val out = ArrayList<Pt>()
        val n = anchors.size
        val segs = if (closed) n else n - 1
        out.add(Pt(anchors[0].x, anchors[0].y))
        for (i in 0 until segs) {
            val a = anchors[i]
            val b = anchors[(i + 1) % n]
            if (VectorMath.isStraightSegment(a, b)) {
                out.add(Pt(b.x, b.y))
            } else {
                val steps = 8
                for (k in 1..steps) {
                    val t = k.toFloat() / steps
                    val mt = 1f - t
                    val x = mt * mt * mt * a.x + 3f * mt * mt * t * a.outX + 3f * mt * t * t * b.inX + t * t * t * b.x
                    val y = mt * mt * mt * a.y + 3f * mt * mt * t * a.outY + 3f * mt * t * t * b.inY + t * t * t * b.y
                    out.add(Pt(x, y))
                }
            }
        }
        if (out.size > 1 && hypot(out.first().x - out.last().x, out.first().y - out.last().y) < 0.05f) out.removeAt(out.size - 1)
        return out
    }

    /** Resample a closed loop to exactly [count] points at equal arc length. */
    private fun resample(loop: List<Pt>, count: Int): List<Pt> {
        val n = loop.size
        if (n < 3 || count < 3) return loop
        val cum = FloatArray(n + 1)
        for (i in 0 until n) {
            val a = loop[i]
            val b = loop[(i + 1) % n]
            cum[i + 1] = cum[i] + hypot(b.x - a.x, b.y - a.y)
        }
        val total = cum[n]
        if (total < 1e-4f) return loop
        val out = ArrayList<Pt>(count)
        var seg = 0
        for (k in 0 until count) {
            val target = total * k / count
            while (seg < n - 1 && cum[seg + 1] < target) seg++
            val a = loop[seg]
            val b = loop[(seg + 1) % n]
            val segLen = cum[seg + 1] - cum[seg]
            val t = if (segLen < 1e-6f) 0f else ((target - cum[seg]) / segLen).coerceIn(0f, 1f)
            out.add(Pt(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t))
        }
        return out
    }

    /**
     * Start point match: rotate [b] so that the sum of point-to-point travel
     * sum |a[i] - b[(i+k) % n]| is smallest. Tries every shift of [b].
     */
    private fun matchStart(a: List<Pt>, b: List<Pt>): List<Pt> {
        val n = a.size
        if (b.size != n || n == 0) return b
        var bestK = 0
        var bestCost = Float.MAX_VALUE
        for (k in 0 until n) {
            var cost = 0f
            for (i in 0 until n) {
                val p = a[i]
                val q = b[(i + k) % n]
                cost += hypot(p.x - q.x, p.y - q.y)
            }
            if (cost < bestCost - 1e-3f) {
                bestCost = cost
                bestK = k
            }
        }
        return (0 until n).map { i -> b[(i + bestK) % n] }
    }

    /** Linear interpolation of position and both handles; anchors are fitted from the points. */
    private fun lerpAnchors(a: List<Pt>, b: List<Pt>, t: Float): List<PathAnchor> {
        val pts = a.indices.map { i ->
            val p = a[i]
            val q = b[i]
            Pt(p.x + (q.x - p.x) * t, p.y + (q.y - p.y) * t)
        }
        val anchorsA = VectorMath.fitCatmullRomAnchors(a.map { Offset(it.x, it.y) }, true)
        val anchorsB = VectorMath.fitCatmullRomAnchors(b.map { Offset(it.x, it.y) }, true)
        val n = minOf(anchorsA.size, anchorsB.size, pts.size)
        return (0 until n).map { i ->
            val pa = anchorsA[i]
            val pb = anchorsB[i]
            val p = pts[i]
            PathAnchor(
                id = "bl_$i",
                x = p.x, y = p.y,
                inX = pa.inX + (pb.inX - pa.inX) * t,
                inY = pa.inY + (pb.inY - pa.inY) * t,
                outX = pa.outX + (pb.outX - pa.outX) * t,
                outY = pa.outY + (pb.outY - pa.outY) * t,
                mode = AnchorMode.SMOOTH
            )
        }
    }

    private fun anchor(x: Float, y: Float, index: Int) = PathAnchor(
        id = "bl_$index", x = x, y = y, inX = x, inY = y, outX = x, outY = y, mode = AnchorMode.CORNER
    )

    // ---- colour ----------------------------------------------------------------------

    /** Linear RGB interpolation of two "#RRGGBB" hex strings. */
    fun lerpHex(a: String, b: String, t: Float): String {
        val ca = rgb(a) ?: rgb("#000000")!!
        val cb = rgb(b) ?: rgb("#000000")!!
        val r = (ca[0] + (cb[0] - ca[0]) * t).roundToInt().coerceIn(0, 255)
        val g = (ca[1] + (cb[1] - ca[1]) * t).roundToInt().coerceIn(0, 255)
        val bl = (ca[2] + (cb[2] - ca[2]) * t).roundToInt().coerceIn(0, 255)
        return String.format(java.util.Locale.US, "#%02X%02X%02X", r, g, bl)
    }

    /** Stroke colour: transparent on either end keeps the nearer end's colour. */
    private fun lerpStroke(a: String, b: String, t: Float): String {
        val ta = a.isBlank() || a.equals("transparent", true)
        val tb = b.isBlank() || b.equals("transparent", true)
        if (!ta && !tb) return lerpHex(a, b, t)
        if (ta && tb) return "transparent"
        return if (t < 0.5f) a else b
    }

    private fun rgb(hex: String): FloatArray? {
        val h = hex.trim().removePrefix("#")
        if (h.length != 6 && h.length != 8) return null
        val body = if (h.length == 8) h.substring(2) else h
        val v = body.toLongOrNull(16) ?: return null
        return floatArrayOf(((v shr 16) and 255).toFloat(), ((v shr 8) and 255).toFloat(), (v and 255).toFloat())
    }
}
