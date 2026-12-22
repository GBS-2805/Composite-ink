package com.example.inkstudio

import com.example.inkstudio.ui.components.ToolWordLut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

/** S15 / D10 tool-word field: grey at rest, Neon LUT only inside the touch disc. */
class ToolWordLutTest {
    private val w = 96
    private val h = 48

    private fun field(): ByteArray = ByteArray(w * h) { i ->
        val x = i % w
        val y = i / w
        val dx = abs(x - w / 2)
        val dy = abs(y - h / 2)
        when {
            dx <= 18 && dy <= 7 -> 215
            dx <= 28 && dy <= 14 -> 110
            dx <= 36 && dy <= 20 -> 55
            else -> 0
        }.toByte()
    }

    @Test
    fun restPixelsAreGreyAndShowNoLutColor() {
        for (dark in listOf(true, false)) {
            val pixels = ToolWordLut.restPixels(field(), dark)
            val grey = ToolWordLut.restRgb(dark)
            var visible = 0
            for (p in pixels) {
                val a = (p ushr 24) and 0xFF
                if (a == 0) continue
                visible += 1
                assertEquals(grey[0], (p ushr 16) and 0xFF)
                assertEquals(grey[1], (p ushr 8) and 0xFF)
                assertEquals(grey[2], p and 0xFF)
            }
            assertTrue("$dark rest field must show grey pixels", visible > 0)
            assertEquals("$dark rest field must show no LUT color", 0, ToolWordLut.coloredCount(pixels))
        }
    }

    @Test
    fun touchRevealsLutOnlyInsideDisc() {
        val base = field()
        val dark = true
        val rest = ToolWordLut.restPixels(base, dark)
        val radius = 14f
        val cx = w * 0.72f
        val cy = h * 0.34f
        val heated = ToolWordLut.renderPixels(base, w, h, cx, cy, radius, 62f, 50f, 50f, dark)
        var coloredIn = 0
        var coloredOut = 0
        var changedOut = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val i = y * w + x
                val p = heated[i]
                val dist = hypot(x - cx, y - cy)
                if (ToolWordLut.isColoredPixel(p)) {
                    if (dist <= radius + 1.5f) coloredIn += 1 else coloredOut += 1
                }
                if (dist > radius + 1.5f && p != rest[i]) changedOut += 1
            }
        }
        assertTrue("touch disc must show LUT color, got $coloredIn", coloredIn > 0)
        assertEquals("no LUT color may appear outside the disc", 0, coloredOut)
        assertEquals("grey pixels outside the disc must stay unchanged", 0, changedOut)
    }

    @Test
    fun centreRevealBeatsOffCentreAndReleaseCoolsToGrey() {
        val base = field()
        val dark = false
        val off = ToolWordLut.renderPixels(base, w, h, w * 0.75f, h * 0.35f, 12f, 62f, 50f, 50f, dark)
        val full = ToolWordLut.renderPixels(base, w, h, w / 2f, h / 2f, 12f, 62f, 50f, 50f, dark)
        val offCount = ToolWordLut.coloredCount(off)
        val fullCount = ToolWordLut.coloredCount(full)
        assertTrue("partial reveal must show color, got $offCount", offCount > 0)
        assertTrue("centre reveal ($fullCount) must exceed partial ($offCount)", fullCount > offCount)

        val cooled = ToolWordLut.renderPixels(base, w, h, null, null, 12f, 62f, 50f, 50f, dark)
        assertArrayEquals(ToolWordLut.restPixels(base, dark), cooled)
        assertEquals(0, ToolWordLut.coloredCount(cooled))
    }

    @Test
    fun areaKnobWidensRevealAndDarkFieldStaysTransparent() {
        val base = field()
        val small = ToolWordLut.renderPixels(base, w, h, w / 2f, h / 2f, 10f, 62f, 50f, 0f, true)
        val large = ToolWordLut.renderPixels(base, w, h, w / 2f, h / 2f, 10f, 62f, 50f, 100f, true)
        assertTrue(ToolWordLut.coloredCount(small) > 0)
        assertTrue(
            "area=100 (${ToolWordLut.coloredCount(large)}) must reveal at least area=0 (${ToolWordLut.coloredCount(small)})",
            ToolWordLut.coloredCount(large) >= ToolWordLut.coloredCount(small)
        )
        val empty = ByteArray(w * h)
        assertTrue(ToolWordLut.restPixels(empty, true).all { ((it ushr 24) and 0xFF) == 0 })
    }

    @Test
    fun restGreyMeetsContrastOnToolSurfaces() {
        val dark = ToolWordLut.restRgb(true)
        val light = ToolWordLut.restRgb(false)
        val darkCompact = intArrayOf(0x21, 0x21, 0x25)
        val darkThumb = intArrayOf(0x17, 0x18, 0x1B)
        val lightSurface = intArrayOf(255, 255, 255)
        assertTrue(
            "dark compact grey contrast is %.2f:1".format(ToolWordLut.contrastRatio(dark, darkCompact)),
            ToolWordLut.contrastRatio(dark, darkCompact) >= 4.5
        )
        assertTrue(
            "dark thumb-bar grey contrast is %.2f:1".format(ToolWordLut.contrastRatio(dark, darkThumb)),
            ToolWordLut.contrastRatio(dark, darkThumb) >= 4.5
        )
        assertTrue(
            "light surface grey contrast is %.2f:1".format(ToolWordLut.contrastRatio(light, lightSurface)),
            ToolWordLut.contrastRatio(light, lightSurface) >= 4.5
        )
    }
}
