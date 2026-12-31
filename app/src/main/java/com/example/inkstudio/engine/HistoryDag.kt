package com.example.inkstudio.engine

/**
 * One history step in a branchable graph. Steps keep insertion order (a
 * topological order because a parent is always appended before its children).
 */
data class HistoryStep<T>(
    val id: Int,
    val rev: Int,
    val parentId: Int?,
    val snapshot: T,
    val resources: Map<String, String> = emptyMap()
)

/**
 * Branchable document history with a movable head, rev index and tips.
 * The head can move to any live step without committing; the next append
 * creates a child of the current head. Removing a step also removes its
 * descendants, and a removed subtree can be restored while its parent is live.
 */
class HistoryDag<T> {
    private val steps = LinkedHashMap<Int, HistoryStep<T>>()
    private val revToId = HashMap<Int, Int>()
    private val removedBatches = ArrayList<List<HistoryStep<T>>>()
    private var nextId = 1
    private var nextRev = 0

    var headId: Int? = null
        private set

    val size: Int get() = steps.size

    /** Tips are live steps that no live step points at as a parent. */
    val tips: Set<Int>
        get() {
            val parentIds = steps.values.mapNotNull { it.parentId }.toSet()
            return steps.values.filter { it.id !in parentIds }.map { it.id }.toSet()
        }

    fun stepsInOrder(): List<HistoryStep<T>> = steps.values.toList()

    fun step(id: Int): HistoryStep<T>? = steps[id]

    fun stepAtRevision(rev: Int): HistoryStep<T>? = revToId[rev]?.let { steps[it] }

    fun head(): HistoryStep<T>? = headId?.let { steps[it] }

    fun parentOfHead(): HistoryStep<T>? = head()?.parentId?.let { steps[it] }

    fun children(id: Int): List<HistoryStep<T>> = steps.values.filter { it.parentId == id }

    /** Most recently created child, the branch used by redo. */
    fun newestChild(id: Int): HistoryStep<T>? = children(id).maxByOrNull { it.rev }

    /** Adds a child of the current head and moves the head to it. */
    fun append(snapshot: T, resources: Map<String, String> = emptyMap()): HistoryStep<T> {
        val step = HistoryStep(
            id = nextId++,
            rev = nextRev++,
            parentId = headId,
            snapshot = snapshot,
            resources = resources
        )
        steps[step.id] = step
        revToId[step.rev] = step.id
        headId = step.id
        return step
    }

    /** Moves the head to a live step without changing the snapshot. */
    fun moveHead(id: Int): HistoryStep<T>? {
        val step = steps[id] ?: return null
        headId = id
        return step
    }

    /**
     * Removes a step and its live descendants. The head moves to the removed
     * step's parent. The subtree is kept so [restoreStep] can bring it back.
     */
    fun removeStep(id: Int): Boolean {
        val root = steps[id] ?: return false
        val doomed = LinkedHashSet<Int>()
        val queue = ArrayDeque<Int>()
        queue.add(root.id)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            if (!doomed.add(cur)) continue
            steps.values.forEach { if (it.parentId == cur) queue.add(it.id) }
        }
        val removed = steps.values.filter { it.id in doomed }.sortedBy { it.rev }
        removed.forEach {
            steps.remove(it.id)
            revToId.remove(it.rev)
        }
        removedBatches.add(removed)
        if (headId in doomed) {
            headId = root.parentId?.takeIf { it in steps }
        }
        return true
    }

    /** Restores a removed step subtree when its parent is live (or it was a root). */
    fun restoreStep(id: Int): Boolean {
        val batch = removedBatches.firstOrNull { list -> list.any { it.id == id } } ?: return false
        val root = batch.first { it.id == id }
        if (root.parentId != null && root.parentId !in steps) return false
        removedBatches.remove(batch)
        for (step in batch.sortedBy { it.rev }) {
            steps[step.id] = step
            revToId[step.rev] = step.id
            if (step.id >= nextId) nextId = step.id + 1
            if (step.rev >= nextRev) nextRev = step.rev + 1
        }
        if (headId == null) headId = root.id
        return true
    }

    fun resourceHash(name: String): String? = head()?.resources?.get(name)

    fun clear() {
        steps.clear()
        revToId.clear()
        removedBatches.clear()
        headId = null
        nextId = 1
        nextRev = 0
    }
}
