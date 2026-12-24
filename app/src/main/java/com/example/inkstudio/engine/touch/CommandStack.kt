package com.example.inkstudio.engine.touch

/** One editor change: takes the state before the change and returns the state after it. */
interface EditorCommand<T> {
    val label: String
    fun apply(before: T): T
}

/**
 * Undo/redo stack where every change is a command with a before and an after
 * snapshot.
 *
 * - [execute] records one command.
 * - A drag calls [beginDrag] once with the snapshot before the drag, sends live
 *   states through [preview], then [commitDrag] records exactly one command on
 *   release. [cancelDrag] restores the snapshot and records nothing.
 * - [undo] and [redo] move through the recorded commands.
 */
class CommandStack<T>(initial: T, val limit: Int = 100) {
    private data class Entry<T>(val label: String, val before: T, val after: T)

    private val undoList = ArrayDeque<Entry<T>>()
    private val redoList = ArrayDeque<Entry<T>>()
    private var state: T = initial
    private var dragBefore: T? = null
    private var dragActive = false

    var lastLabel: String? = null
        private set

    val current: T get() = state
    val canUndo: Boolean get() = undoList.isNotEmpty()
    val canRedo: Boolean get() = redoList.isNotEmpty()
    val undoDepth: Int get() = undoList.size
    val redoDepth: Int get() = redoList.size
    val dragging: Boolean get() = dragActive

    /** Applies a new state and records one undo step. A no-op (same state) records nothing. */
    fun execute(label: String, next: T): T {
        if (next == state) return state
        undoList.addLast(Entry(label, state, next))
        while (undoList.size > limit) undoList.removeFirst()
        redoList.clear()
        state = next
        lastLabel = label
        return state
    }

    fun execute(command: EditorCommand<T>): T = execute(command.label, command.apply(state))

    /** Starts a drag from [before]; live updates come through [preview]. */
    fun beginDrag(before: T): T {
        dragBefore = before
        dragActive = true
        state = before
        return state
    }

    /** Updates the live state during a drag without touching the undo history. */
    fun preview(after: T): T {
        if (!dragActive) return state
        state = after
        return state
    }

    /** Ends a drag and records ONE command from the drag start to the current state. */
    fun commitDrag(label: String): T {
        val before = dragBefore
        dragBefore = null
        dragActive = false
        if (before == null || before == state) return state
        undoList.addLast(Entry(label, before, state))
        while (undoList.size > limit) undoList.removeFirst()
        redoList.clear()
        lastLabel = label
        return state
    }

    /** Ends a drag without recording, restoring the snapshot taken in [beginDrag]. */
    fun cancelDrag(): T {
        val before = dragBefore
        dragBefore = null
        dragActive = false
        if (before != null) state = before
        return state
    }

    /** Steps back one command and returns the restored state, or null when nothing to undo. */
    fun undo(): T? {
        if (dragActive) return null
        val entry = undoList.removeLastOrNull() ?: return null
        redoList.addLast(entry)
        state = entry.before
        lastLabel = entry.label
        return state
    }

    /** Steps forward one command and returns the restored state, or null when nothing to redo. */
    fun redo(): T? {
        if (dragActive) return null
        val entry = redoList.removeLastOrNull() ?: return null
        undoList.addLast(entry)
        while (undoList.size > limit) undoList.removeFirst()
        state = entry.after
        lastLabel = entry.label
        return state
    }
}
