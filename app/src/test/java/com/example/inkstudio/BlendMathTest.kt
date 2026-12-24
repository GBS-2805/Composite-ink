package com.example.inkstudio

import com.example.inkstudio.engine.BlendMath
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Phase E item 10: blend math (resample, start match, placement, colour, steps, animation). */
class BlendMathTest {

    private fun rect(
        id: String,
        x: Float,
        y: Float,
        w: Float = 100f,
        h: Float = 100f,
        fill: String = "#FF0000",
        stroke: String = "transparent",
        strokeWidth: Float = 0f
    ) = SceneNode(
        id = id, name = id, type = NodeType.RECT, x = x, y = y, width = w, height = h,
        fill = FillValue(fill), strokeHex = stroke, strokeWidth = strokeWidth
    )

    @Test
    fun makesThreeIntermediatesBetweenTwoRects() {
        val a = rect("a", 0f, 0f)
        val b = rect("b", 200f, 0f, fill = "#0000FF")
        val res = BlendMath.blend(a, b, 3)
        assertTrue(res.ok)
        assertNull(res.message)
        assertEquals(3, res.nodes.size)
        val gid = res.nodes.first().groupId
        assertNotNull(gid)
        assertTrue(res.nodes.all { it.groupId == gid })
        // Steps land at 1/4, 2/4 and 3/4 of the travel: x = 50, 100, 150.
        assertEquals(50f, res.nodes[0].x, 0.5f)
        assertEquals(100f, res.nodes[1].x, 0.5f)
        assertEquals(150f, res.nodes[2].x, 0.5f)
        assertTrue(res.nodes.all { it.type == NodeType.PATH && it.closed && it.anchors!!.size >= 4 })
        // Fill colour interpolates: red -> blue, the middle is half and half.
        assertEquals("#800080", res.nodes[1].fill.solidHex)
        assertEquals("#BF0040", res.nodes[0].fill.solidHex)
    }

    @Test
    fun bothOutlinesResampleToTheSamePointCount() {
        val a = rect("a", 0f, 0f)
        val star = SceneNode(
            id = "s", name = "s", type = NodeType.STAR, x = 200f, y = 40f, width = 90f, height = 110f,
            fill = FillValue("#00AA00"), pointsCount = 5, innerRadius = 0.4f
        )
        val res = BlendMath.blend(a, star, 2)
        assertTrue(res.ok)
        assertEquals(2, res.nodes.size)
        assertTrue(res.nodes.all { it.anchors!!.size == BlendMath.SAMPLE_POINTS })
    }

    @Test
    fun startPointMatchesBySmallestTravel() {
        // Same square, moved right, but the second starts at the top-right corner (rotated anchors).
        val a = rect("a", 0f, 0f, 100f, 100f)
        val bAnchors = listOf(
            PathAnchor("p0", 100f, 0f, 100f, 0f, 100f, 0f, AnchorMode.CORNER),
            PathAnchor("p1", 100f, 100f, 100f, 100f, 100f, 100f, AnchorMode.CORNER),
            PathAnchor("p2", 0f, 100f, 0f, 100f, 0f, 100f, AnchorMode.CORNER),
            PathAnchor("p3", 0f, 0f, 0f, 0f, 0f, 0f, AnchorMode.CORNER)
        )
        val b = rect("b", 300f, 0f).copy(type = NodeType.PATH, anchors = bAnchors, anchorsModified = true)
        val res = BlendMath.blend(a, b, 1)
        assertTrue(res.ok)
        val mid = res.nodes.single()
        // With the right start match the mid shape is a square around x = 200 with no twist.
        assertEquals(150f, mid.x, 1f)
        assertEquals(250f, mid.x + mid.width, 1f)
        assertEquals(0f, mid.y, 1f)
        assertEquals(100f, mid.height, 1f)
        // Every anchor stays inside the square's own box (a twisted blend would spill out).
        for (an in mid.anchors!!) {
            assertTrue("x in box: ${an.x}", an.x >= -1f && an.x <= mid.width + 1f)
            assertTrue("y in box: ${an.y}", an.y >= -1f && an.y <= mid.height + 1f)
        }
    }

    @Test
    fun strokeWidthAndStrokeColourInterpolate() {
        val a = rect("a", 0f, 0f, stroke = "#FF0000", strokeWidth = 2f)
        val b = rect("b", 200f, 0f, stroke = "#0000FF", strokeWidth = 6f)
        val mid = BlendMath.blend(a, b, 1).nodes.single()
        assertEquals(4f, mid.strokeWidth, 0.001f)
        assertEquals("#800080", mid.strokeHex)
    }

    @Test
    fun stepsCapAtOneHundred() {
        val a = rect("a", 0f, 0f, 40f, 40f)
        val b = rect("b", 200f, 0f, 40f, 40f)
        assertEquals(BlendMath.MAX_STEPS, BlendMath.blend(a, b, 500).nodes.size)
        assertEquals(100, BlendMath.MAX_STEPS)
        assertEquals(60, BlendMath.WARN_STEPS)
        assertEquals(1, BlendMath.blend(a, b, 0).nodes.size)
    }

    @Test
    fun useAsAnimationAddsMorphKeyframesAcrossTheDuration() {
        val a = rect("a", 0f, 0f, 80f, 80f)
        val b = rect("b", 200f, 0f, 80f, 80f)
        val res = BlendMath.blend(a, b, 3, durationMs = 1200L, animate = true)
        assertTrue(res.ok)
        assertTrue(res.nodes.isEmpty())
        val node = res.animationNode
        assertNotNull(node)
        val track = node!!.keyframes[KeyframeProperty.MORPH]
        assertNotNull(track)
        // The same steps become keyframes: steps + both ends.
        assertEquals(5, track!!.size)
        assertEquals(listOf(0L, 300L, 600L, 900L, 1200L), track.map { it.timeMs })
        assertTrue(track.all { it.morphAnchors!!.size == BlendMath.SAMPLE_POINTS })
        // Last keyframe sits on the end shape: its local x is around the end box.
        val last = track.last().morphAnchors!!
        val minX = last.minOf { it.x }
        assertTrue("end keyframe moved right: $minX", minX > 150f)
    }

    @Test
    fun needsTwoDifferentShapes() {
        val a = rect("a", 0f, 0f)
        val b = rect("b", 200f, 0f)
        assertFalse(BlendMath.blend(a, a, 3).ok)
        val text = a.copy(type = NodeType.TEXT)
        assertFalse(BlendMath.blend(text, b, 3).ok)
        assertEquals(false, BlendMath.blend(a, b, 3).ok.let { !it })
    }
}
