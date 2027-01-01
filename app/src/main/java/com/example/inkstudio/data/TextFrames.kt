package com.example.inkstudio.data

import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode

/** The two text object types: artistic text keeps its line box, frame text flows in a story. */
enum class TextObjectKind(val label: String) {
    ARTISTIC("Artistic text"),
    FRAME("Frame text")
}

/**
 * Helpers for the artistic/frame split. A plain TEXT node is artistic text; a
 * TEXT node with a storyId is frame text and takes part in [TextFlow]. Any
 * closed shape or curve can become a frame without losing its geometry.
 */
object TextFrames {
    fun kindOf(node: SceneNode): TextObjectKind? {
        if (node.type != NodeType.TEXT) return null
        return if (node.storyId.isNullOrBlank()) TextObjectKind.ARTISTIC else TextObjectKind.FRAME
    }

    fun isArtisticText(node: SceneNode): Boolean = kindOf(node) == TextObjectKind.ARTISTIC

    fun isFrameText(node: SceneNode): Boolean = kindOf(node) == TextObjectKind.FRAME

    fun canBecomeFrame(node: SceneNode): Boolean {
        if (node.type == NodeType.TEXT || node.type == NodeType.IMAGE || node.type == NodeType.COMPONENT) {
            return false
        }
        if (node.type == NodeType.LINE) return false
        if (node.type == NodeType.PATH || node.type == NodeType.BLOB) return node.closed
        return node.width > 0f && node.height > 0f
    }

    /**
     * Converts a closed shape or curve into a frame TEXT node. Anchors stay on
     * the node so the frame outline is still editable with the node tools.
     */
    fun shapeToFrame(node: SceneNode, storyId: String, fontSize: Float = 20f): SceneNode? {
        if (!canBecomeFrame(node) || storyId.isBlank()) return null
        return node.copy(
            type = NodeType.TEXT,
            name = if (node.name.endsWith("frame", ignoreCase = true)) node.name else "${node.name} frame",
            text = null,
            storyId = storyId,
            nextFrameId = null,
            fontSize = if (node.fontSize > 0f) node.fontSize else fontSize,
            wrapMode = "none",
            wrapOffset = 0f
        )
    }

    /** Changes an artistic text layer into frame text; its text moves into the story. */
    fun artisticToFrame(node: SceneNode, storyId: String): SceneNode? {
        if (!isArtisticText(node) || storyId.isBlank()) return null
        return node.copy(
            name = if (node.name.endsWith("frame", ignoreCase = true)) node.name else "${node.name} frame",
            storyId = storyId,
            nextFrameId = null,
            text = null
        )
    }
}
