package com.example.inkstudio

import com.example.inkstudio.engine.FlatKeyframeProperty
import com.example.inkstudio.engine.FramePropertyGroup
import com.example.inkstudio.engine.Interpolator
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.PreparedKey
import com.example.inkstudio.engine.PreparedTrack
import com.example.inkstudio.engine.writeIfModified
import com.example.inkstudio.model.EasingType
import com.example.inkstudio.model.Keyframe
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FramePropertiesTest {

    @Test
    fun sharedPropertyIsComputedOncePerFrameAndReportsRealChanges() {
        val group = FramePropertyGroup()
        val x = group.number("x")
        var computes = 0
        fun read(frame: Int, value: Float): Float = x.evaluate(frame) {
            computes++
            value
        }

        assertEquals(10f, read(1, 10f), 0f)
        assertTrue(x.modified)
        assertEquals(10f, read(1, 999f), 0f)
        assertEquals(1, computes)
        assertTrue(x.modified)

        // Same value in a new frame: computed again, but not modified.
        assertEquals(10.000001f, read(2, 10.000001f), 0f)
        assertEquals(2, computes)
        assertFalse(x.modified)

        // A move past the epsilon marks the property modified.
        assertEquals(10.5f, read(3, 10.5f), 0f)
        assertEquals(3, computes)
        assertTrue(x.modified)
        assertEquals(3, x.frameId)
    }

    @Test
    fun consumerWritesOnlyWhenTheFlagIsSet() {
        val group = FramePropertyGroup()
        val opacity = group.number("opacity")
        val writes = mutableListOf<Float>()

        assertTrue(opacity.writeIfModified(1, { 0.5f }, { writes.add(it) }))
        // A second consumer in the same frame must not write the same change again.
        assertFalse(opacity.writeIfModified(1, { 0.5f }, { writes.add(it) }))
        assertFalse(opacity.writeIfModified(2, { 0.500001f }, { writes.add(it) }))
        assertTrue(opacity.writeIfModified(3, { 0.8f }, { writes.add(it) }))
        assertFalse(opacity.writeIfModified(3, { 0.8f }, { writes.add(it) }))
        assertEquals(listOf(0.5f, 0.8f), writes)
    }

    @Test
    fun shapesCompareElementByElementWithEpsilon() {
        val group = FramePropertyGroup()
        val shape = group.shape("anchors")
        var computes = 0
        fun read(frame: Int, value: FloatArray): FloatArray = shape.evaluate(frame) {
            computes++
            value
        }

        read(1, floatArrayOf(0f, 10f, 20f, 30f))
        assertTrue(shape.modified)
        assertEquals(1, computes)

        // Tiny drift in every coordinate is not a change.
        read(2, floatArrayOf(0.000001f, 10.000001f, 20.000001f, 30.000001f))
        assertFalse(shape.modified)

        // One moved coordinate is a change.
        read(3, floatArrayOf(0f, 10f, 20.5f, 30f))
        assertTrue(shape.modified)

        // A different point count is a change.
        read(4, floatArrayOf(0f, 10f, 20.5f))
        assertTrue(shape.modified)
    }

    @Test
    fun invalidateForcesRecomputeOnTheNextRead() {
        val group = FramePropertyGroup()
        val y = group.number("y")
        var computes = 0
        y.evaluate(1) { computes++; 4f }
        y.invalidate()
        assertEquals(4f, y.evaluate(1) { computes++; 4f }, 0f)
        assertEquals(2, computes)
        assertFalse(y.modified)
    }

    @Test
    fun lottieScalarPropertySamplesOncePerFrameAndReportsMoves() {
        val track = PreparedTrack(
            listOf(
                PreparedKey(0L, 0f, EasingType.EXPO_OUT, Interpolator { it }),
                PreparedKey(1000L, 100f, EasingType.EXPO_OUT, Interpolator { it })
            )
        )
        val property = FlatKeyframeProperty(track)
        val raw500 = FlatKeyframeProperty(track).sample(500L)
        val raw900 = FlatKeyframeProperty(track).sample(900L)
        assertEquals(raw500, property.sample(500L, frameId = 7), 0.0001f)
        assertTrue(property.modified)
        assertEquals(1, property.sampleCount)

        // Second consumer in the same frame at the same time gets the stored sample.
        assertEquals(raw500, property.sample(500L, frameId = 7), 0.0001f)
        assertEquals(1, property.sampleCount)
        assertFalse(property.modified)

        // New frame with the same value recomputes but is not modified.
        assertEquals(raw500, property.sample(500L, frameId = 8), 0.0001f)
        assertFalse(property.modified)
        assertEquals(2, property.sampleCount)

        // New frame at a later time sets the flag when the value moves.
        assertEquals(raw900, property.sample(900L, frameId = 9), 0.0001f)
        assertTrue(property.modified)
        assertEquals(3, property.sampleCount)
    }

    @Test
    fun motionEngineFrameGuardReusesEvaluationAndReportsModified() {
        MotionEngine.clearFrameEvaluationCache()
        val node = SceneNode(
            id = "guarded-node",
            name = "Guarded",
            type = NodeType.RECT,
            x = 0f, y = 0f, width = 10f, height = 10f,
            keyframes = mapOf(
                KeyframeProperty.Y to listOf(
                    Keyframe("a", 0L, 0f),
                    Keyframe("b", 1000L, 100f)
                )
            )
        )
        val raw200 = MotionEngine.evaluateNodeAtTime(node, 200L, 0)
        val raw500 = MotionEngine.evaluateNodeAtTime(node, 500L, 0)
        assertTrue(raw200.y != raw500.y)
        val first = MotionEngine.evaluateNodeFrame(node, 200L, 0, frameId = 42)
        assertEquals(raw200, first.transform)
        assertTrue(first.modified)

        // Same frame, different time: the shared guarded evaluation is reused.
        val sameFrame = MotionEngine.evaluateNodeFrame(node, 900L, 0, frameId = 42)
        assertEquals(first.transform, sameFrame.transform)
        assertFalse(sameFrame.modified)

        // New frame with the same value is recomputed but not modified.
        val sameValue = MotionEngine.evaluateNodeFrame(node, 200L, 0, frameId = 43)
        assertFalse(sameValue.modified)
        assertEquals(raw200, sameValue.transform)

        // New frame with a moved value sets modified.
        val moved = MotionEngine.evaluateNodeFrame(node, 500L, 0, frameId = 44)
        assertEquals(raw500, moved.transform)
        assertTrue(moved.modified)
    }
}
