package com.example.inkstudio.engine

import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.PathAnchor
import kotlin.math.abs
import kotlin.math.hypot

/** Three node kinds in the Direct Select editor, mapped onto the app's anchor modes. */
enum class PathNodeType(val label: String) {
    SHARP("Sharp"),
    SMOOTH("Smooth"),
    SMART("Smart");

    fun anchorMode(): AnchorMode = when (this) {
        SHARP -> AnchorMode.CORNER
        SMOOTH -> AnchorMode.SMOOTH
        SMART -> AnchorMode.SYMMETRIC
    }

    companion object {
        fun of(mode: AnchorMode): PathNodeType = when (mode) {
            AnchorMode.CORNER -> SHARP
            AnchorMode.SMOOTH -> SMOOTH
            AnchorMode.SYMMETRIC -> SMART
        }
    }
}

/** Two kinds of node delete: keep the curve geometry, or re-fit the neighbours. */
enum class NodeDeleteMode(val label: String) {
    KEEP_GEOMETRY("Delete anchor"),
    FIT_TO_CURVE("Fit curve delete")
}

object PathNodeOps {
    fun typeOf(anchor: PathAnchor): PathNodeType = PathNodeType.of(anchor.mode)

    /** Converts one node to Sharp (no handles), Smooth (aligned, own lengths) or Smart (equal handles). */
    fun convert(
        anchors: List<PathAnchor>,
        idx: Int,
        type: PathNodeType,
        closed: Boolean
    ): List<PathAnchor> {
        val n = anchors.size
        if (idx !in 0 until n) return anchors
        val a = anchors[idx]
        if (type == PathNodeType.SHARP) {
            return anchors.mapIndexed { i, p ->
                if (i == idx) p.copy(inX = p.x, inY = p.y, outX = p.x, outY = p.y, mode = AnchorMode.CORNER) else p
            }
        }
        val prev = anchors[(idx - 1 + n) % n]
        val next = anchors[(idx + 1) % n]
        val dx: Float
        val dy: Float
        val span: Float
        if (!closed && idx == 0) {
            dx = next.x - a.x; dy = next.y - a.y
            span = hypot(dx, dy)
        } else if (!closed && idx == n - 1) {
            dx = a.x - prev.x; dy = a.y - prev.y
            span = hypot(dx, dy)
        } else {
            dx = next.x - prev.x; dy = next.y - prev.y
            span = hypot(dx, dy)
        }
        val len = maxOf(1e-3f, span)
        val ux = dx / len
        val uy = dy / len
        val defaultLen = span * 0.24f
        val outLen = hypot(a.outX - a.x, a.outY - a.y).takeIf { it > 1f } ?: defaultLen
        val inLen = hypot(a.inX - a.x, a.inY - a.y).takeIf { it > 1f } ?: defaultLen
        val targetOut: Float
        val targetIn: Float
        if (type == PathNodeType.SMART) {
            val equal = defaultLen
            targetOut = equal
            targetIn = equal
        } else {
            targetOut = outLen
            targetIn = inLen
        }
        return anchors.mapIndexed { i, p ->
            if (i != idx) p else p.copy(
                inX = p.x - ux * targetIn,
                inY = p.y - uy * targetIn,
                outX = p.x + ux * targetOut,
                outY = p.y + uy * targetOut,
                mode = type.anchorMode()
            )
        }
    }

    /**
     * Deletes one node. [NodeDeleteMode.KEEP_GEOMETRY] removes it and leaves the
     * neighbours' handles as they are. [NodeDeleteMode.FIT_TO_CURVE] moves the
     * neighbouring handles toward the removed point so the new segment re-fits it.
     */
    fun delete(
        anchors: List<PathAnchor>,
        idx: Int,
        closed: Boolean,
        mode: NodeDeleteMode
    ): Pair<List<PathAnchor>, Boolean> {
        if (idx !in anchors.indices) return anchors to closed
        if (mode == NodeDeleteMode.KEEP_GEOMETRY) {
            return VectorMath.deleteAnchor(anchors, idx, closed)
        }
        val n = anchors.size
        val removed = anchors[idx]
        val prevOrig = anchors.getOrNull(idx - 1) ?: if (closed) anchors.lastOrNull() else null
        val nextOrig = anchors.getOrNull(idx + 1) ?: if (closed) anchors.firstOrNull() else null
        var out = anchors.toMutableList().apply { removeAt(idx) }
        val nextClosed = closed && out.size >= 3
        out = out.map { p ->
            if (prevOrig != null && p.id == prevOrig.id && p.id != removed.id) {
                p.copy(outX = p.x + (removed.x - p.x) * 0.5f, outY = p.y + (removed.y - p.y) * 0.5f)
            } else if (nextOrig != null && p.id == nextOrig.id && p.id != removed.id) {
                p.copy(inX = p.x + (removed.x - p.x) * 0.5f, inY = p.y + (removed.y - p.y) * 0.5f)
            } else p
        }.toMutableList()
        // A closed two-node path is not a closed shape.
        if (out.size < 2) return out.toList() to false
        return out.toList() to nextClosed
    }

    fun handlesPresent(anchor: PathAnchor): Boolean =
        abs(anchor.inX - anchor.x) > 1f || abs(anchor.inY - anchor.y) > 1f ||
            abs(anchor.outX - anchor.x) > 1f || abs(anchor.outY - anchor.y) > 1f
}
