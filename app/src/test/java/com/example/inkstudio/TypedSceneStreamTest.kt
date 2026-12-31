package com.example.inkstudio

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.BoardFile
import com.example.inkstudio.data.BoardStore
import com.example.inkstudio.data.MotionSnapshot
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.data.TypedSceneStream
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TypedSceneStreamTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private val tokens = DesignTokens("Ink", "#EB631B", "#2563EB", "#F4EFE6", "#18181B", "#71717A", 12f, 8f)

    private fun file(name: String) = BoardFile(
        id = "typed001",
        name = name,
        savedAt = 9L,
        project = ProjectSnapshot(
            nodes = listOf(
                SceneNode(id = "n1", name = "One", type = NodeType.RECT, x = 1f, y = 2f, width = 20f, height = 30f),
                SceneNode(id = "n2", name = "Two", type = NodeType.TEXT, x = 3f, y = 4f, width = 40f, height = 50f, text = "Hi")
            ),
            artboards = listOf(Artboard(id = "ab-1", name = name, width = 390f, height = 700f)),
            activeArtboardId = "ab-1",
            tokens = tokens,
            motion = MotionSnapshot(durationMs = 4000L)
        )
    )

    @Test
    fun typedStreamHasHeaderClassTagsAndRoundTrips() {
        val source = file("Typed Board")
        val raw = TypedSceneStream.encode(source)
        val lines = raw.lines()
        assertTrue(lines[0].startsWith("${TypedSceneStream.MAGIC} 1"))
        assertTrue(lines.any { it.startsWith("name\t") })
        assertTrue(lines.any { it == "version\t3" })
        assertTrue(lines.any { it == "frames\t2" })
        assertTrue(lines.any { it.startsWith("@board\t") })
        assertTrue(lines.any { it.startsWith("@project\t") })
        assertEquals(2, lines.count { it.startsWith("@node\t") })

        val decoded = BoardStore.decodeBoard(raw)
        assertNotNull(decoded)
        assertEquals("Typed Board", decoded!!.name)
        assertEquals(2, decoded.project.nodes.size)
        assertEquals("Hi", decoded.project.nodes[1].text)
        assertEquals(4000L, decoded.project.motion.durationMs)
    }

    @Test
    fun savedBoardUsesTypedStreamBacksUpOldFileAndKeepsJsonCompatibility() {
        assertTrue(BoardStore.saveBoard(app, file("First Name")))
        val target = File(File(app.filesDir, "boards"), "typed001.json")
        val saved = target.readText()
        assertTrue(saved.startsWith(TypedSceneStream.MAGIC))
        assertTrue(BoardStore.loadBoard(app, "typed001")?.project?.nodes?.size == 2)

        assertTrue(BoardStore.saveBoard(app, file("Second Name")))
        val backup = File(File(app.filesDir, "boards"), "typed001.json.bak")
        assertTrue(backup.exists())
        assertTrue(backup.readText().contains("First Name"))
        assertEquals("Second Name", BoardStore.loadBoard(app, "typed001")?.name)

        // Old plain-JSON board files still open.
        val json = BoardStore.encodeBoard(file("Old Json"))
        assertTrue(json.startsWith("{"))
        assertEquals("Old Json", BoardStore.decodeBoard(json)?.name)
        assertNull(BoardStore.decodeBoard(TypedSceneStream.MAGIC + " 1\nbroken"))
    }
}
