package com.example.inkstudio

import com.example.inkstudio.engine.StrokeOutline
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Phase E item 9: offset path math (grow, shrink, clamp, joins, open band, messages). */
class OffsetPathTest {

    private fun node(
        type: NodeType = NodeType.RECT,
        w: Float = 100f,
        h: Float = 60f,
        cornerRadius: Float = 0f
    ) = SceneNode(
        id = "n", name = "n", type = type, x = 10f, y = 20f, width = w, height = h,
        fill = FillValue("#00FF00"), cornerRadius = cornerRadius
    )

    private fun bbox(pts: List<PathAnchor>): FloatArray = floatArrayOf(
        pts.minOf { it.x }, pts.minOf { it.y }, pts.maxOf { it.x }, pts.maxOf { it.y }
    )

    @Test
    fun growsARectOnAllFourSides() {
        val res = StrokeOutline.offsetPath(node(), 10f, "sharp")
        assertTrue(res.ok)
        assertNull(res.message)
        assertEquals(10f, res.appliedDelta, 0.001f)
        val b = bbox(res.contours[0])
        assertEquals(-10f, b[0], 0.001f); assertEquals(-10f, b[1], 0.001f)
        assertEquals(110f, b[2], 0.001f); assertEquals(70f, b[3], 0.001f)
    }

    @Test
    fun shrinksARectOnAllFourSides() {
        val res = StrokeOutline.offsetPath(node(), -10f, "sharp")
        assertTrue(res.ok)
        assertEquals(-10f, res.appliedDelta, 0.001f)
        val b = bbox(res.contours[0])
        assertEquals(10f, b[0], 0.001f); assertEquals(10f, b[1], 0.001f)
        assertEquals(90f, b[2], 0.001f); assertEquals(50f, b[3], 0.001f)
    }

    @Test
    fun roundJoinArcsCornersWhileSharpKeepsThem() {
        val sharp = StrokeOutline.offsetPath(node(), 10f, "sharp").contours[0]
        val round = StrokeOutline.offsetPath(node(), 10f, "round").contours[0]
        assertEquals(4, sharp.size)
        assertTrue(round.size > sharp.size)
        // Sharp outer corner sits exactly at (-10,-10); the round join stays off it.
        assertTrue(sharp.any { kotlin.math.hypot(it.x + 10f, it.y + 10f) < 0.01f })
        assertFalse(round.any { kotlin.math.hypot(it.x + 10f, it.y + 10f) < 1f })
        // The round arc still reaches the same extremes.
        val b = bbox(round)
        assertEquals(-10f, b[0], 0.05f); assertEquals(-10f, b[1], 0.05f)
        assertEquals(110f, b[2], 0.05f); assertEquals(70f, b[3], 0.05f)
    }

    @Test
    fun shrinkClampsAtATinyShapeWithAMessage() {
        val res = StrokeOutline.offsetPath(node(w = 20f, h = 20f), -50f, "sharp")
        assertTrue(res.ok)
        // Half the shorter edge minus half a pixel is the limit.
        assertEquals(-9.5f, res.appliedDelta, 0.001f)
        assertNotNull(res.message)
        assertTrue(res.message!!.contains("clamped"))
        val b = bbox(res.contours[0])
        assertEquals(9.5f, b[0], 0.01f); assertEquals(10.5f, b[2], 0.01f)
        // A shape that can not shrink at all fails with a clear message.
        val tiny = StrokeOutline.offsetPath(node(w = 0.8f, h = 0.8f), -10f)
        assertFalse(tiny.ok)
        assertTrue(tiny.message!!.contains("too small"))
        // Zero delta is refused, not returned as an empty shape.
        val zero = StrokeOutline.offsetPath(node(), 0f)
        assertFalse(zero.ok)
        assertTrue(zero.message!!.contains("0"))
    }

    @Test
    fun roundedRectOffsetsItsCurves() {
        val res = StrokeOutline.offsetPath(node(cornerRadius = 16f), 8f, "round")
        assertTrue(res.ok)
        val c = res.contours[0]
        assertTrue(c.size > 8)
        val b = bbox(c)
        assertEquals(-8f, b[0], 0.05f); assertEquals(108f, b[2], 0.05f)
        assertEquals(-8f, b[1], 0.05f); assertEquals(68f, b[3], 0.05f)
    }

    @Test
    fun openPathMakesABand() {
        // LINE draws across the middle of its box: y = h/2 = 1.
        val line = StrokeOutline.offsetPath(node(type = NodeType.LINE, w = 100f, h = 2f), 10f, "round")
        assertTrue(line.ok)
        assertNull(line.message)
        val c = line.contours[0]
        val b = bbox(c)
        assertEquals(0f, b[0], 0.01f); assertEquals(100f, b[2], 0.01f)
        // Band width = |delta|: 5 either side of the line at y = 1.
        assertEquals(-4f, b[1], 0.01f); assertEquals(6f, b[3], 0.01f)
        // Negative delta makes the same band.
        val neg = StrokeOutline.offsetPath(node(type = NodeType.LINE, w = 100f, h = 2f), -10f, "round")
        assertTrue(neg.ok)
        assertEquals(-4f, bbox(neg.contours[0])[1], 0.01f)
    }

    @Test
    fun textAsksToOutlineFirstAndOtherTypesAreRefused() {
        val text = StrokeOutline.offsetPath(node(type = NodeType.TEXT), 10f)
        assertFalse(text.ok)
        assertEquals("Outline text first", text.message)
        val image = StrokeOutline.offsetPath(node(type = NodeType.IMAGE), 10f)
        assertFalse(image.ok)
        assertTrue(image.message!!.contains("Only shapes"))
    }
}
