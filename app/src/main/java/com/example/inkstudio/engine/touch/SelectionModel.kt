package com.example.inkstudio.engine.touch

/**
 * Ordered selection model.
 *
 * The order is the order the user selected items, and it is the order spacing
 * and step-and-repeat follow. Two or more selected items show a count chip;
 * tapping the chip opens the same commands as the bottom panel.
 */
data class SelectionModel(val orderedIds: List<String> = emptyList()) {
    val count: Int get() = orderedIds.size
    val showCountChip: Boolean get() = count >= 2
    val isEmpty: Boolean get() = orderedIds.isEmpty()

    /** Replaces the selection with [ids], keeping their order and dropping duplicates. */
    fun select(ids: List<String>): SelectionModel = SelectionModel(ids.distinct())

    /** A plain tap selects only [id]. */
    fun tap(id: String): SelectionModel = SelectionModel(listOf(id))

    /** Adds [id] at the end, or removes it when already selected. Order is kept. */
    fun toggle(id: String): SelectionModel =
        if (id in orderedIds) SelectionModel(orderedIds.filter { it != id })
        else SelectionModel(orderedIds + id)

    /** Appends ids that are not selected yet, in the given order. */
    fun add(ids: List<String>): SelectionModel {
        val out = orderedIds.toMutableList()
        for (id in ids) if (id !in out) out += id
        return SelectionModel(out)
    }

    fun remove(ids: Collection<String>): SelectionModel =
        SelectionModel(orderedIds.filter { it !in ids })

    fun clear(): SelectionModel = SelectionModel(emptyList())

    fun contains(id: String): Boolean = id in orderedIds

    /** Drops ids that no longer exist, for example after a delete. */
    fun prune(existingIds: Set<String>): SelectionModel =
        SelectionModel(orderedIds.filter { it in existingIds })

    /** Label for the count chip: "3 SELECTED" for two or more, otherwise empty. */
    fun chipLabel(): String = when {
        count >= 2 -> "$count SELECTED"
        else -> ""
    }
}
