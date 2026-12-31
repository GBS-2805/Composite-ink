package com.example.inkstudio

import com.example.inkstudio.data.BoardFile
import com.example.inkstudio.data.BoardStore
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.engine.FlatKeyframeProperty
import com.example.inkstudio.engine.Interpolator
import com.example.inkstudio.engine.LottieLoopMode
import com.example.inkstudio.engine.LottiePropertyMath
import com.example.inkstudio.engine.LottieTrackCache
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.PreparedKey
import com.example.inkstudio.engine.PreparedTrack
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.EasingType
import com.example.inkstudio.model.Keyframe
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Test
import kotlin.math.max

class LottiePropertyTest {

    private fun linearKey(id: String, timeMs: Long, value: Float) =
        PreparedKey(timeMs, value, EasingType.EXPO_OUT, Interpolator { it })

    private fun flat(vararg keys: PreparedKey) = FlatKeyframeProperty(PreparedTrack(keys.toList()))

    @Test
    fun timesAndValuesAreStoredInOneFlatArray() {
        val property = flat(linearKey("a", 0L, 10f), linearKey("b", 500L, 50f))
        assertEquals(2, property.count)
        assertEquals(4, property.frames.size)
        assertEquals(0f, property.frames[0], 0f)
        assertEquals(10f, property.frames[1], 0f)
        assertEquals(500f, property.frames[2], 0f)
        assertEquals(50f, property.frames[3], 0f)
    }

    @Test
    fun clampAtBothEndsAndReturnExactValuesAtKeys() {
        val property = flat(
            linearKey("a", 100L, 10f),
            linearKey("b", 300L, 30f),
            linearKey("c", 500L, 90f)
        )
        assertEquals(10f, property.sample(0L), 0f)
        assertEquals(10f, property.sample(100L), 0f)
        assertEquals(30f, property.sample(300L), 0f)
        assertEquals(90f, property.sample(500L), 0f)
        assertEquals(90f, property.sample(9999L), 0f)
        assertEquals(20f, property.sample(200L), 0.0001f)
        assertEquals(60f, property.sample(400L), 0.0001f)

        val single = flat(linearKey("only", 200L, 7f))
        assertEquals(7f, single.sample(0L), 0f)
        assertEquals(7f, single.sample(900L), 0f)
    }

    @Test
    fun binarySearchFindsTheBracketingPairInALongTrack() {
        val keys = (0..20).map { i -> linearKey("k$i", i * 100L, i.toFloat()) }.toTypedArray()
        val property = flat(*keys)
        assertEquals(5, LottiePropertyMath.bsearch(property.frames, property.count, 550f))
        assertEquals(0, LottiePropertyMath.bsearch(property.frames, property.count, -50f))
        assertEquals(20, LottiePropertyMath.bsearch(property.frames, property.count, 9000f))
        assertEquals(10.5f, property.sample(1050L), 0.0001f)
        assertEquals(5, property.nearestIndex(540f))
        assertEquals(6, property.nearestIndex(550f))
    }

    @Test
    fun loopHelperCoversCycleAndPingPongRanges() {
        assertEquals(0f, LottiePropertyMath.cycle(0f, 0f, 100f), 0f)
        assertEquals(25f, LottiePropertyMath.cycle(25f, 0f, 100f), 0f)
        assertEquals(25f, LottiePropertyMath.cycle(125f, 0f, 100f), 0f)
        assertEquals(0f, LottiePropertyMath.cycle(200f, 0f, 100f), 0f)

        assertEquals(25f, LottiePropertyMath.pingPong(25f, 0f, 100f), 0f)
        assertEquals(100f, LottiePropertyMath.pingPong(100f, 0f, 100f), 0f)
        assertEquals(75f, LottiePropertyMath.pingPong(125f, 0f, 100f), 0f)
        assertEquals(0f, LottiePropertyMath.pingPong(200f, 0f, 100f), 0f)

        // ThorVG's in-range loop modes.
        assertEquals(100f, LottiePropertyMath.loop(50f, LottieLoopMode.IN_CYCLE, 100f, 0f, 50f, 100f), 0f)
        assertEquals(75f, LottiePropertyMath.loop(125f, LottieLoopMode.IN_PING_PONG, 100f, 0f, 50f, 100f), 0f)
    }

    @Test
    fun motionEngineSamplingMatchesTheLinearScanFormula() {
        val keys = listOf(
            Keyframe("a", 0L, 10f),
            Keyframe("b", 400L, 50f, EasingType.SPRING),
            Keyframe("c", 1000L, 90f, EasingType.OVERSHOOT)
        )
        val sorted = keys.sortedBy { it.timeMs }
        fun oldSample(timeMs: Long): Float {
            if (timeMs <= sorted.first().timeMs) return sorted.first().value
            if (timeMs >= sorted.last().timeMs) return sorted.last().value
            val i = sorted.indexOfLast { it.timeMs <= timeMs }
            val k0 = sorted[i]
            val k1 = sorted[i + 1]
            val rawT = (timeMs - k0.timeMs) / max(1L, k1.timeMs - k0.timeMs).toFloat()
            return VectorMath.lerp(k0.value, k1.value, MotionEngine.evalEasing(k1.easing, rawT))
        }
        val node = SceneNode(
            id = "n",
            name = "n",
            type = NodeType.RECT,
            x = 0f,
            y = 0f,
            width = 10f,
            height = 10f,
            keyframes = mapOf(KeyframeProperty.Y to keys)
        )
        for (t in listOf(0L, 100L, 400L, 700L, 1000L, 1500L)) {
            assertEquals(oldSample(t), MotionEngine.evaluateNodeAtTime(node, t).y, 0.0001f)
        }
    }

    @Test
    fun parsingABoardPreparesItsKeyframeTracksOnce() {
        LottieTrackCache.clear()
        val artboard = Artboard(id = "ab-1", name = "Board", width = 390f, height = 700f)
        val node = SceneNode(
            id = "n1",
            name = "n1",
            type = NodeType.RECT,
            x = 0f,
            y = 0f,
            width = 100f,
            height = 100f,
            keyframes = mapOf(
                KeyframeProperty.X to listOf(
                    Keyframe("kx1", 0L, 0f),
                    Keyframe("kx2", 1000L, 100f)
                )
            )
        )
        val tokens = DesignTokens(
            name = "Ink",
            primaryHex = "#EB631B",
            accentHex = "#2563EB",
            surfaceHex = "#F4EFE6",
            inkHex = "#18181B",
            mutedHex = "#71717A",
            radius = 12f,
            spacing = 8f
        )
        val project = ProjectSnapshot(
            nodes = listOf(node),
            artboards = listOf(artboard),
            activeArtboardId = artboard.id,
            tokens = tokens
        )
        val file = BoardFile(id = "board_1", name = "Board", project = project)
        val decoded = BoardStore.decodeBoard(BoardStore.encodeBoard(file))
        assertNotNull(decoded)
        assertEquals(1, LottieTrackCache.prepareCount)

        val track = decoded!!.project.nodes.single().keyframes[KeyframeProperty.X]!!
        val prepared = LottieTrackCache.prepared(track)
        assertSame(prepared, LottieTrackCache.prepared(track))
        assertEquals(1, LottieTrackCache.prepareCount)

        val ev = MotionEngine.evaluateNodeAtTime(decoded.project.nodes.single(), 500L)
        val expected = 100f * MotionEngine.evalEasing(EasingType.EXPO_OUT, 0.5f)
        assertEquals(expected, ev.x, 0.001f)
    }
}
