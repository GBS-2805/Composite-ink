package com.example.inkstudio

import com.example.inkstudio.engine.touch.AxisGuideKind
import com.example.inkstudio.engine.touch.GuideColorRole
import com.example.inkstudio.engine.touch.GuideKind
import com.example.inkstudio.engine.touch.GuideRules
import com.example.inkstudio.engine.touch.LogoGridMath
import com.example.inkstudio.engine.touch.LogoGridSettings
import com.example.inkstudio.engine.touch.SnapKind
import com.example.inkstudio.engine.touch.SpacingBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import kotlin.math.abs
import org.junit.Test

/** Pure maths for the logo grid builder: grids, snaps, radial rings/spokes, rotation copies. */
class LogoGridMathTest {
    private val w = 400f
    private val h = 700f

    // ---- 1. Square grid ----

    @Test
    fun squareGridByCellSitsOnExactMultiples() {
        val s = LogoGridSettings(squareOn = true, squareCell = 50f)
        val lines = LogoGridMath.squareLines(w, h, s)
        val v = lines.filter { it.isVertical }.map { it.position }
        val hz = lines.filter { !it.isVertical }.map { it.position }
        assertEquals(listOf(50f, 100f, 150f, 200f, 250f, 300f, 350f), v)
        assertEquals((1..13).map { it * 50f }, hz)
        // Every vertical line spans the board height, every horizontal line the width.
        assertTrue(lines.filter { it.isVertical }.all { it.start == 0f && it.end == h })
        assertTrue(lines.filter { !it.isVertical }.all { it.start == 0f && it.end == w })
    }

    @Test
    fun squareGridByCountDividesTheBoardWidth() {
        val s = LogoGridSettings(squareOn = true, squareByCount = true, squareCount = 8)
        assertEquals(50f, LogoGridMath.squareCell(w, s), 0.0001f)
        assertEquals("50", LogoGridMath.cellLabel(w, s))
        val lines = LogoGridMath.squareLines(w, h, s)
        assertEquals(7, lines.count { it.isVertical })
        assertEquals(50f, lines.first { it.isVertical }.position, 0.0001f)
        // Off square still uses the count across the width.
        val s3 = LogoGridSettings(squareOn = true, squareByCount = true, squareCount = 3)
        assertEquals(400f / 3f, LogoGridMath.squareCell(w, s3), 0.0001f)
    }

    @Test
    fun squareGridOffDrawsNothing() {
        assertTrue(LogoGridMath.squareLines(w, h, LogoGridSettings(squareOn = false)).isEmpty())
    }

    @Test
    fun tinyCellIsCappedAndNeverFloodsAFullBoard() {
        val s = LogoGridSettings(squareOn = true, squareCell = 1f)
        assertEquals(LogoGridMath.MIN_CELL, LogoGridMath.squareCell(w, s), 0.0001f)
        val lines = LogoGridMath.squareLines(w, h, s)
        assertTrue(lines.count { it.isVertical } <= LogoGridMath.MAX_LINES_PER_AXIS)
        assertTrue(lines.count { !it.isVertical } <= LogoGridMath.MAX_LINES_PER_AXIS)
    }

    // ---- 2. Snap distance ----

    @Test
    fun snapCatchesWithin8DpAndLandsOnTheExactGridValue() {
        val s = LogoGridSettings(squareOn = true, squareByCount = true, squareCount = 3) // cell 133.333
        val lines = LogoGridMath.squareLines(w, h, s)
        val cell = LogoGridMath.squareCell(w, s)
        // 7.9 dp away from the first vertical line: catches and takes the exact value.
        val near = LogoGridMath.snapPoint(cell - 7.9f, 0f, lines)
        assertTrue(near.caught)
        assertEquals(cell, near.x, 0.0001f)
        assertEquals(cell, near.caughtX!!.position, 0.0001f)
        // 8.5 dp away: no catch, the point stays where the finger is.
        val far = LogoGridMath.snapPoint(cell - 8.5f, 0f, lines)
        assertFalse(far.caught)
        assertEquals(cell - 8.5f, far.x, 0.0001f)
    }

    @Test
    fun snapCatchesBothAxesAndHonoursTheThreshold() {
        val s = LogoGridSettings(squareOn = true, squareCell = 40f)
        val lines = LogoGridMath.squareLines(w, h, s)
        val p = LogoGridMath.snapPoint(43f, 117f, lines) // 3 above x=40, 3 above y=120
        assertTrue(p.caughtX != null && p.caughtY != null)
        assertEquals(40f, p.x, 0.0001f)
        assertEquals(120f, p.y, 0.0001f)
        assertEquals(2, LogoGridMath.pointCatches(p, p.x, p.y).size)
        val custom = LogoGridMath.snapPoint(45f, 45f, lines, threshold = 3f)
        assertFalse(custom.caught)
    }

    // ---- 3. Radial grid ----

    @Test
    fun radialRingAndSpokePositions() {
        val s = LogoGridSettings(radialOn = true, rings = 5, ringSpacing = 24f, spokes = 12, spokeStep = 30f)
        val r = LogoGridMath.radial(200f, 350f, s)
        assertEquals(200f, r.cx, 0.0001f)
        assertEquals(350f, r.cy, 0.0001f)
        assertEquals(listOf(24f, 48f, 72f, 96f, 120f), r.ringRadii)
        assertEquals((0 until 12).map { it * 30f }, r.spokeAngles)
        // A spoke at 90 degrees points straight down the board (y grows down).
        val a90 = Math.toRadians(r.spokeAngles[3].toDouble())
        assertEquals(0f, Math.cos(a90).toFloat(), 0.0001f)
        assertEquals(1f, Math.sin(a90).toFloat(), 0.0001f)
        assertNull(LogoGridMath.radialError(s))
    }

    @Test
    fun radialSpokesAndAngleAreIndependentAndWrapOnce() {
        val eight = LogoGridMath.radial(10f, 10f, LogoGridSettings(spokes = 8, spokeStep = 45f))
        assertEquals((0 until 8).map { it * 45f }, eight.spokeAngles)
        // 12 spokes at 45 degrees would run 495 degrees: stop at the full turn.
        val wrap = LogoGridMath.radial(10f, 10f, LogoGridSettings(spokes = 12, spokeStep = 45f))
        assertEquals(listOf(0f, 45f, 90f, 135f, 180f, 225f, 270f, 315f), wrap.spokeAngles)
        assertNotNull(LogoGridMath.radialError(LogoGridSettings(rings = 0)))
        assertNotNull(LogoGridMath.radialError(LogoGridSettings(spokeStep = 0f)))
        assertNotNull(LogoGridMath.radialError(LogoGridSettings(spokes = 1)))
    }

    // ---- 4. Rotation copies ----

    @Test
    fun sixFoldRotationGivesFiveCopiesAt60Degrees() {
        val angles = LogoGridMath.rotationAngles(6, 360f)
        assertEquals(listOf(60f, 120f, 180f, 240f, 300f), angles)
        assertEquals(5, angles.size)
    }

    @Test
    fun rotationAnglesSpreadOverAnyTotalAngle() {
        assertEquals(listOf(90f, 180f, 270f), LogoGridMath.rotationAngles(4, 360f))
        assertEquals(listOf(60f, 120f), LogoGridMath.rotationAngles(3, 180f))
        assertEquals(listOf(-60f, -120f), LogoGridMath.rotationAngles(3, -180f))
        assertTrue(LogoGridMath.rotationAngles(1, 360f).isEmpty())
        assertTrue(LogoGridMath.rotationAngles(6, 0f).isEmpty())
        assertNotNull(LogoGridMath.rotationError(30, 360f))
        assertNotNull(LogoGridMath.rotationError(6, 400f))
    }

    @Test
    fun rotatePointTurnsAroundTheCentre() {
        val (x, y) = LogoGridMath.rotatePoint(10f, 0f, 0f, 0f, 90f)
        assertEquals(0f, x, 0.0001f)
        assertEquals(10f, y, 0.0001f)
        val (x2, y2) = LogoGridMath.rotatePoint(150f, 100f, 100f, 100f, 180f)
        assertEquals(50f, x2, 0.0001f)
        assertEquals(100f, y2, 0.0001f)
    }

    @Test
    fun outlineGuidesAreTheFourRotatedEdges() {
        val guides = LogoGridMath.outlineGuides("r", 100f, 0f, 20f, 10f, 0f, 0f, 90f)
        assertEquals(4, guides.size)
        assertTrue(guides.all { it.kind == GuideKind.LINE && it.colorRole == GuideColorRole.CONSTRUCTION })
        // Corner (100, 0) turned 90 degrees around the origin lands on (0, 100).
        val g0 = guides[0]
        assertEquals(0f, g0.x, 0.0001f)
        assertEquals(100f, g0.y, 0.0001f)
        assertEquals(0f, g0.x2, 0.0001f)
        assertEquals(120f, g0.y2, 0.0001f)
    }

    // ---- 5. Construction circles and the guide-only copy path ----

    @Test
    fun constructionCircleGuideHasTheChosenDiameter() {
        val g = LogoGridMath.circleGuide("c1", 200f, 350f, 120f)
        assertEquals(GuideKind.ARC, g.kind)
        assertEquals(200f, g.x, 0.0001f)
        assertEquals(350f, g.y, 0.0001f)
        assertEquals(60f, g.radius, 0.0001f)
        assertEquals(360f, g.sweepAngle, 0.0001f)
        assertEquals(GuideColorRole.CONSTRUCTION, g.colorRole)
    }

    @Test
    fun circleStepUsesStepAndRepeatMathsOnGuidesOnly() {
        val guides = LogoGridMath.circleStepGuides("cs", 100f, 100f, 60f, count = 4, stepX = 80f, stepY = 0f)
        assertNotNull(guides)
        assertEquals(4, guides!!.size)
        assertEquals(listOf(100f, 180f, 260f, 340f), guides.map { it.x })
        assertTrue(guides.all { it.y == 100f && it.radius == 30f && it.kind == GuideKind.ARC })
        // The step comes from SpacingMath.stepAndRepeat: same offsets as a 4 x 1 repeat.
        val repeat = com.example.inkstudio.engine.touch.SpacingMath.stepAndRepeat(
            SpacingBox("c", 70f, 70f, 60f, 60f), 80f, 0f, 4, 1
        )
        assertEquals(repeat.copies.map { it.dx }, guides.drop(1).map { it.x - 100f })
        // A 2D step also works (diagonal row of circles).
        val diag = LogoGridMath.circleStepGuides("cd", 0f, 0f, 20f, count = 3, stepX = 50f, stepY = 25f)
        assertEquals(listOf(0f, 50f, 100f), diag!!.map { it.x })
        assertEquals(listOf(0f, 25f, 50f), diag.map { it.y })
    }

    @Test
    fun circleStepRejectsAZeroStepAndGuidesAreNeverExported() {
        assertNull(LogoGridMath.circleStepGuides("cs", 0f, 0f, 40f, 3, 0f, 0f))
        val guides = LogoGridMath.circleStepGuides("cs", 0f, 0f, 40f, 2, 30f, 0f)!!
        // Guides never go to an exporter and are not spacing objects.
        assertTrue(GuideRules.guidesInExport().isEmpty())
        assertFalse(GuideRules.GUIDES_COUNTED_BY_SPACING)
        assertFalse(GuideRules.GUIDES_IN_EXPORT)
        assertEquals(2, guides.size)
    }

    // ---- 6. Axis, diagonal and free-angle guides ----

    @Test
    fun axisGuidesClipToTheBoard() {
        val horizontal = LogoGridMath.lineThroughBoard(200f, 100f, 0f, w, h)
        assertEquals(0f, horizontal.x1, 0.0001f)
        assertEquals(w, horizontal.x2, 0.0001f)
        assertEquals(100f, horizontal.y1, 0.0001f)
        assertEquals(100f, horizontal.y2, 0.0001f)

        val vertical = LogoGridMath.lineThroughBoard(120f, 350f, 90f, w, h)
        assertEquals(120f, vertical.x1, 0.0001f)
        assertEquals(120f, vertical.x2, 0.0001f)
        assertEquals(0f, vertical.y1, 0.0001f)
        assertEquals(h, vertical.y2, 0.0001f)

        // 45 degrees through the board centre of a square board runs corner to corner.
        val diag = LogoGridMath.lineThroughBoard(50f, 50f, 45f, 100f, 100f)
        val corners = listOf(diag.x1 to diag.y1, diag.x2 to diag.y2)
        assertTrue(corners.any { abs(it.first) < 0.01f && abs(it.second) < 0.01f })
        assertTrue(corners.any { abs(it.first - 100f) < 0.01f && abs(it.second - 100f) < 0.01f })

        val free = LogoGridMath.axisGuide("g", 200f, 350f, 30f, w, h, AxisGuideKind.FREE)
        assertEquals(GuideKind.LINE, free.kind)
        assertEquals(GuideColorRole.CONSTRUCTION, free.colorRole)
        val ang = GuideRules.lineAngle(free.x, free.y, free.x2, free.y2)
        assertEquals(30f, ang, 0.01f)
        // The line passes through the centre point.
        val t = (200f - free.x) / (free.x2 - free.x); val yAt = free.y + t * (free.y2 - free.y)
        assertEquals(350f, yAt, 0.05f)
        assertEquals(0f, LogoGridMath.axisAngle(AxisGuideKind.HORIZONTAL, 30f), 0.0001f)
        assertEquals(90f, LogoGridMath.axisAngle(AxisGuideKind.VERTICAL, 30f), 0.0001f)
        assertEquals(45f, LogoGridMath.axisAngle(AxisGuideKind.DIAGONAL, 30f), 0.0001f)
        assertEquals(30f, LogoGridMath.axisAngle(AxisGuideKind.FREE, 30f), 0.0001f)
    }

    // ---- 7. Drag snapping: grid, guides and edges within 8 dp ----

    @Test
    fun dragSnapsToGridLinesWithin8Dp() {
        val grid = LogoGridMath.squareLines(w, h, LogoGridSettings(squareCell = 40f))
        val box = SpacingBox("a", 37f, 213f, 60f, 30f) // left 3 dp from x=40, bottom 3 dp from y=240
        val snap = LogoGridMath.snapMove(box, grid, emptyList(), emptyList())
        assertTrue(snap.caught)
        assertEquals(3f, snap.dx, 0.0001f) // lands exactly on x = 40
        assertEquals(-3f, snap.dy, 0.0001f) // nearest edge is the bottom at 240
        // A box whose top edge is nearest: lands exactly on the line value.
        val oneLine = grid.filter { !it.isVertical && it.position == 200f }
        val top = LogoGridMath.snapMove(SpacingBox("a", 40f, 207f, 60f, 42f), oneLine, emptyList(), emptyList())
        assertEquals(-7f, top.dy, 0.0001f) // top 207 -> 200
        assertEquals(200f, top.catches.first { !it.isVertical }.position, 0.0001f)
        assertEquals(SnapKind.GRID, snap.catches.first { it.isVertical }.kind)
        assertEquals(40f, snap.catches.first { it.isVertical }.position, 0.0001f)
        // Just outside 8 dp: no snap at all.
        val far = SpacingBox("a", 31.5f, 211.5f, 60f, 16f) // every edge 8.5 dp or more from a line
        val none = LogoGridMath.snapMove(far, grid, emptyList(), emptyList())
        assertEquals(0f, none.dx, 0.0001f)
        assertEquals(0f, none.dy, 0.0001f)
    }

    @Test
    fun dragSnapsToStraightAndAngledGuides() {
        val vGuide = GuideRules.line("gv", 100f, 0f, 100f, 700f)
        val hGuide = GuideRules.line("gh", 0f, 200f, 400f, 200f)
        val box = SpacingBox("a", 95f, 205f, 60f, 30f)
        val snap = LogoGridMath.snapMove(box, emptyList(), listOf(vGuide, hGuide), emptyList())
        assertEquals(5f, snap.dx, 0.0001f)
        assertEquals(-5f, snap.dy, 0.0001f)
        assertTrue(snap.catches.all { it.kind == SnapKind.GUIDE })
        assertEquals(2, snap.catches.size)

        // A free-angle guide pulls the box centre onto the line along its normal.
        val diag = GuideRules.line("gd", 0f, 0f, 100f, 100f) // y = x
        val b = SpacingBox("b", 96f, 104f, 20f, 20f) // centre (106, 114), 4 dp under the line
        val on = LogoGridMath.snapMove(b, emptyList(), listOf(diag), emptyList())
        assertTrue(on.caught)
        val ncx = b.centerX + on.dx
        val ncy = b.centerY + on.dy
        assertEquals(ncx, ncy, 0.001f) // centre sits exactly on y = x
        assertEquals(SnapKind.GUIDE, on.catches.first().kind)
    }

    @Test
    fun dragSnapsToObjectEdgesWithin8Dp() {
        val other = SpacingBox("o", 200f, 100f, 80f, 80f)
        val box = SpacingBox("a", 133f, 160f, 65f, 40f) // right 198, 2 dp from 200
        val snap = LogoGridMath.snapMove(box, emptyList(), emptyList(), listOf(other))
        assertTrue(snap.caught)
        assertEquals(2f, snap.dx, 0.0001f)
        assertEquals(SnapKind.EDGE, snap.catches.first { it.isVertical }.kind)
        assertEquals(200f, snap.catches.first { it.isVertical }.position, 0.0001f)
        // 9 dp from the edge: no catch.
        val far = SpacingBox("a", 126f, 260f, 65f, 40f)
        assertFalse(LogoGridMath.snapMove(far, emptyList(), emptyList(), listOf(other)).caught)
    }

    @Test
    fun gridWinsOverGuidesAndEdgesWhenBothAreInReach() {
        val grid = LogoGridMath.squareLines(w, h, LogoGridSettings(squareCell = 40f))
        val edge = SpacingBox("o", 41.5f, 500f, 50f, 50f)
        val guide = GuideRules.line("gv", 42.5f, 0f, 42.5f, 700f)
        val box = SpacingBox("a", 38f, 200f, 20f, 20f) // 2 from grid 40, 1.5 from 41.5 edge, .5 from guide
        val snap = LogoGridMath.snapMove(box, grid, listOf(guide), listOf(edge))
        assertEquals(2f, snap.dx, 0.0001f)
        assertEquals(SnapKind.GRID, snap.catches.first { it.isVertical }.kind)
    }
}
