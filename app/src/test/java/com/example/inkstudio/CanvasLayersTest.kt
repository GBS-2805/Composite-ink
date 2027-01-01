package com.example.inkstudio

import com.example.inkstudio.engine.CanvasLayer
import com.example.inkstudio.engine.CanvasLayerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasLayersTest {

    @Test
    fun pointerMoveRedrawsOnlyTheOverlayCanvas() {
        val layers = CanvasLayerState()
        val content = "scene@1"
        val overlay = "selection=a;hover=none"

        assertEquals(setOf(CanvasLayer.CONTENT, CanvasLayer.OVERLAY), layers.update(content, overlay))
        assertEquals(1, layers.contentDraws)
        assertEquals(1, layers.overlayDraws)

        // Same keys: no redraw.
        assertTrue(layers.update(content, overlay).isEmpty())

        // Hover and handle drag change the overlay key only.
        assertEquals(setOf(CanvasLayer.OVERLAY), layers.update(content, "selection=a;hover=b"))
        assertEquals(setOf(CanvasLayer.OVERLAY), layers.update(content, "selection=a;handle=drag"))
        assertEquals(1, layers.contentDraws)
        assertEquals(3, layers.overlayDraws)
        assertEquals(1, layers.contentRevision)
        assertEquals(3, layers.overlayRevision)
    }

    @Test
    fun committedContentChangeRedrawsBothCanvases() {
        val layers = CanvasLayerState()
        val overlay = "selection=a"
        layers.update("scene@1", overlay)
        val dirty = layers.update("scene@2", overlay)
        assertEquals(setOf(CanvasLayer.CONTENT, CanvasLayer.OVERLAY), dirty)
        assertEquals(2, layers.contentDraws)
        assertEquals(2, layers.overlayDraws)
        assertEquals(2, layers.contentRevision)
        assertEquals(2, layers.overlayRevision)
    }

    @Test
    fun invalidateForcesOnlyTheChosenCanvas() {
        val layers = CanvasLayerState()
        layers.update("scene", "overlay")
        layers.invalidate(CanvasLayer.OVERLAY)
        assertFalse(layers.needsRedraw(CanvasLayer.CONTENT))
        assertTrue(layers.needsRedraw(CanvasLayer.OVERLAY))
        assertEquals(setOf(CanvasLayer.OVERLAY), layers.update("scene", "overlay"))

        layers.invalidate(CanvasLayer.CONTENT)
        assertEquals(setOf(CanvasLayer.CONTENT, CanvasLayer.OVERLAY), layers.update("scene", "overlay"))
    }
}
