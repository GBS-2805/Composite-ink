package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.BoardStore
import com.example.inkstudio.data.PageModel
import com.example.inkstudio.data.ProjectStore
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.Page
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** Phase G1: the page model and the page actions through the ViewModel. */
@RunWith(RobolectricTestRunner::class)
// A phone-size display: the multi-page fit is width-limited, as on the device.
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class PageG1Test {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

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

    // ---- pure rules -------------------------------------------------------------------

    @Test
    fun pageModelNormalizesOldArtboardsToOnePagePerArtboard() {
        val a = Artboard("a1", "One", 0f, 0f, 390f, 700f)
        val b = Artboard("b2", "Two", 500f, 0f, 1080f, 1080f)
        // An old file has artboards but no pages.
        val pages = PageModel.normalize(listOf(a, b), emptyList())
        assertEquals(listOf("a1", "b2"), pages.map { it.id })
        assertEquals("One", pages[0].name)
        assertEquals(390f, pages[0].width, 0.01f)
        assertEquals(24f, pages[0].marginLeft, 0.01f)
        assertEquals(0f, pages[0].bleed, 0.01f)
        assertEquals(1080f, pages[1].width, 0.01f)
        // A stored page keeps its margins and bleed.
        val kept = PageModel.normalize(listOf(a), listOf(Page(id = "a1", name = "Old name", marginTop = 40f, bleed = 6f)))
        assertEquals("One", kept[0].name)
        assertEquals(40f, kept[0].marginTop, 0.01f)
        assertEquals(6f, kept[0].bleed, 0.01f)
    }

    @Test
    fun pageModelLaysOutAndReorders() {
        val a = Artboard("a", "A", 10f, 0f, 400f, 700f)
        val b = Artboard("b", "B", 999f, 5f, 400f, 700f)
        val c = Artboard("c", "C", -50f, 0f, 400f, 700f)
        val laid = PageModel.layOut(listOf(a, b, c))
        assertEquals(listOf(0f, 416f, 832f), laid.map { it.x })
        assertTrue(laid.all { it.y == 0f })
        val pages = listOf(Page("a", "A"), Page("b", "B"), Page("c", "C"))
        assertEquals(listOf("b", "a", "c"), PageModel.reorder(pages, "b", 0).map { it.id })
        assertEquals(listOf("a", "c", "b"), PageModel.reorder(pages, "b", 9).map { it.id })
        assertEquals(listOf("a", "b", "c"), PageModel.reorder(pages, "b", 1).map { it.id })
        assertEquals("Page 1", PageModel.uniqueName("Page 1", emptyList()))
        assertEquals("Page 1 2", PageModel.uniqueName("Page 1", listOf(Page("p", "Page 1"))))
    }

    @Test
    fun pageSizeEditorChangesTheActivePageOnlyAndUndoesInOneStep() {
        val vm = readyVm()
        vm.addPage()
        vm.addPage()
        val s = vm.uiState.value
        assertEquals(3, s.pages.size)
        val second = s.pages[1]
        vm.goToPage(1)
        vm.updatePageSize(second.id, 430f, 932f)
        val after = vm.uiState.value
        assertEquals(430f, after.pages[1].width, 0.01f)
        assertEquals(932f, after.pages[1].height, 0.01f)
        assertEquals("other pages keep their size", 402f, after.pages[0].width, 0.01f)
        assertEquals(874f, after.pages[2].height, 0.01f)
        val ab = after.artboards.first { it.id == second.id }
        assertEquals(430f, ab.width, 0.01f)
        assertEquals(932f, ab.height, 0.01f)
        // Pages re-lay left to right: the third page moved right by the width change.
        val p1 = after.artboards.first { it.id == after.pages[0].id }
        val p2 = after.artboards.first { it.id == second.id }
        val p3 = after.artboards.first { it.id == after.pages[2].id }
        assertEquals(p1.x + 402f + PageModel.GAP, p2.x, 0.01f)
        assertEquals(p2.x + 430f + PageModel.GAP, p3.x, 0.01f)
        // Undo restores the size and the layout in one step.
        vm.undo()
        val u = vm.uiState.value
        assertEquals(402f, u.pages[1].width, 0.01f)
        assertEquals(874f, u.pages[1].height, 0.01f)
        assertEquals(p1.x + 402f + PageModel.GAP, u.artboards.first { it.id == second.id }.x, 0.01f)
        // Redo puts it back.
        vm.redo()
        assertEquals(932f, vm.uiState.value.pages[1].height, 0.01f)
        // Out-of-range values are clamped to the allowed page size.
        vm.updatePageSize(second.id, 10f, 99999f)
        val c = vm.uiState.value
        assertEquals(PageModel.MIN_SIZE, c.pages[1].width, 0.01f)
        assertEquals(PageModel.MAX_SIZE, c.pages[1].height, 0.01f)
        // Presets are offered and the first one is the default phone page.
        assertEquals(390f, PageModel.SIZE_PRESETS.first().width, 0.01f)
        assertEquals(700f, PageModel.SIZE_PRESETS.first().height, 0.01f)
        assertTrue(PageModel.SIZE_PRESETS.size >= 3)
        assertTrue(PageModel.SIZE_PRESETS.all { it.width in PageModel.MIN_SIZE..PageModel.MAX_SIZE && it.height in PageModel.MIN_SIZE..PageModel.MAX_SIZE })
    }

    @Test
    fun oldBoardFileWithoutPagesDecodesAndOpensAsOnePage() {
        // A minimal old project JSON: no "pages" key at all.
        val old = """
            {"nodes":[],"artboards":[{"id":"ab-old","name":"Old board","x":0.0,"y":0.0,"width":390.0,"height":700.0}],
             "activeArtboardId":"ab-old","tokens":{"name":"T","primaryHex":"#111111","accentHex":"#222222","surfaceHex":"#333333","inkHex":"#444444","mutedHex":"#555555","radius":8.0,"spacing":8.0}}
        """.trimIndent()
        val decoded = ProjectStore.decode(old)
        assertNotNull(decoded)
        assertTrue("old file has no stored pages", decoded!!.pages.isEmpty())
        val pages = PageModel.normalize(decoded.artboards, decoded.pages)
        assertEquals(1, pages.size)
        assertEquals("ab-old", pages[0].id)
        assertEquals(390f, pages[0].width, 0.01f)

        val vm = readyVm()
        val s = vm.uiState.value
        assertEquals("starter document opens as one page", 1, s.pages.size)
        assertEquals(s.activeArtboardId, s.pages[0].id)
        assertEquals(0, vm.activePageIndex())
    }

    // ---- page actions through the ViewModel --------------------------------------------

    @Test
    fun addPageIsOneUndoStep() {
        val vm = readyVm()
        val before = vm.uiState.value
        val firstId = before.activeArtboardId
        vm.addPage()
        val s = vm.uiState.value
        assertEquals(2, s.pages.size)
        assertEquals(2, s.artboards.size)
        val second = s.pages[1]
        assertNotEquals(firstId, second.id)
        assertEquals("active page is the new page", second.id, s.activeArtboardId)
        assertEquals(before.artboard.width, second.width, 0.01f)
        assertEquals(before.artboard.height, second.height, 0.01f)
        assertEquals(24f, second.marginLeft, 0.01f)
        assertEquals(0f, second.bleed, 0.01f)
        assertTrue(s.announcement.startsWith("Added page 2 of 2"))
        assertTrue(s.announcementUndoable)
        // Pages are laid out left to right: the new page sits after the first with a gap.
        val b2 = s.artboards[1]
        assertEquals(before.artboard.x + before.artboard.width + PageModel.GAP, b2.x, 0.5f)
        assertTrue("page x ordered", s.artboards[0].x < b2.x)

        vm.undo()
        val u = vm.uiState.value
        assertEquals(1, u.pages.size)
        assertEquals(1, u.artboards.size)
        assertEquals(firstId, u.activeArtboardId)

        vm.redo()
        assertEquals(2, vm.uiState.value.pages.size)
        assertEquals(second.id, vm.uiState.value.activeArtboardId)
    }

    @Test
    fun duplicatePageCopiesLayersAndGroupsRightAfterIt() {
        val vm = readyVm()
        val start = vm.uiState.value
        val shapes = start.nodes.filter { it.type == NodeType.BLOB || it.type == NodeType.CARD }
        assertEquals(2, shapes.size)
        vm.selectNodes(shapes.map { it.id })
        vm.groupSelected()
        val grouped = vm.uiState.value
        val pageNodes = grouped.nodes.filter { it.artboardId == grouped.activeArtboardId || it.artboardId.isBlank() }
        assertTrue("grouped: ${grouped.announcement} ids=${grouped.selectedIds} active=${grouped.activeArtboardId} nodes=${grouped.nodes.map { it.id + ":" + it.artboardId + ":" + it.type }}", grouped.groups.isNotEmpty())
        val gid = grouped.groups.last().id
        val groupedCount = pageNodes.count { it.groupId == gid }
        assertTrue("two grouped shapes", groupedCount == 2)

        vm.duplicatePage()
        val s = vm.uiState.value
        assertEquals(2, s.pages.size)
        val srcIdx = s.pages.indexOfFirst { it.id == start.activeArtboardId }
        val copyPage = s.pages[srcIdx + 1]
        assertEquals("${grouped.pages[0].name} copy".let { it }, copyPage.name)
        assertEquals("copy becomes active", copyPage.id, s.activeArtboardId)
        val copies = s.nodes.filter { it.artboardId == copyPage.id }
        assertEquals("all layers copied", pageNodes.size, copies.size)
        assertTrue("copied layers have new ids", copies.none { c -> pageNodes.any { it.id == c.id } })
        // Group remapped: a new group exists with the same size and the copies point at it.
        assertEquals(2, s.groups.size)
        val newGroup = s.groups.first { it.id != gid }
        assertEquals(2, copies.count { it.groupId == newGroup.id })
        // Original nodes are untouched.
        assertEquals(pageNodes.map { it.id }.toSet(), s.nodes.filter { it.artboardId == start.activeArtboardId }.map { it.id }.toSet())
        assertTrue(s.nodes.any { it.id == shapes[0].id && it.groupId == gid })
        // Copied layers move with their page: each keeps its place inside the new page frame.
        val srcBoard = s.artboards.first { it.id == start.activeArtboardId }
        val copyBoard = s.artboards.first { it.id == copyPage.id }
        val dx = copyBoard.x - srcBoard.x
        assertTrue("copy page moved right", dx > 0f)
        copies.forEachIndexed { i, c ->
            assertEquals(pageNodes[i].x + dx, c.x, 0.01f)
            assertEquals(pageNodes[i].y, c.y, 0.01f)
        }

        vm.undo()
        val u = vm.uiState.value
        assertEquals(1, u.pages.size)
        assertEquals(grouped.nodes.size, u.nodes.size)
        assertEquals(1, u.groups.size)
        assertEquals(start.activeArtboardId, u.activeArtboardId)

        // Duplicate a second time: the name stays unique.
        vm.duplicatePage()
        vm.duplicatePage()
        assertEquals(3, vm.uiState.value.pages.size)
        assertEquals(3, vm.uiState.value.pages.map { it.name }.toSet().size)
    }

    @Test
    fun reorderPageMovesAndUndoRestoresOrder() {
        val vm = readyVm()
        vm.addPage()
        vm.addPage()
        val s = vm.uiState.value
        assertEquals(3, s.pages.size)
        val names = s.pages.map { it.name }
        val active = s.activeArtboardId
        assertEquals(names[2], s.pages.first { it.id == active }.name)

        // Move the last page one place earlier.
        vm.reorderPage(active, -1)
        val moved = vm.uiState.value
        assertEquals(listOf(names[0], names[2], names[1]), moved.pages.map { it.name })
        assertEquals(moved.pages.map { it.id }, moved.artboards.map { it.id })
        assertTrue("artboards follow page order", moved.artboards[0].x < moved.artboards[1].x && moved.artboards[1].x < moved.artboards[2].x)
        assertEquals("Moved page to position 2 of 3", moved.announcement)
        assertTrue(moved.announcementUndoable)

        // Moving the first page earlier does nothing (no history step, no change).
        val first = moved.pages[0].id
        val nodesBefore = moved.nodes
        vm.reorderPage(first, -1)
        assertEquals(listOf(names[0], names[2], names[1]), vm.uiState.value.pages.map { it.name })
        assertEquals(nodesBefore, vm.uiState.value.nodes)

        vm.undo()
        assertEquals(names, vm.uiState.value.pages.map { it.name })
        assertEquals(vm.uiState.value.pages.map { it.id }, vm.uiState.value.artboards.map { it.id })
    }

    @Test
    fun deletePageRemovesItsLayersAndKeepsTheLastPage() {
        val vm = readyVm()
        // Cannot delete the only page.
        val single = vm.uiState.value
        vm.deletePage()
        assertEquals(1, vm.uiState.value.pages.size)
        assertEquals("Keep at least one page", vm.uiState.value.announcement)
        assertFalse(vm.uiState.value.canUndo && vm.uiState.value.announcementUndoable)

        // Add a page with a shape on it, then delete that page.
        vm.addPage()
        val addedId = vm.uiState.value.activeArtboardId
        vm.addNode(
            com.example.inkstudio.model.SceneNode(
                id = "pg_del_rect", name = "pg_del_rect", type = NodeType.RECT,
                x = 30f, y = 30f, width = 60f, height = 40f, artboardId = addedId
            )
        )
        assertTrue(vm.uiState.value.nodes.any { it.id == "pg_del_rect" })
        vm.deletePage()
        val s = vm.uiState.value
        assertEquals(1, s.pages.size)
        assertEquals(single.activeArtboardId, s.activeArtboardId)
        assertTrue("layers on the deleted page are gone", s.nodes.none { it.id == "pg_del_rect" })
        assertTrue(s.announcement.startsWith("Deleted "))
        assertTrue(s.announcementUndoable)

        vm.undo()
        val u = vm.uiState.value
        assertEquals(2, u.pages.size)
        assertEquals(addedId, u.activeArtboardId)
        assertTrue(u.nodes.any { it.id == "pg_del_rect" })
    }

    @Test
    fun marginsAndBleedUndoAndSwitchPageFits() {
        val vm = readyVm()
        // Plain page so the single-page fit is not pinned by the iPhone frame band.
        vm.setDevice("")
        val s0 = vm.uiState.value
        val singleZoom = s0.viewport.zoom
        val pageId = s0.pages[0].id

        vm.updatePageMargins(pageId, margin = 48f)
        assertEquals(48f, vm.uiState.value.pages[0].marginLeft, 0.01f)
        vm.updatePageMargins(pageId, bleed = 12f)
        assertEquals(12f, vm.uiState.value.pages[0].bleed, 0.01f)
        assertEquals(48f, vm.uiState.value.pages[0].marginTop, 0.01f)
        assertEquals("Page margins 48 px, bleed 12 px", vm.uiState.value.announcement)
        vm.undo()
        assertEquals(0f, vm.uiState.value.pages[0].bleed, 0.01f)
        assertEquals(48f, vm.uiState.value.pages[0].marginLeft, 0.01f)
        vm.undo()
        assertEquals(24f, vm.uiState.value.pages[0].marginLeft, 0.01f)

        // Two pages: the fit never zooms in past the single-page fit and still fits the page.
        vm.addPage()
        val multi = vm.uiState.value
        assertEquals(2, multi.pages.size)
        assertTrue("multi-page fit does not zoom in (${multi.viewport.zoom} vs $singleZoom)", multi.viewport.zoom <= singleZoom + 0.0001f)
        val band = multi.canvasHeightDp - com.example.inkstudio.ui.canvas.CanvasViewportMath.DEVICE_BOTTOM_ROOM - com.example.inkstudio.ui.canvas.CanvasViewportMath.DEVICE_BAND_TOP
        assertTrue("page fits the band", multi.viewport.zoom * multi.artboard.height <= band + 0.01f)

        // Arrows and swipe call the same functions. Select a layer first: a page change clears it.
        vm.previousPage()
        val back = vm.uiState.value
        assertEquals(pageId, back.activeArtboardId)
        assertEquals("Page 1 of 2", back.announcement)
        val onFirst = back.nodes.first { it.artboardId == pageId }
        vm.selectNodes(listOf(onFirst.id))
        assertTrue(vm.uiState.value.selectedIds.isNotEmpty())
        vm.nextPage()
        val forward = vm.uiState.value
        assertEquals(multi.pages[1].id, forward.activeArtboardId)
        assertTrue("selection cleared by page change", forward.selectedIds.isEmpty())
        vm.previousPage()
        vm.previousPage() // already first: no-op
        assertEquals(pageId, vm.uiState.value.activeArtboardId)
        vm.nextPage()
        assertEquals(multi.pages[1].id, vm.uiState.value.activeArtboardId)
        vm.nextPage() // already last: no-op
        assertEquals(multi.pages[1].id, vm.uiState.value.activeArtboardId)
        vm.goToPage(99)
        assertEquals(multi.pages[1].id, vm.uiState.value.activeArtboardId)
        // The title reads "2 / 2": active index is the last page.
        assertEquals(1, vm.activePageIndex())
        assertEquals(2, vm.uiState.value.pages.size)
    }

    @Test
    fun pagesSurviveSaveAndReload() {
        val vm = readyVm()
        vm.addPage()
        vm.duplicatePage()
        vm.updatePageMargins(vm.uiState.value.activeArtboardId, margin = 32f, bleed = 8f)
        val expected = vm.uiState.value.pages
        assertEquals(3, expected.size)
        // Autosave runs shortly after the last change on the IO dispatcher and writes
        // the board file (the legacy project.json copy is no longer written each save).
        val deadline = System.currentTimeMillis() + 15_000
        var saved: ProjectStoreSnapshot? = null
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60))
            val activeId = BoardStore.readIndex(app)?.activeId
            val snap = activeId?.let { BoardStore.loadBoard(app, it) }?.project
            if (snap != null && snap.pages.size == 3) { saved = ProjectStoreSnapshot(snap.pages); break }
            Thread.sleep(30)
        }
        assertNotNull("pages were saved", saved)
        assertEquals(expected.map { it.id }, saved!!.pages.map { it.id })
        assertEquals(32f, saved.pages[2].marginLeft, 0.01f)
        assertEquals(8f, saved.pages[2].bleed, 0.01f)
        // A fresh ViewModel reads the saved document back.
        val again = readyVm()
        assertEquals(expected.map { it.id }, again.uiState.value.pages.map { it.id })
        assertNull(again.uiState.value.pages.firstOrNull { it.bleed != 0f && it.id != expected[2].id })
    }

    private data class ProjectStoreSnapshot(val pages: List<Page>)
}
