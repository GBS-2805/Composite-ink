package com.example.inkstudio

import com.example.inkstudio.engine.HoldInterpolator
import com.example.inkstudio.engine.Interpolator
import com.example.inkstudio.engine.MotionPoint
import com.example.inkstudio.engine.SpatialBezier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class SpatialSimplifyTest {

    @Test
    fun straightLineTangentsAreDroppedForLinearInterpolationAtConstruction() {
        val start = MotionPoint(0f, 0f)
        val end = MotionPoint(100f, 50f)
        val curve = SpatialBezier(
            start,
            MotionPoint(10f, 5f),   // on the line, not evenly spaced
            MotionPoint(70f, 35f),  // on the line, not evenly spaced
            end
        )
        assertTrue("collinear tangents simplify to a line", curve.isLinear)

        // Linear interpolation by parameter, not the old cubic bulge or arc lookup.
        val mid = curve.sample(0.5f, Interpolator { it })
        assertEquals(50f, mid.x, 0.001f)
        assertEquals(25f, mid.y, 0.001f)
        val quarter = curve.sample(0.25f, Interpolator { it })
        assertEquals(25f, quarter.x, 0.001f)
        assertEquals(12.5f, quarter.y, 0.001f)

        // The length is the straight distance; progress maps linearly onto it.
        assertEquals(start.approxDistance(end), curve.length, 0.001f)
        assertEquals(0.25f, curve.parameterAtArcLength(curve.length * 0.25f), 0.001f)
        assertEquals(0f, curve.sample(0.8f, HoldInterpolator).x, 0.001f)
        assertEquals(100f, curve.sample(1f, HoldInterpolator).x, 0.001f)
    }

    @Test
    fun coincidentEndpointsSimplifyToTheOnePoint() {
        val point = MotionPoint(40f, 30f)
        val curve = SpatialBezier(point, MotionPoint(0f, 100f), MotionPoint(90f, -20f), point)
        assertTrue(curve.isLinear)
        assertEquals(0f, curve.length, 0f)
        val mid = curve.sample(0.5f)
        assertEquals(40f, mid.x, 0f)
        assertEquals(30f, mid.y, 0f)
    }

    @Test
    fun aCurvedSegmentKeepsItsTangents() {
        val curve = SpatialBezier(
            MotionPoint(0f, 0f),
            MotionPoint(0f, 80f),
            MotionPoint(80f, 80f),
            MotionPoint(80f, 0f)
        )
        assertFalse(curve.isLinear)
        val mid = curve.sample(0.5f, Interpolator { it })
        assertTrue("a curved segment does not sit on the straight chord", mid.y > 30f)
    }
}
