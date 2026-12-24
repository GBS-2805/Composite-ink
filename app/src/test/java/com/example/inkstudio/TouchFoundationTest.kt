package com.example.inkstudio

import com.example.inkstudio.engine.touch.CommandStack
import com.example.inkstudio.engine.touch.EditorCommand
import com.example.inkstudio.engine.touch.EditorGuide
import com.example.inkstudio.engine.touch.FingerHitTest
import com.example.inkstudio.engine.touch.GestureRouter
import com.example.inkstudio.engine.touch.GuideColorRole
import com.example.inkstudio.engine.touch.GuideKind
import com.example.inkstudio.engine.touch.GuideRules
import com.example.inkstudio.engine.touch.HandleHit
import com.example.inkstudio.engine.touch.HitKind
import com.example.inkstudio.engine.touch.HitNode
import com.example.inkstudio.engine.touch.PathKernel
import com.example.inkstudio.engine.touch.RouterAction
import com.example.inkstudio.engine.touch.RouterNode
import com.example.inkstudio.engine.touch.RouterTool
import com.example.inkstudio.engine.touch.SelectionModel
import com.example.inkstudio.engine.touch.TouchBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Phase 0 foundation: path kernel, finger hit test, gesture router, selection, command stack, guides. */
class TouchFoundationTest {

    // ---------------------------------------------------------------- helpers

    private fun node(id: String, x: Float = 100f, y: Float = 100f, w: Float = 80f, h: Float = 60f, text: Boolean = false, group: String? = null) =
        RouterNode(id, TouchBounds.of(x, y, w, h), isText = text, groupId = group)

    private fun tap(router: GestureRouter, tool: RouterTool, x: Float, y: Float, t: Long, nodes: List<RouterNode>, sel: List<String>): List<RouterAction> {
        val out = mutableListOf<RouterAction>()
        out += router.down(tool, x, y, 1, t, nodes, sel)
        out += router.up(x, y, 1, t + 40)
        return out
    }

    // ---------------------------------------------------------------- kernel

    @Test
    fun kernelBuildsEveryShapeAsAPath() {
        val rect = PathKernel.rectPath(10f, 20f, 80f, 40f)
        assertTrue(rect.closed)
        assertEquals(4, rect.points.size)
        assertEquals(TouchBounds(10f, 20f, 90f, 60f), PathKernel.bounds(rect))

        val ellipse = PathKernel.ellipsePath(50f, 50f, 20f, 10f)
        assertTrue(ellipse.closed)
        assertEquals(4, ellipse.points.size)
        assertEquals(TouchBounds(30f, 40f, 70f, 60f), PathKernel.bounds(ellipse))
        // Outgoing handle of the top point points right; incoming points left.
        assertTrue(ellipse.points[0].outX > 50f && ellipse.points[0].inX < 50f)

        val line = PathKernel.linePath(0f, 0f, 30f, 40f)
        assertFalse(line.closed)
        assertEquals(listOf(0f to 0f, 30f to 40f), PathKernel.flatPoints(line))

        val poly = PathKernel.polygonPath(listOf(0f to 0f, 10f to 0f, 5f to 10f), fill = "#FF0000")
        assertEquals(3, poly.points.size)
        assertEquals("#FF0000", poly.fill)
        assertEquals(TouchBounds(0f, 0f, 10f, 10f), PathKernel.bounds(poly))
    }

    @Test
    fun boundsTreatAnchorsOnlyAndSupportUnionAndIntersection() {
        val ellipse = PathKernel.ellipsePath(0f, 0f, 10f, 10f)
        // Handles sit at 5.5 units but anchors define the box.
        assertEquals(TouchBounds(-10f, -10f, 10f, 10f), PathKernel.bounds(ellipse))
        val a = TouchBounds(0f, 0f, 10f, 10f)
        val b = TouchBounds(5f, 5f, 20f, 20f)
        assertEquals(TouchBounds(0f, 0f, 20f, 20f), TouchBounds.union(a, b))
        assertTrue(a.intersects(b))
        assertFalse(TouchBounds(0f, 0f, 4f, 4f).intersects(b))
        assertTrue(a.contains(10f, 10f))
        assertFalse(a.contains(10.1f, 10f))
    }

    // ---------------------------------------------------------------- hit test

    @Test
    fun hitTestHandlesWinFirstWithA48DpTarget() {
        val n = HitNode("a", TouchBounds.of(0f, 0f, 100f, 100f))
        val handles = listOf(HandleHit("a", "se", 100f, 100f))
        // 24 dp from the handle is inside (48 dp across).
        val near = FingerHitTest.hit(76f, 100f, listOf(n), listOf("a"), handles)
        assertEquals(HitKind.HANDLE, near.kind)
        assertEquals("se", near.handle)
        // 25 dp away misses the handle and falls through to the body.
        val far = FingerHitTest.hit(75f, 100f, listOf(n), listOf("a"), handles)
        assertEquals(HitKind.NODE, far.kind)
        assertEquals("a", far.nodeId)
    }

    @Test
    fun hitTestPointToleranceIs22DpRaisedTo48DpMinimum() {
        val n = HitNode("a", TouchBounds.of(0f, 0f, 100f, 100f), points = listOf(50f to 50f, 90f to 90f), closed = false)
        // 24 dp radius effective (48 dp target), even though the nominal tolerance is 22.
        assertEquals(HitKind.POINT, FingerHitTest.hit(74f, 50f, listOf(n), listOf("a")).kind)
        assertEquals(0, FingerHitTest.hit(74f, 50f, listOf(n), listOf("a")).pointIndex)
        assertEquals(HitKind.NODE, FingerHitTest.hit(75f, 50f, listOf(n), listOf("a")).kind)
        assertEquals(22f, FingerHitTest.POINT_TOLERANCE_DP)
        assertEquals(24f, FingerHitTest.pointRadius(), 0.001f)
    }

    @Test
    fun hitTestEdgeToleranceIs16DpAndOnlyForSelected() {
        val points = listOf(0f to 0f, 100f to 0f)
        val n = HitNode("a", TouchBounds.of(0f, 0f, 100f, 100f), points = points)
        // 16 dp above the top edge hits an EDGE of the selected node.
        assertEquals(HitKind.EDGE, FingerHitTest.hit(50f, 16f, listOf(n), listOf("a")).kind)
        // 17 dp above falls inside the body → NODE.
        assertEquals(HitKind.NODE, FingerHitTest.hit(50f, 17f, listOf(n), listOf("a")).kind)
        // When not selected the edge band is not a point/edge hit.
        assertEquals(HitKind.NODE, FingerHitTest.hit(50f, 16f, listOf(n), emptyList()).kind)
        // Outside the body and not selected → EMPTY.
        assertEquals(HitKind.EMPTY, FingerHitTest.hit(50f, -10f, listOf(n), emptyList()).kind)
    }

    @Test
    fun hitTestOrderIsHandlesThenSelectedPointsAndEdgesThenTopmostNode() {
        val top = HitNode("top", TouchBounds.of(40f, 40f, 40f, 40f))
        val bottom = HitNode("bottom", TouchBounds.of(0f, 0f, 120f, 120f), points = listOf(60f to 60f, 10f to 10f))
        val nodes = listOf(bottom, top) // top is last → topmost
        // Body tap in the overlap picks the topmost node.
        assertEquals("top", FingerHitTest.hit(60f, 60f, nodes, emptyList()).nodeId)
        // With bottom selected, its point wins over the topmost body.
        val selected = FingerHitTest.hit(60f, 60f, nodes, listOf("bottom"))
        assertEquals(HitKind.POINT, selected.kind)
        assertEquals("bottom", selected.nodeId)
        // A handle wins over everything.
        val handled = FingerHitTest.hit(60f, 60f, nodes, listOf("bottom"), listOf(HandleHit("top", "rotate", 60f, 60f)))
        assertEquals(HitKind.HANDLE, handled.kind)
        assertEquals("top", handled.nodeId)
        // Empty space.
        assertEquals(HitKind.EMPTY, FingerHitTest.hit(300f, 300f, nodes, listOf("bottom")).kind)
    }

    @Test
    fun hitTestClosesPolygonEdgesAndScalesToleranceForZoom() {
        val tri = HitNode("tri", TouchBounds.of(0f, 0f, 100f, 100f), points = listOf(0f to 0f, 100f to 0f, 50f to 100f), closed = true)
        // Closing edge (50,100) → (0,0): a point near its midpoint hits EDGE.
        // (45, 70) sits about 9 world units from the closing edge.
        val hit = FingerHitTest.hit(45f, 70f, listOf(tri), listOf("tri"))
        assertEquals(HitKind.EDGE, hit.kind)
        // At zoom 2, 16 screen dp is 8 world units: 9 world units away misses the edge.
        val zoomed = FingerHitTest.hit(45f, 70f, listOf(tri), listOf("tri"), toleranceScale = 0.5f)
        assertEquals(HitKind.NODE, zoomed.kind)
        assertEquals(0.5f * 16f, FingerHitTest.edgeTolerance(0.5f), 0.001f)
    }

    // ---------------------------------------------------------------- router: select tool

    @Test
    fun routerEmptyDragPansAndEmptyTapClears() {
        val r = GestureRouter()
        val nodes = listOf(node("a"))
        // Drag on empty: pan, no selection change.
        r.down(RouterTool.SELECT, 300f, 300f, 1, 0L, nodes, listOf("a"))
        assertTrue(r.move(306f, 300f, 1, 10L).isEmpty()) // under 8dp slop
        val pan = r.move(330f, 320f, 1, 20L).filterIsInstance<RouterAction.PanBy>()
        assertEquals(30f, pan.first().dxDp)
        val more = r.move(340f, 325f, 1, 30L).filterIsInstance<RouterAction.PanBy>()
        assertEquals(10f, more.first().dxDp)
        assertEquals(5f, more.first().dyDp)
        assertTrue(r.up(340f, 325f, 1, 40L).isEmpty())
        assertEquals("NONE", r.routing)

        // Single tap on empty clears selection.
        val tapOut = tap(r, RouterTool.SELECT, 300f, 600f, 400L, nodes, listOf("a"))
        assertTrue(tapOut.contains(RouterAction.ClearSelection))
        assertFalse(tapOut.any { it is RouterAction.Select })
    }

    @Test
    fun routerSlopSeparatesTapFromDragAt8Dp() {
        val r = GestureRouter()
        val nodes = listOf(node("a", 100f, 100f))
        // Move 8dp or less: still a tap, selects on release.
        val out = mutableListOf<RouterAction>()
        out += r.down(RouterTool.SELECT, 120f, 120f, 1, 0L, nodes, emptyList())
        out += r.move(128f, 120f, 1, 20L)
        assertEquals("PENDING", r.routing)
        out += r.up(128f, 120f, 1, 40L)
        assertTrue(out.filterIsInstance<RouterAction.MoveSelection>().isEmpty())
        assertEquals(listOf("a"), out.filterIsInstance<RouterAction.Select>().last().ids)

        // 8.5dp is a drag.
        val r2 = GestureRouter()
        r2.down(RouterTool.SELECT, 120f, 120f, 1, 0L, nodes, listOf("a"))
        val drag = r2.move(128.5f, 120f, 1, 20L)
        assertTrue(drag.any { it is RouterAction.MoveSelection })
        assertEquals("DRAG", r2.routing)
        r2.up(128.5f, 120f, 1, 40L)
        assertEquals("NONE", r2.routing)
    }

    @Test
    fun routerTapOnItemSelectsAndGroupMembersComeTogether() {
        val r = GestureRouter()
        val nodes = listOf(node("a", group = "g"), node("b", x = 200f, group = "g"), node("c", x = 400f))
        val out = tap(r, RouterTool.SELECT, 120f, 120f, 0L, nodes, listOf("c"))
        assertEquals(listOf("a", "b"), out.filterIsInstance<RouterAction.Select>().single().ids)

        val out2 = tap(r, RouterTool.SELECT, 420f, 120f, 1000L, nodes, emptyList())
        assertEquals(listOf("c"), out2.filterIsInstance<RouterAction.Select>().single().ids)
    }

    @Test
    fun routerDragSelectedItemMovesWholeSelectionAndSitsInSelection() {
        val r = GestureRouter()
        val nodes = listOf(node("a"), node("b", 200f, 100f))
        r.down(RouterTool.SELECT, 120f, 120f, 1, 0L, nodes, listOf("a", "b"))
        val first = r.move(140f, 130f, 1, 20L)
        assertFalse("dragging an already-selected item must not re-select", first.any { it is RouterAction.Select })
        val move = first.filterIsInstance<RouterAction.MoveSelection>().single()
        assertEquals(20f, move.dxDp)
        assertEquals(10f, move.dyDp)
    }

    @Test
    fun routerDragKeepsAChildThatWasSelectedAloneByTheLayersSheet() {
        val r = GestureRouter()
        val nodes = listOf(node("a", group = "g"), node("b", x = 200f, group = "g"), node("c", x = 400f))
        // Layers sheet selected child "a" alone; the finger starts on sibling "b".
        r.down(RouterTool.SELECT, 220f, 120f, 1, 0L, nodes, listOf("a"))
        val out = r.move(250f, 140f, 1, 20L)
        assertTrue("no re-selection to the whole group", out.none { it is RouterAction.Select })
        val move = out.filterIsInstance<RouterAction.MoveSelection>().single()
        assertEquals(30f, move.dxDp)
        assertEquals(20f, move.dyDp)
        // A tap on the group keeps the lone child selected too.
        val r3 = GestureRouter()
        val out3 = tap(r3, RouterTool.SELECT, 220f, 120f, 0L, nodes, listOf("a"))
        assertEquals(listOf("a"), out3.filterIsInstance<RouterAction.Select>().single().ids)
        // Without a lone child selected, grabbing a member takes the whole group as before.
        val r2 = GestureRouter()
        r2.down(RouterTool.SELECT, 220f, 120f, 1, 0L, nodes, listOf("c"))
        val out2 = r2.move(250f, 120f, 1, 20L)
        assertEquals(listOf("a", "b"), out2.filterIsInstance<RouterAction.Select>().single().ids)
    }

    @Test
    fun routerDragUnselectedItemSelectsItFirstThenMovesIt() {
        val r = GestureRouter()
        val nodes = listOf(node("a"), node("b", 200f, 100f))
        r.down(RouterTool.SELECT, 220f, 120f, 1, 0L, nodes, listOf("a"))
        val out = r.move(240f, 120f, 1, 20L)
        val selectIdx = out.indexOfFirst { it is RouterAction.Select }
        val moveIdx = out.indexOfFirst { it is RouterAction.MoveSelection }
        assertTrue("select happens on the first drag action", selectIdx == 0)
        assertTrue("move follows the select", moveIdx == 1)
        assertEquals(listOf("b"), (out[0] as RouterAction.Select).ids)
        assertEquals(20f, (out[1] as RouterAction.MoveSelection).dxDp)
        // Selection does not change on down before the slop is passed.
        val r2 = GestureRouter()
        r2.down(RouterTool.SELECT, 220f, 120f, 1, 0L, nodes, listOf("a"))
        assertEquals("PENDING", r2.routing)
    }

    @Test
    fun routerDoubleTapTextStartsTextEdit() {
        val r = GestureRouter()
        val nodes = listOf(node("t", 100f, 100f, text = true))
        tap(r, RouterTool.SELECT, 120f, 120f, 0L, nodes, emptyList())
        val out = mutableListOf<RouterAction>()
        out += r.down(RouterTool.SELECT, 122f, 121f, 1, 150L, nodes, listOf("t"))
        out += r.up(122f, 121f, 1, 190L)
        assertTrue(out.any { it is RouterAction.StartTextEdit && it.nodeId == "t" })
    }

    @Test
    fun routerDoubleTapShapeSelectsAndZooms() {
        val r = GestureRouter()
        val nodes = listOf(node("a"))
        tap(r, RouterTool.SELECT, 120f, 120f, 0L, nodes, emptyList())
        val out = r.down(RouterTool.SELECT, 122f, 120f, 1, 150L, nodes, listOf("a"))
        assertTrue(out.any { it is RouterAction.ZoomToSelection && it.nodeId == "a" })
        // Already selected: no second Select.
        assertTrue(out.none { it is RouterAction.Select })
    }

    @Test
    fun routerDoubleTapOnEmptyHoldsAndDrawsMarqueeWithoutClearingSelection() {
        val r = GestureRouter()
        val nodes = listOf(node("a", 50f, 50f), node("b", 300f, 300f), node("c", 500f, 500f))
        val sel = listOf("c")
        // First tap on empty clears as usual and remembers the point.
        val first = tap(r, RouterTool.SELECT, 100f, 320f, 0L, nodes, sel)
        assertTrue(first.contains(RouterAction.ClearSelection))
        // Second tap within the window at the same point: no ClearSelection.
        val down = r.down(RouterTool.SELECT, 102f, 321f, 1, 120L, nodes, sel)
        assertTrue(down.none { it is RouterAction.ClearSelection })
        assertEquals("PENDING", r.routing)
        // Holding and dragging draws the box from the first tap point.
        val drag = r.move(600f, 620f, 1, 200L)
        val box = drag.filterIsInstance<RouterAction.Marquee>().last().rect
        assertNotNull(box)
        assertEquals(TouchBounds(100f, 320f, 600f, 620f), box)
        assertEquals("MARQUEE", r.routing)
        // Release selects only the intersecting nodes and clears the live box.
        val up = r.up(600f, 620f, 1, 240L)
        assertTrue(up.any { it is RouterAction.Marquee && it.rect == null })
        assertEquals(listOf("b", "c"), up.filterIsInstance<RouterAction.Select>().single().ids)
        assertTrue("marquee never emits ClearSelection", up.none { it is RouterAction.ClearSelection })
        assertFalse(r.marqueeArmed)
    }

    @Test
    fun routerQuickDoubleTapOnEmptyArmsMarqueeForTheNextDrag() {
        val r = GestureRouter()
        val nodes = listOf(node("a", 100f, 100f))
        val sel = listOf("a", "b")
        tap(r, RouterTool.SELECT, 400f, 400f, 0L, nodes, sel)
        val second = tap(r, RouterTool.SELECT, 401f, 402f, 120L, nodes, sel)
        assertTrue(second.contains(RouterAction.MarqueeArmed))
        assertTrue("quick double tap must not clear selection", second.none { it is RouterAction.ClearSelection })
        assertTrue(r.marqueeArmed)

        // Next press-drag draws the marquee from the new press point.
        r.down(RouterTool.SELECT, 80f, 80f, 1, 500L, nodes, sel)
        val drag = r.move(200f, 200f, 1, 560L)
        assertEquals(TouchBounds(80f, 80f, 200f, 200f), drag.filterIsInstance<RouterAction.Marquee>().last().rect)
        val up = r.up(200f, 200f, 1, 600L)
        assertEquals(listOf("a"), up.filterIsInstance<RouterAction.Select>().single().ids)
        assertFalse(r.marqueeArmed)
    }

    @Test
    fun routerTapAfterArmedMarqueeClearsSelectionAndDisarms() {
        val r = GestureRouter()
        val nodes = listOf(node("a", 100f, 100f))
        val sel = listOf("a", "b")
        tap(r, RouterTool.SELECT, 400f, 400f, 0L, nodes, sel)
        tap(r, RouterTool.SELECT, 400f, 400f, 100L, nodes, sel)
        assertTrue(r.marqueeArmed)
        // Next press is a plain tap: clears and disarms, no marquee.
        val out = tap(r, RouterTool.SELECT, 420f, 420f, 600L, nodes, sel)
        assertTrue(out.contains(RouterAction.ClearSelection))
        assertTrue(out.filterIsInstance<RouterAction.Marquee>().isEmpty())
        assertFalse(r.marqueeArmed)
    }

    @Test
    fun routerSecondTapMustBeCloseAndQuickToCountAsDoubleTap() {
        val r = GestureRouter()
        val nodes = listOf(node("a", 100f, 100f))
        // Too far apart: two plain taps.
        tap(r, RouterTool.SELECT, 400f, 400f, 0L, nodes, listOf("a"))
        tap(r, RouterTool.SELECT, 450f, 400f, 100L, nodes, listOf("a"))
        assertFalse(r.marqueeArmed)
        // Too slow: two plain taps.
        tap(r, RouterTool.SELECT, 400f, 400f, 1000L, nodes, listOf("a"))
        tap(r, RouterTool.SELECT, 401f, 400f, 1500L, nodes, listOf("a"))
        assertFalse(r.marqueeArmed)
        // Just right: armed.
        tap(r, RouterTool.SELECT, 400f, 400f, 2000L, nodes, listOf("a"))
        tap(r, RouterTool.SELECT, 402f, 401f, 2200L, nodes, listOf("a"))
        assertTrue(r.marqueeArmed)
    }

    @Test
    fun routerMarqueeSelectsIntersectingNodes() {
        val r = GestureRouter()
        val nodes = listOf(node("a", 50f, 50f), node("b", 300f, 300f), node("c", 500f, 500f))
        tap(r, RouterTool.SELECT, 400f, 280f, 0L, nodes, emptyList())
        r.down(RouterTool.SELECT, 400f, 280f, 1, 100L, nodes, emptyList())
        r.move(310f, 370f, 1, 150L)
        val up = r.up(310f, 370f, 1, 180L)
        assertEquals(listOf("b"), up.filterIsInstance<RouterAction.Select>().single().ids)
    }

    @Test
    fun routerHandToolPansAndNeverSelectsOrClears() {
        val r = GestureRouter()
        val nodes = listOf(node("a", 100f, 100f))
        // Tap on an item with the Hand tool: no select, no clear.
        val tapOut = tap(r, RouterTool.HAND, 120f, 120f, 0L, nodes, listOf("a"))
        assertTrue(tapOut.isEmpty())
        // Drag on an item pans the canvas.
        r.down(RouterTool.HAND, 400f, 400f, 1, 100L, nodes, listOf("a"))
        val out = r.move(420f, 430f, 1, 150L)
        assertEquals(20f, out.filterIsInstance<RouterAction.PanBy>().single().dxDp)
        assertEquals(30f, out.filterIsInstance<RouterAction.PanBy>().single().dyDp)
        assertTrue(out.none { it is RouterAction.MoveSelection || it is RouterAction.Select })
        r.up(420f, 430f, 1, 180L)
        // Hand tool never arms marquee.
        tap(r, RouterTool.HAND, 10f, 10f, 300L, nodes, listOf("a"))
        tap(r, RouterTool.HAND, 10f, 10f, 350L, nodes, listOf("a"))
        assertFalse(r.marqueeArmed)
    }

    @Test
    fun routerTwoFingersCancelItemDragAndPanUntilAllLift() {
        val r = GestureRouter()
        val nodes = listOf(node("a", 100f, 100f))
        r.down(RouterTool.SELECT, 120f, 120f, 1, 0L, nodes, listOf("a"))
        val drag = r.move(140f, 120f, 1, 20L)
        assertEquals("DRAG", r.routing)
        assertTrue(drag.any { it is RouterAction.MoveSelection })
        // Second finger in: pinch mode, no more item movement.
        val second = r.down(RouterTool.SELECT, 300f, 300f, 2, 40L, nodes, listOf("a"))
        assertTrue(second.isEmpty())
        assertEquals("PINCH", r.routing)
        // Moving the first finger now pans by the midpoint delta only.
        val pan = r.move(150f, 120f, 1, 60L).filterIsInstance<RouterAction.PanBy>()
        assertEquals(1, pan.size)
        assertEquals(5f, pan.single().dxDp)
        assertTrue(r.move(160f, 120f, 1, 80L).none { it is RouterAction.MoveSelection })
        // Lifting one finger keeps pinch mode; remaining finger pans.
        r.up(160f, 120f, 2, 100L)
        assertEquals("PINCH", r.routing)
        val lastPan = r.move(160f, 130f, 1, 120L).filterIsInstance<RouterAction.PanBy>()
        assertEquals(10f, lastPan.single().dyDp)
        r.up(160f, 130f, 1, 140L)
        assertEquals("NONE", r.routing)
        assertEquals("drag state is gone after two-finger cancel", false, r.draggingSelection)
    }

    @Test
    fun routerDrawToolDrawsAndNeverPans() {
        val r = GestureRouter()
        val nodes = listOf(node("a", 100f, 100f))
        r.down(RouterTool.DRAW, 300f, 500f, 1, 0L, nodes, emptyList())
        val out = r.move(360f, 540f, 1, 40L)
        val draws = out.filterIsInstance<RouterAction.Draw>()
        assertEquals(1, draws.size)
        assertEquals(300f, draws.single().startX)
        assertEquals(360f, draws.single().x)
        assertTrue(out.none { it is RouterAction.PanBy || it is RouterAction.Select })
        val up = r.up(360f, 540f, 1, 80L)
        assertEquals(540f, up.filterIsInstance<RouterAction.Draw>().single().y)
        assertEquals("NONE", r.routing)
    }

    @Test
    fun routerLongPressFiresOnceAt450MsWithinSlop() {
        val r = GestureRouter()
        val nodes = listOf(node("a", 100f, 100f))
        r.down(RouterTool.SELECT, 120f, 120f, 1, 0L, nodes, listOf("a"))
        assertTrue(r.tick(120f, 120f, 449L).isEmpty())
        val fired = r.tick(120f, 120f, 450L)
        assertEquals(1, fired.size)
        val lp = fired.single() as RouterAction.LongPress
        assertTrue(lp.onSelected)
        assertTrue(r.tick(120f, 120f, 600L).isEmpty())
        // After the long press, lifting does not tap-select or clear.
        assertTrue(r.up(120f, 120f, 1, 700L).isEmpty())
        // Unselected node → onSelected false; moving past slop cancels it.
        val r2 = GestureRouter()
        r2.down(RouterTool.SELECT, 120f, 120f, 1, 0L, nodes, emptyList())
        assertFalse((r2.tick(120f, 120f, 500L).single() as RouterAction.LongPress).onSelected)
        val r3 = GestureRouter()
        r3.down(RouterTool.SELECT, 120f, 120f, 1, 0L, nodes, listOf("a"))
        r3.move(140f, 120f, 1, 20L)
        assertTrue(r3.tick(140f, 120f, 500L).isEmpty())
    }

    @Test
    fun routerCancelClearsLiveMarqueeAndDragState() {
        val r = GestureRouter()
        val nodes = listOf(node("a", 100f, 100f))
        tap(r, RouterTool.SELECT, 400f, 400f, 0L, nodes, emptyList())
        r.down(RouterTool.SELECT, 400f, 400f, 1, 100L, nodes, emptyList())
        r.move(450f, 450f, 1, 140L)
        assertEquals("MARQUEE", r.routing)
        val out = r.cancel()
        assertEquals(RouterAction.Marquee(null), out.single())
        assertEquals("NONE", r.routing)
        assertTrue(r.up(450f, 450f, 1, 160L).isEmpty())
    }

    // ---------------------------------------------------------------- selection model

    @Test
    fun selectionModelKeepsOrderAndShowsCountChipFromTwo() {
        var s = SelectionModel()
        assertFalse(s.showCountChip)
        assertEquals("", s.chipLabel())

        s = s.tap("a")
        assertEquals(1, s.count)
        assertFalse(s.showCountChip)

        s = s.toggle("c").toggle("b")
        assertEquals(listOf("a", "c", "b"), s.orderedIds)
        assertTrue(s.showCountChip)
        assertEquals("3 SELECTED", s.chipLabel())

        s = s.toggle("c")
        assertEquals(listOf("a", "b"), s.orderedIds)
        assertEquals("2 SELECTED", s.chipLabel())

        s = s.add(listOf("b", "d", "e"))
        assertEquals(listOf("a", "b", "d", "e"), s.orderedIds)

        s = s.remove(listOf("b", "e"))
        assertEquals(listOf("a", "d"), s.orderedIds)

        assertEquals(listOf("d"), s.prune(setOf("d", "zz")).orderedIds)
        assertEquals(listOf("b", "a"), SelectionModel().select(listOf("b", "a", "b")).orderedIds)
        assertTrue(s.contains("d"))
        assertTrue(s.clear().isEmpty)
    }

    // ---------------------------------------------------------------- command stack

    @Test
    fun commandStackUndoesAndRedoesExecuteChanges() {
        val stack = CommandStack(listOf("a", "b"))
        stack.execute("move", listOf("a2", "b"))
        stack.execute("delete", listOf("a2"))
        assertEquals(listOf("a2"), stack.current)
        assertEquals(2, stack.undoDepth)
        assertTrue(stack.canUndo)
        assertTrue(stack.lastLabel == "delete")

        assertEquals(listOf("a2", "b"), stack.undo())
        assertEquals(listOf("a", "b"), stack.undo())
        assertNull(stack.undo())
        assertTrue(stack.canRedo)

        assertEquals(listOf("a2", "b"), stack.redo())
        assertEquals(listOf("a2"), stack.redo())
        assertNull(stack.redo())
        assertEquals("delete", stack.lastLabel)

        // A new command clears the redo branch.
        stack.undo()
        stack.execute("add", listOf("a2", "b", "c"))
        assertFalse(stack.canRedo)
        assertEquals(2, stack.undoDepth)
    }

    @Test
    fun commandStackRecordsOneCommandPerDragAndCancelRestores() {
        val stack = CommandStack(listOf(0))
        stack.execute("move", listOf(1))
        val beforeDrag = stack.current
        stack.beginDrag(beforeDrag)
        assertTrue(stack.dragging)
        stack.preview(listOf(10))
        stack.preview(listOf(20))
        assertEquals(listOf(20), stack.current)
        assertEquals("no undo entry while dragging", 1, stack.undoDepth)
        stack.commitDrag("move drag")
        assertFalse(stack.dragging)
        assertEquals(2, stack.undoDepth)
        assertEquals("move drag", stack.lastLabel)
        assertEquals("one undo removes the whole drag", listOf(1), stack.undo())

        // Cancel restores the snapshot and records nothing.
        stack.beginDrag(stack.current)
        stack.preview(listOf(99))
        assertEquals(listOf(99), stack.current)
        assertEquals(listOf(1), stack.cancelDrag())
        assertEquals(listOf(1), stack.current)
        assertEquals(1, stack.undoDepth)

        // A drag that ends where it started records nothing.
        stack.beginDrag(stack.current)
        stack.preview(listOf(5))
        stack.preview(stack.current.let { listOf(1) })
        stack.commitDrag("same")
        assertEquals(1, stack.undoDepth)
    }

    @Test
    fun commandStackAppliesCommandsAndTrimsToLimit() {
        val stack = CommandStack(emptyList<Int>(), limit = 3)
        val addOne = object : EditorCommand<List<Int>> {
            override val label = "add one"
            override fun apply(before: List<Int>): List<Int> = before + (before.size + 1)
        }
        stack.execute(addOne)
        stack.execute(addOne)
        stack.execute(addOne)
        stack.execute(addOne)
        assertEquals(listOf(1, 2, 3, 4), stack.current)
        assertEquals(3, stack.undoDepth)
        assertEquals(listOf(1, 2, 3), stack.undo())
        assertEquals(listOf(1, 2), stack.undo())
        assertEquals(listOf(1), stack.undo())
        assertNull(stack.undo())
        assertEquals(listOf(1), stack.current)
    }

    // ---------------------------------------------------------------- guides

    @Test
    fun guideAnglesAreNormalisedIntoZeroTo180() {
        assertEquals(0f, GuideRules.normaliseAngle(0f), 0.001f)
        assertEquals(0f, GuideRules.normaliseAngle(180f), 0.001f)
        assertEquals(45f, GuideRules.normaliseAngle(225f), 0.001f)
        assertEquals(135f, GuideRules.normaliseAngle(-45f), 0.001f)
        assertEquals(90f, GuideRules.normaliseAngle(450f), 0.001f)
        assertEquals(45f, GuideRules.normaliseAngle(405f), 0.001f)
    }

    @Test
    fun guidesBuildLinesArcsAndPointsWithAngleAndRole() {
        val line = GuideRules.line("l1", 0f, 0f, 10f, 10f, colorRole = GuideColorRole.SECONDARY)
        assertEquals(GuideKind.LINE, line.kind)
        assertEquals(45f, line.angle, 0.001f)
        assertEquals(GuideColorRole.SECONDARY, line.colorRole)
        assertFalse(line.locked)
        // Vertical line normalises to 90, horizontal to 0.
        assertEquals(90f, GuideRules.line("l2", 5f, 0f, 5f, 20f).angle, 0.001f)
        assertEquals(0f, GuideRules.line("l3", 0f, 5f, 20f, 5f).angle, 0.001f)

        val arc = GuideRules.arc("a1", 50f, 60f, 30f, startAngle = 225f, sweepAngle = 90f, locked = true)
        assertEquals(GuideKind.ARC, arc.kind)
        assertEquals(30f, arc.radius)
        assertEquals(225f, arc.startAngle)
        assertEquals(90f, arc.sweepAngle)
        assertEquals(45f, arc.angle, 0.001f)
        assertTrue(arc.locked)

        val point = GuideRules.point("p1", 12f, 34f, colorRole = GuideColorRole.GRID)
        assertEquals(GuideKind.POINT, point.kind)
        assertEquals(12f, point.x)
        assertEquals(34f, point.y)
        assertEquals(GuideColorRole.GRID, point.colorRole)
    }

    @Test
    fun guidesAreNeverExportedNeverPickedAsShapesAndNeverCountedBySpacing() {
        val guides = listOf(
            GuideRules.line("l1", 0f, 0f, 10f, 0f),
            GuideRules.line("l2", 0f, 0f, 0f, 10f, locked = true),
            GuideRules.point("p1", 5f, 5f)
        )
        assertTrue("guides never go to exporters", GuideRules.guidesInExport().isEmpty())
        assertFalse(GuideRules.GUIDES_IN_EXPORT)
        assertEquals(listOf("l1", "p1"), GuideRules.pickableGuides(guides).map { it.id })
        assertFalse(GuideRules.GUIDES_COUNTED_BY_SPACING)
    }

    @Test
    fun guidesMigrateFromOlderDocumentsAndKeepNewerOnes() {
        assertEquals(2, GuideRules.DOCUMENT_VERSION)
        val old = listOf(EditorGuide(id = "g", kind = GuideKind.LINE, x = 0f, y = 0f, x2 = 1f, y2 = 1f, angle = 225f))
        assertEquals(45f, GuideRules.migrates(1, old).single().angle, 0.001f)
        assertEquals(225f, GuideRules.migrates(2, old).single().angle, 0.001f)
        assertTrue(GuideRules.migrates(1, emptyList()).isEmpty())
    }
}
