package com.example.inkstudio.ui.theme

import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode

/**
 * Turns one dotted brand icon into a normal editable vector layer.
 *
 * The layer is a single PATH: every dot is one round contour, the first contour
 * is [SceneNode.anchors] and the rest are [SceneNode.extraContours]. It draws,
 * exports and selects like any other path, so the dots stay editable in the app.
 */
object DottedVectors {
    private const val K = 0.5522847498f

    fun node(
        name: String,
        x: Float,
        y: Float,
        size: Float,
        colorHex: String,
        id: String
    ): SceneNode? {
        if (!DottedIcons.has(name)) return null
        val bits = DottedIcons.bits(name)
        val r = DottedIcons.DOT_R * size / DottedIcons.BOX
        val k = K * r
        val contours = ArrayList<List<PathAnchor>>()
        for (row in 0 until DottedIcons.GRID) {
            for (col in 0 until DottedIcons.GRID) {
                val idx = row * DottedIcons.GRID + col
                val word = if (idx < 63) bits.getOrElse(0) { 0L } else bits.getOrElse(1) { 0L }
                val bit = if (idx < 63) idx else idx - 63
                if (((word ushr bit) and 1L) == 0L) continue
                val cx = (DottedIcons.ORIGIN + col * DottedIcons.PITCH) * size / DottedIcons.BOX
                val cy = (DottedIcons.ORIGIN + row * DottedIcons.PITCH) * size / DottedIcons.BOX
                val tag = "d${contours.size}"
                contours += listOf(
                    PathAnchor("${tag}r", cx + r, cy, cx + r, cy - k, cx + r, cy + k, AnchorMode.CORNER),
                    PathAnchor("${tag}b", cx, cy + r, cx + k, cy + r, cx - k, cy + r, AnchorMode.CORNER),
                    PathAnchor("${tag}l", cx - r, cy, cx - r, cy + k, cx - r, cy - k, AnchorMode.CORNER),
                    PathAnchor("${tag}t", cx, cy - r, cx - k, cy - r, cx + k, cy - r, AnchorMode.CORNER)
                )
            }
        }
        if (contours.isEmpty()) return null
        return SceneNode(
            id = id,
            name = "Icon · $name",
            type = NodeType.PATH,
            x = x,
            y = y,
            width = size,
            height = size,
            fill = FillValue(colorHex),
            strokeWidth = 0f,
            closed = true,
            anchors = contours.first(),
            extraContours = contours.drop(1),
            evenOddFill = true
        )
    }
}
