package com.example.inkstudio.engine.imports

import com.example.inkstudio.model.LayerGroup
import com.example.inkstudio.model.SceneNode

/**
 * Keeps imported layers together. One group holds the whole import, so the user
 * can select or move it as one item, and can release the layers with Ungroup.
 */
object ImportGrouping {

    data class Result(
        val nodes: List<SceneNode>,
        val groups: List<LayerGroup>,
        val groupId: String?
    )

    /**
     * Wraps the nodes in [nodeIds] in one new top-level group named [groupName].
     * Top-level groups in [groups] become child groups of the new group, so PSD
     * layer groups are kept inside the import group. Nodes that are not in
     * [nodeIds] and groups that are not in [groups] are not touched; callers pass
     * only the groups that belong to this import.
     *
     * A single layer is left as it is: there is nothing to keep together.
     */
    fun wrap(
        nodes: List<SceneNode>,
        groups: List<LayerGroup>,
        nodeIds: Set<String>,
        groupId: String,
        groupName: String
    ): Result {
        val targets = nodes.filter { it.id in nodeIds }
        if (targets.size < 2) return Result(nodes, groups, null)
        val groupIds = groups.map { it.id }.toSet()
        val nextNodes = nodes.map { n ->
            when {
                n.id !in nodeIds -> n
                n.groupId != null && n.groupId in groupIds -> n
                else -> n.copy(groupId = groupId)
            }
        }
        val nextGroups = groups.map { g ->
            if (g.parentGroupId == null) g.copy(parentGroupId = groupId) else g
        } + LayerGroup(id = groupId, name = groupName, parentGroupId = null, collapsed = false)
        return Result(nextNodes, nextGroups, groupId)
    }
}
