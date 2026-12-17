package com.example.inkstudio

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.engine.IllustratorImporter
import com.example.inkstudio.engine.PsdImporter
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.NodeType
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ImporterAndroidTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val board = Artboard(id = "board", name = "Board", x = 0f, y = 0f, width = 390f, height = 700f)

    @Test
    fun psdImporterCreatesThreeImageNodesInTheirGroup() {
        val result = PsdImporter.import(
            context,
            Uri.fromFile(copyFixture("fixtures/three-layers.psd", ".psd")),
            "three-layers.psd",
            board
        )

        assertEquals(3, result.nodes.size)
        assertEquals(1, result.groups.size)
        val groupId = result.groups.single().id
        assertTrue(result.nodes.all { it.type == NodeType.IMAGE })
        assertTrue(result.nodes.all { it.artboardId == board.id })

        val red = result.nodes.first { it.name == "Red block" }
        assertEquals(null, red.groupId)
        assertEquals(75f, red.x, 0.5f)
        assertEquals(280f, red.y, 0.5f)
        assertEquals(120f, red.width, 0.5f)
        assertEquals(80f, red.height, 0.5f)

        val blue = result.nodes.first { it.name == "Blue overlay" }
        assertEquals(BlendModeType.MULTIPLY, blue.blendMode)
        assertEquals(128f / 255f, blue.opacity, 0.01f)
        assertEquals(135f, blue.x, 0.5f)
        assertEquals(350f, blue.y, 0.5f)

        val hidden = result.nodes.first { it.name == "Hidden note" }
        assertFalse(hidden.visible)
        assertEquals(215f, hidden.x, 0.5f)
        assertEquals(250f, hidden.y, 0.5f)
        // Why the eye toggle cannot show it over the white block: PSD blend mode Screen.
        assertEquals(BlendModeType.SCREEN, hidden.blendMode)
        assertEquals(1f, hidden.opacity, 0.01f)
        assertTrue(hidden.imageUri!!.startsWith("file:"))
        // Dark-theme flip skips image nodes, as on the web.
        assertEquals("transparent", hidden.fill.solidHex)
        assertEquals("transparent", red.strokeHex)
    }

    @Test
    fun aiPlacedImageBecomesAnImageNode() {
        val result = IllustratorImporter.import(
            context,
            Uri.fromFile(copyFixture("fixtures/placed-image.ai", ".ai")),
            "placed-image.ai",
            listOf(board)
        )

        assertEquals(1, result.artboards.size)
        assertEquals(1, result.nodes.size)
        val image = result.nodes.single()
        assertEquals(NodeType.IMAGE, image.type)
        assertTrue(image.imageUri!!.startsWith("file:"))
        assertEquals(470f + 40f, image.x, 0.5f)
        assertEquals(140f, image.y, 0.5f)
        assertEquals(20f, image.width, 0.5f)
        assertEquals(20f, image.height, 0.5f)
    }

    @Test
    fun aiImporterAddsAnArtboardAndThreeVectorNodes() {
        val result = IllustratorImporter.import(
            context,
            Uri.fromFile(copyFixture("fixtures/three-paths.ai", ".ai")),
            "three-paths.ai",
            listOf(board),
            darkTheme = false
        )

        assertEquals(1, result.artboards.size)
        assertEquals(3, result.nodes.size)
        val added = result.artboards.single()
        assertEquals(470f, added.x, 0.01f)
        assertEquals(400f, added.width, 0.01f)
        assertEquals(240f, added.height, 0.01f)
        assertTrue(result.nodes.all { it.artboardId == added.id })
        assertTrue(result.nodes.all { it.type == NodeType.PATH })

        val triangle = result.nodes.first { it.name == "Illustrator Path 1" }
        assertEquals(480f, triangle.x, 0.5f)
        assertEquals(150f, triangle.y, 0.5f)
        assertEquals(100f, triangle.width, 0.5f)
        assertEquals(80f, triangle.height, 0.5f)
        assertEquals("#FF0000", triangle.fill.solidHex)
    }

    @Test
    fun aiImporterFlipsDarkInksOnDarkTheme() {
        val result = IllustratorImporter.import(
            context,
            Uri.fromFile(copyFixture("fixtures/three-paths.ai", ".ai")),
            "three-paths.ai",
            listOf(board),
            darkTheme = true
        )

        val byName = result.nodes.associateBy { it.name }
        assertEquals("#00ffff", byName.getValue("Illustrator Path 1").fill.solidHex)
        assertEquals("#00FF00", byName.getValue("Illustrator Path 2").fill.solidHex)
        assertEquals("#ffff00", byName.getValue("Illustrator Path 3").fill.solidHex)
    }

    @Test
    fun aiPlacedImageKeepsItsPixelsOnDarkTheme() {
        val result = IllustratorImporter.import(
            context,
            Uri.fromFile(copyFixture("fixtures/placed-image.ai", ".ai")),
            "placed-image.ai",
            listOf(board),
            darkTheme = true
        )

        val image = result.nodes.single()
        assertEquals(NodeType.IMAGE, image.type)
        assertEquals("transparent", image.fill.solidHex)
    }

    private fun copyFixture(path: String, suffix: String): File {
        val input = javaClass.classLoader!!.getResourceAsStream(path)
            ?: error("Missing test fixture $path")
        val out = File.createTempFile("fixture-", suffix)
        out.deleteOnExit()
        input.use { source -> out.outputStream().use { target -> source.copyTo(target) } }
        return out
    }
}
