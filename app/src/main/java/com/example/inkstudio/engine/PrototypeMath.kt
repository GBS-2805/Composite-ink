package com.example.inkstudio.engine

import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.PrototypeTrigger
import com.example.inkstudio.model.SceneNode

/**
 * Pure-JVM helpers for multi-screen interactive prototype navigation:
 * start-board resolution, back links, swipe/auto-delay trigger matching,
 * and flow graph statistics.
 */
object PrototypeMath {

    /** Special link target representing popping the preview back stack. */
    const val BACK_TARGET = "__back__"

    /** Common auto-delay presets (ms) for splash / timed transitions. */
    val AUTO_DELAY_PRESETS_MS: List<Long> = listOf(600L, 1200L, 2000L, 3000L)

    data class FlowSummary(
        val startBoardId: String,
        val totalLinks: Int,
        val linksPerBoard: Map<String, Int>,
        val backLinkCount: Int,
        val autoLinkCount: Int
    )

    fun isBackTarget(targetId: String?): Boolean = targetId == BACK_TARGET

    fun resolveStartBoardId(artboards: List<Artboard>, activeArtboardId: String): String {
        if (artboards.isEmpty()) return activeArtboardId
        val explicit = artboards.firstOrNull { it.isPrototypeStart }?.id
        if (explicit != null) return explicit
        if (artboards.any { it.id == activeArtboardId }) return activeArtboardId
        return artboards.first().id
    }

    fun visibleBoardNodes(
        nodes: List<SceneNode>,
        boardId: String,
        firstBoardId: String?
    ): List<SceneNode> = nodes.filter { node ->
        node.visible && (
            node.artboardId == boardId ||
                (node.artboardId.isBlank() && boardId == firstBoardId)
            )
    }

    fun linkedNodesOnBoard(boardNodes: List<SceneNode>): List<SceneNode> =
        boardNodes.filter { !it.linkTargetArtboardId.isNullOrBlank() }

    fun tapHotspots(boardNodes: List<SceneNode>): List<SceneNode> =
        linkedNodesOnBoard(boardNodes).filter { it.linkTrigger == PrototypeTrigger.TAP }

    fun matchSwipeLink(boardNodes: List<SceneNode>, swipeRight: Boolean): SceneNode? {
        val wanted = if (swipeRight) PrototypeTrigger.SWIPE_RIGHT else PrototypeTrigger.SWIPE_LEFT
        return linkedNodesOnBoard(boardNodes).firstOrNull { it.linkTrigger == wanted }
    }

    fun firstAutoDelayLink(boardNodes: List<SceneNode>): SceneNode? =
        linkedNodesOnBoard(boardNodes).firstOrNull { it.linkTrigger == PrototypeTrigger.AUTO_DELAY }

    fun clampedDelayMs(rawDelayMs: Long): Long = rawDelayMs.coerceIn(300L, 10_000L)

    fun computeFlowSummary(artboards: List<Artboard>, nodes: List<SceneNode>): FlowSummary {
        val firstId = artboards.firstOrNull()?.id
        val linksPerBoard = LinkedHashMap<String, Int>(artboards.size)
        var total = 0
        var backCount = 0
        var autoCount = 0
        for (board in artboards) {
            val boardNodes = visibleBoardNodes(nodes, board.id, firstId)
            val links = linkedNodesOnBoard(boardNodes)
            linksPerBoard[board.id] = links.size
            total += links.size
            backCount += links.count { isBackTarget(it.linkTargetArtboardId) }
            autoCount += links.count { it.linkTrigger == PrototypeTrigger.AUTO_DELAY }
        }
        return FlowSummary(
            startBoardId = resolveStartBoardId(artboards, firstId ?: ""),
            totalLinks = total,
            linksPerBoard = linksPerBoard,
            backLinkCount = backCount,
            autoLinkCount = autoCount
        )
    }

    fun formatDelayLabel(delayMs: Long): String {
        val clamped = clampedDelayMs(delayMs)
        return if (clamped % 1000L == 0L) "${clamped / 1000L}s"
        else String.format(java.util.Locale.US, "%.1fs", clamped / 1000f)
    }
}
