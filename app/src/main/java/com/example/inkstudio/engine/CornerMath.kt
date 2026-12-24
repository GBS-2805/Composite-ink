package com.example.inkstudio.engine

import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Phase D: live corner radius math. A corner is described by four independent radii
 * (TL, TR, BR, BL), a link flag that edits all four together and a curve mode
 * ("round" = circular arc, "smooth" = squircle-like curve). The output is always real
 * cubic bezier handles on the Phase 0 path model, never a clip.
 */
object CornerMath {

    const val MODE_ROUND = "round"
    const val MODE_SMOOTH = "smooth"

    /** Cubic handle ratio for a circular quarter arc. */
    const val KAPPA_ROUND = 0.55228475f

    /** Longer handles pull the curve closer to the corner: a squircle-like corner. */
    const val KAPPA_SMOOTH = 0.80f

    /** Screen-space inset of the draggable corner dot from the box corner. */
    const val DOT_INSET_DP = 14f

    /** Touch radius of the corner dot in screen dp. */
    const val DOT_TOUCH_DP = 24f

    data class Radii(val tl: Float, val tr: Float, val br: Float, val bl: Float) {
        val list: List<Float> get() = listOf(tl, tr, br, bl)
        val any: Boolean get() = tl > 0.01f || tr > 0.01f || br > 0.01f || bl > 0.01f
        operator fun get(index: Int): Float = when (index) {
            0 -> tl
            1 -> tr
            2 -> br
            else -> bl
        }
        fun with(index: Int, value: Float): Radii = when (index) {
            0 -> copy(tl = value)
            1 -> copy(tr = value)
            2 -> copy(br = value)
            else -> copy(bl = value)
        }
    }

    data class Dot(val index: Int, val x: Float, val y: Float)

    data class Cubic(
        val startX: Float,
        val startY: Float,
        val c1x: Float,
        val c1y: Float,
        val c2x: Float,
        val c2y: Float,
        val endX: Float,
        val endY: Float
    )

    fun supportsCorners(type: NodeType): Boolean = when (type) {
        NodeType.RECT, NodeType.POLYGON, NodeType.STAR, NodeType.PATH, NodeType.BLOB, NodeType.TEXT -> true
        else -> false
    }

    fun radiiOf(node: SceneNode): Radii {
        val list = node.cornerRadii
        if (list != null && list.size >= 4) {
            return Radii(list[0], list[1], list[2], list[3]).coerceAtLeastZero()
        }
        val r = node.cornerRadius.coerceAtLeast(0f)
        return Radii(r, r, r, r)
    }

    private fun Radii.coerceAtLeastZero(): Radii =
        Radii(max(0f, tl), max(0f, tr), max(0f, br), max(0f, bl))

    /** Half the shorter edge: the largest radius a corner can take. */
    fun maxRadius(w: Float, h: Float): Float = max(0f, min(max(0f, w), max(0f, h)) / 2f)

    /**
     * Clamps every corner to half the shorter edge, then keeps adjacent corners on the
     * same edge from crossing (their sum must not exceed the edge length).
     */
    fun clampAll(r: Radii, w: Float, h: Float): Radii {
        val m = maxRadius(w, h)
        var tl = r.tl.coerceIn(0f, m)
        var tr = r.tr.coerceIn(0f, m)
        var br = r.br.coerceIn(0f, m)
        var bl = r.bl.coerceIn(0f, m)
        val ww = max(0.01f, w)
        val hh = max(0.01f, h)
        repeat(2) {
            // Top edge (TL + TR), right edge (TR + BR), bottom edge (BR + BL), left edge (BL + TL).
            var sum = tl + tr
            if (sum > ww) { val s = ww / sum; tl *= s; tr *= s }
            sum = tr + br
            if (sum > hh) { val s = hh / sum; tr *= s; br *= s }
            sum = br + bl
            if (sum > ww) { val s = ww / sum; br *= s; bl *= s }
            sum = bl + tl
            if (sum > hh) { val s = hh / sum; bl *= s; tl *= s }
        }
        return Radii(tl, tr, br, bl)
    }

    /** Applies one corner edit. With [link] on, all four corners take the value. */
    fun edit(base: Radii, index: Int, value: Float, link: Boolean, w: Float, h: Float): Radii {
        val v = value.coerceAtLeast(0f)
        val raw = if (link) Radii(v, v, v, v) else base.with(index, v)
        return clampAll(raw, w, h)
    }

    /** Applies a batch edit to every corner of the selection (used by the inspector slider and chips). */
    fun editAll(base: Radii, value: Float, link: Boolean, w: Float, h: Float): Radii =
        if (link) clampAll(Radii(value, value, value, value), w, h)
        else clampAll(Radii(value, value, value, value), w, h)

    /**
     * Cubic curve for one corner of a rect, clockwise from TL (0) to BL (3).
     * Returns null when the corner is sharp (radius 0).
     */
    fun cornerCurve(index: Int, w: Float, h: Float, radius: Float, mode: String): Cubic? {
        val r = radius.coerceAtLeast(0f)
        if (r <= 0.01f) return null
        val k = if (mode == MODE_SMOOTH) KAPPA_SMOOTH else KAPPA_ROUND
        val kk = k * r
        return when (index) {
            0 -> Cubic(0f, r, 0f, r - kk, r - kk, 0f, r, 0f) // TL: left edge -> top edge
            1 -> Cubic(w - r, 0f, w - r + kk, 0f, w, r - kk, w, r) // TR: top edge -> right edge
            2 -> Cubic(w, h - r, w, h - r + kk, w - r + kk, h, w - r, h) // BR: right edge -> bottom edge
            else -> Cubic(r, h, r - kk, h, 0f, h - r + kk, 0f, h - r) // BL: bottom edge -> left edge
        }
    }

    private fun id(prefix: String, k: Int) = "${prefix}_${k}"

    /** Rounded rect as a real path: two anchors per rounded corner with cubic handles. */
    fun roundRectAnchors(w: Float, h: Float, radii: Radii, mode: String = MODE_ROUND): List<PathAnchor> {
        val ww = max(1f, w)
        val hh = max(1f, h)
        val r = clampAll(radii, ww, hh)
        val out = ArrayList<PathAnchor>(9)
        for (i in 0 until 4) {
            val curve = cornerCurve(i, ww, hh, r[i], mode)
            if (curve == null) {
                val (cx, cy) = when (i) {
                    0 -> 0f to 0f
                    1 -> ww to 0f
                    2 -> ww to hh
                    else -> 0f to hh
                }
                out.add(PathAnchor(id("rc", i), cx, cy, cx, cy, cx, cy, AnchorMode.CORNER))
            } else {
                out.add(
                    PathAnchor(
                        id = id("rc", i * 2), x = curve.startX, y = curve.startY,
                        inX = curve.startX, inY = curve.startY,
                        outX = curve.c1x, outY = curve.c1y,
                        mode = AnchorMode.CORNER
                    )
                )
                out.add(
                    PathAnchor(
                        id = id("rc", i * 2 + 1), x = curve.endX, y = curve.endY,
                        inX = curve.c2x, inY = curve.c2y,
                        outX = curve.endX, outY = curve.endY,
                        mode = AnchorMode.CORNER
                    )
                )
            }
        }
        return out
    }

    /**
     * Rounds the sharp corners of a closed path. Each corner with straight incoming and
     * outgoing segments is replaced by the same two-anchor cubic curve used for rects.
     * Per-corner radii map to vertices in order (index mod 4). Open paths and anchors
     * with existing curve handles are left as they are.
     */
    fun roundedPathAnchors(
        anchors: List<PathAnchor>,
        closed: Boolean,
        radiusAt: (Int) -> Float,
        mode: String = MODE_ROUND
    ): List<PathAnchor> {
        if (!closed || anchors.size < 3) return anchors
        val n = anchors.size
        val out = ArrayList<PathAnchor>(n * 2)
        for (i in 0 until n) {
            val curr = anchors[i]
            val prev = anchors[(i - 1 + n) % n]
            val next = anchors[(i + 1) % n]
            val straightIn = VectorMath.isStraightSegment(prev, curr)
            val straightOut = VectorMath.isStraightSegment(curr, next)
            val vPrevX = prev.x - curr.x
            val vPrevY = prev.y - curr.y
            val vNextX = next.x - curr.x
            val vNextY = next.y - curr.y
            val lenPrev = hypot(vPrevX, vPrevY)
            val lenNext = hypot(vNextX, vNextY)
            val r = min(radiusAt(i).coerceAtLeast(0f), min(lenPrev, lenNext) * 0.5f)
            if (!straightIn || !straightOut || lenPrev < 0.5f || lenNext < 0.5f || r <= 0.01f) {
                out.add(curr)
                continue
            }
            val k = (if (mode == MODE_SMOOTH) KAPPA_SMOOTH else KAPPA_ROUND) * r
            val sx = curr.x + (vPrevX / lenPrev) * r
            val sy = curr.y + (vPrevY / lenPrev) * r
            val ex = curr.x + (vNextX / lenNext) * r
            val ey = curr.y + (vNextY / lenNext) * r
            // Handle controls sit along the edge towards the corner point.
            val c1x = sx + (curr.x - sx) / r * k
            val c1y = sy + (curr.y - sy) / r * k
            val c2x = ex + (curr.x - ex) / r * k
            val c2y = ey + (curr.y - ey) / r * k
            out.add(
                PathAnchor(
                    id = id("rp", i * 2), x = sx, y = sy,
                    inX = sx, inY = sy, outX = c1x, outY = c1y, mode = AnchorMode.CORNER
                )
            )
            out.add(
                PathAnchor(
                    id = id("rp", i * 2 + 1), x = ex, y = ey,
                    inX = c2x, inY = c2y, outX = ex, outY = ey, mode = AnchorMode.CORNER
                )
            )
        }
        return out
    }

    /** Small draggable corner dots, in node-local px, inset towards the centre. */
    fun cornerDots(w: Float, h: Float, zoom: Float, insetDp: Float = DOT_INSET_DP): List<Dot> {
        val z = max(0.05f, zoom)
        val d = insetDp / z
        val ix = min(d, max(0f, w) * 0.35f)
        val iy = min(d, max(0f, h) * 0.35f)
        return listOf(
            Dot(0, ix, iy),
            Dot(1, w - ix, iy),
            Dot(2, w - ix, h - iy),
            Dot(3, ix, h - iy)
        )
    }

    /**
     * Radius after dragging corner [index] by (dx, dy) world px. Moving the finger towards
     * the centre grows the radius; moving back towards the corner shrinks it.
     */
    fun dragRadius(startRadius: Float, index: Int, dx: Float, dy: Float): Float {
        val sx = if (index == 0 || index == 3) 1f else -1f
        val sy = if (index == 0 || index == 1) 1f else -1f
        return startRadius + (dx * sx + dy * sy) * 0.70710678f
    }

    /** True when a rounded corner would be visible (for renders that skip work at zero). */
    fun hasRadius(node: SceneNode): Boolean = node.type != NodeType.RECT && radiiOf(node).any

    /** Absolute check used by tests and hit code. */
    fun approx(a: Float, b: Float): Boolean = abs(a - b) < 0.01f
}
