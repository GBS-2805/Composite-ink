package com.example.inkstudio

import com.example.inkstudio.data.BoardFile
import com.example.inkstudio.data.BoardIndex
import com.example.inkstudio.data.BoardMeta
import com.example.inkstudio.data.BoardStore
import com.example.inkstudio.data.MotionSnapshot
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardStoreTest {

    private val tokens = DesignTokens(
        name = "Ink",
        primaryHex = "#EB631B",
        accentHex = "#2563EB",
        surfaceHex = "#F4EFE6",
        inkHex = "#18181B",
        mutedHex = "#71717A",
        radius = 12f,
        spacing = 8f
    )

    @Test
    fun boardFileRoundTripKeepsItsNameAndMotion() {
        val artboard = Artboard(id = "ab-1", name = "Named board", width = 1080f, height = 1080f)
        val project = ProjectSnapshot(
            nodes = emptyList(),
            artboards = listOf(artboard),
            activeArtboardId = artboard.id,
            tokens = tokens,
            motion = MotionSnapshot(durationMs = 6000L, currentTimeMs = 300L, loop = false)
        )
        val file = BoardFile(id = "board_1", name = "Named board", savedAt = 42L, project = project)

        val decoded = BoardStore.decodeBoard(BoardStore.encodeBoard(file))

        assertNotNull(decoded)
        assertEquals("Named board", decoded!!.name)
        assertEquals("board_1", decoded.id)
        assertEquals(6000L, decoded.project.motion.durationMs)
        assertEquals(300L, decoded.project.motion.currentTimeMs)
        assertFalse(decoded.project.motion.loop)
        assertEquals("Named board", decoded.project.artboards[0].name)
    }

    @Test
    fun indexRoundTripKeepsTheActiveBoard() {
        val index = BoardIndex(
            boards = listOf(
                BoardMeta(id = "a", name = "Alpha", savedAt = 1L, artboardCount = 2),
                BoardMeta(id = "b", name = "Beta", savedAt = 2L)
            ),
            activeId = "b"
        )

        val decoded = BoardStore.decodeIndex(BoardStore.encodeIndex(index))

        assertNotNull(decoded)
        assertEquals(2, decoded!!.boards.size)
        assertEquals("b", decoded.activeId)
        assertEquals("Alpha", decoded.boards[0].name)
        assertEquals(2, decoded.boards[0].artboardCount)
    }

    @Test
    fun brokenBoardFileIsRejected() {
        assertTrue(BoardStore.decodeBoard("not json") == null)
    }
}
