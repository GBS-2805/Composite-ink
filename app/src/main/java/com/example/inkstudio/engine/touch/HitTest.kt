package com.example.inkstudio.engine.touch

import kotlin.math.hypot
import kotlin.math.max

/** One object the finger hit test can look at. Points are anchors in the same space as [bounds]. */
data class HitNode(
    val id: String,
    val bounds: TouchBounds,
    val points: List<Pair<Float, Float>> = emptyList(),
    val isText: Boolean = false,
    val groupId: String? = null,
    /** Close the outline from the last anchor back to the first when it has 3+ points. */
    val closed: Boolean = false
)

/** A grab handle drawn in screen dp (corner, rotate knob, pin, ...). Every handle is a 48 dp target. */
data class HandleHit(val nodeId: String, val handle: String, val x: Float, val y: Float)

enum class HitKind { HANDLE, POINT, EDGE, NODE, EMPTY }

data class TouchHit(
    val kind: HitKind,
    val nodeId: String? = null,
    val pointIndex: Int? = null,
    val handle: String? = null,
    val distance: Float = Float.MAX_VALUE
)

/**
 * Finger hit testing for Phase 0.
 *
 * Rules:
 * - Handles of selected objects win first (48 dp target: radius [MIN_TOUCH_TARGET_DP] / 2).
 * - Then points and edges of selected objects, in the order of `selectedIds`.
 *   Points use [POINT_TOLERANCE_DP] radius, raised to 24 dp so the target is at
 *   least 48 dp wide. Edges use a [EDGE_TOLERANCE_DP] band around the segment.
 *   A point hit wins over an edge hit.
 * - Then the body of any object; the topmost object (last in `nodes`) wins.
 * - [HitKind.EMPTY] when nothing matched.
 *
 * All inputs are in the same coordinate space. When nodes are in world units
 * and the finger is in screen dp, pass `toleranceScale = 1f / zoom` so the dp
 * tolerances map into world units. With nodes already converted to screen dp,
 * leave `toleranceScale` at 1.
 */
object FingerHitTest {
    const val POINT_TOLERANCE_DP = 22f
    const val EDGE_TOLERANCE_DP = 16f
    const val MIN_TOUCH_TARGET_DP = 48f

    /** Effective point radius: at least 24 dp so every point target is 48 dp across. */
    fun pointRadius(scale: Float = 1f): Float = max(POINT_TOLERANCE_DP, MIN_TOUCH_TARGET_DP / 2f) * scale

    fun edgeTolerance(scale: Float = 1f): Float = EDGE_TOLERANCE_DP * scale

    fun handleRadius(scale: Float = 1f): Float = (MIN_TOUCH_TARGET_DP / 2f) * scale

    /** Shortest distance from (px, py) to the segment a-b. */
    fun distanceToSegment(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
        val vx = bx - ax
        val vy = by - ay
        val len2 = vx * vx + vy * vy
        if (len2 <= 1e-8f) return hypot(px - ax, py - ay)
        val t = (((px - ax) * vx + (py - ay) * vy) / len2).coerceIn(0f, 1f)
        return hypot(px - (ax + vx * t), py - (ay + vy * t))
    }

    fun hit(
        x: Float,
        y: Float,
        nodes: List<HitNode>,
        selectedIds: List<String>,
        handles: List<HandleHit> = emptyList(),
        toleranceScale: Float = 1f
    ): TouchHit {
        // 1. Handles of selected objects first. Nearest handle wins.
        val hr = handleRadius(toleranceScale)
        var bestHandle: HandleHit? = null
        var bestHandleDist = Float.MAX_VALUE
        for (h in handles) {
            val d = hypot(x - h.x, y - h.y)
            if (d <= hr && d < bestHandleDist) {
                bestHandle = h
                bestHandleDist = d
            }
        }
        if (bestHandle != null) {
            return TouchHit(HitKind.HANDLE, bestHandle.nodeId, handle = bestHandle.handle, distance = bestHandleDist)
        }

        // 2. Points and edges of selected objects, in selection order.
        val byId = nodes.associateBy { it.id }
        val pr = pointRadius(toleranceScale)
        val er = edgeTolerance(toleranceScale)
        var pointHit: TouchHit? = null
        var pointDist = Float.MAX_VALUE
        var edgeHit: TouchHit? = null
        var edgeDist = Float.MAX_VALUE
        for (id in selectedIds) {
            val n = byId[id] ?: continue
            for ((i, pt) in n.points.withIndex()) {
                val d = hypot(x - pt.first, y - pt.second)
                if (d <= pr && d < pointDist) {
                    pointDist = d
                    pointHit = TouchHit(HitKind.POINT, id, pointIndex = i, distance = d)
                }
            }
            val pts = n.points
            if (pts.size >= 2) {
                val segCount = if (pts.size >= 3 && n.closed) pts.size else pts.size - 1
                for (i in 0 until segCount) {
                    val a = pts[i]
                    val b = pts[(i + 1) % pts.size]
                    val d = distanceToSegment(x, y, a.first, a.second, b.first, b.second)
                    if (d <= er && d < edgeDist) {
                        edgeDist = d
                        edgeHit = TouchHit(HitKind.EDGE, id, distance = d)
                    }
                }
            }
        }
        if (pointHit != null) return pointHit
        if (edgeHit != null) return edgeHit

        // 3. Bodies of every object; topmost (last) wins.
        for (n in nodes.asReversed()) {
            if (n.bounds.contains(x, y)) {
                return TouchHit(HitKind.NODE, n.id, distance = 0f)
            }
        }
        return TouchHit(HitKind.EMPTY)
    }
}
