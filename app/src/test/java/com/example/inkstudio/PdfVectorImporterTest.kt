package com.example.inkstudio

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.engine.PdfVectorImporter
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.NodeType
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PdfVectorImporterTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val board = Artboard(id = "board", name = "Board", x = 0f, y = 0f, width = 390f, height = 700f)

    @Test
    fun vectorPdfBecomesFourEditablePathsOnANewArtboard() {
        val result = PdfVectorImporter.import(
            context,
            Uri.fromFile(copyFixture("fixtures/vector-paths.pdf")),
            "vector-paths.pdf",
            listOf(board),
            darkTheme = false
        )

        assertNull(result.fallbackReason)
        assertNotNull(result.artwork)
        val artwork = result.artwork!!
        assertEquals(1, artwork.artboards.size)
        val added = artwork.artboards.single()
        assertEquals(470f, added.x, 0.01f)
        assertEquals(420f, added.width, 0.01f)
        assertEquals(300f, added.height, 0.01f)
        assertTrue(artwork.nodes.all { it.artboardId == added.id })
        assertTrue(artwork.nodes.all { it.type == NodeType.PATH })
        assertEquals(4, artwork.nodes.size)
        assertEquals("PDF", artwork.report.kind)
        assertEquals(4, artwork.report.imported)
        assertTrue(artwork.report.notes.any { it.contains("new artboard") })

        val triangle = artwork.nodes[0]
        assertEquals("PDF Path 1", triangle.name)
        assertEquals(500f, triangle.x, 0.5f)
        assertEquals(160f, triangle.y, 0.5f)
        assertEquals(120f, triangle.width, 0.5f)
        assertEquals(110f, triangle.height, 0.5f)
        assertEquals("#FF0000", triangle.fill.solidHex)
        assertEquals(0f, triangle.strokeWidth, 0.01f)
        assertTrue(triangle.closed)

        val rectangle = artwork.nodes[1]
        assertEquals(650f, rectangle.x, 0.5f)
        assertEquals(160f, rectangle.y, 0.5f)
        assertEquals(90f, rectangle.width, 0.5f)
        assertEquals(110f, rectangle.height, 0.5f)
        assertEquals("#00B366", rectangle.fill.solidHex)

        val circle = artwork.nodes[2]
        assertEquals(740f, circle.x, 0.5f)
        assertEquals(160f, circle.y, 0.6f)
        assertEquals(100f, circle.width, 0.6f)
        assertEquals(100f, circle.height, 0.6f)
        assertEquals("#2659F2", circle.fill.solidHex)
        assertTrue(circle.anchors!!.any { it.mode == com.example.inkstudio.model.AnchorMode.SMOOTH })

        val line = artwork.nodes[3]
        assertEquals("PDF Line 4", line.name)
        assertEquals(500f, line.x, 0.5f)
        assertEquals(110f, line.y, 0.5f)
        assertEquals(160f, line.width, 0.5f)
        assertEquals("transparent", line.fill.solidHex)
        assertEquals("#0000FF", line.strokeHex)
        assertEquals(6f, line.strokeWidth, 0.05f)
        assertFalse(line.closed)
    }

    @Test
    fun vectorPdfFlipsDarkInksOnDarkTheme() {
        val result = PdfVectorImporter.import(
            context,
            Uri.fromFile(copyFixture("fixtures/vector-paths.pdf")),
            "vector-paths.pdf",
            listOf(board),
            darkTheme = true
        )

        val nodes = result.artwork!!.nodes
        // Same luminance rule as web inkOnDark.ts: red and blue flip, green and the mid blue stay.
        assertEquals("#00ffff", nodes[0].fill.solidHex)
        assertEquals("#00B366", nodes[1].fill.solidHex)
        assertEquals("#2659F2", nodes[2].fill.solidHex)
        assertEquals("#ffff00", nodes[3].strokeHex)
        assertEquals("transparent", nodes[3].fill.solidHex)
    }

    @Test
    fun imageOnlyPdfReturnsFallbackReason() {
        val result = PdfVectorImporter.import(
            context,
            Uri.fromFile(copyFixture("fixtures/no-vectors.pdf")),
            "no-vectors.pdf",
            listOf(board)
        )

        assertNull(result.artwork)
        assertNotNull(result.fallbackReason)
        val reason = result.fallbackReason!!
        assertTrue(reason.contains("No extractable vector shapes"))
        assertTrue(reason.contains("page 1"))
    }

    private fun copyFixture(path: String): File {
        val input = javaClass.classLoader!!.getResourceAsStream(path)
            ?: error("Missing test fixture $path")
        val out = File.createTempFile("fixture-", ".pdf")
        out.deleteOnExit()
        input.use { source -> out.outputStream().use { target -> source.copyTo(target) } }
        return out
    }
}
