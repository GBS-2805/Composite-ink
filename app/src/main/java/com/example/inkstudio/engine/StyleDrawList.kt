package com.example.inkstudio.engine

/*
 * Adapted from lottie-web, player/js/elements/svgElements/SVGShapeElement.js
 * (renderInnerContent, renderShape: reset the styles, then write a style's path
 * only when its flag is set or on the first frame) and
 * player/js/elements/canvasElements/CVShapeElement.js (drawLayer,
 * renderStyledShape, renderFill, renderStroke: each style owns its draw list and
 * a shape's styled path is rebuilt only when the shape or its style transform
 * changes). Style flag bits follow ThorVG's RenderUpdateFlag.
 *
 * Copyright (c) 2020 - 2026 the ThorVG project. All rights reserved.
 * lottie-web is Copyright (c) 2018 the respective contributors, MIT License.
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

enum class StyleKind { FILL, STROKE }

/** Identity of one fill or stroke style. */
data class StyleKey(val kind: StyleKind, val id: String)

/**
 * One shape drawing with [style]. [geometry] identifies the shape path;
 * [transform] identifies the style transform applied to that shape.
 */
data class StyleShapeSpec(
    val id: String,
    val style: StyleKey,
    val geometry: Any? = null,
    val transform: Any? = null
)

/** Build counters for one style draw list. */
data class StyleDrawStats(
    val shapePathBuilds: Int,
    val styleWrites: Int,
    val groups: Int
)

/**
 * Draw lists grouped by fill or stroke style.
 *
 * Each style owns one path object ([StyleGroup.path]) that holds every shape
 * of that style. [setFrame] groups the frame's shapes by style and flags a
 * style when its shape list, shape geometry, style transform or paint changed.
 * [render] rebuilds a shape path only when its geometry or style transform
 * changed, and rewrites a style path only while that style's flag is set.
 *
 * [P] is the platform path: the caller supplies how to create, clear and append
 * paths, so the logic stays pure and testable.
 */
class StyleDrawList<P>(
    private val createPath: () -> P,
    private val clearPath: (P) -> Unit,
    private val appendPath: (P, P) -> Unit,
    /** Returns a replaced or dropped shape path to the owner's pool. */
    private val releasePath: (P) -> Unit = {}
) {
    class ShapeState<P> internal constructor(
        val id: String,
        var spec: StyleShapeSpec
    ) {
        var geometryKey: Any? = spec.geometry
        var transformKey: Any? = spec.transform
        var path: P? = null
        var pathBuilds: Int = 0
            internal set
        internal var needsPath: Boolean = true
    }

    inner class StyleGroup internal constructor(val key: StyleKey) {
        val path: P = createPath()
        val shapes = LinkedHashMap<String, ShapeState<P>>()
        /** Pending paint/shape flags for this style; cleared after its path is written. */
        var flags: Int = PaintUpdateFlag.ALL
            private set
        /** Number of times this style's combined path was written. */
        var writes: Int = 0
            internal set
        internal var paintKey: Any? = UNSET

        val shapeIds: List<String> get() = shapes.keys.toList()
        val isFlagged: Boolean get() = flags != PaintUpdateFlag.NONE

        fun mark(flags: Int = PaintUpdateFlag.ALL) {
            this.flags = this.flags or flags
        }

        internal fun clearFlags() {
            flags = PaintUpdateFlag.NONE
        }
    }

    private val groups = LinkedHashMap<StyleKey, StyleGroup>()
    private var totalShapeBuilds = 0
    private var totalStyleWrites = 0

    /**
     * Describes the shapes of the current frame. [paintKeys] carries each
     * style's paint values; a changed paint value flags that style.
     */
    fun setFrame(specs: List<StyleShapeSpec>, paintKeys: Map<StyleKey, Any?> = emptyMap()) {
        val byStyle = LinkedHashMap<StyleKey, ArrayList<StyleShapeSpec>>()
        for (spec in specs) byStyle.getOrPut(spec.style) { ArrayList() }.add(spec)

        val nextGroups = LinkedHashMap<StyleKey, StyleGroup>()
        for ((styleKey, styleSpecs) in byStyle) {
            val group = groups[styleKey] ?: StyleGroup(styleKey)
            val oldOrder = group.shapes.keys.toList()
            val oldShapes = group.shapes.toMap()
            val keptIds = styleSpecs.mapTo(HashSet()) { it.id }
            for ((id, old) in oldShapes) {
                if (id !in keptIds) {
                    old.path?.let { releasePath(it) }
                    old.path = null
                }
            }
            group.shapes.clear()
            for (spec in styleSpecs) {
                val old = oldShapes[spec.id]
                val state = if (old != null) {
                    old.spec = spec
                    if (old.geometryKey != spec.geometry) {
                        old.geometryKey = spec.geometry
                        old.needsPath = true
                        group.mark(PaintUpdateFlag.PATH)
                    }
                    if (old.transformKey != spec.transform) {
                        old.transformKey = spec.transform
                        old.needsPath = true
                        group.mark(PaintUpdateFlag.PATH or PaintUpdateFlag.TRANSFORM)
                    }
                    old
                } else {
                    ShapeState<P>(spec.id, spec).also {
                        group.mark(PaintUpdateFlag.PATH)
                    }
                }
                group.shapes[state.id] = state
            }
            if (oldOrder != group.shapes.keys.toList()) {
                // Shapes joined, left or changed order, so the style path needs a rewrite.
                group.mark(PaintUpdateFlag.PATH)
            }
            val paintKey = paintKeys[styleKey]
            if (paintKey !== UNSET && paintKey != group.paintKey) {
                group.paintKey = paintKey
                group.mark(PaintUpdateFlag.COLOR)
            }
            nextGroups[styleKey] = group
        }
        for ((key, oldGroup) in groups) {
            if (key !in nextGroups) releaseGroup(oldGroup)
        }
        groups.clear()
        groups.putAll(nextGroups)
    }

    private fun releaseGroup(group: StyleGroup) {
        for (shape in group.shapes.values) {
            shape.path?.let { releasePath(it) }
            shape.path = null
        }
        group.shapes.clear()
        releasePath(group.path)
    }

    /** Flags a style from outside, for example when its paint or stroke changed. */
    fun markStyle(key: StyleKey, flags: Int = PaintUpdateFlag.ALL) {
        groups[key]?.mark(flags)
    }

    fun markAll(flags: Int = PaintUpdateFlag.ALL) {
        groups.values.forEach { it.mark(flags) }
    }

    /**
     * Builds missing shape paths and returns every style group. A style path
     * is cleared and rewritten only when its flag is set; a shape path is built
     * only when the shape or its style transform changed.
     */
    fun render(buildShapePath: (StyleShapeSpec) -> P): List<StyleGroup> {
        for (group in groups.values) {
            for (shape in group.shapes.values) {
                if (shape.needsPath || shape.path == null) {
                    shape.path?.let { releasePath(it) }
                    shape.path = buildShapePath(shape.spec)
                    shape.pathBuilds++
                    shape.needsPath = false
                    totalShapeBuilds++
                }
            }
            if (group.flags != PaintUpdateFlag.NONE) {
                clearPath(group.path)
                for (shape in group.shapes.values) {
                    appendPath(group.path, shape.path!!)
                }
                group.writes++
                totalStyleWrites++
                group.clearFlags()
            }
        }
        return groups.values.toList()
    }

    fun group(key: StyleKey): StyleGroup? = groups[key]

    fun shapePath(style: StyleKey, shapeId: String): P? =
        groups[style]?.shapes?.get(shapeId)?.path

    fun shapePathBuilds(style: StyleKey, shapeId: String): Int =
        groups[style]?.shapes?.get(shapeId)?.pathBuilds ?: 0

    fun styleWrites(key: StyleKey): Int = groups[key]?.writes ?: 0

    fun stats(): StyleDrawStats = StyleDrawStats(
        shapePathBuilds = totalShapeBuilds,
        styleWrites = totalStyleWrites,
        groups = groups.size
    )

    fun clear(releasePaths: Boolean = true) {
        if (releasePaths) groups.values.forEach { releaseGroup(it) }
        groups.clear()
        totalShapeBuilds = 0
        totalStyleWrites = 0
    }

    companion object {
        private val UNSET = Any()
    }
}
