package com.example.inkstudio

import com.example.inkstudio.engine.CornerMath
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Phase D item 4: corner radius math (perimeter, clamp, link, handles, mode, dots). */
class CornerMathTest {

    private val r = CornerMath.Radii(10f, 20f, 30f, 40f)
    private val k = CornerMath.KAPPA_ROUND

    private fun node(
        type: NodeType = NodeType.RECT,
        w: Float = 100f,
        h: Float = 60f,
        cornerRadius: Float = 0f,
        cornerRadii: List<Float>? = null,
        cornerLink: Boolean = true,
        cornerMode: String = "round",
        anchors: List<PathAnchor>? = null,
        closed: Boolean = true
    ) = SceneNode(
        id = "n", name = "n", type = type, x = 0f, y = 0f, width = w, height = h,
        cornerRadius = cornerRadius, cornerRadii = cornerRadii, cornerLink = cornerLink,
        cornerMode = cornerMode, anchors = anchors, closed = closed
    )

    @Test
    fun rectGetsRealBezierHandlesAtAllFourCorners() {
        val a = CornerMath.roundRectAnchors(200f, 100f, r, CornerMath.MODE_ROUND)
        assertEquals(8, a.size)
        // TL
        assertEquals(0f, a[0].x, 0.001f); assertEquals(10f, a[0].y, 0.001f)
        assertEquals(0f, a[0].outX, 0.001f); assertEquals(10f - k * 10f, a[0].outY, 0.001f)
        assertEquals(10f, a[1].x, 0.001f); assertEquals(0f, a[1].y, 0.001f)
        assertEquals(10f - k * 10f, a[1].inX, 0.001f); assertEquals(0f, a[1].inY, 0.001f)
        // TR
        assertEquals(180f, a[2].x, 0.001f); assertEquals(0f, a[2].y, 0.001f)
        assertEquals(180f + k * 20f, a[2].outX, 0.001f); assertEquals(0f, a[2].outY, 0.001f)
        assertEquals(200f, a[3].x, 0.001f); assertEquals(20f, a[3].y, 0.001f)
        assertEquals(200f, a[3].inX, 0.001f); assertEquals(20f - k * 20f, a[3].inY, 0.001f)
        // BR
        assertEquals(200f, a[4].x, 0.001f); assertEquals(70f, a[4].y, 0.001f)
        assertEquals(200f, a[4].outX, 0.001f); assertEquals(70f + k * 30f, a[4].outY, 0.001f)
        assertEquals(170f, a[5].x, 0.001f); assertEquals(100f, a[5].y, 0.001f)
        assertEquals(170f + k * 30f, a[5].inX, 0.001f); assertEquals(100f, a[5].inY, 0.001f)
        // BL
        assertEquals(40f, a[6].x, 0.001f); assertEquals(100f, a[6].y, 0.001f)
        assertEquals(40f - k * 40f, a[6].outX, 0.001f); assertEquals(100f, a[6].outY, 0.001f)
        assertEquals(0f, a[7].x, 0.001f); assertEquals(60f, a[7].y, 0.001f)
        assertEquals(0f, a[7].inX, 0.001f); assertEquals(60f + k * 40f, a[7].inY, 0.001f)
        // The edges between corners stay straight (handles sit on the anchor).
        assertTrue(VectorMath.isStraightSegment(a[1], a[2]))
        assertTrue(VectorMath.isStraightSegment(a[3], a[4]))
        assertTrue(VectorMath.isStraightSegment(a[5], a[6]))
        assertTrue(VectorMath.isStraightSegment(a[7], a[0]))
        // Each corner itself is a real cubic.
        assertFalse(VectorMath.isStraightSegment(a[0], a[1]))
        assertFalse(VectorMath.isStraightSegment(a[2], a[3]))
        assertFalse(VectorMath.isStraightSegment(a[4], a[5]))
        assertFalse(VectorMath.isStraightSegment(a[6], a[7]))
    }

    @Test
    fun radiusClampsToHalfTheShorterEdge() {
        val max = CornerMath.maxRadius(100f, 60f)
        assertEquals(30f, max, 0.001f)
        val clamped = CornerMath.clampAll(CornerMath.Radii(999f, 999f, 999f, 999f), 100f, 60f)
        assertEquals(30f, clamped.tl, 0.001f)
        assertEquals(30f, clamped.tr, 0.001f)
        assertEquals(30f, clamped.br, 0.001f)
        assertEquals(30f, clamped.bl, 0.001f)
        // A rect with the max radius never folds: corner start/end meet at the edge midpoints.
        val a = CornerMath.roundRectAnchors(100f, 60f, CornerMath.Radii(999f, 999f, 999f, 999f))
        assertEquals(8, a.size)
        assertEquals(30f, a[0].y, 0.001f) // TL start on left edge at y=30
        assertEquals(70f, a[5].x, 0.001f) // BR end on bottom edge at x=100-30
        // Adjacent corners on one edge never cross.
        val edge = CornerMath.clampAll(CornerMath.Radii(45f, 45f, 0f, 0f), 60f, 100f)
        assertTrue(edge.tl + edge.tr <= 60f + 0.001f)
        assertTrue(edge.tl <= 30f + 0.001f)
    }

    @Test
    fun zeroRadiusGivesAStraightCornerWithNoCurve() {
        val a = CornerMath.roundRectAnchors(100f, 60f, CornerMath.Radii(0f, 0f, 0f, 0f))
        assertEquals(4, a.size)
        assertEquals(0f, a[0].x, 0.001f); assertEquals(0f, a[0].y, 0.001f)
        assertEquals(100f, a[1].x, 0.001f); assertEquals(0f, a[1].y, 0.001f)
        assertEquals(100f, a[2].x, 0.001f); assertEquals(60f, a[2].y, 0.001f)
        assertEquals(0f, a[3].x, 0.001f); assertEquals(60f, a[3].y, 0.001f)
        for (i in 0 until 4) {
            assertTrue(VectorMath.isStraightSegment(a[i], a[(i + 1) % 4]))
        }
        assertNull(CornerMath.cornerCurve(0, 100f, 60f, 0f, CornerMath.MODE_ROUND))
    }

    @Test
    fun linkOnChangesAllFourLinkOffChangesOne() {
        val base = CornerMath.Radii(5f, 5f, 5f, 5f)
        val linked = CornerMath.edit(base, 1, 15f, true, 200f, 100f)
        assertEquals(CornerMath.Radii(15f, 15f, 15f, 15f), linked)
        val single = CornerMath.edit(base, 1, 15f, false, 200f, 100f)
        assertEquals(CornerMath.Radii(5f, 15f, 5f, 5f), single)
        val singleBl = CornerMath.edit(base, 3, 22f, false, 200f, 100f)
        assertEquals(CornerMath.Radii(5f, 5f, 5f, 22f), singleBl)
        // Unlinked edit clamps only what it must.
        val big = CornerMath.edit(CornerMath.Radii(5f, 5f, 5f, 5f), 0, 80f, false, 100f, 60f)
        assertEquals(30f, big.tl, 0.001f)
        assertEquals(5f, big.tr, 0.001f)
    }

    @Test
    fun smoothModePullsHandlesCloserToTheCorner() {
        val round = CornerMath.cornerCurve(0, 100f, 100f, 20f, CornerMath.MODE_ROUND)!!
        val smooth = CornerMath.cornerCurve(0, 100f, 100f, 20f, CornerMath.MODE_SMOOTH)!!
        assertEquals(round.startX, smooth.startX, 0.001f)
        assertEquals(round.endY, smooth.endY, 0.001f)
        val roundDist = kotlin.math.hypot(round.c1x, round.c1y)
        val smoothDist = kotlin.math.hypot(smooth.c1x, smooth.c1y)
        assertTrue(smoothDist < roundDist) // handle nearer the corner point (0,0)
        for (i in 0..3) assertNotNull(CornerMath.cornerCurve(i, 100f, 60f, 10f, CornerMath.MODE_ROUND))
        val modes = node(cornerMode = CornerMath.MODE_SMOOTH, cornerRadius = 12f)
        assertEquals(CornerMath.MODE_SMOOTH, modes.cornerMode)
    }

    @Test
    fun roundedSquarePolygonMatchesTheRectPath() {
        val square = listOf(
            PathAnchor("a", 0f, 0f, 0f, 0f, 0f, 0f, AnchorMode.CORNER),
            PathAnchor("b", 100f, 0f, 100f, 0f, 100f, 0f, AnchorMode.CORNER),
            PathAnchor("c", 100f, 100f, 100f, 100f, 100f, 100f, AnchorMode.CORNER),
            PathAnchor("d", 0f, 100f, 0f, 100f, 0f, 100f, AnchorMode.CORNER)
        )
        val rounded = CornerMath.roundedPathAnchors(square, true, { 10f }, CornerMath.MODE_ROUND)
        val rect = CornerMath.roundRectAnchors(100f, 100f, CornerMath.Radii(10f, 10f, 10f, 10f))
        assertEquals(rect.size, rounded.size)
        for (i in rect.indices) {
            assertEquals(rect[i].x, rounded[i].x, 0.001f)
            assertEquals(rect[i].y, rounded[i].y, 0.001f)
            assertEquals(rect[i].outX, rounded[i].outX, 0.001f)
            assertEquals(rect[i].outY, rounded[i].outY, 0.001f)
            assertEquals(rect[i].inX, rounded[i].inX, 0.001f)
            assertEquals(rect[i].inY, rounded[i].inY, 0.001f)
        }
        // Radius bigger than the edge halves is clamped so corners do not cross.
        val huge = CornerMath.roundedPathAnchors(square, true, { 80f }, CornerMath.MODE_ROUND)
        assertEquals(50f, huge[0].y, 0.001f)
        assertEquals(50f, huge[1].x, 0.001f)
        // Open paths are never rounded.
        val open = CornerMath.roundedPathAnchors(square, false, { 10f }, CornerMath.MODE_ROUND)
        assertEquals(square, open)
    }

    @Test
    fun radiiRoundTripThroughTheNodeFields() {
        val n = node(cornerRadius = 7f)
        assertEquals(CornerMath.Radii(7f, 7f, 7f, 7f), CornerMath.radiiOf(n))
        val per = node(cornerRadii = listOf(1f, 2f, 3f, 4f))
        assertEquals(CornerMath.Radii(1f, 2f, 3f, 4f), CornerMath.radiiOf(per))
        assertTrue(CornerMath.supportsCorners(NodeType.RECT))
        assertTrue(CornerMath.supportsCorners(NodeType.STAR))
        assertTrue(CornerMath.supportsCorners(NodeType.TEXT))
        assertFalse(CornerMath.supportsCorners(NodeType.ELLIPSE))
    }

    @Test
    fun cornerDotsSitInsideTheCornersAndDragGrowsTheRadius() {
        val dots = CornerMath.cornerDots(100f, 60f, zoom = 2f)
        assertEquals(4, dots.size)
        assertEquals(7f, dots[0].x, 0.001f); assertEquals(7f, dots[0].y, 0.001f)
        assertEquals(93f, dots[1].x, 0.001f); assertEquals(7f, dots[1].y, 0.001f)
        assertEquals(93f, dots[2].x, 0.001f); assertEquals(53f, dots[2].y, 0.001f)
        assertEquals(7f, dots[3].x, 0.001f); assertEquals(53f, dots[3].y, 0.001f)
        // Dragging TL towards the centre (+x, +y) grows the radius.
        assertEquals(10f + 10f * 0.70710678f, CornerMath.dragRadius(10f, 0, 5f, 5f), 0.001f)
        assertTrue(CornerMath.dragRadius(10f, 0, -5f, -5f) < 10f)
        // BR drags towards the centre with negative deltas.
        assertEquals(10f + 6f * 0.70710678f, CornerMath.dragRadius(10f, 2, -6f, 0f), 0.001f)
    }
}
