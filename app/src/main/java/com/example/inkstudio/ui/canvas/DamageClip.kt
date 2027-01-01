package com.example.inkstudio.ui.canvas

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import com.example.inkstudio.engine.DirtyRect

/**
 * Turns merged dirty rectangles into a canvas clip (ThorVG idea 16: expose the
 * merged list so a host can redraw only those rectangles).
 *
 * The live canvas uses [pathFor] through DamageCanvas. An empty list, a full
 * target or no visible rectangle means "no clip"; the caller draws everything.
 */
object DamageClip {

    /** Clamped, non-empty damage rectangles in target pixels. */
    fun rects(damage: List<DirtyRect>, width: Float, height: Float): List<Rect> {
        if (width <= 0f || height <= 0f) return emptyList()
        val out = ArrayList<Rect>(damage.size)
        damage.forEach { r ->
            val l = r.x.toFloat().coerceIn(0f, width)
            val t = r.y.toFloat().coerceIn(0f, height)
            val rt = r.right.toFloat().coerceIn(0f, width)
            val b = r.bottom.toFloat().coerceIn(0f, height)
            if (rt > l && b > t) out.add(Rect(l, t, rt, b))
        }
        return out
    }

    /** True when the damage covers the whole target. */
    fun isFull(damage: List<DirtyRect>, width: Float, height: Float): Boolean {
        if (width <= 0f || height <= 0f) return true
        if (damage.isEmpty()) return true
        return damage.any { r -> r.x <= 0 && r.y <= 0 && r.right >= width && r.bottom >= height }
    }

    /** Clip path for the damage, or null when the whole target must be drawn. */
    fun pathFor(damage: List<DirtyRect>, width: Float, height: Float): Path? {
        if (isFull(damage, width, height)) return null
        val visible = rects(damage, width, height)
        if (visible.isEmpty()) return null
        return Path().apply {
            visible.forEach { addRect(it) }
        }
    }

    /** Clips [canvas] to the merged damage. Returns false when no clip was applied. */
    fun apply(canvas: Canvas, damage: List<DirtyRect>, width: Float, height: Float): Boolean {
        val path = pathFor(damage, width, height) ?: return false
        canvas.clipPath(path, ClipOp.Intersect)
        return true
    }
}
