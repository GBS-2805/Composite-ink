package com.example.inkstudio

import com.example.inkstudio.engine.psd.PsdParser
import com.example.inkstudio.model.BlendModeType
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PsdParserTest {

    @Test
    fun realPsdKeepsThreeLayersGroupsOpacityBlendAndVisibility() {
        val file = copyFixture("fixtures/three-layers.psd")
        val document = PsdParser.parse(file)

        assertEquals(320, document.width)
        assertEquals(240, document.height)
        assertEquals(3, document.layers.size)
        assertEquals(
            listOf("Hidden note", "Blue overlay", "Red block"),
            document.layers.map { it.name }
        )
        assertEquals(1, document.groups.size)
        assertEquals("Shapes", document.groups.single().name)

        val red = document.layers.first { it.name == "Red block" }
        assertEquals(40f, red.left.toFloat(), 0.01f)
        assertEquals(50f, red.top.toFloat(), 0.01f)
        assertEquals(120f, red.width.toFloat(), 0.01f)
        assertEquals(80f, red.height.toFloat(), 0.01f)
        assertEquals(1f, red.opacity, 0.01f)
        assertEquals(BlendModeType.NORMAL, red.blendMode)
        assertTrue(red.visible)

        val blue = document.layers.first { it.name == "Blue overlay" }
        assertEquals(100f, blue.left.toFloat(), 0.01f)
        assertEquals(120f, blue.top.toFloat(), 0.01f)
        assertEquals(160f, blue.width.toFloat(), 0.01f)
        assertEquals(80f, blue.height.toFloat(), 0.01f)
        assertEquals(128f / 255f, blue.opacity, 0.01f)
        assertEquals(BlendModeType.MULTIPLY, blue.blendMode)
        assertTrue(blue.visible)
        assertEquals(document.groups.single().id, blue.groupId)

        val hidden = document.layers.first { it.name == "Hidden note" }
        assertEquals(180f, hidden.left.toFloat(), 0.01f)
        assertEquals(20f, hidden.top.toFloat(), 0.01f)
        assertEquals(120f, hidden.width.toFloat(), 0.01f)
        assertEquals(60f, hidden.height.toFloat(), 0.01f)
        assertEquals(BlendModeType.SCREEN, hidden.blendMode)
        assertFalse(hidden.visible)
        assertEquals(document.groups.single().id, hidden.groupId)
        assertNotNull(hidden.argb)
        // The layer carries real green pixels (0, 230, 120). Screen blend over white is why it cannot show.
        val pixel = hidden.argb!![0]
        assertEquals(255, (pixel ushr 24) and 0xFF)
        assertEquals(0, (pixel ushr 16) and 0xFF)
        assertEquals(230, (pixel ushr 8) and 0xFF)
        assertEquals(120, pixel and 0xFF)
    }

    private fun copyFixture(path: String): File {
        val input = javaClass.classLoader!!.getResourceAsStream(path)
            ?: error("Missing test fixture $path")
        val out = File.createTempFile("fixture-", ".psd")
        out.deleteOnExit()
        input.use { source -> out.outputStream().use { target -> source.copyTo(target) } }
        return out
    }
}
