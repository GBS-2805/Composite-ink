package com.example.inkstudio

import android.app.Application
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.AssetLinks
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.data.ProjectStore
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.Duration

/** Phase G6: linked assets: status by checksum or modified time, relink, embed, open with a missing file. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class LinksG6Test {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun tempFile(name: String, bytes: ByteArray): File {
        val dir = File(app.cacheDir, "links-test").apply { mkdirs() }
        val f = File(dir, name)
        f.writeBytes(bytes)
        return f
    }

    private fun imageNode(id: String, uri: String, page: String, sourceId: String? = null) = SceneNode(
        id = id, name = "Photo", type = NodeType.IMAGE, x = 10f, y = 10f, width = 100f, height = 80f,
        fill = FillValue("#27272A"), imageUri = uri, artboardId = page, assetSourceId = sourceId
    )

    private fun probe(n: SceneNode) = AssetLinks.probeUri(app, n.imageUri)

    @Test
    fun statusFollowsTheChecksum() {
        val f = tempFile("photo-one.png", ByteArray(64) { 1 })
        val placed = AssetLinks.withSource(imageNode("img1", Uri.fromFile(f).toString(), "p1"), ::probe)
        assertTrue("a placed image keeps its source id", placed.assetSourceId == Uri.fromFile(f).toString())
        assertTrue(placed.assetChecksum!!.isNotBlank())
        assertTrue(placed.assetModifiedMs > 0L)
        assertEquals(AssetLinks.OK, AssetLinks.statusOf(placed, ::probe))

        // The source file is replaced by different bytes: the checksum no longer matches.
        f.writeBytes(ByteArray(64) { 2 })
        assertEquals(AssetLinks.CHANGED, AssetLinks.statusOf(placed, ::probe))
        // Same bytes again: ok. The modified time alone does not matter when a checksum is kept.
        f.writeBytes(ByteArray(64) { 1 })
        f.setLastModified(f.lastModified() + 60_000)
        assertEquals(AssetLinks.OK, AssetLinks.statusOf(placed, ::probe))
        // The source file is moved away: missing.
        val moved = File(f.parentFile, "moved.png")
        assertTrue(f.renameTo(moved))
        assertEquals(AssetLinks.MISSING, AssetLinks.statusOf(placed, ::probe))
        assertNull(AssetLinks.probeUri(app, Uri.fromFile(f).toString()))
    }

    @Test
    fun statusFallsBackToModifiedTimeWhenNoChecksumWasKept() {
        val f = tempFile("photo-two.png", ByteArray(32) { 7 })
        val placed = AssetLinks.withSource(imageNode("img2", Uri.fromFile(f).toString(), "p1"), ::probe)
        val noChecksum = placed.copy(assetChecksum = null, assetModifiedMs = f.lastModified())
        assertEquals(AssetLinks.OK, AssetLinks.statusOf(noChecksum, ::probe))
        f.setLastModified(f.lastModified() + 5_000)
        assertEquals(AssetLinks.CHANGED, AssetLinks.statusOf(noChecksum, ::probe))
        // A node that is not a link is always ok, even without a readable file.
        val plain = imageNode("img3", Uri.fromFile(File(app.cacheDir, "nope.png")).toString(), "p1", sourceId = null)
        assertEquals(AssetLinks.OK, AssetLinks.statusOf(plain, ::probe))
        assertFalse(AssetLinks.isLink(plain))
    }

    @Test
    fun linkAllRunsInOnePassAndHonorsSkipPolicies() {
        val f1 = tempFile("pass-one.png", ByteArray(8) { 1 })
        val f2 = tempFile("pass-two.png", ByteArray(8) { 2 })
        val uri1 = Uri.fromFile(f1).toString()
        val uri2 = Uri.fromFile(f2).toString()
        val named = imageNode("a", uri1, "p1")
        val blank = imageNode("b", uri2, "p1").copy(name = " ")
        val existing = imageNode("c", uri2, "p1", sourceId = "old-source")
        val rect = SceneNode(id = "r", name = "Rect", type = NodeType.RECT, x = 0f, y = 0f, width = 10f, height = 10f)
        var probes = 0
        val countedProbe: (SceneNode) -> AssetLinks.SourceState? = { n -> probes++; probe(n) }

        val all = AssetLinks.linkAll(listOf(named, blank, existing, rect), countedProbe, AssetLinks.MediaLinkPolicy.LINK_ALL)
        assertEquals(listOf("a", "b", "c", "r"), all.map { it.id })
        assertEquals("linked nodes and unlinked images are probed; the existing link is not", 2, probes)
        assertEquals(uri1, all[0].assetSourceId)
        assertEquals(uri2, all[1].assetSourceId)
        assertEquals("an existing link keeps its source", "old-source", all[2].assetSourceId)
        assertFalse(AssetLinks.isLink(all[3]))

        val skipExisting = AssetLinks.linkAll(
            listOf(imageNode("x", uri1, "p1"), existing),
            ::probe,
            AssetLinks.MediaLinkPolicy.SKIP_EXISTING
        )
        assertEquals(uri1, skipExisting[0].assetSourceId)
        assertEquals("old-source", skipExisting[1].assetSourceId)

        val skipBlank = AssetLinks.linkAll(
            listOf(named, blank),
            ::probe,
            AssetLinks.MediaLinkPolicy.SKIP_BLANK_NAME
        )
        assertEquals(uri1, skipBlank[0].assetSourceId)
        assertNull("a blank name skips linking", skipBlank[1].assetSourceId)
    }

    @Test
    fun relinkPointsTheNodeAtTheNewFileAndItsStatusBecomesOk() {
        val old = tempFile("old.png", ByteArray(16) { 3 })
        val placed = AssetLinks.withSource(imageNode("img4", Uri.fromFile(old).toString(), "p1"), ::probe)
        old.delete()
        assertEquals(AssetLinks.MISSING, AssetLinks.statusOf(placed, ::probe))

        val fresh = tempFile("fresh.png", ByteArray(48) { 9 })
        val freshUri = Uri.fromFile(fresh).toString()
        val after = AssetLinks.relinked(placed, freshUri, freshUri, AssetLinks.probeUri(app, freshUri)!!)
        assertEquals(freshUri, after.imageUri)
        assertEquals(freshUri, after.assetSourceId)
        assertEquals(AssetLinks.checksum(ByteArray(48) { 9 }), after.assetChecksum)
        assertEquals(AssetLinks.OK, AssetLinks.statusOf(after, ::probe))
        assertEquals("fresh.png", AssetLinks.fileName(after))
    }

    @Test
    fun embedDropsTheSourceSoTheImageNoLongerDependsOnTheFile() {
        val f = tempFile("embed.png", ByteArray(20) { 4 })
        val placed = AssetLinks.withSource(imageNode("img5", Uri.fromFile(f).toString(), "p1"), ::probe)
        f.delete()
        assertEquals(AssetLinks.MISSING, AssetLinks.statusOf(placed, ::probe))
        val embedded = AssetLinks.embedded(placed)
        assertNull(embedded.assetSourceId)
        assertNull(embedded.assetChecksum)
        assertEquals(0L, embedded.assetModifiedMs)
        assertFalse("an embedded image is no longer a link", AssetLinks.isLink(embedded))
        assertEquals(AssetLinks.OK, AssetLinks.statusOf(embedded, ::probe))
        // The embedded copy still points at its own image bytes.
        assertEquals(placed.imageUri, embedded.imageUri)
    }

    @Test
    fun pageLinksListsTheLinksOfOnePageWithNameAndStatus() {
        val ok = tempFile("ok.png", ByteArray(10) { 1 })
        val goneFile = tempFile("gone.png", ByteArray(10) { 2 })
        val goneUri = Uri.fromFile(goneFile).toString()
        val changedFile = tempFile("changed.png", ByteArray(10) { 3 })
        val okNode = AssetLinks.withSource(imageNode("a", Uri.fromFile(ok).toString(), "p1"), ::probe)
        val goneNode = AssetLinks.withSource(imageNode("b", goneUri, "p1"), ::probe)
        val changedNode = AssetLinks.withSource(imageNode("c", Uri.fromFile(changedFile).toString(), "p1"), ::probe)
        goneFile.delete()
        changedFile.writeBytes(ByteArray(10) { 8 })
        val otherPage = AssetLinks.withSource(imageNode("d", Uri.fromFile(ok).toString(), "p2"), ::probe)
        val embedded = AssetLinks.embedded(okNode.copy(id = "e"))
        val nodes = listOf(okNode, goneNode, changedNode, otherPage, embedded)
        val links = AssetLinks.pageLinks(nodes, "p1", "p1", ::probe)
        assertEquals(listOf("ok.png" to "ok", "gone.png" to "missing", "changed.png" to "changed"), links.map { it.fileName to it.status })
        assertEquals(listOf("a", "b", "c"), links.map { it.nodeId })
        // The other page and the embedded copy are not in the list.
        assertTrue(AssetLinks.pageLinks(nodes, "p2", "p1", ::probe).map { it.nodeId } == listOf("d"))
    }

    @Test
    fun aBoardWithAMissingFileOpensAndKeepsItsLink() {
        val f = tempFile("board-photo.png", ByteArray(12) { 5 })
        val placed = AssetLinks.withSource(imageNode("img6", Uri.fromFile(f).toString(), "p1"), ::probe)
        val snapshot = ProjectSnapshot(
            nodes = listOf(placed),
            artboards = listOf(Artboard("p1", "Page 1")),
            activeArtboardId = "p1",
            tokens = DesignTokens("Ink", "#EB631B", "#2563EB", "#F4EFE6", "#18181B", "#71717A", 12f, 8f)
        )
        val raw = ProjectStore.encode(snapshot)
        // The source file is moved away before the document is opened again.
        f.delete()
        val opened = ProjectStore.decode(raw)
        assertTrue("the document still opens", opened != null)
        val node = opened!!.nodes.single()
        assertEquals("the link is kept", placed.assetSourceId, node.assetSourceId)
        val links = AssetLinks.pageLinks(opened.nodes, "p1", "p1", ::probe)
        assertEquals(1, links.size)
        assertEquals(AssetLinks.MISSING, links.single().status)
        // An old image without the link fields opens with no link and no badge.
        val oldRaw = raw.replace("\"assetSourceId\":\"${placed.assetSourceId}\"", "\"assetSourceId\":null")
        val oldNode = ProjectStore.decode(oldRaw)!!.nodes.single()
        assertFalse(AssetLinks.isLink(oldNode))
        assertTrue(AssetLinks.pageLinks(listOf(oldNode), "p1", "p1", ::probe).isEmpty())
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
    fun relinkAndEmbedInTheViewModelAreOneUndoStepEach() {
        val vm = readyVm()
        val ab = vm.uiState.value.artboard
        val old = tempFile("vm-old.png", ByteArray(24) { 1 })
        val node = AssetLinks.withSource(imageNode("imgV", Uri.fromFile(old).toString(), ab.id), ::probe).copy(name = "Photo")
        vm.addNode(node)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(AssetLinks.OK, AssetLinks.statusOf(vm.uiState.value.nodes.first { it.id == "imgV" }, ::probe))

        // Move the source away: the link is missing.
        old.delete()
        assertEquals(AssetLinks.MISSING, AssetLinks.statusOf(vm.uiState.value.nodes.first { it.id == "imgV" }, ::probe))

        // Relink to a new file: one undo step.
        val fresh = tempFile("vm-fresh.png", ByteArray(40) { 2 })
        val freshUri = Uri.fromFile(fresh).toString()
        vm.relinkAsset("imgV", freshUri)
        val deadline = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < deadline && vm.uiState.value.nodes.first { it.id == "imgV" }.assetSourceId != freshUri) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
            Thread.sleep(20)
        }
        val relinked = vm.uiState.value.nodes.first { it.id == "imgV" }
        assertEquals(freshUri, relinked.assetSourceId)
        assertEquals(AssetLinks.OK, AssetLinks.statusOf(relinked, ::probe))
        vm.undo()
        assertEquals("undo puts the old link back", Uri.fromFile(old).toString(), vm.uiState.value.nodes.first { it.id == "imgV" }.assetSourceId)
        assertEquals(AssetLinks.MISSING, AssetLinks.statusOf(vm.uiState.value.nodes.first { it.id == "imgV" }, ::probe))
        vm.redo()
        assertEquals(AssetLinks.OK, AssetLinks.statusOf(vm.uiState.value.nodes.first { it.id == "imgV" }, ::probe))

        // Embed the copy: one undo step; the link is gone and the image no longer depends on the file.
        vm.embedAsset("imgV")
        assertFalse(AssetLinks.isLink(vm.uiState.value.nodes.first { it.id == "imgV" }))
        vm.undo()
        assertTrue(AssetLinks.isLink(vm.uiState.value.nodes.first { it.id == "imgV" }))
        vm.redo()
        assertFalse(AssetLinks.isLink(vm.uiState.value.nodes.first { it.id == "imgV" }))

        // Relinking to an unreadable file does nothing.
        val before = vm.uiState.value.nodes.first { it.id == "imgV" }
        vm.relinkAsset("imgV", Uri.fromFile(File(app.cacheDir, "missing-source.png")).toString())
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(300))
        assertEquals(before.assetSourceId, vm.uiState.value.nodes.first { it.id == "imgV" }.assetSourceId)
    }
}
