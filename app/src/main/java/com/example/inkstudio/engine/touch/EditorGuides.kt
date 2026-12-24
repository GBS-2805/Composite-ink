package com.example.inkstudio.engine.touch

import kotlinx.serialization.Serializable
import kotlin.math.atan2
import kotlin.math.hypot

@Serializable
enum class GuideKind { LINE, ARC, POINT }

/** Colour role of a guide so the renderer can pick a theme colour without storing one. */
@Serializable
enum class GuideColorRole { PRIMARY, SECONDARY, CONSTRUCTION, GRID }

/**
 * A guide in the document model: a line, an arc or a point.
 *
 * Guides live on their own layer. They are never drawn in exports, are never
 * picked as shapes, and are never counted as objects by spacing or step-and-repeat.
 * Locked guides cannot be picked for editing.
 */
@Serializable
data class EditorGuide(
    val id: String,
    val kind: GuideKind,
    val x: Float,
    val y: Float,
    val x2: Float = x,
    val y2: Float = y,
    val radius: Float = 0f,
    val startAngle: Float = 0f,
    val sweepAngle: Float = 0f,
    /** Line direction in degrees, normalised to [0, 180). */
    val angle: Float = 0f,
    val colorRole: GuideColorRole = GuideColorRole.PRIMARY,
    val locked: Boolean = false
)

object GuideRules {
    /** Document version that first carries the guides layer. Older files open with defaults. */
    const val DOCUMENT_VERSION = 2

    /** Guides are never part of any export. */
    const val GUIDES_IN_EXPORT = false

    /** Spacing never counts guides as objects. */
    const val GUIDES_COUNTED_BY_SPACING = false

    fun normaliseAngle(deg: Float): Float {
        var a = deg % 180f
        if (a < 0f) a += 180f
        if (a >= 180f) a -= 180f
        return if (a == -0f) 0f else a
    }

    fun lineAngle(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        if (hypot(dx, dy) <= 1e-6f) return 0f
        return normaliseAngle(Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat())
    }

    fun line(
        id: String,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        colorRole: GuideColorRole = GuideColorRole.PRIMARY,
        locked: Boolean = false
    ): EditorGuide = EditorGuide(
        id = id,
        kind = GuideKind.LINE,
        x = x1,
        y = y1,
        x2 = x2,
        y2 = y2,
        angle = lineAngle(x1, y1, x2, y2),
        colorRole = colorRole,
        locked = locked
    )

    fun arc(
        id: String,
        cx: Float,
        cy: Float,
        radius: Float,
        startAngle: Float,
        sweepAngle: Float,
        colorRole: GuideColorRole = GuideColorRole.PRIMARY,
        locked: Boolean = false
    ): EditorGuide = EditorGuide(
        id = id,
        kind = GuideKind.ARC,
        x = cx,
        y = cy,
        x2 = cx + radius,
        y2 = cy,
        radius = radius,
        startAngle = startAngle,
        sweepAngle = sweepAngle,
        angle = normaliseAngle(startAngle),
        colorRole = colorRole,
        locked = locked
    )

    fun point(
        id: String,
        x: Float,
        y: Float,
        colorRole: GuideColorRole = GuideColorRole.PRIMARY,
        locked: Boolean = false
    ): EditorGuide = EditorGuide(
        id = id,
        kind = GuideKind.POINT,
        x = x,
        y = y,
        x2 = x,
        y2 = y,
        angle = 0f,
        colorRole = colorRole,
        locked = locked
    )

    /** Guides returned to exporters: always empty. */
    fun guidesInExport(): List<EditorGuide> = emptyList()

    /** Guides a finger can pick for editing: unlocked guides only. */
    fun pickableGuides(guides: List<EditorGuide>): List<EditorGuide> = guides.filter { !it.locked }

    /** Brings guides from an older document version up to date. */
    fun migrates(fromVersion: Int, guides: List<EditorGuide>): List<EditorGuide> {
        if (fromVersion >= DOCUMENT_VERSION) return guides
        return guides.map { it.copy(angle = normaliseAngle(it.angle)) }
    }
}
