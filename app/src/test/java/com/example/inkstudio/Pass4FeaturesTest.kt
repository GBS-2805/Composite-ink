package com.example.inkstudio

import com.example.inkstudio.data.AppSettings
import com.example.inkstudio.data.AppSettingsStore
import com.example.inkstudio.engine.LayoutMath
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PinnedGuide
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.ToolId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Pass4FeaturesTest {

    @Test
    fun `computeSnap respects custom threshold and pinned guides`() {
        val board = Artboard(
            id = "ab1",
            name = "Main",
            x = 0f,
            y = 0f,
            width = 400f,
            height = 600f,
            pinnedGuides = listOf(
                PinnedGuide(id = "gv", isVertical = true, position = 120f),
                PinnedGuide(id = "gh", isVertical = false, position = 250f)
            )
        )
        // Within custom 12px threshold of vertical guide at 120 and horizontal guide at 250
        val snapped = VectorMath.computeSnap(
            targetX = 110f,
            targetY = 240f,
            targetW = 60f,
            targetH = 40f,
            otherNodes = emptyList(),
            artboard = board,
            tool = ToolId.SELECT,
            snapToGrid = false,
            snapToPixel = true,
            smartGuides = true,
            snapThreshold = 12f
        )
        assertEquals(120f, snapped.x, 0.5f)
        assertEquals(250f, snapped.y, 0.5f)
        assertTrue(snapped.guides.any { it.label?.startsWith("Pinned Guide") == true })

        // Outside tight 4px threshold — should NOT snap to the guide
        val notSnapped = VectorMath.computeSnap(
            targetX = 110f,
            targetY = 240f,
            targetW = 60f,
            targetH = 40f,
            otherNodes = emptyList(),
            artboard = board,
            tool = ToolId.SELECT,
            snapToGrid = false,
            snapToPixel = true,
            smartGuides = true,
            snapThreshold = 4f
        )
        assertEquals(110f, notSnapped.x, 0.5f)
        assertEquals(240f, notSnapped.y, 0.5f)
    }

    @Test
    fun `computeSpacingMeasurements finds nearest sibling and artboard edges`() {
        val board = Artboard(id = "ab1", name = "Main", x = 0f, y = 0f, width = 400f, height = 600f)
        val leftSibling = SceneNode(
            id = "s1",
            name = "Left",
            type = NodeType.RECT,
            x = 20f,
            y = 100f,
            width = 60f,
            height = 80f,
            artboardId = "ab1"
        )
        val moving = SceneNode(
            id = "m1",
            name = "Moving",
            type = NodeType.RECT,
            x = 120f,
            y = 110f,
            width = 100f,
            height = 60f,
            artboardId = "ab1"
        )

        val measurements = LayoutMath.computeSpacingMeasurements(moving, board, listOf(leftSibling))
        val left = measurements.firstOrNull { it.id == "sp-left" }
        val right = measurements.firstOrNull { it.id == "sp-right" }
        val top = measurements.firstOrNull { it.id == "sp-top" }
        val bottom = measurements.firstOrNull { it.id == "sp-bottom" }

        assertNotNull(left)
        assertEquals(40f, left!!.distance, 0.1f) // 120 - (20 + 60)
        assertEquals(false, left.toArtboard)

        assertNotNull(right)
        assertEquals(180f, right!!.distance, 0.1f) // 400 - (120 + 100)
        assertEquals(true, right.toArtboard)

        assertNotNull(top)
        assertEquals(110f, top!!.distance, 0.1f)

        assertNotNull(bottom)
        assertEquals(430f, bottom!!.distance, 0.1f) // 600 - (110 + 60)
    }

    @Test
    fun `colorContrastRatio and wcagGrade match WCAG 2_1 thresholds`() {
        val bwRatio = LayoutMath.colorContrastRatio("#000000", "#FFFFFF")
        assertEquals(21f, bwRatio, 0.05f)
        assertEquals("AAA", LayoutMath.wcagGrade(bwRatio))
        assertEquals("21:1", LayoutMath.formatContrastRatio(bwRatio))

        val sameRatio = LayoutMath.colorContrastRatio("#777777", "#777777")
        assertEquals(1f, sameRatio, 0.01f)
        assertEquals("Fail", LayoutMath.wcagGrade(sameRatio))

        assertEquals("#FFFFFF", LayoutMath.normalizeHex6("#fff"))
        assertEquals("#112233", LayoutMath.normalizeHex6("#FF112233"))
        assertNull(LayoutMath.normalizeHex6("not-a-color"))
    }

    @Test
    fun `poster aspect presets expose expected export dimensions`() {
        assertEquals(1080, LayoutMath.PosterAspect.PORTRAIT_4_5.width)
        assertEquals(1350, LayoutMath.PosterAspect.PORTRAIT_4_5.height)
        assertEquals(1080, LayoutMath.PosterAspect.SQUARE_1_1.width)
        assertEquals(1080, LayoutMath.PosterAspect.SQUARE_1_1.height)
        assertEquals(1080, LayoutMath.PosterAspect.STORY_9_16.width)
        assertEquals(1920, LayoutMath.PosterAspect.STORY_9_16.height)
        assertEquals(1920, LayoutMath.PosterAspect.WIDE_16_9.width)
        assertEquals(1080, LayoutMath.PosterAspect.WIDE_16_9.height)
        assertEquals(LayoutMath.PosterAspect.SQUARE_1_1, LayoutMath.PosterAspect.fromId("1:1"))
        assertEquals(LayoutMath.PosterAspect.PORTRAIT_4_5, LayoutMath.PosterAspect.fromId("unknown"))
    }

    @Test
    fun `AppSettingsStore round-trips snapThreshold gridOpacity and recentColors`() {
        val original = AppSettings(
            snapThreshold = 14f,
            gridOpacity = 0.65f,
            recentColors = listOf("#EB631B", "#2563EB", "#121211")
        )
        val encoded = AppSettingsStore.encode(original)
        val decoded = AppSettingsStore.decode(encoded)
        assertNotNull(decoded)
        assertEquals(14f, decoded!!.snapThreshold, 0.01f)
        assertEquals(0.65f, decoded.gridOpacity, 0.01f)
        assertEquals(listOf("#EB631B", "#2563EB", "#121211"), decoded.recentColors)
    }
}
