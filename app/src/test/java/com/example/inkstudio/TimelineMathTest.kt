package com.example.inkstudio

import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.TimelineMath
import com.example.inkstudio.model.Keyframe
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Test

class TimelineMathTest {

    private fun node(id: String, keyframed: Boolean = false) = SceneNode(
        id = id,
        name = id,
        type = NodeType.RECT,
        x = 0f,
        y = 0f,
        width = 100f,
        height = 100f,
        keyframes = if (keyframed) {
            mapOf(KeyframeProperty.X to listOf(Keyframe("k1", 0L, 0f), Keyframe("k2", 1200L, 100f)))
        } else emptyMap()
    )

    @Test
    fun fractionAndTimeRoundTrip() {
        assertEquals(0f, TimelineMath.fractionFor(-100L, 2400L), 0.0001f)
        assertEquals(0.5f, TimelineMath.fractionFor(1200L, 2400L), 0.0001f)
        assertEquals(1f, TimelineMath.fractionFor(9000L, 2400L), 0.0001f)
        assertEquals(1200L, TimelineMath.timeForFraction(0.5f, 2400L))
    }

    @Test
    fun timeIsClampedToTheDuration() {
        assertEquals(0L, TimelineMath.timeForFraction(-2f, 2400L))
        assertEquals(2400L, TimelineMath.timeForFraction(2f, 2400L))
    }

    @Test
    fun beatSnapMovesToTheNearestBeat() {
        // 120 BPM = one beat every 500ms.
        assertEquals(500L, TimelineMath.timeForFraction(0.27f, 2400L, beatSnap = true, bpm = 120))
        assertEquals(1000L, TimelineMath.timeForFraction(0.4f, 2400L, beatSnap = true, bpm = 120))
    }

    @Test
    fun onlyKeyframedNodesGetATrackRow() {
        val rows = TimelineMath.animatedNodes(listOf(node("still"), node("moving", keyframed = true)))
        assertEquals(listOf("moving"), rows.map { it.id })
    }

    @Test
    fun timeCodeHasOneDecimal() {
        assertEquals("0.0s", TimelineMath.formatSeconds(0L))
        assertEquals("1.6s", TimelineMath.formatSeconds(1600L))
    }

    private fun keyed(id: String) = SceneNode(
        id = id,
        name = id,
        type = NodeType.RECT,
        x = 0f,
        y = 0f,
        width = 100f,
        height = 100f,
        keyframes = mapOf(
            KeyframeProperty.X to listOf(Keyframe("a$id", 0L, 0f), Keyframe("b$id", 650L, 1f)),
            KeyframeProperty.OPACITY to listOf(Keyframe("c$id", 300L, 0f))
        )
    )

    @Test
    fun compactLanesPutTheSelectedAnimatedLayerFirstAndKeepAtMostTwo() {
        val a = node("a", keyframed = true)
        val b = node("b", keyframed = true)
        val c = node("c", keyframed = true)
        val still = node("still")
        assertEquals(listOf("b", "a"), TimelineMath.timelineLanes(listOf(a, b, c, still), "b").map { it.id })
        assertEquals(listOf("c", "a"), TimelineMath.timelineLanes(listOf(a, b, c), "c").map { it.id })
        assertEquals(listOf("a", "b"), TimelineMath.timelineLanes(listOf(a, b, c), null).map { it.id })
        assertEquals(listOf("a"), TimelineMath.timelineLanes(listOf(a, still), null, max = 1).map { it.id })
        assertEquals(emptyList<String>(), TimelineMath.timelineLanes(listOf(still), "still").map { it.id })
    }

    @Test
    fun keyframeTimesAreDistinctSortedAndIncludeEveryTrack() {
        val n = keyed("n")
        assertEquals(listOf(0L, 300L, 650L), TimelineMath.keyframeTimes(n))
        assertEquals(emptyList<Long>(), TimelineMath.keyframeTimes(node("still")))
    }

    @Test
    fun kineticPresetMetaNamesDurationAndEasing() {
        assertEquals("0.65s · expo out", TimelineMath.kineticPresetMeta(MotionEngine.KineticPresetId.SPLIT_RISE))
        assertEquals("1.6s · spring", TimelineMath.kineticPresetMeta(MotionEngine.KineticPresetId.THERMAL_PULSE))
        assertEquals("0.85s · elastic", TimelineMath.kineticPresetMeta(MotionEngine.KineticPresetId.ELASTIC_POP))
        assertEquals("1.1s · spring", TimelineMath.kineticPresetMeta(MotionEngine.KineticPresetId.WAVE_STAGGER))
    }
}
