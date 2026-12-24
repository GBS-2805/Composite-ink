package com.example.inkstudio

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.BoardFile
import com.example.inkstudio.data.BoardStore
import com.example.inkstudio.data.MotionSnapshot
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Atomic board writes and half-written board files (never opened as an empty board). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BoardStoreAtomicTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private val tokens = DesignTokens("Ink", "#EB631B", "#2563EB", "#F4EFE6", "#18181B", "#71717A", 12f, 8f)

    private fun project(name: String) = ProjectSnapshot(
        nodes = emptyList(),
        artboards = listOf(Artboard(id = "ab-1", name = name, width = 390f, height = 700f)),
        activeArtboardId = "ab-1",
        tokens = tokens,
        motion = MotionSnapshot(durationMs = 3000L)
    )

    private fun board(id: String, name: String) =
        BoardFile(id = id, name = name, savedAt = 1L, project = project(name))

    private fun boardsDir() = File(app.filesDir, "boards")

    @Test
    fun halfWrittenBoardFileIsIgnoredAndNeverOpensAsAnEmptyBoard() {
        val dir = boardsDir().apply { mkdirs() }
        val raw = BoardStore.encodeBoard(board("half0001", "Half written"))
        // Simulate a save cut short by a kill: only the first half reached the disk.
        File(dir, "half0001.json").writeText(raw.substring(0, raw.length / 2))

        assertNull(BoardStore.loadBoard(app, "half0001"))
        assertNull(BoardStore.decodeBoardText(raw.substring(0, raw.length / 2)))
        // A 0 byte file is ignored too.
        File(dir, "empty001.json").writeText("")
        assertNull(BoardStore.loadBoard(app, "empty001"))
        assertNull(BoardStore.decodeBoardText(""))
    }

    @Test
    fun loadOrCreateSkipsABrokenActiveBoardAndDoesNotReturnAnEmptyOne() {
        val dir = boardsDir().apply { mkdirs() }
        val raw = BoardStore.encodeBoard(board("broken01", "Broken"))
        File(dir, "broken01.json").writeText(raw.substring(0, 40))
        BoardStore.writeIndex(
            app,
            com.example.inkstudio.data.BoardIndex(
                boards = listOf(
                    com.example.inkstudio.data.BoardMeta(id = "broken01", name = "Broken"),
                    com.example.inkstudio.data.BoardMeta(id = "good0001", name = "Good")
                ),
                activeId = "broken01"
            )
        )
        assertTrue(BoardStore.saveBoard(app, board("good0001", "Good")))

        val loaded = BoardStore.loadOrCreate(app, project("Fallback"))
        assertEquals("good0001", loaded.file.id)
        assertEquals("Good", loaded.file.name)
        assertNotNull(loaded.file.project.artboards.firstOrNull())
    }

    @Test
    fun saveBoardOverwritesAtomicallyAndLeavesNoTempFile() {
        assertTrue(BoardStore.saveBoard(app, board("atomic01", "First")))
        assertEquals("First", BoardStore.loadBoard(app, "atomic01")?.name)

        assertTrue(BoardStore.saveBoard(app, board("atomic01", "Second")))
        val after = BoardStore.loadBoard(app, "atomic01")
        assertEquals("Second", after?.name)

        val dir = boardsDir()
        assertFalse(File(dir, "atomic01.json.tmp").exists())
        val tmpLeftovers = dir.listFiles()?.filter { it.name.endsWith(".tmp") } ?: emptyList()
        assertTrue(tmpLeftovers.isEmpty())
        // The target is always complete JSON.
        assertNotNull(BoardStore.decodeBoard(File(dir, "atomic01.json").readText()))
    }

    @Test
    fun writeAtomicallyReplacesTargetWithCompleteContent() {
        val target = File(app.filesDir, "atomic-test.txt")
        val big = "x".repeat(50_000)
        assertTrue(BoardStore.writeAtomically(target, big))
        assertEquals(big, target.readText())
        val small = "hello"
        assertTrue(BoardStore.writeAtomically(target, small))
        assertEquals(small, target.readText())
    }
}
