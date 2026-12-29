package com.example.inkstudio

import androidx.compose.ui.geometry.Offset
import com.example.inkstudio.engine.ContourGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

/** Direct coverage of the shared closed/open offset and closed-loop simplify helper. */
class ContourGeometryTest {

    private fun square(): List<Offset> = listOf(
        Offset(0f, 0f), Offset(10f, 0f), Offset(10f, 10f), Offset(0f, 10f)
    )

    private fun bbox(pts: List<Offset>): FloatArray = floatArrayOf(
        pts.minOf { it.x }, pts.minOf { it.y }, pts.maxOf { it.x }, pts.maxOf { it.y }
    )

    private fun signedArea(pts: List<Offset>): Float {
        var a = 0f
        for (i in pts.indices) {
            val p = pts[i]
            val q = pts[(i + 1) % pts.size]
            a += p.x * q.y - q.x * p.y
        }
        return a / 2f
    }

    private fun hasPoint(pts: List<Offset>, x: Float, y: Float, tolerance: Float = 0.01f): Boolean =
        pts.any { hypot(it.x - x, it.y - y) <= tolerance }

    @Test
    fun offsetClosedMiterGrowsAndShrinksAClockwiseSquare() {
        val grown = ContourGeometry.offsetClosed(square(), 2f, "miter")
        assertEquals(4, grown.size)
        val gb = bbox(grown)
        assertEquals(-2f, gb[0], 0.001f); assertEquals(-2f, gb[1], 0.001f)
        assertEquals(12f, gb[2], 0.001f); assertEquals(12f, gb[3], 0.001f)
        assertEquals(196f, signedArea(grown), 0.01f)
        assertTrue(hasPoint(grown, -2f, -2f))
        assertTrue(hasPoint(grown, 12f, 12f))

        val shrunk = ContourGeometry.offsetClosed(square(), -2f, "miter")
        assertEquals(4, shrunk.size)
        val sb = bbox(shrunk)
        assertEquals(2f, sb[0], 0.001f); assertEquals(2f, sb[1], 0.001f)
        assertEquals(8f, sb[2], 0.001f); assertEquals(8f, sb[3], 0.001f)
        assertEquals(36f, signedArea(shrunk), 0.01f)
    }

    @Test
    fun offsetClosedNegativeBevelAndRoundKeepConvexCornersSharp() {
        val miter = ContourGeometry.offsetClosed(square(), -2f, "miter")
        val bevel = ContourGeometry.offsetClosed(square(), -2f, "bevel")
        val round = ContourGeometry.offsetClosed(square(), -2f, "round")
        val corners = setOf(2f to 2f, 8f to 2f, 8f to 8f, 2f to 8f)
        for (offset in listOf(bevel, round)) {
            assertEquals(4, offset.size)
            assertEquals(corners, offset.map { it.x to it.y }.toSet())
            val b = bbox(offset)
            assertEquals(2f, b[0], 0.001f); assertEquals(2f, b[1], 0.001f)
            assertEquals(8f, b[2], 0.001f); assertEquals(8f, b[3], 0.001f)
            assertEquals(36f, signedArea(offset), 0.01f)
        }
        assertEquals(miter.map { it.x to it.y }.toSet(), bevel.map { it.x to it.y }.toSet())
        assertEquals(miter.map { it.x to it.y }.toSet(), round.map { it.x to it.y }.toSet())
    }

    @Test
    fun offsetClosedNegativeBevelAndRoundShapeTheNotchCorner() {
        // Clockwise L shape: (5, 5) is a reflex notch corner.
        val l = listOf(
            Offset(0f, 0f), Offset(10f, 0f), Offset(10f, 10f),
            Offset(5f, 10f), Offset(5f, 5f), Offset(0f, 5f)
        )
        val bevel = ContourGeometry.offsetClosed(l, -2f, "bevel")
        assertEquals(7, bevel.size)
        assertEquals(13f, signedArea(bevel), 0.01f)
        assertTrue(hasPoint(bevel, 7f, 5f))
        assertTrue(hasPoint(bevel, 5f, 3f))
        assertFalse("bevel cuts the notch corner", hasPoint(bevel, 7f, 3f))
        // Inner corners stay at the line intersections.
        assertTrue(hasPoint(bevel, 2f, 2f))
        assertTrue(hasPoint(bevel, 8f, 2f))
        assertTrue(hasPoint(bevel, 8f, 8f))
        assertTrue(hasPoint(bevel, 7f, 8f))
        assertTrue(hasPoint(bevel, 2f, 3f))

        val round = ContourGeometry.offsetClosed(l, -2f, "round")
        assertTrue(round.size > bevel.size)
        // The quarter arc from (7, 5) to (5, 3) around the notch corner has
        // several interior samples, all on the radius-2 circle and evenly spread.
        val notchArc = round.filter { it.x > 5.01f && it.x < 6.99f && it.y > 3.01f && it.y < 4.99f }
        assertTrue("notch arc has several samples", notchArc.size >= 3)
        for (p in notchArc) {
            assertEquals("arc sample sits on the radius-2 circle", 2f, hypot(p.x - 5f, p.y - 5f), 0.05f)
        }
        val arcAngles = notchArc.map { atan2(it.y - 5f, it.x - 5f) }.sorted()
        val arcEdges = listOf(-(PI / 2).toFloat()) + arcAngles + listOf(0f)
        for (i in 0 until arcEdges.size - 1) {
            assertTrue("arc samples are spaced at most 30 degrees", arcEdges[i + 1] - arcEdges[i] <= 0.53f)
        }
        assertFalse("round cuts the notch corner", hasPoint(round, 7f, 3f))
        val rb = bbox(round)
        assertEquals(2f, rb[0], 0.001f); assertEquals(2f, rb[1], 0.001f)
        assertEquals(8f, rb[2], 0.001f); assertEquals(8f, rb[3], 0.001f)
    }

    @Test
    fun negativeInnerCornerStaysSharpForEveryJoinPastTheMiterLimit() {
        // Sharp clockwise triangle: the inward corner at the tip would need a
        // miter ratio over 4, but an inward corner must meet at the line intersection.
        val spike = listOf(Offset(0f, 0f), Offset(10f, 0f), Offset(5f, 20f))
        val sinHalfAngle = 5f / hypot(5f, 20f)
        assertTrue("the tip miter ratio is over the limit", 1f / sinHalfAngle > 4f)
        val tipY = 20f - 2f / sinHalfAngle
        val miter = ContourGeometry.offsetClosed(spike, -2f, "miter")
        val bevel = ContourGeometry.offsetClosed(spike, -2f, "bevel")
        val round = ContourGeometry.offsetClosed(spike, -2f, "round")
        for ((join, offset) in listOf("miter" to miter, "bevel" to bevel, "round" to round)) {
            assertEquals("$join keeps one sharp point per inner corner", 3, offset.size)
            assertTrue("$join keeps the sharp tip at the line intersection", hasPoint(offset, 5f, tipY))
            assertTrue("$join keeps the left inner corner", hasPoint(offset, 2.56155f, 2f))
            assertTrue("$join keeps the right inner corner", hasPoint(offset, 7.43845f, 2f))
        }
    }

    @Test
    fun offsetClosedBevelCutsEveryOutsideCorner() {
        val bevel = ContourGeometry.offsetClosed(square(), 2f, "bevel")
        assertEquals(8, bevel.size)
        val b = bbox(bevel)
        assertEquals(-2f, b[0], 0.001f); assertEquals(-2f, b[1], 0.001f)
        assertEquals(12f, b[2], 0.001f); assertEquals(12f, b[3], 0.001f)
        // Four 14x14 sides minus four right triangles with legs of 2.
        assertEquals(188f, signedArea(bevel), 0.01f)
        // Each corner is two points on the offset edges, not the miter tip.
        assertTrue(hasPoint(bevel, 0f, -2f))
        assertTrue(hasPoint(bevel, 10f, -2f))
        assertTrue(hasPoint(bevel, 12f, 0f))
        assertTrue(hasPoint(bevel, 12f, 10f))
        assertTrue(hasPoint(bevel, 10f, 12f))
        assertTrue(hasPoint(bevel, 0f, 12f))
        assertTrue(hasPoint(bevel, -2f, 10f))
        assertTrue(hasPoint(bevel, -2f, 0f))
        assertFalse(hasPoint(bevel, -2f, -2f))
        assertFalse(hasPoint(bevel, 12f, -2f))
        assertFalse(hasPoint(bevel, 12f, 12f))
        assertFalse(hasPoint(bevel, -2f, 12f))
    }

    @Test
    fun offsetClosedRoundJoinSamplesAnArcAtEachCorner() {
        val bevel = ContourGeometry.offsetClosed(square(), 2f, "bevel")
        val round = ContourGeometry.offsetClosed(square(), 2f, "round")
        val miter = ContourGeometry.offsetClosed(square(), 2f, "miter")
        assertTrue(round.size > bevel.size)
        assertTrue(round.size > miter.size)
        val b = bbox(round)
        assertEquals(-2f, b[0], 0.001f); assertEquals(-2f, b[1], 0.001f)
        assertEquals(12f, b[2], 0.001f); assertEquals(12f, b[3], 0.001f)
        val area = signedArea(round)
        assertTrue("round area must exceed the bevel cut", area > abs(signedArea(bevel)))
        assertTrue("round area must stay inside the miter square", area < abs(signedArea(miter)))
        assertFalse(hasPoint(round, -2f, -2f))
        // Every corner has a sampled arc point on its radius-2 circle, off the axes.
        val corners = listOf(
            Triple(0f, 0f, -1f to -1f),
            Triple(10f, 0f, 1f to -1f),
            Triple(10f, 10f, 1f to 1f),
            Triple(0f, 10f, -1f to 1f)
        )
        for ((cx, cy, sign) in corners) {
            assertTrue("corner $cx,$cy has an arc sample", round.any {
                abs(hypot(it.x - cx, it.y - cy) - 2f) < 0.05f &&
                    (it.x - cx) * sign.first > 0.5f &&
                    (it.y - cy) * sign.second > 0.5f
            })
        }
    }

    @Test
    fun miterJoinFallsBackToBevelPastTheMiterLimit() {
        // Closed triangle with a 152-degree turn at the tip: ratio is over 4.
        val spike = listOf(Offset(0f, 0f), Offset(10f, 0f), Offset(5f, 20f))
        val closedMiter = ContourGeometry.offsetClosed(spike, 2f, "miter")
        assertEquals(4, closedMiter.size) // two miter corners plus two bevel points at the tip
        assertTrue(hasPoint(closedMiter, 6.9403f, 20.4851f))
        assertTrue(hasPoint(closedMiter, 3.0597f, 20.4851f))
        assertTrue("the long miter tip is cut off", closedMiter.none { it.y > 21f })

        // Open sharp bend: the fallback is the same as an explicit bevel join.
        val bend = listOf(Offset(0f, 0f), Offset(10f, 0f), Offset(0f, 2f))
        val miter = ContourGeometry.offsetOpen(bend, 2f, "miter")
        val bevel = ContourGeometry.offsetOpen(bend, 2f, "bevel")
        assertEquals(bevel, miter)
    }

    @Test
    fun offsetClosedReturnsEmptyForDegenerateLoopsAndDropsARepeatedClosingPoint() {
        assertTrue(ContourGeometry.offsetClosed(emptyList(), 2f).isEmpty())
        assertTrue(ContourGeometry.offsetClosed(listOf(Offset(0f, 0f)), 2f).isEmpty())
        assertTrue(ContourGeometry.offsetClosed(listOf(Offset(0f, 0f), Offset(10f, 0f)), 2f).isEmpty())

        val closedWithRepeat = square() + Offset(0f, 0f)
        val offset = ContourGeometry.offsetClosed(closedWithRepeat, 2f, "miter")
        assertEquals(4, offset.size)
        assertEquals(196f, signedArea(offset), 0.01f)
    }

    @Test
    fun offsetOpenJoinsTheBendAndLeavesBothEndsUnjoined() {
        val path = listOf(Offset(0f, 0f), Offset(10f, 0f), Offset(10f, 10f))

        val miter = ContourGeometry.offsetOpen(path, 2f, "miter")
        assertEquals(3, miter.size)
        assertTrue(hasPoint(miter, 0f, -2f))
        assertTrue(hasPoint(miter, 12f, -2f))
        assertTrue(hasPoint(miter, 12f, 10f))

        val bevel = ContourGeometry.offsetOpen(path, 2f, "bevel")
        assertEquals(4, bevel.size)
        assertTrue(hasPoint(bevel, 10f, -2f))
        assertTrue(hasPoint(bevel, 12f, 0f))
        assertFalse(hasPoint(bevel, 12f, -2f))
        assertEquals(12f, bbox(bevel)[2], 0.001f)

        val round = ContourGeometry.offsetOpen(path, 2f, "round")
        assertTrue(round.size > bevel.size)
        assertTrue(round.any {
            abs(hypot(it.x - 10f, it.y) - 2f) < 0.05f && it.x > 10.5f && it.y < -0.5f
        })
        val rb = bbox(round)
        assertEquals(0f, rb[0], 0.001f); assertEquals(-2f, rb[1], 0.001f)
        assertEquals(12f, rb[2], 0.001f); assertEquals(10f, rb[3], 0.001f)
    }

    @Test
    fun offsetOpenHandlesStraightCollinearPointsNegativeDistanceAndDegenerateInput() {
        val straight = listOf(Offset(0f, 0f), Offset(5f, 0f), Offset(10f, 0f))
        val left = ContourGeometry.offsetOpen(straight, 2f, "round")
        assertEquals(3, left.size)
        assertTrue(left.all { abs(it.y + 2f) < 0.001f })
        assertTrue(hasPoint(left, 0f, -2f))
        assertTrue(hasPoint(left, 5f, -2f))
        assertTrue(hasPoint(left, 10f, -2f))

        val right = ContourGeometry.offsetOpen(straight, -2f, "bevel")
        assertEquals(3, right.size)
        assertTrue(right.all { abs(it.y - 2f) < 0.001f })

        assertTrue(ContourGeometry.offsetOpen(emptyList(), 2f).isEmpty())
        assertTrue(ContourGeometry.offsetOpen(listOf(Offset(0f, 0f)), 2f).isEmpty())
    }

    @Test
    fun simplifyClosedLoopKeepsCornersAndDropsDenseCollinearPoints() {
        val dense = ArrayList<Offset>()
        for (x in 0 until 10) dense.add(Offset(x.toFloat(), 0f))
        for (y in 0 until 10) dense.add(Offset(10f, y.toFloat()))
        for (x in 10 downTo 1) dense.add(Offset(x.toFloat(), 10f))
        for (y in 10 downTo 1) dense.add(Offset(0f, y.toFloat()))
        assertEquals(40, dense.size)

        val simple = ContourGeometry.simplifyClosedLoop(dense, 1f)
        assertEquals(4, simple.size)
        assertEquals(
            setOf(0f to 0f, 10f to 0f, 10f to 10f, 0f to 10f),
            simple.map { it.x to it.y }.toSet()
        )
        assertEquals(100f, signedArea(simple), 0.01f)
        assertEquals("input is not changed", 40, dense.size)
    }

    @Test
    fun simplifyClosedLoopKeepsRealBumpsAndLeavesSmallOrZeroEpsilonAlone() {
        val l = listOf(
            Offset(0f, 0f), Offset(2.5f, 0f), Offset(5f, 0f),
            Offset(5f, 2.5f), Offset(5f, 5f), Offset(7.5f, 5f),
            Offset(10f, 5f), Offset(10f, 7.5f), Offset(10f, 10f),
            Offset(5f, 10f), Offset(0f, 10f), Offset(0f, 5f)
        )
        val simple = ContourGeometry.simplifyClosedLoop(l, 1f)
        assertEquals(6, simple.size)
        assertEquals(
            setOf(0f to 0f, 5f to 0f, 5f to 5f, 10f to 5f, 10f to 10f, 0f to 10f),
            simple.map { it.x to it.y }.toSet()
        )

        val withSmallBump = listOf(
            Offset(0f, 0f), Offset(5f, 0.2f), Offset(10f, 0f),
            Offset(10f, 10f), Offset(0f, 10f)
        )
        assertEquals(4, ContourGeometry.simplifyClosedLoop(withSmallBump, 0.5f).size)

        val withBigBump = listOf(
            Offset(0f, 0f), Offset(5f, 1f), Offset(10f, 0f),
            Offset(10f, 10f), Offset(0f, 10f)
        )
        assertEquals(5, ContourGeometry.simplifyClosedLoop(withBigBump, 0.5f).size)

        val triangle = listOf(Offset(0f, 0f), Offset(10f, 0f), Offset(0f, 10f))
        assertEquals(triangle, ContourGeometry.simplifyClosedLoop(triangle, 1f))
        assertEquals(l, ContourGeometry.simplifyClosedLoop(l, 0f))
        assertTrue(ContourGeometry.simplifyClosedLoop(emptyList(), 1f).isEmpty())
    }
}
