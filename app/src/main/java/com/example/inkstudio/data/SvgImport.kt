package com.example.inkstudio.data

/** Small checks used by the SVG file picker before the XML parser runs. */
object SvgImport {
    data class Shift(val dx: Float, val dy: Float)

    fun isSvgMime(mime: String?): Boolean =
        mime?.lowercase() in setOf("image/svg+xml", "text/xml", "application/xml")

    fun looksLikeSvg(text: String): Boolean {
        val trimmed = text.trimStart()
        return trimmed.startsWith("<svg", ignoreCase = true) ||
            trimmed.contains("<svg", ignoreCase = true)
    }

    /** Moves an imported SVG's bounds to the centre of the active artboard. */
    fun centerShift(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        artboardX: Float,
        artboardY: Float,
        artboardWidth: Float,
        artboardHeight: Float
    ): Shift {
        val centerX = (left + right) / 2f
        val centerY = (top + bottom) / 2f
        return Shift(
            dx = artboardX + artboardWidth / 2f - centerX,
            dy = artboardY + artboardHeight / 2f - centerY
        )
    }
}
