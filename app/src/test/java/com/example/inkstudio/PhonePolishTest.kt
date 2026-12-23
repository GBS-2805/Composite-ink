package com.example.inkstudio

import com.example.inkstudio.data.AppSettings
import com.example.inkstudio.data.AppSettingsStore
import com.example.inkstudio.engine.CanvasContrastMath
import com.example.inkstudio.engine.TypographyMath
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.canvas.CoachRect
import com.example.inkstudio.ui.canvas.NudgePadCorner
import com.example.inkstudio.ui.canvas.chooseNudgePadCorner
import com.example.inkstudio.ui.canvas.liveBlockScreenRects
import com.example.inkstudio.ui.canvas.nudgePadRectForCorner
import com.example.inkstudio.ui.sheets.SheetMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhonePolishTest {

    @Test
    fun googleFonts_expandedTo22AndSearchFiltersByQueryAndCategory() {
        assertEquals(22, TypographyMath.GOOGLE_FONTS.size)
        assertTrue(TypographyMath.isGoogleFont("Fraunces"))
        assertTrue(TypographyMath.isGoogleFont("IBM Plex Mono"))
        assertTrue(TypographyMath.isGoogleFont("DM Sans"))
        assertEquals("'Fraunces', Georgia, serif", TypographyMath.svgFontFamily("Fraunces"))
        assertEquals("'IBM Plex Mono', monospace", TypographyMath.svgFontFamily("IBM Plex Mono"))

        val monoSearch = TypographyMath.filterGoogleFonts("All", "plex")
        assertEquals(listOf("IBM Plex Mono"), monoSearch.map { it.id })

        val serifSearch = TypographyMath.filterGoogleFonts("Serif", "cormorant")
        assertEquals(listOf("Cormorant Garamond"), serifSearch.map { it.id })

        assertTrue(TypographyMath.filterGoogleFonts("Mono", "pacifico").isEmpty())
        assertTrue(TypographyMath.filterGoogleFonts("All", "zzzz-no-such-font").isEmpty())
    }

    @Test
    fun sheetMetrics_velocityFlingAndTapCycle() {
        assertEquals(92f, SheetMetrics.snapWithVelocity(50f, -900f), 0.001f)
        assertEquals(30f, SheetMetrics.snapWithVelocity(50f, 900f), 0.001f)
        assertEquals(50f, SheetMetrics.snapWithVelocity(50f, -120f), 0.001f)

        assertEquals(50f, SheetMetrics.nextDetent(30f), 0.001f)
        assertEquals(92f, SheetMetrics.nextDetent(50f), 0.001f)
        assertEquals(50f, SheetMetrics.nextDetent(92f), 0.001f)

        assertEquals("Peek", SheetMetrics.detentLabel(30f))
        assertEquals("Half", SheetMetrics.detentLabel(50f))
        assertEquals("Full", SheetMetrics.detentLabel(92f))
    }

    @Test
    fun canvasContrast_adjustsCreamTextOnLightCanvasAndPreservesDarkBackdrops() {
        val creamOnLight = CanvasContrastMath.resolveDisplayTextHex(
            textHex = "#F2EEE6",
            artboardBgHex = "#FFFFFF",
            themeDark = false
        )
        assertEquals("#18181B", creamOnLight)
        assertTrue(CanvasContrastMath.contrastRatio(creamOnLight, "#FFFFFF") >= 10.0)

        // Already readable dark text stays unchanged
        assertEquals(
            "#1E293B",
            CanvasContrastMath.resolveDisplayTextHex("#1E293B", "#FFFFFF", themeDark = false)
        )

        // Dark theme leaves cream text untouched
        assertEquals(
            "#F2EEE6",
            CanvasContrastMath.resolveDisplayTextHex("#F2EEE6", "#0E0E10", themeDark = true)
        )

        // Text sitting on a dark card/shape stays untouched even in light theme
        assertEquals(
            "#F2EEE6",
            CanvasContrastMath.resolveDisplayTextHex(
                textHex = "#F2EEE6",
                artboardBgHex = "#FFFFFF",
                themeDark = false,
                backdropHex = "#18181B"
            )
        )

        // Tinted low-contrast text darkens to a readable shade (not plain black)
        val paleAmber = CanvasContrastMath.resolveDisplayTextHex("#FDE68A", "#FFFFFF", themeDark = false)
        assertNotEquals("#FDE68A", paleAmber)
        assertTrue(CanvasContrastMath.contrastRatio(paleAmber, "#FFFFFF") >= 4.5)

        // Backdrop detection finds opaque shape behind text center
        val card = SceneNode(
            id = "bg", name = "Dark Card", type = NodeType.RECT, artboardId = "a",
            x = 0f, y = 0f, width = 200f, height = 100f,
            fill = FillValue(solidHex = "#111827")
        )
        val label = SceneNode(
            id = "txt", name = "Title", type = NodeType.TEXT, artboardId = "a",
            x = 20f, y = 20f, width = 120f, height = 40f,
            text = "Hello", textColorHex = "#F2EEE6"
        )
        assertEquals("#111827", CanvasContrastMath.backdropHexBehind(label, listOf(card, label)))
    }

    @Test
    fun nudgePadPlacement_dodgesLiveHtmlBlocks() {
        val w = 1080f
        val h = 2200f
        val padW = 480f
        val padH = 720f
        val bottomEndRect = nudgePadRectForCorner(
            NudgePadCorner.BOTTOM_END, w, h, padW, padH, sideMargin = 32f, topSafe = 300f, bottomSafe = 360f
        )

        assertEquals(
            NudgePadCorner.BOTTOM_END,
            chooseNudgePadCorner(w, h, padW, padH, 32f, 300f, 360f, emptyList())
        )

        // A live block covering the bottom-right corner forces the pad to BOTTOM_START.
        assertEquals(
            NudgePadCorner.BOTTOM_START,
            chooseNudgePadCorner(w, h, padW, padH, 32f, 300f, 360f, listOf(bottomEndRect))
        )

        // Covering both bottom corners forces the pad up to TOP_END.
        val bottomStartRect = nudgePadRectForCorner(
            NudgePadCorner.BOTTOM_START, w, h, padW, padH, sideMargin = 32f, topSafe = 300f, bottomSafe = 360f
        )
        assertEquals(
            NudgePadCorner.TOP_END,
            chooseNudgePadCorner(w, h, padW, padH, 32f, 300f, 360f, listOf(bottomEndRect, bottomStartRect))
        )

        // liveBlockScreenRects skips hidden and non-HTML layers.
        val live = SceneNode(
            id = "b1", name = "Live", type = NodeType.COMPONENT, artboardId = "a",
            x = 10f, y = 20f, width = 200f, height = 100f, htmlBlockId = "hero_1", visible = true
        )
        val hiddenLive = live.copy(id = "b2", visible = false)
        val normalRect = live.copy(id = "r1", htmlBlockId = null)
        val rects = liveBlockScreenRects(
            nodes = listOf(live, hiddenLive, normalRect),
            artboardId = "a",
            boardX = 0f, boardY = 0f, boardW = 390f, boardH = 844f,
            panX = 0f, panY = 0f, zoom = 1f, canvasW = 400f, canvasH = 850f
        )
        assertEquals(1, rects.size)
        assertTrue(rects.first().width > 200f)
        assertEquals(CoachRect(0f, 0f, 10f, 10f).width, 10f, 0.001f)
    }

    @Test
    fun appSettings_persistsCompactToolStripFlag() {
        val encoded = AppSettingsStore.encode(AppSettings(compactToolStrip = true))
        val decoded = AppSettingsStore.decode(encoded)
        assertEquals(true, decoded?.compactToolStrip)
    }
}
