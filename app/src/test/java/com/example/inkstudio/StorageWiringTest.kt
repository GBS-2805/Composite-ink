package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.BoardFile
import com.example.inkstudio.data.BoardStore
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.data.ProjectStore
import com.example.inkstudio.engine.StorageHotOp
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StorageWiringTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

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

    private fun node(id: String, x: Float) = SceneNode(
        id = id, name = id, type = NodeType.RECT, x = x, y = 0f, width = 20f, height = 20f
    )

    private fun snapshot(nodes: List<SceneNode>, boardName: String = "Board") = ProjectSnapshot(
        nodes = nodes,
        artboards = listOf(Artboard(id = "ab-1", name = boardName, width = 390f, height = 700f)),
        activeArtboardId = "ab-1",
        tokens = tokens
    )

    private fun boardFile(id: String, nodes: List<SceneNode>, boardName: String = "Board") =
        BoardFile(id = id, name = boardName, savedAt = 1L, project = snapshot(nodes, boardName))

    @Test
    fun boardSaveStagesDeltasAndCoalescesUntilUndoBoundary() {
        val id = "b" + UUID.randomUUID().toString().replace("-", "").take(12)
        assertTrue(BoardStore.saveBoard(app, boardFile(id, listOf(node("a", 0f)))))
        val session = BoardStore.boardSaveSession(id)
        assertNotNull("BoardStore.saveBoard must stage a save session", session)
        session!!
        assertEquals(1, session.stageCount)
        assertEquals(1, session.wholeDocumentStages)

        // Same board scene, moved node: recorded deltas, no whole-document fallback.
        assertTrue(BoardStore.saveBoard(app, boardFile(id, listOf(node("a", 10f)))))
        assertEquals(2, session.stageCount)
        assertEquals(1, session.wholeDocumentStages)
        assertFalse(session.lastResult!!.wholeDocument)
        assertTrue(session.lastResult!!.ops.any { it is StorageHotOp.PutNode && it.id == "a" })
        assertEquals(listOf(10f), session.workingNodes.map { it.x })

        // Changed artboard name cannot be described by node deltas: whole-document fallback.
        assertTrue(BoardStore.saveBoard(app, boardFile(id, listOf(node("a", 20f)), "Renamed")))
        assertEquals(3, session.stageCount)
        assertEquals(2, session.wholeDocumentStages)
        assertTrue(session.lastResult!!.wholeDocument)
        assertEquals(listOf(20f), session.workingNodes.map { it.x })

        // All commits before the undo boundary coalesce into one interaction.
        assertEquals(0, session.retiredInteractions)
        assertTrue(session.hotOps.size >= 3)
        assertEquals(1, BoardStore.endBoardInteraction(id))
        assertEquals(1, session.retiredInteractions)
        assertTrue(session.hotOps.isEmpty())

        assertTrue(BoardStore.saveBoard(app, boardFile(id, listOf(node("a", 30f)), "Renamed")))
        assertEquals(2, BoardStore.endBoardInteraction(id))
        assertEquals(2, session.retiredInteractions)
    }

    @Test
    fun projectStoreSaveStagesDeltasAndFallsBackForNonNodeChanges() {
        ProjectStore.endProjectInteraction()
        val before = ProjectStore.projectSaveSession()
        val baseStages = before?.stageCount ?: 0
        val baseWhole = before?.wholeDocumentStages ?: 0

        ProjectStore.save(app, snapshot(listOf(node("p1", 0f)), "Project"))
        val session = ProjectStore.projectSaveSession()
        assertNotNull("ProjectStore.save must stage a save session", session)
        session!!
        assertEquals(baseStages + 1, session.stageCount)
        assertEquals(baseWhole + 1, session.wholeDocumentStages)

        ProjectStore.save(app, snapshot(listOf(node("p1", 15f)), "Project"))
        assertEquals(baseStages + 2, session.stageCount)
        assertEquals(baseWhole + 1, session.wholeDocumentStages)
        assertFalse(session.lastResult!!.wholeDocument)
        assertTrue(session.lastResult!!.ops.any { it is StorageHotOp.PutNode && it.id == "p1" })
        assertEquals(listOf(15f), session.workingNodes.map { it.x })

        // Non-node change: fall back to the whole-document diff.
        ProjectStore.save(app, snapshot(listOf(node("p1", 25f)), "Other"))
        assertEquals(baseWhole + 2, session.wholeDocumentStages)
        assertTrue(session.lastResult!!.wholeDocument)
        assertEquals(listOf(25f), session.workingNodes.map { it.x })
    }

    @Test
    fun viewModelUndoBoundaryRetiresBoardSaveInteraction() {
        val vm = StudioViewModel(app)
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60))
            val s = vm.uiState.value
            if (s.canvasWidthDp > 0f && s.catalogueItems.isNotEmpty() && s.activeBoardId.isNotBlank()) break
            Thread.sleep(30)
        }
        val boardId = vm.uiState.value.activeBoardId
        assertTrue(boardId.isNotBlank())
        val id1 = "retire-node-1"
        vm.addNode(node(id1, 5f))
        val saveDeadline = System.currentTimeMillis() + 8_000
        while (System.currentTimeMillis() < saveDeadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
            val saved = BoardStore.loadBoard(app, boardId)
            if (saved != null && saved.project.nodes.any { it.id == id1 }) break
            Thread.sleep(40)
        }
        val session = BoardStore.boardSaveSession(boardId)
        assertNotNull("the view-model save must reach the BoardStore save session", session)
        val before = session!!.retiredInteractions
        // The next undoable action starts a new undo step, which closes the
        // earlier save's hot ops into one interaction.
        vm.addNode(node("retire-node-2", 35f))
        assertEquals(before + 1, session.retiredInteractions)
    }
}
