package com.example.inkstudio.engine.touch

import kotlin.math.abs

/** Axis along which a spacing command lays items out. */
enum class SpacingAxis { HORIZONTAL, VERTICAL }

/** Equal gaps move the selected items; fixed step places them at one constant pitch. */
enum class SpacingMode { EQUAL_GAPS, FIXED_STEP }

/** Which side of the laid-out block stays where it was. */
enum class SpacingFrom { FIRST, LAST, CENTER }

/** Cross-axis alignment relative to the first item (START = left for H, top for V). */
enum class SpacingAlign { START, CENTER, END }

/** One item to space, as a bounding box in board coordinates. */
data class SpacingBox(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
) {
    val centerX: Float get() = x + width / 2f
    val centerY: Float get() = y + height / 2f
    val right: Float get() = x + width
    val bottom: Float get() = y + height
}

data class SpacingResult(
    val positions: Map<String, Pair<Float, Float>>,
    val gap: Float,
    val step: Float,
    val error: String? = null
) {
    val ok: Boolean get() = error == null
}

/** One copy of step and repeat: [column] and [row] in the grid and its offset from the original. */
data class StepRepeatCopy(val column: Int, val row: Int, val dx: Float, val dy: Float)

data class StepRepeatResult(
    val copies: List<StepRepeatCopy>,
    val error: String? = null,
    val capped: Boolean = false,
    val note: String? = null
) {
    val ok: Boolean get() = error == null
    val totalObjects: Int get() = copies.size + 1
}

/**
 * Pure spacing rules for the Even spacing and Step and repeat tools.
 *
 * SpacingBox is a bounding box, so shapes, text, groups and blocks all work the
 * same way: a rotated group is one box, and guides are never passed in.
 */
object SpacingMath {
    const val MAX_LIVE_COPIES = 200

    private const val ERR_SELECT_TWO = "Select 2 or more"
    private const val ERR_GAP_NEGATIVE = "Gap must be 0 or more"
    private const val ERR_ZERO_OFFSET = "Offset cannot be 0, 0"
    private const val ERR_COUNT = "Count must be 1 or more"

    /** Axis with the larger union span; ties and an empty list give HORIZONTAL. */
    fun defaultAxis(boxes: List<SpacingBox>): SpacingAxis {
        val u = unionBounds(boxes) ?: return SpacingAxis.HORIZONTAL
        return if ((u.right - u.left) >= (u.bottom - u.top)) SpacingAxis.HORIZONTAL else SpacingAxis.VERTICAL
    }

    fun unionBounds(boxes: List<SpacingBox>): TouchBounds? {
        if (boxes.isEmpty()) return null
        var left = Float.POSITIVE_INFINITY
        var top = Float.POSITIVE_INFINITY
        var right = Float.NEGATIVE_INFINITY
        var bottom = Float.NEGATIVE_INFINITY
        for (b in boxes) {
            if (b.x < left) left = b.x
            if (b.y < top) top = b.y
            if (b.right > right) right = b.right
            if (b.bottom > bottom) bottom = b.bottom
        }
        return TouchBounds(left, top, right, bottom)
    }

    /**
     * Puts the boxes at equal gaps (or a fixed step) along [axis], in the given
     * selection order. Sizes never change. See the enum docs for the anchor choice.
     */
    fun spaceEvenly(
        boxes: List<SpacingBox>,
        axis: SpacingAxis,
        gap: Float,
        mode: SpacingMode,
        from: SpacingFrom = SpacingFrom.FIRST,
        align: SpacingAlign = SpacingAlign.START
    ): SpacingResult {
        if (boxes.size < 2) return SpacingResult(emptyMap(), 0f, 0f, ERR_SELECT_TWO)
        if (gap < 0f || gap.isNaN()) return SpacingResult(emptyMap(), 0f, 0f, ERR_GAP_NEGATIVE)

        val horizontal = axis == SpacingAxis.HORIZONTAL
        fun lead(b: SpacingBox): Float = if (horizontal) b.x else b.y
        fun size(b: SpacingBox): Float = if (horizontal) b.width else b.height
        fun crossLead(b: SpacingBox): Float = if (horizontal) b.y else b.x
        fun crossSize(b: SpacingBox): Float = if (horizontal) b.height else b.width
        fun crossTrail(b: SpacingBox): Float = crossLead(b) + crossSize(b)

        val n = boxes.size
        val first = boxes.first()
        val firstSize = size(first)
        val union = unionBounds(boxes)!!
        val unionLead = if (horizontal) union.left else union.top
        val unionTrail = if (horizontal) union.right else union.bottom
        val unionCenter = (unionLead + unionTrail) / 2f

        var step = 0f
        val start: Float
        if (mode == SpacingMode.FIXED_STEP) {
            step = firstSize + gap
            val tailSize = size(boxes.last())
            val laidSpan = (n - 1) * step + tailSize
            start = when (from) {
                SpacingFrom.FIRST -> lead(first)
                // The last item keeps its own position.
                SpacingFrom.LAST -> lead(boxes.last()) - (n - 1) * step
                SpacingFrom.CENTER -> unionCenter - laidSpan / 2f
            }
        } else {
            var laidSpan = 0f
            for (b in boxes) laidSpan += size(b)
            laidSpan += gap * (n - 1)
            start = when (from) {
                SpacingFrom.FIRST -> lead(first)
                SpacingFrom.LAST -> lead(boxes.last()) + size(boxes.last()) - laidSpan
                SpacingFrom.CENTER -> unionCenter - laidSpan / 2f
            }
        }

        val firstCrossLead = crossLead(first)
        val firstCrossCenter = firstCrossLead + crossSize(first) / 2f
        val firstCrossTrail = crossTrail(first)

        val positions = HashMap<String, Pair<Float, Float>>(n)
        var cursor = start
        boxes.forEachIndexed { index, b ->
            val itemLead = if (mode == SpacingMode.FIXED_STEP) {
                start + index * step
            } else {
                val at = cursor
                cursor += size(b) + gap
                at
            }
            val cross = when (align) {
                SpacingAlign.START -> firstCrossLead
                SpacingAlign.CENTER -> firstCrossCenter - crossSize(b) / 2f
                SpacingAlign.END -> firstCrossTrail - crossSize(b)
            }
            positions[b.id] = if (horizontal) itemLead to cross else cross to itemLead
        }
        return SpacingResult(positions, gap, step, null)
    }

    /**
     * Copies [box] on a [countX] x [countY] grid (total counts, the original is
     * column 0 row 0). Copies are listed row by row, capped at [maxCopies].
     */
    fun stepAndRepeat(
        box: SpacingBox,
        dx: Float,
        dy: Float,
        countX: Int,
        countY: Int,
        maxCopies: Int = MAX_LIVE_COPIES
    ): StepRepeatResult {
        if (dx == 0f && dy == 0f) return StepRepeatResult(emptyList(), ERR_ZERO_OFFSET)
        if (countX < 1 || countY < 1) return StepRepeatResult(emptyList(), ERR_COUNT)
        val wanted = countX.toLong() * countY.toLong() - 1L
        if (wanted <= 0L) return StepRepeatResult(emptyList())
        val limit = maxCopies.coerceAtLeast(0)
        val capped = wanted > limit
        val copies = ArrayList<StepRepeatCopy>(minOf(wanted, limit.toLong()).toInt())
        for (row in 0 until countY) {
            for (col in 0 until countX) {
                if (col == 0 && row == 0) continue
                if (copies.size >= limit) break
                copies += StepRepeatCopy(col, row, col * dx, row * dy)
            }
            if (copies.size >= limit) break
        }
        val note = if (capped) "Limited to $limit live copies" else null
        return StepRepeatResult(copies, null, capped, note)
    }

    /**
     * Gaps from [moving] to the closest neighbour before and after it along [axis],
     * using only boxes that overlap it on the cross axis. A missing side is NaN;
     * null means there is no neighbour with cross-axis overlap at all.
     */
    fun nearestGaps(moving: SpacingBox, others: List<SpacingBox>, axis: SpacingAxis): Pair<Float, Float>? {
        val horizontal = axis == SpacingAxis.HORIZONTAL
        val movingLead = if (horizontal) moving.x else moving.y
        val movingTrail = if (horizontal) moving.right else moving.bottom
        val movingCrossStart = if (horizontal) moving.y else moving.x
        val movingCrossEnd = if (horizontal) moving.bottom else moving.right

        var beforeTrail = Float.NaN
        var afterLead = Float.NaN
        for (o in others) {
            if (o.id == moving.id) continue
            val oCrossStart = if (horizontal) o.y else o.x
            val oCrossEnd = if (horizontal) o.bottom else o.right
            // Strict cross-axis overlap: a shared edge or corner does not count.
            if (minOf(movingCrossEnd, oCrossEnd) <= maxOf(movingCrossStart, oCrossStart)) continue
            val oLead = if (horizontal) o.x else o.y
            val oTrail = if (horizontal) o.right else o.bottom
            if (oTrail <= movingLead) {
                if (beforeTrail.isNaN() || oTrail > beforeTrail) beforeTrail = oTrail
            } else if (oLead >= movingTrail) {
                if (afterLead.isNaN() || oLead < afterLead) afterLead = oLead
            }
        }
        if (beforeTrail.isNaN() && afterLead.isNaN()) return null
        val gapBefore = if (beforeTrail.isNaN()) Float.NaN else movingLead - beforeTrail
        val gapAfter = if (afterLead.isNaN()) Float.NaN else afterLead - movingTrail
        return gapBefore to gapAfter
    }

    /**
     * Delta to add to the moving box position along [axis] so the gap before it
     * equals the gap after it. Null when one side has no neighbour or the
     * correction is larger than [threshold].
     */
    fun snapGapDelta(
        moving: SpacingBox,
        others: List<SpacingBox>,
        axis: SpacingAxis,
        threshold: Float = 6f
    ): Float? {
        val gaps = nearestGaps(moving, others, axis) ?: return null
        val gapBefore = gaps.first
        val gapAfter = gaps.second
        if (gapBefore.isNaN() || gapAfter.isNaN()) return null
        val delta = (gapAfter - gapBefore) / 2f
        return if (abs(delta) <= threshold) delta else null
    }
}
