package com.example.inkstudio

import com.example.inkstudio.engine.ImageTrace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Phase F item 11: image trace math (quantize, background, majority, contours, simplify, compound hole, caps). */
class ImageTraceTest {

    private fun px(r: Int, g: Int, b: Int, a: Int = 255): Int =
        (a shl 24) or (r shl 16) or (g shl 8) or b

    private fun fill(w: Int, h: Int, c: Int): IntArray = IntArray(w * h) { c }

    /** White canvas with a black ring: outer square [8,32), hole [16,24). */
    private fun ringImage(w: Int = 40, h: Int = 40): IntArray {
        val img = fill(w, h, px(255, 255, 255))
        for (y in 8 until 32) for (x in 8 until 32) {
            val hole = x in 16 until 24 && y in 16 until 24
            if (!hole) img[y * w + x] = px(0, 0, 0)
        }
        return img
    }

    @Test
    fun workingGridKeepsTheAspectRatio() {
        assertEquals(1200 to 600, ImageTrace.workingGrid(2000, 1000, false))
        assertEquals(1600 to 800, ImageTrace.workingGrid(2000, 1000, true))
        assertEquals(400 to 1200, ImageTrace.workingGrid(300, 900, false))
        assertEquals(1 to 1200, ImageTrace.workingGrid(1, 1000, false))
    }

    @Test
    fun scaleToGridKeepsFlatColourAndShape() {
        val src = fill(1, 1, px(255, 0, 0))
        val out = ImageTrace.scaleToGrid(src, 1, 1, 3, 2)
        assertEquals(6, out.size)
        assertTrue(out.all { it == px(255, 0, 0) })
        // Half black / half white stays half black / half white.
        val img = IntArray(10 * 10) { i -> if (i % 10 < 5) px(0, 0, 0) else px(255, 255, 255) }
        val small = ImageTrace.scaleToGrid(img, 10, 10, 4, 4)
        assertEquals(px(0, 0, 0), small[0])
        assertEquals(px(255, 255, 255), small[3])
    }

    @Test
    fun quantizeSeparatesThreeFlatColoursDeterministically() {
        val w = 30; val h = 10
        val img = IntArray(w * h) { i ->
            val x = i % w
            when {
                x < 10 -> px(220, 20, 20)
                x < 20 -> px(20, 200, 30)
                else -> px(30, 40, 230)
            }
        }
        val a = ImageTrace.quantize(img, w, h, 3)
        val b = ImageTrace.quantize(img, w, h, 3)
        assertEquals(3, a.centroids.size)
        assertTrue(a.centroids.contentEquals(b.centroids))
        assertTrue(a.index.contentEquals(b.index))
        val set = a.centroids.map { ImageTrace.hexOf(it) }.toSet()
        assertEquals(setOf("#DC1414", "#14C81E", "#1E28E6"), set)
        // Each band is one label, and the three labels differ.
        assertEquals(1, a.index.copyOfRange(0, 10).toSet().size)
        assertEquals(1, a.index.copyOfRange(10, 20).toSet().size)
        assertEquals(1, a.index.copyOfRange(20, 30).toSet().size)
        assertEquals(3, setOf(a.index[0], a.index[10], a.index[20]).size)
        // A different seed still separates the same three colours.
        val c = ImageTrace.quantize(img, w, h, 3, seed = 7)
        assertEquals(set, c.centroids.map { ImageTrace.hexOf(it) }.toSet())
    }

    @Test
    fun quantizeIgnoresTransparentPixelsAndModeOneIsOneColour() {
        val w = 8; val h = 4
        val img = IntArray(w * h) { i -> if (i % 2 == 0) px(10, 20, 30, 0) else px(200, 100, 50) }
        val q = ImageTrace.quantize(img, w, h, 4)
        for (i in img.indices) {
            if (i % 2 == 0) assertEquals(-1, q.index[i]) else assertTrue(q.index[i] >= 0)
        }
        val one = ImageTrace.quantize(img, w, h, 1)
        assertEquals(1, one.centroids.size)
        assertEquals("#C86432", ImageTrace.hexOf(one.centroids[0]))
        assertEquals(ImageTrace.COLOR_MODES, listOf(1, 2, 3, 4, 8))
    }

    @Test
    fun removeBackgroundDropsTheBorderColour() {
        val w = 20; val h = 20
        val img = fill(w, h, px(250, 250, 250))
        for (y in 7 until 13) for (x in 7 until 13) img[y * w + x] = px(10, 10, 10)
        val q = ImageTrace.quantize(img, w, h, 2)
        val after = ImageTrace.removeBackground(img, q.index, w, h, q.centroids)
        assertEquals(-1, after[0])
        assertEquals(-1, after[(h - 1) * w + (w - 1)])
        val centre = (10 * w + 10)
        assertTrue("inner shape survives", after[centre] >= 0)
        assertNotEquals(after[centre], -1)
        // No opaque border pixel: no-op.
        val transparentBorder = IntArray(img.size) { px(10, 10, 10, 0) }
        for (y in 7 until 13) for (x in 7 until 13) transparentBorder[y * w + x] = img[y * w + x]
        val q2 = ImageTrace.quantize(transparentBorder, w, h, 2)
        val same = ImageTrace.removeBackground(transparentBorder, q2.index, w, h, q2.centroids)
        assertTrue(same.contentEquals(q2.index))
    }

    @Test
    fun majorityFilterRemovesASinglePixelSpeck() {
        val w = 9; val h = 9
        val idx = IntArray(w * h) { 0 }
        idx[4 * w + 4] = 1
        val out = ImageTrace.majorityFilter(idx, w, h)
        assertEquals(0, out[4 * w + 4])
        // A 3x3 block of label 1 survives in its centre but loses its corners.
        val idx2 = IntArray(w * h) { 0 }
        for (y in 3 until 6) for (x in 3 until 6) idx2[y * w + x] = 1
        val out2 = ImageTrace.majorityFilter(idx2, w, h)
        assertEquals(1, out2[4 * w + 4])
        assertEquals(0, out2[3 * w + 3])
        // Transparent pixels stay -1 and vote for nothing.
        val idx3 = IntArray(w * h) { -1 }
        for (y in 2 until 7) for (x in 2 until 7) idx3[y * w + x] = 2
        val out3 = ImageTrace.majorityFilter(idx3, w, h)
        assertEquals(-1, out3[0])
        assertEquals(2, out3[2 * w + 2])
    }

    @Test
    fun contoursOnAFilledSquareGiveOneLoopWithFourCorners() {
        val w = 10; val h = 10
        val mask = BooleanArray(w * h) { true }
        val loops = ImageTrace.contours(mask, w, h)
        assertEquals(1, loops.size)
        val loop = loops[0]
        // Crack following walks every pixel boundary vertex: 4 sides of 10 steps.
        assertEquals(40, loop.size)
        assertEquals(100f, ImageTrace.signedArea(loop), 0.001f)
        val simple = ImageTrace.simplifyClosed(loop, 1f)
        assertEquals(4, simple.size)
        assertEquals(100f, ImageTrace.signedArea(simple), 0.001f)
        // A smaller square at an offset keeps its area.
        val mask2 = BooleanArray(w * h)
        for (y in 3 until 8) for (x in 2 until 7) mask2[y * w + x] = true
        val l2 = ImageTrace.contours(mask2, w, h)
        assertEquals(1, l2.size)
        assertEquals(25f, ImageTrace.signedArea(l2[0]), 0.001f)
        assertEquals(2f, l2[0].minOf { it.x })
        assertEquals(3f, l2[0].minOf { it.y })
    }

    @Test
    fun contoursOnARingGiveAnOuterLoopAndANegativeHole() {
        val w = 20; val h = 20
        val mask = BooleanArray(w * h)
        for (y in 4 until 16) for (x in 4 until 16) {
            val hole = x in 8 until 12 && y in 8 until 12
            if (!hole) mask[y * w + x] = true
        }
        val loops = ImageTrace.contours(mask, w, h)
        assertEquals(2, loops.size)
        val areas = loops.map { ImageTrace.signedArea(it) }.sorted()
        assertEquals(-16f, areas[0], 0.001f)
        assertEquals(144f, areas[1], 0.001f)
        // Simplifying keeps both squares as 4 points each.
        val sizes = loops.map { ImageTrace.simplifyClosed(it, 1f).size }.sorted()
        assertEquals(listOf(4, 4), sizes)
    }

    @Test
    fun diagonalPixelsStaySeparateLoops() {
        val w = 4; val h = 4
        val mask = BooleanArray(w * h)
        mask[1 * w + 1] = true
        mask[2 * w + 2] = true
        val loops = ImageTrace.contours(mask, w, h)
        assertEquals(2, loops.size)
        assertTrue(loops.all { it.size == 4 && ImageTrace.signedArea(it) == 1f })
    }

    @Test
    fun simplifyClosedKeepsCornersAndDropsCollinearPoints() {
        // A 10x10 square with many collinear points along each edge.
        val pts = ArrayList<ImageTrace.Point>()
        for (x in 0 until 10) pts.add(ImageTrace.Point(x.toFloat(), 0f))
        for (y in 0 until 10) pts.add(ImageTrace.Point(10f, y.toFloat()))
        for (x in 10 downTo 1) pts.add(ImageTrace.Point(x.toFloat(), 10f))
        for (y in 10 downTo 1) pts.add(ImageTrace.Point(0f, y.toFloat()))
        assertEquals(40, pts.size)
        val simple = ImageTrace.simplifyClosed(pts, 1f)
        assertEquals(4, simple.size)
        assertEquals(100f, ImageTrace.signedArea(simple), 0.01f)
        val corners = simple.map { it.x to it.y }.toSet()
        assertEquals(setOf(0f to 0f, 10f to 0f, 10f to 10f, 0f to 10f), corners)
        // A real bump is kept: an L shape (6 corners) with extra points along its edges stays 6.
        val l = listOf(
            ImageTrace.Point(0f, 0f), ImageTrace.Point(2.5f, 0f), ImageTrace.Point(5f, 0f),
            ImageTrace.Point(5f, 2.5f), ImageTrace.Point(5f, 5f), ImageTrace.Point(7.5f, 5f),
            ImageTrace.Point(10f, 5f), ImageTrace.Point(10f, 7.5f), ImageTrace.Point(10f, 10f),
            ImageTrace.Point(5f, 10f), ImageTrace.Point(0f, 10f), ImageTrace.Point(0f, 5f)
        )
        val lSimple = ImageTrace.simplifyClosed(l, 1f)
        assertEquals(6, lSimple.size)
        assertEquals(setOf(0f to 0f, 5f to 0f, 5f to 5f, 10f to 5f, 10f to 10f, 0f to 10f), lSimple.map { it.x to it.y }.toSet())
    }

    @Test
    fun fullTraceOfARingGivesACompoundPathWithAHole() {
        val w = 40; val h = 40
        val img = ringImage(w, h)
        val res = ImageTrace.trace(img, w, h, ImageTrace.Settings(colors = 2, removeBackground = true, smooth = false))
        assertTrue(res.ok)
        assertEquals("", res.message)
        assertEquals(40, res.gridWidth)
        assertEquals(1, res.layers.size)
        val layer = res.layers[0]
        assertEquals("#000000", layer.colorHex)
        assertEquals(512, layer.pixelCount) // 24x24 outer square minus the 8x8 hole
        assertTrue("primary loop has corners", layer.anchors.size >= 4)
        assertEquals("the hole is one extra contour", 1, layer.extraContours.size)
        assertTrue(layer.extraContours[0].size >= 4)
        // Anchors trace the outer 24x24 square and the extra contour the 8x8 hole.
        val ax = layer.anchors.minOf { it.x }; val bx = layer.anchors.maxOf { it.x }
        assertTrue("outer loop spans 8..32, got $ax..$bx", ax in 7.5f..8.5f && bx in 31.5f..32.5f)
        val hx = layer.extraContours[0].minOf { it.x }; val hy = layer.extraContours[0].maxOf { it.x }
        assertTrue("hole spans 16..24, got $hx..$hy", hx in 15.5f..16.5f && hy in 23.5f..24.5f)
        assertEquals(hy - hx, layer.extraContours[0].maxOf { it.y } - layer.extraContours[0].minOf { it.y }, 1.5f)
        // Deterministic.
        val again = ImageTrace.trace(img, w, h, ImageTrace.Settings(colors = 2, removeBackground = true, smooth = false))
        assertEquals(res.layers.size, again.layers.size)
        assertEquals(layer.pixelCount, again.layers[0].pixelCount)
        assertEquals(layer.anchors.size, again.layers[0].anchors.size)
    }

    @Test
    fun tracedLayersAreSortedBiggestFirstAndBlurSmokeTest() {
        val w = 30; val h = 30
        val img = fill(w, h, px(250, 250, 250))
        for (y in 2 until 28) for (x in 2 until 28) img[y * w + x] = px(220, 30, 30) // big red area
        for (y in 12 until 17) for (x in 12 until 17) img[y * w + x] = px(20, 40, 220) // small blue dot
        val res = ImageTrace.trace(img, w, h, ImageTrace.Settings(colors = 3, removeBackground = true, smooth = true))
        assertTrue(res.ok)
        assertEquals(2, res.layers.size)
        assertTrue(res.layers[0].pixelCount > res.layers[1].pixelCount)
        assertTrue(res.layers[0].colorHex.startsWith("#D") || res.layers[0].colorHex.startsWith("#E"))
        assertTrue(res.layers[1].colorHex.startsWith("#") && res.layers[1].r() < 80)
    }

    private fun ImageTrace.ColorLayer.r(): Int = (rgb shr 16) and 0xFF

    @Test
    fun capStopsCleanlyWithAMessage() {
        // A 64x64 checkerboard is 2048 single-pixel islands, all one colour mode -> far over 4000 points.
        val w = 64; val h = 64
        val img = IntArray(w * h) { i ->
            val x = i % w; val y = i / w
            if ((x + y) % 2 == 0) px(0, 0, 0) else px(255, 255, 255)
        }
        val res = ImageTrace.trace(img, w, h, ImageTrace.Settings(colors = 2, smooth = false))
        assertFalse(res.ok)
        assertEquals(ImageTrace.CAP_MESSAGE, res.message)
        assertTrue(res.layers.isEmpty())
        assertTrue(ImageTrace.CAP_MESSAGE.contains(ImageTrace.MAX_POINTS_PER_COLOR.toString()))
    }

    @Test
    fun failurePathReturnsAMessageAndNeverThrows() {
        val empty = ImageTrace.trace(IntArray(0), 0, 0, ImageTrace.Settings())
        assertFalse(empty.ok)
        assertEquals(ImageTrace.FAIL_MESSAGE, empty.message)
        assertTrue(empty.layers.isEmpty())
        val short = ImageTrace.trace(IntArray(4), 10, 10, ImageTrace.Settings())
        assertFalse(short.ok)
        assertEquals(ImageTrace.FAIL_MESSAGE, short.message)
        val transparent = ImageTrace.trace(IntArray(10 * 10) { 0 }, 10, 10, ImageTrace.Settings())
        assertFalse(transparent.ok)
        assertEquals(ImageTrace.FAIL_MESSAGE, transparent.message)
        assertTrue(transparent.layers.isEmpty())
        // k is clamped, never crashes.
        val img = fill(8, 8, px(10, 20, 30))
        assertTrue(ImageTrace.trace(img, 8, 8, ImageTrace.Settings(colors = 99)).ok)
    }
}
