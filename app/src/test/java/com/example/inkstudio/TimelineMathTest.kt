package com.example.inkstudio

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
}
