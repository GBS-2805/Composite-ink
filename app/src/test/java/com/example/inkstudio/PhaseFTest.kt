package com.example.inkstudio

import android.app.Application
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.model.AlignMode
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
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
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.Duration
import java.util.zip.CRC32
import java.util.zip.Deflater

/** Phase F item 11: multi-select long-press decision and image trace through the ViewModel. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PhaseFTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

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

    private fun shapes(vm: StudioViewModel) = vm.uiState.value.nodes.filter {
        it.type == NodeType.RECT || it.type == NodeType.BLOB || it.type == NodeType.PATH
    }

    /** Minimal PNG encoder: 8-bit RGBA, filter 0, zlib IDAT. argb is 0xAARRGGBB per pixel. */
    private fun png(w: Int, h: Int, argb: (Int, Int) -> Int): ByteArray {
        fun be32(v: Int) = byteArrayOf((v ushr 24).toByte(), (v ushr 16).toByte(), (v ushr 8).toByte(), v.toByte())
        fun chunk(type: String, data: ByteArray): ByteArray {
            val out = ByteArrayOutputStream()
            out.write(be32(data.size))
            val t = type.toByteArray(Charsets.US_ASCII)
            out.write(t)
            out.write(data)
            val crc = CRC32()
            crc.update(t)
            crc.update(data)
            out.write(be32(crc.value.toInt()))
            return out.toByteArray()
        }
        val raw = ByteArrayOutputStream()
        for (y in 0 until h) {
            raw.write(0)
            for (x in 0 until w) {
                val c = argb(x, y)
                raw.write((c ushr 16) and 0xFF)
                raw.write((c ushr 8) and 0xFF)
                raw.write(c and 0xFF)
                raw.write((c ushr 24) and 0xFF)
            }
        }
        val def = Deflater()
        def.setInput(raw.toByteArray())
        def.finish()
        val z = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!def.finished()) z.write(buf, 0, def.deflate(buf))
        def.end()
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
        val ihdr = ByteArrayOutputStream()
        ihdr.write(be32(w)); ihdr.write(be32(h))
        ihdr.write(byteArrayOf(8, 6, 0, 0, 0))
        out.write(chunk("IHDR", ihdr.toByteArray()))
        out.write(chunk("IDAT", z.toByteArray()))
        out.write(chunk("IEND", ByteArray(0)))
        return out.toByteArray()
    }

    private fun addImage(vm: StudioViewModel, id: String, w: Int = 64, h: Int = 64): SceneNode {
        // White background, blue ring (outer 8..55, inner 24..39), red fill inside the ring.
        val bytes = png(w, h) { x, y ->
            val inOuter = x in 8..55 && y in 8..55
            val inInner = x in 24..39 && y in 24..39
            when {
                inInner -> 0xFFE02020.toInt()
                inOuter -> 0xFF2040E0.toInt()
                else -> 0xFFFFFFFF.toInt()
            }
        }
        val uri = Uri.parse("file:///data/user/0/com.aistudio.inkstudio.mlabkx/files/images/$id.png")
        shadowOf(app.contentResolver).registerInputStream(uri, ByteArrayInputStream(bytes))
        val node = SceneNode(
            id = id,
            name = "Logo $id",
            type = NodeType.IMAGE,
            x = 40f,
            y = 40f,
            width = 120f,
            height = 120f,
            imageUri = uri.toString(),
            imageFit = "fit"
        )
        vm.addNode(node)
        return vm.uiState.value.nodes.first { it.id == id }
    }

    private fun waitTrace(vm: StudioViewModel): Boolean {
        val deadline = System.currentTimeMillis() + 30_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(40))
            if (!vm.uiState.value.traceBusy) return true
            Thread.sleep(20)
        }
        return false
    }

    @Test
    fun longPressToggleAddsKeepsAndRemovesWithRealCount() {
        val vm = readyVm()
        val a = SceneNode(id = "ms_a", name = "ms_a", type = NodeType.RECT, x = 60f, y = 60f, width = 80f, height = 60f)
        val b = SceneNode(id = "ms_b", name = "ms_b", type = NodeType.RECT, x = 200f, y = 160f, width = 80f, height = 60f)
        vm.addNode(a)
        vm.addNode(b)
        vm.selectNodes(listOf(a.id))
        assertEquals(listOf(a.id), vm.uiState.value.selectedIds)

        // Long-press on an unselected item adds it and keeps the existing selection.
        vm.toggleSelection(listOf(b.id), add = true)
        assertEquals(listOf(a.id, b.id), vm.uiState.value.selectedIds)
        assertEquals("Added, 2 selected", vm.uiState.value.announcement)

        // The count chip commands work for 2 items: align left moves both to the same x.
        vm.alignSelection(AlignMode.LEFT)
        val afterAlign = vm.uiState.value.nodes
        val ax = afterAlign.first { it.id == a.id }.x
        val bx = afterAlign.first { it.id == b.id }.x
        assertEquals(ax, bx, 0.01f)

        // Long-press on a selected item removes it, the rest stays selected.
        vm.selectNodes(listOf(a.id, b.id))
        vm.toggleSelection(listOf(b.id), add = false)
        assertEquals(listOf(a.id), vm.uiState.value.selectedIds)
        assertEquals("Removed, 1 selected", vm.uiState.value.announcement)

        // Removing the last one leaves nothing selected.
        vm.toggleSelection(listOf(a.id), add = false)
        assertTrue(vm.uiState.value.selectedIds.isEmpty())
        assertEquals("Removed, 0 selected", vm.uiState.value.announcement)

        // A normal tap is unchanged: selects one, clears the rest.
        vm.selectNodes(listOf(a.id, b.id))
        vm.selectNodes(listOf(a.id))
        assertEquals(listOf(a.id), vm.uiState.value.selectedIds)
    }

    @Test
    fun traceRingImageMakesCompoundGroupAndUndoRemovesItInOneStep() {
        val vm = readyVm()
        val img = addImage(vm, "img_trace_ring")
        val beforeCount = vm.uiState.value.nodes.size
        val beforeGroups = vm.uiState.value.groups.size
        vm.selectNodes(listOf(img.id))

        // 3 colours: white background, blue ring, red inner square; the background is removed.
        vm.setTraceColors(img.id, 3)
        vm.setTraceRemoveBackground(img.id, true)
        vm.traceSelectedImage()
        assertTrue("trace finished in time", waitTrace(vm))
        val s = vm.uiState.value

        // The original image is hidden, not deleted, and grouped with the trace.
        val original = s.nodes.first { it.id == img.id }
        assertFalse(original.visible)
        val gid = original.groupId
        assertNotNull(gid)
        val traced = s.nodes.filter { it.groupId == gid && it.id != img.id }
        assertEquals("blue ring + red inner square after background removal", 2, traced.size)
        assertEquals(s.nodes.indexOf(original) + 1, s.nodes.indexOf(traced.first()))
        assertEquals("one group for the trace", beforeGroups + 1, s.groups.size)
        assertTrue(s.groups.any { it.id == gid && it.name.startsWith("Trace") })
        assertTrue(traced.all { it.type == NodeType.PATH && it.evenOddFill && it.closed })
        assertTrue(traced.all { it.x == img.x && it.y == img.y && it.width == img.width && it.height == img.height })
        assertEquals(traced.map { it.id }, s.selectedIds)
        assertEquals("Traced 2 colours", s.announcement)
        assertTrue(s.announcementUndoable)
        assertTrue(s.traceMessage.contains("colours"))

        // The ring colour has a compound path with a hole (extra contour) and even-odd fill.
        val ring = traced.first { t -> (t.extraContours?.isNotEmpty() == true) }
        assertTrue((ring.anchors?.size ?: 0) >= 3)
        // The ring colour is the blue-dominant one; the inner square is the red one.
        fun rgbOf(n: SceneNode): Int = n.fill.solidHex.trimStart('#').toInt(16)
        val blue = traced.firstOrNull { n -> val c = rgbOf(n); ((c ushr 16) and 0xFF) < (c and 0xFF) }
        val red = traced.firstOrNull { n -> val c = rgbOf(n); ((c ushr 16) and 0xFF) > (c and 0xFF) }
        assertNotNull("blue ring layer exists", blue)
        assertNotNull("red inner layer exists", red)
        assertEquals("ring has the hole", 1, blue!!.extraContours?.size)
        assertNull("inner square has no hole", red!!.extraContours)
        // Aspect ratio: the 120x120 box maps the 64x64 grid 1:1, so the ring is 48 px wide in a 64 px grid.
        val xs = blue!!.anchors!!.map { it.x }
        val ringW = xs.maxOrNull()!! - xs.minOrNull()!!
        // Blue spans pixel 8..55 of the 64 px grid -> ~90 px in the 120 px box.
        assertTrue("ring width $ringW in local box", ringW in 84f..96f)
        // The hole is the red square: 16 px wide in the grid -> ~30 px in the box.
        val hole = blue.extraContours!!.first().map { it.x }
        val holeW = hole.maxOrNull()!! - hole.minOrNull()!!
        assertTrue("hole width $holeW in local box", holeW in 24f..36f)

        // Undo removes the whole group in one step and restores the original image.
        vm.undo()
        val u = vm.uiState.value
        assertEquals(beforeCount, u.nodes.size)
        assertEquals(beforeGroups, u.groups.size)
        val restored = u.nodes.first { it.id == img.id }
        assertTrue(restored.visible)
        assertNull(restored.groupId)
        assertEquals(listOf(img.id), u.selectedIds)
    }

    @Test
    fun traceSettingsAreRememberedPerImageId() {
        val vm = readyVm()
        val imgA = addImage(vm, "img_trace_a")
        val imgB = addImage(vm, "img_trace_b")
        assertEquals(4, vm.traceSettingsOf(imgA.id).colors)
        assertTrue(vm.traceSettingsOf(imgA.id).smooth)

        vm.setTraceColors(imgA.id, 8)
        vm.setTraceHighDetail(imgA.id, true)
        vm.setTraceRemoveBackground(imgA.id, true)
        vm.setTraceSmooth(imgA.id, false)
        val saved = vm.traceSettingsOf(imgA.id)
        assertEquals(8, saved.colors)
        assertTrue(saved.highDetail)
        assertTrue(saved.removeBackground)
        assertFalse(saved.smooth)
        // Other images keep their own settings.
        assertEquals(4, vm.traceSettingsOf(imgB.id).colors)
        assertFalse(vm.traceSettingsOf(imgB.id).highDetail)
        // Stored in the persisted settings map.
        assertTrue(vm.uiState.value.imageTrace.containsKey(imgA.id))
        assertEquals("8,1,1,0", vm.uiState.value.imageTrace[imgA.id])
        // The save runs on the IO dispatcher: wait for the settings file to hold the entry.
        val deadline = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < deadline &&
            !com.example.inkstudio.data.AppSettingsStore.load(app).imageTrace.containsKey(imgA.id)
        ) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(40))
            Thread.sleep(20)
        }
        // A new ViewModel reads the saved settings back from disk (the app settings load a
        // moment after the board state, so wait for them).
        val again = readyVm()
        val settingsDeadline = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < settingsDeadline && !again.uiState.value.imageTrace.containsKey(imgA.id)) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60))
            Thread.sleep(30)
        }
        assertEquals(8, again.traceSettingsOf(imgA.id).colors)
        assertTrue(again.traceSettingsOf(imgA.id).highDetail)
    }

    @Test
    fun traceWithoutImageReportsFailureCleanly() {
        val vm = readyVm()
        val rect = shapes(vm).first()
        vm.selectNodes(listOf(rect.id))
        vm.traceSelectedImage()
        assertFalse(vm.uiState.value.traceBusy)
        assertEquals("Select one image to trace", vm.uiState.value.announcement)
        assertNull(vm.uiState.value.traceMessage.takeIf { it.isNotBlank() })
    }
}
