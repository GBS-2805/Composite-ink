package com.example.inkstudio.engine

import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.PrototypeTransition
import com.example.inkstudio.model.PrototypeTrigger
import com.example.inkstudio.model.SceneNode
import kotlin.math.roundToLong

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

    /* ---------------- Player clock and progress (Stage 5) ---------------- */

    enum class PlayerSegmentState { DONE, ACTIVE, UPCOMING }

    /** One segment per board: boards before the current one are done, the current is active, the rest are upcoming. */
    fun playerSegmentStates(artboards: List<Artboard>, currentBoardId: String): List<PlayerSegmentState> {
        val currentIndex = artboards.indexOfFirst { it.id == currentBoardId }
        return artboards.mapIndexed { index, _ ->
            when {
                currentIndex < 0 -> PlayerSegmentState.UPCOMING
                index < currentIndex -> PlayerSegmentState.DONE
                index == currentIndex -> PlayerSegmentState.ACTIVE
                else -> PlayerSegmentState.UPCOMING
            }
        }
    }

    /** Player duration: the board's motion duration, never shorter than 400 ms. */
    fun playerDurationMs(rawDurationMs: Long): Long = rawDurationMs.coerceAtLeast(400L)

    /** Elapsed player time as m:ss.t, e.g. 600 ms -> "0:00.6". */
    fun formatPlayerTime(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val minutes = clamped / 60_000L
        val seconds = (clamped % 60_000L) / 1000L
        val tenths = (clamped % 1000L) / 100L
        return String.format(java.util.Locale.US, "%d:%02d.%d", minutes, seconds, tenths)
    }

    /** Seek time for a scrub tap or drag at [x] inside a track of [width] px. Clamped to 0..durationMs. */
    fun scrubTime(x: Float, width: Float, durationMs: Long): Long {
        val duration = durationMs.coerceAtLeast(0L)
        if (width <= 0f || duration == 0L) return 0L
        val fraction = (x / width).coerceIn(0f, 1f)
        return (fraction * duration.toDouble()).roundToLong().coerceIn(0L, duration)
    }

    /* ---------------- Flow map links (Stage 6) ---------------- */

    data class FlowLink(
        val boardId: String,
        val layerId: String,
        val layerName: String,
        val trigger: PrototypeTrigger,
        val transition: PrototypeTransition,
        val targetBoardId: String,
        val delayMs: Long
    )

    /**
     * Every prototype link in board order (artboard order, then node order inside the board).
     * Uses the same visibility rule as [visibleBoardNodes]. A blank target or a target that is
     * neither [BACK_TARGET] nor a real artboard id is not a link.
     */
    fun flowLinks(artboards: List<Artboard>, nodes: List<SceneNode>): List<FlowLink> {
        if (artboards.isEmpty()) return emptyList()
        val firstId = artboards.first().id
        val boardIds = artboards.map { it.id }.toSet()
        val result = ArrayList<FlowLink>()
        for (board in artboards) {
            val boardNodes = visibleBoardNodes(nodes, board.id, firstId)
            for (node in linkedNodesOnBoard(boardNodes)) {
                val target = node.linkTargetArtboardId?.takeIf { it.isNotBlank() } ?: continue
                if (!isBackTarget(target) && target !in boardIds) continue
                result += FlowLink(
                    boardId = board.id,
                    layerId = node.id,
                    layerName = node.name.ifBlank { "Layer" },
                    trigger = node.linkTrigger,
                    transition = node.linkTransition,
                    targetBoardId = target,
                    delayMs = clampedDelayMs(node.linkDelayMs)
                )
            }
        }
        return result
    }

    /** Link lists keyed by board id, in artboard order; boards without links keep an empty list. */
    fun flowLinksByBoard(artboards: List<Artboard>, nodes: List<SceneNode>): Map<String, List<FlowLink>> {
        val all = flowLinks(artboards, nodes)
        val grouped = LinkedHashMap<String, List<FlowLink>>(artboards.size)
        for (board in artboards) grouped[board.id] = all.filter { it.boardId == board.id }
        return grouped
    }

    /** First chip of a link row: "Tap on Card", "Swipe L on Hero", or "Auto 1.2s". */
    fun flowLinkTriggerLabel(link: FlowLink): String = when (link.trigger) {
        PrototypeTrigger.AUTO_DELAY -> "Auto ${formatDelayLabel(link.delayMs)}"
        else -> "${link.trigger.label} on ${link.layerName}"
    }

    /** Second chip of a link row: "Slide →", "Fade →" or "Back". */
    fun flowLinkTargetLabel(link: FlowLink): String =
        if (isBackTarget(link.targetBoardId)) "Back" else "${link.transition.label} →"
}
