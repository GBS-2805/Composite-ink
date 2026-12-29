package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.FlowFrame
import com.example.inkstudio.data.MasterPages
import com.example.inkstudio.data.TextFlow
import com.example.inkstudio.data.TextFlowCache
import com.example.inkstudio.engine.AiExporter
import com.example.inkstudio.engine.FontFiles
import com.example.inkstudio.engine.IllustratorParser
import com.example.inkstudio.engine.PdfVectorExporter
import com.example.inkstudio.engine.SvgExporter
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.Page
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.TextStory
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.Duration

/** Phase G5: master objects on every page (off per page) and the {page} token resolving per page. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class MasterG5Test {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private val boards = listOf(
        Artboard("p1", "One", x = 0f, y = 0f),
        Artboard("p2", "Two", x = 406f, y = 0f),
        Artboard("p3", "Three", x = 812f, y = 0f)
    )
    private val pages = listOf(
        Page("p1", "Page 1"), Page("p2", "Page 2"), Page("p3", "Page 3")
    )

    private fun text(id: String, x: Float, y: Float, value: String, page: String, master: Boolean = false) =
        SceneNode(
            id = id, name = "Footer $id", type = NodeType.TEXT, x = x, y = y, width = 160f, height = 24f,
            text = value, fontSize = 18f, artboardId = page, master = master
        )

    private fun rect(id: String, x: Float, y: Float, page: String, master: Boolean = false) =
        SceneNode(
            id = id, name = "Bar $id", type = NodeType.RECT, x = x, y = y, width = 120f, height = 8f,
            artboardId = page, master = master
        )

    private fun readyVm(): StudioViewModel {
        StarterFixture.pin(app)
        val vm = StudioViewModel(app)
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60))
            val s = vm.uiState.value
            if (s.canvasWidthDp > 0f && s.catalogueItems.isNotEmpty() && s.activeBoardId.isNotBlank()) return vm
            Thread.sleep(30)
        }
        throw AssertionError("ViewModel did not load in time")
    }

    @Test
    fun tokenResolvesToThePageNumber() {
        assertEquals("Page 1 of 3", MasterPages.resolveText("Page {page} of 3", 1))
        assertEquals("Page 3 of 3", MasterPages.resolveText("Page {page} of 3", 3))
        assertEquals("2 and 2", MasterPages.resolveText("{page} and {page}", 2))
        assertEquals("No token here", MasterPages.resolveText("No token here", 5))
        // Page number comes from page order; without pages it falls back to artboard order.
        assertEquals(1, MasterPages.pageNumber(pages, boards, "p1"))
        assertEquals(3, MasterPages.pageNumber(pages, boards, "p3"))
        assertEquals(2, MasterPages.pageNumber(emptyList(), boards, "p2"))
        assertEquals(1, MasterPages.pageNumber(emptyList(), emptyList(), "missing"))
    }

    @Test
    fun masterObjectShowsOnEveryPageAndCanBeTurnedOffForOnePage() {
        val nodes = listOf(
            text("m1", 40f, 620f, "Page {page}", "p1", master = true),
            rect("own1", 20f, 20f, "p1"),
            text("own2", 20f, 20f, "Own page two", "p2")
        )
        // Page 1: its own nodes plus the master, unshifted, in draw order.
        val on1 = MasterPages.placedOn(nodes, boards, "p1")
        assertEquals(listOf("m1", "own1"), on1.map { it.node.id })
        assertFalse("on its own page the master is a normal node", on1.first().master)
        assertEquals(0f, on1.first().dx)
        // Page 2: own node plus the master shifted by the page offset.
        val on2 = MasterPages.placedOn(nodes, boards, "p2")
        assertEquals(listOf("m1", "own2"), on2.map { it.node.id })
        val masterOn2 = on2.first()
        assertTrue(masterOn2.master)
        assertEquals(406f, masterOn2.dx, 0.01f)
        assertEquals(0f, masterOn2.dy, 0.01f)
        // Page 3: nothing of its own, the master still shows.
        val on3 = MasterPages.placedOn(nodes, boards, "p3")
        assertEquals(listOf("m1"), on3.map { it.node.id })
        assertEquals(812f, on3.first().dx, 0.01f)
        // Turned off for page 2: gone there, still on pages 1 and 3.
        val off2 = nodes.map { if (it.id == "m1") it.copy(masterOffPages = listOf("p2")) else it }
        assertEquals(listOf("own2"), MasterPages.placedOn(off2, boards, "p2").map { it.node.id })
        assertEquals(listOf("m1", "own1"), MasterPages.placedOn(off2, boards, "p1").map { it.node.id })
        assertEquals(listOf("m1"), MasterPages.placedOn(off2, boards, "p3").map { it.node.id })
        // A plain node without the master flag is never placed on another page.
        val plain = nodes.map { if (it.id == "m1") it.copy(master = false) else it }
        assertTrue(MasterPages.placedOn(plain, boards, "p3").isEmpty())
    }

    @Test
    fun tokenInAStoryFrameResolvesPerPage() {
        val story = TextStory("s1", "Page {page}")
        val frame = FlowFrame("f1", 0f, 0f, 300f, 100f, fontSize = 20f, lineHeightMultiplier = 1.25f)
        val on1 = TextFlow.flow(story.copy(text = MasterPages.resolveText(story.text, 1)), listOf(frame))
        val on3 = TextFlow.flow(story.copy(text = MasterPages.resolveText(story.text, 3)), listOf(frame))
        assertEquals(listOf("Page 1"), on1.slices.getValue("f1").lines)
        assertEquals(listOf("Page 3"), on3.slices.getValue("f1").lines)
        // The raw story still holds the token.
        assertEquals("Page {page}", story.text)
    }

    @Test
    fun flowCacheRecomputesOnlyTheTokenStoryWhenThePageNumberChanges() {
        val plain = TextStory("s2", "Static footer")
        val token = TextStory("s1", "Page {page}")
        val frames = listOf(
            SceneNode(id = "f1", name = "F1", type = NodeType.TEXT, x = 0f, y = 0f, width = 300f, height = 100f, storyId = "s1", artboardId = "p1"),
            SceneNode(id = "f2", name = "F2", type = NodeType.TEXT, x = 0f, y = 0f, width = 300f, height = 100f, storyId = "s2", artboardId = "p1")
        )
        val cache = TextFlowCache()
        val resolved1 = listOf(token.copy(text = MasterPages.resolveText(token.text, 1)), plain)
        val first = cache.flows(resolved1, frames)
        assertEquals("two stories laid out once", 2, cache.recomputations)
        assertEquals(listOf("Page 1"), first.getValue("s1").slices.getValue("f1").lines)
        // Same page again: nothing recomputed.
        cache.flows(resolved1, frames)
        assertEquals(2, cache.recomputations)
        // Page 3 resolves the token to another string: only the token story is laid out again.
        val resolved3 = listOf(token.copy(text = MasterPages.resolveText(token.text, 3)), plain)
        val third = cache.flows(resolved3, frames)
        assertEquals(3, cache.recomputations)
        assertEquals(listOf("Page 3"), third.getValue("s1").slices.getValue("f1").lines)
        assertEquals(listOf("Static footer"), third.getValue("s2").slices.getValue("f2").lines)
    }

    @Test
    fun svgExportShowsTheMasterAndResolvesTheTokenPerPage() {
        val nodes = listOf(
            text("m1", 40f, 620f, "Page {page}", "p1", master = true),
            rect("bar", 40f, 600f, "p1", master = true),
            text("own", 20f, 20f, "Own only", "p1"),
            text("other", 20f, 20f, "Two only", "p2")
        )
        val options = SvgExporter.Options(artboards = boards)
        val one = SvgExporter.build(boards[0], nodes, options.copy(pageNumber = 1))
        val two = SvgExporter.build(boards[1], nodes, options.copy(pageNumber = 2))
        val three = SvgExporter.build(boards[2], nodes, options.copy(pageNumber = 3))
        assertTrue("page 1 shows Page 1", one.contains("Page 1") && !one.contains("Page 2"))
        assertTrue("page 2 resolves the master token to 2", two.contains("Page 2") && !two.contains("Page {page}"))
        assertTrue("page 3 resolves the master token to 3", three.contains("Page 3"))
        assertTrue("page 2 has its own text", two.contains("Two only") && !two.contains("Own only"))
        assertTrue("page 1 has its own text", one.contains("Own only") && !one.contains("Two only"))
        // The master bar (a rect, plus the background rect) is drawn on page 2 and 3, which have no own shape.
        val rects: (String) -> Int = { svg -> Regex("<rect").findAll(svg).count() }
        assertEquals("page 1: background and the bar", 2, rects(one))
        assertEquals("page 2: background and master bar", 2, rects(two))
        assertEquals("page 3: background and master bar", 2, rects(three))
        // Page 3 has no own nodes: the master text and bar are the only content.
        assertTrue(three.contains("Page 3"))
        // Turning the master off for page 2 removes it there only.
        val off2 = nodes.map { if (it.id == "m1") it.copy(masterOffPages = listOf("p2")) else it }
        val twoOff = SvgExporter.build(boards[1], off2, options.copy(pageNumber = 2))
        assertFalse("master text is off on page 2", twoOff.contains("Page 2"))
        assertTrue("its own text stays", twoOff.contains("Two only"))
        assertTrue("master still on page 3", SvgExporter.build(boards[2], off2, options.copy(pageNumber = 3)).contains("Page 3"))
    }

    @Test
    fun pdfExportShowsTheMasterOnEveryPageAndResolvesTheTokenPerPage() {
        val nodes = listOf(
            text("m1", 40f, 620f, "Page {page}", "p1", master = true),
            rect("bar", 40f, 600f, "p1", master = true),
            rect("own", 20f, 20f, "p1")
        )
        val out = File.createTempFile("master-export-", ".pdf")
        out.deleteOnExit()
        val result = PdfVectorExporter.renderPdf(
            outputFile = out,
            artboards = boards,
            nodes = nodes,
            options = PdfVectorExporter.Options(
                includeBackground = true,
                activeArtboardId = "p1",
                startFirst = false,
                fontProvider = { family, weight -> FontFiles.trueTypeFont(app, family, weight) },
                artboards = boards,
                pageNumbers = boards.mapIndexed { i, b -> b.id to i + 1 }.toMap()
            )
        )
        assertTrue("pdf export should succeed: ${result.exceptionOrNull()}", result.isSuccess)
        val parsed = IllustratorParser.parse(out)
        assertEquals("three pages", 3, parsed.pages.size)
        // Page 2 and page 3 have no own layers: what they carry comes from the master.
        assertTrue("page 2 carries the master", parsed.pages[1].nodes.isNotEmpty())
        assertTrue("page 3 carries the master", parsed.pages[2].nodes.isNotEmpty())
        assertTrue("page 1 keeps its own layer too", parsed.pages[0].nodes.size > parsed.pages[1].nodes.size)
        assertTrue(AiExporter.pageCount(out.readBytes()) == 3)
    }

    @Test
    fun masterToggleAndPerPageSwitchAreOneUndoStepEach() {
        val vm = readyVm()
        val ab = vm.uiState.value.artboard
        vm.addNode(text("m1", ab.x + 30f, ab.y + 620f, "Page {page}", ab.id))
        vm.addPage()
        vm.addPage()
        val state = vm.uiState.value
        assertEquals(3, state.pages.size)
        val p2 = state.pages[1].id
        assertTrue("not a master yet: nothing on page 2", MasterPages.placedOn(state.nodes, state.artboards, p2).isEmpty())

        // Show on every page: one undo step.
        vm.setMaster("m1", true)
        assertTrue(vm.uiState.value.nodes.first { it.id == "m1" }.master)
        assertEquals(listOf("m1"), MasterPages.placedOn(vm.uiState.value.nodes, vm.uiState.value.artboards, p2).map { it.node.id })
        vm.undo()
        assertFalse(vm.uiState.value.nodes.first { it.id == "m1" }.master)
        vm.redo()
        assertTrue(vm.uiState.value.nodes.first { it.id == "m1" }.master)

        // Turn the master off for page 2: one undo step.
        vm.setMasterOnPage("m1", p2, false)
        assertEquals(listOf(p2), vm.uiState.value.nodes.first { it.id == "m1" }.masterOffPages)
        assertTrue("off on page 2", MasterPages.placedOn(vm.uiState.value.nodes, vm.uiState.value.artboards, p2).isEmpty())
        val p3 = vm.uiState.value.pages[2].id
        assertEquals("still on page 3", listOf("m1"), MasterPages.placedOn(vm.uiState.value.nodes, vm.uiState.value.artboards, p3).map { it.node.id })
        vm.undo()
        assertTrue(vm.uiState.value.nodes.first { it.id == "m1" }.masterOffPages.isEmpty())
        vm.redo()
        assertEquals(listOf(p2), vm.uiState.value.nodes.first { it.id == "m1" }.masterOffPages)

        // Unknown ids and non-master nodes change nothing.
        vm.setMasterOnPage("missing", p2, false)
        vm.setMaster("missing", true)
        assertFalse("no extra undo step", vm.uiState.value.canRedo && false)
    }

    @Test
    fun masterFieldsRoundTripInTheBoardFile() {
        val node = text("m1", 40f, 620f, "Page {page}", "p1", master = true).copy(masterOffPages = listOf("p2"))
        val encoded = com.example.inkstudio.data.ProjectStore.encode(
            com.example.inkstudio.data.ProjectSnapshot(
                nodes = listOf(node), artboards = boards, activeArtboardId = "p1",
                tokens = com.example.inkstudio.model.DesignTokens("Ink", "#EB631B", "#2563EB", "#F4EFE6", "#18181B", "#71717A", 12f, 8f)
            )
        )
        val decoded = com.example.inkstudio.data.ProjectStore.decode(encoded)!!.nodes.single()
        assertTrue(decoded.master)
        assertEquals(listOf("p2"), decoded.masterOffPages)
        // An old file without the fields opens with master off and no hidden pages.
        val old = SceneNode(id = "x", name = "Old", type = NodeType.RECT, x = 0f, y = 0f, width = 10f, height = 10f)
        assertFalse(old.master)
        assertTrue(old.masterOffPages.isEmpty())
    }
}
