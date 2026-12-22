package com.example.inkstudio

import androidx.compose.ui.graphics.Color
import com.example.inkstudio.ui.components.wheelCaptionBg
import com.example.inkstudio.ui.components.wheelCaptionColor
import com.example.inkstudio.ui.sheets.PC
import com.example.inkstudio.ui.sheets.setWebPanelTabsDark
import com.example.inkstudio.ui.sheets.webSheetPalette
import com.example.inkstudio.ui.sheets.webTwPalette
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Phone chrome text/background pairs meet >= 4.5:1 on both themes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChromeContrastTest {
    private fun relLum(c: Color): Double {
        fun channel(v: Float): Double {
            val s = v.toDouble()
            return if (s <= 0.04045) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }

    private fun ratio(fg: Color, bg: Color): Double {
        val a = relLum(fg)
        val b = relLum(bg)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    private fun check(label: String, fg: Color, bg: Color) {
        val r = ratio(fg, bg)
        assertTrue("$label contrast is %.2f:1, expected at least 4.5:1".format(r), r >= 4.5)
    }

    @Test
    fun sheetPalettePairsMeetFourPointFive() {
        for (dark in listOf(true, false)) {
            val p = webSheetPalette(dark)
            val mode = if (dark) "dark" else "light"
            check("$mode sheet ink/bg", p.ink, p.bg)
            check("$mode sheet muted/bg", p.muted, p.bg)
            check("$mode sheet ink/surface", p.ink, p.surface)
            check("$mode sheet muted/surface", p.muted, p.surface)
            check("$mode sheet lavInk/lav", p.lavInk, p.lav)
        }
    }

    @Test
    fun twPalettePairsMeetFourPointFive() {
        for (dark in listOf(true, false)) {
            val p = webTwPalette(dark)
            val mode = if (dark) "dark" else "light"
            for ((bgName, bg) in listOf("surface" to p.surface, "surface2" to p.surface2)) {
                check("$mode tw ink/$bgName", p.ink, bg)
                check("$mode tw ink2/$bgName", p.ink2, bg)
                check("$mode tw muted/$bgName", p.muted, bg)
            }
            check("$mode tw accentInk/accent", p.accentInk, p.accent)
        }
    }

    @Test
    fun panelPalettePairsMeetFourPointFive() {
        for (dark in listOf(true, false)) {
            setWebPanelTabsDark(dark)
            val mode = if (dark) "dark" else "light"
            check("$mode panel muted/bg", PC.muted, PC.bg)
            check("$mode panel muted/surface", PC.muted, PC.surface)
            check("$mode panel muted/surface2", PC.muted, PC.surface2)
            check("$mode panel ink/bg", PC.ink, PC.bg)
            check("$mode panel ink/surface2", PC.ink, PC.surface2)
        }
    }

    @Test
    fun wheelCaptionsMeetFourPointFiveOnBothThemes() {
        for (dark in listOf(true, false)) {
            val mode = if (dark) "dark" else "light"
            check("$mode wheel caption", wheelCaptionColor(dark), wheelCaptionBg(dark))
        }
    }
}
