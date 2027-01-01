package com.example.inkstudio.engine

import com.example.inkstudio.model.CanvasViewport
import kotlin.math.abs
import kotlin.math.pow

/**
 * Interpolates a centre-based canvas viewport. Zoom changes geometrically
 * (from * (to / from)^t), and the pan weight is derived from the same zoom
 * blend so the centre stays put during a pure zoom. Ends are exact.
 */
object ViewportAnimation {
    fun interpolate(from: CanvasViewport, to: CanvasViewport, t: Float): CanvasViewport {
        val f = t.coerceIn(0f, 1f)
        if (f <= 0f) return from
        if (f >= 1f) return to
        val fromZoom = if (abs(from.zoom) < 1e-4f) 1f else from.zoom
        val toZoom = if (abs(to.zoom) < 1e-4f) 1f else to.zoom
        val zoom = fromZoom * (toZoom / fromZoom).pow(f)
        // Linear progress in zoom space doubles as the pan weight.
        val weight = if (abs(toZoom - fromZoom) > 1e-6f) {
            ((zoom - fromZoom) / (toZoom - fromZoom)).coerceIn(0f, 1f)
        } else f
        fun mix(a: Float, b: Float): Float = a + (b - a) * weight
        return CanvasViewport(
            panX = mix(from.panX, to.panX),
            panY = mix(from.panY, to.panY),
            zoom = zoom,
            rotation = from.rotation + (to.rotation - from.rotation) * f
        )
    }

    fun same(a: CanvasViewport, b: CanvasViewport): Boolean =
        abs(a.panX - b.panX) < 1e-4f &&
            abs(a.panY - b.panY) < 1e-4f &&
            abs(a.zoom - b.zoom) < 1e-5f &&
            abs(a.rotation - b.rotation) < 1e-4f
}
