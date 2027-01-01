package com.example.inkstudio

import android.app.Application
import android.os.Looper
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.DriveAssetKind
import com.example.inkstudio.data.DriveAssets
import com.example.inkstudio.data.DriveAuthException
import com.example.inkstudio.data.DriveItem
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import java.net.ServerSocket
import java.net.InetAddress
import java.net.Socket
import java.net.URLDecoder
import java.util.concurrent.atomic.AtomicInteger
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Covers the Asset Yard Drive pipeline: query building, JSON parsing, HTTP
 * list/search/download/thumbnail calls (against a local mock Drive API), and
 * the ViewModel add path that turns a Drive SVG or image into canvas layers.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DriveAssetsTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private lateinit var server: TinyServer
    private var savedApiBase: String = ""
    private val thumbHits = AtomicInteger(0)
    private val pngBytes: ByteArray = Base64.decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAIAAAACCAYAAABytg0kAAAAFElEQVR4nGP8z8Dwn4GBgYGJAQoAACcEAgf9S2Z3AAAAAElFTkSuQmCC",
        Base64.DEFAULT
    )
    private val svgText = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"><rect x="10" y="10" width="40" height="40" fill="#ff0000"/><rect x="50" y="50" width="40" height="40" fill="#0000ff"/></svg>"""

    private fun parseQuery(query: String): Map<String, String> =
        query.split("&").filter { it.contains("=") }.associate { pair ->
            val i = pair.indexOf('=')
            URLDecoder.decode(pair.substring(0, i), "UTF-8") to URLDecoder.decode(pair.substring(i + 1), "UTF-8")
        }

    private fun fileJson(id: String, name: String, mime: String, thumb: Boolean = false): String {
        val base = "http://127.0.0.1:${server.port}"
        val thumbPart = if (thumb) ",\"thumbnailLink\":\"$base/thumb/$id\"" else ""
        return """{"id":"$id","name":"$name","mimeType":"$mime","size":"2048","modifiedTime":"2026-12-24T10:00:00Z"$thumbPart}"""
    }

    /** Minimal HTTP/1.1 server over a raw socket so the test runs without the JDK http module. */
    private class TinyServer(
        private val handle: (path: String, query: String, auth: String?) -> Triple<Int, String, ByteArray>
    ) {
        private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        @Volatile private var running = true
        val port: Int get() = socket.localPort
        private val thread = Thread {
            while (running) {
                try {
                    val client = socket.accept()
                    Thread { serve(client) }.apply { isDaemon = true; start() }
                } catch (_: Throwable) {
                    if (!running) break
                }
            }
        }.apply { isDaemon = true; start() }

        private fun serve(client: Socket) {
            client.use { c ->
                val reader = c.getInputStream().bufferedReader()
                val requestLine = reader.readLine() ?: return
                var auth: String? = null
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    if (line.startsWith("Authorization:", ignoreCase = true)) auth = line.substringAfter(':').trim()
                }
                val target = requestLine.split(" ").getOrNull(1).orEmpty()
                val path = target.substringBefore('?')
                val query = target.substringAfter('?', "")
                val (code, type, body) = try {
                    handle(path, query, auth)
                } catch (_: Throwable) {
                    Triple(500, "application/json", "{}".toByteArray())
                }
                val head = "HTTP/1.1 $code OK\r\nContent-Type: $type\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
                val out = c.getOutputStream()
                out.write(head.toByteArray())
                out.write(body)
                out.flush()
            }
        }

        fun stop() {
            running = false
            runCatching { socket.close() }
        }
    }

    @Before
    fun setUp() {
        StarterFixture.pin(app)
        savedApiBase = DriveAssets.apiBase
        val json = "application/json"
        server = TinyServer { path, query, auth ->
            val authed = auth == "Bearer test-token"
            if (path.startsWith("/thumb/")) {
                thumbHits.incrementAndGet()
                if (path.contains("/authonly") && !authed) {
                    Triple(401, json, """{"error":{"message":"Invalid Credentials"}}""".toByteArray())
                } else {
                    Triple(200, "image/png", pngBytes)
                }
            } else if (!authed) {
                Triple(401, json, """{"error":{"message":"Invalid Credentials"}}""".toByteArray())
            } else when (path) {
                "/files" -> {
                    val q = parseQuery(query)["q"].orEmpty()
                    val body = when {
                        q.contains("in parents") && q.contains(DriveAssets.MIME_FOLDER) ->
                            if (q.contains("'fold1'") || q.contains("'fold2'")) """{"files":[]}"""
                            else """{"files":[${fileJson("fold1", "Asset Packs", DriveAssets.MIME_FOLDER)},${fileJson("fold2", "Vectors", DriveAssets.MIME_FOLDER)}]}"""
                        q.contains("name contains 'skull'") ->
                            """{"files":[${fileJson("svg1", "Skull.svg", "image/svg+xml", thumb = true)},${fileJson("img1", "Skull.png", "image/png", thumb = true)},${fileJson("zip1", "Pack.zip", "application/zip")}],"nextPageToken":"PAGE 2"}"""
                        q.contains("in parents") ->
                            """{"files":[${fileJson("svg1", "Skull.svg", "image/svg+xml", thumb = true)},${fileJson("img1", "Skull.png", "image/png")},${fileJson("zip1", "Pack.zip", "application/zip")}]}"""
                        else ->
                            """{"files":[${fileJson("svg1", "Skull.svg", "image/svg+xml", thumb = true)},${fileJson("img1", "Skull.png", "image/png")},${fileJson("zip1", "Pack.zip", "application/zip")}]}"""
                    }
                    Triple(200, json, body.toByteArray())
                }
                "/files/svg1" -> Triple(200, "image/svg+xml", svgText.toByteArray())
                "/files/img1" -> Triple(200, "image/png", pngBytes)
                "/files/missing" -> Triple(404, json, """{"error":{"message":"File not found: missing"}}""".toByteArray())
                "/files/forbidden" -> Triple(403, json, """{"error":{"message":"The user does not have sufficient permissions"}}""".toByteArray())
                else -> Triple(404, json, """{"error":{"message":"Nope"}}""".toByteArray())
            }
        }
        DriveAssets.apiBase = "http://127.0.0.1:${server.port}/files"
    }

    @After
    fun tearDown() {
        DriveAssets.apiBase = savedApiBase
        server.stop()
    }

    private fun awaitState(vm: StudioViewModel, pred: (StudioUiState) -> Boolean): StudioUiState {
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(60))
            val state = vm.uiState.value
            if (pred(state)) return state
            Thread.sleep(40)
        }
        throw AssertionError("ViewModel state did not load in time")
    }

    // ---------- pure helpers ----------

    @Test
    fun kindsClassifySvgImagesVectorsAndOtherFiles() {
        assertEquals(DriveAssetKind.SVG, DriveAssets.kindOf("logo.svg", "image/svg+xml"))
        assertEquals(DriveAssetKind.SVG, DriveAssets.kindOf("logo.SVG", "application/octet-stream"))
        assertEquals(DriveAssetKind.IMAGE, DriveAssets.kindOf("photo.png", "image/png"))
        assertEquals(DriveAssetKind.IMAGE, DriveAssets.kindOf("photo.JPG", "application/octet-stream"))
        assertEquals(DriveAssetKind.PDF, DriveAssets.kindOf("poster.pdf", "application/pdf"))
        assertEquals(DriveAssetKind.AI, DriveAssets.kindOf("mark.ai", "application/postscript"))
        assertEquals(DriveAssetKind.AI, DriveAssets.kindOf("mark.ai", "application/illustrator"))
        assertEquals(DriveAssetKind.OTHER, DriveAssets.kindOf("pack.zip", "application/zip"))
        assertTrue(DriveItem("1", "a.svg", "image/svg+xml").placeable)
        assertFalse(DriveItem("1", "a.zip", "application/zip").placeable)
        assertEquals("Skull", DriveItem("1", "Skull.svg", "image/svg+xml").title)
    }

    @Test
    fun queriesEscapeNamesAndCoverEachFilter() {
        assertEquals(
            "'root' in parents and mimeType = 'application/vnd.google-apps.folder' and trashed = false",
            DriveAssets.buildFolderQuery("root")
        )
        assertEquals(
            "trashed = false and mimeType = 'image/svg+xml' and name contains 'Bob\\'s logo'",
            DriveAssets.buildSearchQuery("Bob's logo", "svg")
        )
        assertEquals(
            "'fold1' in parents and trashed = false and mimeType = 'image/svg+xml'",
            DriveAssets.buildFolderFilesQuery("fold1", "svg")
        )
        assertTrue(DriveAssets.buildSearchQuery("x", "image").contains("image/png"))
        assertTrue(DriveAssets.buildSearchQuery("x", "doc").contains("application/pdf"))
        assertTrue(DriveAssets.buildRecentQuery("all").contains("mimeType contains 'image/'"))
        assertTrue(DriveAssets.filesUrl("q", "name_natural", "tok").contains("pageToken=tok"))
    }

    @Test
    fun parsePageReadsFilesAndSkipsBrokenRows() {
        val page = DriveAssets.parsePage(
            """{"nextPageToken":"NEXT","files":[{"id":"a","name":"One.svg","mimeType":"image/svg+xml","size":"12","modifiedTime":"t","thumbnailLink":"http://x/t"},{"name":"no id"},"bad"]}"""
        )
        assertEquals(1, page.items.size)
        assertEquals("NEXT", page.nextPageToken)
        val item = page.items.single()
        assertEquals("a", item.id)
        assertEquals(DriveAssetKind.SVG, item.kind)
        assertEquals(12L, item.sizeBytes)
        assertEquals("http://x/t", item.thumbnailLink)
        val empty = DriveAssets.parsePage("""{"files":[]}""")
        assertTrue(empty.items.isEmpty())
        assertTrue(empty.nextPageToken == null)
    }

    // ---------- HTTP ----------

    @Test
    fun listsFoldersAndFilesAndSearchesThroughTheApi() {
        val folders = kotlinx.coroutines.runBlocking { DriveAssets.listFolders("test-token", "root") }
        assertEquals(listOf("Asset Packs", "Vectors"), folders.map { it.name })
        assertTrue(folders.all { it.isFolder })

        val folderFiles = kotlinx.coroutines.runBlocking { DriveAssets.listFolderFiles("test-token", "fold1", "all") }
        assertEquals(listOf("Skull.svg", "Skull.png", "Pack.zip"), folderFiles.items.map { it.name })

        val search = kotlinx.coroutines.runBlocking { DriveAssets.search("test-token", "skull", "all") }
        assertEquals("PAGE 2", search.nextPageToken)
        assertEquals(listOf("Skull.svg", "Skull.png", "Pack.zip"), search.items.map { it.name })
        assertFalse(search.items.first { it.name == "Pack.zip" }.placeable)
    }

    @Test
    fun downloadsAndThumbnailsUseBearerToken() {
        val svg = kotlinx.coroutines.runBlocking { DriveAssets.download("test-token", "svg1", 1_000_000) }
        assertEquals(svgText, svg.toString(Charsets.UTF_8))
        val png = kotlinx.coroutines.runBlocking { DriveAssets.download("test-token", "img1", 1_000_000) }
        assertTrue(png.contentEquals(pngBytes))

        val item = DriveItem("svg1", "Skull.svg", "image/svg+xml", thumbnailLink = "http://127.0.0.1:${server.port}/thumb/svg1")
        val first = kotlinx.coroutines.runBlocking { DriveAssets.thumbnail("test-token", item) }
        val second = kotlinx.coroutines.runBlocking { DriveAssets.thumbnail("test-token", item) }
        assertNotNull(first)
        assertNotNull(second)
        assertEquals("thumbnail is cached after the first fetch", 1, thumbHits.get())
    }

    @Test
    fun posterAiWithPdfMimeIsStillAiAndPdfKeepsPdf() {
        assertEquals(DriveAssetKind.AI, DriveAssets.kindOf("Poster.ai", "application/pdf"))
        assertEquals(DriveAssetKind.AI, DriveAssets.kindOf("Poster.AI", "application/octet-stream"))
        assertEquals(DriveAssetKind.AI, DriveAssets.kindOf("Vector.ai", "application/postscript"))
        assertEquals(DriveAssetKind.PDF, DriveAssets.kindOf("Specimen.pdf", "application/octet-stream"))
        assertEquals(DriveAssetKind.PDF, DriveAssets.kindOf("Specimen.pdf", "application/pdf"))
        assertEquals(DriveAssetKind.SVG, DriveAssets.kindOf("Mark.svg", "text/xml"))
        assertEquals(DriveAssetKind.IMAGE, DriveAssets.kindOf("Photo.png", "application/octet-stream"))
    }

    @Test
    fun thumbnailLinkWorksWithoutBearerAndFallsBackToBearer() {
        val open = DriveItem("noauth1", "Pic.png", "image/png", thumbnailLink = "http://127.0.0.1:${server.port}/thumb/open/pic")
        assertNotNull(
            "pre-authorized thumbnail link should load without a bearer token",
            kotlinx.coroutines.runBlocking { DriveAssets.thumbnail("stale-token", open) }
        )
        val authOnly = DriveItem("auth1", "Pic2.png", "image/png", thumbnailLink = "http://127.0.0.1:${server.port}/thumb/authonly/pic")
        assertNotNull(
            "thumbnail link that asks for credentials should load after a bearer retry",
            kotlinx.coroutines.runBlocking { DriveAssets.thumbnail("test-token", authOnly) }
        )
        val badToken = DriveItem("auth2", "Pic3.png", "image/png", thumbnailLink = "http://127.0.0.1:${server.port}/thumb/authonly/pic")
        assertNull(
            "thumbnail link that rejects the token should return null, not crash",
            kotlinx.coroutines.runBlocking { DriveAssets.thumbnail("wrong-token", badToken) }
        )
    }

    @Test
    fun badTokenIsReportedAsAuthErrorAndGoogleMessageIsKept() {
        var auth: Throwable? = null
        try {
            kotlinx.coroutines.runBlocking { DriveAssets.download("wrong", "svg1", 1_000_000) }
        } catch (e: Throwable) {
            auth = e
        }
        assertTrue("401 should be a DriveAuthException", auth is DriveAuthException)

        var missing: Throwable? = null
        try {
            kotlinx.coroutines.runBlocking { DriveAssets.download("test-token", "missing", 1_000_000) }
        } catch (e: Throwable) {
            missing = e
        }
        assertTrue(missing?.message.orEmpty().contains("not found"))

        var forbidden: Throwable? = null
        try {
            kotlinx.coroutines.runBlocking { DriveAssets.download("test-token", "forbidden", 1_000_000) }
        } catch (e: Throwable) {
            forbidden = e
        }
        assertTrue("forbidden message was: ${forbidden?.message}", forbidden?.message.orEmpty().contains("sufficient permissions"))
    }

    // ---------- ViewModel flow ----------

    @Test
    fun connectLoadsFoldersRecentAssetsAndSearch() {
        val vm = StudioViewModel(app)
        vm.setDriveToken("test-token")
        val loaded = awaitState(vm) { !it.driveLoading && it.driveItems.isNotEmpty() && it.driveFolders.isNotEmpty() }
        assertEquals(listOf("Asset Packs", "Vectors"), loaded.driveFolders.map { it.name })
        assertEquals(listOf("Skull.svg", "Skull.png", "Pack.zip"), loaded.driveItems.map { it.name })

        vm.driveOpenFolder(loaded.driveFolders.first())
        val inFolder = awaitState(vm) { it.drivePath.size == 1 && !it.driveLoading && it.driveItems.isNotEmpty() }
        assertEquals(emptyList<String>(), inFolder.driveFolders.map { it.name })
        assertEquals("Skull.svg", inFolder.driveItems.first().name)

        vm.driveNavigateTo(-1)
        awaitState(vm) { it.drivePath.isEmpty() && !it.driveLoading }
        vm.driveSetQuery("skull")
        val found = awaitState(vm) {
            it.driveQuery == "skull" && !it.driveLoading && it.driveFolders.isEmpty() && it.driveNextPageToken == "PAGE 2"
        }
        assertEquals("PAGE 2", found.driveNextPageToken)
        assertTrue(found.driveFolders.isEmpty())
    }

    @Test
    fun expiredTokenDuringListSendsUserBackToConnect() {
        val vm = StudioViewModel(app)
        vm.setDriveToken("wrong")
        val state = awaitState(vm) { !it.driveLoading && it.driveToken == null && it.driveError != null }
        assertTrue(state.driveError!!.contains("Drive sign-in expired"))
    }

    @Test
    fun tapAddPlacesDriveSvgAndImageOnCanvas() {
        val vm = StudioViewModel(app)
        // Wait for the board load to finish, so its late state write cannot replace the added nodes.
        awaitState(vm) { it.canvasWidthDp > 0f && it.catalogueItems.isNotEmpty() }
        vm.setDriveToken("test-token")
        val loaded = awaitState(vm) { !it.driveLoading && it.driveItems.isNotEmpty() }
        val before = loaded.nodes.size

        val svgItem = loaded.driveItems.first { it.name == "Skull.svg" }
        vm.addDriveAsset(svgItem)
        val afterSvg = awaitState(vm) {
            it.drivePlacingId == null && it.nodes.size > before && it.nodes.any { n -> n.type == NodeType.RECT || n.type == NodeType.PATH }
        }
        val addedSvg = afterSvg.nodes.drop(before)
        assertTrue("Drive SVG should become vector layers", addedSvg.isNotEmpty())
        assertTrue(afterSvg.groups.any { it.name == "Skull" })

        val imgItem = afterSvg.driveItems.first { it.name == "Skull.png" }
        val beforeImg = afterSvg.nodes.size
        vm.addDriveAsset(imgItem)
        val afterImg = awaitState(vm) {
            it.drivePlacingId == null && it.nodes.size > beforeImg && it.nodes.last().type == NodeType.IMAGE
        }
        val node = afterImg.nodes.last()
        assertEquals("Skull", node.name)
        assertTrue(node.imageUri.orEmpty().startsWith("file://"))
        assertTrue("image bytes should be saved in app storage", java.io.File(node.imageUri!!.removePrefix("file://")).exists())
        assertEquals("Added Skull to canvas", afterImg.announcement)
    }

    @Test
    fun dragDropPlacesTheItemAtTheDropPoint() {
        val vm = StudioViewModel(app)
        awaitState(vm) { it.canvasWidthDp > 0f }
        // Simulate the canvas origin used on a phone, then a drive state with one image item.
        vm.setCanvasOrigin(0f, 80f)
        vm.setDriveToken("test-token")
        val loaded = awaitState(vm) { !it.driveLoading && it.driveItems.isNotEmpty() }
        val item = loaded.driveItems.first { it.name == "Skull.png" }
        val before = loaded.nodes.size

        vm.beginDriveDrag(item, 200f, 200f)
        val dragging = vm.uiState.value
        assertNotNull("drag ghost state should exist", dragging.driveDrag)
        vm.moveDriveDrag(210f, 180f)
        assertEquals(180f, vm.uiState.value.driveDrag!!.y)
        vm.dropDriveDrag()
        val after = awaitState(vm) { it.drivePlacingId == null && it.nodes.size > before }
        assertTrue(after.nodes.last().type == NodeType.IMAGE)
        // Drop happened above the sheet; the node centre should sit near the pointer in board space.
        val ab = after.artboard
        val worldX = (210f - 0f - after.canvasWidthDp / 2f - after.viewport.panX) / after.viewport.zoom + ab.x + ab.width / 2f
        val centerX = after.nodes.last().x + after.nodes.last().width / 2f
        assertEquals(worldX, centerX, 3f)
    }

    @Test
    fun dropBelowTheSheetTopIsCancelledWithHint() {
        val vm = StudioViewModel(app)
        awaitState(vm) { it.canvasWidthDp > 0f }
        vm.setCanvasOrigin(0f, 80f)
        vm.setDriveToken("test-token")
        val loaded = awaitState(vm) { !it.driveLoading && it.driveItems.isNotEmpty() }
        val item = loaded.driveItems.first { it.name == "Skull.png" }
        val before = loaded.nodes.size
        vm.beginDriveDrag(item, 200f, 800f)
        vm.dropDriveDrag()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.uiState.value.driveDrag == null)
        Thread.sleep(300)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(before, vm.uiState.value.nodes.size)
        assertEquals("Drop on the canvas above the sheet", vm.uiState.value.announcement)
    }

    @Test
    fun drivePdfAndAiFilesGoThroughTheDocumentImporter() {
        val vm = StudioViewModel(app)
        awaitState(vm) { it.canvasWidthDp > 0f && it.catalogueItems.isNotEmpty() }

        val pdfBytes = javaClass.classLoader!!.getResourceAsStream("fixtures/vector-paths.pdf")!!.readBytes()
        val pdfFile = DriveAssets.saveImportFile(app, DriveItem("pdf1", "Vector paths.pdf", "application/pdf"), pdfBytes)
        assertNotNull(pdfFile)
        val nodesBeforePdf = vm.uiState.value.nodes.size
        vm.importDocumentUri(android.net.Uri.fromFile(pdfFile!!).toString())
        val afterPdf = awaitState(vm) { it.lastImportReport?.kind == "PDF" && it.nodes.size > nodesBeforePdf }
        assertEquals(null, afterPdf.lastImportReport?.error)
        assertEquals("Vector paths.pdf", afterPdf.lastImportReport?.fileName)

        val aiBytes = javaClass.classLoader!!.getResourceAsStream("fixtures/three-paths.ai")!!.readBytes()
        val aiFile = DriveAssets.saveImportFile(app, DriveItem("ai1", "Three paths.ai", "application/postscript"), aiBytes)
        assertNotNull(aiFile)
        val nodesBeforeAi = afterPdf.nodes.size
        val boardsBeforeAi = afterPdf.artboards.size
        vm.importDocumentUri(android.net.Uri.fromFile(aiFile!!).toString())
        val afterAi = awaitState(vm) {
            it.lastImportReport?.kind == "AI" && it.lastImportReport?.error == null && it.nodes.size > nodesBeforeAi
        }
        assertEquals("Three paths.ai", afterAi.lastImportReport?.fileName)
        assertTrue("AI file should add its own artboard", afterAi.artboards.size > boardsBeforeAi)
    }

    @Test
    fun saveImageAndImportFileWriteRealFiles() {
        val item = DriveItem("abc123", "My Asset.svg", "image/svg+xml")
        val imgUri = DriveAssets.saveImage(app, item, pngBytes)
        assertNotNull(imgUri)
        val imgFile = java.io.File(imgUri!!.removePrefix("file://"))
        assertTrue(imgFile.exists())
        assertTrue(imgFile.readBytes().contentEquals(pngBytes))

        val importFile = DriveAssets.saveImportFile(app, DriveItem("doc1", "Poster.ai", "application/postscript"), svgText.toByteArray())
        assertNotNull(importFile)
        assertEquals("Poster.ai", importFile!!.name)
        assertEquals(svgText, importFile.readText())
    }
}
