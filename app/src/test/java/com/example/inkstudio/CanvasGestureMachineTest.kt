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
import com.example.inkstudio.ui.canvas.atomsPillPlacement
import com.example.inkstudio.ui.canvas.canvasWorldToScreen
import com.example.inkstudio.ui.canvas.liveBlockFractionAnywhere
import com.example.inkstudio.ui.canvas.liveBlockTouchFraction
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

    @Test
    fun fitBoardUsesTheWebFitFormula() {
        val ab = Artboard("ab", "A", 0f, 0f, 390f, 700f)
        val vp = CanvasViewportMath.fitBoard(393f, 852f, ab)
        val expected = min((393f - 24f) / 390f, (852f - 120f - 117f) / 700f)
        assertEquals(expected, vp.zoom, 0.0001f)
        assertEquals(0f, vp.panX, 0.0001f)
        // 100dp top clearance (header + tag) and 80dp bottom clearance.
        assertEquals(10f, vp.panY, 0.0001f)
        assertEquals(0f, vp.rotation, 0.0001f)
        // The old mockup frame fitted 240 x 520 dp and gave about 0.615 here.
        assertTrue(vp.zoom > 0.85f)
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
        assertEquals(CanvasGestureMode.PAN, h.machine.mode)
        h.move(1, 70f, 730f, 1020L)
        assertEquals(50f, h.ctx.viewport.panX, 0.001f)
        assertEquals(30f, h.ctx.viewport.panY, 0.001f)
        assertEquals(1f, h.ctx.viewport.zoom, 0.001f)
        assertEquals(0f, h.ctx.viewport.rotation, 0.001f)
        h.up(1, 70f, 730f, 1040L)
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
    fun doubleTapOnEmptyCanvasEmitsFitAndDoesNotStartMarquee() {
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(n))
        // Empty point at world (20, 600) -> screen (20, 650).
        h.down(1, 20f, 650f, 1000L)
        h.up(1, 20f, 650f, 1040L)
        h.down(1, 20f, 650f, 1160L)
        assertTrue(h.actions.contains(CanvasGestureAction.ZoomToSelection))
        assertEquals(CanvasGestureMode.NONE, h.machine.mode)
        assertTrue(h.actions.none { it is CanvasGestureAction.SetMarquee && it.rect != null })
        h.up(1, 20f, 650f, 1200L)
        assertTrue(h.actions.none { it is CanvasGestureAction.SetMarquee })
    }

    @Test
    fun doubleTapOnEmptyCanvasNeedsShortGapAndSmallDistance() {
        // 340 ms after release is past the 320 ms window.
        val slow = makeHarness()
        slow.down(1, 20f, 650f, 1000L)
        slow.up(1, 20f, 650f, 1040L)
        slow.down(1, 20f, 650f, 1380L)
        assertEquals(CanvasGestureMode.PAN, slow.machine.mode)
        assertTrue(slow.actions.none { it is CanvasGestureAction.ZoomToSelection })

        val far = makeHarness()
        far.down(1, 20f, 650f, 1000L)
        far.up(1, 20f, 650f, 1040L)
        far.down(1, 60f, 650f, 1120L) // 40 dp from the first tap
        assertEquals(CanvasGestureMode.PAN, far.machine.mode)
        assertTrue(far.actions.none { it is CanvasGestureAction.ZoomToSelection })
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
    fun longPressOnSelectedNodeEmitsSelectionQuickMenuAndKeepsSelection() {
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(n), selected = listOf("n"))
        // Node centre world (140, 130) -> screen (140, 180).
        h.down(1, 140f, 180f, 1000L)
        val acts = h.machine.onTick(h.ctx, 140f, 180f, 1000L + LONG_PRESS_MS)
        val menu = acts.filterIsInstance<CanvasGestureAction.ShowQuickMenu>().singleOrNull()
        assertNotNull(menu)
        assertEquals(CanvasQuickMenuKind.SELECTION, menu!!.kind)
        assertEquals(140f, menu.x, 0.01f)
        assertEquals(180f, menu.y, 0.01f)
        h.dispatch(acts)
        h.up(1, 140f, 180f, 1500L)
        assertEquals(listOf("n"), h.ctx.selectedIds)
        assertTrue(h.actions.none { it is CanvasGestureAction.SetNodes })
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
    fun singleDragMovesNodeAfterThreePxThreshold() {
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(n))
        // Node centre is world (140,130) -> screen (140,180).
        h.down(1, 140f, 180f, 1000L)
        assertEquals(CanvasGestureMode.MOVE, h.machine.mode)
        assertEquals(listOf("n"), h.ctx.selectedIds)
        h.move(1, 142f, 180f, 1010L) // 2 px: below threshold
        assertEquals(100f, h.ctx.nodes[0].x, 0.001f)
        assertTrue(h.actions.none { it is CanvasGestureAction.SetNodes && it.recordHistory })
        h.move(1, 144f, 180f, 1020L) // 4 px: moves
        assertEquals(104f, h.ctx.nodes[0].x, 0.001f)
        assertEquals(100f, h.ctx.nodes[0].y, 0.001f)
        h.move(1, 150f, 185f, 1030L)
        assertEquals(110f, h.ctx.nodes[0].x, 0.001f)
        assertEquals(105f, h.ctx.nodes[0].y, 0.001f)
        h.up(1, 150f, 185f, 1040L)
        val nodeActions = h.actions.filterIsInstance<CanvasGestureAction.SetNodes>()
        assertEquals(2, nodeActions.size)
        assertTrue(nodeActions.first().recordHistory)
        assertFalse(nodeActions.last().recordHistory)
        assertEquals(listOf("n"), h.ctx.selectedIds)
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
        // 26 dp is outside the hit radius.
        val h26 = makeHarness(nodes = listOf(n), selected = listOf("n"))
        h26.down(1, 206f, 210f, 1000L)
        assertEquals(CanvasGestureMode.PAN, h26.machine.mode)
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
    fun doubleTapSecondOnEmptyEmitsFitAfterSelectionClears() {
        val n = node(x = 100f, y = 100f, w = 80f, h = 60f)
        val h = makeHarness(nodes = listOf(n), selected = listOf("n"))
        h.down(1, 20f, 650f, 1000L)
        h.up(1, 20f, 650f, 1040L)
        assertTrue(h.ctx.selectedIds.isEmpty())
        h.down(1, 20f, 650f, 1160L)
        assertTrue(h.actions.contains(CanvasGestureAction.ZoomToSelection))
        assertTrue(h.actions.none { it is CanvasGestureAction.SetMarquee })
        h.up(1, 20f, 650f, 1200L)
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
        assertEquals(LiveBlockChrome.RESIZE, liveBlockChromeHit(block, 102f, 150f, vp, board, canvasW, canvasH))
        assertEquals(LiveBlockChrome.ROTATE, liveBlockChromeHit(block, 200f, 126f, vp, board, canvasW, canvasH))
        assertEquals(LiveBlockChrome.MOVE_GRIP, liveBlockChromeHit(block, 200f, 90f, vp, board, canvasW, canvasH))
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
        val h = makeHarness(nodes = listOf(block), selected = listOf("b"), viewport = vp)
        val tl = h.screen(100f, 100f)
        // Pill sits 30 dp right of the block top-left and 30 dp above it.
        val tapX = tl.first + 60f
        val tapY = tl.second - 18f
        h.down(1, tapX, tapY, 1000L)
        assertTrue(h.actions.any { it is CanvasGestureAction.EnterAtomMode && it.nodeId == "b" })
        h.up(1, tapX, tapY, 1040L)
    }

    @Test
    fun atomsPillOnTopOfArtboardMovesToTagRowClearOfBlock() {
        // Block near the artboard top (screen y 110 on this canvas), so the
        // tag-row guard (min top 108) would push the pill onto the block.
        val block = node(id = "b", x = 100f, y = 60f, w = 200f, h = 120f).copy(htmlBlockId = "bencho-x")
        val place = atomsPillPlacement(block, CanvasViewport(0f, 0f, 1f, 0f), board, canvasW, canvasH)
        val tl = canvasWorldToScreen(CanvasPoint(100f, 60f), CanvasViewport(0f, 0f, 1f, 0f), board, canvasW, canvasH)
        // Pill sits on the tag row line right after the left tag chips (48 dp
        // chip + 6 gap + 24 dp add chip + 8 gap), entirely above the block, and
        // stays clear of the right edge where the artboard switcher sits.
        assertEquals(tl.x - 100f + 48f + 6f + 24f + 8f, place.left, 0.01f)
        // Board top is 50 on this canvas, so the 74 dp header guard sets the row.
        assertEquals(74f, place.top, 0.01f)
        assertTrue(place.top + ATOMS_PILL_HEIGHT_DP <= tl.y)
        assertTrue(place.left >= 8f && place.left + place.width <= canvasW - 8f)
        assertTrue(place.left + place.width < canvasW - 150f)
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
        // Block flush with the board top: the tag guard moves the pill to the
        // tag row. It must sit right of the MY / + chips, not at the right edge
        // where the artboard switcher's + chip covers it.
        // Phone-shaped canvas (400 x 1030): board top at y 165, block flush with
        // it (same geometry as the emulator run where the pill sat under +).
        val phoneH = 1030f
        val block = node(id = "b", x = 0f, y = 0f, w = 400f, h = 120f).copy(htmlBlockId = "bencho-x")
        val vp = CanvasViewport(0f, 0f, 1f, 0f)
        val place = atomsPillPlacement(block, vp, board, canvasW, phoneH)
        val tl = canvasWorldToScreen(CanvasPoint(0f, 0f), vp, board, canvasW, phoneH)
        assertEquals(165f, tl.y, 0.01f)
        // Tag row sits 26 dp above the board top: 139, pill ends at 163 < 165.
        assertEquals(tl.y - 26f, place.top, 0.01f)
        assertTrue(place.top + ATOMS_PILL_HEIGHT_DP <= tl.y)
        // Left tag chips: 48 dp chip + 6 gap + 24 dp add chip, then 8 dp gap.
        assertEquals(tl.x + 48f + 6f + 24f + 8f, place.left, 0.01f)
        assertTrue(place.left + place.width < canvasW - 150f)
    }
}
