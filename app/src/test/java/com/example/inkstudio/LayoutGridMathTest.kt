package com.example.inkstudio

import com.example.inkstudio.engine.LayoutGridMath
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.LayoutGrid
import com.example.inkstudio.model.LayoutGridType
import com.example.inkstudio.model.PinnedGuide
import com.example.inkstudio.model.ToolId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutGridMathTest {

    private fun cols(
        id: String = "lg",
        margins: Float = 20f,
        columns: Int = 4,
        gutter: Float = 20f,
        visible: Boolean = true
    ) = LayoutGrid(
        id = id,
        type = LayoutGridType.COLUMNS,
        visible = visible,
        columns = columns,
        gutter = gutter,
        marginTop = margins,
        marginRight = margins,
        marginBottom = margins,
        marginLeft = margins
    )

    @Test
    fun columnsRespectMarginsAndGutter() {
        val g = LayoutGridMath.geometry(400f, 400f, cols())
        // content = 400 - 20 - 20 = 360; gutters = 3 * 20 = 60; column = 300 / 4 = 75
        assertEquals(listOf(20f to 95f, 115f to 190f, 210f to 285f, 305f to 380f), g.columns.map { it.start to it.end })
        assertEquals(listOf(20f, 95f, 115f, 190f, 210f, 285f, 305f, 380f), g.verticalLines)
        assertTrue("columns grid has no horizontal lines", g.horizontalLines.isEmpty())
        assertEquals(listOf(20f to 380f), g.rows.map { it.start to it.end })
    }

    @Test
    fun modularGridAddsRowBands() {
        val g = LayoutGridMath.geometry(
            400f,
            800f,
            LayoutGrid(
                type = LayoutGridType.MODULAR,
                columns = 2,
                gutter = 20f,
                rows = 2,
                rowGutter = 20f,
                marginTop = 20f,
                marginRight = 20f,
                marginBottom = 20f,
                marginLeft = 20f
            )
        )
        assertEquals(listOf(20f to 190f, 210f to 380f), g.columns.map { it.start to it.end })
        assertEquals(listOf(20f to 390f, 410f to 780f), g.rows.map { it.start to it.end })
        assertEquals(listOf(20f, 190f, 210f, 380f), g.verticalLines)
        assertEquals(listOf(20f, 390f, 410f, 780f), g.horizontalLines)
    }

    @Test
    fun baselineGridSpacesLinesBetweenMargins() {
        val g = LayoutGridMath.geometry(
            400f,
            800f,
            LayoutGrid(
                type = LayoutGridType.BASELINE,
                baselineSpacing = 24f,
                baselineOffset = 0f,
                marginTop = 20f,
                marginBottom = 40f,
                marginLeft = 20f,
                marginRight = 20f
            )
        )
        // First line at 20, last at 20 + 30 * 24 = 740, next would be 764 > 760.
        assertEquals(31, g.horizontalLines.size)
        assertEquals(20f, g.horizontalLines.first(), 0.001f)
        assertEquals(740f, g.horizontalLines.last(), 0.001f)
        assertTrue("baseline grid has no vertical lines", g.verticalLines.isEmpty())
        assertEquals(listOf(20f to 380f), g.columns.map { it.start to it.end })
    }

    @Test
    fun percentUnitsScaleWithTheArtboard() {
        val grid = LayoutGrid(
            type = LayoutGridType.COLUMNS,
            columns = 2,
            gutter = 10f,
            marginTop = 10f,
            marginRight = 10f,
            marginBottom = 10f,
            marginLeft = 10f,
            usePercent = true
        )
        val g = LayoutGridMath.geometry(400f, 800f, grid)
        // Left/right margins 10% of 400 = 40; gutter 10% of 400 = 40; column = (320 - 40) / 2 = 140
        assertEquals(listOf(40f to 180f, 220f to 360f), g.columns.map { it.start to it.end })
        // Top/bottom margins 10% of 800 = 80
        assertEquals(listOf(80f to 720f), g.rows.map { it.start to it.end })

        val baseline = LayoutGrid(
            type = LayoutGridType.BASELINE,
            baselineSpacing = 5f,
            marginTop = 10f,
            marginBottom = 10f,
            marginLeft = 0f,
            marginRight = 0f,
            usePercent = true
        )
        val b = LayoutGridMath.geometry(400f, 800f, baseline)
        // Spacing 5% of 800 = 40; first line at 80; last at 720.
        assertEquals(80f, b.horizontalLines.first(), 0.001f)
        assertEquals(720f, b.horizontalLines.last(), 0.001f)
        assertEquals(17, b.horizontalLines.size)
    }

    @Test
    fun unitConversionKeepsTheSameLayout() {
        val pxGrid = cols(margins = 40f, columns = 2, gutter = 40f)
        val asPercent = LayoutGridMath.convertUnits(pxGrid, 400f, 800f, true)
        assertTrue(asPercent.usePercent)
        assertEquals(10f, asPercent.marginLeft, 0.001f)
        // 40px of the 800px height is 5%; the width-based fields are 10%.
        assertEquals(5f, asPercent.marginTop, 0.001f)
        assertEquals(10f, asPercent.gutter, 0.001f)

        val before = LayoutGridMath.geometry(400f, 800f, pxGrid)
        val during = LayoutGridMath.geometry(400f, 800f, asPercent)
        assertEquals(before.verticalLines, during.verticalLines)

        val back = LayoutGridMath.convertUnits(asPercent, 400f, 800f, false)
        assertFalse(back.usePercent)
        assertEquals(40f, back.marginLeft, 0.01f)
        assertEquals(40f, back.marginTop, 0.01f)
        assertEquals(40f, back.gutter, 0.01f)
    }

    @Test
    fun guideLinesMergeVisibleGridsAndSkipHiddenOnes() {
        val hidden = LayoutGrid(
            id = "hidden",
            type = LayoutGridType.MODULAR,
            visible = false,
            columns = 2,
            gutter = 20f,
            rows = 2,
            rowGutter = 20f,
            marginTop = 20f,
            marginRight = 20f,
            marginBottom = 20f,
            marginLeft = 20f
        )
        val baseline = LayoutGrid(
            id = "base",
            type = LayoutGridType.BASELINE,
            baselineSpacing = 100f,
            marginTop = 20f,
            marginBottom = 20f,
            marginLeft = 20f,
            marginRight = 20f
        )
        val lines = LayoutGridMath.guideLines(400f, 400f, listOf(cols(), hidden, baseline))
        val vertical = lines.filter { it.isVertical }.map { it.position }
        val horizontal = lines.filter { !it.isVertical }.map { it.position }
        assertEquals(listOf(20f, 95f, 115f, 190f, 210f, 285f, 305f, 380f), vertical)
        // Baseline lines at 20, 120, 220, 320. Hidden modular grid adds nothing.
        assertEquals(listOf(20f, 120f, 220f, 320f), horizontal)
    }

    @Test
    fun gapCheckReportsEvenAndUnevenSpacing() {
        assertTrue(LayoutGridMath.gapCheck(400f, 400f, cols()).even)

        // 401 - 40 margins = 361; (361 - 60) / 4 = 75.25 -> rounded widths 75, 76, 75, 75.
        val uneven = LayoutGridMath.gapCheck(401f, 400f, cols())
        assertFalse(uneven.even)
        assertTrue(uneven.message.contains("differ by 1px"))

        val baseline = LayoutGrid(
            type = LayoutGridType.BASELINE,
            baselineSpacing = 24f,
            marginTop = 20f,
            marginBottom = 40f,
            marginLeft = 0f,
            marginRight = 0f
        )
        assertTrue(LayoutGridMath.gapCheck(400f, 800f, baseline).even)

        // Margins leave no room for columns.
        val noRoom = LayoutGridMath.gapCheck(
            100f,
            100f,
            LayoutGrid(
                type = LayoutGridType.COLUMNS,
                columns = 4,
                gutter = 10f,
                marginLeft = 60f,
                marginRight = 60f,
                marginTop = 10f,
                marginBottom = 10f
            )
        )
        assertFalse(noRoom.even)
    }

    @Test
    fun computeSnapUsesLayoutGridAfterPinnedGuidesAndBeforeBackgroundGrid() {
        val board = Artboard(id = "a", name = "Board", width = 400f, height = 400f)
        val grid = cols() // vertical lines at 20, 95, 115, 190, 210, 285, 305, 380
        // Left edge at 93 is 2px from the layout line 95 and 1px from the 8px background grid (96).
        val layoutOnly = VectorMath.computeSnap(
            targetX = 93f,
            targetY = 12f,
            targetW = 10f,
            targetH = 10f,
            otherNodes = emptyList(),
            artboard = board,
            tool = ToolId.SELECT,
            snapToGrid = true,
            snapToPixel = false,
            smartGuides = false,
            gridSpacing = 8f,
            snapThreshold = 6f,
            layoutGrids = listOf(grid)
        )
        assertEquals("layout grid beats the 8px background grid", 95f, layoutOnly.x, 0.001f)
        // No layout line near y=12 (top edge), so the background grid rounds it to 16.
        assertEquals(16f, layoutOnly.y, 0.001f)

        // Far from layout lines: falls back to the background grid.
        val far = VectorMath.computeSnap(
            targetX = 0.2f,
            targetY = 0.2f,
            targetW = 4f,
            targetH = 4f,
            otherNodes = emptyList(),
            artboard = board,
            tool = ToolId.SELECT,
            snapToGrid = true,
            snapToPixel = false,
            smartGuides = false,
            gridSpacing = 8f,
            snapThreshold = 6f,
            layoutGrids = listOf(grid)
        )
        assertEquals(0f, far.x, 0.001f)
        assertEquals(0f, far.y, 0.001f)

        // Hidden layout grid is ignored.
        val hiddenGrid = VectorMath.computeSnap(
            targetX = 93f,
            targetY = 12f,
            targetW = 10f,
            targetH = 10f,
            otherNodes = emptyList(),
            artboard = board,
            tool = ToolId.SELECT,
            snapToGrid = true,
            snapToPixel = false,
            smartGuides = false,
            gridSpacing = 8f,
            snapThreshold = 6f,
            layoutGrids = listOf(grid.copy(visible = false))
        )
        assertEquals(96f, hiddenGrid.x, 0.001f)

        // A pinned guide wins over the layout grid.
        val boardWithGuide = board.copy(pinnedGuides = listOf(PinnedGuide("g1", true, 93.5f)))
        val pinned = VectorMath.computeSnap(
            targetX = 93f,
            targetY = 130f,
            targetW = 10f,
            targetH = 10f,
            otherNodes = emptyList(),
            artboard = boardWithGuide,
            tool = ToolId.SELECT,
            snapToGrid = true,
            snapToPixel = false,
            smartGuides = true,
            gridSpacing = 8f,
            snapThreshold = 6f,
            layoutGrids = listOf(grid)
        )
        assertEquals(93.5f, pinned.x, 0.001f)
        assertTrue(pinned.guides.any { it.isVertical })
    }

    @Test
    fun presetsIncludeWebColumnCountsAndApplyToTheActiveGrid() {
        val names = LayoutGridMath.PRESETS.map { it.name }
        assertTrue(names.contains("12-col"))
        assertTrue(names.contains("8-col"))
        assertTrue(names.contains("4-col"))
        assertEquals("preset slugs are unique", names.size, LayoutGridMath.PRESETS.map { it.slug }.toSet().size)
        val p12 = LayoutGridMath.PRESETS.first { it.slug == "12col" }
        assertEquals(12, p12.grid.columns)
        assertTrue(LayoutGridMath.PRESETS.any { it.grid.type == LayoutGridType.MODULAR })
        assertEquals(2, LayoutGridMath.PRESETS.count { it.grid.type == LayoutGridType.BASELINE })

        val current = LayoutGrid(id = "keep", colorHex = "#EC4899", opacity = 0.4f)
        val applied = LayoutGridMath.applyPreset(current, p12)
        assertEquals("keep", applied.id)
        assertEquals(12, applied.columns)
        assertEquals("#EC4899", applied.colorHex)
        assertEquals(0.4f, applied.opacity, 0.001f)
        assertTrue(LayoutGridMath.matchesPreset(applied, p12))

        val fresh = LayoutGridMath.applyPreset(null, p12)
        assertTrue(LayoutGridMath.matchesPreset(fresh, p12))
        assertFalse(LayoutGridMath.matchesPreset(LayoutGrid(), p12))
    }

    @Test
    fun artboardLayoutGridsSerializeWithDefaults() {
        val artboard = Artboard(id = "a", name = "Plain")
        assertTrue("old artboards have no layout grids", artboard.layoutGrids.isEmpty())
        val grid = LayoutGrid()
        assertEquals(LayoutGridType.COLUMNS, grid.type)
        assertTrue(grid.visible)
        assertEquals(6, grid.columns)
        assertEquals(0.7f, grid.opacity, 0.001f)
    }
}
