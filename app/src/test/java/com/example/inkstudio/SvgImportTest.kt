package com.example.inkstudio

import com.example.inkstudio.data.SvgImport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SvgImportTest {

    @Test
    fun acceptsSvgText() {
        assertTrue(SvgImport.looksLikeSvg("<svg xmlns=\"http://www.w3.org/2000/svg\"></svg>"))
        assertTrue(SvgImport.looksLikeSvg("  <svg viewBox=\"0 0 10 10\"><rect/></svg>"))
        assertFalse(SvgImport.looksLikeSvg("not an svg"))
        assertFalse(SvgImport.looksLikeSvg(""))
    }

    @Test
    fun acceptsSvgMime() {
        assertTrue(SvgImport.isSvgMime("image/svg+xml"))
        assertTrue(SvgImport.isSvgMime("IMAGE/SVG+XML"))
        assertFalse(SvgImport.isSvgMime("image/png"))
        assertFalse(SvgImport.isSvgMime(null))
    }

    @Test
    fun centersSvgInActiveArtboard() {
        val shift = SvgImport.centerShift(
            left = 0f,
            top = 0f,
            right = 100f,
            bottom = 50f,
            artboardX = 390f,
            artboardY = 0f,
            artboardWidth = 390f,
            artboardHeight = 700f
        )
        assertEquals(535f, shift.dx, 0.01f)
        assertEquals(325f, shift.dy, 0.01f)
    }
}
