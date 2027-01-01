package com.example.inkstudio

import com.example.inkstudio.engine.Affine2D
import com.example.inkstudio.engine.MetaRect
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.RenderMetadata
import com.example.inkstudio.engine.RenderMetadataCollector
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.LayerFx
import com.example.inkstudio.model.NodeClip
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.canvas.CanvasGestureAction
import com.example.inkstudio.ui.canvas.CanvasGestureContext
import com.example.inkstudio.ui.canvas.CanvasGestureMachine
import com.example.inkstudio.ui.canvas.CanvasPoint
import com.example.inkstudio.ui.canvas.canvasWorldToScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Job 363: the render returns per-layer click targets, outlines, transforms and layer data. */
class RenderMetadataTest {

    private fun node(
        id: String,
        type: NodeType = NodeType.RECT,
        x: Float = 100f,
        y: Float = 50f,
        w: Float = 80f,
        h: Float = 40f,
        rotation: Float = 0f
    ) = SceneNode(id = id, name = id, type = type, x = x, y = y, width = w, height = h, rotation = rotation)

    private fun eval(
        x: Float = 100f,
        y: Float = 50f,
        rotation: Float = 0f,
        opacity: Float = 1f,
        scaleX: Float = 1f,
        scaleY: Float = 1f
    ) = MotionEngine.EvaluatedTransform(x, y, scaleX, scaleY, rotation, opacity, null)

    @Test
    fun rotatedLayerReportsTransformOutlineFootprintAndScreenBounds() {
        val n = node("n", rotation = 90f).copy(shadowBlur = 6f, fx = LayerFx(blur = 10f))
        val layer = RenderMetadataCollector.layerForNode(
            node = n,
            eval = eval(rotation = 90f),
            boardId = "ab",
            drawIndex = 2,
            offsetX = 0f,
            offsetY = 0f,
            camera = Affine2D.IDENTITY,
            frameTimeMs = 500L
        )
        // Local transform rotates the 80x40 box 90 degrees around its centre (140, 70).
        assertEquals(160f, layer.localTransform.mapX(0f, 0f), 0.001f)
        assertEquals(30f, layer.localTransform.mapY(0f, 0f), 0.001f)
        assertEquals(4, layer.outline.size)
        assertEquals(120f, layer.footprint.left, 0.001f)
        assertEquals(30f, layer.footprint.top, 0.001f)
        assertEquals(160f, layer.footprint.right, 0.001f)
        assertEquals(110f, layer.footprint.bottom, 0.001f)
        assertEquals(layer.footprint, layer.clickTarget)
        // Effects reach: blur 10 and shadow 6 -> max 10 expands the identity-camera bounds by 10.
        assertEquals(10f, layer.effectsReach.max, 0.001f)
        assertEquals(110f, layer.screenBounds.left, 0.001f)
        assertEquals(20f, layer.screenBounds.top, 0.001f)
        assertEquals(170f, layer.screenBounds.right, 0.001f)
        assertEquals(120f, layer.screenBounds.bottom, 0.001f)
        assertEquals("ab", layer.boardId)
        assertEquals(2, layer.drawIndex)
        assertEquals(500L, layer.frameTimeMs)
        assertNotNull(layer.vectorSource)
        assertEquals("RECT", layer.vectorSource!!.kind)
        assertNull(layer.textFrame)
        assertNull(layer.clipTarget)
    }

    @Test
    fun layerDataCoversTextFrameClipGroupAppearanceAndOffset() {
        val text = node("t", type = NodeType.TEXT).copy(
            groupId = "grp",
            clip = NodeClip(anchors = listOf(PathAnchor("a", 0f, 0f, 0f, 0f, 0f, 0f))),
            strokeHex = "#112233",
            strokeWidth = 2f
        ).copy(fill = com.example.inkstudio.model.FillValue(solidHex = "#AABBCC"))
        val layer = RenderMetadataCollector.layerForNode(
            node = text,
            eval = eval(opacity = 0.5f),
            boardId = "ab",
            drawIndex = 0,
            offsetX = 15f,
            offsetY = -5f,
            camera = Affine2D.camera(0f, 0f, 2f, 0f, 0f, 0f),
            frameTimeMs = 0L
        )
        assertEquals(115f, layer.footprint.left, 0.001f)
        assertEquals(45f, layer.footprint.top, 0.001f)
        assertEquals("grp", layer.groupId)
        assertEquals(layer.footprint, layer.textFrame)
        assertEquals(layer.footprint, layer.clipTarget)
        assertNull(layer.vectorSource) // text is not a vector shape layer
        assertEquals(0.5f, layer.appearance.opacity, 0.001f)
        assertEquals("#AABBCC", layer.appearance.fillHex)
        assertEquals("#112233", layer.appearance.strokeHex)
        assertEquals(2f, layer.appearance.strokeWidth, 0.001f)
        assertEquals("NORMAL", layer.appearance.blendMode)
        // Camera scale 2 doubles the footprint on screen: (115..195) * 2 and (45..85) * 2.
        assertEquals(230f, layer.screenBounds.left, 0.001f)
        assertEquals(390f, layer.screenBounds.right, 0.001f)
        assertEquals(90f, layer.screenBounds.top, 0.001f)
        assertEquals(170f, layer.screenBounds.bottom, 0.001f)
    }

    @Test
    fun hitTestMergeAndTransformFollowTheLayerData() {
        val a = RenderMetadataCollector.layerForNode(node("a", x = 0f, y = 0f), eval(0f, 0f), "ab", 0, 0f, 0f, Affine2D.IDENTITY, 0L)
        val b = RenderMetadataCollector.layerForNode(node("b", x = 50f, y = 0f), eval(50f, 0f), "ab", 1, 0f, 0f, Affine2D.IDENTITY, 0L)
        val c = RenderMetadataCollector.layerForNode(node("c", x = 60f, y = 10f), eval(60f, 10f), "ab", 0, 0f, 0f, Affine2D.IDENTITY, 0L)
        val first = RenderMetadata("ab", Affine2D.IDENTITY, 0L, listOf(a, b))

        // Topmost layer under the point wins, even where the boxes overlap (50..80 x 0..40).
        assertEquals("b", first.hitTestWorld(70f, 20f))
        assertEquals("a", first.hitTestWorld(10f, 20f))
        assertNull(first.hitTestWorld(500f, 500f))
        assertTrue(first.matches("b", "ab"))
        assertFalse(first.matches("b", "other"))

        // Merge: b is replaced by the newer layer, c is added on top, draw order is renumbered.
        val second = RenderMetadata("ab", Affine2D.IDENTITY, 800L, listOf(c))
        val merged = first.merge(second)
        assertEquals(listOf("a", "b", "c"), merged.layers.map { it.id })
        assertEquals(listOf(0, 1, 2), merged.layers.map { it.drawIndex })
        assertEquals(800L, merged.frameTimeMs)
        assertEquals("c", merged.hitTestWorld(70f, 20f)) // c now covers that point
        assertEquals(60f, merged.layerFor("c")!!.footprint.left, 0.001f)

        // Transform maps every layer world position and outline by the offset.
        val moved = first.transformed(Affine2D.translate(1000f, 0f))
        assertEquals(1000f, moved.layerFor("a")!!.footprint.left, 0.001f)
        assertEquals(1000f, moved.layerFor("a")!!.outline[0].x, 0.001f)
        assertEquals(1050f, moved.layerFor("b")!!.clickTarget.left, 0.001f)
        assertEquals("b", moved.hitTestWorld(1070f, 20f))
    }

    @Test
    fun gestureHitTestUsesRenderedClickTargetsAndFallsBackWhenMissing() {
        val board = Artboard("ab", "Board", 0f, 0f, 400f, 700f)
        val viewport = CanvasViewport(0f, 0f, 1f, 0f)
        val n = node("n", x = 100f, y = 100f, w = 80f, h = 60f)
        fun screenWorld(wx: Float, wy: Float): Pair<Float, Float> {
            val p = canvasWorldToScreen(CanvasPoint(wx, wy), viewport, board, 400f, 800f)
            return p.x to p.y
        }
        val base = CanvasGestureContext(
            canvasWidth = 400f,
            canvasHeight = 800f,
            artboard = board,
            viewport = viewport,
            nodes = listOf(n),
            selectedIds = emptyList(),
            activeTool = ToolId.SELECT,
            snapToGrid = false,
            snapToPixel = false,
            smartGuidesEnabled = false
        )
        // The drawn layer is somewhere else than the node's static x/y (for example
        // it was drawn at an evaluated keyframe position).
        val layer = RenderMetadataCollector.layerForNode(
            node = n, eval = eval(x = 220f, y = 300f), boardId = "ab", drawIndex = 0,
            offsetX = 0f, offsetY = 0f, camera = Affine2D.IDENTITY, frameTimeMs = 0L
        )
        val meta = RenderMetadata("ab", Affine2D.IDENTITY, 0L, listOf(layer))
        val machine = CanvasGestureMachine()

        // Tap on the rendered click target selects the layer.
        val onDrawn = screenWorld(250f, 330f)
        val ctxDrawn = base.copy(renderMeta = meta)
        machine.onPointerDown(ctxDrawn, 1, onDrawn.first, onDrawn.second, 1000L)
        val upActions = machine.onPointerUp(ctxDrawn, 1, onDrawn.first, onDrawn.second, 1040L)
        assertTrue(
            "tap on the drawn layer selects it: $upActions",
            upActions.any { it is CanvasGestureAction.Select && it.ids == listOf("n") }
        )

        // The old static position is not a click target any more.
        val onStatic = screenWorld(140f, 130f)
        val ctxOld = base.copy(renderMeta = meta)
        val oldActions = mutableListOf<CanvasGestureAction>()
        oldActions += machine.onPointerDown(ctxOld, 2, onStatic.first, onStatic.second, 2000L)
        oldActions += machine.onPointerUp(ctxOld, 2, onStatic.first, onStatic.second, 2040L)
        assertFalse(
            "static position must not select: $oldActions",
            oldActions.any { it is CanvasGestureAction.Select && it.ids == listOf("n") }
        )

        // Without metadata (or another page) the node bounds are used as before.
        val ctxPlain = base.copy(renderMeta = null)
        val plainActions = mutableListOf<CanvasGestureAction>()
        plainActions += machine.onPointerDown(ctxPlain, 3, onStatic.first, onStatic.second, 3000L)
        plainActions += machine.onPointerUp(ctxPlain, 3, onStatic.first, onStatic.second, 3040L)
        assertTrue(
            "fallback bounds select the node: $plainActions",
            plainActions.any { it is CanvasGestureAction.Select && it.ids == listOf("n") }
        )
    }
}
