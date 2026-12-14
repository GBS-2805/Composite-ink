package com.example.inkstudio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.engine.IllustratorParser
import com.example.inkstudio.model.NodeType
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IllustratorParserTest {

    @Test
    fun realAiWithThreePathsBecomesThreeVectorNodes() {
        PDFBoxResourceLoader.init(ApplicationProvider.getApplicationContext<Context>())
        val file = copyFixture("fixtures/three-paths.ai")
        val result = IllustratorParser.parse(file)

        assertEquals(1, result.pages.size)
        val page = result.pages.single()
        assertEquals(400f, page.width, 0.01f)
        assertEquals(240f, page.height, 0.01f)
        assertEquals(3, page.nodes.size)
        assertEquals(0, page.images.size)
        assertTrue(page.nodes.all { it.type == NodeType.PATH })

        val triangle = page.nodes[0]
        assertEquals(10f, triangle.x, 0.5f)
        assertEquals(150f, triangle.y, 0.5f)
        assertEquals(100f, triangle.width, 0.5f)
        assertEquals(80f, triangle.height, 0.5f)
        assertEquals("#FF0000", triangle.fill.solidHex)

        val rectangle = page.nodes[1]
        assertEquals(150f, rectangle.x, 0.5f)
        assertEquals(150f, rectangle.y, 0.5f)
        assertEquals(80f, rectangle.width, 0.5f)
        assertEquals(60f, rectangle.height, 0.5f)
        assertEquals("#00FF00", rectangle.fill.solidHex)

        val square = page.nodes[2]
        assertEquals(250f, square.x, 0.5f)
        assertEquals(80f, square.y, 0.5f)
        assertEquals(80f, square.width, 0.5f)
        assertEquals(60f, square.height, 0.5f)
        assertEquals("#0000FF", square.fill.solidHex)
        assertTrue("filled paths must be closed", square.closed)
    }

    @Test
    fun realAiAxialGradientBecomesANativeGradientFill() {
        PDFBoxResourceLoader.init(ApplicationProvider.getApplicationContext<Context>())
        val file = copyFixture("fixtures/gradient.ai")
        val page = IllustratorParser.parse(file).pages.single()

        assertEquals(1, page.nodes.size)
        val gradient = page.nodes.single()
        assertEquals(40f, gradient.x, 0.5f)
        assertEquals(40f, gradient.y, 0.5f)
        assertEquals(220f, gradient.width, 0.5f)
        assertEquals(120f, gradient.height, 0.5f)
        val fill = gradient.fill.gradient
        assertTrue("gradient fill expected", fill != null)
        assertEquals("#FF0000", fill!!.stops.first().colorHex)
        assertEquals("#0000FF", fill.stops.last().colorHex)
    }

    private fun copyFixture(path: String): File {
        val input = javaClass.classLoader!!.getResourceAsStream(path)
            ?: error("Missing test fixture $path")
        val out = File.createTempFile("fixture-", ".ai")
        out.deleteOnExit()
        input.use { source -> out.outputStream().use { target -> source.copyTo(target) } }
        return out
    }
}
