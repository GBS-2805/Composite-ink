package com.example.inkstudio.engine.touch

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Sections of the logo grid card. */
enum class GridTab(val label: String) {
    SQUARE("Square"),
    RADIAL("Radial"),
    CIRCLES("Circles"),
    ROTATE("Rotate"),
    LINES("Lines")
}

/** Kinds of straight construction guides the Lines section can add. */
enum class AxisGuideKind(val label: String) {
    HORIZONTAL("Horizontal"),
    VERTICAL("Vertical"),
    DIAGONAL("45°"),
    FREE("Angle")
}

/**
 * Per-board logo grid settings. Stored on the artboard, so they travel with
 * the board file, and are guides only: never exported, never picked, never
 * counted by spacing, alignment or repeat.
 */
@Serializable
data class LogoGridSettings(
    /** Master switch for the logo grid overlay (square grid, radial grid and construction guides). */
    val visible: Boolean = false,
    /** One-tap "hide all guides". Overrides [visible] and hides construction guides until cleared. */
    val hidden: Boolean = false,
    /** Square grid section. */
    val squareOn: Boolean = true,
    /** false = cell size, true = count across the board width. */
    val squareByCount: Boolean = false,
    val squareCount: Int = 8,
    val squareCell: Float = 40f,
    /** Snap drawing and dragging to the square grid lines. */
    val snapToGrid: Boolean = true,
    /** Radial grid section. */
    val radialOn: Boolean = false,
    /** Centre in board coordinates; a negative value means the board centre. */
    val radialCx: Float = -1f,
    val radialCy: Float = -1f,
    val rings: Int = 5,
    val ringSpacing: Float = 24f,
    val spokes: Int = 12,
    val spokeStep: Float = 30f,
    /** Construction circles section. */
    val circleDiameter: Float = 120f,
    /** Centre in board coordinates; a negative value means the board centre. */
    val circleCx: Float = -1f,
    val circleCy: Float = -1f,
    val circleStep: Float = 80f,
    val circleCount: Int = 3
)

/** A square-grid line in board coordinates. Lines span the whole board. */
data class GridLine(
    val isVertical: Boolean,
    val position: Float,
    val start: Float,
    val end: Float
)

/** One radial grid: ring radii and spoke angles in degrees. */
data class RadialGrid(
    val cx: Float,
    val cy: Float,
    val ringRadii: List<Float>,
    val spokeAngles: List<Float>
)

/** Result of snapping a single point to grid lines. A snapped axis lands on the exact line value. */
data class PointSnap(
    val x: Float,
    val y: Float,
    val caughtX: GridLine?,
    val caughtY: GridLine?,
    val guideX: Float,
    val guideY: Float
) {
    val caught: Boolean get() = caughtX != null || caughtY != null
}

/** A short catch line shown where a drag snapped. */
data class SnapCatch(
    val isVertical: Boolean,
    val position: Float,
    val start: Float,
    val end: Float,
    val kind: SnapKind
)

enum class SnapKind(val label: String) {
    GRID("Grid"),
    GUIDE("Guide"),
    EDGE("Edge")
}

/** Offset to add to the dragged box and the short catch lines to show. */
data class MoveSnap(
    val dx: Float = 0f,
    val dy: Float = 0f,
    val catches: List<SnapCatch> = emptyList()
) {
    val caught: Boolean get() = catches.isNotEmpty()
}

/** A straight guide segment clipped to the board, in board coordinates. */
data class GuideSegment(val x1: Float, val y1: Float, val x2: Float, val y2: Float)

/**
 * Pure maths for the logo grid builder: square grid, radial grid, construction
 * circles, rotation copies, axis and free-angle guides, and finger-accurate
 * snapping. Nothing here touches shapes, history or the UI.
 */
object LogoGridMath {
    /** Finger accuracy for every snap: a catch lands within 8 dp. */
    const val FINGER_SNAP_DP = 8f

    /** Hard cap per direction so a tiny cell can never slow a full board. */
    const val MAX_LINES_PER_AXIS = 80

    const val MAX_RINGS = 24
    const val MIN_RING_SPACING = 4f
    const val MIN_CELL = 4f
    const val MIN_CIRCLE_DIAMETER = 8f
    const val MAX_ROTATION_COPIES = 24

    private const val CATCH_HALF = 14f

    fun centreOrFallback(stored: Float, size: Float): Float = if (stored < 0f || stored.isNaN()) size / 2f else stored

    /** Cell size of the square grid: from the count across the width, or the stored cell. */
    fun squareCell(boardW: Float, s: LogoGridSettings): Float {
        if (s.squareByCount) {
            val count = s.squareCount.coerceIn(1, 100)
            return max(MIN_CELL, boardW / count)
        }
        return max(MIN_CELL, s.squareCell)
    }

    /**
     * Square grid lines across the whole board. Vertical and horizontal lines use
     * the same cell size, so every cell is a square. Lines sit at exact multiples
     * of the cell (board origin at 0, 0).
     */
    fun squareLines(boardW: Float, boardH: Float, s: LogoGridSettings): List<GridLine> {
        if (!s.squareOn) return emptyList()
        val cell = squareCell(boardW, s)
        if (cell <= 0f) return emptyList()
        val out = ArrayList<GridLine>()
        var i = 1
        while (i * cell < boardW - 0.01f && i <= MAX_LINES_PER_AXIS) {
            val x = i * cell
            out += GridLine(isVertical = true, position = x, start = 0f, end = boardH)
            i++
        }
        i = 1
        while (i * cell < boardH - 0.01f && i <= MAX_LINES_PER_AXIS) {
            val y = i * cell
            out += GridLine(isVertical = false, position = y, start = 0f, end = boardW)
            i++
        }
        return out
    }

    /**
     * Snaps a point to the nearest vertical and horizontal line within
     * [threshold]. A caught axis takes the exact line value, not a rounded one.
     */
    fun snapPoint(
        x: Float,
        y: Float,
        lines: List<GridLine>,
        threshold: Float = FINGER_SNAP_DP
    ): PointSnap {
        var bestX: GridLine? = null
        var bestXDelta = threshold
        var bestY: GridLine? = null
        var bestYDelta = threshold
        for (line in lines) {
            if (line.isVertical) {
                val d = abs(x - line.position)
                if (d <= bestXDelta) {
                    bestXDelta = d
                    bestX = line
                }
            } else {
                val d = abs(y - line.position)
                if (d <= bestYDelta) {
                    bestYDelta = d
                    bestY = line
                }
            }
        }
        val sx = bestX?.position ?: x
        val sy = bestY?.position ?: y
        return PointSnap(
            x = sx,
            y = sy,
            caughtX = bestX,
            caughtY = bestY,
            guideX = sx,
            guideY = sy
        )
    }

    /** Radial grid: ring radii at ring * spacing, spokes at spoke * step. */
    fun radial(cx: Float, cy: Float, s: LogoGridSettings): RadialGrid {
        val rings = s.rings.coerceIn(1, MAX_RINGS)
        val spacing = max(MIN_RING_SPACING, s.ringSpacing)
        val radii = (1..rings).map { it * spacing }
        val spokeCount = s.spokes.coerceIn(2, 120)
        val step = s.spokeStep.coerceIn(1f, 180f)
        val angles = (0 until spokenCountLimit(spokeCount, step)).map { it * step }
        return RadialGrid(cx, cy, radii, angles)
    }

    /** Spokes never wrap more than once around, even when count * step is large. */
    private fun spokenCountLimit(count: Int, step: Float): Int {
        val full = ceil(360f / step).toInt()
        return min(count, max(2, full))
    }

    /** Error for the radial section, or null when it can be drawn. */
    fun radialError(s: LogoGridSettings): String? = when {
        s.rings < 1 || s.rings > MAX_RINGS -> "Rings must be 1 to $MAX_RINGS"
        s.ringSpacing < MIN_RING_SPACING -> "Ring spacing must be $MIN_RING_SPACING or more"
        s.spokes < 2 || s.spokes > 120 -> "Spokes must be 2 to 120"
        s.spokeStep < 1f || s.spokeStep > 180f -> "Angle between spokes must be 1 to 180"
        else -> null
    }

    /**
     * Angles of the new copies for a rotation batch. [count] is the total number
     * placed around [totalAngle], the original included, so a 6-fold star uses
     * count 6 and total 360 and gives five copies at 60, 120, 180, 240 and 300.
     */
    fun rotationAngles(count: Int, totalAngle: Float): List<Float> {
        if (rotationError(count, totalAngle) != null) return emptyList()
        return (1 until count).map { it * totalAngle / count }
    }

    fun rotationError(count: Int, totalAngle: Float): String? = when {
        count < 2 || count > MAX_ROTATION_COPIES -> "Count must be 2 to $MAX_ROTATION_COPIES"
        totalAngle.isNaN() || abs(totalAngle) < 0.01f -> "Total angle cannot be 0"
        abs(totalAngle) > 360f -> "Total angle must be within 360"
        else -> null
    }

    fun rotatePoint(x: Float, y: Float, cx: Float, cy: Float, deg: Float): Pair<Float, Float> {
        val rad = Math.toRadians(deg.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        val dx = x - cx
        val dy = y - cy
        return (cx + dx * c - dy * s) to (cy + dx * s + dy * c)
    }

    /** One construction circle guide (a full arc) centred at [cx], [cy] with [diameter]. */
    fun circleGuide(id: String, cx: Float, cy: Float, diameter: Float): EditorGuide =
        GuideRules.arc(
            id = id,
            cx = cx,
            cy = cy,
            radius = max(MIN_CIRCLE_DIAMETER, diameter) / 2f,
            startAngle = 0f,
            sweepAngle = 360f,
            colorRole = GuideColorRole.CONSTRUCTION
        )

    /**
     * Construction circles copied at a step, using the Step and repeat maths on a
     * guide box. Returns the original circle followed by its copies; guides only,
     * no shapes are touched. Null when the step is 0 or the count is below 2.
     */
    fun circleStepGuides(
        idPrefix: String,
        cx: Float,
        cy: Float,
        diameter: Float,
        count: Int,
        stepX: Float,
        stepY: Float
    ): List<EditorGuide>? {
        if (count < 1 || count > SpacingMath.MAX_LIVE_COPIES) return null
        val r = max(MIN_CIRCLE_DIAMETER, diameter) / 2f
        val box = SpacingBox("circle", cx - r, cy - r, r * 2f, r * 2f)
        val first = circleGuide("$idPrefix-0", cx, cy, r * 2f)
        if (count == 1) return listOf(first)
        // Copy i sits at i * (stepX, stepY). Each axis comes from the step and
        // repeat grid (count x 1 gives the X steps, 1 x count gives the Y steps).
        val xSteps = SpacingMath.stepAndRepeat(box, stepX, stepY, count, 1)
        if (!xSteps.ok) return null
        val ySteps = if (abs(stepY) > 0f) SpacingMath.stepAndRepeat(box, stepX, stepY, 1, count) else null
        if (ySteps != null && !ySteps.ok) return null
        val out = ArrayList<EditorGuide>(count)
        out += first
        xSteps.copies.forEachIndexed { index, copy ->
            val dy = ySteps?.copies?.getOrNull(index)?.dy ?: 0f
            out += circleGuide("$idPrefix-${index + 1}", cx + copy.dx, cy + dy, r * 2f)
        }
        return out
    }

    /** The infinite line through (cx, cy) at [angleDeg], clipped to the board rectangle. */
    fun lineThroughBoard(cx: Float, cy: Float, angleDeg: Float, boardW: Float, boardH: Float): GuideSegment {
        val rad = Math.toRadians(angleDeg.toDouble())
        val dx = cos(rad).toDouble()
        val dy = sin(rad).toDouble()
        var tMin = -1e9
        var tMax = 1e9
        fun slab(origin: Double, dir: Double, lo: Double, hi: Double) {
            if (abs(dir) < 1e-9) return
            var t0 = (lo - origin) / dir
            var t1 = (hi - origin) / dir
            if (t0 > t1) {
                val tmp = t0; t0 = t1; t1 = tmp
            }
            if (t0 > tMin) tMin = t0
            if (t1 < tMax) tMax = t1
        }
        slab(cx.toDouble(), dx, 0.0, boardW.toDouble())
        slab(cy.toDouble(), dy, 0.0, boardH.toDouble())
        if (tMax < tMin) return GuideSegment(cx, cy, cx, cy)
        return GuideSegment(
            x1 = (cx + dx * tMin).toFloat().coerceIn(0f, boardW),
            y1 = (cy + dy * tMin).toFloat().coerceIn(0f, boardH),
            x2 = (cx + dx * tMax).toFloat().coerceIn(0f, boardW),
            y2 = (cy + dy * tMax).toFloat().coerceIn(0f, boardH)
        )
    }

    /** A straight axis, diagonal or free-angle guide through (cx, cy) clipped to the board. */
    fun axisGuide(
        id: String,
        cx: Float,
        cy: Float,
        angleDeg: Float,
        boardW: Float,
        boardH: Float,
        kind: AxisGuideKind
    ): EditorGuide {
        val seg = lineThroughBoard(cx, cy, angleDeg, boardW, boardH)
        return GuideRules.line(
            id = id,
            x1 = seg.x1,
            y1 = seg.y1,
            x2 = seg.x2,
            y2 = seg.y2,
            colorRole = when (kind) {
                AxisGuideKind.DIAGONAL, AxisGuideKind.FREE -> GuideColorRole.CONSTRUCTION
                else -> GuideColorRole.PRIMARY
            }
        )
    }

    /** Angle of an axis guide kind; [freeAngle] is used for FREE. */
    fun axisAngle(kind: AxisGuideKind, freeAngle: Float): Float = when (kind) {
        AxisGuideKind.HORIZONTAL -> 0f
        AxisGuideKind.VERTICAL -> 90f
        AxisGuideKind.DIAGONAL -> 45f
        AxisGuideKind.FREE -> freeAngle
    }

    /**
     * Outline guides for a rotation copy of the box (x, y, w, h) turned by
     * [angleDeg] around (cx, cy): four line guides, one per edge.
     */
    fun outlineGuides(
        idPrefix: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        cx: Float,
        cy: Float,
        angleDeg: Float
    ): List<EditorGuide> {
        val corners = listOf(
            rotatePoint(x, y, cx, cy, angleDeg),
            rotatePoint(x + w, y, cx, cy, angleDeg),
            rotatePoint(x + w, y + h, cx, cy, angleDeg),
            rotatePoint(x, y + h, cx, cy, angleDeg)
        )
        return (0 until 4).map { i ->
            val a = corners[i]
            val b = corners[(i + 1) % 4]
            GuideRules.line(
                id = "$idPrefix-$i",
                x1 = a.first,
                y1 = a.second,
                x2 = b.first,
                y2 = b.second,
                colorRole = GuideColorRole.CONSTRUCTION
            )
        }
    }

    /** A straight guide as an infinite line: direction and angle normalized to [0, 180). */
    private fun guideAngle(g: EditorGuide): Float = GuideRules.lineAngle(g.x, g.y, g.x2, g.y2)

    /**
     * Snapping for a dragged box. Checks, in order: square grid lines, straight
     * guide lines, then other objects' edges. Each caught axis moves by the exact
     * delta and adds one short catch line. [gridLines] empty turns grid snapping off.
     */
    fun snapMove(
        box: SpacingBox,
        gridLines: List<GridLine>,
        guideLines: List<EditorGuide>,
        otherBoxes: List<SpacingBox>,
        threshold: Float = FINGER_SNAP_DP
    ): MoveSnap {
        val catches = ArrayList<SnapCatch>(2)
        var dx = Float.NaN
        var dy = Float.NaN

        // 1. Square grid: left, centre or right edge lands on a vertical line.
        if (gridLines.isNotEmpty()) {
            var best = threshold
            var hitPos = Float.NaN
            for (line in gridLines) {
                if (!line.isVertical) continue
                for (edge in floatArrayOf(box.x, box.centerX, box.right)) {
                    val d = line.position - edge
                    if (abs(d) <= best) {
                        best = abs(d)
                        dx = d
                        hitPos = line.position
                    }
                }
            }
            if (!dx.isNaN()) {
                catches += SnapCatch(
                    isVertical = true,
                    position = hitPos,
                    start = box.y - CATCH_HALF,
                    end = box.bottom + CATCH_HALF,
                    kind = SnapKind.GRID
                )
            }
            best = threshold
            hitPos = Float.NaN
            for (line in gridLines) {
                if (line.isVertical) continue
                for (edge in floatArrayOf(box.y, box.centerY, box.bottom)) {
                    val d = line.position - edge
                    if (abs(d) <= best) {
                        best = abs(d)
                        dy = d
                        hitPos = line.position
                    }
                }
            }
            if (!dy.isNaN()) {
                catches += SnapCatch(
                    isVertical = false,
                    position = hitPos,
                    start = box.x - CATCH_HALF,
                    end = box.right + CATCH_HALF,
                    kind = SnapKind.GRID
                )
            }
        }

        // 2. Guide lines: horizontal and vertical align on an edge, any other angle
        //    pulls the box centre onto the line along its normal.
        if (guideLines.isNotEmpty() && (dx.isNaN() || dy.isNaN())) {
            var gx = Float.NaN
            var gy = Float.NaN
            var gxCatch: SnapCatch? = null
            var gyCatch: SnapCatch? = null
            var fx = Float.NaN
            var fy = Float.NaN
            for (g in guideLines) {
                if (g.kind != GuideKind.LINE) continue
                val ang = guideAngle(g)
                val horizontal = abs(ang) <= 0.5f
                val vertical = abs(ang - 90f) <= 0.5f
                if (vertical && dx.isNaN() && gx.isNaN()) {
                    for (edge in floatArrayOf(box.x, box.centerX, box.right)) {
                        val d = g.x - edge
                        if (abs(d) <= threshold) {
                            gx = d
                            gxCatch = SnapCatch(true, g.x, box.y - CATCH_HALF, box.bottom + CATCH_HALF, SnapKind.GUIDE)
                            break
                        }
                    }
                } else if (horizontal && dy.isNaN() && gy.isNaN()) {
                    for (edge in floatArrayOf(box.y, box.centerY, box.bottom)) {
                        val d = g.y - edge
                        if (abs(d) <= threshold) {
                            gy = d
                            gyCatch = SnapCatch(false, g.y, box.x - CATCH_HALF, box.right + CATCH_HALF, SnapKind.GUIDE)
                            break
                        }
                    }
                } else if (!vertical && !horizontal && fx.isNaN() && fy.isNaN()) {
                    val len = hypot(g.x2 - g.x, g.y2 - g.y)
                    if (len <= 1e-4f) continue
                    val nx = -(g.y2 - g.y) / len
                    val ny = (g.x2 - g.x) / len
                    // Distance from the moving centre to the infinite line, signed along the normal.
                    val dist = (box.centerX - g.x) * nx + (box.centerY - g.y) * ny
                    if (abs(dist) <= threshold) {
                        fx = -dist * nx
                        fy = -dist * ny
                    }
                }
            }
            if (dx.isNaN()) {
                if (!gx.isNaN()) {
                    dx = gx
                    gxCatch?.let { catches += it }
                } else if (!fx.isNaN()) {
                    dx = fx
                    val cy = box.centerY + fy
                    catches += SnapCatch(
                        isVertical = false, position = cy,
                        start = box.centerX + fx - CATCH_HALF,
                        end = box.centerX + fx + CATCH_HALF,
                        kind = SnapKind.GUIDE
                    )
                }
            }
            if (dy.isNaN()) {
                if (!gy.isNaN()) {
                    dy = gy
                    gyCatch?.let { catches += it }
                } else if (!fy.isNaN()) {
                    dy = fy
                    val cx = box.centerX + fx.coerceAtLeast(-threshold).coerceAtMost(threshold)
                    catches += SnapCatch(
                        isVertical = true, position = cx,
                        start = box.centerY + fy - CATCH_HALF,
                        end = box.centerY + fy + CATCH_HALF,
                        kind = SnapKind.GUIDE
                    )
                }
            }
        }

        // 3. Object edges: left / centre / right and top / middle / bottom.
        if (otherBoxes.isNotEmpty() && (dx.isNaN() || dy.isNaN())) {
            if (dx.isNaN()) {
                var best = threshold
                var hit = Float.NaN
                var hitSpan: Pair<Float, Float>? = null
                for (o in otherBoxes) {
                    for (oe in floatArrayOf(o.x, o.centerX, o.right)) {
                        for (edge in floatArrayOf(box.x, box.centerX, box.right)) {
                            val d = oe - edge
                            if (abs(d) <= best) {
                                best = abs(d)
                                dx = d
                                hit = oe
                                hitSpan = min(box.y - CATCH_HALF, o.y - CATCH_HALF) to max(box.bottom + CATCH_HALF, o.bottom + CATCH_HALF)
                            }
                        }
                    }
                }
                if (!hit.isNaN()) {
                    val span = hitSpan!!
                    if (catches.none { it.isVertical }) {
                        catches += SnapCatch(true, hit, span.first, span.second, SnapKind.EDGE)
                    }
                }
            }
            if (dy.isNaN()) {
                var best = threshold
                var hit = Float.NaN
                var hitSpan: Pair<Float, Float>? = null
                for (o in otherBoxes) {
                    for (oe in floatArrayOf(o.y, o.centerY, o.bottom)) {
                        for (edge in floatArrayOf(box.y, box.centerY, box.bottom)) {
                            val d = oe - edge
                            if (abs(d) <= best) {
                                best = abs(d)
                                dy = d
                                hit = oe
                                hitSpan = min(box.x - CATCH_HALF, o.x - CATCH_HALF) to max(box.right + CATCH_HALF, o.right + CATCH_HALF)
                            }
                        }
                    }
                }
                if (!hit.isNaN()) {
                    val span = hitSpan!!
                    if (catches.none { !it.isVertical }) {
                        catches += SnapCatch(false, hit, span.first, span.second, SnapKind.EDGE)
                    }
                }
            }
        }

        return MoveSnap(
            dx = if (dx.isNaN()) 0f else dx,
            dy = if (dy.isNaN()) 0f else dy,
            catches = catches
        )
    }

    /** Short catch crosses for a snapped point (drawing tools): one line per caught axis. */
    fun pointCatches(snap: PointSnap, x: Float, y: Float, kind: SnapKind = SnapKind.GRID): List<SnapCatch> {
        val out = ArrayList<SnapCatch>(2)
        snap.caughtX?.let { out += SnapCatch(true, x, y - CATCH_HALF, y + CATCH_HALF, kind) }
        snap.caughtY?.let { out += SnapCatch(false, y, x - CATCH_HALF, x + CATCH_HALF, kind) }
        return out
    }

    /** Rounded readout of the cell size, for the panel. */
    fun cellLabel(boardW: Float, s: LogoGridSettings): String {
        val c = squareCell(boardW, s)
        val r = (c * 10f).roundToInt() / 10f
        return if (abs(r - r.roundToInt()) < 0.01f) r.roundToInt().toString() else r.toString()
    }
}
