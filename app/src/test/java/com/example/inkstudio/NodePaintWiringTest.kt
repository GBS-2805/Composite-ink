package com.example.inkstudio

import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.NodePaintInput
import com.example.inkstudio.engine.NodePaintState
import com.example.inkstudio.engine.PaintUpdateFlag
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.GradientStop
import com.example.inkstudio.model.LinearGradientFill
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class NodePaintWiringTest {

    private val baseNode = SceneNode(
        id = "n1",
        name = "Box",
        type = NodeType.RECT,
        x = 10f,
        y = 20f,
        width = 100f,
        height = 60f,
        fill = FillValue("#EB631B")
    )

    private val baseEval = MotionEngine.EvaluatedTransform(
        x = 10f,
        y = 20f,
        scaleX = 1f,
        scaleY = 1f,
        rotation = 0f,
        opacity = 1f,
        anchors = null
    )

    private fun state() = NodePaintState<String, String, String, String>()

    private fun NodePaintState<String, String, String, String>.step(
        node: SceneNode = baseNode,
        eval: MotionEngine.EvaluatedTransform = baseEval,
        imageKey: Any? = null,
        clipKey: Any? = null,
        childKey: Any? = null,
        cameraEpoch: Int = 0,
        evalModified: Boolean = true,
        sceneNonce: Int = 0,
        elementNonce: Int = 0
    ) = update(
        NodePaintInput(
            node, eval, imageKey = imageKey, clipKey = clipKey, childKey = childKey,
            cameraEpoch = cameraEpoch, evalModified = evalModified,
            sceneNonce = sceneNonce, elementNonce = elementNonce
        ),
        buildPath = { "path:${node.width}x${node.height}" },
        buildBrush = { "brush:${node.fill.solidHex}" },
        buildTransform = { "t:${eval.x},${eval.y},${eval.rotation},${eval.scaleX},${eval.scaleY}" },
        buildClip = { node.clip?.toString() ?: "clip" }
    )

    @Test
    fun evalModifiedFalseSkipsEvalDiffAndNoncesRebuildThePaintCache() {
        val paint = state()
        val first = paint.step()

        // The frame guard says the evaluated transform did not move, so a
        // different eval value does not refresh the paint cache.
        val quiet = paint.step(eval = baseEval.copy(x = 88f), evalModified = false)
        assertEquals(PaintUpdateFlag.NONE, quiet.flags)
        assertSame(first.transform, quiet.transform)
        assertEquals(1, paint.stats().transformBuilds)

        // An element nonce or scene nonce change is a real cache miss.
        val element = paint.step(sceneNonce = 7, elementNonce = 2)
        assertEquals(PaintUpdateFlag.ALL, element.flags)
        assertEquals(2, paint.stats().transformBuilds)
        val scene = paint.step(sceneNonce = 8, elementNonce = 2)
        assertEquals(PaintUpdateFlag.ALL, scene.flags)
        assertEquals(3, paint.stats().transformBuilds)
    }

    @Test
    fun unchangedNodeReusesPathBrushAndTransformAfterFirstFrame() {
        val paint = state()
        val first = paint.step()
        val second = paint.step()
        assertEquals(PaintUpdateFlag.ALL, first.flags)
        assertEquals(PaintUpdateFlag.NONE, second.flags)
        assertSame(first.path, second.path)
        assertSame(first.brush, second.brush)
        assertSame(first.transform, second.transform)
        val stats = paint.stats()
        assertEquals(1, stats.pathBuilds)
        assertEquals(1, stats.brushBuilds)
        assertEquals(1, stats.transformBuilds)
        assertEquals(1, stats.clipBuilds)
    }

    @Test
    fun movedNodeRefreshesItsTransformOnly() {
        val paint = state()
        val first = paint.step()
        val moved = paint.step(eval = baseEval.copy(x = 44f, y = 80f))
        assertTrue(moved.flags and PaintUpdateFlag.TRANSFORM != 0)
        assertEquals(0, moved.flags and PaintUpdateFlag.PATH)
        assertEquals(0, moved.flags and PaintUpdateFlag.COLOR)
        assertSame(first.path, moved.path)
        assertSame(first.brush, moved.brush)
        assertEquals(2, paint.stats().transformBuilds)
        assertEquals(1, paint.stats().pathBuilds)
        assertEquals(1, paint.stats().brushBuilds)
    }

    @Test
    fun cameraChangeRefreshesTransform() {
        val paint = state()
        paint.step(cameraEpoch = 1)
        val next = paint.step(cameraEpoch = 2)
        assertTrue(next.flags and PaintUpdateFlag.TRANSFORM != 0)
        assertEquals(2, paint.stats().transformBuilds)
        assertEquals(1, paint.stats().pathBuilds)
        assertEquals(1, paint.stats().brushBuilds)
    }

    @Test
    fun colourOnlyChangeRefreshesTheBrushOnly() {
        val paint = state()
        val first = paint.step()
        val recolored = paint.step(node = baseNode.copy(fill = FillValue("#2563EB")))
        assertTrue(recolored.flags and PaintUpdateFlag.COLOR != 0)
        assertEquals(0, recolored.flags and PaintUpdateFlag.PATH)
        assertSame(first.path, recolored.path)
        assertSame(first.transform, recolored.transform)
        assertEquals(2, paint.stats().brushBuilds)
        assertEquals(1, paint.stats().pathBuilds)
        assertEquals(1, paint.stats().transformBuilds)
    }

    @Test
    fun gradientAndBlendChangesUseTheirOwnFlagsAndRefreshOnlyTheBrush() {
        val paint = state()
        val first = paint.step()
        val gradientNode = baseNode.copy(
            fill = FillValue(
                "#EB631B",
                gradient = LinearGradientFill(stops = listOf(GradientStop(0f, "#FF0000"), GradientStop(1f, "#0000FF")))
            )
        )
        val gradient = paint.step(node = gradientNode)
        assertTrue(gradient.flags and PaintUpdateFlag.GRADIENT != 0)
        assertEquals(0, gradient.flags and PaintUpdateFlag.PATH)
        assertSame(first.path, gradient.path)
        assertSame(first.transform, gradient.transform)
        assertEquals(2, paint.stats().brushBuilds)
        assertEquals(1, paint.stats().pathBuilds)

        val blended = paint.step(node = gradientNode.copy(blendMode = BlendModeType.MULTIPLY))
        assertTrue(blended.flags and PaintUpdateFlag.BLEND != 0)
        assertEquals(0, blended.flags and PaintUpdateFlag.PATH)
        assertEquals(0, blended.flags and PaintUpdateFlag.COLOR)
        assertEquals(3, paint.stats().brushBuilds)
        assertEquals(1, paint.stats().pathBuilds)
    }

    @Test
    fun geometryClipChildAndImageChangesSetTheirOwnFlags() {
        val paint = state()
        paint.step()
        val resized = paint.step(node = baseNode.copy(width = 140f))
        assertTrue(resized.flags and PaintUpdateFlag.PATH != 0)
        assertEquals(2, paint.stats().pathBuilds)
        assertTrue(resized.flags and PaintUpdateFlag.COLOR != 0)

        val clip = paint.step(node = baseNode.copy(clip = com.example.inkstudio.model.NodeClip(anchors = emptyList())))
        assertTrue(clip.flags and PaintUpdateFlag.CLIP != 0)
        assertEquals(2, paint.stats().clipBuilds)

        val child = paint.step(node = baseNode.copy(effects = listOf(com.example.inkstudio.model.MotionAtomType.THERMAL_HEAT)))
        assertTrue(child.flags and PaintUpdateFlag.CHILD != 0)

        val image = paint.step(node = baseNode.copy(imageUri = "file:///a.png"), imageKey = "bitmap-2")
        assertTrue(image.flags and PaintUpdateFlag.IMAGE != 0)
    }
}
