package com.example.inkstudio.engine.touch

import com.example.inkstudio.model.SmartGuide
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** What made a smart-guide line: each kind draws with its own line style. */
enum class MatchKind(val label: String) {
    EDGE("Edge"),
    CENTRE("Centre"),
    GAP("Gap"),
    EQUAL_GAP("Equal gap"),
    GRID("Grid"),
    GUIDE("Guide"),
    ARTBOARD("Board")
}

/**
 * Full smart guides and snapping (Phase C). Pure maths: candidate collection,
 * drag / resize / draw snapping and equal-gap detection. The renderer draws the
 * returned [SmartGuide] list; the id prefix picks the line style:
 * sg-edge, sg-centre, sg-gap, sg-equal, sg-grid, sg-guide, sg-artboard.
 */
object SmartGuides {
    const val FINGER_SNAP_DP = 8f
    /** Candidate search only looks at other objects inside this many screens around the view. */
    const val NEAR_SCREENS = 1.5f
    /** Sanity caps so a busy board never builds a huge candidate list. */
    const val MAX_OTHERS = 24
    const val MAX_CANDIDATES = 160

    val GUIDE_ID_EDGE = "sg-edge"
    val GUIDE_ID_CENTRE = "sg-centre"
    val GUIDE_ID_GAP = "sg-gap"
    val GUIDE_ID_EQUAL = "sg-equal"
    val GUIDE_ID_GRID = "sg-grid"
    val GUIDE_ID_GUIDE = "sg-guide"
    val GUIDE_ID_ARTBOARD = "sg-artboard"

    /** Visible world rectangle of the canvas, used for the near-finger filter. */
    data class SnapView(val left: Float, val top: Float, val right: Float, val bottom: Float) {
        val width: Float get() = right - left
        val height: Float get() = bottom - top
        fun expanded(factor: Float): SnapView {
            val cx = (left + right) / 2f
            val cy = (top + bottom) / 2f
            val hw = width * factor / 2f
            val hh = height * factor / 2f
            return SnapView(cx - hw, cy - hh, cx + hw, cy + hh)
        }
    }

    /**
     * One alignment line in world coordinates. [isVertical] true means a vertical
     * line at x = [position] spanning y from [start] to [end]. A candidate with
     * [centreOnly] true only catches the moving box's centre (other centres, the
     * board centre); the others catch any edge (and the centre).
     */
    data class SnapCandidate(
        val isVertical: Boolean,
        val position: Float,
        val kind: MatchKind,
        val start: Float,
        val end: Float,
        val centreOnly: Boolean = false
    )

    data class Match(val candidate: SnapCandidate, val delta: Float, val kind: MatchKind)

    data class MoveOutcome(
        val dx: Float,
        val dy: Float,
        val guides: List<SmartGuide>,
        val label: String?,
        val caughtX: Boolean,
        val caughtY: Boolean
    )

    data class PointOutcome(val x: Float, val y: Float, val guides: List<SmartGuide>, val label: String?)

    data class ResizeOutcome(val dx: Float, val dy: Float, val guides: List<SmartGuide>)

    data class GapOutcome(val delta: Float, val guides: List<SmartGuide>, val label: String)

    private fun fmt(v: Float): String {
        val r = v.roundToInt()
        return if (abs(v - r) < 0.05f) r.toString() else String.format(Locale.US, "%.1f", v)
    }

    private fun guideId(kind: MatchKind): String = when (kind) {
        MatchKind.EDGE -> GUIDE_ID_EDGE
        MatchKind.CENTRE -> GUIDE_ID_CENTRE
        MatchKind.GAP -> GUIDE_ID_GAP
        MatchKind.EQUAL_GAP -> GUIDE_ID_EQUAL
        MatchKind.GRID -> GUIDE_ID_GRID
        MatchKind.GUIDE -> GUIDE_ID_GUIDE
        MatchKind.ARTBOARD -> GUIDE_ID_ARTBOARD
    }

    // ---- Candidate collection ----

    /** True when [box] is inside [view] widened to [factor] screens (around the view centre). */
    fun nearView(box: SpacingBox, view: SnapView?, factor: Float = NEAR_SCREENS): Boolean {
        if (view == null) return true
        val v = view.expanded(factor)
        return box.right >= v.left && box.x <= v.right && box.bottom >= v.top && box.y <= v.bottom
    }

    /**
     * Collects alignment candidates for [moving]: board edges and centre, guides,
     * grid lines (when [includeGrid]) and the edges and centres of [others] that
     * sit near the finger ([view] widened to 1.5 screens, nearest first, capped at
     * [maxOthers]). [moving] is never a candidate against itself.
     */
    fun collectCandidates(
        boardX: Float,
        boardY: Float,
        boardW: Float,
        boardH: Float,
        moving: SpacingBox,
        others: List<SpacingBox> = emptyList(),
        guides: List<EditorGuide> = emptyList(),
        logo: LogoGridSettings? = null,
        includeGrid: Boolean = false,
        includeSmart: Boolean = true,
        view: SnapView? = null,
        maxOthers: Int = MAX_OTHERS,
        maxCandidates: Int = MAX_CANDIDATES
    ): List<SnapCandidate> {
        if (!includeSmart && !includeGrid) return emptyList()
        val out = ArrayList<SnapCandidate>(48)
        val bLeft = boardX
        val bRight = boardX + boardW
        val bTop = boardY
        val bBottom = boardY + boardH

        if (includeSmart) {
            val vTop = min(bTop, moving.y)
            val vBottom = max(bBottom, moving.bottom)
            val hLeft = min(bLeft, moving.x)
            val hRight = max(bRight, moving.right)
            // Board edges and centre.
            out += SnapCandidate(true, bLeft, MatchKind.ARTBOARD, vTop, vBottom)
            out += SnapCandidate(true, bLeft + boardW / 2f, MatchKind.ARTBOARD, vTop, vBottom, centreOnly = true)
            out += SnapCandidate(true, bRight, MatchKind.ARTBOARD, vTop, vBottom)
            out += SnapCandidate(false, bTop, MatchKind.ARTBOARD, hLeft, hRight)
            out += SnapCandidate(false, bTop + boardH / 2f, MatchKind.ARTBOARD, hLeft, hRight, centreOnly = true)
            out += SnapCandidate(false, bBottom, MatchKind.ARTBOARD, hLeft, hRight)

            // Phase 0 guides: straight axis-aligned line guides (angled ones pull separately).
            for (g in guides) {
                if (g.kind != GuideKind.LINE) continue
                val x1 = boardX + g.x
                val y1 = boardY + g.y
                val x2 = boardX + g.x2
                val y2 = boardY + g.y2
                if (abs(x2 - x1) <= 0.01f && abs(y2 - y1) > 0.01f) {
                    out += SnapCandidate(
                        true, x1, MatchKind.GUIDE,
                        min(min(y1, y2), moving.y), max(max(y1, y2), moving.bottom)
                    )
                } else if (abs(y2 - y1) <= 0.01f && abs(x2 - x1) > 0.01f) {
                    out += SnapCandidate(
                        false, y1, MatchKind.GUIDE,
                        min(min(x1, x2), moving.x), max(max(x1, x2), moving.right)
                    )
                }
            }
        }

        if (includeGrid && logo != null && logo.visible && !logo.hidden && logo.squareOn) {
            for (line in LogoGridMath.squareLines(boardW, boardH, logo)) {
                if (out.size >= maxCandidates) break
                if (line.isVertical) {
                    out += SnapCandidate(true, boardX + line.position, MatchKind.GRID, boardY + line.start, boardY + line.end)
                } else {
                    out += SnapCandidate(false, boardY + line.position, MatchKind.GRID, boardX + line.start, boardX + line.end)
                }
            }
        }

        if (includeSmart) {
            val movingIds = setOf(moving.id)
            val near = others.asSequence()
                .filter { it.id !in movingIds && it.width > 0f && it.height > 0f && nearView(it, view) }
                .sortedBy { hypot(it.centerX - moving.centerX, it.centerY - moving.centerY) }
                .take(maxOthers)
                .toList()
            for (o in near) {
                if (out.size + 6 > maxCandidates) break
                val top = min(moving.y, o.y)
                val bottom = max(moving.bottom, o.bottom)
                val left = min(moving.x, o.x)
                val right = max(moving.right, o.right)
                out += SnapCandidate(true, o.x, MatchKind.EDGE, top, bottom)
                out += SnapCandidate(true, o.centerX, MatchKind.CENTRE, top, bottom, centreOnly = true)
                out += SnapCandidate(true, o.right, MatchKind.EDGE, top, bottom)
                out += SnapCandidate(false, o.y, MatchKind.EDGE, left, right)
                out += SnapCandidate(false, o.centerY, MatchKind.CENTRE, left, right, centreOnly = true)
                out += SnapCandidate(false, o.bottom, MatchKind.EDGE, left, right)
            }
        }
        return if (out.size > maxCandidates) ArrayList(out.subList(0, maxCandidates)) else out
    }

    // ---- Matching ----

    private fun bestMatch(
        box: SpacingBox,
        candidates: List<SnapCandidate>,
        vertical: Boolean,
        threshold: Float,
        edgeOnly: Boolean
    ): Match? {
        val minVal = if (vertical) box.x else box.y
        val size = if (vertical) box.width else box.height
        val centre = minVal + size / 2f
        var best: Match? = null
        for (c in candidates) {
            if (c.isVertical != vertical) continue
            if (c.centreOnly) {
                if (edgeOnly) continue
                val d = c.position - centre
                if (abs(d) <= threshold && better(abs(d), best)) {
                    best = Match(c, d, MatchKind.CENTRE)
                }
                continue
            }
            val dMin = c.position - minVal
            if (abs(dMin) <= threshold && better(abs(dMin), best)) {
                best = Match(c, dMin, if (c.kind == MatchKind.CENTRE) MatchKind.CENTRE else c.kind)
            }
            val dMax = c.position - (minVal + size)
            if (abs(dMax) <= threshold && better(abs(dMax), best)) {
                best = Match(c, dMax, if (c.kind == MatchKind.CENTRE) MatchKind.CENTRE else c.kind)
            }
            if (!edgeOnly) {
                val dCentre = c.position - centre
                if (abs(dCentre) <= threshold && betterCentre(abs(dCentre), best)) {
                    best = Match(c, dCentre, if (c.kind == MatchKind.GRID) MatchKind.GRID else MatchKind.CENTRE)
                }
            }
        }
        return best
    }

    /** Closer wins; on an exact tie an edge-type candidate beats a centre-only one. */
    private fun better(dist: Float, best: Match?): Boolean {
        if (best == null) return true
        if (dist < abs(best.delta) - 1e-4f) return true
        return abs(dist - abs(best.delta)) <= 1e-4f && best.candidate.centreOnly
    }

    /** Centre-anchor matches lose ties to edge-anchor matches, so a real edge is preferred. */
    private fun betterCentre(dist: Float, best: Match?): Boolean {
        if (best == null) return true
        if (dist < abs(best.delta) - 1e-4f) return true
        if (abs(dist - abs(best.delta)) <= 1e-4f) return false
        return false
    }

    private fun guideFor(m: Match, moving: SpacingBox, vertical: Boolean): SmartGuide {
        val c = m.candidate
        val start: Float
        val end: Float
        if (vertical) {
            start = min(c.start, moving.y) - 10f
            end = max(c.end, moving.bottom) + 10f
        } else {
            start = min(c.start, moving.x) - 10f
            end = max(c.end, moving.right) + 10f
        }
        return SmartGuide(guideId(m.kind), vertical, c.position, start, end, "${m.kind.label} ${fmt(abs(m.delta))}")
    }

    // ---- Equal spacing (shared with the spacing tool: SpacingMath.nearestGaps) ----

    private fun gapGuide(moving: SpacingBox, horizontal: Boolean, gap: Float): SmartGuide? {
        if (gap.isNaN() || gap < 0f) return null
        return if (horizontal) {
            SmartGuide(GUIDE_ID_GAP, false, moving.centerY, moving.x - gap, moving.x, fmt(gap))
        } else {
            SmartGuide(GUIDE_ID_GAP, true, moving.centerX, moving.y - gap, moving.y, fmt(gap))
        }
    }

    private fun afterGapGuide(moving: SpacingBox, horizontal: Boolean, gap: Float): SmartGuide? {
        if (gap.isNaN() || gap < 0f) return null
        return if (horizontal) {
            SmartGuide(GUIDE_ID_GAP, false, moving.centerY, moving.right, moving.right + gap, fmt(gap))
        } else {
            SmartGuide(GUIDE_ID_GAP, true, moving.centerX, moving.bottom, moving.bottom + gap, fmt(gap))
        }
    }

    private fun equalBracket(moving: SpacingBox, horizontal: Boolean, from: Float, to: Float): SmartGuide {
        // A bracket along the drag axis: horizontal gaps run along x at the box's centre y.
        return if (horizontal) {
            SmartGuide(GUIDE_ID_EQUAL, false, moving.centerY, from, to, null)
        } else {
            SmartGuide(GUIDE_ID_EQUAL, true, moving.centerX, from, to, null)
        }
    }

    /**
     * Equal-gap matches for [moving] on [axis], using [SpacingMath.nearestGaps]:
     *  - the gap before equals the gap after (snap half the difference), and
     *  - the gap to its nearest neighbour equals the gap of a neighbour pair
     *    elsewhere on the board (snap that gap exactly).
     * Null when neither applies within [threshold].
     */
    fun gapMatches(
        moving: SpacingBox,
        others: List<SpacingBox>,
        axis: SpacingAxis,
        threshold: Float = FINGER_SNAP_DP
    ): GapOutcome? {
        val horizontal = axis == SpacingAxis.HORIZONTAL
        val gaps = SpacingMath.nearestGaps(moving, others, axis) ?: return null
        val before = gaps.first
        val after = gaps.second

        // Case 1: sits between two neighbours at the same gap.
        if (!before.isNaN() && !after.isNaN() && abs(after - before) <= threshold) {
            val delta = (after - before) / 2f
            val gap = (before + after) / 2f
            val fixed = if (horizontal) moving.copy(x = moving.x + delta) else moving.copy(y = moving.y + delta)
            val g = ArrayList<SmartGuide>(3)
            gapGuide(fixed, horizontal, gap)?.let { g += it }
            afterGapGuide(fixed, horizontal, gap)?.let { g += it }
            val from = if (horizontal) fixed.x - gap else fixed.y - gap
            val to = if (horizontal) fixed.right + gap else fixed.bottom + gap
            g += equalBracket(fixed, horizontal, from, to)
            return GapOutcome(delta, g, "= ${fmt(gap)}")
        }

        // Case 2: same gap as a neighbour pair elsewhere.
        val useAfter = !after.isNaN()
        val sideGap = if (useAfter) after else before
        if (sideGap.isNaN()) return null
        val sorted = others.filter { it.id != moving.id }.sortedBy { if (horizontal) it.x else it.y }
        var bestPairGap = Float.NaN
        var bestDiff = threshold
        var pairStart = 0f
        var pairEnd = 0f
        for (i in 0 until sorted.size - 1) {
            val a = sorted[i]
            val b = sorted[i + 1]
            if (horizontal) {
                if (min(a.bottom, b.bottom) <= max(a.y, b.y)) continue
            } else {
                if (min(a.right, b.right) <= max(a.x, b.x)) continue
            }
            val g = if (horizontal) b.x - a.right else b.y - a.bottom
            if (g < 0f) continue
            val d = abs(g - sideGap)
            if (d <= bestDiff) {
                bestDiff = d
                bestPairGap = g
                pairStart = if (horizontal) a.right else a.bottom
                pairEnd = if (horizontal) b.x else b.y
            }
        }
        if (bestPairGap.isNaN()) return null
        val delta = if (useAfter) bestPairGap - after else bestPairGap - before
        val fixed = if (horizontal) moving.copy(x = moving.x + delta) else moving.copy(y = moving.y + delta)
        val g = ArrayList<SmartGuide>(3)
        if (useAfter) {
            afterGapGuide(fixed, horizontal, bestPairGap)?.let { g += it }
            g += equalBracket(fixed, horizontal, pairStart, pairEnd)
            val movingFrom = if (horizontal) fixed.right else fixed.bottom
            val movingTo = if (horizontal) fixed.right + bestPairGap else fixed.bottom + bestPairGap
            // Same style bracket over the moving object's own gap.
            g += equalBracket(fixed, horizontal, movingFrom, movingTo)
        } else {
            gapGuide(fixed, horizontal, bestPairGap)?.let { g += it }
            g += equalBracket(fixed, horizontal, pairStart, pairEnd)
            val movingFrom = if (horizontal) fixed.x - bestPairGap else fixed.y - bestPairGap
            val movingTo = if (horizontal) fixed.x else fixed.y
            g += equalBracket(fixed, horizontal, movingFrom, movingTo)
        }
        return GapOutcome(delta, g, "= ${fmt(bestPairGap)}")
    }

    // ---- Angled line guides (45 degrees, free angle) ----

    private data class Angled(val dx: Float, val dy: Float, val guide: SmartGuide)

    private fun angledPull(
        box: SpacingBox,
        guides: List<EditorGuide>,
        boardX: Float,
        boardY: Float,
        threshold: Float
    ): Angled? {
        var best: Angled? = null
        var bestDist = threshold
        for (g in guides) {
            if (g.kind != GuideKind.LINE) continue
            val x1 = boardX + g.x
            val y1 = boardY + g.y
            val x2 = boardX + g.x2
            val y2 = boardY + g.y2
            val ux = x2 - x1
            val uy = y2 - y1
            if (abs(ux) <= 0.01f || abs(uy) <= 0.01f) continue // axis-aligned handled as candidates
            val len2 = ux * ux + uy * uy
            if (len2 <= 1e-4f) continue
            val t = ((box.centerX - x1) * ux + (box.centerY - y1) * uy) / len2
            val px = x1 + t * ux
            val py = y1 + t * uy
            val dist = hypot(px - box.centerX, py - box.centerY)
            if (dist <= bestDist) {
                bestDist = dist
                val inv = 1f / kotlin.math.sqrt(len2)
                val dxu = ux * inv
                val dyu = uy * inv
                val span = max(box.width, box.height) * 0.75f + 28f
                val sx1 = px - dxu * span
                val sy1 = py - dyu * span
                val sx2 = px + dxu * span
                val sy2 = py + dyu * span
                val guide = SmartGuide(
                    GUIDE_ID_GUIDE, true, sx1, sy1, sy2, "Guide ${fmt(dist)}", x2 = sx2, y2 = sy2
                )
                best = Angled(px - box.centerX, py - box.centerY, guide)
            }
        }
        return best
    }

    // ---- Drag snapping ----

    /**
     * Snaps a dragged [moving] box: edge / centre / board / grid / guide lines
     * first, then equal spacing. Returns the pull (dx, dy) to add to the drag, the
     * lines to draw, and whether an edge or centre line caught each axis.
     */
    fun snapMove(
        moving: SpacingBox,
        candidates: List<SnapCandidate>,
        others: List<SpacingBox> = emptyList(),
        guides: List<EditorGuide> = emptyList(),
        boardX: Float = 0f,
        boardY: Float = 0f,
        threshold: Float = FINGER_SNAP_DP,
        equalGap: Boolean = true
    ): MoveOutcome {
        val out = ArrayList<SmartGuide>(8)
        var dx = 0f
        var dy = 0f
        val mx = bestMatch(moving, candidates, true, threshold, edgeOnly = false)
        val my = bestMatch(moving, candidates, false, threshold, edgeOnly = false)
        if (mx != null) {
            dx = mx.delta
            out += guideFor(mx, moving, true)
        }
        if (my != null) {
            dy = my.delta
            out += guideFor(my, moving, false)
        }
        var caughtX = mx != null
        var caughtY = my != null
        var label: String? = when {
            mx != null && my != null -> "${mx.kind.label} ${fmt(abs(mx.delta))} · ${my.kind.label} ${fmt(abs(my.delta))}"
            mx != null -> "${mx.kind.label} ${fmt(abs(mx.delta))}"
            my != null -> "${my.kind.label} ${fmt(abs(my.delta))}"
            else -> null
        }
        if (!caughtX && !caughtY) {
            val a = angledPull(moving, guides, boardX, boardY, threshold)
            if (a != null) {
                dx = a.dx
                dy = a.dy
                out += a.guide
                label = a.guide.label
                caughtX = true
                caughtY = true
            }
        }
        if (equalGap && others.isNotEmpty()) {
            if (!caughtX) {
                val mxBox = moving.copy(x = moving.x + dx)
                val g = gapMatches(mxBox, others, SpacingAxis.HORIZONTAL, threshold)
                if (g != null) {
                    dx += g.delta
                    out += g.guides
                    if (label == null) label = g.label
                }
            }
            if (!caughtY) {
                val myBox = moving.copy(y = moving.y + dy)
                val g = gapMatches(myBox, others, SpacingAxis.VERTICAL, threshold)
                if (g != null) {
                    dy += g.delta
                    out += g.guides
                    if (label == null) label = g.label
                }
            }
        }
        return MoveOutcome(dx, dy, out, label, caughtX, caughtY)
    }

    // ---- Draw snapping (start and end points) ----

    /** Snaps a drawing point to the nearest candidate on each axis within [threshold]. */
    fun snapPoint(
        x: Float,
        y: Float,
        candidates: List<SnapCandidate>,
        threshold: Float = FINGER_SNAP_DP
    ): PointOutcome {
        var cx: SnapCandidate? = null
        var cy: SnapCandidate? = null
        var bx = threshold
        var by = threshold
        var dx = 0f
        var dy = 0f
        for (c in candidates) {
            if (c.centreOnly) continue
            if (c.isVertical) {
                val d = c.position - x
                if (abs(d) <= bx && (cx == null || abs(d) < abs(dx))) {
                    cx = c
                    dx = d
                }
            } else {
                val d = c.position - y
                if (abs(d) <= by && (cy == null || abs(d) < abs(dy))) {
                    cy = c
                    dy = d
                }
            }
        }
        val out = ArrayList<SmartGuide>(2)
        var label: String? = null
        if (cx != null) {
            out += SmartGuide(guideId(cx.kind), true, cx.position, cx.start - 10f, cx.end + 10f, "${cx.kind.label} ${fmt(abs(dx))}")
            label = out.last().label
        }
        if (cy != null) {
            out += SmartGuide(guideId(cy.kind), false, cy.position, cy.start - 10f, cy.end + 10f, "${cy.kind.label} ${fmt(abs(dy))}")
            label = if (label == null) out.last().label else label
        }
        return PointOutcome(x + dx, y + dy, out, label)
    }

    // ---- Resize snapping ----

    /**
     * Snaps the edges that move when [corner] (one of "nw", "ne", "sw", "se") is
     * dragged on [box]. Returns the adjustment to add to the moving edges, so a
     * right / bottom edge grows with it and a left / top edge moves with it.
     * Matches that would shrink below [minSize] are ignored.
     */
    fun snapResize(
        box: SpacingBox,
        corner: String,
        candidates: List<SnapCandidate>,
        threshold: Float = FINGER_SNAP_DP,
        minSize: Float = 12f
    ): ResizeOutcome {
        val guides = ArrayList<SmartGuide>(2)
        var dx = 0f
        var dy = 0f
        val east = 'e' in corner
        val west = 'w' in corner
        val south = 's' in corner
        val north = 'n' in corner

        val edgeX: Float? = when {
            east -> box.right
            west -> box.x
            else -> null
        }
        if (edgeX != null) {
            var best: SnapCandidate? = null
            var bestD = 0f
            for (c in candidates) {
                if (!c.isVertical) continue
                val d = c.position - edgeX
                if (abs(d) <= threshold && (best == null || abs(d) < abs(bestD) - 1e-4f ||
                        (abs(abs(d) - abs(bestD)) <= 1e-4f && best.centreOnly && !c.centreOnly))) {
                    best = c
                    bestD = d
                }
            }
            if (best != null) {
                val newWidth = if (west) box.width - bestD else box.width + bestD
                if (newWidth >= minSize) {
                    dx = bestD
                    guides += SmartGuide(guideId(best.kind), true, best.position, best.start - 10f, best.end + 10f, "${best.kind.label} ${fmt(abs(bestD))}")
                }
            }
        }
        val edgeY: Float? = when {
            south -> box.bottom
            north -> box.y
            else -> null
        }
        if (edgeY != null) {
            var best: SnapCandidate? = null
            var bestD = 0f
            for (c in candidates) {
                if (c.isVertical) continue
                val d = c.position - edgeY
                if (abs(d) <= threshold && (best == null || abs(d) < abs(bestD) - 1e-4f ||
                        (abs(abs(d) - abs(bestD)) <= 1e-4f && best.centreOnly && !c.centreOnly))) {
                    best = c
                    bestD = d
                }
            }
            if (best != null) {
                val newHeight = if (north) box.height - bestD else box.height + bestD
                if (newHeight >= minSize) {
                    dy = bestD
                    guides += SmartGuide(guideId(best.kind), false, best.position, best.start - 10f, best.end + 10f, "${best.kind.label} ${fmt(abs(bestD))}")
                }
            }
        }
        return ResizeOutcome(dx, dy, guides)
    }
}
