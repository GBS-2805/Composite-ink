package com.example.inkstudio

import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlockAtom
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.canvas.CanvasGestureAction
import com.example.inkstudio.ui.canvas.CanvasGestureContext
import com.example.inkstudio.ui.canvas.CanvasGestureMachine
import com.example.inkstudio.ui.canvas.CanvasGestureMode
import com.example.inkstudio.ui.canvas.CanvasPoint
import com.example.inkstudio.ui.canvas.CanvasQuickMenuKind
import com.example.inkstudio.ui.canvas.CanvasViewportMath
import com.example.inkstudio.ui.canvas.LiveBlockChrome
import com.example.inkstudio.ui.canvas.liveBlockChromeHit
import com.example.inkstudio.ui.canvas.LONG_PRESS_MS
import com.example.inkstudio.ui.canvas.rotateNodesAroundCenter
import com.example.inkstudio.ui.canvas.ATOMS_PILL_HEIGHT_DP
import com.example.inkstudio.ui.canvas.ATOMS_PILL_WIDTH_DP
import com.example.inkstudio.ui.canvas.CANVAS_TOP_GUARD_DP
import com.example.inkstudio.ui.canvas.CanvasRect
import com.example.inkstudio.ui.canvas.PINNED_GUIDE_HANDLE_HALF_DP
import com.example.inkstudio.ui.canvas.ROTATE_KNOB_OFFSET_DP
import com.example.inkstudio.ui.canvas.ROTATE_KNOB_VISUAL_RADIUS_DP
import com.example.inkstudio.ui.canvas.atomsPillPlacement
import com.example.inkstudio.ui.canvas.canvasWorldToScreen
import com.example.inkstudio.ui.canvas.liveBlockFractionAnywhere
import com.example.inkstudio.ui.canvas.liveBlockTouchFraction
import com.example.inkstudio.ui.canvas.moveGripPlacement
import com.example.inkstudio.ui.canvas.pinnedGuideHandleCenter
import com.example.inkstudio.ui.canvas.rotateKnobScreenRect
import com.example.inkstudio.model.PinnedGuide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.math.min

/** Checks the port of src/ink/components/VectorCanvas.tsx pointer rules. */
class CanvasGestureMachineTest {

    private val board = Artboard("ab", "Board", 0f, 0f, 400f, 700f)
    private val canvasW = 400f
    private val canvasH = 800f

    private fun node(
        id: String = "n",
        type: NodeType = NodeType.RECT,
        x: Float = 100f,
        y: Float = 100f,
        w: Float = 80f,
        h: Float = 60f,
        text: String? = null,
        rotation: Float = 0f
    ) = SceneNode(
        id = id,
        name = id,
        type = type,
        x = x,
        y = y,
        width = w,
        height = h,
        rotation = rotation,
        text = text
    )

    private class Harness(
        initialNodes: List<SceneNode>,
        initialSelected: List<String> = emptyList(),
        initialViewport: CanvasViewport = CanvasViewport(0f, 0f, 1f, 0f),
        tool: ToolId = ToolId.SELECT,
        board: Artboard,
        canvasW: Float = 400f,
        canvasH: Float = 800f
    ) {
        val machine = CanvasGestureMachine()
        var ctx = CanvasGestureContext(
            canvasWidth = canvasW,
            canvasHeight = canvasH,
            artboard = board,
            viewport = initialViewport,
            nodes = initialNodes,
            selectedIds = initialSelected,
            activeTool = tool,
            snapToGrid = false,
            snapToPixel = false,
            smartGuidesEnabled = false
        )
        val actions = mutableListOf<CanvasGestureAction>()

        fun dispatch(more: List<CanvasGestureAction>) {
            actions += more
            for (action in more) {
                when (action) {
                    is CanvasGestureAction.SetViewport -> ctx = ctx.copy(viewport = action.viewport)
                    is CanvasGestureAction.Select -> ctx = ctx.copy(selectedIds = action.ids)
                    is CanvasGestureAction.SetNodes -> ctx = ctx.copy(nodes = action.nodes)
                    else -> Unit
                }
            }
        }

        fun down(id: Int, x: Float, y: Float, t: Long, shift: Boolean = false) =
            dispatch(machine.onPointerDown(ctx, id, x, y, t, shiftKey = shift))

        fun move(id: Int, x: Float, y: Float, t: Long, shift: Boolean = false) =
            dispatch(machine.onPointerMove(ctx, id, x, y, t, shiftKey = shift))

        fun up(id: Int, x: Float, y: Float, t: Long) =
            dispatch(machine.onPointerUp(ctx, id, x, y, t))

        fun screen(wx: Float, wy: Float): Pair<Float, Float> {
            val p = canvasWorldToScreen(
                CanvasPoint(wx, wy),
                ctx.viewport,
                ctx.artboard,
                ctx.canvasWidth,
                ctx.canvasHeight
            )
            return p.x to p.y
        }
    }

    private fun makeHarness(
        nodes: List<SceneNode> = emptyList(),
        selected: List<String> = emptyList(),
        viewport: CanvasViewport = CanvasViewport(0f, 0f, 1f, 0f),
        tool: ToolId = ToolId.SELECT
    ) = Harness(nodes, selected, viewport, tool, board, canvasW, canvasH)

    /**
     * One-finger pan on empty canvas, frame by frame, with the viewport the pointer
     * loop sees one frame behind the drawn viewport (like collectAsState in the app).
     * The pan offset must move one way on every frame, with no alternating sign.
     */
    @Test
    fun panStepsOneWayEveryFrameWithAStaleViewportAndNeverAlternates() {
        val machine = CanvasGestureMachine()
        val base = CanvasGestureContext(
            canvasWidth = 400f,
            canvasHeight = 800f,
            artboard = board,
            viewport = CanvasViewport(panX = 0f, panY = 0f, zoom = 0.6f, rotation = 0f),
            nodes = listOf(node(id = "n", x = 100f, y = 100f, w = 60f, h = 60f)),
            selectedIds = listOf("n"),
            activeTool = ToolId.SELECT,
            snapToGrid = false,
            snapToPixel = false,
            smartGuidesEnabled = false
        )
        var drawn = base.viewport
        val downX = 20f
        val y = 650f
        machine.onPointerDown(base.copy(viewport = base.viewport), 1, downX, y, 1000L)
        val pans = mutableListOf<Float>()
        val frameStep = 2f
        for (frame in 1..40) {
            val x = downX + frame * frameStep
            // The loop reads the viewport drawn on the previous frame.
            val ctx = base.copy(viewport = drawn)
            val actions = machine.onPointerMove(ctx, 1, x, y, 1000L + frame * 16L)
            val next = actions.filterIsInstance<CanvasGestureAction.SetViewport>().lastOrNull()
            if (next != null) {
                drawn = next.viewport
                pans += drawn.panX
            }
        }
        assertTrue("pan must run", pans.size >= 30)
        val deltas = pans.zipWithNext { a, b -> b - a }
        assertTrue("pan must never step backwards: $pans", deltas.all { it >= 0f })
        assertTrue("pan must move on every frame after the start: $pans", deltas.all { it > 0f })
        // Each frame adds the finger's screen delta, not a zoom-scaled or doubled value.
        assertTrue(
            "each frame delta equals the finger delta: $deltas",
            deltas.all { kotlin.math.abs(it - frameStep) < 0.01f }
        )
        assertEquals("pan stays on the horizontal axis", 0f, drawn.panY, 0.001f)
        assertEquals("pan must not outrun the finger", 40 * frameStep - 10f, drawn.panX, 0.01f)
    }

    @Test
    fun panStartDoesNotJumpPastTheSlop() {
        val h = makeHarness()
        h.down(1, 20f, 650f, 1000L)
        h.move(1, 30f, 650f, 1016L) // first move past 8 dp slop: pan starts, no jump
        assertEquals(0f, h.ctx.viewport.panX, 0.001f)
        h.move(1, 42f, 652f, 1032L) // 12 dp right, 2 dp down since the start point
        assertEquals(12f, h.ctx.viewport.panX, 0.001f)
        assertEquals(2f, h.ctx.viewport.panY, 0.001f)
        h.move(1, 54f, 654f, 1048L)
        assertEquals(24f, h.ctx.viewport.panX, 0.001f)
        assertEquals(4f, h.ctx.viewport.panY, 0.001f)
        h.up(1, 54f, 654f, 1060L)
    }

    @Test
    fun fitBoardUsesTheMeasuredCanvasBand() {
        val ab = Artboard("ab", "A", 0f, 0f, 390f, 700f)
        val vp = CanvasViewportMath.fitBoard(393f, 852f, ab)
        // Fit inside the band between the switcher row and the bottom controls.
        val band = 852f - CanvasViewportMath.DEVICE_BOTTOM_ROOM - CanvasViewportMath.DEVICE_BAND_TOP
        val expected = min((393f - 24f) / 390f, band / 700f)
        assertEquals(expected, vp.zoom, 0.0001f)
        assertEquals(0f, vp.panX, 0.0001f)
        // The artboard is centred in the band (canvas-local coordinates).
        assertEquals(CanvasViewportMath.DEVICE_BAND_TOP + band / 2f - 852f / 2f, vp.panY, 0.0001f)
        assertEquals(0f, vp.rotation, 0.0001f)
        val top = 852f / 2f + vp.panY - vp.zoom * (700f / 2f)
        assertEquals(CanvasViewportMath.DEVICE_BAND_TOP, top, 0.0001f)
    }

    @Test
    fun zoomToSelectionUsesTheWebFormula() {
        val ab = Artboard("ab", "A", 0f, 0f, 390f, 700f)
        val n = node(id = "n", x = 115f, y = 150f, w = 200f, h = 400f)
        val vp = CanvasViewportMath.zoomToSelection(393f, 852f, ab, listOf(n), listOf("n"))
        val expectedZoom = min((393f * 0.65f) / 200f, (852f * 0.55f) / 400f)
        val cx = 215f - 195f
        assertEquals(expectedZoom, vp.zoom, 0.0001f)
        assertEquals(-cx * expectedZoom, vp.panX, 0.0001f)
        assertEquals(0f, vp.panY, 0.0001f)
        assertEquals(0f, vp.rotation, 0.0001f)
    }

    @Test
    fun oneFingerDragOnEmptyCanvasPansAndKeepsSelection() {
        val n = node(x = 300f, y = 50f, w = 40f, h = 40f)
        val h = makeHarness(nodes = listOf(n), selected = listOf("n"))
        h.down(1, 20f, 700f, 1000L)
        h.move(1, 70f, 730f, 1020L) // past the slop: the pan starts here with no jump
        assertEquals(0f, h.ctx.viewport.panX, 0.001f)
        h.move(1, 120f, 760f, 1040L)
        assertEquals(50f, h.ctx.viewport.panX, 0.001f)
        assertEquals(30f, h.ctx.viewport.panY, 0.001f)
        assertEquals(1f, h.ctx.viewport.zoom, 0.001f)
        assertEquals(0f, h.ctx.viewport.rotation, 0.001f)
        h.up(1, 120f, 760f, 1060L)
        assertEquals(listOf("n"), h.ctx.selectedIds)
        assertFalse(h.actions.any { it is CanvasGestureAction.Select && it.ids.isEmpty() })
    }


    @Test
    fun singleTapOnEmptyCanvasClearsSelection() {
        val n = node(x = 300f, y = 50f, w = 40f, h = 40f)
        val h = makeHarness(nodes = listOf(n), selected = listOf("n"))
        h.down(1, 20f, 700f, 1000L)
        h.move(1, 22f, 701f, 1010L)
        assertTrue(h.actions.none { it is CanvasGestureAction.SetViewport })
        h.up(1, 22f, 701f, 1030L)
        assertTrue(h.ctx.selectedIds.isEmpty())
        assertTrue(h.actions.any { it is CanvasGestureAction.Select && it.ids.isEmpty() })
        assertEquals(0f, h.ctx.viewport.panX, 0.001f)
        assertEquals(0f, h.ctx.viewport.panY, 0.001f)
    }

    @Test
    fun doubleTapEmptySecondTapHoldsAndDrawsMarquee() {
        // Settled touch model: the second tap on the same empty point holds and draws the box.
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(n), selected = listOf("n"))
        // Empty point at world (20, 70) -> screen (20, 120).
        h.down(1, 20f, 120f, 1000L)
        h.up(1, 20f, 120f, 1040L) // single tap clears
        assertTrue(h.ctx.selectedIds.isEmpty())
        val beforeSecond = h.actions.size
        h.down(1, 20f, 120f, 1100L) // second tap within the window
        h.up(1, 20f, 120f, 1110L) // quick second tap: arms, never clears
        val secondTap = h.actions.drop(beforeSecond)
        assertTrue(secondTap.none { it is CanvasGestureAction.Select && it.ids.isEmpty() })
        assertTrue(secondTap.none { it is CanvasGestureAction.SetMarquee && it.rect != null })
        assertTrue(h.actions.none { it is CanvasGestureAction.ZoomToSelection })
        // Dragging on empty while armed draws the box.
        h.ctx = h.ctx.copy(selectedIds = listOf("n"))
        val beforeHold = h.actions.size
        h.down(1, 20f, 120f, 1400L)
        h.move(1, 300f, 300f, 1430L)
        assertTrue(h.actions.drop(beforeHold).any { it is CanvasGestureAction.SetMarquee && it.rect != null })
        h.up(1, 300f, 300f, 1460L)
        assertEquals(listOf("n"), h.ctx.selectedIds)
        h.actions.clear()
        // Now the second tap is held and draws the box (from the first tap point).
        h.ctx = h.ctx.copy(selectedIds = emptyList())
        h.down(1, 20f, 120f, 2000L)
        h.up(1, 20f, 120f, 2030L)
        val beforeSecondHold = h.actions.size
        h.down(1, 20f, 120f, 2090L) // second tap within the window
        assertTrue(h.actions.drop(beforeSecondHold).none { it is CanvasGestureAction.Select && it.ids.isEmpty() })
        assertTrue(h.actions.none { it is CanvasGestureAction.ZoomToSelection })
        h.move(1, 300f, 300f, 1130L) // holding the second tap draws the box
        assertTrue(h.actions.any { it is CanvasGestureAction.SetMarquee && it.rect != null })
        assertTrue(h.actions.none { it is CanvasGestureAction.SetViewport })
        h.up(1, 300f, 300f, 1160L)
        assertEquals(listOf("n"), h.ctx.selectedIds)
        assertTrue(h.actions.any { it is CanvasGestureAction.SetMarquee && it.rect == null })
    }

    @Test
    fun quickDoubleTapEmptyArmsMarqueeForNextDragAndNeverClearsSelection() {
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(n), selected = listOf("n"))
        // Empty point at world (20, 70) -> screen (20, 120).
        h.down(1, 20f, 120f, 1000L)
        h.up(1, 20f, 120f, 1030L)
        val beforeArm = h.actions.size
        h.down(1, 20f, 120f, 1090L) // quick second tap, no drag
        h.up(1, 20f, 120f, 1120L)
        // The double tap must never clear the selection.
        assertTrue(h.actions.drop(beforeArm).none { it is CanvasGestureAction.Select && it.ids.isEmpty() })
        // Marquee is now armed for the next drag.
        h.ctx = h.ctx.copy(selectedIds = listOf("n"))
        val beforeDrag = h.actions.size
        h.down(1, 20f, 120f, 1500L)
        assertTrue(h.actions.none { it is CanvasGestureAction.SetViewport })
        h.move(1, 300f, 300f, 1530L)
        assertTrue(h.actions.drop(beforeDrag).any { it is CanvasGestureAction.SetMarquee && it.rect != null })
        h.up(1, 300f, 300f, 1560L)
        assertEquals(listOf("n"), h.ctx.selectedIds)
    }

    @Test
    fun plainTapWhileMarqueeArmedClearsSelectionAndDisarms() {
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(n), selected = listOf("n"))
        h.down(1, 20f, 120f, 1000L)
        h.up(1, 20f, 120f, 1030L)
        h.down(1, 20f, 120f, 1090L)
        h.up(1, 20f, 120f, 1120L) // armed
        h.ctx = h.ctx.copy(selectedIds = listOf("n"))
        val before = h.actions.size
        h.down(1, 20f, 120f, 1600L)
        h.up(1, 20f, 120f, 1630L) // plain tap: clears and disarms
        assertTrue(h.actions.drop(before).any { it is CanvasGestureAction.Select && it.ids.isEmpty() })
        // Next drag pans again instead of drawing a box.
        val before2 = h.actions.size
        h.down(1, 20f, 120f, 2000L)
        h.move(1, 70f, 120f, 2020L) // past the slop: pan starts here
        h.move(1, 120f, 120f, 2040L)
        assertTrue(h.actions.drop(before2).none { it is CanvasGestureAction.SetMarquee && it.rect != null })
        assertEquals(50f, h.ctx.viewport.panX, 0.001f)
        h.up(1, 120f, 120f, 2060L)
    }


    @Test
    fun doubleTapOnEmptyCanvasNeedsShortGapAndSmallDistance() {
        // 340 ms after release is past the 320 ms window: not a double tap, the drag pans.
        val slow = makeHarness()
        slow.down(1, 20f, 650f, 1000L)
        slow.up(1, 20f, 650f, 1040L)
        slow.down(1, 20f, 650f, 1380L)
        slow.move(1, 70f, 650f, 1400L)
        slow.move(1, 120f, 650f, 1420L)
        assertEquals(50f, slow.ctx.viewport.panX, 0.001f)
        assertTrue(slow.actions.none { it is CanvasGestureAction.SetMarquee && it.rect != null })

        val far = makeHarness()
        far.down(1, 20f, 650f, 1000L)
        far.up(1, 20f, 650f, 1040L)
        far.down(1, 60f, 650f, 1120L) // 40 dp from the first tap: outside the double-tap slop
        far.move(1, 110f, 650f, 1140L)
        far.move(1, 160f, 650f, 1160L)
        assertEquals(50f, far.ctx.viewport.panX, 0.001f)
        assertTrue(far.actions.none { it is CanvasGestureAction.SetMarquee && it.rect != null })
    }


    @Test
    fun longPressOnEmptyCanvasEmitsEmptyQuickMenuAfter450Ms() {
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(n))
        h.down(1, 20f, 650f, 1000L)
        assertTrue(h.machine.onTick(h.ctx, 20f, 650f, 1000L + LONG_PRESS_MS - 1L).isEmpty())
        val acts = h.machine.onTick(h.ctx, 20f, 650f, 1000L + LONG_PRESS_MS)
        val menu = acts.filterIsInstance<CanvasGestureAction.ShowQuickMenu>().singleOrNull()
        assertNotNull(menu)
        assertEquals(CanvasQuickMenuKind.EMPTY, menu!!.kind)
        assertEquals(20f, menu.x, 0.01f)
        assertEquals(650f, menu.y, 0.01f)
        // A holding finger does not emit a second menu.
        assertTrue(h.machine.onTick(h.ctx, 20f, 650f, 1000L + LONG_PRESS_MS + 1L).isEmpty())
        h.dispatch(acts)
        h.up(1, 20f, 650f, 1600L)
        assertEquals(CanvasGestureMode.NONE, h.machine.mode)
    }

    @Test
    fun longPressOnSelectedNodeEmitsToggleSelectionRemove() {
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(n), selected = listOf("n"))
        // Node centre world (140, 130) -> screen (140, 180).
        h.down(1, 140f, 180f, 1000L)
        val acts = h.machine.onTick(h.ctx, 140f, 180f, 1000L + LONG_PRESS_MS)
        val toggle = acts.filterIsInstance<CanvasGestureAction.ToggleSelection>().singleOrNull()
        assertNotNull(toggle)
        assertEquals(listOf("n"), toggle!!.ids)
        assertFalse(toggle.add)
        assertTrue(acts.none { it is CanvasGestureAction.ShowQuickMenu })
        // A holding finger fires once.
        assertTrue(h.machine.onTick(h.ctx, 140f, 180f, 1000L + LONG_PRESS_MS + 1L).isEmpty())
        h.dispatch(acts)
        h.up(1, 140f, 180f, 1500L)
        assertTrue(h.actions.none { it is CanvasGestureAction.SetNodes })
    }

    @Test
    fun longPressOnUnselectedNodeEmitsToggleSelectionAdd() {
        val a = node(id = "a", x = 100f, y = 100f, w = 80f, h = 60f)
        val b = node(id = "b", x = 220f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(a, b), selected = listOf("a"))
        // b centre world (260, 130) -> screen (260, 180).
        h.down(1, 260f, 180f, 1000L)
        val acts = h.machine.onTick(h.ctx, 260f, 180f, 1000L + LONG_PRESS_MS)
        val toggle = acts.filterIsInstance<CanvasGestureAction.ToggleSelection>().singleOrNull()
        assertNotNull(toggle)
        assertEquals(listOf("b"), toggle!!.ids)
        assertTrue(toggle.add)
        h.dispatch(acts)
        h.up(1, 260f, 180f, 1500L)
        // Existing selection is kept; nothing moved.
        assertEquals(listOf("a"), h.ctx.selectedIds)
        assertTrue(h.actions.none { it is CanvasGestureAction.SetNodes })
    }

    @Test
    fun longPressOnGroupedNodeTogglesTheWholeGroup() {
        val a = node(id = "a", x = 100f, y = 100f, w = 80f, h = 60f).copy(groupId = "g1")
        val b = node(id = "b", x = 220f, y = 100f, w = 80f, h = 60f).copy(groupId = "g1")
        val h = makeHarness(nodes = listOf(a, b), selected = listOf("a", "b"))
        h.down(1, 260f, 180f, 1000L)
        val acts = h.machine.onTick(h.ctx, 260f, 180f, 1000L + LONG_PRESS_MS)
        val toggle = acts.filterIsInstance<CanvasGestureAction.ToggleSelection>().singleOrNull()
        assertNotNull(toggle)
        assertEquals(setOf("a", "b"), toggle!!.ids.toSet())
        assertFalse(toggle.add)
    }

    @Test
    fun longPressCancelsOnMoveOverSlopLiftOrSecondPointer() {
        val moved = makeHarness()
        moved.down(1, 20f, 650f, 1000L)
        moved.move(1, 29f, 650f, 1100L) // 9 dp > 8 dp slop
        assertTrue(moved.machine.onTick(moved.ctx, 29f, 650f, 1000L + LONG_PRESS_MS).isEmpty())

        val lifted = makeHarness()
        lifted.down(1, 20f, 650f, 1000L)
        lifted.up(1, 20f, 650f, 1100L)
        assertTrue(lifted.machine.onTick(lifted.ctx, 20f, 650f, 1000L + LONG_PRESS_MS).isEmpty())

        val second = makeHarness()
        second.down(1, 20f, 650f, 1000L)
        second.down(2, 300f, 650f, 1100L)
        assertTrue(second.machine.onTick(second.ctx, 20f, 650f, 1000L + LONG_PRESS_MS).isEmpty())
    }

    @Test
    fun singleDragMovesNodeAfterEightDpSlopAndRecordsOneHistoryStep() {
        // Settled touch model: a gesture is a tap (select) or a drag (move past 8 dp), never both.
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(n))
        // Node centre is world (140,130) -> screen (140,180).
        h.down(1, 140f, 180f, 1000L)
        assertEquals(CanvasGestureMode.NONE, h.machine.mode)
        assertTrue(h.ctx.selectedIds.isEmpty()) // not selected on down any more
        assertTrue(h.actions.none { it is CanvasGestureAction.SetNodes })
        h.move(1, 146f, 180f, 1010L) // 6 px: still inside the 8 dp slop
        assertEquals(100f, h.ctx.nodes[0].x, 0.001f)
        assertTrue(h.ctx.selectedIds.isEmpty())
        assertTrue(h.actions.none { it is CanvasGestureAction.SetNodes && it.recordHistory })
        h.move(1, 150f, 180f, 1020L) // 10 px: drag starts, unselected item selects first then moves
        assertEquals(listOf("n"), h.ctx.selectedIds)
        assertEquals(110f, h.ctx.nodes[0].x, 0.001f)
        assertEquals(100f, h.ctx.nodes[0].y, 0.001f)
        h.move(1, 155f, 185f, 1030L)
        assertEquals(115f, h.ctx.nodes[0].x, 0.001f)
        assertEquals(105f, h.ctx.nodes[0].y, 0.001f)
        h.up(1, 155f, 185f, 1040L)
        val nodeActions = h.actions.filterIsInstance<CanvasGestureAction.SetNodes>()
        assertTrue(nodeActions.size >= 2)
        assertTrue(nodeActions.first().recordHistory)
        assertTrue(nodeActions.drop(1).none { it.recordHistory })
        assertEquals(listOf("n"), h.ctx.selectedIds)
        assertEquals(115f, h.ctx.nodes[0].x, 0.001f)
    }


    @Test
    fun twoFingerPinchUsesFocalMidpointAndKeepsRotationAtZero() {
        val h = makeHarness(
            selected = listOf("x"),
            viewport = CanvasViewport(panX = 20f, panY = -10f, zoom = 1f, rotation = 12f)
        )
        h.down(1, 100f, 300f, 1000L)
        h.down(2, 300f, 300f, 1010L)
        assertEquals(CanvasGestureMode.NONE, h.machine.mode)
        assertEquals(2, h.machine.pointerCount)
        h.move(1, 50f, 300f, 1020L)
        h.move(2, 350f, 300f, 1030L)
        // dist 300 / 200 = 1.5; midpoint stays (200,300).
        assertEquals(1.5f, h.ctx.viewport.zoom, 0.001f)
        assertEquals(30f, h.ctx.viewport.panX, 0.01f)
        assertEquals(35f, h.ctx.viewport.panY, 0.01f)
        assertEquals(0f, h.ctx.viewport.rotation, 0.0001f)
        assertTrue(
            h.actions.filterIsInstance<CanvasGestureAction.SetViewport>()
                .all { it.viewport.rotation == 0f }
        )

        // Rotate the finger pair around the same midpoint: zoom changes, rotation stays 0.
        h.move(1, 100f, 200f, 1040L)
        h.move(2, 300f, 400f, 1050L)
        val expectedZoom = hypot(200f, 200f) / 200f
        assertEquals(expectedZoom, h.ctx.viewport.zoom, 0.001f)
        assertEquals(0f, h.ctx.viewport.rotation, 0.0001f)
        h.up(1, 100f, 200f, 1060L)
        h.up(2, 300f, 400f, 1070L)
        // Two finger ups must not count as an empty tap and clear selection.
        assertEquals(listOf("x"), h.ctx.selectedIds)
        assertEquals(0, h.machine.pointerCount)
    }

    @Test
    fun pinchZoomClampsBetween025And4() {
        val maxH = makeHarness()
        maxH.down(1, 100f, 300f, 1000L)
        maxH.down(2, 300f, 300f, 1010L)
        maxH.move(2, 5000f, 300f, 1020L)
        assertEquals(4f, maxH.ctx.viewport.zoom, 0.0001f)
        assertEquals(0f, maxH.ctx.viewport.rotation, 0.0001f)

        val minH = makeHarness()
        minH.down(1, 100f, 300f, 1000L)
        minH.down(2, 300f, 300f, 1010L)
        minH.move(2, 101f, 300f, 1020L)
        assertEquals(0.25f, minH.ctx.viewport.zoom, 0.0001f)
        assertEquals(0f, minH.ctx.viewport.rotation, 0.0001f)
    }

    @Test
    fun secondFingerCancelsActiveNodeDragAndRestoresNodes() {
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(n))
        h.down(1, 140f, 180f, 1000L)
        h.move(1, 160f, 180f, 1010L)
        assertEquals(120f, h.ctx.nodes[0].x, 0.001f)
        h.down(2, 300f, 300f, 1020L)
        assertEquals(100f, h.ctx.nodes[0].x, 0.001f)
        assertEquals(CanvasGestureMode.NONE, h.machine.mode)
        assertTrue(
            h.actions.filterIsInstance<CanvasGestureAction.SetNodes>()
                .last().let { !it.recordHistory && it.nodes[0].x == 100f }
        )
    }

    @Test
    fun seCornerHandleResizesWithDominantAxisScale() {
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(n), selected = listOf("n"))
        // SE corner world (180,160) -> screen (180,210).
        h.down(1, 180f, 210f, 1000L)
        assertEquals(CanvasGestureMode.RESIZE, h.machine.mode)
        assertTrue(h.actions.none { it is CanvasGestureAction.Select })
        // Drag +40, +20 world: sx 1.5, sy 1.333 -> s 1.5 -> 120 x 90.
        h.move(1, 220f, 230f, 1020L)
        val out = h.ctx.nodes[0]
        assertEquals(120f, out.width, 0.01f)
        assertEquals(90f, out.height, 0.01f)
        assertEquals(100f, out.x, 0.01f)
        assertEquals(100f, out.y, 0.01f)
        h.up(1, 220f, 230f, 1030L)
        assertTrue(h.actions.filterIsInstance<CanvasGestureAction.SetNodes>().first().recordHistory)
    }

    @Test
    fun nwCornerHandleKeepsOppositeCornerFixed() {
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(n), selected = listOf("n"))
        // NW corner world (100,100) -> screen (100,150).
        h.down(1, 100f, 150f, 1000L)
        assertEquals(CanvasGestureMode.RESIZE, h.machine.mode)
        // Move left edge to world x=60 -> dx=-40 -> s=1.5 -> 120 x 90, x=60, y=70.
        h.move(1, 60f, 150f, 1020L)
        val out = h.ctx.nodes[0]
        assertEquals(120f, out.width, 0.01f)
        assertEquals(90f, out.height, 0.01f)
        assertEquals(60f, out.x, 0.01f)
        assertEquals(70f, out.y, 0.01f)
        assertEquals(180f, out.x + out.width, 0.01f)
        assertEquals(160f, out.y + out.height, 0.01f)
    }

    @Test
    fun cornerHandleHitAreaCovers48dpAndStartsResize() {
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        // 20 dp outside the SE corner handle starts resize.
        val h20 = makeHarness(nodes = listOf(n), selected = listOf("n"))
        h20.down(1, 200f, 210f, 1000L) // world (200, 160), 20 dp right of SE
        assertEquals(CanvasGestureMode.RESIZE, h20.machine.mode)
        // 23 dp is inside the 24 dp hit radius.
        val h23 = makeHarness(nodes = listOf(n), selected = listOf("n"))
        h23.down(1, 203f, 210f, 1000L)
        assertEquals(CanvasGestureMode.RESIZE, h23.machine.mode)
        // 26 dp is outside the handle radius: the touch no longer resizes, it pans.
        val h26 = makeHarness(nodes = listOf(n), selected = listOf("n"))
        h26.down(1, 206f, 210f, 1000L)
        assertEquals(CanvasGestureMode.NONE, h26.machine.mode)
        h26.move(1, 256f, 210f, 1020L)
        h26.move(1, 306f, 210f, 1040L)
        assertEquals(50f, h26.ctx.viewport.panX, 0.001f)
    }


    @Test
    fun rotationHandleHitAreaCovers48dpAndStartsRotate() {
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(n), selected = listOf("n"))
        // Rotation handle local (40,-24) -> screen (140,126). 20 dp to the left.
        h.down(1, 120f, 126f, 1000L)
        assertEquals(CanvasGestureMode.ROTATE, h.machine.mode)
    }

    @Test
    fun rotateNodesAroundCenterRotatesOnlySelectedAroundOwnCenter() {
        val a = node(id = "a", x = 100f, y = 100f, w = 80f, h = 60f, rotation = 30f)
        val b = node(id = "b", x = 0f, y = 0f, w = 10f, h = 10f)
        val out = rotateNodesAroundCenter(listOf(a, b), listOf("a"), 30f)
        assertEquals(140f, out[0].x + out[0].width / 2f, 0.01f)
        assertEquals(130f, out[0].y + out[0].height / 2f, 0.01f)
        assertEquals(100f, out[0].x, 0.01f)
        assertEquals(100f, out[0].y, 0.01f)
        assertEquals(60f, out[0].rotation, 0.01f)
        assertEquals(b, out[1])
    }

    @Test
    fun rotationHandleRotatesNodeAndDoesNotMoveViewport() {
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(n), selected = listOf("n"))
        val startVp = h.ctx.viewport.copy()
        // Rotation handle local (40,-24) -> world (140,76) -> screen (140,126).
        h.down(1, 140f, 126f, 1000L)
        assertEquals(CanvasGestureMode.ROTATE, h.machine.mode)
        // Drag to the right of the centre (world 200,130): raw angle 0 + 90 = 90.
        h.move(1, 200f, 180f, 1020L)
        assertEquals(90f, h.ctx.nodes[0].rotation, 0.01f)
        h.up(1, 200f, 180f, 1030L)
        assertEquals(startVp.zoom, h.ctx.viewport.zoom, 0.0001f)
        assertEquals(startVp.panX, h.ctx.viewport.panX, 0.0001f)
        assertEquals(startVp.panY, h.ctx.viewport.panY, 0.0001f)
        assertEquals(0f, h.ctx.viewport.rotation, 0.0001f)
    }

    @Test
    fun doubleTapTextOpensInlineTextEditor() {
        val t = node(id = "txt", type = NodeType.TEXT, x = 100f, y = 100f, w = 120f, h = 40f, text = "Hello")
        val h = makeHarness(nodes = listOf(t))
        // Centre world (160,120) -> screen (160,170).
        h.down(1, 160f, 170f, 1000L)
        h.up(1, 160f, 170f, 1030L)
        assertTrue(h.actions.none { it is CanvasGestureAction.StartTextEdit })
        h.down(1, 160f, 170f, 1100L)
        val second = h.actions.takeLast(4)
        assertTrue(second.any { it is CanvasGestureAction.StartTextEdit && it.nodeId == "txt" })
        assertTrue(second.any { it is CanvasGestureAction.Select && it.ids == listOf("txt") })
        assertTrue(second.none { it is CanvasGestureAction.ZoomToSelection || it is CanvasGestureAction.OpenEditSheet })
        assertEquals(CanvasGestureMode.NONE, h.machine.mode)
    }

    @Test
    fun doubleTapCardOpensTheEditSheet() {
        val card = node(
            id = "card",
            type = NodeType.CARD,
            x = 100f,
            y = 100f,
            w = 220f,
            h = 112f
        )
        val h = makeHarness(nodes = listOf(card))
        // Centre world (210,156) -> screen (210,206).
        h.down(1, 210f, 206f, 1000L)
        h.up(1, 210f, 206f, 1030L)
        h.down(1, 210f, 206f, 1100L)
        val second = h.actions.takeLast(4)
        assertTrue(second.contains(CanvasGestureAction.OpenEditSheet))
        assertTrue(second.any { it is CanvasGestureAction.Select && it.ids == listOf("card") })
        assertTrue(second.none { it is CanvasGestureAction.StartTextEdit || it is CanvasGestureAction.ZoomToSelection })
        assertEquals(CanvasGestureMode.NONE, h.machine.mode)
    }

    @Test
    fun doubleTapShapeSelectsItAndZoomsToSelection() {
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(n))
        h.down(1, 140f, 180f, 1000L)
        h.up(1, 140f, 180f, 1030L)
        h.down(1, 140f, 180f, 1100L)
        val second = h.actions.takeLast(4)
        assertTrue(second.any { it is CanvasGestureAction.Select && it.ids == listOf("n") })
        assertTrue(second.contains(CanvasGestureAction.ZoomToSelection))
        assertTrue(second.none { it is CanvasGestureAction.StartTextEdit || it is CanvasGestureAction.OpenEditSheet })
        assertEquals(CanvasGestureMode.NONE, h.machine.mode)
    }

    @Test
    fun singleTapOnEmptyClearsSelectionAndDraggingSelectedItemMovesWholeSelection() {
        val a = node(id = "a", x = 100f, y = 100f, w = 80f, h = 60f)
        val b = node(id = "b", x = 100f, y = 300f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(a, b), selected = listOf("a", "b"))
        // Drag item a (already part of the multi-selection): both items move.
        h.down(1, 140f, 180f, 1000L)
        h.move(1, 170f, 200f, 1020L)
        assertEquals(130f, h.ctx.nodes[0].x, 0.001f)
        assertEquals(130f, h.ctx.nodes[1].x, 0.001f)
        assertEquals(320f, h.ctx.nodes[1].y, 0.001f)
        h.up(1, 170f, 200f, 1040L)
        assertEquals(listOf("a", "b"), h.ctx.selectedIds)
        // A single tap on empty clears the selection.
        h.down(1, 20f, 700f, 1500L)
        h.up(1, 20f, 700f, 1540L)
        assertTrue(h.ctx.selectedIds.isEmpty())
    }


    @Test
    fun liveBlockTouchFractionCoversTheWholeBlockAndChromeSitsOutside() {
        val block = node(id = "b", x = 100f, y = 100f, w = 200f, h = 120f).copy(htmlBlockId = "bencho-x")
        val vp = CanvasViewport(0f, 0f, 1f, 0f)
        // World centre (200, 160) -> screen (200, 210) on the 400 x 800 canvas.
        val centre = liveBlockTouchFraction(block, 200f, 210f, vp, board, canvasW, canvasH)
        assertTrue(centre != null)
        assertEquals(0.5f, centre!!.first, 0.001f)
        assertEquals(0.5f, centre.second, 0.001f)
        // The old 2 dp border guard is gone: the whole block is the live page.
        assertTrue(liveBlockTouchFraction(block, 102f, 210f, vp, board, canvasW, canvasH) != null)
        // The old corner exclusion is gone too: corners hit the live page.
        assertTrue(liveBlockTouchFraction(block, 115f, 165f, vp, board, canvasW, canvasH) != null)
        // Editor controls sit outside the body: corner handle, rotate knob, move grip, outer band.
        // At zoom 1 on this 400 x 800 canvas, block top is 150 so the natural grip (76) is above
        // CANVAS_TOP_GUARD_DP (120) and flips below the block (284..310).
        val grip = moveGripPlacement(block, vp, board, canvasW, canvasH)
        assertTrue(grip.flippedBelow)
        assertTrue(grip.top >= CANVAS_TOP_GUARD_DP)
        assertEquals(LiveBlockChrome.RESIZE, liveBlockChromeHit(block, 102f, 150f, vp, board, canvasW, canvasH))
        assertEquals(LiveBlockChrome.ROTATE, liveBlockChromeHit(block, 200f, 126f, vp, board, canvasW, canvasH))
        assertEquals(
            LiveBlockChrome.MOVE_GRIP,
            liveBlockChromeHit(block, grip.left + grip.width / 2f, grip.top + grip.height / 2f, vp, board, canvasW, canvasH)
        )
        assertEquals(LiveBlockChrome.MOVE_BAND, liveBlockChromeHit(block, 90f, 210f, vp, board, canvasW, canvasH))
        assertEquals(LiveBlockChrome.NONE, liveBlockChromeHit(block, 200f, 210f, vp, board, canvasW, canvasH))
        // A point outside the body is null for the live page.
        assertTrue(liveBlockTouchFraction(block, 90f, 160f, vp, board, canvasW, canvasH) == null)
        // Move and up events still report a fraction past the edge.
        val outside = liveBlockFractionAnywhere(block, 105f, 210f, vp, board, canvasW, canvasH)
        assertEquals(0.025f, outside.first, 0.001f)
    }

    @Test
    fun atomsPillTapUsesScreenSpaceAtAnyZoom() {
        val block = node(id = "b", x = 100f, y = 100f, w = 200f, h = 120f).copy(htmlBlockId = "bencho-x")
        val vp = CanvasViewport(0f, 0f, 0.5f, 0f)
        val place = atomsPillPlacement(block, vp, board, canvasW, canvasH)
        val knob = rotateKnobScreenRect(block, vp, board, canvasW, canvasH, extraPaddingDp = 0f)
        val pill = place.toRect()
        val overlapsKnob = pill.left < knob.right && pill.right > knob.left &&
            pill.top < knob.bottom && pill.bottom > knob.top
        assertFalse("ATOMS pill must stay clear of rotate knob", overlapsKnob)
        assertTrue(place.top >= CANVAS_TOP_GUARD_DP)
        val h = makeHarness(nodes = listOf(block), selected = listOf("b"), viewport = vp)
        val tapX = place.left + place.width / 2f
        val tapY = place.top + place.height / 2f
        h.down(1, tapX, tapY, 1000L)
        assertTrue(h.actions.any { it is CanvasGestureAction.EnterAtomMode && it.nodeId == "b" })
        h.up(1, tapX, tapY, 1040L)
    }

    @Test
    fun atomsPillOnTopOfArtboardMovesToTagRowClearOfBlock() {
        val block = node(id = "b", x = 100f, y = 60f, w = 200f, h = 120f).copy(htmlBlockId = "bencho-x")
        val vp = CanvasViewport(0f, 0f, 1f, 0f)
        val place = atomsPillPlacement(block, vp, board, canvasW, canvasH)
        val knob = rotateKnobScreenRect(block, vp, board, canvasW, canvasH, extraPaddingDp = 0f)
        val grip = moveGripPlacement(block, vp, board, canvasW, canvasH).toRect()
        val pill = place.toRect()
        assertTrue(place.top >= CANVAS_TOP_GUARD_DP)
        assertFalse(pill.left < knob.right && pill.right > knob.left && pill.top < knob.bottom && pill.bottom > knob.top)
        assertFalse(pill.left < grip.right && pill.right > grip.left && pill.top < grip.bottom && pill.bottom > grip.top)
        assertTrue(place.left >= 8f && place.left + place.width <= canvasW - 8f)
        val h = makeHarness(nodes = listOf(block), selected = listOf("b"))
        val px = place.left + place.width / 2f
        val py = place.top + place.height / 2f
        h.down(1, px, py, 1500L)
        assertTrue(h.actions.any { it is CanvasGestureAction.EnterAtomMode && it.nodeId == "b" })
        h.up(1, px, py, 1540L)
    }

    @Test
    fun atomsPillMidCanvasKeepsThirtyDpOffset() {
        val block = node(id = "b", x = 100f, y = 300f, w = 200f, h = 120f).copy(htmlBlockId = "bencho-x")
        val vp = CanvasViewport(0f, 0f, 1f, 0f)
        val place = atomsPillPlacement(block, vp, board, canvasW, canvasH)
        val tl = canvasWorldToScreen(CanvasPoint(100f, 300f), vp, board, canvasW, canvasH)
        assertEquals(tl.x + 30f, place.left, 0.01f)
        assertEquals(tl.y - 30f, place.top, 0.01f)
    }

    @Test
    fun atomModeTapOnTextAtomEmitsPickAtom() {
        val block = node(id = "b", x = 100f, y = 100f, w = 260f, h = 130f).copy(htmlBlockId = "bencho-x")
        val atom = BlockAtom(id = "t1", x = 10f, y = 10f, w = 80f, h = 20f, kind = "text", tag = "h1", text = "Wake")
        val h = makeHarness(nodes = listOf(block), selected = listOf("b"))
        h.ctx = h.ctx.copy(atomModeNodeId = "b", blockAtoms = mapOf("b" to listOf(atom)))
        // Atom centre in natural units (50, 20) -> node local (25, 10) -> world (125, 110).
        val p = h.screen(125f, 110f)
        h.down(1, p.first, p.second, 1000L)
        assertTrue(h.actions.any { it is CanvasGestureAction.PickAtom && it.nodeId == "b" && it.atomId == "t1" })
        h.up(1, p.first, p.second, 1040L)
    }

    @Test
    fun atomModeTapOnTextOverPaintedPanelPicksText() {
        val block = node(id = "b", x = 100f, y = 100f, w = 260f, h = 130f).copy(htmlBlockId = "bencho-x")
        val label = BlockAtom(id = "t1", x = 10f, y = 10f, w = 80f, h = 20f, kind = "text", tag = "p", text = "Dimensions")
        val panel = BlockAtom(id = "b1", x = 5f, y = 5f, w = 120f, h = 100f, kind = "box", tag = "div", text = "")
        val h = makeHarness(nodes = listOf(block), selected = listOf("b"))
        h.ctx = h.ctx.copy(atomModeNodeId = "b", blockAtoms = mapOf("b" to listOf(label, panel)))
        // Label centre is inside the painted panel that is collected after it.
        val p = h.screen(125f, 110f)
        h.down(1, p.first, p.second, 1000L)
        assertTrue(h.actions.any { it is CanvasGestureAction.PickAtom && it.nodeId == "b" && it.atomId == "t1" })
        h.up(1, p.first, p.second, 1040L)
    }

    @Test
    fun atomModeTapMapsThroughContentBox() {
        // Page drawn through a trimmed content box: CSS (40, 100, 400) fills a
        // 390 x 390 node, so page y 320 lands at node local y 214.5, not 240.
        val block = node(id = "b", x = 100f, y = 100f, w = 390f, h = 390f).copy(htmlBlockId = "bencho-x")
        val atom = BlockAtom(id = "t1", x = 60f, y = 320f, w = 80f, h = 20f, kind = "text", tag = "p", text = "Workspace")
        val h = makeHarness(nodes = listOf(block), selected = listOf("b"))
        h.ctx = h.ctx.copy(
            atomModeNodeId = "b",
            blockAtoms = mapOf("b" to listOf(atom)),
            blockContentBox = mapOf("b" to com.example.inkstudio.model.BlockContentBox(40f, 100f, 400f, 400f))
        )
        // Drawn atom centre: local (58.5, 224.25) -> world (158.5, 324.25).
        val hit = h.screen(158.5f, 324.25f)
        h.down(1, hit.first, hit.second, 1000L)
        assertTrue(h.actions.any { it is CanvasGestureAction.PickAtom && it.atomId == "t1" })
        h.up(1, hit.first, hit.second, 1040L)
        // The old page-scale mapping point (no content box) falls in blank space.
        val h2 = makeHarness(nodes = listOf(block), selected = listOf("b"))
        h2.ctx = h2.ctx.copy(atomModeNodeId = "b", blockAtoms = mapOf("b" to listOf(atom)))
        val miss = h2.screen(158.5f, 324.25f)
        h2.down(1, miss.first, miss.second, 1000L)
        assertTrue(h2.actions.none { it is CanvasGestureAction.PickAtom })
        h2.up(1, miss.first, miss.second, 1040L)
    }

    @Test
    fun atomsPillUnderTopBlockSitsAfterLeftTagChips() {
        val phoneH = 1030f
        val block = node(id = "b", x = 0f, y = 0f, w = 400f, h = 120f).copy(htmlBlockId = "bencho-x")
        val vp = CanvasViewport(0f, 0f, 1f, 0f)
        val place = atomsPillPlacement(block, vp, board, canvasW, phoneH)
        val tl = canvasWorldToScreen(CanvasPoint(0f, 0f), vp, board, canvasW, phoneH)
        val knob = rotateKnobScreenRect(block, vp, board, canvasW, phoneH, extraPaddingDp = 0f)
        val grip = moveGripPlacement(block, vp, board, canvasW, phoneH).toRect()
        val pill = place.toRect()
        assertEquals(165f, tl.y, 0.01f)
        assertTrue(place.top >= CANVAS_TOP_GUARD_DP)
        assertTrue(place.top + ATOMS_PILL_HEIGHT_DP <= tl.y)
        assertFalse(pill.left < knob.right && pill.right > knob.left && pill.top < knob.bottom && pill.bottom > knob.top)
        assertFalse(pill.left < grip.right && pill.right > grip.left && pill.top < grip.bottom && pill.bottom > grip.top)
        assertTrue(place.left >= 8f && place.left + place.width <= canvasW - 8f)
    }

    @Test
    fun fitZoomSelectionControlsAndGuidesNeverCollide() {
        // Simulates 393 dp wide phone at 72% Fit zoom with a top live block and default guides.
        val phoneW = 393f
        val phoneH = 740f
        val flipBoard = Artboard(
            id = "ab", name = "Samsung Galaxy Z Flip7", x = 0f, y = 0f, width = 390f, height = 844f,
            pinnedGuides = listOf(
                PinnedGuide(id = "gv", isVertical = true, position = 195f),
                PinnedGuide(id = "gh", isVertical = false, position = 140f)
            )
        )
        val vp = CanvasViewport(panX = 0f, panY = 72f, zoom = 0.72f)
        val block = node(id = "b", x = 20f, y = 0f, w = 350f, h = 180f).copy(htmlBlockId = "bencho-top")

        val grip = moveGripPlacement(block, vp, flipBoard, phoneW, phoneH)
        val knob = rotateKnobScreenRect(block, vp, flipBoard, phoneW, phoneH, extraPaddingDp = 0f)
        val pill = atomsPillPlacement(block, vp, flipBoard, phoneW, phoneH)

        // Move grip flips below the top block and stays draggable on its drawn pill.
        assertTrue("Move grip should flip below top guard at Fit zoom", grip.flippedBelow)
        assertTrue(grip.top >= CANVAS_TOP_GUARD_DP)
        assertEquals(
            LiveBlockChrome.MOVE_GRIP,
            liveBlockChromeHit(block, grip.left + grip.width / 2f, grip.top + grip.height / 2f, vp, flipBoard, phoneW, phoneH)
        )

        // ATOMS pill stays below top guard and clear of both rotate knob and grip pill.
        assertTrue(pill.top >= CANVAS_TOP_GUARD_DP)
        fun overlaps(a: CanvasRect, b: CanvasRect): Boolean =
            a.left < b.right && a.right > b.left && a.top < b.bottom && a.bottom > b.top
        assertFalse("ATOMS pill overlaps rotate knob", overlaps(pill.toRect(), knob))
        assertFalse("ATOMS pill overlaps move grip", overlaps(pill.toRect(), grip.toRect()))
        assertFalse("Move grip overlaps rotate knob", overlaps(grip.toRect(), knob))

        // Pinned-guide handles clamp strictly below the top guard and avoid knob, grip, pill, and each other.
        val avoid = mutableListOf(
            rotateKnobScreenRect(block, vp, flipBoard, phoneW, phoneH, extraPaddingDp = 4f),
            grip.toRect(),
            pill.toRect()
        )
        val guideRects = mutableListOf<CanvasRect>()
        for (pg in flipBoard.pinnedGuides) {
            val center = pinnedGuideHandleCenter(pg, flipBoard, vp, phoneW, phoneH, avoidRects = avoid)
            val box = CanvasRect(
                center.x - PINNED_GUIDE_HANDLE_HALF_DP,
                center.y - PINNED_GUIDE_HANDLE_HALF_DP,
                center.x + PINNED_GUIDE_HANDLE_HALF_DP,
                center.y + PINNED_GUIDE_HANDLE_HALF_DP
            )
            assertTrue("Guide ${pg.id} handle top must clear top guard", box.top >= CANVAS_TOP_GUARD_DP)
            assertFalse("Guide ${pg.id} overlaps rotate knob", overlaps(box, knob))
            assertFalse("Guide ${pg.id} overlaps move grip", overlaps(box, grip.toRect()))
            assertFalse("Guide ${pg.id} overlaps ATOMS pill", overlaps(box, pill.toRect()))
            guideRects.forEach { prev ->
                assertFalse("Guide ${pg.id} overlaps earlier guide handle", overlaps(box, prev))
            }
            guideRects.add(box)
            avoid.add(box)
        }

        // Touching anywhere on the visible rotate knob circle must rotate, never enter atom mode.
        val knobCenter = canvasWorldToScreen(
            CanvasPoint(block.x + block.width / 2f, block.y - ROTATE_KNOB_OFFSET_DP / vp.zoom),
            vp, flipBoard, phoneW, phoneH
        )
        val r = ROTATE_KNOB_VISUAL_RADIUS_DP
        val samples = listOf(
            knobCenter.x to knobCenter.y,
            knobCenter.x to knobCenter.y - r,
            knobCenter.x to knobCenter.y + r,
            knobCenter.x - r to knobCenter.y,
            knobCenter.x + r to knobCenter.y
        )
        for ((sx, sy) in samples) {
            val m = CanvasGestureMachine()
            val ctx = CanvasGestureContext(
                canvasWidth = phoneW,
                canvasHeight = phoneH,
                artboard = flipBoard,
                viewport = vp,
                nodes = listOf(block),
                selectedIds = listOf("b")
            )
            val downActions = m.onPointerDown(ctx, 1, sx, sy, 1000L)
            assertTrue(
                "Touch at ($sx, $sy) on rotate knob must not enter atom mode",
                downActions.none { it is CanvasGestureAction.EnterAtomMode }
            )
            val moveActions = m.onPointerMove(ctx, 1, sx + 28f, sy + 4f, 1032L)
            val rotated = moveActions.filterIsInstance<CanvasGestureAction.SetNodes>()
                .lastOrNull()?.nodes?.firstOrNull { it.id == "b" }
            assertNotNull("Dragging visible rotate knob must rotate node", rotated)
            assertTrue("Node rotation should change when knob is dragged", kotlin.math.abs(rotated!!.rotation) > 0.5f)
            m.onPointerUp(ctx, 1, sx + 28f, sy + 4f, 1064L)
        }
    }
}
