package com.example.inkstudio.data

import com.example.inkstudio.model.LayerGroup
import com.example.inkstudio.model.LayerTarget
import com.example.inkstudio.model.SceneNode

/**
 * Layer list rules shared by the ViewModel, the panel and the unit tests.
 *
 * The scene list is bottom-to-top. The panel shows it top-first. A group row is placed
 * at the highest position of its descendants, so a group moves with its top layer.
 */
object LayerTree {

    data class Row(
        val key: String,
        val group: LayerGroup? = null,
        val node: SceneNode? = null,
        val depth: Int,
        val collapsed: Boolean = false,
        val descendantCount: Int = 0
    ) {
        val isGroup: Boolean get() = group != null
        val target: LayerTarget get() = LayerTarget(groupId = group?.id, nodeId = node?.id)
    }

    data class GroupResult(
        val nodes: List<SceneNode>,
        val groups: List<LayerGroup>,
        val selectedNodeIds: List<String>,
        val groupId: String
    )

    data class UngroupResult(
        val nodes: List<SceneNode>,
        val groups: List<LayerGroup>,
        val selectedNodeIds: List<String>
    )

    data class DuplicateResult(
        val nodes: List<SceneNode>,
        val groups: List<LayerGroup>,
        val selectedNodeIds: List<String>
    )

    enum class LayerFilter(val id: String, val label: String) {
        ALL("all", "All"),
        TEXT("text", "Text"),
        SHAPE("shape", "Shape"),
        BLOCK("block", "Block"),
        MEDIA("media", "Media")
    }

    /** Filters layer nodes by case-insensitive search query and type category filter. */
    fun filterNodes(
        nodes: List<SceneNode>,
        query: String,
        filter: LayerFilter
    ): List<SceneNode> {
        val q = query.trim()
        return nodes.filter { n ->
            val matchesFilter = when (filter) {
                LayerFilter.ALL -> true
                LayerFilter.TEXT -> n.type == com.example.inkstudio.model.NodeType.TEXT
                LayerFilter.SHAPE -> n.type in setOf(
                    com.example.inkstudio.model.NodeType.RECT,
                    com.example.inkstudio.model.NodeType.ELLIPSE,
                    com.example.inkstudio.model.NodeType.POLYGON,
                    com.example.inkstudio.model.NodeType.STAR,
                    com.example.inkstudio.model.NodeType.LINE,
                    com.example.inkstudio.model.NodeType.PATH
                )
                LayerFilter.BLOCK -> n.type == com.example.inkstudio.model.NodeType.COMPONENT ||
                    n.type == com.example.inkstudio.model.NodeType.CARD ||
                    !n.htmlBlockId.isNullOrBlank() ||
                    !n.benchoBlock.isNullOrBlank()
                LayerFilter.MEDIA -> n.type == com.example.inkstudio.model.NodeType.IMAGE
            }
            if (!matchesFilter) return@filter false
            if (q.isEmpty()) return@filter true
            n.name.contains(q, ignoreCase = true) ||
                n.type.name.contains(q, ignoreCase = true) ||
                (n.text?.contains(q, ignoreCase = true) == true)
        }
    }

    fun nodeKey(id: String) = "n:$id"
    fun groupKey(id: String) = "g:$id"

    /**
     * Short mono type tag for a layer row (mockup 22): CARD, TEXT, CTA, IMAGE, or the
     * shape type. Blocks (Bencho / HTML) count as CARD; components count as CTA.
     */
    fun typeTag(node: SceneNode): String = when {
        node.benchoBlock != null || !node.htmlBlockId.isNullOrBlank() -> "CARD"
        node.type == com.example.inkstudio.model.NodeType.TEXT -> "TEXT"
        node.type == com.example.inkstudio.model.NodeType.CARD -> "CARD"
        node.type == com.example.inkstudio.model.NodeType.COMPONENT -> "CTA"
        node.type == com.example.inkstudio.model.NodeType.IMAGE -> "IMAGE"
        else -> node.type.name.uppercase(java.util.Locale.US)
    }

    /** All node ids inside a group, including groups nested inside it. */
    fun descendantNodeIds(nodes: List<SceneNode>, groups: List<LayerGroup>, groupId: String): Set<String> {
        val groupIds = descendantGroupIds(groups, groupId)
        return nodes.filter { it.groupId in groupIds }.map { it.id }.toSet()
    }

    /** A group plus every group nested under it. */
    fun descendantGroupIds(groups: List<LayerGroup>, groupId: String): Set<String> {
        val ids = mutableSetOf(groupId)
        var changed = true
        while (changed) {
            changed = false
            groups.forEach { g ->
                if (g.parentGroupId in ids && ids.add(g.id)) changed = true
            }
        }
        return ids
    }

    /** Top-first rows for the active board, with group rows and indentation. */
    fun build(nodes: List<SceneNode>, groups: List<LayerGroup>, query: String = ""): List<Row> {
        val q = query.trim()
        val groupIds = groups.map { it.id }.toSet()
        val indexById = nodes.withIndex().associate { it.value.id to it.index }
        val descCache = HashMap<String, Set<String>>()
        fun desc(groupId: String): Set<String> =
            descCache.getOrPut(groupId) { descendantNodeIds(nodes, groups, groupId) }

        fun parentOf(group: LayerGroup): String? =
            group.parentGroupId?.takeIf { it in groupIds }

        fun nodeMatches(n: SceneNode): Boolean =
            n.name.contains(q, ignoreCase = true) || n.type.name.contains(q, ignoreCase = true)

        fun groupNameMatches(g: LayerGroup): Boolean = g.name.contains(q, ignoreCase = true)

        fun groupHasMatch(g: LayerGroup): Boolean =
            desc(g.id).any { id -> nodes.firstOrNull { it.id == id }?.let(::nodeMatches) == true }

        data class Entry(val sort: Int, val rows: List<Row>)

        fun walk(parentId: String?, depth: Int, path: Set<String>): List<Row> {
            val entries = mutableListOf<Entry>()

            groups.filter { parentOf(it) == parentId }.forEach { g ->
                // Phase H3: a group with no children keeps its row (count 0) so a layer can be dropped into it.
                if (g.id in path) return@forEach
                if (q.isNotEmpty() && !groupNameMatches(g) && !groupHasMatch(g)) return@forEach
                // While searching, a group row appears for a matching child even if collapsed.
                val children = if (g.collapsed && q.isEmpty()) emptyList() else walk(g.id, depth + 1, path + g.id)
                if (q.isNotEmpty() && children.isEmpty() && !groupNameMatches(g)) return@forEach
                val top = desc(g.id).maxOfOrNull { indexById[it] ?: -1 } ?: -1
                entries += Entry(
                    sort = top,
                    rows = listOf(
                        Row(
                            key = groupKey(g.id),
                            group = g,
                            depth = depth,
                            collapsed = g.collapsed && q.isEmpty(),
                            descendantCount = desc(g.id).size
                        )
                    ) + children
                )
            }

            nodes.filter { (it.groupId?.takeIf { gid -> gid in groupIds }) == parentId }.forEach { n ->
                if (q.isNotEmpty() && !nodeMatches(n)) return@forEach
                entries += Entry(
                    sort = indexById[n.id] ?: -1,
                    rows = listOf(Row(key = nodeKey(n.id), node = n, depth = depth))
                )
            }

            return entries.sortedByDescending { it.sort }.flatMap { it.rows }
        }

        return walk(null, 0, emptySet())
    }

    /** Makes a group around the selected layers, or around whole selected groups. */
    fun group(
        nodes: List<SceneNode>,
        groups: List<LayerGroup>,
        selectedIds: List<String>,
        activeArtboardId: String,
        newGroupId: String,
        newGroupName: String
    ): GroupResult? {
        val activeNodes = nodes.filter { it.artboardId == activeArtboardId || it.artboardId.isBlank() }
        val selected = activeNodes.map { it.id }.filter { it in selectedIds }.toSet()
        if (selected.size < 2) return null

        val descByGroup = groups.associate { it.id to descendantNodeIds(nodes, groups, it.id) }
        val fullGroups = groups.filter { g ->
            val ids = descByGroup[g.id].orEmpty()
            ids.isNotEmpty() && ids.all { it in selected }
        }
        val fullIds = fullGroups.map { it.id }.toSet()
        val outerGroups = fullGroups.filter { it.parentGroupId !in fullIds }
        val covered = outerGroups.flatMap { descByGroup[it.id].orEmpty() }.toSet()

        // A new group sits inside the common parent, if every selected item shares one.
        val parents = mutableSetOf<String?>()
        outerGroups.forEach { parents += it.parentGroupId?.takeIf { p -> groups.any { g -> g.id == p } } }
        activeNodes.filter { it.id in selected && it.id !in covered }.forEach { n ->
            parents += n.groupId?.takeIf { gid -> groups.any { it.id == gid } }
        }
        val commonParent = parents.singleOrNull()?.takeIf { it == null || groups.any { g -> g.id == it } }

        val nextGroups = groups.map { g ->
            if (g.id in outerGroups.map { it.id }) g.copy(parentGroupId = newGroupId) else g
        } + LayerGroup(newGroupId, newGroupName, commonParent, false)

        val nextNodes = nodes.map { n ->
            when {
                n.id !in selected -> n
                n.id in covered -> n
                else -> n.copy(groupId = newGroupId)
            }
        }
        return GroupResult(nextNodes, nextGroups, selected.toList(), newGroupId)
    }

    /** Dissolves selected groups and releases partly selected children. */
    fun ungroup(
        nodes: List<SceneNode>,
        groups: List<LayerGroup>,
        selectedIds: List<String>,
        activeArtboardId: String
    ): UngroupResult? {
        val activeNodes = nodes.filter { it.artboardId == activeArtboardId || it.artboardId.isBlank() }
        val selected = activeNodes.map { it.id }.filter { it in selectedIds }.toSet()
        if (selected.isEmpty()) return null

        val descByGroup = groups.associate { it.id to descendantNodeIds(nodes, groups, it.id) }
        val fullGroups = groups.filter { g ->
            val ids = descByGroup[g.id].orEmpty()
            ids.isNotEmpty() && ids.all { it in selected }
        }
        val fullIds = fullGroups.map { it.id }.toSet()
        val outerGroups = fullGroups.filter { it.parentGroupId !in fullIds }
        if (outerGroups.isEmpty() && activeNodes.none { it.id in selected && it.groupId != null }) return null

        val removed = outerGroups.associateBy { it.id }
        val removedParent = removed.mapValues { it.value.parentGroupId }
        val remainingInside = removed.keys.flatMap { removedId ->
            descendantGroupIds(groups, removedId).filter { it != removedId }
        }.toSet()
        var nextGroups = groups.filterNot { it.id in removed.keys }
        nextGroups = nextGroups.map { g ->
            if (g.parentGroupId in removed.keys) g.copy(parentGroupId = removedParent[g.parentGroupId]) else g
        }

        val nextNodes = nodes.map { n ->
            when {
                n.id !in selected -> n
                n.groupId in removed.keys -> n.copy(groupId = removedParent[n.groupId])
                n.groupId != null && n.groupId !in remainingInside -> n.copy(groupId = null)
                else -> n
            }
        }

        return UngroupResult(nextNodes, pruneGroups(nextGroups, nextNodes), selected.toList())
    }

    /** Drops groups with no nodes and lifts orphans whose parent is gone. */
    fun pruneGroups(groups: List<LayerGroup>, nodes: List<SceneNode>): List<LayerGroup> {
        var changed = true
        var next = groups
        while (changed) {
            changed = false
            val ids = next.map { it.id }.toSet()
            val used = nodes.mapNotNull { it.groupId }.toSet()
            val keep = next.filter { g ->
                val hasNodes = g.id in used
                val hasChild = next.any { it.parentGroupId == g.id }
                hasNodes || hasChild
            }.map { g ->
                if (g.parentGroupId != null && g.parentGroupId !in ids) g.copy(parentGroupId = null) else g
            }
            if (keep.size != next.size) changed = true
            next = keep
        }
        return next
    }

    /** Phase H3: moves one layer into a group (the drag-onto-group-row drop). Pure list edit. */
    fun moveIntoGroup(nodes: List<SceneNode>, nodeId: String, groupId: String?): List<SceneNode> {
        val node = nodes.firstOrNull { it.id == nodeId } ?: return nodes
        if (node.groupId == groupId) return nodes
        return nodes.map { if (it.id == nodeId) it.copy(groupId = groupId) else it }
    }

    /** Moves one node above or below a target node in the scene list. */
    fun reorder(nodes: List<SceneNode>, draggedId: String, targetId: String, placeAfter: Boolean): List<SceneNode> {
        if (draggedId == targetId) return nodes
        val from = nodes.indexOfFirst { it.id == draggedId }
        if (from == -1 || nodes.none { it.id == targetId }) return nodes
        val list = nodes.toMutableList()
        val item = list.removeAt(from)
        val target = list.indexOfFirst { it.id == targetId }
        if (target == -1) return nodes
        val at = if (placeAfter) target + 1 else target
        list.add(at.coerceIn(0, list.size), item)
        return list
    }

    /** Moves a row by a whole number of visible node rows; positive is down the panel. */
    fun moveBy(
        nodes: List<SceneNode>,
        visibleTopFirstIds: List<String>,
        draggedId: String,
        delta: Int
    ): List<SceneNode> {
        if (delta == 0) return nodes
        val visible = visibleTopFirstIds.filter { id -> nodes.any { it.id == id } }
        val from = visible.indexOf(draggedId)
        if (from == -1) return nodes
        val target = visible.getOrNull(from + delta) ?: return nodes
        return reorder(nodes, draggedId, target, placeAfter = delta < 0)
    }

    /**
     * Copies the selected layers and moves the copies by [dx], [dy]. A group whose
     * layers are all selected is copied as a whole: the copy is a new group with a
     * "Copy" name, and nested groups stay inside it. Copies of layers from a partly
     * selected group stay loose, as before.
     */
    fun duplicateSelection(
        nodes: List<SceneNode>,
        groups: List<LayerGroup>,
        selectedIds: List<String>,
        newNodeId: () -> String,
        newGroupId: () -> String,
        dx: Float = 18f,
        dy: Float = 18f
    ): DuplicateResult {
        val selectedSet = selectedIds.toSet()
        val targets = nodes.filter { it.id in selectedSet }
        if (targets.isEmpty()) return DuplicateResult(nodes, groups, emptyList())
        val targetIds = targets.map { it.id }.toSet()
        val descByGroup = groups.associate { it.id to descendantNodeIds(nodes, groups, it.id) }
        val fullGroups = groups.filter { g ->
            val ids = descByGroup[g.id].orEmpty()
            ids.isNotEmpty() && ids.all { it in targetIds }
        }
        val fullIds = fullGroups.map { it.id }.toSet()
        val groupIdMap = fullGroups.associate { it.id to newGroupId() }
        val usedNames = groups.map { it.name }.toMutableSet()
        fun copyName(name: String): String {
            val base = "$name Copy"
            var candidate = base
            var n = 2
            while (candidate in usedNames) {
                candidate = "$base $n"
                n++
            }
            usedNames += candidate
            return candidate
        }
        val clonedGroups = fullGroups.map { g ->
            val parent = g.parentGroupId
            g.copy(
                id = groupIdMap.getValue(g.id),
                name = copyName(g.name),
                parentGroupId = if (parent != null && parent in fullIds) groupIdMap.getValue(parent) else parent
            )
        }
        val clones = targets.map { src ->
            src.copy(
                id = newNodeId(),
                name = "${src.name} Copy",
                x = src.x + dx,
                y = src.y + dy,
                groupId = src.groupId?.let { groupIdMap[it] }
            )
        }
        return DuplicateResult(
            nodes = nodes + clones,
            groups = groups + clonedGroups,
            selectedNodeIds = clones.map { it.id }
        )
    }

    fun nextGroupName(groups: List<LayerGroup>): String {
        var n = 1
        while (groups.any { it.name == "Group $n" }) n++
        return "Group $n"
    }
}
