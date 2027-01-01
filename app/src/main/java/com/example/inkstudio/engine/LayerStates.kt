package com.example.inkstudio.engine

import com.example.inkstudio.model.LayerQuery
import com.example.inkstudio.model.LayerQueryScope
import com.example.inkstudio.model.LayerState
import com.example.inkstudio.model.SceneNode

object LayerStateOps {
    /** Captures current visibility and effect values for the given nodes. */
    fun capture(id: String, name: String, nodes: List<SceneNode>): LayerState = LayerState(
        id = id,
        name = name,
        visibility = nodes.associate { it.id to it.visible },
        effects = nodes.associate { it.id to it.fx }
    )

    /** Applies a named state to matching layer ids; other layers stay as they are. */
    fun apply(state: LayerState, nodes: List<SceneNode>): List<SceneNode> = nodes.map { n ->
        val visible = state.visibility[n.id]
        val fx = if (state.effects.containsKey(n.id)) state.effects[n.id] else n.fx
        if (visible == null && !state.effects.containsKey(n.id)) n
        else n.copy(visible = visible ?: n.visible, fx = fx)
    }

    /**
     * Returns nodes that match [query] inside [scope]. The scope limits the
     * candidate layers to the whole document, the current selection or the
     * active artboard.
     */
    fun query(
        query: LayerQuery,
        nodes: List<SceneNode>,
        scope: LayerQueryScope,
        selectedIds: List<String>,
        activeArtboardId: String
    ): List<SceneNode> {
        val scoped = when (scope) {
            LayerQueryScope.DOCUMENT -> nodes
            LayerQueryScope.SELECTION -> nodes.filter { it.id in selectedIds }
            LayerQueryScope.ARTBOARD -> nodes.filter {
                it.artboardId == activeArtboardId || it.artboardId.isBlank()
            }
        }
        val regex = query.nameRegex?.takeIf { it.isNotBlank() }?.let {
            runCatching { Regex(it, RegexOption.IGNORE_CASE) }.getOrNull()
        }
        if (query.nameRegex?.isNotBlank() == true && regex == null) return emptyList()
        return scoped.filter { n ->
            val nameOk = query.nameContains.isNullOrBlank() ||
                n.name.contains(query.nameContains!!, ignoreCase = true)
            val regexOk = regex == null || regex.containsMatchIn(n.name)
            val typeOk = query.types.isEmpty() || n.type in query.types
            val lockOk = query.locked == null || n.locked == query.locked
            val tagOk = query.tagColor.isNullOrBlank() || n.colorTag.equals(query.tagColor, ignoreCase = true)
            nameOk && regexOk && typeOk && lockOk && tagOk
        }
    }
}
