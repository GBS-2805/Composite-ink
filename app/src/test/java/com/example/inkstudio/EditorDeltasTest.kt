package com.example.inkstudio

import com.example.inkstudio.engine.SceneDeltaStager
import com.example.inkstudio.engine.SceneDeltaStore
import com.example.inkstudio.engine.SceneStorageSession
import com.example.inkstudio.engine.StorageHotOp
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorDeltasTest {

    private fun node(id: String, x: Float = 0f): SceneNode = SceneNode(
        id = id,
        name = id,
        type = NodeType.RECT,
        x = x,
        y = 0f,
        width = 10f,
        height = 10f
    )

    @Test
    fun mutationsRecordDeltasAndCommitStagesHotOpsIntoTheWorkingCopy() {
        val session = SceneStorageSession()
        val stager = SceneDeltaStager(session)
        val store = SceneDeltaStore()
        store.addNode(node("a"))
        store.addNode(node("b"))
        store.updateNode("a") { it.copy(x = 24f) }
        store.reorder(listOf("b", "a"))

        val result = stager.commit(store)
        assertTrue(result.staged)
        assertFalse(result.wholeDocument)
        assertEquals(listOf("b", "a"), session.working.map { it.id })
        assertEquals(24f, session.working.first { it.id == "a" }.x, 0f)
        assertEquals(store.nodes(), session.working)
        assertEquals(4, result.ops.size)
        assertEquals(4, session.hotOps.size)
        assertEquals(0, session.retiredInteractions)
    }

    @Test
    fun batchThatDeltasCannotDescribeFallsBackToWholeDocumentDiff() {
        val session = SceneStorageSession(listOf(node("a")))
        val stager = SceneDeltaStager(session)
        val store = SceneDeltaStore(session.working)
        store.replaceAll(listOf(node("a", 9f), node("c")))
        store.addNode(node("d"))

        val result = stager.commit(store)
        assertTrue(result.wholeDocument)
        assertTrue(result.staged)
        assertTrue(result.ops.any { it is StorageHotOp.PutNode && it.id == "c" })
        assertTrue(result.ops.any { it is StorageHotOp.PutNode && it.id == "a" })
        assertEquals(store.nodes(), session.working)

        // A recorded batch and a whole-document fallback produce the same working copy.
        val direct = SceneStorageSession(listOf(node("keep"), node("drop")))
        val directStore = SceneDeltaStore(direct.working)
        directStore.removeNode("drop")
        directStore.updateNode("keep") { it.copy(x = 40f) }
        directStore.addNode(node("new"))
        directStore.reorder(listOf("new", "keep"))
        assertFalse(SceneDeltaStager(direct).commit(directStore).wholeDocument)

        val fallbackSession = SceneStorageSession(listOf(node("keep"), node("drop")))
        val fallbackStore = SceneDeltaStore(fallbackSession.working)
        fallbackStore.replaceAll(listOf(node("new"), node("keep", 40f)))
        assertTrue(SceneDeltaStager(fallbackSession).commit(fallbackStore).wholeDocument)
        assertEquals(direct.working, fallbackSession.working)
    }

    @Test
    fun severalCommitsBetweenUndoBoundariesCoalesceIntoOneInteraction() {
        val session = SceneStorageSession()
        val stager = SceneDeltaStager(session)
        val store = SceneDeltaStore()
        store.addNode(node("a"))
        stager.commit(store)
        store.addNode(node("b"))
        store.updateNode("a") { it.copy(y = 12f) }
        stager.commit(store)

        assertEquals(0, session.retiredInteractions)
        assertTrue(session.hasPendingInteraction)
        val opsBeforeRetire = session.hotOps.size
        assertEquals(1, stager.endInteraction())
        assertEquals(0, session.hotOps.size)
        assertEquals(opsBeforeRetire, session.retiredOpCount)
        assertFalse(session.hasPendingInteraction)

        // The next undo-step boundary closes a new interaction.
        store.addNode(node("c"))
        stager.commit(store)
        assertEquals(2, stager.endInteraction())
        assertEquals(2, session.retiredInteractions)
        assertEquals(listOf("a", "b", "c"), session.working.map { it.id })
    }
}
