package com.example.inkstudio

import com.example.inkstudio.engine.TypographyMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleFontsTest {

    @Test
    fun googleFontsCatalog_containsBundledFamiliesAndFiltersByCategory() {
        assertTrue(TypographyMath.GOOGLE_FONTS.size >= 10)
        assertEquals(TypographyMath.GOOGLE_FONTS.size, TypographyMath.filterGoogleFonts("All").size)

        val serifs = TypographyMath.filterGoogleFonts("Serif").map { it.id }
        assertTrue(serifs.contains("Playfair Display"))
        assertTrue(serifs.contains("Lora"))

        val display = TypographyMath.filterGoogleFonts("Display").map { it.id }
        assertTrue(display.contains("Space Grotesk"))
        assertTrue(display.contains("Outfit"))
        assertTrue(display.contains("Pacifico"))

        val monos = TypographyMath.filterGoogleFonts("Mono").map { it.id }
        assertTrue(monos.contains("JetBrains Mono"))
        assertTrue(monos.contains("Roboto Mono"))

        assertTrue(TypographyMath.isGoogleFont("Inter"))
        assertTrue(TypographyMath.isGoogleFont("playfair display"))
        assertFalse(TypographyMath.isGoogleFont("Sans"))
    }

    @Test
    fun svgFontFamily_preservesGoogleFontStacksAndClassicFallbacks() {
        assertEquals("'Playfair Display', Georgia, serif", TypographyMath.svgFontFamily("Playfair Display"))
        assertEquals("'Pacifico', cursive", TypographyMath.svgFontFamily("Pacifico"))
        assertEquals("'JetBrains Mono', monospace", TypographyMath.svgFontFamily("JetBrains Mono"))
        assertEquals("Serif, serif", TypographyMath.svgFontFamily("Serif"))
        assertEquals("Sans, sans-serif", TypographyMath.svgFontFamily("Sans"))
        assertEquals("Playfair", TypographyMath.displayName("Playfair Display"))
    }
}
