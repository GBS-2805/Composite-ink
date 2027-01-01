package com.example.inkstudio

import com.example.inkstudio.engine.Affine2D
import com.example.inkstudio.engine.CanvasContext
import com.example.inkstudio.engine.CanvasNative
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Job 371: the canvas context wrapper skips native state calls that change nothing. */
class CanvasContextTest {

    private class RecordingNative : CanvasNative {
        val calls = mutableListOf<String>()
        override fun save() { calls += "save" }
        override fun restore() { calls += "restore" }
        override fun setTransform(transform: Affine2D) { calls += "transform(${transform.e},${transform.f})" }
        override fun setGlobalAlpha(alpha: Float) { calls += "alpha($alpha)" }
        override fun setFillStyle(color: Int) { calls += "fill($color)" }
        override fun setStrokeStyle(color: Int, width: Float) { calls += "stroke($color,$width)" }
    }

    @Test
    fun resetForFrameMakesNoNativeCallsAndFirstUseIsEmittedOnce() {
        val native = RecordingNative()
        val ctx = CanvasContext(native)
        // The reset takes the base transform the canvas already has, with no native call.
        ctx.resetForFrame(Affine2D.translate(10f, 20f))
        assertTrue(native.calls.isEmpty())
        // The base transform is already current: setting it again sends nothing.
        ctx.setTransform(Affine2D.translate(10f, 20f))
        assertTrue(native.calls.isEmpty())

        ctx.setTransform(Affine2D.translate(30f, 40f))
        ctx.setTransform(Affine2D.translate(30f, 40f))
        ctx.setOpacity(0.5f)
        ctx.setOpacity(0.5f)
        ctx.setFillStyle(0xFFFF0000.toInt())
        ctx.setFillStyle(0xFFFF0000.toInt())
        ctx.setStrokeStyle(0xFF00FF00.toInt(), 3f)
        ctx.setStrokeStyle(0xFF00FF00.toInt(), 3f)
        // Back to the base transform: one more absolute setTransform.
        ctx.setTransform(Affine2D.translate(10f, 20f))
        assertEquals(
            listOf(
                "transform(30.0,40.0)", "alpha(0.5)", "fill(-65536)",
                "stroke(-16711936,3.0)", "transform(10.0,20.0)"
            ),
            native.calls
        )
    }

    @Test
    fun unchangedValuesAreNotSentAgain() {
        val native = RecordingNative()
        val ctx = CanvasContext(native)
        ctx.resetForFrame()
        ctx.setFillStyle(1)
        // Opacity 1 and the identity transform are already the reset values.
        ctx.setOpacity(1f)
        ctx.setTransform(Affine2D.IDENTITY)
        assertEquals(listOf("fill(1)"), native.calls)

        native.calls.clear()
        // Same values again: nothing is sent.
        ctx.setFillStyle(1)
        ctx.setOpacity(1f)
        ctx.setTransform(Affine2D.IDENTITY)
        assertTrue(native.calls.isEmpty())

        // Only the changed style is sent.
        ctx.setFillStyle(2)
        ctx.setStrokeStyle(7, 1f)
        ctx.setStrokeStyle(7, 2f)
        assertEquals(listOf("fill(2)", "stroke(7,1.0)", "stroke(7,2.0)"), native.calls)
    }

    @Test
    fun wrapperSaveAndRestoreUseTheOwnStackWithoutNativeSave() {
        val native = RecordingNative()
        val ctx = CanvasContext(native)
        ctx.resetForFrame()
        ctx.setTransform(Affine2D.translate(0f, 0f))
        ctx.setOpacity(1f)
        native.calls.clear()

        ctx.save() // own stack only
        assertTrue(native.calls.isEmpty())
        ctx.setTransform(Affine2D.translate(30f, 40f))
        ctx.setOpacity(0.25f)
        assertEquals(listOf("transform(30.0,40.0)", "alpha(0.25)"), native.calls)

        native.calls.clear()
        ctx.restore()
        // The wrapper writes the restored values back; no native save/restore pair.
        assertEquals(listOf("transform(0.0,0.0)", "alpha(1.0)"), native.calls)
        assertEquals(0, ctx.depth)
        assertEquals(Affine2D.IDENTITY, ctx.transform)
        assertEquals(1f, ctx.opacity, 0f)
    }

    @Test
    fun nativeSaveRestoreIsUsedOnlyAtRealStackBoundariesAndResyncsTheCache() {
        val native = RecordingNative()
        val ctx = CanvasContext(native)
        ctx.resetForFrame()
        ctx.setTransform(Affine2D.translate(5f, 5f))
        ctx.setFillStyle(3)
        native.calls.clear()

        ctx.saveNative()
        assertEquals(listOf("save"), native.calls)
        ctx.setTransform(Affine2D.translate(9f, 9f))
        ctx.setFillStyle(4)
        assertEquals(listOf("save", "transform(9.0,9.0)", "fill(4)"), native.calls)

        native.calls.clear()
        ctx.restore()
        // The native restore brings the saved state back; the cache is resynced
        // from the saved frame, so nothing else is emitted.
        assertEquals(listOf("restore"), native.calls)

        // The restored values are already native: no calls.
        ctx.setTransform(Affine2D.translate(5f, 5f))
        ctx.setFillStyle(3)
        assertTrue(native.calls.size == 1)

        // A different value is emitted again.
        ctx.setFillStyle(8)
        assertEquals(listOf("restore", "fill(8)"), native.calls)
    }

    @Test
    fun affineTransformMatchesCameraAndNodeComposition() {
        // Camera: translate(100, 50), scale 2, no rotation.
        val camera = Affine2D.camera(100f, 50f, 2f, 0f, 0f, 0f)
        assertEquals(120f, camera.mapX(10f, 20f), 0.0001f)
        assertEquals(90f, camera.mapY(10f, 20f), 0.0001f)

        // Node: translate(10, 20), rotate 90 around the centre (5, 5) of a 10x10 box.
        val local = Affine2D.translate(10f, 20f)
            .concat(Affine2D.rotate(90f, 5f, 5f))
        // Top-left corner (0,0) rotates around (5,5) to (10,0), then translates to (20,20).
        assertEquals(20f, local.mapX(0f, 0f), 0.0001f)
        assertEquals(20f, local.mapY(0f, 0f), 0.0001f)
        // Top-right corner (10,0) rotates to (10,10), then translates to (20,30).
        assertEquals(20f, local.mapX(10f, 0f), 0.0001f)
        assertEquals(30f, local.mapY(10f, 0f), 0.0001f)

        // Scale around the centre: 2x about (5,5) sends (0,0) to (-5,-5).
        val scaled = Affine2D.scaleAround(2f, 2f, 5f, 5f)
        assertEquals(-5f, scaled.mapX(0f, 0f), 0.0001f)
        assertEquals(15f, scaled.mapX(10f, 0f), 0.0001f)

        // Absolute transform equals the composed camera * local transform.
        val absolute = camera.concat(local)
        assertEquals(camera.mapX(local.mapX(3f, 4f), local.mapY(3f, 4f)), absolute.mapX(3f, 4f), 0.0001f)
        assertEquals(camera.mapY(local.mapX(3f, 4f), local.mapY(3f, 4f)), absolute.mapY(3f, 4f), 0.0001f)
    }
}
