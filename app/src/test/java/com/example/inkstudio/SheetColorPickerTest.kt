package com.example.inkstudio

import com.example.inkstudio.ui.sheets.PickerCmyk
import com.example.inkstudio.ui.sheets.PickerRgb
import com.example.inkstudio.ui.sheets.pickerCmyk
import com.example.inkstudio.ui.sheets.pickerHexFromRgb
import com.example.inkstudio.ui.sheets.pickerHsv
import com.example.inkstudio.ui.sheets.pickerHsvToArgb
import com.example.inkstudio.ui.sheets.pickerRgbFromCmyk
import com.example.inkstudio.ui.sheets.pickerRgbFromHex
import com.example.inkstudio.ui.sheets.pickerRgbFromHsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetColorPickerTest {

    @Test
    fun hexParsesWithAndWithoutHashAndShortForm() {
        assertEquals(PickerRgb(24, 24, 27), pickerRgbFromHex("#18181B"))
        assertEquals(PickerRgb(24, 24, 27), pickerRgbFromHex("18181b"))
        assertEquals(PickerRgb(235, 99, 27), pickerRgbFromHex("  #EB631B "))
        assertEquals(PickerRgb(255, 255, 255), pickerRgbFromHex("#fff"))
        assertEquals(PickerRgb(0, 0, 0), pickerRgbFromHex("#000"))
    }

    @Test
    fun hexRejectsBadInput() {
        assertNull(pickerRgbFromHex(""))
        assertNull(pickerRgbFromHex("#12345"))
        assertNull(pickerRgbFromHex("#1234567"))
        assertNull(pickerRgbFromHex("#GGGGGG"))
        assertNull(pickerRgbFromHex("rgb(1,2,3)"))
    }

    @Test
    fun rgbToHexIsUpperAndPadded() {
        assertEquals("#18181B", pickerHexFromRgb(PickerRgb(24, 24, 27)))
        assertEquals("#000000", pickerHexFromRgb(PickerRgb(0, 0, 0)))
        assertEquals("#FFFFFF", pickerHexFromRgb(PickerRgb(255, 255, 255)))
        assertEquals("#EB631B", pickerHexFromRgb(PickerRgb(235, 99, 27)))
        // Out-of-range channels are clamped.
        assertEquals("#FF0080", pickerHexFromRgb(PickerRgb(300, -4, 128)))
    }

    @Test
    fun rgbToCmykKnownValues() {
        assertEquals(PickerCmyk(0, 0, 0, 0), pickerCmyk(PickerRgb(255, 255, 255)))
        assertEquals(PickerCmyk(0, 0, 0, 100), pickerCmyk(PickerRgb(0, 0, 0)))
        assertEquals(PickerCmyk(0, 100, 100, 0), pickerCmyk(PickerRgb(255, 0, 0)))
        assertEquals(PickerCmyk(100, 0, 100, 0), pickerCmyk(PickerRgb(0, 255, 0)))
        assertEquals(PickerCmyk(100, 100, 0, 0), pickerCmyk(PickerRgb(0, 0, 255)))
        assertEquals(PickerCmyk(11, 11, 0, 89), pickerCmyk(PickerRgb(24, 24, 27)))
        assertEquals(PickerCmyk(0, 58, 89, 8), pickerCmyk(PickerRgb(235, 99, 27)))
    }

    @Test
    fun cmykToRgbKnownValues() {
        assertEquals(PickerRgb(255, 255, 255), pickerRgbFromCmyk(PickerCmyk(0, 0, 0, 0)))
        assertEquals(PickerRgb(0, 0, 0), pickerRgbFromCmyk(PickerCmyk(0, 0, 0, 100)))
        assertEquals(PickerRgb(255, 0, 0), pickerRgbFromCmyk(PickerCmyk(0, 100, 100, 0)))
        assertEquals(PickerRgb(0, 0, 255), pickerRgbFromCmyk(PickerCmyk(100, 100, 0, 0)))
        // Values outside 0..100 are clamped, not wrapped.
        assertEquals(PickerRgb(255, 255, 255), pickerRgbFromCmyk(PickerCmyk(-10, 0, 0, 0)))
        assertEquals(PickerRgb(0, 0, 0), pickerRgbFromCmyk(PickerCmyk(0, 0, 0, 140)))
    }

    @Test
    fun rgbCmykRoundTripStaysWithinTwoSteps() {
        val samples = listOf(
            PickerRgb(24, 24, 27), PickerRgb(235, 99, 27), PickerRgb(201, 166, 232),
            PickerRgb(99, 139, 255), PickerRgb(245, 158, 11), PickerRgb(244, 63, 94),
            PickerRgb(16, 185, 129), PickerRgb(6, 182, 212), PickerRgb(139, 92, 246),
            PickerRgb(236, 72, 153), PickerRgb(148, 163, 184), PickerRgb(128, 128, 128)
        )
        for (rgb in samples) {
            val back = pickerRgbFromCmyk(pickerCmyk(rgb))
            assertTrue("r $rgb -> $back", kotlin.math.abs(rgb.r - back.r) <= 2)
            assertTrue("g $rgb -> $back", kotlin.math.abs(rgb.g - back.g) <= 2)
            assertTrue("b $rgb -> $back", kotlin.math.abs(rgb.b - back.b) <= 2)
        }
    }

    @Test
    fun hsvKnownValues() {
        val red = pickerHsv(PickerRgb(255, 0, 0))
        assertEquals(0f, red.first, 0.01f)
        assertEquals(1f, red.second, 0.01f)
        assertEquals(1f, red.third, 0.01f)

        val green = pickerHsv(PickerRgb(0, 255, 0))
        assertEquals(120f, green.first, 0.01f)

        val blue = pickerHsv(PickerRgb(0, 0, 255))
        assertEquals(240f, blue.first, 0.01f)

        val gray = pickerHsv(PickerRgb(128, 128, 128))
        assertEquals(0f, gray.second, 0.01f)

        val ink = pickerHsv(PickerRgb(24, 24, 27))
        assertEquals(240f, ink.first, 0.5f)
        assertEquals(0.111f, ink.second, 0.005f)
        assertEquals(0.106f, ink.third, 0.005f)
    }

    @Test
    fun hsvToRgbKnownValuesAndRoundTrip() {
        assertEquals(PickerRgb(255, 0, 0), pickerRgbFromHsv(0f, 1f, 1f))
        assertEquals(PickerRgb(0, 255, 0), pickerRgbFromHsv(120f, 1f, 1f))
        assertEquals(PickerRgb(0, 0, 255), pickerRgbFromHsv(240f, 1f, 1f))
        assertEquals(PickerRgb(255, 255, 255), pickerRgbFromHsv(0f, 0f, 1f))
        assertEquals(PickerRgb(0, 0, 0), pickerRgbFromHsv(0f, 1f, 0f))
        // Hue wraps around 360.
        assertEquals(pickerRgbFromHsv(10f, 0.8f, 0.9f), pickerRgbFromHsv(370f, 0.8f, 0.9f))
        assertEquals(pickerRgbFromHsv(10f, 0.8f, 0.9f), pickerRgbFromHsv(-350f, 0.8f, 0.9f))

        for (rgb in listOf(PickerRgb(24, 24, 27), PickerRgb(235, 99, 27), PickerRgb(99, 139, 255))) {
            val (h, s, v) = pickerHsv(rgb)
            val back = pickerRgbFromHsv(h, s, v)
            assertTrue("r $rgb -> $back", kotlin.math.abs(rgb.r - back.r) <= 1)
            assertTrue("g $rgb -> $back", kotlin.math.abs(rgb.g - back.g) <= 1)
            assertTrue("b $rgb -> $back", kotlin.math.abs(rgb.b - back.b) <= 1)
        }
    }

    @Test
    fun wheelPixelsAreOpaqueAndFullySaturated() {
        assertEquals(0xFFFF0000.toInt(), pickerHsvToArgb(0f, 1f, 1f))
        assertEquals(0xFF00FF00.toInt(), pickerHsvToArgb(120f, 1f, 1f))
        assertEquals(0xFF0000FF.toInt(), pickerHsvToArgb(240f, 1f, 1f))
        // Centre of the wheel (saturation 0) is white.
        assertEquals(0xFFFFFFFF.toInt(), pickerHsvToArgb(200f, 0f, 1f))
    }
}
