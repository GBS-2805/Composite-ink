package com.example.inkstudio

import com.example.inkstudio.engine.StrokeOutline
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

/** Phase D item 5: stroke outline math (lines, caps, joins, closed rect, dashes, messages). */
class StrokeOutlineTest {

    private fun node(
        type: NodeType,
        w: Float,
        h: Float,
        strokeWidth: Float = 10f,
        strokeHex: String = "#FF0000",
        join: String = "miter",
        cap: String = "butt",
        dashOn: Float = 0f,
        dashOff: Float = 0f,
        cornerRadius: Float = 0f,
        anchors: List<PathAnchor>? = null,
        closed: Boolean = true
    ) = SceneNode(
        id = "n", name = "n", type = type, x = 0f, y = 0f, width = w, height = h,
        fill = FillValue("#00FF00"), strokeHex = strokeHex, strokeWidth = strokeWidth,
        strokeJoin = join, strokeCap = cap, dashOn = dashOn, dashOff = dashOff,
        cornerRadius = cornerRadius, anchors = anchors, closed = closed
    )

    private fun bbox(pts: List<PathAnchor>): FloatArray = floatArrayOf(
        pts.minOf { it.x }, pts.minOf { it.y }, pts.maxOf { it.x }, pts.maxOf { it.y }
    )

    private fun signedArea(pts: List<PathAnchor>): Float {
        var a = 0f
        for (i in pts.indices) {
            val p = pts[i]
            val q = pts[(i + 1) % pts.size]
            a += p.x * q.y - q.x * p.y
        }
        return a / 2f
    }

    @Test
    fun lineOutlineWithButtCapIsARectangleOfTheStrokeWidth() {
        val res = StrokeOutline.outline(node(NodeType.LINE, 100f, 2f, strokeWidth = 10f, cap = "butt"))
        assertTrue(res.ok)
        assertEquals(1, res.contours.size)
        val c = res.contours[0]
        assertEquals(4, c.size)
        val b = bbox(c)
        assertEquals(0f, b[0], 0.001f); assertEquals(-4f, b[1], 0.001f)
        assertEquals(100f, b[2], 0.001f); assertEquals(6f, b[3], 0.001f)
        assertEquals(1000f, abs(signedArea(c)), 0.01f)
    }

    @Test
    fun hairlineAndEmptyStrokesGiveAClearMessage() {
        val noStroke = StrokeOutline.outline(node(NodeType.RECT, 100f, 60f, strokeWidth = 0f))
        assertFalse(noStroke.ok)
        assertTrue(noStroke.message!!.contains("No stroke"))
        val hairline = StrokeOutline.outline(node(NodeType.RECT, 100f, 60f, strokeWidth = 0.3f))
        assertFalse(hairline.ok)
        assertTrue(hairline.message!!.lowercase().contains("hairline"))
        val transparent = StrokeOutline.outline(node(NodeType.RECT, 100f, 60f, strokeHex = "transparent", strokeWidth = 6f))
        assertFalse(transparent.ok)
        assertTrue(transparent.message!!.contains("No stroke"))
        val text = StrokeOutline.outline(node(NodeType.TEXT, 100f, 20f, strokeWidth = 4f))
        assertFalse(text.ok)
        assertTrue(text.message!!.contains("Only shapes"))
    }

    @Test
    fun roundAndSquareCapsExtendPastTheLineEnds() {
        val round = StrokeOutline.outline(node(NodeType.LINE, 100f, 2f, strokeWidth = 10f, cap = "round"))
        val rc = round.contours[0]
        val rb = bbox(rc)
        assertEquals(-5f, rb[0], 0.05f); assertEquals(105f, rb[2], 0.05f)
        assertTrue(rc.size > 4) // arcs are sampled
        // Round cap: the tip lies on the centre line 5 px past each end.
        assertTrue(rc.any { abs(it.x - 105f) < 0.01f && abs(it.y - 1f) < 0.01f })
        val square = StrokeOutline.outline(node(NodeType.LINE, 100f, 2f, strokeWidth = 10f, cap = "square"))
        val sc = square.contours[0]
        val sb = bbox(sc)
        assertEquals(-5f, sb[0], 0.001f); assertEquals(105f, sb[2], 0.001f)
        assertEquals(8, sc.size)
        // Square cap outline area = (100 + 10) * 10.
        assertEquals(1100f, abs(signedArea(sc)), 0.01f)
    }

    @Test
    fun closedRectGivesOuterAndInnerRing() {
        val res = StrokeOutline.outline(node(NodeType.RECT, 100f, 60f, strokeWidth = 10f, join = "miter"))
        assertTrue(res.ok)
        assertEquals(2, res.contours.size)
        assertTrue(res.evenOdd)
        val outer = res.contours.maxByOrNull { abs(signedArea(it)) }!!
        val inner = res.contours.minByOrNull { abs(signedArea(it)) }!!
        val ob = bbox(outer)
        assertEquals(-5f, ob[0], 0.001f); assertEquals(-5f, ob[1], 0.001f)
        assertEquals(105f, ob[2], 0.001f); assertEquals(65f, ob[3], 0.001f)
        assertEquals(110f * 70f, abs(signedArea(outer)), 0.01f)
        val ib = bbox(inner)
        assertEquals(5f, ib[0], 0.001f); assertEquals(5f, ib[1], 0.001f)
        assertEquals(95f, ib[2], 0.001f); assertEquals(55f, ib[3], 0.001f)
        assertEquals(90f * 50f, abs(signedArea(inner)), 0.01f)
        // Opposite winding makes the ring a hole under non-zero too.
        assertTrue(signedArea(outer) * signedArea(inner) < 0f)
    }

    @Test
    fun dashedLineOutlinesEachDashAsItsOwnShape() {
        val res = StrokeOutline.outline(node(NodeType.LINE, 100f, 2f, strokeWidth = 6f, cap = "butt", dashOn = 20f, dashOff = 10f))
        assertTrue(res.ok)
        assertEquals(4, res.contours.size) // 0-20, 30-50, 60-80, 90-100
        val xs = res.contours.map { bbox(it)[0] }.sorted()
        val starts = listOf(0f, 30f, 60f, 90f)
        for (i in starts.indices) assertEquals(starts[i], xs[i], 0.01f)
        val ends = res.contours.map { bbox(it)[2] }.sorted()
        val stop = listOf(20f, 50f, 80f, 100f)
        for (i in stop.indices) assertEquals(stop[i], ends[i], 0.01f)
        // First dash is 20 long and 6 wide.
        assertEquals(120f, abs(signedArea(res.contours[0])), 0.01f)
    }

    @Test
    fun dashedClosedRectOutlinesEveryDash() {
        val res = StrokeOutline.outline(node(NodeType.RECT, 100f, 60f, strokeWidth = 4f, cap = "round", dashOn = 20f, dashOff = 10f))
        assertTrue(res.ok)
        assertTrue(res.contours.size >= 8)
        // Perimeter 320 with a 30 period gives 10 or 11 dashes, all separate contours.
        assertTrue(res.contours.all { it.size >= 4 })
    }

    @Test
    fun roundJoinAddsAnArcAtTheCornerWhileBevelAndMiterCutIt() {
        val l = listOf(
            PathAnchor("a", 0f, 0f, 0f, 0f, 0f, 0f, AnchorMode.CORNER),
            PathAnchor("b", 50f, 0f, 50f, 0f, 50f, 0f, AnchorMode.CORNER),
            PathAnchor("c", 50f, 50f, 50f, 50f, 50f, 50f, AnchorMode.CORNER)
        )
        val base = node(NodeType.PATH, 50f, 50f, strokeWidth = 10f, cap = "butt", anchors = l, closed = false)
        val round = StrokeOutline.outline(base.copy(strokeJoin = "round")).contours[0]
        val bevel = StrokeOutline.outline(base.copy(strokeJoin = "bevel")).contours[0]
        val miter = StrokeOutline.outline(base.copy(strokeJoin = "miter")).contours[0]
        assertTrue(round.size > bevel.size)
        assertTrue(round.size > miter.size)
        // Outer corner point on the arc (radius 5 around the bend at (50,0)).
        val arcX = 50f + 5f * 0.70710678f
        val arcY = -5f * 0.70710678f
        assertTrue("round join must reach the arc", round.any { hypot(it.x - arcX, it.y - arcY) < 0.7f })
        assertFalse("bevel join must cut the arc", bevel.any { hypot(it.x - arcX, it.y - arcY) < 0.7f })
        // Miter join reaches the sharp outer point (55,-5); bevel does not.
        assertTrue(miter.any { hypot(it.x - 55f, it.y + 5f) < 0.01f })
        assertFalse(bevel.any { hypot(it.x - 55f, it.y + 5f) < 0.01f })
        // All three cover the same end points.
        assertEquals(-5f, bbox(round)[1], 0.05f)
        assertEquals(-5f, bbox(bevel)[1], 0.001f)
        assertEquals(-5f, bbox(miter)[1], 0.001f)
        assertEquals(55f, bbox(miter)[2], 0.001f)
    }

    @Test
    fun roundedRectAndCurvedPathsOutlineTheirCurves() {
        val rounded = StrokeOutline.outline(node(NodeType.RECT, 100f, 60f, strokeWidth = 6f, cornerRadius = 20f))
        assertTrue(rounded.ok)
        assertEquals(2, rounded.contours.size)
        val outer = rounded.contours.maxByOrNull { abs(signedArea(it)) }!!
        assertTrue("rounded rect outline is a polyline, not 4 points", outer.size > 8)
        val ob = bbox(outer)
        assertEquals(-3f, ob[0], 0.05f); assertEquals(103f, ob[2], 0.05f)
        // The corner is rounded: no outer point sits at the sharp corner (-3,-3).
        assertFalse(outer.any { hypot(it.x + 3f, it.y + 3f) < 3f })
        // Ellipse and star outline to a ring too.
        val ellipse = StrokeOutline.outline(node(NodeType.ELLIPSE, 100f, 60f, strokeWidth = 8f))
        assertTrue(ellipse.ok); assertEquals(2, ellipse.contours.size)
        val star = StrokeOutline.outline(node(NodeType.STAR, 100f, 100f, strokeWidth = 4f, join = "round"))
        assertTrue(star.ok); assertEquals(2, star.contours.size)
        // An open imported path with a curve still outlines.
        val curve = listOf(
            PathAnchor("a", 0f, 0f, 0f, 0f, 20f, 0f, AnchorMode.CORNER),
            PathAnchor("b", 60f, 0f, 40f, 0f, 60f, 0f, AnchorMode.CORNER)
        )
        val res = StrokeOutline.outline(node(NodeType.PATH, 60f, 10f, strokeWidth = 4f, cap = "round", anchors = curve, closed = false))
        assertTrue(res.ok)
        assertEquals(1, res.contours.size)
        assertTrue(res.contours[0].size > 6)
    }
}
