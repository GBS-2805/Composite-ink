package com.example.inkstudio

import com.example.inkstudio.engine.FramePropertyGroup
import com.example.inkstudio.engine.writeIfModified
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
}
