package com.example.inkstudio

import com.example.inkstudio.engine.touch.EditorGuide
import com.example.inkstudio.engine.touch.GuideKind
import com.example.inkstudio.engine.touch.GuideRules
import com.example.inkstudio.engine.touch.LogoGridSettings
import com.example.inkstudio.engine.touch.MatchKind
import com.example.inkstudio.engine.touch.SmartGuides
import com.example.inkstudio.engine.touch.SpacingAxis
import com.example.inkstudio.engine.touch.SpacingBox
import com.example.inkstudio.engine.touch.SpacingMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Phase C: full smart guides and snapping (candidates, matches, tolerance, gaps, filters). */
class SmartGuidesTest {
    private val bw = 400f
    private val bh = 700f

    private fun box(id: String, x: Float, y: Float, w: Float, h: Float) = SpacingBox(id, x, y, w, h)

    private fun cands(
        moving: SpacingBox,
        others: List<SpacingBox> = emptyList(),
        guides: List<EditorGuide> = emptyList(),
        logo: LogoGridSettings? = null,
        includeGrid: Boolean = false,
        includeSmart: Boolean = true,
        view: SmartGuides.SnapView? = null
    ) = SmartGuides.collectCandidates(
        boardX = 0f, boardY = 0f, boardW = bw, boardH = bh,
        moving = moving, others = others, guides = guides, logo = logo,
        includeGrid = includeGrid, includeSmart = includeSmart, view = view
    )

    // ---- Candidate collection ----

    @Test
    fun candidatesComeFromBoardOthersGuidesAndGrid() {
        val moving = box("m", 100f, 100f, 50f, 50f)
        val other = box("o", 200f, 300f, 80f, 40f)
        val guide = GuideRules.line("g", 320f, 0f, 320f, 700f)
        val logo = LogoGridSettings(visible = true, squareOn = true, squareCell = 100f)
        val list = cands(moving, listOf(other, moving), listOf(guide), logo, includeGrid = true)
        // Board: 3 vertical + 3 horizontal.
        assertEquals(3, list.count { it.kind == MatchKind.ARTBOARD && it.isVertical })
        assertEquals(3, list.count { it.kind == MatchKind.ARTBOARD && !it.isVertical })
        // Other: edges + centre on both axes (6); never the moving box itself.
        assertEquals(6, list.count { it.kind == MatchKind.EDGE || it.kind == MatchKind.CENTRE })
        assertEquals(2, list.count { it.kind == MatchKind.CENTRE })
        assertTrue(list.none { (it.kind == MatchKind.EDGE || it.kind == MatchKind.CENTRE) && (it.position == moving.x || it.position == moving.centerX) })
        // Guide: vertical line at x = 320.
        assertTrue(list.any { it.kind == MatchKind.GUIDE && it.isVertical && it.position == 320f })
        // Grid: lines at 100, 200, 300 across the board (x) and y = 100..600.
        assertEquals(3, list.count { it.kind == MatchKind.GRID && it.isVertical })
        assertEquals(6, list.count { it.kind == MatchKind.GRID && !it.isVertical })
        // Grid lines are only added when the grid is on and snap-to-grid is on.
        assertTrue(cands(moving, listOf(other), listOf(guide), logo, includeGrid = false).none { it.kind == MatchKind.GRID })
        assertTrue(cands(moving, listOf(other), listOf(guide), logo.copy(visible = false), includeGrid = true).none { it.kind == MatchKind.GRID })
        // Both toggles off: no candidates at all.
        assertTrue(SmartGuides.collectCandidates(0f, 0f, bw, bh, moving, includeGrid = false, includeSmart = false).isEmpty())
    }

    @Test
    fun zeroSizeHiddenOrLockedObjectsAreNeverCandidates() {
        val moving = box("m", 0f, 0f, 10f, 10f)
        val others = listOf(
            box("a", 100f, 100f, 50f, 50f),
            box("zero", 300f, 150f, 0f, 40f)
        )
        val list = cands(moving, others)
        assertTrue(list.any { it.isVertical && it.position == 100f })
        assertFalse(list.any { (it.kind == MatchKind.EDGE || it.kind == MatchKind.CENTRE) && it.position == 300f })
        // 6 board candidates + 6 from the single real other object; the zero-size one adds nothing.
        assertEquals(12, list.size)
    }

    @Test
    fun nearFingerFilterDropsFarObjectsAndCapsTheRest() {
        // View: 100 x 100 world units centred on (50, 50). 1.5 screens = 150 x 150 -> x in [-25, 125].
        val view = SmartGuides.SnapView(0f, 0f, 100f, 100f)
        val moving = box("m", 10f, 10f, 30f, 30f)
        val near = box("near", 60f, 40f, 20f, 20f)
        val edge = box("edge", 120f, 40f, 10f, 10f) // touches x = 125..? right side at 125 -> inside 1.5 screens
        val far = box("far", 400f, 400f, 20f, 20f)
        val list = cands(moving, listOf(near, edge, far), view = view)
        assertTrue(list.any { it.kind == MatchKind.EDGE && it.position == 60f })
        assertTrue(list.any { it.kind == MatchKind.EDGE && it.position == 120f })
        // The far object (400..420) adds nothing; 400 only exists as the board's right edge.
        assertTrue(list.filter { it.position == 400f }.all { it.kind == MatchKind.ARTBOARD })
        assertFalse(list.any { it.kind == MatchKind.EDGE && (it.position == 400f || it.position == 420f || it.position == 410f) })
        assertFalse(list.any { it.position == 420f })
        // nearView boundary.
        assertTrue(SmartGuides.nearView(edge, view))
        assertFalse(SmartGuides.nearView(far, view))
        assertTrue(SmartGuides.nearView(far, null)) // no view = no filter

        // Busy board: 300 objects, all near the finger. Only the nearest MAX_OTHERS count.
        val many = (0 until 300).map { i -> box("o$i", 50f + (i % 20) * 0.5f, 50f + (i / 20) * 0.5f, 4f, 4f) }
        val busy = SmartGuides.collectCandidates(
            0f, 0f, 4000f, 4000f, moving, others = many, includeSmart = true, view = SmartGuides.SnapView(0f, 0f, 200f, 200f)
        )
        assertTrue(busy.size <= SmartGuides.MAX_CANDIDATES)
        // 6 board + at most MAX_OTHERS * 6 object candidates.
        assertTrue(busy.size <= 6 + SmartGuides.MAX_OTHERS * 6)
    }

    // ---- Each match type ----

    @Test
    fun edgeMatchSnapsTheNearestEdgeToTheOtherObjectsEdge() {
        val moving = box("m", 196f, 400f, 50f, 20f) // right = 246, other left = 250 (4 away)
        val other = box("o", 250f, 100f, 80f, 60f)
        val out = SmartGuides.snapMove(moving, cands(moving, listOf(other)), listOf(other))
        assertTrue(out.caughtX)
        assertEquals(4f, out.dx, 0.0001f)
        assertEquals(250f, moving.x + out.dx + 50f, 0.0001f) // exact value
        val g = out.guides.first { it.isVertical }
        assertEquals(SmartGuides.GUIDE_ID_EDGE, g.id)
        assertEquals(250f, g.position, 0.0001f)
        assertEquals("Edge 4", g.label)
    }

    @Test
    fun centreMatchSnapsCentreToCentreAndToTheBoardCentre() {
        val other = box("o", 100f, 100f, 100f, 100f) // centre x = 150, centre y = 150
        val moving = box("m", 122f, 500f, 50f, 20f) // centre x = 147 (3 away), y far from 150.. no y match
        val out = SmartGuides.snapMove(moving, cands(moving, listOf(other)), listOf(other), equalGap = false)
        assertTrue(out.caughtX)
        assertEquals(3f, out.dx, 0.0001f)
        val g = out.guides.first { it.isVertical }
        assertEquals(SmartGuides.GUIDE_ID_CENTRE, g.id)
        assertEquals(150f, g.position, 0.0001f)
        assertEquals("Centre 3", g.label)

        // Board centre (x = 200): box left = 177.5, width 50 -> centre 202.5 (2.5 away).
        val b = box("b", 177.5f, 600f, 50f, 20f)
        val outBoard = SmartGuides.snapMove(b, cands(b, listOf(other)), listOf(other), equalGap = false)
        assertTrue(outBoard.caughtX)
        assertEquals(-2.5f, outBoard.dx, 0.0001f)
        assertEquals(200f, b.x + outBoard.dx + 25f, 0.0001f)
        // The line sits on the board centre; its id is a centre match.
        val bg = outBoard.guides.first { it.isVertical }
        assertEquals(SmartGuides.GUIDE_ID_CENTRE, bg.id)
        assertEquals(200f, bg.position, 0.0001f)
    }

    @Test
    fun boardEdgeGridAndGuideMatches() {
        // Board top edge (y = 0).
        val top = box("t", 50f, 5f, 30f, 20f)
        val outTop = SmartGuides.snapMove(top, cands(top), emptyList(), equalGap = false)
        assertTrue(outTop.caughtY)
        assertEquals(-5f, outTop.dy, 0.0001f)
        assertEquals(SmartGuides.GUIDE_ID_ARTBOARD, outTop.guides.first { !it.isVertical }.id)

        // Grid line: vertical at x = 100.
        val grid = LogoGridSettings(visible = true, squareOn = true, squareCell = 100f)
        val gBox = box("g", 103f, 450f, 20f, 20f)
        val outGrid = SmartGuides.snapMove(gBox, cands(gBox, logo = grid, includeGrid = true), emptyList(), equalGap = false)
        assertTrue(outGrid.caughtX)
        assertEquals(-3f, outGrid.dx, 0.0001f)
        assertEquals(SmartGuides.GUIDE_ID_GRID, outGrid.guides.first { it.isVertical }.id)
        assertEquals(100f, gBox.x + outGrid.dx, 0.0001f)

        // Guide line: horizontal at y = 333.
        val hg = GuideRules.line("h", 0f, 333f, 400f, 333f)
        val gd = box("d", 50f, 330f, 20f, 20f) // top 330, 3 above 333
        val outGuide = SmartGuides.snapMove(gd, cands(gd, guides = listOf(hg)), emptyList(), guides = listOf(hg), equalGap = false)
        assertTrue(outGuide.caughtY)
        assertEquals(3f, outGuide.dy, 0.0001f)
        assertEquals(SmartGuides.GUIDE_ID_GUIDE, outGuide.guides.first { !it.isVertical }.id)
        assertEquals(333f, gd.y + outGuide.dy, 0.0001f)
    }

    @Test
    fun angledGuidePullsTheCentreOntoTheLine() {
        val diag = GuideRules.line("d", 0f, 0f, 100f, 100f) // y = x
        val moving = box("m", 96f, 104f, 20f, 20f) // centre (106, 114): 4 dp under the line
        val out = SmartGuides.snapMove(moving, cands(moving, guides = listOf(diag)), emptyList(), guides = listOf(diag), equalGap = false)
        assertTrue(out.caughtX && out.caughtY)
        val cx = moving.centerX + out.dx
        val cy = moving.centerY + out.dy
        assertEquals(cx, cy, 0.001f)
        val g = out.guides.first()
        assertEquals(SmartGuides.GUIDE_ID_GUIDE, g.id)
        assertFalse(g.x2.isNaN())
        assertFalse(g.y2.isNaN())
        assertEquals(4f * kotlin.math.sqrt(2f), kotlin.math.hypot(out.dx, out.dy), 0.01f) // 4 dp at 45 degrees
    }

    // ---- Tolerance and exact value ----

    @Test
    fun snapToleranceIs8DpInclusiveAndTakesTheExactValue() {
        val other = box("o", 100f, 100f, 100f, 100f) // left edge x = 100, right edge x = 200
        // Moving left edge 8 dp from x = 100: catches and lands exactly on 100.
        val at = box("m", 108f, 300f, 30f, 30f)
        val hit = SmartGuides.snapMove(at, cands(at, listOf(other)), listOf(other), equalGap = false)
        assertTrue(hit.caughtX)
        assertEquals(-8f, hit.dx, 0.0001f)
        assertEquals(100f, at.x + hit.dx, 0.0001f)
        // 8.5 dp away: no catch, the box stays where the finger is.
        val out = box("m", 108.5f, 300f, 30f, 30f)
        val miss = SmartGuides.snapMove(out, cands(out, listOf(other)), listOf(other), equalGap = false)
        assertFalse(miss.caughtX)
        assertEquals(0f, miss.dx, 0.0001f)
        assertEquals(108.5f, out.x + miss.dx, 0.0001f)
    }

    @Test
    fun edgeMatchWinsOverEqualSpacingOnTheSameAxis() {
        // Two neighbours at x 0..50 and 150..200 (gap 100). Moving box sits between them at
        // the same gap as a third pair to the right; the edge match must win.
        val a = box("a", 260f, 0f, 40f, 40f)
        val b = box("b", 310f, 0f, 40f, 40f) // pair gap 10
        val moving = box("m", 214f, 0f, 40f, 40f) // left 214: 6 from a.left? no; right 254 -> 6 from a.left = 260
        val out = SmartGuides.snapMove(moving, cands(moving, listOf(a, b)), listOf(a, b), equalGap = true)
        assertTrue(out.caughtX)
        assertEquals(6f, out.dx, 0.0001f)
        assertEquals(SmartGuides.GUIDE_ID_EDGE, out.guides.first { it.isVertical }.id)
    }

    // ---- Equal spacing ----

    @Test
    fun equalGapBetweenTwoNeighboursSnapsHalfTheDifferenceAndDrawsTheBracket() {
        // Neighbours: left box ends at x = 100, right box starts at x = 200. Moving box 20 wide.
        val left = box("l", 60f, 0f, 40f, 100f) // right = 100
        val right = box("r", 200f, 0f, 40f, 100f) // left = 200
        val moving = box("m", 122f, 10f, 20f, 80f) // before gap 22, after gap 58
        val others = listOf(left, right)

        // Too far from equal (difference 36 > 2*threshold): no gap snap.
        val gapsFar = SpacingMath.nearestGaps(moving, others, SpacingAxis.HORIZONTAL)!!
        assertEquals(22f, gapsFar.first, 0.0001f)
        assertEquals(58f, gapsFar.second, 0.0001f)

        // Move close to the middle: before = 41, after = 39 -> delta -1 -> both 40.
        val near = box("m", 141f, 10f, 20f, 80f)
        val out = SmartGuides.gapMatches(near, others, SpacingAxis.HORIZONTAL)
        assertNotNull(out)
        assertEquals(-1f, out!!.delta, 0.0001f)
        assertEquals("= 40", out.label)
        val fixed = near.copy(x = near.x + out.delta)
        assertEquals(40f, fixed.x - 100f, 0.0001f)
        assertEquals(40f, 200f - fixed.right, 0.0001f)
        // Two gap lines (with the distance label) and the equal-spacing bracket.
        val gapLines = out.guides.filter { it.id == SmartGuides.GUIDE_ID_GAP }
        assertEquals(2, gapLines.size)
        assertEquals("40", gapLines[0].label)
        val bracket = out.guides.first { it.id == SmartGuides.GUIDE_ID_EQUAL }
        assertFalse(bracket.isVertical) // horizontal gap run along x at the box's centre y
        assertEquals(100f, bracket.start, 0.0001f)
        assertEquals(200f, bracket.end, 0.0001f) // spans the before gap, the box and the after gap: 100..200

        // Same delta as the shared spacing maths.
        assertEquals(SpacingMath.snapGapDelta(near, others, SpacingAxis.HORIZONTAL, 8f)!!, out.delta, 0.0001f)

        // Outside the tolerance (difference 18 -> delta 9 > 8): no snap.
        val far = box("m", 131f, 10f, 20f, 80f) // before 31, after 49 -> delta 9
        assertNull(SmartGuides.gapMatches(far, others, SpacingAxis.HORIZONTAL))
    }

    @Test
    fun dragSnapsToEqualGapWhenNoEdgeOrCentreCatches() {
        val left = box("l", 60f, 0f, 40f, 100f)
        val right = box("r", 200f, 0f, 40f, 100f)
        val moving = box("m", 141f, 10f, 20f, 80f)
        val out = SmartGuides.snapMove(moving, emptyList(), listOf(left, right), equalGap = true)
        assertFalse(out.caughtX)
        assertEquals(-1f, out.dx, 0.0001f)
        assertEquals("= 40", out.label)
        assertTrue(out.guides.any { it.id == SmartGuides.GUIDE_ID_GAP })
        assertTrue(out.guides.any { it.id == SmartGuides.GUIDE_ID_EQUAL })
        // Equal spacing off: no pull.
        val off = SmartGuides.snapMove(moving, emptyList(), listOf(left, right), equalGap = false)
        assertEquals(0f, off.dx, 0.0001f)
        assertTrue(off.guides.isEmpty())
    }

    @Test
    fun sameGapAsANeighbourPairElsewhereSnapsToThatGap() {
        // Pair to the right: a ends 310, b starts 330 -> gap 20.
        val a = box("a", 270f, 0f, 40f, 40f)
        val b = box("b", 330f, 0f, 40f, 40f)
        // Moving box after nothing before, last neighbour a: moving.left = 326 -> gap after a = 16 (4 from 20).
        val moving = box("m", 326f, 0f, 40f, 40f)
        val out = SmartGuides.gapMatches(moving, listOf(a, b), SpacingAxis.HORIZONTAL)
        assertNotNull(out)
        assertEquals(4f, out!!.delta, 0.0001f)
        assertEquals("= 20", out.label)
        val fixed = moving.copy(x = moving.x + out.delta)
        assertEquals(20f, fixed.x - a.right, 0.0001f) // same gap as the pair
        assertTrue(out.guides.any { it.id == SmartGuides.GUIDE_ID_EQUAL })
        assertTrue(out.guides.any { it.id == SmartGuides.GUIDE_ID_GAP && it.label == "20" })
    }

    // ---- Draw snapping ----

    @Test
    fun drawPointSnapsStartAndEndToTheNearestCandidatePerAxis() {
        val other = box("o", 100f, 100f, 100f, 100f) // edges 100 and 200, centre 150
        val list = cands(box("draw", 0f, 0f, 0f, 0f), listOf(other))
        val p = SmartGuides.snapPoint(103f, 197f, list)
        assertEquals(100f, p.x, 0.0001f) // 3 from other's left edge
        assertEquals(200f, p.y, 0.0001f) // 3 from other's bottom edge
        assertEquals(2, p.guides.size)
        assertTrue(p.guides.any { it.isVertical && it.id == SmartGuides.GUIDE_ID_EDGE && it.position == 100f })
        assertTrue(p.guides.any { !it.isVertical && it.position == 200f })
        assertEquals("Edge 3", p.label)
        // 8 dp catches, 8.5 dp does not.
        assertEquals(100f, SmartGuides.snapPoint(108f, 300f, list).x, 0.0001f)
        val miss = SmartGuides.snapPoint(108.5f, 300f, list)
        assertEquals(108.5f, miss.x, 0.0001f)
        assertTrue(miss.guides.none { it.isVertical })
        // Centre-only candidates never catch a draw point (no object centre match).
        val centreOnly = list.filter { it.centreOnly }
        assertTrue(centreOnly.isNotEmpty())
        val atCentre = SmartGuides.snapPoint(150f, 150f, centreOnly)
        assertTrue(atCentre.guides.isEmpty())
    }

    // ---- Resize snapping ----

    // ---- Machine wiring: draw tool start point and canvas drag ----

    @Test
    fun penTapAndRectDrawSnapTheirStartPointThroughTheGestureMachine() {
        val board = com.example.inkstudio.model.Artboard("ab", "Board", 0f, 0f, bw, bh)
        val other = com.example.inkstudio.model.SceneNode(
            id = "rect1", name = "rect1", type = com.example.inkstudio.model.NodeType.RECT,
            x = 100f, y = 100f, width = 100f, height = 100f
        )
        fun ctxFor(tool: com.example.inkstudio.model.ToolId) = com.example.inkstudio.ui.canvas.CanvasGestureContext(
            canvasWidth = 400f, canvasHeight = 800f, artboard = board,
            viewport = com.example.inkstudio.model.CanvasViewport(0f, 0f, 1f, 0f),
            nodes = listOf(other), selectedIds = emptyList(), activeTool = tool,
            snapToGrid = false, smartGuidesEnabled = true
        )
        // Tap at world (103, 197): 3 from the rect's left edge (100) and 3 from its bottom (200).
        // Both axes must catch and pull to the exact edges.
        for (tool in listOf(com.example.inkstudio.model.ToolId.PEN, com.example.inkstudio.model.ToolId.RECT)) {
            val m = com.example.inkstudio.ui.canvas.CanvasGestureMachine()
            val ctx = ctxFor(tool)
            val p = com.example.inkstudio.ui.canvas.canvasWorldToScreen(
                com.example.inkstudio.ui.canvas.CanvasPoint(103f, 197f), ctx.viewport, ctx.artboard, ctx.canvasWidth, ctx.canvasHeight
            )
            val actions = m.onPointerDown(ctx, 1, p.x, p.y, 1000L)
            val guides = actions.filterIsInstance<com.example.inkstudio.ui.canvas.CanvasGestureAction.SetGuides>().lastOrNull()?.guides ?: emptyList()
            assertTrue("$tool must show a catch line", guides.isNotEmpty())
            assertTrue(guides.any { it.id == SmartGuides.GUIDE_ID_EDGE && it.isVertical && it.position == 100f })
            assertTrue(guides.any { it.id == SmartGuides.GUIDE_ID_EDGE && !it.isVertical && it.position == 200f })
            val point = if (tool == com.example.inkstudio.model.ToolId.PEN) {
                val a = actions.filterIsInstance<com.example.inkstudio.ui.canvas.CanvasGestureAction.AppendPenPoint>().last()
                a.x to a.y
            } else {
                val d = actions.filterIsInstance<com.example.inkstudio.ui.canvas.CanvasGestureAction.SetDraftShape>().last().rect!!
                d.left to d.top
            }
            assertEquals(100f, point.first, 0.001f) // left edge caught exactly
            assertEquals(200f, point.second, 0.001f) // bottom edge caught exactly (197 -> 200)
        }
    }

    @Test
    fun resizeSnapsTheMovingEdgeToTheSameCandidates() {
        val other = box("o", 100f, 100f, 100f, 100f) // right edge 200, bottom 200
        val box = box("m", 120f, 120f, 76f, 60f) // right 196 (4 from 200), bottom 180 (20 from 200)
        val list = cands(box, listOf(other))
        val se = SmartGuides.snapResize(box, "se", list)
        assertEquals(4f, se.dx, 0.0001f) // right edge -> 200
        assertEquals(0f, se.dy, 0.0001f)
        assertEquals(200f, box.x + box.width + se.dx, 0.0001f)
        val g = se.guides.first { it.isVertical }
        assertEquals(SmartGuides.GUIDE_ID_EDGE, g.id)
        assertEquals(200f, g.position, 0.0001f)

        // West edge: left = 104 is 4 from other's left = 100 -> moves left by -4, width +4.
        val west = box("m", 104f, 300f, 60f, 40f)
        val w = SmartGuides.snapResize(west, "nw", cands(west, listOf(other)))
        assertEquals(-4f, w.dx, 0.0001f)
        assertEquals(100f, west.x + w.dx, 0.0001f)
        assertEquals(64f, west.width - w.dx, 0.0001f)

        // South edge snaps to the other's bottom (y = 200): bottom 203 -> -3.
        val s = box("m", 300f, 150f, 40f, 53f)
        val south = SmartGuides.snapResize(s, "se", cands(s, listOf(other)))
        assertEquals(-3f, south.dy, 0.0001f)
        assertEquals(200f, s.y + s.height + south.dy, 0.0001f)

        // Tolerance: 8.5 dp does not catch.
        val far = box("m", 120f, 120f, 71.5f, 60f) // right 191.5: 8.5 from 200
        assertEquals(0f, SmartGuides.snapResize(far, "se", cands(far, listOf(other), includeSmart = true)).dx, 0.0001f)
    }

    @Test
    fun resizeSnapsToBoardAndGridCandidatesToo() {
        val grid = LogoGridSettings(visible = true, squareOn = true, squareCell = 50f)
        val b = box("m", 150f, 450f, 48f, 20f) // right 198 (2 from grid 200)
        val out = SmartGuides.snapResize(b, "e", cands(b, logo = grid, includeGrid = true, includeSmart = false))
        assertEquals(2f, out.dx, 0.0001f)
        assertEquals(SmartGuides.GUIDE_ID_GRID, out.guides.first().id)
        // Board bottom (700): bottom 695 -> +5.
        val c = box("t", 10f, 600f, 20f, 95f)
        val outBoard = SmartGuides.snapResize(c, "s", cands(c, includeSmart = true))
        assertEquals(5f, outBoard.dy, 0.0001f)
        assertEquals(700f, c.y + c.height + outBoard.dy, 0.0001f)
        assertEquals(SmartGuides.GUIDE_ID_ARTBOARD, outBoard.guides.first().id)
    }

}
