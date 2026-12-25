package com.example.inkstudio

import android.app.Application
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.AssetLinks
import com.example.inkstudio.data.Preflight
import com.example.inkstudio.data.TextFlow
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.Page
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.TextStory
import com.example.inkstudio.ui.theme.StudioFonts
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.Duration

/** Phase G7: preflight checks (one per kind) and the stop / continue rules. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class PreflightG7Test {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private val boards = listOf(
        Artboard("p1", "Page 1", x = 0f, y = 0f, width = 390f, height = 600f),
        Artboard("p2", "Page 2", x = 0f, y = 700f, width = 390f, height = 600f)
    )
    private val pages = listOf(Page("p1", "Page 1"), Page("p2", "Page 2"))

    private fun frame(
        id: String, storyId: String, page: String,
        x: Float = 20f, y: Float = 20f, w: Float = 120f, h: Float = 40f,
        fontSize: Float = 20f, font: String = "Sans", text: String = ""
    ) = SceneNode(
        id = id, name = "Frame $id", type = NodeType.TEXT, x = x, y = y, width = w, height = h,
        storyId = storyId, text = text, fontSize = fontSize, lineHeightMultiplier = 1.25f,
        fontFamily = font, artboardId = page
    )

    private fun image(id: String, page: String, x: Float = 10f, y: Float = 10f, w: Float = 100f, h: Float = 80f, uri: String = "") =
        SceneNode(id = id, name = "Photo $id", type = NodeType.IMAGE, x = x, y = y, width = w, height = h, imageUri = uri, artboardId = page)

    private fun source(
        nodes: List<SceneNode>,
        stories: List<TextStory> = emptyList(),
        linkMissing: (SceneNode) -> Boolean = { false },
        fontKnown: (String) -> Boolean = { StudioFonts.isKnown(it) }
    ) = Preflight.Source(
        nodes = nodes, stories = stories, artboards = boards, pages = pages,
        flows = TextFlow.flowsOf(stories, nodes), linkMissing = linkMissing, fontKnown = fontKnown
    )

    private fun tempFile(name: String, bytes: ByteArray): File {
        val dir = File(app.cacheDir, "preflight-test").apply { mkdirs() }
        return File(dir, name).apply { writeBytes(bytes) }
    }

    @Test
    fun oversetTextIsReportedOnItsPageAndTheFitFixClearsIt() {
        val long = "Ink Studio text flow keeps every line inside its frame and moves the rest to the next frame, so overset text is easy to spot before export."
        val fit = "Short text."
        val fOverset = frame("f1", "s1", "p1", x = 20f, y = 20f, w = 300f, h = 100f)
        val fOk = frame("f2", "s2", "p2", x = 20f, y = 720f, w = 300f, h = 200f)
        val stories = listOf(TextStory("s1", long), TextStory("s2", fit))
        val nodes = listOf(fOverset, fOk)
        val items = Preflight.run(source(nodes, stories))
        val overset = items.single { it.kind == Preflight.OVERSET }
        assertEquals("p1", overset.pageId)
        assertEquals(1, overset.pageNumber)
        assertEquals("f1", overset.nodeId)
        assertEquals("Fit text", overset.fixLabel)
        assertTrue(overset.detail.contains("Page 1"))
        assertTrue("the fitting story is not reported", items.none { it.nodeId == "f2" })

        // The fix: shrink the font until the story fits in the frame.
        val frames = TextFlow.framesOf(nodes).filter { it.id == "f1" }
        val fixedSize = Preflight.fitFontSize(stories[0], frames, 20f)
        assertTrue("font shrinks", fixedSize < 20f)
        assertTrue(fixedSize >= Preflight.MIN_FONT_SIZE)
        val fixedNodes = nodes.map { if (it.id == "f1") it.copy(fontSize = fixedSize) else it }
        val flow = TextFlow.flow(stories[0], TextFlow.framesOf(fixedNodes).filter { it.id == "f1" })
        assertFalse("the story fits at the fixed size", flow.isOverset)
        assertTrue("no overset item after the fix", Preflight.run(source(fixedNodes, stories)).none { it.kind == Preflight.OVERSET })
    }

    @Test
    fun missingLinkIsReportedAndTheEmbedFixClearsIt() {
        // The link is recorded while the file exists; then the file is moved away.
        val gone = tempFile("gone-${System.nanoTime()}.png", ByteArray(8) { 1 })
        val uri = Uri.fromFile(gone).toString()
        val linked = AssetLinks.withSource(image("img1", "p1", uri = uri), { n -> AssetLinks.probeUri(app, n.imageUri) })
        assertTrue(AssetLinks.isLink(linked))
        assertTrue(gone.delete())
        val missing = { n: SceneNode -> AssetLinks.probeUri(app, n.imageUri) == null }
        val items = Preflight.run(source(listOf(linked), linkMissing = missing))
        val item = items.single { it.kind == Preflight.MISSING_LINK }
        assertEquals("img1", item.nodeId)
        assertEquals("Embed copy", item.fixLabel)

        // A link whose file can be read is fine.
        val okFile = tempFile("ok-${System.nanoTime()}.png", ByteArray(8) { 1 })
        val okNode = AssetLinks.withSource(image("img2", "p1", uri = Uri.fromFile(okFile).toString()), { n -> AssetLinks.probeUri(app, n.imageUri) })
        assertTrue(Preflight.run(source(listOf(okNode), linkMissing = missing)).none { it.kind == Preflight.MISSING_LINK })

        // The fix: embed the copy; the item is gone and the image is no longer a link.
        val embedded = AssetLinks.embedded(linked)
        assertFalse(AssetLinks.isLink(embedded))
        assertTrue(Preflight.run(source(listOf(embedded), linkMissing = missing)).isEmpty())
    }

    @Test
    fun missingFontIsReportedAndTheDefaultFontFixClearsIt() {
        assertTrue(StudioFonts.isKnown("Sans"))
        assertTrue(StudioFonts.isKnown("Inter"))
        assertFalse(StudioFonts.isKnown("Comic Sans MS"))
        val bad = frame("t1", "s1", "p1", w = 300f, h = 120f, font = "Comic Sans MS")
        val good = frame("t2", "s2", "p1", x = 20f, y = 200f, w = 300f, h = 120f, font = "Inter")
        val stories = listOf(TextStory("s1", "Hello"), TextStory("s2", "Hello"))
        val items = Preflight.run(source(listOf(bad, good), stories))
        val item = items.single { it.kind == Preflight.MISSING_FONT }
        assertEquals("t1", item.nodeId)
        assertEquals("Use Sans", item.fixLabel)
        assertTrue(item.detail.contains("Comic Sans MS"))
        val fixed = listOf(bad.copy(fontFamily = Preflight.DEFAULT_FONT), good)
        assertTrue(Preflight.run(source(fixed, stories)).none { it.kind == Preflight.MISSING_FONT })
    }

    @Test
    fun emptyFramesAreReportedForBlankOrMissingStories() {
        val blank = frame("e1", "s1", "p1")
        val missingStory = frame("e2", "s2", "p1", x = 20f, y = 200f)
        val filled = frame("e3", "s3", "p1", x = 20f, y = 300f, w = 300f, h = 120f)
        val stories = listOf(TextStory("s1", "   "), TextStory("s3", "Some text"))
        val items = Preflight.run(source(listOf(blank, missingStory, filled), stories))
        val empty = items.filter { it.kind == Preflight.EMPTY_FRAME }
        assertEquals(listOf("e1", "e2"), empty.map { it.nodeId })
        assertEquals("Remove frame", empty.first().fixLabel)

        // The fix: removing the frame (and its unused story) clears the item.
        val rest = listOf(missingStory, filled)
        val restStories = stories.filter { it.id != "s1" }
        assertTrue(Preflight.run(source(rest, restStories)).none { it.kind == Preflight.EMPTY_FRAME && it.nodeId == "e1" })
    }

    @Test
    fun imagePastThePageEdgeIsReportedAndFitToPageClearsIt() {
        val left = image("i1", "p1", x = -20f, y = 10f, w = 100f, h = 80f)
        val bottom = image("i2", "p2", x = 100f, y = 630f, w = 100f, h = 80f)
        val huge = image("i3", "p1", x = 0f, y = 200f, w = 600f, h = 400f)
        val inside = image("i4", "p1", x = 10f, y = 400f, w = 100f, h = 80f)
        val items = Preflight.run(source(listOf(left, bottom, huge, inside)))
        val bleed = items.filter { it.kind == Preflight.IMAGE_BLEED }
        // Page 1 nodes first (i1, i3), then page 2 (i2).
        assertEquals(listOf("i1", "i3", "i2"), bleed.map { it.nodeId })
        assertEquals("Fit to page", bleed.first().fixLabel)
        assertEquals("p2", bleed[2].pageId)
        assertEquals(2, bleed[2].pageNumber)

        // The fix: scale down to the page and move inside it.
        val board = boards[0]
        listOf(left to "i1", huge to "i3").forEach { (node, _) ->
            val fitted = Preflight.fitInsidePage(node, board)
            assertFalse("fitted image is inside the page", Preflight.bleedsPastPage(fitted, board))
            assertTrue(fitted.x >= board.x && fitted.y >= board.y)
            assertTrue(fitted.x + fitted.width <= board.x + board.width + 0.01f)
            assertTrue(fitted.y + fitted.height <= board.y + board.height + 0.01f)
            assertTrue("aspect ratio is kept", kotlin.math.abs(fitted.width / fitted.height - node.width / node.height) < 0.01f)
        }
        val fixedBottom = Preflight.fitInsidePage(bottom, boards[1])
        assertFalse(Preflight.bleedsPastPage(fixedBottom, boards[1]))
        assertTrue(Preflight.run(source(listOf(inside))).none { it.kind == Preflight.IMAGE_BLEED })
    }

    @Test
    fun exportStopsWhileAnItemIsUnresolvedAndContinuesWhenItIsIgnoredOrDefault() {
        val long = "Ink Studio text flow keeps every line inside its frame and moves the rest to the next frame, so overset text is easy to spot before export."
        // The image is linked while its file exists, then the file is moved away.
        val goneFile = tempFile("gone-${System.nanoTime()}.png", ByteArray(8) { 1 })
        val linked = AssetLinks.withSource(image("i1", "p1", uri = Uri.fromFile(goneFile).toString()), { n -> AssetLinks.probeUri(app, n.imageUri) })
        assertTrue(AssetLinks.isLink(linked))
        assertTrue(goneFile.delete())
        val nodes = listOf(
            frame("f1", "s1", "p1"),
            linked.copy(x = -30f),
            frame("f2", "s2", "p1", x = 20f, y = 200f, w = 150f, h = 60f, font = "No Such Font")
        )
        val stories = listOf(TextStory("s1", long), TextStory("s2", "Overset body copy that cannot fit this small frame at all, not even close."))
        val items = Preflight.run(source(nodes, stories, linkMissing = { n -> AssetLinks.probeUri(app, n.imageUri) == null }))
        assertEquals(
            setOf(Preflight.OVERSET, Preflight.MISSING_LINK, Preflight.MISSING_FONT, Preflight.IMAGE_BLEED),
            items.map { it.kind }.toSet()
        )
        assertEquals(5, items.size) // two overset frames, one missing link, one missing font, one image past the edge
        assertEquals(items.size, Preflight.blocking(items, emptySet()).size)
        assertFalse(Preflight.canExport(items, emptySet()))

        // One ignored item: export still stops.
        val one = setOf(items.first().id)
        assertEquals(items.size - 1, Preflight.blocking(items, one).size)
        assertFalse(Preflight.canExport(items, one))

        // Every item ignored: export may run.
        val all = items.map { it.id }.toSet()
        assertEquals(0, Preflight.blocking(items, all).size)
        assertTrue(Preflight.canExport(items, all))

        // Ignoring an id that is gone does not hide a new item.
        assertFalse(Preflight.canExport(items, setOf("stale-id")))
        // A refreshed list keeps an ignored item ignored: the item id is stable.
        val again = Preflight.run(source(nodes, stories, linkMissing = { n -> AssetLinks.probeUri(app, n.imageUri) == null }))
        assertEquals(items.map { it.id }, again.map { it.id })

        // A fix removes the item, so the export can run with nothing ignored.
        val fixedNodes = nodes.map { n ->
            when (n.id) {
                "i1" -> AssetLinks.embedded(Preflight.fitInsidePage(n, boards[0]))
                "f2" -> n.copy(fontFamily = Preflight.DEFAULT_FONT, height = 400f)
                "f1" -> n.copy(fontSize = 8f, width = 300f, height = 300f)
                else -> n
            }
        }
        assertTrue(Preflight.run(source(fixedNodes, stories, linkMissing = { n -> AssetLinks.probeUri(app, n.imageUri) == null })).isEmpty())
    }

    private fun readyVm(): StudioViewModel {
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
    fun viewModelStopsExportUntilTheOversetIsFixedOrIgnoredAndTheFixIsOneUndoStep() {
        val vm = readyVm()
        val ab = vm.uiState.value.artboard
        val long = "Ink Studio text flow keeps every line inside its frame and moves the rest to the next frame, so overset text is easy to spot before export."
        vm.addNode(
            SceneNode(
                id = "pfFrame", name = "Overset", type = NodeType.TEXT, x = 20f, y = 20f, width = 300f, height = 100f,
                storyId = "pfStory", text = long, fontSize = 20f, lineHeightMultiplier = 1.25f, fontFamily = "Sans", artboardId = ab.id
            )
        )
        shadowOf(Looper.getMainLooper()).idle()
        val items = vm.preflightItems()
        val overset = items.firstOrNull { it.kind == Preflight.OVERSET && it.nodeId == "pfFrame" }
        assertNotNull("the overset frame is found", overset)

        // Export stops while the item is unresolved and not ignored.
        var ran = 0
        vm.requestExport("PDF") { ran++ }
        assertEquals("export does not run while an item blocks", 0, ran)
        assertTrue(vm.uiState.value.preflightOpen)

        // Ignore: the item no longer blocks; continuing runs the held export.
        vm.ignorePreflightItem(overset!!.id)
        assertTrue(Preflight.canExport(items, vm.uiState.value.preflightIgnored))
        vm.continuePreflight()
        assertEquals("export runs after the ignore", 1, ran)
        assertFalse(vm.uiState.value.preflightOpen)
        assertTrue("the ignore list is cleared after the export", vm.uiState.value.preflightIgnored.isEmpty())

        // Cancel: the export is dropped, nothing runs.
        vm.requestExport("PDF") { ran++ }
        assertTrue(vm.uiState.value.preflightOpen)
        vm.cancelPreflight()
        assertFalse(vm.uiState.value.preflightOpen)
        vm.continuePreflight()
        assertEquals("a cancelled export never runs", 1, ran)

        // Fix: font shrinks until the story fits; one undo step; then export runs at once.
        vm.fixPreflightItem(overset)
        val size = vm.uiState.value.nodes.first { it.id == "pfFrame" }.fontSize
        assertTrue("the font size went down", size < 20f)
        assertNull("no overset item after the fix", vm.preflightItems().firstOrNull { it.kind == Preflight.OVERSET && it.nodeId == "pfFrame" })
        vm.requestExport("PDF") { ran++ }
        assertEquals("export continues automatically when nothing is left", 2, ran)
        assertFalse(vm.uiState.value.preflightOpen)
        vm.undo()
        assertEquals(20f, vm.uiState.value.nodes.first { it.id == "pfFrame" }.fontSize)
        vm.redo()
        assertEquals(size, vm.uiState.value.nodes.first { it.id == "pfFrame" }.fontSize)
    }
}
