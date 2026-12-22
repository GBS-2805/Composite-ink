package com.example.inkstudio.engine

import java.util.Locale

/**
 * Pure-JVM typography helpers and scale presets shared by canvas rendering,
 * SVG export, the text inspector, and unit tests.
 */
object TypographyMath {

    val FONT_FAMILIES = listOf("Sans", "Serif", "Mono", "Cursive")
    val FONT_WEIGHTS = listOf(400, 500, 600, 700)

    enum class TypePreset(
        val id: String,
        val label: String,
        val fontSize: Float,
        val fontWeight: Int,
        val lineHeightMultiplier: Float,
        val letterSpacingEm: Float,
        val textTransform: String
    ) {
        DISPLAY("display", "Display", 42f, 700, 1.05f, -0.03f, "none"),
        HEADING("heading", "Heading", 28f, 700, 1.15f, -0.02f, "none"),
        SUBHEAD("subhead", "Subhead", 18f, 600, 1.3f, 0f, "none"),
        BODY("body", "Body", 15f, 400, 1.45f, 0f, "none"),
        CAPTION("caption", "Caption", 12f, 500, 1.35f, 0.02f, "none"),
        LABEL("label", "Label", 11f, 700, 1.2f, 0.08f, "uppercase")
    }

    /** Transforms [raw] text according to [mode]: none, uppercase, lowercase, or title. */
    fun applyTransform(raw: String, mode: String): String = when (mode.lowercase(Locale.US)) {
        "uppercase" -> raw.uppercase(Locale.US)
        "lowercase" -> raw.lowercase(Locale.US)
        "title" -> Regex("\\S+").replace(raw) { match ->
            match.value.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
            }
        }
        else -> raw
    }

    /**
     * Resolves letter spacing in world pixels. A value of 0 keeps the canvas auto-tracking
     * rule (0.08em for small text < 16px, -0.025em for display text >= 16px).
     */
    fun effectiveLetterSpacingPx(fontSize: Float, letterSpacingEm: Float): Float {
        val fs = fontSize.coerceIn(10f, 96f)
        return if (letterSpacingEm != 0f) {
            fs * letterSpacingEm.coerceIn(-0.15f, 0.5f)
        } else {
            if (fs < 16f) fs * 0.08f else -fs * 0.025f
        }
    }

    /** Resolves line height in world pixels, clamped to a readable range. */
    fun effectiveLineHeightPx(fontSize: Float, multiplier: Float): Float {
        val fs = fontSize.coerceIn(10f, 96f)
        val clamped = multiplier.coerceIn(0.85f, 2.6f)
        return fs * clamped
    }

    /** Maps textAlign string to an SVG text-anchor attribute value. */
    fun svgTextAnchor(textAlign: String): String = when (textAlign.lowercase(Locale.US)) {
        "center" -> "middle"
        "right" -> "end"
        else -> "start"
    }
}
