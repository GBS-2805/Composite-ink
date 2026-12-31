package com.example.inkstudio.engine

import com.example.inkstudio.model.SceneNode

/*
 * Adapted from Graphite, editor/src/messages/portfolio/document/document_message_handler.rs
 * (commit_storage_snapshot), editor/src/messages/portfolio/document/document_history.rs
 * (retire_storage_interaction, stage_snapshot, stage_graph, stage_whole_document,
 * stage_recorded) and editor/src/messages/portfolio/document/utility_types/network_interface/
 * editor_delta.rs (EditorDelta, construct_batch).
 * Graphite is Copyright (c) 2020 - 2026 Graphite, Apache License 2.0.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy at
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations
 * under the License.
 */

/** One recorded edit against the scene store. */
sealed interface EditorDelta {
    data class AddNode(val node: SceneNode, val index: Int) : EditorDelta
    data class RemoveNode(val id: String, val snapshot: SceneNode) : EditorDelta
    data class ReplaceNode(val id: String, val before: SceneNode, val after: SceneNode) : EditorDelta
    data class SetOrder(val order: List<String>) : EditorDelta
}

/** One storage operation staged into the working copy as a hot op. */
sealed interface StorageHotOp {
    data class PutNode(val id: String, val node: SceneNode, val index: Int) : StorageHotOp
    data class DeleteNode(val id: String) : StorageHotOp
    data class SetOrder(val order: List<String>) : StorageHotOp
}

/** Thrown when recorded deltas cannot construct a batch. */
class NeedsWholeDocumentStage(message: String) : Exception(message)

/**
 * Scene store that records an [EditorDelta] on every mutation. [replaceAll]
 * bypasses the recorder, so the next commit must stage a whole-document diff.
 */
class SceneDeltaStore(initial: List<SceneNode> = emptyList()) {
    private var current: List<SceneNode> = initial.toList()
    private val recorded = ArrayList<EditorDelta>()
    private var wholeDocumentNeeded = false

    fun nodes(): List<SceneNode> = current

    fun addNode(node: SceneNode, index: Int = current.size): Boolean {
        if (current.any { it.id == node.id }) return false
        val at = index.coerceIn(0, current.size)
        current = current.toMutableList().also { it.add(at, node) }
        recorded.add(EditorDelta.AddNode(node, at))
        return true
    }

    fun removeNode(id: String): SceneNode? {
        val at = current.indexOfFirst { it.id == id }
        if (at < 0) return null
        val snapshot = current[at]
        current = current.toMutableList().also { it.removeAt(at) }
        recorded.add(EditorDelta.RemoveNode(id, snapshot))
        return snapshot
    }

    fun updateNode(id: String, updater: (SceneNode) -> SceneNode): Boolean {
        val at = current.indexOfFirst { it.id == id }
        if (at < 0) return false
        val before = current[at]
        val after = updater(before)
        if (after == before) return false
        current = current.toMutableList().also { it[at] = after }
        recorded.add(EditorDelta.ReplaceNode(id, before, after))
        return true
    }

    fun reorder(order: List<String>): Boolean {
        if (order.size != current.size || order.toSet() != current.map { it.id }.toSet()) return false
        if (order == current.map { it.id }) return false
        val byId = current.associateBy { it.id }
        current = order.mapNotNull { byId[it] }
        recorded.add(EditorDelta.SetOrder(order))
        return true
    }

    /** Direct bulk replacement that the recorder cannot describe. */
    fun replaceAll(nodes: List<SceneNode>) {
        current = nodes.toList()
        wholeDocumentNeeded = true
    }

    /** Marks a mutation that bypassed the recorder. */
    fun markUnrecordedChange() {
        wholeDocumentNeeded = true
    }

    /** Drains the recorded deltas since the last commit. */
    fun takeDeltas(): List<EditorDelta> {
        val out = recorded.toList()
        recorded.clear()
        return out
    }

    fun needsWholeDocumentStage(): Boolean = wholeDocumentNeeded

    internal fun clearWholeDocumentStage() {
        wholeDocumentNeeded = false
    }
}

/** Working copy that holds staged hot ops until an undo-step boundary closes them. */
class SceneStorageSession(initial: List<SceneNode> = emptyList()) {
    var working: List<SceneNode> = initial.toList()
        private set
    private val hot = ArrayList<StorageHotOp>()

    val hotOps: List<StorageHotOp> get() = hot.toList()
    var retiredInteractions: Int = 0
        private set
    var retiredOpCount: Int = 0
        private set

    val hasPendingInteraction: Boolean get() = hot.isNotEmpty()

    internal fun stage(ops: List<StorageHotOp>) {
        if (ops.isEmpty()) return
        hot.addAll(ops)
        working = applyOps(working, ops)
    }

    /** Closes the pending hot ops into one retired interaction. Returns the count. */
    fun retireInteraction(): Int {
        if (hot.isNotEmpty()) {
            retiredInteractions++
            retiredOpCount += hot.size
            hot.clear()
        }
        return retiredInteractions
    }
}

/** Result of one commit. */
data class CommitResult(
    val ops: List<StorageHotOp>,
    val wholeDocument: Boolean,
    val staged: Boolean
)

/**
 * Converts the store's recorded deltas into storage ops and stages them into
 * the working copy. When the deltas cannot describe the change (or the store
 * bypassed the recorder), it diffs the whole document instead. Staging never
 * retires an interaction; [endInteraction] does that at undo-step boundaries,
 * so several commits in one drag coalesce into one interaction.
 */
class SceneDeltaStager(private val session: SceneStorageSession) {
    var needsWholeDocumentStage: Boolean = false
        private set

    fun requireWholeDocumentStage() {
        needsWholeDocumentStage = true
    }

    fun commit(store: SceneDeltaStore): CommitResult {
        val deltas = store.takeDeltas()
        val whole = needsWholeDocumentStage || store.needsWholeDocumentStage()
        if (!whole && deltas.isEmpty()) return CommitResult(emptyList(), false, false)

        var wholeDocument = whole
        val ops = if (whole) {
            computeWholeDocumentDiff(session.working, store.nodes())
        } else {
            try {
                constructBatch(deltas, session.working)
            } catch (_: NeedsWholeDocumentStage) {
                wholeDocument = true
                computeWholeDocumentDiff(session.working, store.nodes())
            }
        }
        session.stage(ops)
        needsWholeDocumentStage = false
        store.clearWholeDocumentStage()
        return CommitResult(ops, wholeDocument, ops.isNotEmpty())
    }

    /** Closes the hot ops staged since the last boundary into one interaction. */
    fun endInteraction(): Int = session.retireInteraction()

    private fun constructBatch(deltas: List<EditorDelta>, working: List<SceneNode>): List<StorageHotOp> {
        var nodes = working.toMutableList()
        val ops = ArrayList<StorageHotOp>()
        for (delta in deltas) {
            when (delta) {
                is EditorDelta.AddNode -> {
                    if (nodes.any { it.id == delta.node.id }) {
                        throw NeedsWholeDocumentStage("node ${delta.node.id} already exists")
                    }
                    val at = delta.index.coerceIn(0, nodes.size)
                    nodes.add(at, delta.node)
                    ops.add(StorageHotOp.PutNode(delta.node.id, delta.node, at))
                }
                is EditorDelta.RemoveNode -> {
                    val at = nodes.indexOfFirst { it.id == delta.id }
                    if (at < 0) throw NeedsWholeDocumentStage("node ${delta.id} is missing")
                    nodes.removeAt(at)
                    ops.add(StorageHotOp.DeleteNode(delta.id))
                }
                is EditorDelta.ReplaceNode -> {
                    val at = nodes.indexOfFirst { it.id == delta.id }
                    if (at < 0) throw NeedsWholeDocumentStage("node ${delta.id} is missing")
                    nodes[at] = delta.after
                    ops.add(StorageHotOp.PutNode(delta.id, delta.after, at))
                }
                is EditorDelta.SetOrder -> {
                    if (delta.order.size != nodes.size || delta.order.toSet() != nodes.map { it.id }.toSet()) {
                        throw NeedsWholeDocumentStage("order does not match the working copy")
                    }
                    val byId = nodes.associateBy { it.id }
                    nodes = delta.order.mapNotNull { byId[it] }.toMutableList()
                    ops.add(StorageHotOp.SetOrder(delta.order))
                }
            }
        }
        return ops
    }

    companion object {
        /** Diff from the working copy to [target], used when deltas cannot describe the change. */
        fun computeWholeDocumentDiff(working: List<SceneNode>, target: List<SceneNode>): List<StorageHotOp> {
            val oldById = working.associateBy { it.id }
            val newById = target.associateBy { it.id }
            val ops = ArrayList<StorageHotOp>()
            working.forEach { node ->
                if (node.id !in newById) ops.add(StorageHotOp.DeleteNode(node.id))
            }
            target.forEachIndexed { index, node ->
                if (oldById[node.id] != node) {
                    ops.add(StorageHotOp.PutNode(node.id, node, index))
                }
            }
            if (working.map { it.id } != target.map { it.id }) {
                ops.add(StorageHotOp.SetOrder(target.map { it.id }))
            }
            return ops
        }
    }
}

private fun applyOps(working: List<SceneNode>, ops: List<StorageHotOp>): List<SceneNode> {
    var nodes = working.toMutableList()
    for (op in ops) {
        when (op) {
            is StorageHotOp.PutNode -> {
                val at = nodes.indexOfFirst { it.id == op.id }
                if (at >= 0) {
                    nodes[at] = op.node
                } else {
                    nodes.add(op.index.coerceIn(0, nodes.size), op.node)
                }
            }
            is StorageHotOp.DeleteNode -> {
                val at = nodes.indexOfFirst { it.id == op.id }
                if (at >= 0) nodes.removeAt(at)
            }
            is StorageHotOp.SetOrder -> {
                val byId = nodes.associateBy { it.id }
                if (op.order.size == nodes.size && op.order.all { it in byId }) {
                    nodes = op.order.mapNotNull { byId[it] }.toMutableList()
                }
            }
        }
    }
    return nodes
}
