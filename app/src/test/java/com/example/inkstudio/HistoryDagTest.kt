package com.example.inkstudio

import com.example.inkstudio.engine.HistoryDag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryDagTest {
    @Test
    fun appendMovesHeadAndKeepsRevisionIndexTipsAndResources() {
        val dag = HistoryDag<String>()
        val a = dag.append("a", mapOf("nodes" to "h1"))
        val b = dag.append("b", mapOf("nodes" to "h2"))
        val c = dag.append("c")

        assertEquals(listOf(a.id, b.id, c.id), dag.stepsInOrder().map { it.id })
        assertEquals(a, dag.stepAtRevision(0))
        assertEquals(b, dag.stepAtRevision(1))
        assertEquals(c, dag.stepAtRevision(2))
        assertEquals(setOf(c.id), dag.tips)
        assertEquals("h2", dag.step(b.id)?.resources?.get("nodes"))
        assertNull(dag.resourceHash("nodes"))

        dag.moveHead(b.id)
        assertEquals(b.id, dag.headId)
        assertEquals(setOf(c.id), dag.tips)
        assertEquals("h2", dag.resourceHash("nodes"))
        assertNull(dag.newestChild(b.id)?.let { null })
        assertEquals(c.id, dag.newestChild(b.id)?.id)
    }

    @Test
    fun branchFromPreviewedStepKeepsBothTips() {
        val dag = HistoryDag<String>()
        val root = dag.append("root")
        val first = dag.append("first")
        dag.moveHead(root.id)
        val second = dag.append("second")

        assertEquals(setOf(first.id, second.id), dag.tips)
        assertEquals(second.id, dag.newestChild(root.id)?.id)
        // Moving the head never edits or removes the other branch.
        dag.moveHead(first.id)
        assertEquals("first", dag.head()?.snapshot)
        assertEquals(setOf(first.id, second.id), dag.tips)
    }

    @Test
    fun removedStepSubtreeCanBeRestoredWhileParentLives() {
        val dag = HistoryDag<String>()
        val root = dag.append("root")
        val child = dag.append("child")
        val grandchild = dag.append("grandchild")

        assertTrue(dag.removeStep(child.id))
        assertNull(dag.step(child.id))
        assertNull(dag.step(grandchild.id))
        assertEquals(root.id, dag.headId)
        assertEquals(root.rev, dag.stepAtRevision(root.rev)?.rev)
        assertNull(dag.stepAtRevision(grandchild.rev))
        assertFalse(dag.restoreStep(999))

        assertTrue(dag.restoreStep(child.id))
        assertNotNull(dag.step(child.id))
        assertNotNull(dag.step(grandchild.id))
        assertEquals(grandchild.id, dag.newestChild(child.id)?.id)
        assertEquals(setOf(grandchild.id), dag.tips)
    }

    @Test
    fun removingRootClearsHeadAndRestoringBringsRootBack() {
        val dag = HistoryDag<String>()
        val root = dag.append("root")
        dag.append("child")
        assertTrue(dag.removeStep(root.id))
        assertNull(dag.headId)
        assertTrue(dag.tips.isEmpty())
        assertTrue(dag.restoreStep(root.id))
        assertEquals(root.id, dag.headId)
    }
}
