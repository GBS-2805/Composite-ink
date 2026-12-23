package com.example.inkstudio.engine

import java.util.Locale

/**
 * Pure-JVM typography helpers, Google Fonts catalog, and scale presets shared by
 * canvas rendering, SVG export, the text inspector, and unit tests.
 */
object TypographyMath {

    data class FontOption(
        val id: String,
        val label: String,
        val category: String,
        val cssStack: String,
        val isGoogleFont: Boolean = false
    )

    val FONT_FAMILIES = listOf("Sans", "Serif", "Mono", "Cursive")
    val FONT_WEIGHTS = listOf(400, 500, 600, 700)
    val GOOGLE_FONT_CATEGORIES = listOf("All", "Sans", "Serif", "Display", "Mono")

    /** Bundled Google Fonts (installed via font-util into res/font/). */
    val GOOGLE_FONTS: List<FontOption> = listOf(
        FontOption("Plus Jakarta Sans", "Jakarta Sans", "Sans", "'Plus Jakarta Sans', sans-serif", isGoogleFont = true),
        FontOption("Inter", "Inter", "Sans", "'Inter', sans-serif", isGoogleFont = true),
        FontOption("Roboto", "Roboto", "Sans", "'Roboto', sans-serif", isGoogleFont = true),
        FontOption("Open Sans", "Open Sans", "Sans", "'Open Sans', sans-serif", isGoogleFont = true),
        FontOption("DM Sans", "DM Sans", "Sans", "'DM Sans', sans-serif", isGoogleFont = true),
        FontOption("Poppins", "Poppins", "Sans", "'Poppins', sans-serif", isGoogleFont = true),
        FontOption("Manrope", "Manrope", "Sans", "'Manrope', sans-serif", isGoogleFont = true),
        FontOption("Montserrat", "Montserrat", "Sans", "'Montserrat', sans-serif", isGoogleFont = true),
        FontOption("Space Grotesk", "Space Grotesk", "Display", "'Space Grotesk', sans-serif", isGoogleFont = true),
        FontOption("Outfit", "Outfit", "Display", "'Outfit', sans-serif", isGoogleFont = true),
        FontOption("Bebas Neue", "Bebas Neue", "Display", "'Bebas Neue', sans-serif", isGoogleFont = true),
        FontOption("Syne", "Syne", "Display", "'Syne', sans-serif", isGoogleFont = true),
        FontOption("Righteous", "Righteous", "Display", "'Righteous', sans-serif", isGoogleFont = true),
        FontOption("Pacifico", "Pacifico", "Display", "'Pacifico', cursive", isGoogleFont = true),
        FontOption("Playfair Display", "Playfair", "Serif", "'Playfair Display', Georgia, serif", isGoogleFont = true),
        FontOption("Lora", "Lora", "Serif", "'Lora', Georgia, serif", isGoogleFont = true),
        FontOption("Merriweather", "Merriweather", "Serif", "'Merriweather', Georgia, serif", isGoogleFont = true),
        FontOption("Fraunces", "Fraunces", "Serif", "'Fraunces', Georgia, serif", isGoogleFont = true),
        FontOption("Cormorant Garamond", "Cormorant", "Serif", "'Cormorant Garamond', Georgia, serif", isGoogleFont = true),
        FontOption("JetBrains Mono", "JetBrains Mono", "Mono", "'JetBrains Mono', monospace", isGoogleFont = true),
        FontOption("Roboto Mono", "Roboto Mono", "Mono", "'Roboto Mono', monospace", isGoogleFont = true),
        FontOption("IBM Plex Mono", "IBM Plex Mono", "Mono", "'IBM Plex Mono', monospace", isGoogleFont = true)
    )

    val ALL_FONTS: List<FontOption> = listOf(
        FontOption("Sans", "Sans", "Sans", "Sans, sans-serif"),
        FontOption("Serif", "Serif", "Serif", "Serif, serif"),
        FontOption("Mono", "Mono", "Mono", "Mono, monospace"),
        FontOption("Cursive", "Cursive", "Display", "Cursive, cursive")
    ) + GOOGLE_FONTS

    fun filterGoogleFonts(category: String, query: String = ""): List<FontOption> {
        val byCat = if (category.isBlank() || category.equals("All", ignoreCase = true)) {
            GOOGLE_FONTS
        } else {
            GOOGLE_FONTS.filter { it.category.equals(category, ignoreCase = true) }
        }
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) return byCat
        return byCat.filter {
            it.id.lowercase(Locale.US).contains(q) ||
                it.label.lowercase(Locale.US).contains(q) ||
                it.category.lowercase(Locale.US).contains(q)
        }
    }

    fun isGoogleFont(familyId: String): Boolean =
        GOOGLE_FONTS.any { it.id.equals(familyId, ignoreCase = true) }

    fun displayName(familyId: String): String =
        ALL_FONTS.firstOrNull { it.id.equals(familyId, ignoreCase = true) }?.label ?: familyId

    fun svgFontFamily(value: String): String {
        ALL_FONTS.firstOrNull { it.id.equals(value, ignoreCase = true) }?.let { return it.cssStack }
        return when (value) {
            "Serif" -> "Serif, serif"
            "Mono", "Monospace" -> "Mono, monospace"
            "Cursive" -> "Cursive, cursive"
            "Default" -> "Default, sans-serif"
            else -> "Sans, sans-serif"
        }
    }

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
