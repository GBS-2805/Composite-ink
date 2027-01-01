package com.example.inkstudio

import com.example.inkstudio.engine.BezierInterpolator
import com.example.inkstudio.engine.EasingInterpolator
import com.example.inkstudio.engine.HoldInterpolator
import com.example.inkstudio.engine.Interpolator
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.MotionPoint
import com.example.inkstudio.engine.PreparedKey
import com.example.inkstudio.engine.PreparedTrack
import com.example.inkstudio.engine.SpatialBezier
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.EasingType
import com.example.inkstudio.model.Keyframe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class LottieInterpolationTest {

    @Test
    fun easingObjectIsBuiltOncePerKeyAndStoredOnTheKey() {
        val track = PreparedTrack.prepare(
            listOf(
                Keyframe("a", 0L, 10f, EasingType.SPRING),
                Keyframe("b", 500L, 30f, EasingType.SPRING)
            )
        )
        assertEquals(2, track.keys.size)
        val first = track.keys[0].interpolator
        assertTrue(first is EasingInterpolator)
        assertSame(first, track.keys[0].interpolator)
        assertNotSame(track.keys[0].interpolator, track.keys[1].interpolator)
        assertTrue(track.keys[1].interpolator is EasingInterpolator)
    }

    @Test
    fun holdKeysPointAtTheOneSharedHoldInterpolator() {
        val track = PreparedTrack.prepare(
            listOf(
                Keyframe("a", 0L, 10f, EasingType.SPRING),
                Keyframe("b", 500L, 30f, EasingType.SPRING)
            ),
            holdIds = setOf("a")
        )
        assertSame(HoldInterpolator, track.keys[0].interpolator)
        assertTrue(track.keys[0].isHeld())
        assertNotSame(track.keys[0].interpolator, track.keys[1].interpolator)

        val held1 = PreparedKey.hold(0L, 1f)
        val held2 = PreparedKey.hold(400L, 5f)
        assertSame(held1.interpolator, held2.interpolator)
        assertSame(HoldInterpolator, held1.interpolator)
        assertEquals(0f, HoldInterpolator.map(0f), 0f)
        assertEquals(0f, HoldInterpolator.map(0.999f), 0f)
        assertEquals(1f, HoldInterpolator.map(1f), 0f)
    }

    @Test
    fun easingParameterIsMappedBeforeValuesAreMixed() {
        val track = PreparedTrack.prepare(
            listOf(
                Keyframe("a", 0L, 0f, EasingType.SPRING),
                Keyframe("b", 1000L, 100f, EasingType.EXPO_OUT)
            )
        )
        val rawT = 0.4f
        val expected = VectorMath.lerp(0f, 100f, MotionEngine.evalEasing(EasingType.EXPO_OUT, rawT))
        val eased = MotionEngine.evalEasing(EasingType.EXPO_OUT, rawT)
        assertNotSame(rawT, eased)
        assertEquals(expected, track.mix(0f, 100f, rawT, 1), 0.0001f)
    }

    @Test
    fun cubicBezierInterpolatorIsLinearForEqualControlsAndEasedOtherwise() {
        val linear = BezierInterpolator(0.25f, 0.25f, 0.75f, 0.75f)
        assertEquals(0.3f, linear.map(0.3f), 0.0001f)

        val curve = BezierInterpolator(0.16f, 1f, 0.3f, 1f)
        assertEquals(0f, curve.map(0f), 0.0001f)
        assertEquals(1f, curve.map(1f), 0.0001f)
        assertTrue(curve.map(0.5f) > 0.5f)
        var prev = -1f
        for (i in 0..20) {
            val value = curve.map(i / 20f)
            assertTrue(value >= prev - 0.0001f)
            prev = value
        }
    }

    @Test
    fun spatialBezierUsesArcLengthSoSpeedAlongThePathIsConstant() {
        val curve = SpatialBezier(
            MotionPoint(0f, 0f),
            MotionPoint(0f, 0f),
            MotionPoint(0f, 400f),
            MotionPoint(400f, 400f)
        )
        val linear = Interpolator { it }
        assertTrue(curve.length > 0f)

        // Half progress lands at half of the arc length, not at the half Bezier parameter.
        val half = curve.sample(0.5f, linear)
        val expected = curve.atArcLength(curve.length * 0.5f)
        assertEquals(expected.x, half.x, 0.01f)
        assertEquals(expected.y, half.y, 0.01f)
        val plainHalf = curve.at(0.5f)
        val plainDistance = sqrt(
            (plainHalf.x - half.x) * (plainHalf.x - half.x) +
                (plainHalf.y - half.y) * (plainHalf.y - half.y)
        )
        assertTrue("constant-speed sampling differs from plain t sampling", plainDistance > 1f)

        // Equal progress steps cover equal distances along the curve.
        val points = (0..20).map { curve.sample(it / 20f, linear) }
        val distances = (0 until 20).map { i ->
            val dx = points[i + 1].x - points[i].x
            val dy = points[i + 1].y - points[i].y
            sqrt(dx * dx + dy * dy)
        }
        val average = distances.average().toFloat()
        // ThorVG's approximate length has an error below about 7%, so allow 8% here.
        distances.forEach { d -> assertEquals(average, d, average * 0.08f) }

        // The easing maps progress before the arc-length lookup.
        val quarter = curve.sample(0.8f, HoldInterpolator)
        assertEquals(0f, quarter.x, 0.001f)
        assertEquals(0f, quarter.y, 0.001f)
        val end = curve.sample(1f, HoldInterpolator)
        assertEquals(400f, end.x, 0.01f)
        assertEquals(400f, end.y, 0.01f)
    }
}
