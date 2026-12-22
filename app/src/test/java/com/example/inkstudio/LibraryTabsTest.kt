package com.example.inkstudio

import com.example.inkstudio.ui.sheets.WEB_SHAPES
import com.example.inkstudio.ui.sheets.filterBySearch
import com.example.inkstudio.ui.sheets.filterWebShapes
import com.example.inkstudio.ui.sheets.kitsSearchCountLabel
import com.example.inkstudio.ui.sheets.kitsShowsQuickAndSaved
import com.example.inkstudio.ui.sheets.shapeParamsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Stage 8 pure helpers: Kits search filtering (active source only, by name),
 * quick / saved row visibility, real count label, and the Shapes parametric
 * values (mockup 29: six real shapes, Adjust scrub fields).
 */
class LibraryTabsTest {
    @Test
    fun searchFiltersByCaseInsensitiveName() {
        val names = listOf("Button", "button group", "Badge", "Card")
        assertEquals(listOf("Button", "button group"), filterBySearch(names, "BUT") { it })
        assertEquals(names, filterBySearch(names, "   ") { it })
        assertTrue(filterBySearch(names, "zzz") { it }.isEmpty())
    }

    @Test
    fun countLabelShowsRealSourceTotalAndVisibleWhenFiltering() {
        assertEquals("136", kitsSearchCountLabel(visible = 2, total = 136, query = ""))
        assertEquals("2 / 136", kitsSearchCountLabel(visible = 2, total = 136, query = "card"))
        assertEquals("0 / 81", kitsSearchCountLabel(visible = 0, total = 81, query = "zzz"))
    }

    @Test
    fun quickAndSavedRowsOnlyForInkStudioAndSaved() {
        assertTrue(kitsShowsQuickAndSaved("motionlab"))
        assertTrue(kitsShowsQuickAndSaved("saved"))
        assertFalse(kitsShowsQuickAndSaved("recent"))
        assertFalse(kitsShowsQuickAndSaved("bencho"))
        assertFalse(kitsShowsQuickAndSaved("reactbits"))
        assertFalse(kitsShowsQuickAndSaved("blocksso"))
        assertFalse(kitsShowsQuickAndSaved("beui"))
    }

    @Test
    fun shapeSourceHasTheSixRealShapes() {
        assertEquals(
            listOf("Rectangle", "Polygon", "Ellipse", "Star", "Line", "Organic Blob"),
            WEB_SHAPES.map { it.label }
        )
        assertEquals(listOf("rect", "polygon", "ellipse", "star", "line", "blob"), WEB_SHAPES.map { it.id })
    }

    @Test
    fun shapeSearchFiltersByName() {
        assertEquals(listOf("Star"), filterWebShapes("STAR").map { it.label })
        assertEquals(listOf("Polygon", "Organic Blob"), filterWebShapes("o").map { it.label })
        assertEquals(WEB_SHAPES, filterWebShapes("  "))
        assertTrue(filterWebShapes("hexagon").isEmpty())
    }

    @Test
    fun shapeParamsClampAndMatchTheRealSceneNodeFields() {
        val p = shapeParamsFor(corner = 8f, sides = 6, points = 5, innerPercent = 44f, rotation = 0f)
        assertEquals(8f, p.cornerRadius)
        assertEquals(6, p.sides)
        assertEquals(5, p.pointsCount)
        assertEquals(0.44f, p.innerRadius, 0.0001f)
        assertEquals(0f, p.rotation)

        val low = shapeParamsFor(corner = -5f, sides = 1, points = 1, innerPercent = 5f, rotation = -90f)
        assertEquals(0f, low.cornerRadius)
        assertEquals(3, low.sides)
        assertEquals(3, low.pointsCount)
        assertEquals(0.15f, low.innerRadius, 0.0001f)
        assertEquals(270f, low.rotation)

        val high = shapeParamsFor(corner = 99f, sides = 40, points = 40, innerPercent = 200f, rotation = 450f)
        assertEquals(40f, high.cornerRadius)
        assertEquals(24, high.sides)
        assertEquals(12, high.pointsCount)
        assertEquals(0.9f, high.innerRadius, 0.0001f)
        assertEquals(90f, high.rotation)
    }
}
