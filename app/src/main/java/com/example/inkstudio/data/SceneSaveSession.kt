package com.example.inkstudio.data

import com.example.inkstudio.engine.CommitResult
import com.example.inkstudio.engine.SceneDeltaStager
import com.example.inkstudio.engine.SceneDeltaStore
import com.example.inkstudio.engine.SceneStorageSession
import com.example.inkstudio.model.SceneNode

/**
 * Save-time adapter for [SceneDeltaStager]. Each save compares the previous
 * saved node list with the new one and records the difference as editor deltas,
 * then stages the hot ops into the session. A caller that changed data outside
 * the node list asks for [wholeDocument], so the stager diffs the whole node
 * list instead. Retiring hot ops stays at the undo-step boundary.
 */
class SceneSaveSession(initialNodes: List<SceneNode> = emptyList()) {
    private val store = SceneDeltaStore(initialNodes)
    private val storage = SceneStorageSession(initialNodes)
    private val stager = SceneDeltaStager(storage)

    var stageCount: Int = 0
        private set
    var wholeDocumentStages: Int = 0
        private set
    var lastResult: CommitResult? = null
        private set

    val workingNodes: List<SceneNode> get() = storage.working
    val hotOps get() = storage.hotOps
    val retiredInteractions: Int get() = storage.retiredInteractions
    val retiredOpCount: Int get() = storage.retiredOpCount
    val hasPendingInteraction: Boolean get() = storage.hasPendingInteraction

    @Synchronized
    fun stage(nodes: List<SceneNode>, wholeDocument: Boolean = false): CommitResult {
        val records = !wholeDocument && recordDeltas(nodes)
        if (!records) store.replaceAll(nodes)
        val result = stager.commit(store)
        stageCount++
        if (result.wholeDocument) wholeDocumentStages++
        lastResult = result
        return result
    }

    @Synchronized
    fun endInteraction(): Int = stager.endInteraction()

    private fun recordDeltas(target: List<SceneNode>): Boolean {
        val targetById = LinkedHashMap<String, SceneNode>()
        for (node in target) {
            if (targetById.put(node.id, node) != null) return false
        }
        val before = store.nodes()
        for (node in before) {
            if (node.id !in targetById) store.removeNode(node.id)
        }
        val currentById = store.nodes().associateBy { it.id }
        for (node in target) {
            val old = currentById[node.id]
            if (old == null) {
                if (!store.addNode(node)) return false
            } else if (old != node) {
                if (!store.updateNode(node.id) { node }) return false
            }
        }
        val order = target.map { it.id }
        if (store.nodes().map { it.id } != order) store.reorder(order)
        return store.nodes() == target
    }
}
