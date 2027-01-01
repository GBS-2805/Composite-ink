package com.example.inkstudio.engine

import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import kotlin.math.sqrt

/*
 * Adapted from Graphite, rendering/src/renderer.rs (RenderMetadata,
 * apply_transform, merge and Background; lines 3769-3850),
 * nodes/gstd/src/render_node.rs (layer node data) and
 * node_graph_executor/runtime.rs (run_viewport and RenderedLayers; lines
 * 431-460): every drawn layer reports its local transform, world footprint,
 * click target, outline, group membership, text frame, clip target, vector
 * source, appearance, effects reach and frame while the render runs, and the
 * result is returned together with the picture so hit testing and the visible
 * pixels agree.
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this file,
 * You can obtain one at https://mozilla.org/MPL/2.0/.
 */

/** Point in scene (world) space. */
data class MetaPoint(val x: Float, val y: Float)

/** Axis-aligned rectangle in scene (world) space unless named otherwise. */
data class MetaRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    fun contains(x: Float, y: Float): Boolean = x >= left && x <= right && y >= top && y <= bottom
    fun intersects(other: MetaRect): Boolean =
        left <= other.right && other.left <= right && top <= other.bottom && other.top <= bottom
    fun expanded(by: Float): MetaRect = MetaRect(left - by, top - by, right + by, bottom + by)
    fun union(other: MetaRect): MetaRect = MetaRect(
        minOf(left, other.left), minOf(top, other.top),
        maxOf(right, other.right), maxOf(bottom, other.bottom)
    )
    val width: Float get() = right - left
    val height: Float get() = bottom - top

    /** Axis-aligned bounds of this rectangle after [transform]. */
    fun map(transform: Affine2D): MetaRect {
        val xs = floatArrayOf(
            transform.mapX(left, top), transform.mapX(right, top),
            transform.mapX(right, bottom), transform.mapX(left, bottom)
        )
        val ys = floatArrayOf(
            transform.mapY(left, top), transform.mapY(right, top),
            transform.mapY(right, bottom), transform.mapY(left, bottom)
        )
        return MetaRect(xs.min(), ys.min(), xs.max(), ys.max())
    }

    companion object {
        fun of(x: Float, y: Float, width: Float, height: Float): MetaRect =
            MetaRect(x, y, x + width, y + height)

        fun ofPoints(points: List<MetaPoint>): MetaRect {
            if (points.isEmpty()) return MetaRect(0f, 0f, 0f, 0f)
            var minX = Float.POSITIVE_INFINITY
            var minY = Float.POSITIVE_INFINITY
            var maxX = Float.NEGATIVE_INFINITY
            var maxY = Float.NEGATIVE_INFINITY
            for (p in points) {
                if (p.x < minX) minX = p.x
                if (p.x > maxX) maxX = p.x
                if (p.y < minY) minY = p.y
                if (p.y > maxY) maxY = p.y
            }
            return MetaRect(minX, minY, maxX, maxY)
        }
    }
}

/** Appearance values of a drawn layer, as used for drawing and hit decisions. */
data class LayerAppearance(
    val opacity: Float,
    val fillHex: String?,
    val isGradient: Boolean,
    val strokeHex: String?,
    val strokeWidth: Float,
    val blendMode: String
)

/** How far the layer effects reach past the layer footprint, in world units. */
data class EffectsReach(
    val blur: Float = 0f,
    val grain: Float = 0f,
    val shadow: Float = 0f
) {
    val max: Float get() = maxOf(blur, grain, shadow)
}

/** Identity of the vector source data a layer was drawn from. */
data class VectorSourceInfo(
    val kind: String,
    val anchorCount: Int,
    val extraContourCount: Int,
    val hasClip: Boolean,
    val hasHtmlBlock: Boolean
)

/** What the render reports for one drawn layer. */
data class LayerRenderMetadata(
    /** Layer (node) id. */
    val id: String,
    /** Page the layer was drawn on. */
    val boardId: String,
    /** Stacking index in the draw order; higher draws on top. */
    val drawIndex: Int,
    /** Node world transform without the camera. */
    val localTransform: Affine2D,
    /** World bounds of the transformed layer rectangle. */
    val footprint: MetaRect,
    /** World outline polygon of the layer rectangle (4 corners). */
    val outline: List<MetaPoint>,
    /** World rectangle that responds to a click. */
    val clickTarget: MetaRect,
    /** Bounds on screen after the camera, including the effects reach. */
    val screenBounds: MetaRect,
    val groupId: String?,
    val textFrame: MetaRect?,
    val clipTarget: MetaRect?,
    val vectorSource: VectorSourceInfo?,
    val appearance: LayerAppearance,
    val effectsReach: EffectsReach,
    val frameTimeMs: Long
)

/**
 * Per-frame layer metadata returned with the rendered frame. Layers are in
 * draw order (last = topmost); world coordinates are independent of the
 * camera, [screenBounds] is derived with the camera.
 */
class RenderMetadata(
    val boardId: String,
    val camera: Affine2D,
    val frameTimeMs: Long,
    val layers: List<LayerRenderMetadata>
) {
    private val byId: Map<String, LayerRenderMetadata> = layers.associateBy { it.id }

    fun layerFor(id: String): LayerRenderMetadata? = byId[id] ?: layers.lastOrNull { it.id == id }

    /** True when this metadata was collected for [id] on the page that is on screen. */
    fun matches(id: String, boardId: String): Boolean = this.boardId == boardId && byId.containsKey(id)

    /** Topmost layer whose click target holds the world point, or null. */
    fun hitTestWorld(x: Float, y: Float): String? = layers.lastOrNull { it.clickTarget.contains(x, y) }?.id

    /**
     * Merges [next] into this metadata the way the compositor merges layer
     * outputs: layers with the same id are replaced, new layers are added on
     * top, and draw indices are renumbered in the merged draw order.
     */
    fun merge(next: RenderMetadata): RenderMetadata {
        val nextIds = next.layers.mapTo(HashSet()) { it.id }
        val out = ArrayList<LayerRenderMetadata>(layers.size + next.layers.size)
        layers.filterTo(out) { it.id !in nextIds }
        next.layers.mapTo(out) { layerWith(it, camera) }
        return RenderMetadata(
            boardId = next.boardId.ifEmpty { boardId },
            camera = camera,
            frameTimeMs = next.frameTimeMs,
            layers = out.mapIndexed { index, layer -> layer.copy(drawIndex = index) }
        )
    }

    /** Maps every layer by [by] (for example a page placement offset) and re-derives screen bounds. */
    fun transformed(by: Affine2D): RenderMetadata = RenderMetadata(
        boardId = boardId,
        camera = camera,
        frameTimeMs = frameTimeMs,
        layers = layers.map { transformedLayer(it, by, camera) }
    )

    companion object {
        fun empty(boardId: String, camera: Affine2D = Affine2D.IDENTITY, frameTimeMs: Long = 0L): RenderMetadata =
            RenderMetadata(boardId, camera, frameTimeMs, emptyList())

        /** Same layer re-projected with [camera]; the draw index is kept unless given. */
        fun layerWith(layer: LayerRenderMetadata, camera: Affine2D, drawIndex: Int = layer.drawIndex): LayerRenderMetadata =
            layer.copy(drawIndex = drawIndex, screenBounds = screenBoundsOf(layer.footprint, layer.effectsReach, camera))
    }
}

/** Screen bounds of a world footprint seen through [camera], including effects reach. */
fun screenBoundsOf(footprint: MetaRect, reach: EffectsReach, camera: Affine2D): MetaRect =
    footprint.map(camera).expanded(reach.max * camera.scaleFactor())

/** Maps one layer by [by] and re-derives its screen bounds with [camera]. */
fun transformedLayer(layer: LayerRenderMetadata, by: Affine2D, camera: Affine2D = Affine2D.IDENTITY): LayerRenderMetadata {
    val footprint = layer.footprint.map(by)
    return layer.copy(
        localTransform = by.concat(layer.localTransform),
        footprint = footprint,
        outline = layer.outline.map { MetaPoint(by.mapX(it.x, it.y), by.mapY(it.x, it.y)) },
        clickTarget = footprint,
        textFrame = layer.textFrame?.map(by),
        clipTarget = layer.clipTarget?.map(by),
        screenBounds = screenBoundsOf(footprint, layer.effectsReach, camera)
    )
}

/**
 * Job 5: shared keys, cache tokens and local matrices for the page -> node
 * placement tree, so the drawn transform and the render metadata use the same
 * cache entries.
 */
object NodePlacement {
    fun pageKey(boardId: String, offsetX: Float, offsetY: Float): String =
        "page:$boardId:$offsetX:$offsetY"

    fun nodeKey(nodeId: String): String = "node:$nodeId"

    fun pageToken(offsetX: Float, offsetY: Float): Any = offsetX to offsetY

    fun nodeToken(eval: MotionEngine.EvaluatedTransform, w: Float, h: Float): Any =
        listOf(eval.x, eval.y, eval.rotation, eval.scaleX, eval.scaleY, w, h, eval.anchors)

    fun pageLocal(offsetX: Float, offsetY: Float): Affine2D = Affine2D.translate(offsetX, offsetY)

    fun local(eval: MotionEngine.EvaluatedTransform, w: Float, h: Float): Affine2D =
        Affine2D.translate(eval.x, eval.y)
            .concat(Affine2D.rotate(eval.rotation, w / 2f, h / 2f))
            .concat(Affine2D.scaleAround(eval.scaleX, eval.scaleY, w / 2f, h / 2f))

    /** Places the page and then the node; returns the node's absolute placement. */
    fun placeNode(
        cache: PlacementCache<String>,
        nodeId: String,
        boardId: String,
        offsetX: Float,
        offsetY: Float,
        frame: Long,
        eval: MotionEngine.EvaluatedTransform,
        w: Float,
        h: Float
    ): Affine2D {
        val pageKey = pageKey(boardId, offsetX, offsetY)
        cache.placement(pageKey, null, frame, pageToken(offsetX, offsetY)) {
            pageLocal(offsetX, offsetY)
        }
        return cache.placement(nodeKey(nodeId), pageKey, frame, nodeToken(eval, w, h)) {
            local(eval, w, h)
        }
    }
}

/**
 * Builds the metadata of one layer from the node and the transform it was
 * drawn with, so the reported bounds are the ones that were painted.
 */
object RenderMetadataCollector {
    private val VECTOR_TYPES = setOf(
        NodeType.RECT, NodeType.ELLIPSE, NodeType.LINE, NodeType.POLYGON,
        NodeType.STAR, NodeType.PATH, NodeType.BLOB, NodeType.CARD
    )

    fun layerForNode(
        node: SceneNode,
        eval: MotionEngine.EvaluatedTransform,
        boardId: String,
        drawIndex: Int,
        offsetX: Float,
        offsetY: Float,
        camera: Affine2D,
        frameTimeMs: Long,
        /** Job 5: optional cache of parent placement times local placement, per frame. */
        placementCache: PlacementCache<String>? = null
    ): LayerRenderMetadata {
        val w = maxOf(2f, node.width)
        val h = maxOf(2f, node.height)
        val local = if (placementCache != null) {
            // The page (or master placement) is the parent; the node transform is local.
            NodePlacement.placeNode(
                placementCache, node.id, boardId, offsetX, offsetY,
                frameTimeMs, eval, w, h
            )
        } else {
            Affine2D.translate(offsetX, offsetY).concat(NodePlacement.local(eval, w, h))
        }
        val outline = listOf(
            MetaPoint(local.mapX(0f, 0f), local.mapY(0f, 0f)),
            MetaPoint(local.mapX(w, 0f), local.mapY(w, 0f)),
            MetaPoint(local.mapX(w, h), local.mapY(w, h)),
            MetaPoint(local.mapX(0f, h), local.mapY(0f, h))
        )
        val footprint = MetaRect.ofPoints(outline)
        val fx = node.fx
        val reach = EffectsReach(
            blur = (fx?.blur ?: 0f).coerceIn(0f, 40f),
            grain = if ((fx?.grain ?: 0f) > 0f || (fx?.texture != null && (fx.textureAmount) > 0f)) 1f else 0f,
            shadow = node.shadowBlur.coerceIn(0f, 64f)
        )
        val vectorSource = if (node.type in VECTOR_TYPES) VectorSourceInfo(
            kind = node.type.name,
            anchorCount = node.anchors?.size ?: 0,
            extraContourCount = node.extraContours?.size ?: 0,
            hasClip = node.clip != null,
            hasHtmlBlock = node.htmlBlockId != null
        ) else null
        return LayerRenderMetadata(
            id = node.id,
            boardId = boardId,
            drawIndex = drawIndex,
            localTransform = local,
            footprint = footprint,
            outline = outline,
            clickTarget = footprint,
            screenBounds = screenBoundsOf(footprint, reach, camera),
            groupId = node.groupId,
            textFrame = if (node.type == NodeType.TEXT) footprint else null,
            clipTarget = if (node.clip != null) footprint else null,
            vectorSource = vectorSource,
            appearance = LayerAppearance(
                opacity = eval.opacity.coerceIn(0f, 1f),
                fillHex = node.fill.solidHex,
                isGradient = node.fill.isGradient,
                strokeHex = node.strokeHex,
                strokeWidth = node.strokeWidth,
                blendMode = node.blendMode.name
            ),
            effectsReach = reach,
            frameTimeMs = frameTimeMs
        )
    }
}

/** Scale of a camera transform (square root of the absolute determinant). */
fun Affine2D.scaleFactor(): Float = sqrt(kotlin.math.abs(a * d - b * c))
