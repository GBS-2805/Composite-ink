package com.example.inkstudio.engine

/*
 * Adapted from Excalidraw, packages/excalidraw/components/canvases/StaticCanvas.tsx
 * and InteractiveCanvas.tsx (committed content on the lower canvas, selection
 * chrome on the upper canvas) and
 * packages/excalidraw/renderer/interactiveScene.ts (renderSelectionBorder,
 * renderTransformHandles, renderElementsBoxHighlight).
 * Excalidraw is Copyright (c) 2024 Excalidraw, MIT License.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */

enum class CanvasLayer {
    /** Committed scene content. */
    CONTENT,
    /** Selection box, handles, snap lines, hover and marquee. */
    OVERLAY
}

/**
 * Splits redraw work between two canvases. [content] keys the committed scene
 * plus the viewport; [overlay] keys the transient changes (selection, handles,
 * snap lines, hover, selection box, marquee).
 *
 * A pointer move or handle drag changes only the overlay key, so only the
 * overlay canvas redraws. A scene change redraws both, because the selection
 * chrome sits on the new geometry.
 */
class CanvasLayerState {
    private var lastContent: Any? = UNSET
    private var lastOverlay: Any? = UNSET
    private var hasKeys = false

    var contentRevision: Int = 0
        private set
    var overlayRevision: Int = 0
        private set
    var contentDraws: Int = 0
        private set
    var overlayDraws: Int = 0
        private set

    /** Compares the new keys and returns the canvases that must redraw. */
    fun update(content: Any?, overlay: Any?): Set<CanvasLayer> {
        val contentChanged = !hasKeys || content != lastContent
        val overlayChanged = !hasKeys || overlay != lastOverlay
        val dirty = LinkedHashSet<CanvasLayer>()
        if (contentChanged) {
            contentRevision++
            dirty.add(CanvasLayer.CONTENT)
        }
        if (contentChanged || overlayChanged) {
            overlayRevision++
            dirty.add(CanvasLayer.OVERLAY)
        }
        lastContent = content
        lastOverlay = overlay
        hasKeys = true
        if (CanvasLayer.CONTENT in dirty) contentDraws++
        if (CanvasLayer.OVERLAY in dirty) overlayDraws++
        return dirty
    }

    /** Forces one canvas to redraw on the next update. */
    fun invalidate(layer: CanvasLayer) {
        when (layer) {
            CanvasLayer.CONTENT -> lastContent = UNSET
            CanvasLayer.OVERLAY -> lastOverlay = UNSET
        }
    }

    fun needsRedraw(layer: CanvasLayer): Boolean = when (layer) {
        CanvasLayer.CONTENT -> lastContent === UNSET
        CanvasLayer.OVERLAY -> lastOverlay === UNSET
    }

    fun clear() {
        lastContent = UNSET
        lastOverlay = UNSET
        hasKeys = false
    }

    companion object {
        private val UNSET = Any()
    }
}
