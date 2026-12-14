package com.example.inkstudio

import androidx.compose.ui.geometry.Offset
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.ToolId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks the Kotlin ports of src/ink/services/vectorMath.ts. */
class VectorMathTest {

    private fun corner(id: String, x: Float, y: Float) =
        PathAnchor(id = id, x = x, y = y, inX = x, inY = y, outX = x, outY = y, mode = AnchorMode.CORNER)

    private fun node(
        id: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        rotation: Float = 0f,
        scaleX: Float = 1f,
        scaleY: Float = 1f,
        anchors: List<PathAnchor>? = null,
        closed: Boolean = true
    ) = SceneNode(
        id = id,
        name = id,
        type = if (anchors == null) NodeType.RECT else NodeType.PATH,
        x = x,
        y = y,
        width = w,
        height = h,
        rotation = rotation,
        scaleX = scaleX,
        scaleY = scaleY,
        anchors = anchors,
        closed = closed
    )

    @Test
    fun insertAnchorAtSegmentSplitsAStraightSegmentAtTheMidpoint() {
        val a = corner("a", 0f, 0f)
        val b = corner("b", 100f, 0f)
        val out = VectorMath.insertAnchorAtSegment(listOf(a, b), 0, closed = false)
        assertEquals(3, out.size)
        assertEquals(50f, out[1].x, 0.001f)
        assertEquals(0f, out[1].y, 0.001f)
        assertEquals(AnchorMode.SMOOTH, out[1].mode)
    }

    @Test
    fun insertAnchorAtSegmentIgnoresTheOpenEndSegment() {
        val anchors = listOf(corner("a", 0f, 0f), corner("b", 100f, 0f))
        assertSame(anchors, VectorMath.insertAnchorAtSegment(anchors, 1, closed = false))
    }

    @Test
    fun toggleAnchorCornerSmoothGoesBothWays() {
        val anchors = listOf(
            corner("a", 0f, 0f),
            corner("b", 100f, 0f),
            corner("c", 100f, 100f)
        )
        val smooth = VectorMath.toggleAnchorCornerSmooth(anchors, 1, closed = true)
        assertEquals(AnchorMode.SYMMETRIC, smooth[1].mode)
        assertTrue(smooth[1].outX > smooth[1].x)
        assertTrue(smooth[1].inX < smooth[1].x)

        val cornerAgain = VectorMath.toggleAnchorCornerSmooth(smooth, 1, closed = true)
        assertEquals(AnchorMode.CORNER, cornerAgain[1].mode)
        assertEquals(cornerAgain[1].x, cornerAgain[1].inX, 0.001f)
        assertEquals(cornerAgain[1].y, cornerAgain[1].outY, 0.001f)
    }

    @Test
    fun normalizeNodeFromAnchorsTightensTheBox() {
        val n = node(
            "n", 100f, 100f, 100f, 50f,
            anchors = listOf(corner("a", 10f, 10f), corner("b", 90f, 40f)),
            closed = false
        )
        val out = VectorMath.normalizeNodeFromAnchors(n)
        assertEquals(110f, out.x, 0.001f)
        assertEquals(110f, out.y, 0.001f)
        assertEquals(80f, out.width, 0.001f)
        assertEquals(30f, out.height, 0.001f)
        assertEquals(0f, out.anchors!![0].x, 0.001f)
        assertEquals(0f, out.anchors!![0].y, 0.001f)
    }

    @Test
    fun localToWorldAppliesScaleAndRotationAroundTheCentre() {
        val n = node("n", 100f, 50f, 200f, 100f, rotation = 90f, scaleX = 2f)
        val centre = VectorMath.localToWorld(n, Offset(100f, 50f))
        assertEquals(200f, centre.x, 0.01f)
        assertEquals(100f, centre.y, 0.01f)

        val leftMid = VectorMath.localToWorld(n, Offset(0f, 50f))
        assertEquals(200f, leftMid.x, 0.01f)
        assertEquals(-100f, leftMid.y, 0.01f)
    }

    @Test
    fun computeSnapRoundsToTheGrid() {
        val board = Artboard("ab", "A", 0f, 0f, 400f, 800f)
        val snap = VectorMath.computeSnap(
            targetX = 13f,
            targetY = 17f,
            targetW = 100f,
            targetH = 100f,
            otherNodes = emptyList(),
            artboard = board,
            tool = ToolId.SELECT,
            snapToGrid = true,
            snapToPixel = false,
            smartGuides = false
        )
        assertEquals(16f, snap.x, 0.001f)
        assertEquals(16f, snap.y, 0.001f)
    }

    @Test
    fun computeSnapRoundsToThePixel() {
        val board = Artboard("ab", "A", 0f, 0f, 400f, 800f)
        val snap = VectorMath.computeSnap(
            targetX = 13.4f,
            targetY = 17.6f,
            targetW = 100f,
            targetH = 100f,
            otherNodes = emptyList(),
            artboard = board,
            tool = ToolId.SELECT,
            snapToGrid = false,
            snapToPixel = true,
            smartGuides = false
        )
        assertEquals(13f, snap.x, 0.001f)
        assertEquals(18f, snap.y, 0.001f)
    }

    @Test
    fun computeSnapUsesTheArtboardCentreGuide() {
        val board = Artboard("ab", "A", 0f, 0f, 400f, 800f)
        val snap = VectorMath.computeSnap(
            targetX = 147f,
            targetY = 300f,
            targetW = 100f,
            targetH = 100f,
            otherNodes = emptyList(),
            artboard = board,
            tool = ToolId.SELECT,
            snapToGrid = false,
            snapToPixel = false,
            smartGuides = true
        )
        assertEquals(150f, snap.x, 0.01f)
        assertTrue(snap.guides.any { it.isVertical && it.position == 200f })
    }
}
