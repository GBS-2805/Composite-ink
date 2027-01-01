package com.example.inkstudio.engine

import com.example.inkstudio.model.SceneNode

/*
 * Adapted from ThorVG, src/renderer/tvgRender.h (RenderUpdateFlag),
 * src/renderer/tvgPaint.cpp (Paint::Impl::update) and src/renderer/tvgPaint.h (mark).
 *
 * Copyright (c) 2020 - 2024 the ThorVG project. All rights reserved.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING
 * FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS
 * IN THE SOFTWARE.
 */

/**
 * Update flags for a paint, in the same order and bit layout as ThorVG's
 * `RenderUpdateFlag` (src/renderer/tvgRender.h): path, color, gradient, stroke,
 * transform, image, gradient stroke, blend, clip and children.
 */
object PaintUpdateFlag {
    const val NONE = 0
    const val PATH = 1 shl 0
    const val COLOR = 1 shl 1
    const val GRADIENT = 1 shl 2
    const val STROKE = 1 shl 3
    const val TRANSFORM = 1 shl 4
    const val IMAGE = 1 shl 5
    const val GRADIENT_STROKE = 1 shl 6
    const val BLEND = 1 shl 7
    const val CLIP = 1 shl 8
    const val CHILDREN = 1 shl 9

    /** Alias kept for callers that used the shorter name. */
    const val CHILD = CHILDREN
    const val ALL = 0xffff
}

/**
 * A paint with cached render data and its own dirty flag set.
 *
 * [update] runs [build] only when the incoming flag set overlaps the paint's own
 * [renderFlag] (or when there is no cache yet). After a rebuild the own flag is
 * cleared, so a paint whose own parts did not change skips its update work.
 */
class CachedPaint<T>(dirtyFlags: Int = PaintUpdateFlag.ALL) {
    var renderFlag: Int = dirtyFlags
        private set

    var data: T? = null
        private set

    var updateCount: Int = 0
        private set

    /** Marks the given parts as changed so the next matching [update] rebuilds. */
    fun mark(flags: Int) {
        renderFlag = renderFlag or flags
    }

    /** Marks every part as changed. */
    fun invalidate() {
        renderFlag = PaintUpdateFlag.ALL
    }

    /**
     * Returns cached render data when [incoming] does not touch [renderFlag].
     * Otherwise runs [build], stores the result and clears [renderFlag].
     */
    fun update(incoming: Int, build: () -> T): T {
        val cached = data
        if (cached != null && (renderFlag and incoming) == 0) return cached
        renderFlag = PaintUpdateFlag.NONE
        val built = build()
        data = built
        updateCount++
        return built
    }
}

/** Everything that can change how one node is painted in a frame. */
data class NodePaintInput(
    val node: SceneNode,
    val eval: MotionEngine.EvaluatedTransform,
    val imageKey: Any? = null,
    val clipKey: Any? = null,
    val childKey: Any? = null,
    val cameraEpoch: Int = 0,
    /** Frame-guarded property flag: false means the evaluated transform did not move. */
    val evalModified: Boolean = true,
    /** Scene nonce, regenerated on each scene update. */
    val sceneNonce: Int = 0,
    /** Element nonce, folded in for an element changed in place. */
    val elementNonce: Int = 0
)

/** Changed parts of a node between two frames. */
object NodePaintFlags {
    fun diff(prev: NodePaintInput?, cur: NodePaintInput): Int {
        if (prev == null) return PaintUpdateFlag.ALL
        var flags = 0
        if (prev.sceneNonce != cur.sceneNonce || prev.elementNonce != cur.elementNonce) {
            flags = flags or PaintUpdateFlag.ALL
        }
        val a = prev.node
        val b = cur.node
        val ea = prev.eval
        val eb = cur.eval

        if (prev.cameraEpoch != cur.cameraEpoch ||
            (cur.evalModified && (
                ea.x != eb.x || ea.y != eb.y ||
                    ea.rotation != eb.rotation ||
                    ea.scaleX != eb.scaleX || ea.scaleY != eb.scaleY
                ))
        ) flags = flags or PaintUpdateFlag.TRANSFORM
        if (cur.evalModified && ea.opacity != eb.opacity) flags = flags or PaintUpdateFlag.COLOR
        if (cur.evalModified && ea.anchors != eb.anchors) flags = flags or PaintUpdateFlag.PATH

        val sizeChanged = a.width != b.width || a.height != b.height
        if (sizeChanged) flags = flags or PaintUpdateFlag.PATH or PaintUpdateFlag.COLOR
        if (a.type != b.type ||
            a.cornerRadius != b.cornerRadius || a.cornerRadii != b.cornerRadii ||
            a.cornerMode != b.cornerMode || a.sides != b.sides ||
            a.innerRadius != b.innerRadius || a.pointsCount != b.pointsCount ||
            a.anchors != b.anchors || a.closed != b.closed ||
            a.extraContours != b.extraContours || a.evenOddFill != b.evenOddFill
        ) flags = flags or PaintUpdateFlag.PATH

        if (a.fill.solidHex != b.fill.solidHex || a.strokeHex != b.strokeHex || a.strokeWidth != b.strokeWidth ||
            a.shadowColorHex != b.shadowColorHex || a.shadowBlur != b.shadowBlur ||
            a.textColorHex != b.textColorHex || a.opacity != b.opacity
        ) flags = flags or PaintUpdateFlag.COLOR
        if (a.fill.gradient != b.fill.gradient || a.fill.radial != b.fill.radial) {
            flags = flags or PaintUpdateFlag.GRADIENT
        }
        if (a.blendMode != b.blendMode) flags = flags or PaintUpdateFlag.BLEND
        if (a.strokeCap != b.strokeCap || a.strokeJoin != b.strokeJoin ||
            a.dashOn != b.dashOn || a.dashOff != b.dashOff || a.strokeAlign != b.strokeAlign
        ) flags = flags or PaintUpdateFlag.STROKE or PaintUpdateFlag.COLOR

        if (prev.imageKey != cur.imageKey || a.imageUri != b.imageUri ||
            a.imageFit != b.imageFit || a.crop != b.crop || a.adjust != b.adjust
        ) flags = flags or PaintUpdateFlag.IMAGE

        if (a.clip != b.clip || prev.clipKey != cur.clipKey) flags = flags or PaintUpdateFlag.CLIP

        if (prev.childKey != cur.childKey ||
            a.name != b.name || a.text != b.text || a.fontSize != b.fontSize ||
            a.fontWeight != b.fontWeight || a.fontFamily != b.fontFamily ||
            a.lineHeightMultiplier != b.lineHeightMultiplier || a.letterSpacingEm != b.letterSpacingEm ||
            a.textAlign != b.textAlign || a.textTransform != b.textTransform || a.textItalic != b.textItalic ||
            a.paragraphStyleId != b.paragraphStyleId || a.characterStyleId != b.characterStyleId ||
            a.spaceBefore != b.spaceBefore || a.spaceAfter != b.spaceAfter ||
            a.wrapMode != b.wrapMode || a.wrapOffset != b.wrapOffset ||
            a.cardEyebrow != b.cardEyebrow || a.cardTitle != b.cardTitle ||
            a.cardSubtitle != b.cardSubtitle || a.cardAction != b.cardAction ||
            a.cardMeta != b.cardMeta || a.effects != b.effects || a.fx != b.fx ||
            a.htmlBlockId != b.htmlBlockId || a.pieceClip != b.pieceClip ||
            a.storyId != b.storyId || a.nextFrameId != b.nextFrameId ||
            a.blockItemId != b.blockItemId || a.blockStyle != b.blockStyle ||
            a.groupId != b.groupId || a.variantGroupId != b.variantGroupId
        ) flags = flags or PaintUpdateFlag.CHILD

        return flags
    }
}

/** Result of one node paint cache step. */
data class NodePaintResult<P, B, T, C>(
    val flags: Int,
    val path: P,
    val brush: B,
    val transform: T,
    val clip: C
)

/** Build counters for tests and diagnostics. */
data class NodePaintStats(
    val flags: Int,
    val pathBuilds: Int,
    val brushBuilds: Int,
    val transformBuilds: Int,
    val clipBuilds: Int
)

/**
 * Paint cache for one scene node. Path, brush, transform and clip each keep their
 * own dirty flag set, so a change only rebuilds the pieces whose flags changed.
 */
class NodePaintState<P, B, T, C> {
    private val pathPaint = CachedPaint<P>()
    private val brushPaint = CachedPaint<B>()
    private val transformPaint = CachedPaint<T>()
    private val clipPaint = CachedPaint<C>()
    private var lastInput: NodePaintInput? = null
    var lastFlags: Int = PaintUpdateFlag.ALL
        private set

    fun update(
        input: NodePaintInput,
        buildPath: () -> P,
        buildBrush: () -> B,
        buildTransform: () -> T,
        buildClip: () -> C
    ): NodePaintResult<P, B, T, C> {
        val flags = NodePaintFlags.diff(lastInput, input)
        // ThorVG Children propagates to every child paint of the node.
        val children = flags and PaintUpdateFlag.CHILDREN != 0
        if (children) {
            pathPaint.mark(PaintUpdateFlag.ALL)
            brushPaint.mark(PaintUpdateFlag.ALL)
            transformPaint.mark(PaintUpdateFlag.ALL)
            clipPaint.mark(PaintUpdateFlag.ALL)
        }
        if (flags and PaintUpdateFlag.PATH != 0) pathPaint.mark(PaintUpdateFlag.PATH)
        val brushFlags = PaintUpdateFlag.COLOR or PaintUpdateFlag.GRADIENT or
            PaintUpdateFlag.GRADIENT_STROKE or PaintUpdateFlag.STROKE or PaintUpdateFlag.BLEND
        if (flags and brushFlags != 0) brushPaint.mark(flags and brushFlags)
        if (flags and PaintUpdateFlag.TRANSFORM != 0) transformPaint.mark(PaintUpdateFlag.TRANSFORM)
        if (flags and PaintUpdateFlag.CLIP != 0) clipPaint.mark(PaintUpdateFlag.CLIP)
        lastInput = input
        lastFlags = flags
        val path = pathPaint.update(flags, buildPath)
        val brush = brushPaint.update(flags, buildBrush)
        val transform = transformPaint.update(flags, buildTransform)
        val clip = clipPaint.update(flags, buildClip)
        return NodePaintResult(flags, path, brush, transform, clip)
    }

    fun stats() = NodePaintStats(
        flags = lastFlags,
        pathBuilds = pathPaint.updateCount,
        brushBuilds = brushPaint.updateCount,
        transformBuilds = transformPaint.updateCount,
        clipBuilds = clipPaint.updateCount
    )
}
