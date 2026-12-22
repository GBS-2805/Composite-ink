package com.example.inkstudio.engine

import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import kotlin.math.roundToInt

/** Compact phone-first sub-tabs for the Inspector sheet. */
enum class InspectorSubTab(val label: String) {
    LAYOUT("Layout"),
    STYLE("Style"),
    FLOW("Flow"),
    MOTION("Motion")
}

/** One-tap pre-styled starter items that inherit active board DesignTokens. */
enum class QuickItemKind(val label: String) {
    CARD("Card"),
    BUTTON("Button"),
    PILL("Pill"),
    HEADING("Heading"),
    BADGE("Badge"),
    DIVIDER("Divider")
}

/**
 * Pure-JVM helpers for phone-first fast item creation and multi-select batch editing.
 */
object QuickFlowMath {

    fun createQuickItem(
        kind: QuickItemKind,
        artboard: Artboard,
        tokens: DesignTokens,
        offsetIndex: Int = 0,
        idFactory: (String) -> String = { VectorMath.uid(it) }
    ): SceneNode {
        val stagger = ((offsetIndex % 5) * 14f)
        val cx = artboard.x + artboard.width / 2f
        val cy = artboard.y + artboard.height / 2f + stagger
        val radius = tokens.radius.coerceIn(0f, 32f)

        return when (kind) {
            QuickItemKind.CARD -> {
                val w = (artboard.width - 48f).coerceIn(180f, 340f)
                val h = 152f
                SceneNode(
                    id = idFactory("qcard"),
                    name = "Quick Card",
                    type = NodeType.CARD,
                    kitId = "kit-card",
                    tokenBound = true,
                    artboardId = artboard.id,
                    x = (cx - w / 2f).roundToInt().toFloat(),
                    y = (cy - h / 2f).roundToInt().toFloat(),
                    width = w,
                    height = h,
                    fill = FillValue(tokens.surfaceHex),
                    strokeHex = tokens.mutedHex,
                    strokeWidth = 1f,
                    cornerRadius = radius,
                    cardTitle = "Card Title",
                    cardSubtitle = "Tap to edit text or link to another board.",
                    cardAction = "Open →"
                )
            }
            QuickItemKind.BUTTON -> {
                val w = 180f
                val h = 48f
                SceneNode(
                    id = idFactory("qbtn"),
                    name = "Primary Button",
                    type = NodeType.RECT,
                    kitId = "kit-button",
                    tokenBound = true,
                    artboardId = artboard.id,
                    x = (cx - w / 2f).roundToInt().toFloat(),
                    y = (cy - h / 2f).roundToInt().toFloat(),
                    width = w,
                    height = h,
                    fill = FillValue(tokens.primaryHex),
                    cornerRadius = radius.coerceAtLeast(10f)
                )
            }
            QuickItemKind.PILL -> {
                val w = 128f
                val h = 40f
                SceneNode(
                    id = idFactory("qpill"),
                    name = "Ghost Pill",
                    type = NodeType.RECT,
                    kitId = "ind-cta-ghost",
                    tokenBound = true,
                    artboardId = artboard.id,
                    x = (cx - w / 2f).roundToInt().toFloat(),
                    y = (cy - h / 2f).roundToInt().toFloat(),
                    width = w,
                    height = h,
                    fill = FillValue(tokens.surfaceHex),
                    strokeHex = tokens.mutedHex,
                    strokeWidth = 1.25f,
                    cornerRadius = 999f
                )
            }
            QuickItemKind.HEADING -> {
                val w = (artboard.width - 64f).coerceIn(180f, 320f)
                val h = 48f
                SceneNode(
                    id = idFactory("qhead"),
                    name = "Heading",
                    type = NodeType.TEXT,
                    artboardId = artboard.id,
                    x = (cx - w / 2f).roundToInt().toFloat(),
                    y = (cy - h / 2f).roundToInt().toFloat(),
                    width = w,
                    height = h,
                    fill = FillValue(tokens.inkHex),
                    textColorHex = tokens.inkHex,
                    text = "New Heading",
                    fontSize = 30f,
                    fontWeight = 700,
                    fontFamily = "Sans"
                )
            }
            QuickItemKind.BADGE -> {
                val w = 96f
                val h = 28f
                SceneNode(
                    id = idFactory("qbadge"),
                    name = "Badge",
                    type = NodeType.RECT,
                    kitId = "ind-cta-primary",
                    tokenBound = true,
                    artboardId = artboard.id,
                    x = (cx - w / 2f).roundToInt().toFloat(),
                    y = (cy - h / 2f).roundToInt().toFloat(),
                    width = w,
                    height = h,
                    fill = FillValue(tokens.accentHex),
                    cornerRadius = 999f
                )
            }
            QuickItemKind.DIVIDER -> {
                val w = (artboard.width - 48f).coerceIn(120f, 360f)
                val h = 2f
                SceneNode(
                    id = idFactory("qdiv"),
                    name = "Divider",
                    type = NodeType.RECT,
                    artboardId = artboard.id,
                    x = (cx - w / 2f).roundToInt().toFloat(),
                    y = (cy - h / 2f).roundToInt().toFloat(),
                    width = w,
                    height = h,
                    fill = FillValue(tokens.mutedHex),
                    opacity = 0.45f,
                    cornerRadius = 999f
                )
            }
        }
    }

    fun applyBatchFill(nodes: List<SceneNode>, selectedIds: Set<String>, hex: String): List<SceneNode> =
        nodes.map { n ->
            if (n.id !in selectedIds) n
            else if (n.type == NodeType.TEXT) n.copy(textColorHex = hex, fill = n.fill.copy(solidHex = hex))
            else n.copy(fill = n.fill.copy(solidHex = hex))
        }

    fun applyBatchOpacity(nodes: List<SceneNode>, selectedIds: Set<String>, opacity: Float): List<SceneNode> {
        val clamped = opacity.coerceIn(0f, 1f)
        return nodes.map { n -> if (n.id in selectedIds) n.copy(opacity = clamped) else n }
    }

    fun applyBatchRadius(nodes: List<SceneNode>, selectedIds: Set<String>, radius: Float): List<SceneNode> {
        val clamped = radius.coerceIn(0f, 999f)
        return nodes.map { n -> if (n.id in selectedIds) n.copy(cornerRadius = clamped) else n }
    }

    fun applyBatchStroke(
        nodes: List<SceneNode>,
        selectedIds: Set<String>,
        strokeWidth: Float? = null,
        strokeHex: String? = null
    ): List<SceneNode> = nodes.map { n ->
        if (n.id !in selectedIds) n
        else n.copy(
            strokeWidth = (strokeWidth ?: n.strokeWidth).coerceAtLeast(0f),
            strokeHex = strokeHex ?: n.strokeHex
        )
    }

    /**
     * Packs selected nodes in visual order with exact [gap] px between consecutive edges.
     * Anchors the first node at its current position.
     */
    fun applyBatchSpacing(
        nodes: List<SceneNode>,
        selectedIds: Set<String>,
        gap: Float,
        horizontal: Boolean
    ): List<SceneNode> {
        val targets = nodes.filter { it.id in selectedIds }
        if (targets.size < 2) return nodes
        val safeGap = gap.coerceIn(-40f, 200f)
        val sorted = if (horizontal) targets.sortedBy { it.x } else targets.sortedBy { it.y }
        val positions = HashMap<String, Float>(sorted.size)
        var cursor = if (horizontal) sorted.first().x else sorted.first().y
        for (item in sorted) {
            positions[item.id] = cursor
            cursor += (if (horizontal) item.width else item.height) + safeGap
        }
        return nodes.map { n ->
            val next = positions[n.id] ?: return@map n
            if (horizontal) n.copy(x = next) else n.copy(y = next)
        }
    }
}
