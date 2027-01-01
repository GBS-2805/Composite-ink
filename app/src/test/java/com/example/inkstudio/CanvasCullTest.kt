package com.example.inkstudio

import com.example.inkstudio.data.MasterPages
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.canvas.CanvasCull
import com.example.inkstudio.ui.canvas.WorldRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasCullTest {
    private val board = Artboard(id = "ab-1", name = "Page", x = 0f, y = 0f, width = 400f, height = 800f)

    private fun node(
        id: String,
        x: Float,
        y: Float,
        w: Float = 40f,
        h: Float = 40f,
        type: NodeType = NodeType.RECT
    ) = SceneNode(id = id, name = id, type = type, x = x, y = y, width = w, height = h)

    private fun visibleRect(
        viewport: CanvasViewport = CanvasViewport(panX = 0f, panY = 0f, zoom = 1f),
        board: Artboard = this.board
    ) = CanvasCull.visibleWorldRect(viewport, board, 400f, 800f, screenMarginDp = 0f)

    @Test
    fun offscreenPageIsSkippedAndPartiallyVisiblePageIsKept() {
        val visible = visibleRect()
        val screenPage = Artboard(id = "p1", name = "On", x = 0f, y = 0f, width = 400f, height = 800f)
        val neighbour = Artboard(id = "p2", name = "Next", x = 460f, y = 0f, width = 400f, height = 800f)
        val far = Artboard(id = "p3", name = "Far", x = 5000f, y = 0f, width = 400f, height = 800f)

        assertTrue(CanvasCull.isBoardVisible(screenPage, visible))
        assertFalse(CanvasCull.isBoardVisible(far, visible))
        // The next page starts off screen; move it so only 20 units peek into view.
        val peeking = neighbour.copy(x = 380f)
        assertTrue(CanvasCull.isBoardVisible(peeking, visible))
        // With a viewport panned onto the neighbour, it is visible and the first page is not.
        val panned = visibleRect(CanvasViewport(panX = -900f, panY = 0f, zoom = 1f))
        assertTrue(CanvasCull.isBoardVisible(neighbour, panned))
        assertFalse(CanvasCull.isBoardVisible(screenPage, panned))
    }

    @Test
    fun offscreenPlainNodeIsCulledAndOnscreenNodeIsKept() {
        val visible = visibleRect()
        val on = node("on", 100f, 100f)
        val off = node("off", 900f, 100f)
        assertTrue(CanvasCull.nodeWorldBounds(on).intersects(visible))
        assertFalse(CanvasCull.nodeWorldBounds(off).intersects(visible))

        assertTrue(CanvasCull.isPlacedVisible(MasterPages.Placed(on), visible, emptySet(), false))
        assertFalse(CanvasCull.isPlacedVisible(MasterPages.Placed(off), visible, emptySet(), false))
    }

    @Test
    fun selectedAndEffectNodesAreNeverCulled() {
        val visible = visibleRect()
        val off = node("off", 900f, 100f)
        // Selected node: its handles and rotate knob may sit outside the box.
        assertTrue(CanvasCull.isPlacedVisible(MasterPages.Placed(off), visible, setOf("off"), false))
        // Shadow, blur, effects, mask, blend mode, image and live block nodes are kept.
        val shadowed = off.copy(shadowBlur = 20f)
        assertTrue(CanvasCull.isPlacedVisible(MasterPages.Placed(shadowed), visible, emptySet(), false))
        val blended = off.copy(blendMode = BlendModeType.MULTIPLY)
        assertTrue(CanvasCull.isPlacedVisible(MasterPages.Placed(blended), visible, emptySet(), false))
        val image = node("img", 900f, 100f, type = NodeType.IMAGE)
        assertTrue(CanvasCull.isPlacedVisible(MasterPages.Placed(image), visible, emptySet(), false))
        val hidden = off.copy(visible = false)
        assertFalse(CanvasCull.isPlacedVisible(MasterPages.Placed(hidden), visible, emptySet(), false))
    }

    @Test
    fun rotatedNodeBoundsContainTheRotatedBoxAtTheEdge() {
        val visible = visibleRect()
        // A node sitting just right of the viewport, rotated 45 degrees around its centre,
        // reaches back across the edge and must be kept.
        val rotated = node("rot", 395f, 300f, w = 80f, h = 80f).copy(rotation = 45f)
        val bounds = CanvasCull.nodeWorldBounds(rotated)
        assertTrue(bounds.left < 395f)
        assertTrue(bounds.intersects(visible))
        assertTrue(CanvasCull.isPlacedVisible(MasterPages.Placed(rotated), visible, emptySet(), false))

        val farRotated = rotated.copy(x = 2000f)
        assertFalse(CanvasCull.isPlacedVisible(MasterPages.Placed(farRotated), visible, emptySet(), false))
    }

    @Test
    fun rotatedViewportCullsWithTheCameraRotation() {
        val upright = visibleRect(CanvasViewport(panX = 0f, panY = 0f, zoom = 1f, rotation = 0f))
        val quarterTurn = visibleRect(CanvasViewport(panX = 0f, panY = 0f, zoom = 1f, rotation = 90f))
        // A quarter turn swaps the visible box around the board centre.
        assertEquals(400f, upright.right - upright.left - 2f * CanvasCull.WORLD_MARGIN, 1f)
        assertEquals(800f, quarterTurn.right - quarterTurn.left - 2f * CanvasCull.WORLD_MARGIN, 1f)
    }

    @Test
    fun lowDetailUsesPlainBoxesAndSkipsHiddenOrFarLayers() {
        val visible = WorldRect(0f, 0f, 400f, 800f)
        assertTrue(CanvasCull.isLowDetailVisible(node("a", 100f, 100f), visible))
        assertFalse(CanvasCull.isLowDetailVisible(node("b", 900f, 100f), visible))
        assertFalse(CanvasCull.isLowDetailVisible(node("c", 100f, 100f).copy(visible = false), visible))
    }

    @Test
    fun nodesAreGroupedByBoardOnceAndBlankOwnerBelongsToFirstBoard() {
        val second = Artboard(id = "ab-2", name = "Two", x = 460f, y = 0f, width = 400f, height = 800f)
        val nodes = listOf(
            node("a", 0f, 0f).copy(artboardId = "ab-1"),
            node("b", 0f, 0f).copy(artboardId = "ab-2"),
            node("c", 0f, 0f).copy(artboardId = "")
        )
        val grouped = CanvasCull.nodesByBoard(nodes, listOf(board, second))
        assertEquals(listOf("a", "c"), grouped.getValue("ab-1").map { it.id })
        assertEquals(listOf("b"), grouped.getValue("ab-2").map { it.id })

        // Low detail never draws blank-owner nodes on a neighbour page.
        val low = CanvasCull.lowDetailNodesByBoard(nodes, listOf(board, second))
        assertEquals(listOf("a"), low.getValue("ab-1").map { it.id })
        assertEquals(listOf("b"), low.getValue("ab-2").map { it.id })
    }

    @Test
    fun blockStateCandidatesKeepOnlyNodesThatCanShowABadge() {
        val plain = node("t1", 0f, 0f, w = 100f, h = 40f, type = NodeType.TEXT).copy(text = "Hi")
        val overflowing = node("t2", 0f, 0f, w = 40f, h = 20f, type = NodeType.TEXT)
            .copy(text = "A long line of text that cannot fit", fontSize = 16f)
        val linked = node("r1", 0f, 0f).copy(linkTargetArtboardId = "ab-2", artboardId = "ab-1")
        val otherPage = linked.copy(id = "r2", artboardId = "ab-2")
        val kept = CanvasCull.blockStateNodes(listOf(plain, overflowing, linked, otherPage), "ab-1")
        assertEquals(listOf("t2", "r1"), kept.map { it.id })
    }
}
