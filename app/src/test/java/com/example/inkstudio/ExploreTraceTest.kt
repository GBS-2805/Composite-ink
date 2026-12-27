package com.example.inkstudio

import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.ExploreSources
import com.example.inkstudio.data.SavedAsset
import com.example.inkstudio.data.SavedAssetRules
import com.example.inkstudio.data.SavedAssetStore
import com.example.inkstudio.engine.DrPTraceFit
import com.example.inkstudio.engine.TraceColours
import com.example.inkstudio.engine.TraceDoc
import com.example.inkstudio.engine.TraceEngine
import com.example.inkstudio.engine.TraceMode
import com.example.inkstudio.engine.TraceProtocol
import com.example.inkstudio.engine.TraceSettings
import com.example.inkstudio.engine.TraceSvg
import com.example.inkstudio.engine.TracedLayer
import com.example.inkstudio.engine.TracedPath
import com.example.inkstudio.engine.VtracerNative
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.PathAnchor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExploreTraceTest {

    // ---- Trace protocol -----------------------------------------------------------------

    @Test
    fun protocolParsesFilledAndStrokedShapes() {
        val text = """
            OK 100 80 2
            S #ff0000 0.00
            P M 0,0 L 10,0 L 10,10 L 0,10 Z
            S none 3.50
            P M 5,5 C 6,5 7,6 8,7 L 9,7
        """.trimIndent()
        val p = TraceProtocol.parse(text)
        assertNull(p.error)
        assertEquals(100, p.width)
        assertEquals(80, p.height)
        assertEquals(2, p.layers.size)
        val filled = p.layers[0]
        assertEquals("#ff0000", filled.fillHex)
        assertEquals(4, filled.paths[0].anchors.size)
        assertTrue(filled.paths[0].closed)
        val stroke = p.layers[1]
        assertNull(stroke.fillHex)
        assertEquals(3.5f, stroke.strokeWidth)
        assertEquals(3, stroke.paths[0].anchors.size)
        assertFalse(stroke.paths[0].closed)
        // Cubic handles are kept: first anchor out = cubic control 1, second anchor in = control 2.
        assertEquals(6f, stroke.paths[0].anchors[0].outX)
        assertEquals(7f, stroke.paths[0].anchors[1].inX)
    }

    @Test
    fun protocolReportsErrorsAndFoldsRepeatedClosePoint() {
        assertEquals("boom", TraceProtocol.parse("ERR boom").error)
        val p = TraceProtocol.parse("OK 10 10 1\nS #000000 0.00\nP M 0,0 L 4,0 L 4,4 L 0,0 Z")
        assertEquals(3, p.layers[0].paths[0].anchors.size)
        assertTrue(p.layers[0].paths[0].closed)
    }

    // ---- SVG export ---------------------------------------------------------------------

    @Test
    fun svgKeepsPathsFillsHolesAndStrokes() {
        val outer = TraceProtocol.parsePath("M 0,0 L 20,0 L 20,20 L 0,20 Z")!!
        val hole = TraceProtocol.parsePath("M 5,5 L 5,15 L 15,15 L 15,5 Z")!!
        val stroke = TraceProtocol.parsePath("M 1,1 C 2,2 3,3 4,4")!!
        val doc = TraceDoc(
            20, 20,
            listOf(
                TracedLayer(fillHex = "#CBC3AF", strokeWidth = 0f, paths = listOf(outer, hole)),
                TracedLayer(fillHex = null, strokeWidth = 2.5f, paths = listOf(stroke))
            ),
            "test"
        )
        val svg = TraceSvg.ofDoc(doc)
        assertTrue(svg.contains("viewBox=\"0 0 20 20\""))
        assertTrue(svg.contains("fill=\"#CBC3AF\" fill-rule=\"evenodd\""))
        assertTrue(svg.contains("C 2 2 3 3 4 4"))
        assertTrue(svg.contains("stroke=\"#000000\" stroke-width=\"2.5\""))
        assertEquals(2, Regex("<path ").findAll(svg).count())
        // Two subpaths in one compound path: both move commands are in the same d attribute.
        assertTrue(Regex("d=\"M 0 0[^\"]*M 5 5[^\"]*Z\"").containsMatchIn(svg))
    }

    @Test
    fun svgExportsSavedAssetWithCentrelineStroke() {
        val line = TraceProtocol.parsePath("M 2,3 L 18,3")!!
        val asset = SavedAsset(
            id = "s1", name = "Line", mode = "LINE ART", pointCount = 2, palette = emptyList(),
            width = 20, height = 10,
            layers = listOf(TracedLayer(fillHex = null, strokeWidth = 1.5f, paths = listOf(line))),
            engine = "vtracer 1.1.0"
        )
        val svg = TraceSvg.ofAsset(asset)
        assertTrue(svg.contains("fill=\"none\""))
        assertTrue(svg.contains("stroke-width=\"1.5\""))
    }

    // ---- DrPTrace -----------------------------------------------------------------------

    private fun squarePath(size: Float = 40f): TracedPath {
        val pts = listOf(0f to 0f, size to 0f, size to size, 0f to size)
        return TracedPath(
            pts.mapIndexed { i, (x, y) ->
                PathAnchor("a$i", x, y, x, y, x, y, AnchorMode.CORNER)
            },
            closed = true
        )
    }

    @Test
    fun drPTraceRefitKeepsTheFourSharpCorners() {
        val refit = DrPTraceFit.refit(squarePath(60f), 60f)
        // A square has 4 corners; the refit must keep them (one anchor per corner, no extra nodes).
        assertEquals(4, refit.anchors.size)
        val corners = refit.anchors.map { it.x to it.y }.toSet()
        assertEquals(setOf(0f to 0f, 60f to 0f, 60f to 60f, 0f to 60f), corners)
        // Straight edges stay straight (handles on the corner itself).
        for (a in refit.anchors) {
            assertEquals(a.x, a.outX, 0.01f)
            assertEquals(a.y, a.outY, 0.01f)
        }
    }

    @Test
    fun drPTraceRefitCompressesASmoothCircle() {
        val n = 64
        val r = 50f
        val pts = (0 until n).map { i ->
            val t = 2 * PI * i / n
            (100f + r * cos(t).toFloat()) to (100f + r * sin(t).toFloat())
        }
        val path = TracedPath(pts.mapIndexed { i, (x, y) -> PathAnchor("c$i", x, y, x, y, x, y) }, closed = true)
        val refit = DrPTraceFit.refit(path, 60f)
        assertEquals(2, refit.anchors.size) // two half circles, cut at the farthest pair
        // The fitted handles bulge out: the curve must stay near the circle, not collapse to a line.
        val a = refit.anchors[0]
        assertEquals(hypot(a.x - 100f, a.y - 100f), 50f, 0.05f)
        val outLen = hypot(a.outX - a.x, a.outY - a.y)
        assertTrue("handle length $outLen should bulge out, not collapse", outLen > 40f)
        // Cubic midpoint (t = 0.5) must stay on the circle.
        val b = refit.anchors[1]
        val mx = 0.125f * a.x + 0.375f * a.outX + 0.375f * b.inX + 0.125f * b.x
        val my = 0.125f * a.y + 0.375f * a.outY + 0.375f * b.inY + 0.125f * b.y
        assertEquals(50f, hypot(mx - 100f, my - 100f), 3f)
    }

    @Test
    fun drPTraceMaskTracesAFilledBlock() {
        val w = 24
        val h = 24
        val mask = BooleanArray(w * h)
        for (y in 6 until 18) for (x in 4 until 16) mask[y * w + x] = true
        val layers = DrPTraceFit.traceMask(mask, w, h, "#ff0000")
        assertTrue(layers.isNotEmpty())
        assertTrue(layers.all { it.fillHex == "#ff0000" })
        val points = layers.sumOf { l -> l.paths.sumOf { it.anchors.size } }
        assertTrue("expected a real outline, got $points points", points >= 4)
        // Empty mask -> nothing.
        assertTrue(DrPTraceFit.traceMask(BooleanArray(w * h), w, h, "#ff0000").isEmpty())
    }

    // ---- Engine settings + fallback -----------------------------------------------------

    @Test
    fun configArrayCarriesRealValuesWithNoSilentClampBelow256() {
        val s = TraceSettings(mode = TraceMode.COLOURS, colors = 256, speckle = 7, simplifyX100 = 150, cornerDeg = 55)
        val cfg = TraceEngine.configArray(s)
        assertEquals(0, cfg[VtracerNative.CFG_MODE])
        assertEquals(256, cfg[VtracerNative.CFG_MAX_COLORS])
        assertEquals(7, cfg[VtracerNative.CFG_SPECKLE])
        assertEquals(150, cfg[VtracerNative.CFG_SIMPLIFY_X100])
        assertEquals(55, cfg[VtracerNative.CFG_CORNER_DEG])
        assertEquals(8, cfg[VtracerNative.CFG_COLOR_PRECISION])
        val bw = TraceEngine.configArray(TraceSettings(mode = TraceMode.BW, threshold = 90, invert = true))
        assertEquals(2, bw[VtracerNative.CFG_MODE])
        assertEquals(90, bw[VtracerNative.CFG_BINARY_THRESHOLD])
        assertEquals(1, bw[VtracerNative.CFG_INVERT])
        val la = TraceEngine.configArray(TraceSettings(mode = TraceMode.LINE_ART, invert = true))
        assertEquals(1, la[VtracerNative.CFG_MODE])
        assertEquals(0, la[VtracerNative.CFG_INVERT]) // invert is a B&W control only
    }

    private fun twoToneGrid(w: Int, h: Int): IntArray {
        val g = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            g[y * w + x] = if (x < w / 2) 0xFFE0C040.toInt() else 0xFF2030A0.toInt()
        }
        return g
    }

    @Test
    fun traceUsesTheFallbackOnHostAndKeepsRealColours() {
        // No native library on the JVM: the DrPTrace fallback must still trace.
        assertFalse(VtracerNative.available)
        val w = 48
        val h = 32
        val outcome = TraceEngine.trace(twoToneGrid(w, h), w, h, TraceSettings(colors = 2, speckle = 0, smooth = false))
        assertTrue(outcome.message, outcome.ok)
        val doc = outcome.doc!!
        assertTrue(doc.engine.contains("DrPTrace fallback"))
        assertEquals(w, doc.width)
        assertEquals(h, doc.height)
        assertEquals(2, doc.colourCount)
        assertTrue(doc.pointCount >= 8)
        assertTrue(doc.palette.all { it.startsWith("#") && it.length == 7 })
    }

    @Test
    fun bwFallbackIsOneColourAndHasNoWhiteBox() {
        val w = 40
        val h = 40
        val g = IntArray(w * h) { 0xFFFFFFFF.toInt() }
        for (y in 10 until 30) for (x in 10 until 30) g[y * w + x] = 0xFF000000.toInt()
        val out = TraceEngine.trace(g, w, h, TraceSettings(mode = TraceMode.BW, speckle = 0, simplifyX100 = 0, keepCorners = false))
        assertTrue(out.message, out.ok)
        val doc = out.doc!!
        assertEquals(listOf("#000000"), doc.palette)
        assertTrue(doc.layers.all { it.fillHex == "#000000" })
        // Inverted: the white paper becomes the ink, so the output is still one black colour
        // but the shape covers the outside (touches the border) instead of the centre square.
        val inv = TraceEngine.trace(g, w, h, TraceSettings(mode = TraceMode.BW, invert = true, speckle = 0, simplifyX100 = 0, keepCorners = false))
        assertTrue(inv.message, inv.ok)
        val invDoc = inv.doc!!
        assertEquals(listOf("#000000"), invDoc.palette)
        val touchesBorder = invDoc.layers.flatMap { it.paths }.flatMap { it.anchors }.any {
            it.x <= 1f || it.y <= 1f || it.x >= w - 1f || it.y >= h - 1f
        }
        assertTrue("inverted ink should reach the border", touchesBorder)
    }

    @Test
    fun bwOnBlankPaperReportsNothingToTrace() {
        val g = IntArray(30 * 30) { 0xFFFFFFFF.toInt() }
        val out = TraceEngine.trace(g, 30, 30, TraceSettings(mode = TraceMode.BW, threshold = 128, speckle = 0))
        assertFalse(out.ok)
        assertEquals(TraceEngine.EMPTY_MESSAGE, out.message)
    }

    @Test
    fun highDetailChangesTheWorkingGrid() {
        assertEquals(1600 to 800, TraceEngine.workingGrid(3200, 1600, highDetail = true))
        assertEquals(1200 to 600, TraceEngine.workingGrid(3200, 1600, highDetail = false))
        assertEquals(800 to 1600, TraceEngine.workingGrid(1600, 3200, highDetail = true))
    }

    // ---- Sources, saved assets, tokens --------------------------------------------------

    @Test
    fun cc0LibraryAssetLoadsWithOnlyCc0Items() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        val all = ExploreSources.load(ctx)
        assertTrue("library should not be empty", all.size >= 48)
        assertEquals(54, all.size)
        assertEquals(all.size, all.map { it.id }.distinct().size)
        for (s in all) {
            assertTrue(s.title.isNotBlank())
            assertEquals("CC0", s.license)
            assertTrue("${s.id} image url", s.imageUrl.startsWith("https://"))
            assertTrue("${s.id} record url", s.recordUrl.startsWith("https://"))
            assertTrue("${s.id} type", s.type in ExploreSources.TYPES)
            assertTrue("${s.id} proof", s.licenseProof.contains("CC0") || s.licenseProof.contains("isPublicDomain=true"))
        }
        // Filter by type and query.
        val wallpapers = ExploreSources.filter(all, "Wallpaper", "")
        assertTrue(wallpapers.isNotEmpty() && wallpapers.all { it.type == "Wallpaper" })
        val q = ExploreSources.filter(all, null, "ornament")
        assertTrue(q.isNotEmpty())
        assertTrue(ExploreSources.filter(all, null, "").size == all.size)
    }

    @Test
    fun savedRulesKeepAssetsNamedAndOnlyInSaved() {
        val a = SavedAsset(id = "s1", name = "Ornament, France", palette = listOf("#CBC3AF", "#A39986"), createdAt = 1L)
        val b = SavedAsset(id = "s2", name = "Sidewall", palette = listOf("#FFAA00"), createdAt = 2L)
        var list = SavedAssetRules.add(emptyList(), a)
        list = SavedAssetRules.add(list, b)
        assertEquals(listOf("s2", "s1"), list.map { it.id })
        list = SavedAssetRules.rename(list, "s1", "  Ornament  ")
        assertEquals("Ornament", SavedAssetRules.find(list, "s1")!!.name)
        // Blank rename is ignored.
        assertEquals("Ornament", SavedAssetRules.find(SavedAssetRules.rename(list, "s1", "   "), "s1")!!.name)
        // A saved asset id never appears in the CC0 library ids.
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        val sourceIds = ExploreSources.load(ctx).map { it.id }
        assertFalse(SavedAssetRules.appearsInAllLibrary(list.map { it.id }, sourceIds))
        // Delete.
        list = SavedAssetRules.remove(list, "s2")
        assertEquals(listOf("s1"), list.map { it.id })
    }

    @Test
    fun savedAssetStoreSurvivesARestart() {
        val ctx = ApplicationProvider.getApplicationContext<android.app.Application>()
        val store = SavedAssetStore(ctx)
        val before = store.load()
        val line = TraceProtocol.parsePath("M 0,0 L 10,0 L 10,10 Z")!!
        val asset = SavedAsset(
            id = "persist-1", name = "Persisted", sourceTitle = "Ceiling paper", collection = "Cooper Hewitt, Smithsonian Design Museum",
            recordUrl = "https://www.si.edu/object/chndm_1939-33-32", pointCount = 3, palette = listOf("#CBC3AF"),
            width = 10, height = 10, layers = listOf(TracedLayer("#CBC3AF", 0f, listOf(line))), engine = "test", createdAt = 42L
        )
        runCatching { store.save(listOf(asset)) }.getOrThrow()
        val reloaded = SavedAssetStore(ctx).load()
        val found = SavedAssetRules.find(reloaded, "persist-1")
        assertNotNull(found)
        assertEquals("Persisted", found!!.name)
        assertEquals("Cc0".uppercase(), found.license)
        assertEquals("CC0", found.license)
        assertEquals(3, found.pointCount)
        assertEquals("#CBC3AF", found.palette.first())
        assertEquals(3, found.layers[0].paths[0].anchors.size)
        // Restore the store for other tests / the app data dir.
        store.save(before)
    }

    @Test
    fun lineArtDocReportsOneInkAndModeLabelsReadWell() {
        val path = TraceProtocol.parsePath("M 0,0 L 5,5")!!
        val doc = TraceDoc(10, 10, listOf(TracedLayer(fillHex = null, strokeWidth = 1.5f, paths = listOf(path))), "t")
        assertEquals(listOf("#000000"), doc.palette)
        assertEquals(1, doc.colourCount)
        assertEquals("B&W", SavedAsset(id = "a", name = "a", mode = "BW").modeLabel)
        assertEquals("LINE ART", SavedAsset(id = "a", name = "a", mode = "LINE ART").modeLabel)
        assertEquals("COLOURS", SavedAsset(id = "a", name = "a", mode = "COLOURS").modeLabel)
    }

    @Test
    fun tokenColourHelpers() {
        assertEquals("#FFAA00", TraceColours.hex(0xFFFFAA00.toInt()))
        assertEquals(0xFFFFAA00.toInt(), TraceColours.rgb("#ffaa00"))
        assertTrue(TraceColours.luminance("#FFFFFF") > 0.9f)
        assertTrue(TraceColours.luminance("#000000") < 0.1f)
    }
}
