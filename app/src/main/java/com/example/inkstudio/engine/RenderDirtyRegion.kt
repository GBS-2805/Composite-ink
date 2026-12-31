package com.example.inkstudio.engine

import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Adapted from ThorVG, src/renderer/tvgRender.cpp (RenderDirtyRegion::init,
 * add, commit, subdivide) and src/renderer/tvgRender.h (RenderDirtyRegion,
 * PARTITIONING = 16), src/renderer/tvgCanvas.h (dirtyRegions).
 *
 * Copyright (c) 2020 - 2024 the ThorVG project. All rights reserved.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING
 * FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS
 * IN THE SOFTWARE.
 */

/** Integer dirty rectangle; the right and bottom edges are exclusive. */
data class DirtyRect(val x: Int, val y: Int, val width: Int, val height: Int) {
    val right: Int get() = x + width
    val bottom: Int get() = y + height
    val isEmpty: Boolean get() = width <= 0 || height <= 0

    fun contains(other: DirtyRect): Boolean =
        other.x >= x && other.y >= y && other.right <= right && other.bottom <= bottom

    fun intersects(other: DirtyRect): Boolean =
        x < other.right && other.x < right && y < other.bottom && other.y < bottom

    fun intersect(other: DirtyRect): DirtyRect? {
        val l = max(x, other.x)
        val t = max(y, other.y)
        val r = min(right, other.right)
        val b = min(bottom, other.bottom)
        if (r <= l || b <= t) return null
        return DirtyRect(l, t, r - l, b - t)
    }
}

/**
 * Coarse grid of dirty rectangles. Workers add rectangles under a lock. Like
 * ThorVG's RenderDirtyRegion with PARTITIONING = 16, the target is split into
 * sqrt(partitioning) by sqrt(partitioning) cells (4 x 4 by default). [commit]
 * merges all buckets and returns the non-overlapping rectangles a host must
 * redraw through [dirtyRegions].
 */
class RenderDirtyRegion(
    val width: Int,
    val height: Int,
    val partitioning: Int = PARTITIONING
) {
    private val cols: Int
    private val rows: Int
    private val cellW: Int
    private val cellH: Int
    private val buckets: Array<ArrayList<DirtyRect>>
    private val lock = Any()
    @Volatile
    private var lastMerged: List<DirtyRect> = emptyList()

    init {
        require(partitioning > 0) { "partitioning must be positive" }
        val count = max(1, sqrt(partitioning.toDouble()).toInt())
        cols = count
        rows = count
        cellW = max(1, (max(1, width) + cols - 1) / cols)
        cellH = max(1, (max(1, height) + rows - 1) / rows)
        buckets = Array(cols * rows) { ArrayList<DirtyRect>() }
    }

    /** Adds a dirty rectangle, clipped to the target and recorded in every grid cell it touches. */
    fun add(rect: DirtyRect) {
        val clipped = rect.intersect(DirtyRect(0, 0, width, height)) ?: return
        val c0 = (clipped.x / cellW).coerceIn(0, cols - 1)
        val c1 = ((clipped.right - 1) / cellW).coerceIn(0, cols - 1)
        val r0 = (clipped.y / cellH).coerceIn(0, rows - 1)
        val r1 = ((clipped.bottom - 1) / cellH).coerceIn(0, rows - 1)
        synchronized(lock) {
            for (row in r0..r1) {
                for (col in c0..c1) {
                    buckets[row * cols + col].add(clipped)
                }
            }
        }
    }

    /** Adds the old and new boxes of a changed thing, as ThorVG's add(prev, cur) does. */
    fun add(previous: DirtyRect, current: DirtyRect) {
        add(previous)
        add(current)
    }

    /** Merges all buckets, stores the result and returns it. */
    fun commit(): List<DirtyRect> {
        val all = ArrayList<DirtyRect>()
        synchronized(lock) {
            buckets.forEach { all.addAll(it) }
            buckets.forEach { it.clear() }
        }
        val merged = merge(all)
        lastMerged = merged
        return merged
    }

    /** Last committed merged list, or an empty list before the first commit. */
    fun merged(): List<DirtyRect> = lastMerged

    val dirtyRegions: List<DirtyRect> get() = merged()

    fun clear() {
        synchronized(lock) { buckets.forEach { it.clear() } }
        lastMerged = emptyList()
    }

    companion object {
        const val PARTITIONING = 16

        /** Sweep-line merge: drop contained rectangles, join row/column neighbours, split crossings. */
        fun merge(input: List<DirtyRect>): List<DirtyRect> {
            val list = input.filter { !it.isEmpty }.toMutableList()
            var changed = true
            while (changed) {
                changed = false
                // Drop rectangles contained in another one.
                outer@ for (i in list.indices) {
                    for (j in list.indices) {
                        if (i != j && list[j].contains(list[i]) &&
                            !(list[j] == list[i] && j > i)
                        ) {
                            list.removeAt(i)
                            changed = true
                            break@outer
                        }
                    }
                }
                if (changed) continue
                // Join same-row or same-column neighbours.
                outer2@ for (i in list.indices) {
                    for (j in i + 1 until list.size) {
                        val a = list[i]
                        val b = list[j]
                        if (a.y == b.y && a.height == b.height &&
                            (a.x <= b.right && b.x <= a.right)
                        ) {
                            val l = min(a.x, b.x)
                            val r = max(a.right, b.right)
                            list[i] = DirtyRect(l, a.y, r - l, a.height)
                            list.removeAt(j)
                            changed = true
                            break@outer2
                        }
                        if (a.x == b.x && a.width == b.width &&
                            (a.y <= b.bottom && b.y <= a.bottom)
                        ) {
                            val t = min(a.y, b.y)
                            val bt = max(a.bottom, b.bottom)
                            list[i] = DirtyRect(a.x, t, a.width, bt - t)
                            list.removeAt(j)
                            changed = true
                            break@outer2
                        }
                    }
                }
                if (changed) continue
                // Split intersecting rectangles so the result has no overlaps.
                outer3@ for (i in list.indices) {
                    for (j in i + 1 until list.size) {
                        val a = list[i]
                        val b = list[j]
                        if (!a.intersects(b)) continue
                        val pieces = subtract(b, a)
                        list.removeAt(j)
                        list.addAll(pieces)
                        changed = true
                        break@outer3
                    }
                }
            }
            return list.sortedWith(compareBy<DirtyRect> { it.y }.thenBy { it.x })
        }

        /** Returns [r] with [cut] removed, as up to four rectangles. */
        private fun subtract(r: DirtyRect, cut: DirtyRect): List<DirtyRect> {
            return subtractImpl(r, cut)
        }

        private fun subtractImpl(r: DirtyRect, cut: DirtyRect): List<DirtyRect> {
            val out = ArrayList<DirtyRect>(4)
            if (!r.intersects(cut)) return listOf(r)
            if (r.y < cut.y) out.add(DirtyRect(r.x, r.y, r.width, cut.y - r.y))
            if (r.bottom > cut.bottom) out.add(DirtyRect(r.x, cut.bottom, r.width, r.bottom - cut.bottom))
            val midTop = max(r.y, cut.y)
            val midBottom = min(r.bottom, cut.bottom)
            if (midBottom > midTop) {
                if (r.x < cut.x) out.add(DirtyRect(r.x, midTop, cut.x - r.x, midBottom - midTop))
                if (r.right > cut.right) out.add(DirtyRect(cut.right, midTop, r.right - cut.right, midBottom - midTop))
            }
            return out
        }
    }
}

/**
 * One frame of damage for a target of [width] x [height] pixels. The first frame
 * and any change that cannot be bounded mark the whole target dirty. [add] only
 * stores rectangles clipped to the target bounds; [commit] returns the merged,
 * non-overlapping list.
 */
class FrameDirtyTracker(
    width: Int,
    height: Int,
    private val partitioning: Int = RenderDirtyRegion.PARTITIONING
) {
    private var width: Int = max(1, width)
    private var height: Int = max(1, height)
    private var region = RenderDirtyRegion(this.width, this.height, partitioning)
    private var fullDirty = true
    private var committed: List<DirtyRect> = listOf(DirtyRect(0, 0, this.width, this.height))

    /** True when the last committed frame covered the whole target. */
    var lastWasFull: Boolean = true
        private set

    /** Starts a frame; a size change marks the whole target dirty. */
    fun beginFrame(width: Int, height: Int) {
        val w = max(1, width)
        val h = max(1, height)
        if (w != this.width || h != this.height) {
            this.width = w
            this.height = h
            region = RenderDirtyRegion(w, h, partitioning)
            fullDirty = true
        }
    }

    /** Adds a dirty rectangle, clipped to the target bounds. Ignored while the frame is full. */
    fun add(rect: DirtyRect) {
        if (fullDirty || rect.isEmpty) return
        region.add(rect)
    }

    /** Adds a float rectangle; a non-finite or empty rectangle marks the whole target dirty. */
    fun add(x: Float, y: Float, width: Float, height: Float) {
        if (!x.isFinite() || !y.isFinite() || !width.isFinite() || !height.isFinite()) {
            markFull()
            return
        }
        if (width <= 0f || height <= 0f) return
        val l = floor(x.toDouble()).toInt()
        val t = floor(y.toDouble()).toInt()
        val r = ceil((x + width).toDouble()).toInt()
        val b = ceil((y + height).toDouble()).toInt()
        add(DirtyRect(l, t, r - l, b - t))
    }

    /** Marks the whole target dirty. */
    fun markFull() {
        fullDirty = true
        region.clear()
    }

    /** Commits the frame and returns its merged damage. */
    fun commit(): List<DirtyRect> {
        val out = if (fullDirty) {
            listOf(DirtyRect(0, 0, width, height))
        } else {
            region.commit()
        }
        lastWasFull = fullDirty
        committed = out
        fullDirty = false
        return out
    }

    /** Damage returned by the last [commit]. */
    val damage: List<DirtyRect> get() = committed
}

/**
 * Tracks scene changes between frames for the live canvas. A move or edit of a
 * simple vector node is bounded to its old and new screen rectangles. Any other
 * change (UI state, viewport, motion, text or complex effects) marks the whole
 * canvas dirty.
 */
class SceneFrameDamageTracker(
    partitioning: Int = RenderDirtyRegion.PARTITIONING
) {
    private val frame = FrameDirtyTracker(1, 1, partitioning)
    private var hasFrame = false
    private var lastWidth = 1
    private var lastHeight = 1
    private var lastSignature: Any? = null
    private var lastNodes: List<SceneNode> = emptyList()
    private var lastSceneNonce: Int? = null
    private var lastElementNonces: Map<String, Int> = emptyMap()
    private var lastBounded = true

    fun compute(
        width: Int,
        height: Int,
        signature: Any?,
        nodes: List<SceneNode>,
        bounded: Boolean = true,
        screenPadding: Float = 0f,
        worldToScreen: (Float, Float) -> Pair<Float, Float>,
        /** Scene nonce: a change with no visible node diff marks the whole target dirty. */
        sceneNonce: Int? = null,
        /** Element nonces: a changed nonce marks that element dirty even when its fields match. */
        elementNonces: Map<String, Int> = emptyMap()
    ): List<DirtyRect> {
        val w = max(1, width)
        val h = max(1, height)

        frame.beginFrame(w, h)
        // Any scene update can affect content outside the node boxes (tokens,
        // artboard background, chrome), so it always marks the full target.
        val sceneChanged = sceneNonce != null && lastSceneNonce != null &&
            sceneNonce != lastSceneNonce
        val baseFull = !hasFrame || w != lastWidth || h != lastHeight || !bounded ||
            signature != lastSignature || sceneChanged
        // The order scan is only needed when the frame is not already full; panning
        // and zooming used to walk every layer id on every frame.
        val sameOrder = baseFull || (nodes.size == lastNodes.size && nodes.indices.all { nodes[it].id == lastNodes[it].id })
        val full = baseFull || !sameOrder
        if (full) {
            frame.markFull()
        } else {
            for (i in nodes.indices) {
                val old = lastNodes[i]
                val cur = nodes[i]
                val oldElementNonce = lastElementNonces[old.id]
                val curElementNonce = elementNonces[cur.id]
                val elementChanged = oldElementNonce != curElementNonce
                // Same instance with the same nonce: nothing changed. Avoid the deep
                // equals() walk of the node (it includes every path anchor).
                if (old === cur && !elementChanged) continue
                if (!elementChanged && old == cur) continue
                if (!isBounded(old) || !isBounded(cur)) {
                    frame.markFull()
                    break
                }
                addBounds(old, screenPadding, worldToScreen)
                addBounds(cur, screenPadding, worldToScreen)
            }
        }
        val damage = frame.commit()
        hasFrame = true
        lastWidth = w
        lastHeight = h
        lastSignature = signature
        lastNodes = nodes
        lastSceneNonce = sceneNonce ?: lastSceneNonce
        lastElementNonces = elementNonces
        lastBounded = bounded
        return damage
    }

    private fun isBounded(node: SceneNode): Boolean {
        val simpleType = node.type in setOf(
            NodeType.RECT, NodeType.ELLIPSE, NodeType.LINE,
            NodeType.POLYGON, NodeType.STAR, NodeType.PATH, NodeType.BLOB
        )
        return simpleType && node.shadowBlur <= 0f &&
            node.fx?.isActive != true && node.clip == null &&
            node.effects.isEmpty() && node.htmlBlockId.isNullOrBlank() &&
            node.pieceClip == null && node.blendMode == BlendModeType.NORMAL
    }

    private fun addBounds(
        node: SceneNode,
        screenPadding: Float,
        worldToScreen: (Float, Float) -> Pair<Float, Float>
    ) {
        val w = max(2f, node.width)
        val h = max(2f, node.height)
        val pad = max(0f, node.strokeWidth) + 2f
        val cx = node.x + w / 2f
        val cy = node.y + h / 2f
        val rad = Math.toRadians(node.rotation.toDouble())
        val cs = cos(rad).toFloat()
        val sn = sin(rad).toFloat()
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        val corners = arrayOf(-pad to -pad, (w + pad) to -pad, (w + pad) to (h + pad), -pad to (h + pad))
        for ((lx, ly) in corners) {
            val dx = (lx - w / 2f) * node.scaleX
            val dy = (ly - h / 2f) * node.scaleY
            val rx = cx + dx * cs - dy * sn
            val ry = cy + dx * sn + dy * cs
            val (sx, sy) = worldToScreen(rx, ry)
            minX = min(minX, sx)
            minY = min(minY, sy)
            maxX = max(maxX, sx)
            maxY = max(maxY, sy)
        }
        val screenPad = max(0f, screenPadding)
        val left = floor((minX - screenPad).toDouble()).toInt()
        val top = floor((minY - screenPad).toDouble()).toInt()
        val right = ceil((maxX + screenPad).toDouble()).toInt()
        val bottom = ceil((maxY + screenPad).toDouble()).toInt()
        frame.add(DirtyRect(left, top, right - left, bottom - top))
    }
}
