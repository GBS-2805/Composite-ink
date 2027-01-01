package com.example.inkstudio.ui.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.DeviceCutoutType
import com.example.inkstudio.data.DeviceFrames
import com.example.inkstudio.engine.CornerMath
import com.example.inkstudio.engine.ElementShapeCache
import com.example.inkstudio.engine.EnginePool
import com.example.inkstudio.engine.LayoutGridMath
import com.example.inkstudio.engine.LayerFx
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.NodePaintInput
import com.example.inkstudio.engine.NodePaintState
import com.example.inkstudio.engine.NodePaintStats
import com.example.inkstudio.engine.StyleDrawList
import com.example.inkstudio.engine.StyleKey
import com.example.inkstudio.engine.StyleKind
import com.example.inkstudio.engine.StyleShapeSpec
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.LayoutGridType
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.GridMode
import com.example.inkstudio.model.MotionAtomType
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SmartGuide
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.theme.WheelChrome
import com.example.inkstudio.R
import com.example.inkstudio.ui.theme.StudioColors
import kotlin.math.roundToInt
import com.example.inkstudio.ui.theme.parseHexColor
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// Full variable brand fonts: Canvas text asks for the real weight (100..900).
private val CanvasJakarta = com.example.inkstudio.ui.theme.StudioFonts.PlusJakartaSans
private val CanvasMono = com.example.inkstudio.ui.theme.StudioFonts.JetBrainsMono

private data class NodePaths(
    val rectPath: Path?,
    val ovalPath: Path?,
    val linePath: Path?,
    val shapePath: Path?,
    val shapeClosed: Boolean,
    val htmlClipPath: Path?,
    val textClipPath: Path?
)

/** Paths owned by the node's fill and stroke styles for this frame. */
private data class NodeStylePaths(
    val fill: Path?,
    val stroke: Path?,
    val closed: Boolean
)

private data class NodeBrushes(
    val fillBrush: Brush?,
    val solidColor: Color,
    val strokeColor: Color,
    val shadowColor: Color,
    val blend: BlendMode
)

private data class NodeTransform(
    val x: Float,
    val y: Float,
    val rotation: Float,
    val scaleX: Float,
    val scaleY: Float
)

private data class ImagePaintKey(val bitmap: ImageBitmap?, val width: Int, val height: Int)

private class ClipHolder(val path: Path?)

private data class ChildPaintKey(
    val themeDark: Boolean,
    val fontScale: Float,
    val artboardBgHex: String,
    val backdropHex: String?,
    val pageNumber: Int,
    val storyFlows: Map<String, com.example.inkstudio.data.StoryFlow>
)

object CanvasRenderer {

    private const val MAX_PAINT_CACHE = 256
    // Job 3: shape paths come from a small pool that doubles when exhausted.
    private val pathPool = EnginePool(
        initialCapacity = 16,
        create = { Path() },
        reset = { path -> path.reset() }
    )
    // Job 4: one generated shape per element object and theme, held weakly.
    private val elementShapes = ElementShapeCache<SceneNode, NodePaths>()
    private val paintCache = object : LinkedHashMap<String, NodePaintState<NodePaths, NodeBrushes, NodeTransform, ClipHolder>>(64, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, NodePaintState<NodePaths, NodeBrushes, NodeTransform, ClipHolder>>?
        ): Boolean = size > MAX_PAINT_CACHE
    }
    private val styleCache = object : LinkedHashMap<String, StyleDrawList<Path>>(64, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, StyleDrawList<Path>>?
        ): Boolean {
            if (size > MAX_PAINT_CACHE && eldest != null) {
                synchronized(paintLock) { paintCache.remove(eldest.key) }
                // Keep the released paths out of the pool: cached NodePaths may still point at them.
                synchronized(styleLock) { eldest.value.clear(releasePaths = false) }
            }
            return size > MAX_PAINT_CACHE
        }
    }
    private val styleLock = Any()
    private val paintLock = Any()
    private var cameraKey: List<Float>? = null
    private var cameraRevision: Int = 0

    /** Monotonic epoch; changes when the canvas camera (pan, zoom, rotation) moves. */
    fun cameraEpochFor(originX: Float, originY: Float, scale: Float, rotation: Float): Int = synchronized(paintLock) {
        val key = listOf(originX, originY, scale, rotation)
        if (key != cameraKey) {
            cameraKey = key
            cameraRevision++
        }
        cameraRevision
    }

    private fun paintStateOf(key: String): NodePaintState<NodePaths, NodeBrushes, NodeTransform, ClipHolder> =
        synchronized(paintLock) { paintCache.getOrPut(key) { NodePaintState() } }

    private fun acquirePath(): Path = pathPool.acquire()

    private fun styleListOf(key: String): StyleDrawList<Path> = synchronized(styleLock) {
        styleCache.getOrPut(key) {
            StyleDrawList(
                createPath = { pathPool.acquire() },
                clearPath = { path -> path.reset() },
                appendPath = { into, shape -> into.addPath(shape) },
                releasePath = { path -> pathPool.release(path) }
            )
        }
    }

    /** Drops every cached node paint (used by tests and when a scene is reloaded). */
    fun clearPaintCache() {
        synchronized(paintLock) { paintCache.clear() }
        synchronized(styleLock) {
            styleCache.values.forEach { it.clear() }
            styleCache.clear()
        }
        elementShapes.clear()
        pathPool.clear()
    }

    /** Pool counters for tests and diagnostics. */
    fun pathPoolCreated(): Int = pathPool.created
    fun pathPoolReused(): Int = pathPool.reused
    fun elementShapeGenerations(): Int = elementShapes.generations
    fun elementShapeHits(): Int = elementShapes.hits

    /** Build counters for one node id, or null when it is not cached. */
    fun paintCacheStats(key: String): NodePaintStats? = synchronized(paintLock) { paintCache[key]?.stats() }

    private fun buildRectPath(node: SceneNode, w: Float, h: Float): Path =
        VectorMath.buildComposePath(
            CornerMath.roundRectAnchors(w, h, CornerMath.radiiOf(node), node.cornerMode),
            closed = true,
            cornerRadius = 0f,
            into = acquirePath()
        )

    private fun buildOvalPath(w: Float, h: Float): Path =
        acquirePath().apply { addOval(Rect(0f, 0f, w, h)) }

    private fun buildLinePath(w: Float, h: Float): Path =
        acquirePath().apply {
            moveTo(0f, h / 2f)
            lineTo(w, h / 2f)
        }

    private fun shapeClosedOf(
        node: SceneNode,
        eval: MotionEngine.EvaluatedTransform,
        w: Float,
        h: Float
    ): Boolean = if (!eval.anchors.isNullOrEmpty()) {
        node.closed
    } else {
        VectorMath.nodeToAnchors(node.copy(width = w, height = h)).second
    }

    private fun buildShapePath(
        node: SceneNode,
        eval: MotionEngine.EvaluatedTransform,
        w: Float,
        h: Float,
        closed: Boolean
    ): Path {
        val anchors = if (!eval.anchors.isNullOrEmpty()) eval.anchors
        else VectorMath.nodeToAnchors(node.copy(width = w, height = h)).first
        val cornerRadii = CornerMath.radiiOf(node)
        val shapedAnchors: List<PathAnchor> =
            if (closed && anchors.size >= 3 && cornerRadii.any) {
                CornerMath.roundedPathAnchors(anchors, true, { i -> cornerRadii[i % 4] }, node.cornerMode)
            } else anchors
        val path = VectorMath.buildComposePath(shapedAnchors, closed, 0f, into = acquirePath())
        if (!node.extraContours.isNullOrEmpty()) {
            for (contour in node.extraContours) {
                if (contour.size >= 2) {
                    val contourPath = VectorMath.buildComposePath(contour, closed = true, cornerRadius = node.cornerRadius)
                    path.addPath(contourPath)
                    pathPool.release(contourPath)
                }
            }
            if (node.evenOddFill) path.fillType = PathFillType.EvenOdd
        }
        return path
    }

    /**
     * Feeds the node's fill and stroke styles to its style draw list. Each style
     * owns its path; [StyleDrawList.render] rebuilds a shape path only when its
     * geometry or style transform changed, and writes a style path only while
     * its flag is set.
     */
    private fun updateStyledPaths(
        node: SceneNode,
        eval: MotionEngine.EvaluatedTransform,
        w: Float,
        h: Float,
        cacheKey: String = node.id
    ): NodeStylePaths {
        val styleList = styleListOf(cacheKey)
        if (!node.htmlBlockId.isNullOrBlank()) {
            synchronized(styleList) { styleList.setFrame(emptyList()) }
            return NodeStylePaths(null, null, node.closed)
        }
        val fillKey = StyleKey(StyleKind.FILL, node.id)
        val strokeKey = StyleKey(StyleKind.STROKE, node.id)
        val solidColor = parseHexColor(node.fill.solidHex, StudioColors.PrimaryOrange)
        val strokeColor = parseHexColor(node.strokeHex, Color.Transparent)
        val specs = ArrayList<StyleShapeSpec>(2)
        val paints = HashMap<StyleKey, Any?>()
        val fillPaint = listOf(node.fill, eval.opacity)
        val strokePaint = listOf(
            node.fill, node.strokeHex, node.strokeWidth, node.strokeCap, node.strokeJoin,
            node.dashOn, node.dashOff, node.strokeAlign, eval.opacity
        )
        var closed = node.closed
        when (node.type) {
            NodeType.RECT -> {
                val geometry = listOf("rect", w, h, node.cornerRadius, node.cornerRadii, node.cornerMode)
                if (solidColor != Color.Transparent) {
                    specs.add(StyleShapeSpec("fill", fillKey, geometry, null))
                    paints[fillKey] = fillPaint
                }
                if (strokeColor != Color.Transparent && node.strokeWidth > 0f) {
                    specs.add(StyleShapeSpec("stroke", strokeKey, geometry, null))
                    paints[strokeKey] = strokePaint
                }
            }
            NodeType.ELLIPSE -> {
                val geometry = listOf("oval", w, h)
                if (solidColor != Color.Transparent) {
                    specs.add(StyleShapeSpec("fill", fillKey, geometry, null))
                    paints[fillKey] = fillPaint
                }
                if (strokeColor != Color.Transparent && node.strokeWidth > 0f) {
                    specs.add(StyleShapeSpec("stroke", strokeKey, geometry, null))
                    paints[strokeKey] = strokePaint
                }
            }
            NodeType.LINE -> {
                val geometry = listOf("line", w, h)
                specs.add(StyleShapeSpec("stroke", strokeKey, geometry, null))
                paints[strokeKey] = strokePaint
            }
            NodeType.POLYGON, NodeType.STAR, NodeType.PATH, NodeType.BLOB -> {
                closed = shapeClosedOf(node, eval, w, h)
                val geometry = listOf(
                    "shape", node.type, w, h, node.closed, node.cornerRadius, node.cornerRadii,
                    node.cornerMode, node.sides, node.innerRadius, node.pointsCount, node.anchors,
                    node.extraContours, node.evenOddFill, eval.anchors
                )
                if (closed && solidColor != Color.Transparent) {
                    specs.add(StyleShapeSpec("fill", fillKey, geometry, null))
                    paints[fillKey] = fillPaint
                }
                if ((strokeColor != Color.Transparent && node.strokeWidth > 0f) || !closed) {
                    specs.add(StyleShapeSpec("stroke", strokeKey, geometry, null))
                    paints[strokeKey] = strokePaint
                }
            }
            else -> {
                synchronized(styleList) { styleList.setFrame(emptyList()) }
                return NodeStylePaths(null, null, node.closed)
            }
        }
        return synchronized(styleList) {
            styleList.setFrame(specs, paints)
            styleList.render { spec ->
                when (node.type) {
                    NodeType.RECT -> buildRectPath(node, w, h)
                    NodeType.ELLIPSE -> buildOvalPath(w, h)
                    NodeType.LINE -> buildLinePath(w, h)
                    else -> buildShapePath(node, eval, w, h, closed)
                }
            }
            NodeStylePaths(
                fill = if (specs.any { it.style == fillKey }) styleList.shapePath(fillKey, "fill") else null,
                stroke = if (specs.any { it.style == strokeKey }) styleList.shapePath(strokeKey, "stroke") else null,
                closed = closed
            )
        }
    }

    private fun buildNodePaths(
        node: SceneNode,
        eval: MotionEngine.EvaluatedTransform,
        w: Float,
        h: Float,
        styled: NodeStylePaths
    ): NodePaths {
        var rectPath: Path? = null
        var ovalPath: Path? = null
        var linePath: Path? = null
        var shapePath: Path? = null
        var shapeClosed = styled.closed
        var htmlClipPath: Path? = null
        var textClipPath: Path? = null
        if (!node.htmlBlockId.isNullOrBlank()) {
            if (node.pieceClip == null) {
                val corner = CornerRadius(node.cornerRadius, node.cornerRadius)
                htmlClipPath = Path().apply { addRoundRect(RoundRect(0f, 0f, w, h, corner)) }
            }
        } else when (node.type) {
            NodeType.RECT -> rectPath = styled.fill ?: styled.stroke
            NodeType.ELLIPSE -> ovalPath = styled.stroke ?: styled.fill
            NodeType.LINE -> linePath = styled.stroke ?: styled.fill
            NodeType.POLYGON, NodeType.STAR, NodeType.PATH, NodeType.BLOB -> {
                // Keep a geometry fallback when both styles are inactive, so turning a
                // fill or stroke on later (COLOR/STROKE flags, not PATH) still draws.
                shapePath = styled.fill ?: styled.stroke ?: buildShapePath(node, eval, w, h, shapeClosed)
            }
            NodeType.TEXT -> {
                if (node.storyId == null) {
                    val textRadii = CornerMath.radiiOf(node)
                    if (textRadii.any) {
                        textClipPath = VectorMath.buildComposePath(
                            CornerMath.roundRectAnchors(w, h, textRadii, node.cornerMode), closed = true, cornerRadius = 0f
                        )
                    }
                }
            }
            else -> Unit
        }
        return NodePaths(rectPath, ovalPath, linePath, shapePath, shapeClosed, htmlClipPath, textClipPath)
    }

    private fun buildNodeBrushes(node: SceneNode, w: Float, h: Float): NodeBrushes {
        val fillBrush = node.fill.gradient?.let { g ->
            val colors = g.stops.map { parseHexColor(it.colorHex) }.ifEmpty { listOf(StudioColors.PrimaryOrange, StudioColors.ThermalCobalt) }
            val rad = VectorMath.degToRad(g.angle)
            val dx = cos(rad).toFloat() * w * 0.5f
            val dy = sin(rad).toFloat() * h * 0.5f
            Brush.linearGradient(
                colors = colors,
                start = Offset(w / 2f - dx, h / 2f - dy),
                end = Offset(w / 2f + dx, h / 2f + dy)
            )
        } ?: node.fill.radial?.let { r ->
            val colors = r.stops.map { parseHexColor(it.colorHex) }.ifEmpty { listOf(StudioColors.PrimaryOrange, StudioColors.ThermalCobalt) }
            Brush.radialGradient(
                colors = colors,
                center = Offset(w * r.cx.coerceIn(-1f, 2f), h * r.cy.coerceIn(-1f, 2f)),
                radius = max(1f, max(w, h) * r.radius.coerceIn(0.01f, 4f))
            )
        }
        return NodeBrushes(
            fillBrush = fillBrush,
            solidColor = parseHexColor(node.fill.solidHex, StudioColors.PrimaryOrange),
            strokeColor = parseHexColor(node.strokeHex, Color.Transparent),
            shadowColor = parseHexColor(node.shadowColorHex, Color.Black),
            blend = toComposeBlendMode(node.blendMode)
        )
    }

    fun toComposeBlendMode(mode: BlendModeType): BlendMode = when (mode) {
        BlendModeType.NORMAL -> BlendMode.SrcOver
        BlendModeType.MULTIPLY -> BlendMode.Multiply
        BlendModeType.SCREEN -> BlendMode.Screen
        BlendModeType.OVERLAY -> BlendMode.Overlay
        BlendModeType.DARKEN -> BlendMode.Darken
        BlendModeType.LIGHTEN -> BlendMode.Lighten
        BlendModeType.DIFFERENCE -> BlendMode.Difference
    }

    fun DrawScope.drawInfiniteGrid(
        gridMode: GridMode,
        viewport: CanvasViewport,
        themeDark: Boolean,
        gridSize: Float = 8f,
        opacity: Float = 1f
    ) {
        val safeOpacity = opacity.coerceIn(0f, 1f)
        if (gridMode == GridMode.NONE || safeOpacity <= 0.01f) return
        val zoomFactor = when {
            viewport.zoom < 0.5f -> 4f
            viewport.zoom < 1.2f -> 2f
            else -> 1f
        }
        val spacingWorld = gridSize.coerceIn(1f, 256f) * zoomFactor
        val step = spacingWorld * viewport.zoom
        if (step < 5f) return

        val dotBase = if (themeDark) Color(0x38FFFFFF) else Color(0x3213151A)
        val lineBase = if (themeDark) Color(0x16FFFFFF) else Color(0x1613151A)
        val dotColor = dotBase.copy(alpha = (dotBase.alpha * safeOpacity).coerceIn(0f, 1f))
        val lineColor = lineBase.copy(alpha = (lineBase.alpha * safeOpacity).coerceIn(0f, 1f))

        val ox = ((viewport.panX % step) + step) % step
        val oy = ((viewport.panY % step) + step) % step

        when (gridMode) {
            GridMode.DOTS -> {
                val r = max(1f, 1.35f * viewport.zoom.coerceIn(0.6f, 1.4f))
                var x = ox
                while (x <= size.width) {
                    var y = oy
                    while (y <= size.height) {
                        drawCircle(dotColor, radius = r, center = Offset(x, y))
                        y += step
                    }
                    x += step
                }
            }
            GridMode.LINES -> {
                var x = ox
                while (x <= size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = oy
                while (y <= size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            }
            GridMode.ISOMETRIC -> {
                val isoStep = step * 2f
                val maxSpan = size.width + size.height
                var d = -size.height
                while (d <= maxSpan) {
                    drawLine(lineColor, Offset(d, 0f), Offset(d + size.height * 1.732f, size.height), strokeWidth = 1f)
                    drawLine(lineColor, Offset(d, 0f), Offset(d - size.height * 1.732f, size.height), strokeWidth = 1f)
                    d += isoStep
                }
            }
            GridMode.NONE -> Unit
        }
    }

    fun DrawScope.drawArtboard(
        artboard: Artboard,
        themeDark: Boolean,
        textMeasurer: TextMeasurer,
        fontScale: Float,
        showLabel: Boolean = true
    ) {
        // Web VectorCanvas.tsx artboard frame: rx 16, fill none when the
        // artboard background is transparent, and stroke="none" always.
        // A device preset uses its true screen corner radius and paints the
        // screen base; the bezel and hardware are drawn by drawDeviceOverlay.
        val frame = DeviceFrames.forArtboard(artboard.device, artboard.deviceFinish)
        val screenPath = deviceScreenPath(artboard)
        if (screenPath != null) {
            val screenFill = parseHexColor(DeviceFrames.screenFillHex(artboard.backgroundHex, themeDark))
            drawPath(screenPath, color = screenFill)
        } else if (!artboard.backgroundHex.equals("transparent", true)) {
            drawRoundRect(
                color = parseHexColor(artboard.backgroundHex),
                topLeft = Offset(artboard.x, artboard.y),
                size = Size(artboard.width, artboard.height),
                cornerRadius = CornerRadius(16f, 16f)
            )
        }
        val tagText = artboard.tags.take(2).joinToString(" · ") { it.uppercase() }
        val label = buildString {
            append(artboard.name)
            append(" · ")
            append(artboard.width.toInt())
            append("×")
            append(artboard.height.toInt())
            if (tagText.isNotBlank()) {
                append(" · ")
                append(tagText)
            }
        }
        val labelStyle = TextStyle(
            color = if (themeDark) Color(0x88F4EFE6) else Color(0x8813151A),
            fontSize = worldSp(10f, fontScale),
            fontFamily = FontFamily.Monospace
        )
        if (!showLabel) return
        val labelLayout = textMeasurer.measure(
            AnnotatedString(label),
            style = labelStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = artboard.width.roundToInt().coerceAtLeast(80))
        )
        val labelTop = if (frame != null) {
            artboard.y - DeviceFrames.margins(frame).top - 12f
        } else {
            artboard.y - 20f
        }
        drawText(labelLayout, topLeft = Offset(artboard.x, labelTop))
    }

    private fun Color.fade(k: Float): Color = copy(alpha = alpha * k)

    private fun roundedRect(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        tl: Float,
        tr: Float,
        br: Float,
        bl: Float
    ): RoundRect = RoundRect(
        x, y, x + w, y + h,
        CornerRadius(tl, tl),
        CornerRadius(tr, tr),
        CornerRadius(br, br),
        CornerRadius(bl, bl)
    )

    /** Rounded screen outline of a device artboard, or null for a plain board. */
    fun deviceScreenPath(artboard: Artboard): Path? {
        val frame = DeviceFrames.forArtboard(artboard.device, artboard.deviceFinish) ?: return null
        val topR = frame.screenRadiusTop ?: frame.screenRadius
        return Path().apply {
            addRoundRect(
                roundedRect(
                    artboard.x, artboard.y, artboard.width, artboard.height,
                    topR, topR, frame.screenRadius, frame.screenRadius
                )
            )
        }
    }

    /**
     * Device mockup chrome drawn above the live block overlay and below the
     * selection chrome: base deck, metal rim, black glass bezel, buttons,
     * notch/island/punch cutout, bezel camera, and home indicator.
     */
    fun DrawScope.drawDeviceOverlay(artboard: Artboard, themeDark: Boolean, active: Boolean = true) {
        val frame = DeviceFrames.forArtboard(artboard.device, artboard.deviceFinish) ?: return
        val op = if (active) 1f else 0.55f
        val x = artboard.x
        val y = artboard.y
        val w = artboard.width
        val h = artboard.height
        val b = frame.bezel
        val bb = frame.bezelBottom
        val body = parseHexColor(frame.body)
        val rimEdge = parseHexColor(frame.rimEdge)
        val glass = parseHexColor(frame.glass)
        val outerX = x - b
        val outerY = y - b
        val outerW = w + 2f * b
        val outerH = h + b + bb
        val screenTopR = frame.screenRadiusTop ?: frame.screenRadius
        val outerTopR = screenTopR + b
        val outerBottomR = frame.screenRadius + b
        val glassX = outerX + frame.rim
        val glassY = outerY + frame.rim
        val glassW = outerW - 2f * frame.rim
        val glassH = outerH - 2f * frame.rim
        val glassTopR = max(1f, outerTopR - frame.rim)
        val glassBottomR = max(1f, outerBottomR - frame.rim)
        val cx = x + w / 2f

        val base = frame.base
        if (base != null) {
            val lidBottom = y + h + bb
            val deckY = lidBottom + base.thickness
            val deckW = w + 2f * b + 2f * base.spread
            val deckX = x - b - base.spread
            val hingeW = (w + 2f * b) * 0.78f
            drawRoundRect(
                color = parseHexColor("#1B1C1F").fade(op),
                topLeft = Offset(cx - hingeW / 2f, lidBottom - 1f),
                size = Size(hingeW, base.thickness + 2f),
                cornerRadius = CornerRadius((base.thickness + 2f) / 2f)
            )
            val deckTopLeft = Offset(deckX, deckY)
            val deckSize = Size(deckW, base.height)
            val deckRadius = CornerRadius(16f)
            drawRoundRect(body.fade(op), deckTopLeft, deckSize, deckRadius)
            drawRoundRect(rimEdge.fade(op), deckTopLeft, deckSize, deckRadius, style = Stroke(width = 1f))
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.20f * op),
                topLeft = Offset(cx - 70f, deckY - 1f),
                size = Size(140f, 9f),
                cornerRadius = CornerRadius(4.5f)
            )
            val tpW = base.trackpadWidth
            val tpH = base.trackpadHeight
            val tpTopLeft = Offset(cx - tpW / 2f, deckY + (base.height - tpH) / 2f + 3f)
            val tpSize = Size(tpW, tpH)
            drawRoundRect(Color.Black.copy(alpha = 0.10f * op), tpTopLeft, tpSize, CornerRadius(6f))
            drawRoundRect(rimEdge.fade(op), tpTopLeft, tpSize, CornerRadius(6f), style = Stroke(width = 0.8f))
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.30f * op),
                topLeft = Offset(deckX, deckY + base.height),
                size = Size(deckW, 3f),
                cornerRadius = CornerRadius(1.5f)
            )
        }

        val hinge = frame.hinge
        if (hinge > 0f) {
            val hingeLeft = Offset(x - b - hinge + 0.5f, y - b + 2f)
            val hingeSize = Size(hinge + 1.5f, outerH - 4f)
            val hingeRadius = CornerRadius(min(hinge / 2f + 1f, 6f))
            drawRoundRect(body.fade(op), hingeLeft, hingeSize, hingeRadius)
            drawRoundRect(rimEdge.fade(op), hingeLeft, hingeSize, hingeRadius, style = Stroke(width = 0.8f))
        }

        val outer = roundedRect(outerX, outerY, outerW, outerH, outerTopR, outerTopR, outerBottomR, outerBottomR)
        val glassOuter = roundedRect(glassX, glassY, glassW, glassH, glassTopR, glassTopR, glassBottomR, glassBottomR)
        val screenRect = roundedRect(x, y, w, h, screenTopR, screenTopR, frame.screenRadius, frame.screenRadius)
        val rimPath = Path().apply {
            fillType = PathFillType.EvenOdd
            addRoundRect(outer)
            addRoundRect(glassOuter)
        }
        drawPath(rimPath, body.fade(op))
        val outerPath = Path().apply { addRoundRect(outer) }
        drawPath(outerPath, color = rimEdge.fade(op), style = Stroke(width = 1.2f))
        val glassPath = Path().apply {
            fillType = PathFillType.EvenOdd
            addRoundRect(glassOuter)
            addRoundRect(screenRect)
        }
        drawPath(glassPath, glass.fade(op))

        frame.buttons.forEach { btn ->
            val radius = CornerRadius(min(2.4f, btn.length / 2f))
            val topLeft: Offset
            val size: Size
            when (btn.side) {
                "left" -> {
                    topLeft = Offset(x - b - DeviceFrames.BUTTON_OUT - hinge + 1f, y + btn.offset)
                    size = Size(DeviceFrames.BUTTON_OUT + 1.5f, btn.length)
                }
                "right" -> {
                    topLeft = Offset(x + w + b - 1.5f, y + btn.offset)
                    size = Size(DeviceFrames.BUTTON_OUT + 1.5f, btn.length)
                }
                else -> {
                    topLeft = Offset(x + btn.offset, y - b - DeviceFrames.BUTTON_OUT + 1f)
                    size = Size(btn.length, DeviceFrames.BUTTON_OUT + 1.5f)
                }
            }
            drawRoundRect(body.fade(op), topLeft, size, radius)
            drawRoundRect(rimEdge.fade(op), topLeft, size, radius, style = Stroke(width = 0.8f))
        }

        val cut = frame.cutout
        when (cut.type) {
            DeviceCutoutType.ISLAND -> {
                drawRoundRect(
                    color = Color.Black.fade(op),
                    topLeft = Offset(cx - cut.width / 2f, y + cut.top),
                    size = Size(cut.width, cut.height),
                    cornerRadius = CornerRadius(cut.radius)
                )
                val lens = Offset(cx + cut.width * 0.28f, y + cut.top + cut.height / 2f)
                drawCircle(Color(0xFF12151C).fade(op), radius = 5f, center = lens)
                drawCircle(Color(0xFF262A33).fade(op), radius = 5f, center = lens, style = Stroke(width = 1f))
            }
            DeviceCutoutType.NOTCH -> {
                val left = cx - cut.width / 2f
                val top = y - 0.5f
                val notchH = cut.height + 0.5f
                val rr = min(cut.radius, min(cut.width / 2f, notchH))
                val path = Path().apply {
                    moveTo(left, top)
                    lineTo(left + cut.width, top)
                    lineTo(left + cut.width, top + notchH - rr)
                    quadraticTo(left + cut.width, top + notchH, left + cut.width - rr, top + notchH)
                    lineTo(left + rr, top + notchH)
                    quadraticTo(left, top + notchH, left, top + notchH - rr)
                    close()
                }
                drawPath(path, Color.Black.fade(op))
                val lens = Offset(cx, y + cut.height * 0.52f)
                drawCircle(Color(0xFF1B1E25).fade(op), radius = 2.4f, center = lens)
                drawCircle(Color(0xFF2C303A).fade(op), radius = 2.4f, center = lens, style = Stroke(width = 0.6f))
            }
            DeviceCutoutType.PUNCH -> {
                val center = Offset(cx, y + cut.top + cut.radius)
                drawCircle(Color.Black.fade(op), radius = cut.width / 2f, center = center)
                drawCircle(Color(0xFF101319).fade(op), radius = cut.radius * 0.55f, center = center)
                drawCircle(Color(0xFF2B2F3A).fade(op), radius = cut.radius * 0.55f, center = center, style = Stroke(width = 0.6f))
            }
            DeviceCutoutType.FLIP_COVER -> {
                val fx = x + w - cut.width
                val fy = y + h - cut.height
                val fcy = fy + cut.height / 2f
                val island = roundedRect(
                    fx, fy, cut.width, cut.height,
                    cut.radius, 0f, frame.screenRadius, 0f
                )
                drawPath(Path().apply { addRoundRect(island) }, Color(0xFF050506).fade(op))
                // Flash beside the two cameras.
                val flash = Offset(fx + 34f, fcy)
                drawCircle(Color(0xFFF2EEE6).fade(op), radius = 8f, center = flash)
                drawCircle(Color(0xFF6F747C).fade(op), radius = 8f, center = flash, style = Stroke(width = 1f))
                listOf(104f, 160f).forEach { dx ->
                    val c = Offset(fx + dx, fcy)
                    drawCircle(Color(0xFF0E1014).fade(op), radius = 24f, center = c)
                    drawCircle(Color(0xFF5B6069).fade(op), radius = 24f, center = c, style = Stroke(width = 2f))
                    drawCircle(Color(0xFF08090C).fade(op), radius = 15f, center = c)
                    drawCircle(Color(0xFF292D35).fade(op), radius = 15f, center = c, style = Stroke(width = 1f))
                    drawCircle(Color(0xBF4B5D7A).fade(op), radius = 3.2f, center = Offset(fx + dx - 7f, fcy - 7f))
                }
            }
            DeviceCutoutType.NONE -> Unit
        }

        if (frame.cameraDot) {
            val center = when (frame.cameraDotSide) {
                "right" -> Offset(x + w + b / 2f, y + h / 2f)
                "left" -> Offset(x - b / 2f, y + h / 2f)
                else -> Offset(cx, y - b / 2f)
            }
            drawCircle(Color(0xFF101216).fade(op), radius = 2.6f, center = center)
            drawCircle(rimEdge.fade(op), radius = 2.6f, center = center, style = Stroke(width = 0.7f))
            drawCircle(Color(0xFF3A4A66).fade(op), radius = 0.8f, center = Offset(center.x - 0.8f, center.y - 0.8f))
        }

        val home = frame.homeIndicator
        if (home != null) {
            val fillHex = DeviceFrames.screenFillHex(artboard.backgroundHex, themeDark)
            val indicator = if (DeviceFrames.isDarkHex(fillHex)) Color(0x9EFFFFFF) else Color(0x80111114)
            drawRoundRect(
                color = indicator.fade(op),
                topLeft = Offset(cx + home.offsetX - home.width / 2f, y + h - home.bottom - home.height),
                size = Size(home.width, home.height),
                cornerRadius = CornerRadius(home.height / 2f)
            )
        }
    }

    // Job 371: one canvas context wrapper per draw thread, bound to the current
    // frame's native canvas. Engine-side wrapper, no Android imports there.
    private val frameCanvasContext = ThreadLocal.withInitial {
        com.example.inkstudio.engine.CanvasContext(AndroidCanvasNative())
    }

    /**
     * Starts the per-frame canvas context for the world layer. [base] is the
     * transform the native canvas already has (the camera); the reset makes no
     * native call.
     */
    fun DrawScope.worldCanvasContext(base: com.example.inkstudio.engine.Affine2D): com.example.inkstudio.engine.CanvasContext {
        val ctx = frameCanvasContext.get()
        (ctx.native as AndroidCanvasNative).bind(drawContext.canvas.nativeCanvas, base)
        ctx.resetForFrame(base)
        return ctx
    }

    fun DrawScope.drawSceneNode(
        node: SceneNode,
        eval: MotionEngine.EvaluatedTransform,
        textMeasurer: TextMeasurer,
        themeDark: Boolean,
        fontScale: Float,
        htmlPreview: ImageBitmap? = null,
        artboardBgHex: String = if (themeDark) "#0E0E10" else "#FFFFFF",
        backdropHex: String? = null,
        storyFlows: Map<String, com.example.inkstudio.data.StoryFlow> = emptyMap(),
        /** Phase G5: 1-based page number for the {page} token; 0 leaves the token as written. */
        pageNumber: Int = 0,
        /** Changes when the canvas camera moves, so cached transforms refresh. */
        cameraEpoch: Int = 0,
        /** Scene nonce from [com.example.inkstudio.engine.SceneNonce]. */
        sceneNonce: Int = 0,
        /** Element nonce folded into the cache key for an in-place change. */
        elementNonce: Int = 0,
        /** Frame-guarded property flag: false means the evaluated transform did not move. */
        evalModified: Boolean = true,
        /** Job 371: canvas context wrapper; null keeps the plain withTransform path. */
        canvasCtx: com.example.inkstudio.engine.CanvasContext? = null,
        /** Job 5: parent placement times local placement cache used by the draw transform. */
        placementCache: com.example.inkstudio.engine.PlacementCache<String>? = null,
        placementParentKey: String? = null,
        placementFrame: Long = 0L
    ) {
        if (!node.visible) return
        val w = max(2f, node.width)
        val h = max(2f, node.height)
        val cx = eval.x + w / 2f
        val cy = eval.y + h / 2f

        val cacheKey = if (sceneNonce == 0 && elementNonce == 0) node.id
            else "$sceneNonce:$elementNonce:${node.id}"
        val styledPaths = updateStyledPaths(node, eval, w, h, cacheKey)
        val paintState = paintStateOf(cacheKey)
        val painted = synchronized(paintState) {
            paintState.update(
                NodePaintInput(
                    node = node,
                    eval = eval,
                    imageKey = ImagePaintKey(htmlPreview, htmlPreview?.width ?: 0, htmlPreview?.height ?: 0),
                    clipKey = node.clip,
                    childKey = ChildPaintKey(themeDark, fontScale, artboardBgHex, backdropHex, pageNumber, storyFlows),
                    cameraEpoch = cameraEpoch,
                    evalModified = evalModified,
                    sceneNonce = sceneNonce,
                    elementNonce = elementNonce
                ),
                buildPath = {
                    // Morph anchors give a new list each frame; keep those out of the
                    // per-element shape cache so the cached shape stays the element's own.
                    val cacheable = eval.anchors == null || eval.anchors === node.anchors
                    if (cacheable) {
                        elementShapes.getOrGenerate(node, themeDark) {
                            buildNodePaths(node, eval, w, h, styledPaths)
                        }
                    } else {
                        elementShapes.delete(node)
                        buildNodePaths(node, eval, w, h, styledPaths)
                    }
                },
                buildBrush = { buildNodeBrushes(node, w, h) },
                buildTransform = { NodeTransform(eval.x, eval.y, eval.rotation, eval.scaleX, eval.scaleY) },
                buildClip = { ClipHolder(node.clip?.let { buildClipPath(it) }) }
            )
        }
        val paths = painted.path
        val brushes = painted.brush
        val nodeTransform = painted.transform
        val clipShape = painted.clip.path
        val fillBrush = brushes.fillBrush
        val solidColor = brushes.solidColor
        val strokeColor = brushes.strokeColor
        val blend = brushes.blend

        val nodeBody: DrawScope.() -> Unit = {
            if (node.shadowBlur > 0f) {
                val shadowBase = brushes.shadowColor
                val blur = node.shadowBlur.coerceIn(0f, 64f)
                val spread = blur * 0.35f
                drawRoundRect(
                    color = shadowBase.copy(alpha = 0.30f * eval.opacity),
                    topLeft = Offset(-spread + blur * 0.16f, -spread + blur * 0.28f),
                    size = Size(w + spread * 2f, h + spread * 2f),
                    cornerRadius = CornerRadius(node.cornerRadius + spread, node.cornerRadius + spread)
                )
                drawRoundRect(
                    color = shadowBase.copy(alpha = 0.20f * eval.opacity),
                    topLeft = Offset(-spread * 0.5f + blur * 0.10f, -spread * 0.5f + blur * 0.20f),
                    size = Size(w + spread, h + spread),
                    cornerRadius = CornerRadius(node.cornerRadius + spread * 0.5f, node.cornerRadius + spread * 0.5f)
                )
            }
            // Optional Thermal / Goo halos
            if (MotionAtomType.THERMAL_HEAT in node.effects) {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        listOf(StudioColors.ThermalRedHot.copy(alpha = 0.35f * eval.opacity), StudioColors.ThermalGold.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(w / 2f, h / 2f),
                        radius = max(w, h) * 0.85f
                    ),
                    topLeft = Offset(-18f, -18f),
                    size = Size(w + 36f, h + 36f),
                    cornerRadius = CornerRadius(node.cornerRadius + 16f, node.cornerRadius + 16f)
                )
            }
            if (MotionAtomType.METABALL_GOO in node.effects) {
                drawCircle(
                    color = solidColor.copy(alpha = 0.25f * eval.opacity),
                    radius = max(w, h) * 0.65f,
                    center = Offset(w / 2f, h / 2f)
                )
            }

            val drawNodeBody: () -> Unit = body@{
            if (!node.htmlBlockId.isNullOrBlank()) {
                // Real block nodes: cached picture while the board moves; live WebView when resting.
                // Separate pieces are rendered ONLY by their clipped live WebView; drawing the
                // source block's cached picture under each atom rect would duplicate the block
                // and smear its text across every piece.
                if (node.pieceClip == null) {
                    // No white viewport card: the transparent preview picture holds
                    // only the block's own rendered code.
                    val corner = CornerRadius(node.cornerRadius, node.cornerRadius)
                    if (htmlPreview != null) {
                        val clip = paths.htmlClipPath ?: Path().apply { addRoundRect(RoundRect(0f, 0f, w, h, corner)) }
                        clipPath(clip) {
                            val s = min(w / htmlPreview.width, h / htmlPreview.height)
                            val dw = htmlPreview.width * s
                            val dh = htmlPreview.height * s
                            drawImage(
                                image = htmlPreview,
                                dstOffset = IntOffset(((w - dw) / 2f).roundToInt(), ((h - dh) / 2f).roundToInt()),
                                dstSize = IntSize(dw.roundToInt(), dh.roundToInt()),
                                alpha = eval.opacity,
                                filterQuality = FilterQuality.High
                            )
                        }
                    }
                    if (strokeColor != Color.Transparent && node.strokeWidth > 0f) {
                        drawRoundRect(strokeColor.copy(alpha = eval.opacity), size = Size(w, h), cornerRadius = corner, style = Stroke(node.strokeWidth))
                    }
                }
            } else when (node.type) {
                NodeType.RECT -> {
                    // Phase D: per-corner radii and Smooth/Round mode, built as a real path.
                    val rectPath = paths.rectPath ?: VectorMath.buildComposePath(
                        CornerMath.roundRectAnchors(w, h, CornerMath.radiiOf(node), node.cornerMode),
                        closed = true,
                        cornerRadius = 0f
                    )
                    if (solidColor != Color.Transparent) {
                        if (fillBrush != null) {
                            drawPath(rectPath, brush = fillBrush, alpha = eval.opacity, blendMode = blend)
                        } else {
                            drawPath(rectPath, color = solidColor.copy(alpha = solidColor.alpha * eval.opacity), blendMode = blend)
                        }
                    }
                    if (strokeColor != Color.Transparent && node.strokeWidth > 0f) {
                        drawAlignedStroke(rectPath, strokeColor, node, eval.opacity, blend)
                    }
                }
                NodeType.ELLIPSE -> {
                    if (solidColor != Color.Transparent) {
                        if (fillBrush != null) {
                            drawOval(fillBrush, size = Size(w, h), alpha = eval.opacity, blendMode = blend)
                        } else {
                            drawOval(solidColor.copy(alpha = solidColor.alpha * eval.opacity), size = Size(w, h), blendMode = blend)
                        }
                    }
                    if (strokeColor != Color.Transparent && node.strokeWidth > 0f) {
                        val oval = paths.ovalPath ?: Path().apply { addOval(Rect(0f, 0f, w, h)) }
                        drawAlignedStroke(oval, strokeColor, node, eval.opacity, blend)
                    }
                }
                NodeType.LINE -> {
                    val lineStroke = if (strokeColor != Color.Transparent) strokeColor else solidColor
                    val sw = if (node.strokeWidth > 0f) node.strokeWidth else 3f
                    val linePath = paths.linePath ?: Path().apply {
                        moveTo(0f, h / 2f)
                        lineTo(w, h / 2f)
                    }
                    drawPath(
                        path = linePath,
                        color = lineStroke.copy(alpha = eval.opacity),
                        style = Stroke(
                            width = sw,
                            cap = strokeCapOf(node.strokeCap),
                            join = strokeJoinOf(node.strokeJoin),
                            pathEffect = dashEffectOf(node)
                        )
                    )
                }
                NodeType.POLYGON, NodeType.STAR, NodeType.PATH, NodeType.BLOB -> {
                    val closed = paths.shapeClosed
                    val path = paths.shapePath ?: Path()
                    if (closed && solidColor != Color.Transparent) {
                        if (fillBrush != null) {
                            drawPath(path, brush = fillBrush, alpha = eval.opacity, blendMode = blend)
                        } else {
                            drawPath(path, color = solidColor.copy(alpha = solidColor.alpha * eval.opacity), blendMode = blend)
                        }
                    }
                    if ((strokeColor != Color.Transparent && node.strokeWidth > 0f) || !closed) {
                        val sCol = if (strokeColor != Color.Transparent) strokeColor else solidColor
                        drawAlignedStroke(path, sCol, node, eval.opacity, blend, widthOverride = max(1.5f, node.strokeWidth), allowAlign = closed)
                    }
                }
                NodeType.TEXT -> {
                    val rawHex = if (node.textColorHex.isNullOrBlank()) node.fill.solidHex else node.textColorHex
                    val displayHex = com.example.inkstudio.engine.CanvasContrastMath.resolveDisplayTextHex(
                        textHex = rawHex,
                        artboardBgHex = artboardBgHex,
                        themeDark = themeDark,
                        backdropHex = backdropHex
                    )
                    val txtColor = parseHexColor(displayHex, solidColor)
                    val fam = com.example.inkstudio.ui.theme.StudioFonts.resolve(node.fontFamily)
                    val fw = FontWeight(node.fontWeight.coerceIn(100, 900))
                    val fs = node.fontSize.coerceIn(10f, 96f)
                    val storyFlow = node.storyId?.let { storyFlows[it] }
                    if (node.storyId != null) {
                        // Phase G2: a text frame draws its slice of the story flow inside the box.
                        // The frame box is the (w, h) of the node; the story is separate from it.
                        val slice = storyFlow?.slices?.get(node.id)
                        val lineH = max(1f, fs * node.lineHeightMultiplier)
                        val storyTracking = com.example.inkstudio.engine.TypographyMath.effectiveLetterSpacingPx(fs, node.letterSpacingEm)
                        val frameCol = if (themeDark) Color(0x38FFFFFF) else Color(0x3813151A)
                        drawRoundRect(
                            color = frameCol.copy(alpha = frameCol.alpha * eval.opacity),
                            topLeft = Offset(0f, 0f),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(min(node.cornerRadius, 10f), min(node.cornerRadius, 10f)),
                            style = Stroke(1f)
                        )
                        val flowTop = slice?.topInset ?: 0f
                        slice?.lines?.forEachIndexed { index, rawLine ->
                            val line = com.example.inkstudio.engine.TypographyMath.applyTransform(rawLine, node.textTransform)
                            if (line.isNotEmpty()) {
                                val m = textMeasurer.measure(
                                    text = line,
                                    style = TextStyle(
                                        color = txtColor.copy(alpha = eval.opacity),
                                        fontSize = worldSp(fs, fontScale),
                                        fontWeight = fw,
                                        fontStyle = if (node.textItalic) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
                                        fontFamily = fam,
                                        fontSynthesis = FontSynthesis.Weight,
                                        letterSpacing = worldSp(storyTracking, fontScale),
                                        lineHeight = worldSp(lineH, fontScale)
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip
                                )
                                val lineW = m.size.width.toFloat()
                                // Phase G4: a wrapped line sits in its free gap beside the wrap shape.
                                val gapLeft = (slice?.lineLefts?.getOrNull(index) ?: 0f).coerceIn(0f, w)
                                val gapW = (slice?.lineWidths?.getOrNull(index) ?: w).coerceIn(0f, w - gapLeft)
                                val ax = gapLeft + when (node.textAlign.lowercase()) {
                                    "center" -> ((gapW - lineW) / 2f).coerceAtLeast(0f)
                                    "right" -> (gapW - lineW).coerceAtLeast(0f)
                                    else -> 0f
                                }
                                drawText(m, topLeft = Offset(ax, flowTop + index * lineH + fs * 0.95f - m.firstBaseline))
                            }
                        }
                        if (storyFlow != null && storyFlow.oversetFrameId == node.id) {
                            // Overset: the red plus sits on the last frame that holds the story.
                            val plus = Color(0xFFE5484D).copy(alpha = eval.opacity)
                            val px = w - 12f
                            val py = h - 12f
                            val arm = 6f
                            drawLine(plus, Offset(px - arm, py), Offset(px + arm, py), strokeWidth = 2.5f, cap = StrokeCap.Round)
                            drawLine(plus, Offset(px, py - arm), Offset(px, py + arm), strokeWidth = 2.5f, cap = StrokeCap.Round)
                        }
                    } else {
                    val rawText = (node.text ?: node.name).trim()
                    val rawInput = if (pageNumber > 0) com.example.inkstudio.data.MasterPages.resolveText(rawText, pageNumber) else rawText
                    val transformed = com.example.inkstudio.engine.TypographyMath.applyTransform(rawInput, node.textTransform)
                    val tracking = com.example.inkstudio.engine.TypographyMath.effectiveLetterSpacingPx(fs, node.letterSpacingEm)
                    val lineHeightPx = com.example.inkstudio.engine.TypographyMath.effectiveLineHeightPx(fs, node.lineHeightMultiplier)
                    val composeAlign = when (node.textAlign.lowercase()) {
                        "center" -> androidx.compose.ui.text.style.TextAlign.Center
                        "right" -> androidx.compose.ui.text.style.TextAlign.End
                        else -> androidx.compose.ui.text.style.TextAlign.Start
                    }
                    val measured = textMeasurer.measure(
                        text = transformed,
                        style = TextStyle(
                            color = txtColor.copy(alpha = eval.opacity),
                            fontSize = worldSp(fs, fontScale),
                            fontWeight = fw,
                            fontStyle = if (node.textItalic) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
                            fontFamily = fam,
                            fontSynthesis = FontSynthesis.Weight,
                            letterSpacing = worldSp(tracking, fontScale),
                            lineHeight = worldSp(lineHeightPx, fontScale),
                            textAlign = composeAlign
                        ),
                        overflow = TextOverflow.Clip,
                        constraints = Constraints(maxWidth = w.roundToInt().coerceAtLeast(1))
                    )
                    val boxW = w.coerceAtLeast(1f)
                    val alignOffsetX = when (node.textAlign.lowercase()) {
                        "center" -> ((boxW - measured.size.width) / 2f).coerceAtLeast(0f)
                        "right" -> (boxW - measured.size.width).coerceAtLeast(0f)
                        else -> 0f
                    }
                    // Phase D: text frames round as a clip (the glyphs stay text).
                    val textRadii = CornerMath.radiiOf(node)
                    if (textRadii.any) {
                        val clipPathRect = paths.textClipPath ?: VectorMath.buildComposePath(
                            CornerMath.roundRectAnchors(w, h, textRadii, node.cornerMode), closed = true, cornerRadius = 0f
                        )
                        clipPath(clipPathRect) {
                            drawText(measured, topLeft = Offset(alignOffsetX, fs * 0.95f - measured.firstBaseline))
                        }
                    } else {
                        drawText(measured, topLeft = Offset(alignOffsetX, fs * 0.95f - measured.firstBaseline))
                    }
                    }
                }
                NodeType.CARD -> {
                    // Web VectorCanvas card rules (title 17 world px Jakarta Bold, baseline
                    // y=34; subtitle 11.5 world px / 15.525 line-height at y=44; action
                    // 11 world px JetBrains Mono Bold baseline h-15; padX 18 for wide cards).
                    val fillHex = node.fill.solidHex.uppercase()
                    val isDarkCard = fillHex in setOf("#18181B", "#0F172A", "#111214", "#27272A", "#111827", "#13151A")
                    val isAmberOrBlue = fillHex in setOf("#F59E0B", "#EB631B", "#FF4D1A", "#1D4ED8", "#2563EB", "#3B82F6")
                    val isAmber = fillHex == "#F59E0B" || fillHex == "#EB631B"
                    val cardBg = if (solidColor != Color.Transparent) solidColor else Color(0xFFF4EFE6)
                    val titleColor = if (!node.textColorHex.isNullOrBlank()) parseHexColor(node.textColorHex, Color(0xFF18181B))
                        else parseHexColor(if (isAmber) "#111214" else if (isDarkCard || isAmberOrBlue) "#F4F4F5" else "#18181B")
                    val subColor = if (!node.textColorHex.isNullOrBlank()) parseHexColor(node.textColorHex, Color(0xFF52525B))
                        else parseHexColor(if (isDarkCard) "#D4D4D8" else "#52525B")
                    val actionColor = parseHexColor(if (isAmber) "#111214" else if (isAmberOrBlue) "#FFFFFF" else if (isDarkCard) "#F59E0B" else "#EB631B")
                    val eyebrowColor = parseHexColor(if (isDarkCard) "#F59E0B" else "#EB631B")
                    drawRoundRect(cardBg.copy(alpha = eval.opacity), size = Size(w, h), cornerRadius = CornerRadius(node.cornerRadius, node.cornerRadius))
                    if (strokeColor != Color.Transparent && node.strokeWidth > 0f) {
                        drawRoundRect(strokeColor.copy(alpha = eval.opacity), size = Size(w, h), cornerRadius = CornerRadius(node.cornerRadius, node.cornerRadius), style = Stroke(node.strokeWidth))
                    }
                    val hasSub = !node.cardSubtitle.isNullOrEmpty()
                    val hasEye = !node.cardEyebrow.isNullOrEmpty()
                    val isCompactButton = !hasSub && !hasEye && h <= 56f
                    val padX = if (w < 130f) 12f else 18f
                    val titleSize = if (isCompactButton) 12.5f else if (w < 130f) 18f else if (hasEye) 18f else 17f
                    node.cardEyebrow?.let { ey ->
                        val eyeSize = if (w < 130f) 8.5f else 9.5f
                        val res = textMeasurer.measure(
                            ey,
                            style = TextStyle(color = eyebrowColor.copy(alpha = eval.opacity), fontSize = worldSp(eyeSize, fontScale), fontFamily = CanvasMono, fontWeight = FontWeight.SemiBold, letterSpacing = worldSp(eyeSize * 0.08f, fontScale)),
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                        drawText(res, topLeft = Offset(padX, 23f - res.firstBaseline))
                    }
                    val titleText = node.cardTitle ?: "Card"
                    val titleY = if (hasEye) 48f else if (hasSub) 34f else h / 2f + 5f
                    val titleFam = if (isCompactButton) CanvasMono else CanvasJakarta
                    val titleTrack = if (isCompactButton) 0.06f * titleSize else -0.02f * titleSize
                    val titleRes = textMeasurer.measure(
                        titleText,
                        style = TextStyle(color = titleColor.copy(alpha = eval.opacity), fontSize = worldSp(titleSize, fontScale), fontWeight = FontWeight.Bold, fontFamily = titleFam, letterSpacing = worldSp(titleTrack, fontScale), fontSynthesis = FontSynthesis.Weight),
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                    drawText(titleRes, topLeft = Offset(padX, titleY - titleRes.firstBaseline))
                    node.cardSubtitle?.let { sub ->
                        if (sub.isNotEmpty()) {
                            val subX = padX
                            val subY = if (hasEye) 58f else 44f
                            val subW = max(40f, w - padX * 2f)
                            val subH = max(24f, h - (if (hasEye) 88f else 76f))
                            val lineH = 15.525f
                            val maxLines = floor(subH / lineH).toInt().coerceAtLeast(1)
                            val res = textMeasurer.measure(
                                sub,
                                style = TextStyle(color = subColor.copy(alpha = eval.opacity), fontSize = worldSp(11.5f, fontScale), lineHeight = worldSp(lineH, fontScale), fontFamily = CanvasJakarta, fontWeight = FontWeight.Normal, letterSpacing = worldSp(0.15f, fontScale)),
                                maxLines = maxLines,
                                overflow = TextOverflow.Clip,
                                constraints = Constraints(maxWidth = subW.roundToInt().coerceAtLeast(1))
                            )
                            drawText(res, topLeft = Offset(subX, subY))
                        }
                    }
                    node.cardAction?.let { rawAct ->
                        val act = rawAct.replace("->", "→")
                        val actSize = 11f
                        val res = textMeasurer.measure(
                            act,
                            style = TextStyle(color = actionColor.copy(alpha = eval.opacity), fontSize = worldSp(actSize, fontScale), fontWeight = FontWeight.Bold, fontFamily = CanvasMono, fontSynthesis = FontSynthesis.Weight),
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                        val actX = if (isCompactButton) w - padX - res.size.width else padX
                        val actY = if (isCompactButton) h / 2f + 4f else h - 15f
                        drawText(res, topLeft = Offset(actX, actY - res.firstBaseline))
                    }
                }
                NodeType.IMAGE -> {
                    drawRoundRect(
                        color = if (themeDark) Color(0xFF27272A) else Color(0xFFE4E4E7),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(node.cornerRadius, node.cornerRadius),
                        alpha = eval.opacity
                    )
                }
                NodeType.COMPONENT -> {
                    // Background plate on Canvas; interactive/styled block rendered in aligned overlay
                    drawRoundRect(
                        color = solidColor.copy(alpha = 0.14f * eval.opacity),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(node.cornerRadius, node.cornerRadius)
                    )
                }
            }

            }
            if (clipShape != null) clipPath(clipShape) { drawNodeBody() } else drawNodeBody()
            // Phase H2 item 17: grain and texture overlays sit above the node body, clipped to its shape.
            drawNodeFxOverlay(node, eval, w, h)

            if (MotionAtomType.ASCII_MATRIX in node.effects) {
                val res = textMeasurer.measure(":: ## // **", TextStyle(color = StudioColors.ThermalCyan.copy(alpha = 0.55f), fontSize = worldSp(10f, fontScale), fontFamily = FontFamily.Monospace))
                drawText(res, topLeft = Offset(8f, 8f))
            }
        }
        if (canvasCtx != null) {
            // Absolute node transform in the wrapper's state (translate, rotate
            // around the centre, scale around the centre). The wrapper's own
            // save/restore costs no native save; restore puts the parent
            // transform back and the node body draws under it unchanged.
            // Job 5: when a cache is given, the drawn transform is the cached
            // page placement times this node's local placement; the wrapper's
            // current transform is then the camera alone.
            val nodeLocal = com.example.inkstudio.engine.NodePlacement.local(eval, w, h)
            val local = if (placementCache != null && placementParentKey != null) {
                placementCache.placement(
                    com.example.inkstudio.engine.NodePlacement.nodeKey(node.id),
                    placementParentKey,
                    placementFrame,
                    com.example.inkstudio.engine.NodePlacement.nodeToken(eval, w, h)
                ) { nodeLocal }
            } else nodeLocal
            val parent = canvasCtx.transform
            canvasCtx.save()
            canvasCtx.setTransform(parent.concat(local))
            nodeBody()
            canvasCtx.restore()
        } else {
            withTransform({
                translate(left = nodeTransform.x, top = nodeTransform.y)
                rotate(degrees = nodeTransform.rotation, pivot = Offset(w / 2f, h / 2f))
                scale(scaleX = nodeTransform.scaleX, scaleY = nodeTransform.scaleY, pivot = Offset(w / 2f, h / 2f))
            }) {
                nodeBody()
            }
        }
    }

    private val fxTiles = com.example.inkstudio.engine.RenderCacheManager<ImageBitmap>()

    private fun fxTile(key: String, pixels: IntArray): ImageBitmap =
        fxTiles.getOrBuild(listOf(com.example.inkstudio.engine.EffectStep(key)), 0) {
            val bmp = android.graphics.Bitmap.createBitmap(LayerFx.TILE, LayerFx.TILE, android.graphics.Bitmap.Config.ARGB_8888)
            bmp.setPixels(pixels, 0, LayerFx.TILE, 0, 0, LayerFx.TILE, LayerFx.TILE)
            bmp.asImageBitmap()
        }

    /**
     * Phase H2 item 17: film grain and built-in texture overlay for any node drawn by this renderer.
     * Image nodes are skipped because their pixels already carry grain, texture and blur ([com.example.inkstudio.engine.PhotoFx.apply]).
     */
    fun DrawScope.drawNodeFxOverlay(node: SceneNode, eval: MotionEngine.EvaluatedTransform, w: Float, h: Float) {
        val fx = node.fx ?: return
        if (!fx.isActive || node.type == NodeType.IMAGE) return
        val radius = node.cornerRadius.coerceAtLeast(0f)
        val shape = Path().apply { addRoundRect(RoundRect(0f, 0f, w, h, CornerRadius(radius, radius))) }
        if (fx.grain > 0f) {
            val block = fx.grainSize.roundToInt().coerceIn(1, 8)
            val tile = fxTile("grain-$block", LayerFx.noisePixels(block))
            clipPath(shape) {
                drawRect(
                    brush = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated)),
                    alpha = (fx.grain / 100f).coerceIn(0f, 1f) * eval.opacity.coerceIn(0f, 1f),
                    topLeft = Offset.Zero,
                    size = Size(w, h),
                    blendMode = BlendMode.Overlay
                )
            }
        }
        val texture = fx.texture
        if (texture != null && fx.textureAmount > 0f) {
            val tile = fxTile("tex-$texture", LayerFx.texturePixels(texture))
            clipPath(shape) {
                drawRect(
                    brush = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated)),
                    alpha = (fx.textureAmount / 100f).coerceIn(0f, 1f) * eval.opacity.coerceIn(0f, 1f),
                    topLeft = Offset.Zero,
                    size = Size(w, h),
                    blendMode = toComposeBlendMode(fx.textureBlend)
                )
            }
        }
    }

    private fun strokeCapOf(name: String): StrokeCap = when (name.lowercase()) {
        "butt" -> StrokeCap.Butt
        "square" -> StrokeCap.Square
        else -> StrokeCap.Round
    }

    private fun strokeJoinOf(name: String): StrokeJoin = when (name.lowercase()) {
        "miter" -> StrokeJoin.Miter
        "bevel" -> StrokeJoin.Bevel
        else -> StrokeJoin.Round
    }

    private fun dashEffectOf(node: SceneNode): PathEffect? =
        if (node.dashOn > 0.1f) PathEffect.dashPathEffect(floatArrayOf(node.dashOn, max(0.1f, node.dashOff)), 0f) else null

    fun strokeStyleOf(node: SceneNode, width: Float): Stroke = Stroke(
        width = width,
        cap = strokeCapOf(node.strokeCap),
        join = strokeJoinOf(node.strokeJoin),
        pathEffect = dashEffectOf(node)
    )

    /** Builds the layer's clip mask in its local space (even-odd when the mask has holes). */
    fun buildClipPath(clip: com.example.inkstudio.model.NodeClip): Path {
        val path = Path()
        if (clip.anchors.size >= 2) path.addPath(VectorMath.buildComposePath(clip.anchors, closed = true))
        clip.extraContours.forEach { contour ->
            if (contour.size >= 2) path.addPath(VectorMath.buildComposePath(contour, closed = true))
        }
        if (clip.evenOdd || clip.extraContours.isNotEmpty()) path.fillType = PathFillType.EvenOdd
        return path
    }

    /** Draws a stroke with cap, join, dash and inside/outside/center alignment. */
    fun DrawScope.drawAlignedStroke(
        path: Path,
        color: Color,
        node: SceneNode,
        alpha: Float,
        blend: BlendMode = BlendMode.SrcOver,
        widthOverride: Float? = null,
        allowAlign: Boolean = true
    ) {
        val width = widthOverride ?: node.strokeWidth
        if (color == Color.Transparent || width <= 0f) return
        val paint = color.copy(alpha = color.alpha * alpha)
        val align = if (allowAlign) node.strokeAlign.lowercase() else "center"
        when (align) {
            "inside" -> clipPath(path) {
                drawPath(path, color = paint, style = strokeStyleOf(node, width * 2f), blendMode = blend)
            }
            "outside" -> clipPath(path, clipOp = ClipOp.Difference) {
                drawPath(path, color = paint, style = strokeStyleOf(node, width * 2f), blendMode = blend)
            }
            else -> drawPath(path, color = paint, style = strokeStyleOf(node, width), blendMode = blend)
        }
    }

    /**
     * Port of the web VectorCanvas.tsx selection chrome (lines 1306-1455):
     * corner brackets 6 px outside the box, centre crosshair, 24 px rotation
     * stem, polygon sides handle, and the direct-select bezier editor. The
     * accent follows the wheel palette (selAccent in the web file).
     */
    fun DrawScope.drawSelectionChrome(
        boxX: Float,
        boxY: Float,
        boxW: Float,
        boxH: Float,
        rotation: Float,
        activeTool: ToolId,
        zoom: Float,
        singleNode: SceneNode?,
        accent: Color = WheelChrome.GooSelection,
        isPlaying: Boolean = false,
        rotateKnobOffsetDp: Float = ROTATE_KNOB_OFFSET_DP
    ) {
        val w = max(2f, boxW)
        val h = max(2f, boxH)
        val z = max(0.05f, zoom)

        if (activeTool == ToolId.DIRECT_SELECT && singleNode != null) {
            val (anchors, _) = VectorMath.nodeToAnchors(singleNode)
            withTransform({
                translate(left = boxX + w / 2f, top = boxY + h / 2f)
                rotate(degrees = rotation, pivot = Offset.Zero)
                translate(left = -w / 2f, top = -h / 2f)
            }) {
                anchors.forEach { a ->
                    drawLine(WheelChrome.PolygonHandle, Offset(a.x, a.y), Offset(a.inX, a.inY), strokeWidth = 1.2f / z)
                    drawLine(WheelChrome.PolygonHandle, Offset(a.x, a.y), Offset(a.outX, a.outY), strokeWidth = 1.2f / z)
                    drawCircle(WheelChrome.PolygonHandle, radius = 6f / z, center = Offset(a.inX, a.inY))
                    drawCircle(WheelChrome.PolygonHandle, radius = 6f / z, center = Offset(a.outX, a.outY))
                    val half = 6f / z
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(a.x - half, a.y - half),
                        size = Size(half * 2f, half * 2f)
                    )
                    drawRect(
                        color = WheelChrome.AnchorStroke,
                        topLeft = Offset(a.x - half, a.y - half),
                        size = Size(half * 2f, half * 2f),
                        style = Stroke(1.8f / z)
                    )
                }
                if (singleNode.type == NodeType.POLYGON && !singleNode.anchorsModified) {
                    val pHandle = VectorMath.getPolygonSidesHandleLocal(singleNode)
                    drawCircle(WheelChrome.PolygonHandle, radius = 6.5f / z, center = Offset(pHandle.x, pHandle.y))
                    drawCircle(Color.White, radius = 6.5f / z, center = Offset(pHandle.x, pHandle.y), style = Stroke(2f / z))
                }
            }
            return
        }
        if (activeTool != ToolId.SELECT || isPlaying) return

        withTransform({
            translate(left = boxX + w / 2f, top = boxY + h / 2f)
            rotate(degrees = rotation, pivot = Offset.Zero)
            translate(left = -w / 2f, top = -h / 2f)
        }) {
            // Corner brackets: arm = clamp(min(w, h) * 0.22, 10, 24), 6 px outside the box.
            val arm = minOf(24f, maxOf(10f, minOf(w, h) * 0.22f)) / z
            val off = 6f / z
            val brackets = Path().apply {
                moveTo(-off + arm, -off); lineTo(-off, -off); lineTo(-off, -off + arm)
                moveTo(w + off - arm, -off); lineTo(w + off, -off); lineTo(w + off, -off + arm)
                moveTo(w + off - arm, h + off); lineTo(w + off, h + off); lineTo(w + off, h + off - arm)
                moveTo(-off + arm, h + off); lineTo(-off, h + off); lineTo(-off, h + off - arm)
            }
            drawPath(brackets, accent.copy(alpha = 0.3f), style = Stroke(width = 4f / z))
            drawPath(brackets, accent, style = Stroke(width = 1.5f / z))

            // Visible 12 dp corner handles inside the 48 dp touch targets.
            val cornerRadius = 6f / z
            val handleOff = 6f / z
            listOf(
                Offset(-handleOff, -handleOff),
                Offset(w + handleOff, -handleOff),
                Offset(w + handleOff, h + handleOff),
                Offset(-handleOff, h + handleOff)
            ).forEach { c ->
                drawCircle(Color.White, radius = cornerRadius, center = c)
                drawCircle(accent, radius = cornerRadius, center = c, style = Stroke(2f / z))
            }

            // Fine crosshair at the selection centre.
            val cross = accent.copy(alpha = 0.9f)
            drawLine(cross, Offset(w / 2f - 9f / z, h / 2f), Offset(w / 2f + 9f / z, h / 2f), strokeWidth = 1.2f / z)
            drawLine(cross, Offset(w / 2f, h / 2f - 9f / z), Offset(w / 2f, h / 2f + 9f / z), strokeWidth = 1.2f / z)
            drawCircle(cross, radius = 2f / z, center = Offset(w / 2f, h / 2f))

            if (singleNode != null) {
                // Rotation stem ends rotateKnobOffsetDp above the top edge (guard-aware).
                val rotOffset = rotateKnobOffsetDp / z
                val rotRadius = ROTATE_KNOB_VISUAL_RADIUS_DP / z
                drawLine(
                    color = accent.copy(alpha = 0.75f),
                    start = Offset(w / 2f, 0f),
                    end = Offset(w / 2f, -rotOffset),
                    strokeWidth = 1.2f / z
                )
                drawCircle(Color.White, radius = rotRadius, center = Offset(w / 2f, -rotOffset))
                drawCircle(accent, radius = rotRadius, center = Offset(w / 2f, -rotOffset), style = Stroke(2f / z))
                if (singleNode.type == NodeType.POLYGON && !singleNode.anchorsModified) {
                    val pHandle = VectorMath.getPolygonSidesHandleLocal(singleNode)
                    drawCircle(WheelChrome.PolygonHandle, radius = 6.5f / z, center = Offset(pHandle.x, pHandle.y))
                    drawCircle(Color.White, radius = 6.5f / z, center = Offset(pHandle.x, pHandle.y), style = Stroke(2f / z))
                }
            }
        }
    }

    /**
     * I5: block state visuals drawn over the board. Called in world space (after the viewport
     * transform), so sizes use [worldPerDp] (density / renderScale) to stay dp-sized on screen.
     *
     * - linked: lavender pill with a chain glyph at the top-right.
     * - wrapped: cream pill with a wrap glyph at the top-left.
     * - preflight: red dashed outline around the frame and a red alert pill at the top-right.
     */
    fun DrawScope.drawBlockStateVisuals(
        nodes: List<SceneNode>,
        artboardId: String,
        oversetIds: Set<String>,
        themeDark: Boolean,
        worldPerDp: Float
    ) {
        val u = max(0.01f, worldPerDp)
        val linkedBg = if (themeDark) Color(0xFFCBB6EE) else Color(0xFF6A4CC0)
        val linkedInk = if (themeDark) Color(0xFF0B0B0E) else Color(0xFFF7F4EC)
        val wrappedBg = if (themeDark) Color(0xFFF1EBDD) else Color(0xFF232128)
        val wrappedInk = if (themeDark) Color(0xFF0B0B0E) else Color(0xFFF7F4EC)
        val errorColor = if (themeDark) Color(0xFFFF9C8C) else Color(0xFFB3261E)
        val errorInk = if (themeDark) Color(0xFF2B0D0A) else Color.White
        val badgeW = 30f * u
        val badgeH = 20f * u
        val gap = 4f * u
        nodes.forEach { node ->
            if (!node.visible) return@forEach
            if (node.artboardId.ifBlank { artboardId } != artboardId) return@forEach
            val state = BlockStateVisual.of(node, overset = node.id in oversetIds)
            if (!state.any) return@forEach
            val x = node.x
            val y = node.y
            val w = max(2f, node.width)
            val h = max(2f, node.height)
            if (state.preflight) {
                val inset = 3f * u
                val radius = min(node.cornerRadius, 16f).coerceAtLeast(0f) + inset
                drawRoundRect(
                    color = errorColor,
                    topLeft = Offset(x - inset, y - inset),
                    size = Size(w + inset * 2f, h + inset * 2f),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(
                        width = 2f * u,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f * u, 5f * u), 0f)
                    )
                )
            }
            if (state.linked) {
                drawStateBadge(
                    left = x + w - gap - badgeW,
                    top = y + gap,
                    w = badgeW,
                    h = badgeH,
                    u = u,
                    bg = linkedBg,
                    ink = linkedInk,
                    glyph = StateBadgeGlyph.LINK
                )
            }
            if (state.preflight) {
                val slotX = x + w - gap - badgeW - (if (state.linked) badgeW + gap else 0f)
                drawStateBadge(
                    left = slotX,
                    top = y + gap,
                    w = badgeW,
                    h = badgeH,
                    u = u,
                    bg = errorColor,
                    ink = errorInk,
                    glyph = StateBadgeGlyph.ALERT
                )
            }
            if (state.wrapped) {
                drawStateBadge(
                    left = x + gap,
                    top = y + gap,
                    w = badgeW,
                    h = badgeH,
                    u = u,
                    bg = wrappedBg,
                    ink = wrappedInk,
                    glyph = StateBadgeGlyph.WRAP
                )
            }
        }
    }

    private enum class StateBadgeGlyph { LINK, WRAP, ALERT }

    private fun DrawScope.drawStateBadge(
        left: Float,
        top: Float,
        w: Float,
        h: Float,
        u: Float,
        bg: Color,
        ink: Color,
        glyph: StateBadgeGlyph
    ) {
        val r = h / 2f
        // Soft shadow so the badge reads over any block fill.
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.28f),
            topLeft = Offset(left, top + 1.5f * u),
            size = Size(w, h),
            cornerRadius = CornerRadius(r, r)
        )
        drawRoundRect(
            color = bg,
            topLeft = Offset(left, top),
            size = Size(w, h),
            cornerRadius = CornerRadius(r, r)
        )
        val cx = left + w / 2f
        val cy = top + h / 2f
        val stroke = 1.6f * u
        when (glyph) {
            StateBadgeGlyph.LINK -> {
                // Two interlocked rounded links, like a chain.
                val linkW = 7.5f * u
                val linkH = 5f * u
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(cx - 6.2f * u, cy - linkH / 2f),
                    size = Size(linkW, linkH),
                    cornerRadius = CornerRadius(linkH / 2f, linkH / 2f),
                    style = Stroke(stroke)
                )
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(cx - 1.3f * u, cy - linkH / 2f),
                    size = Size(linkW, linkH),
                    cornerRadius = CornerRadius(linkH / 2f, linkH / 2f),
                    style = Stroke(stroke)
                )
            }
            StateBadgeGlyph.WRAP -> {
                // Three text lines with a return arrow: text flowing around the shape.
                val l = cx - 6f * u
                val rr = cx + 4.2f * u
                drawLine(ink, Offset(l, cy - 3.6f * u), Offset(rr, cy - 3.6f * u), stroke, StrokeCap.Round)
                drawLine(ink, Offset(l, cy), Offset(rr, cy), stroke, StrokeCap.Round)
                drawLine(ink, Offset(l, cy + 3.6f * u), Offset(cx, cy + 3.6f * u), stroke, StrokeCap.Round)
                drawLine(ink, Offset(rr, cy + 3.6f * u), Offset(rr, cy + 1.0f * u), stroke, StrokeCap.Round)
                drawLine(ink, Offset(rr - 2.2f * u, cy + 2.0f * u), Offset(rr, cy), stroke, StrokeCap.Round)
                drawLine(ink, Offset(rr + 2.2f * u, cy + 2.0f * u), Offset(rr, cy), stroke, StrokeCap.Round)
            }
            StateBadgeGlyph.ALERT -> {
                drawLine(ink, Offset(cx, cy - 4.6f * u), Offset(cx, cy + 0.6f * u), 2.2f * u, StrokeCap.Round)
                drawCircle(ink, radius = 1.35f * u, center = Offset(cx, cy + 3.9f * u))
            }
        }
    }

    /** Phase D: small draggable corner dots on the single selected shape (48 dp touch targets). */
    fun DrawScope.drawCornerDots(node: SceneNode, zoom: Float, accent: Color, activeIndex: Int = -1) {
        val z = max(0.05f, zoom)
        val w = max(2f, node.width)
        val h = max(2f, node.height)
        val dots = CornerMath.cornerDots(w, h, z)
        withTransform({
            translate(left = node.x + w / 2f, top = node.y + h / 2f)
            rotate(degrees = node.rotation, pivot = Offset.Zero)
            translate(left = -w / 2f, top = -h / 2f)
        }) {
            val r = 5f / z
            dots.forEach { d ->
                drawCircle(Color.White.copy(alpha = 0.95f), radius = r, center = Offset(d.x, d.y))
                drawCircle(accent, radius = r, center = Offset(d.x, d.y), style = Stroke(2f / z))
                if (d.index == activeIndex) {
                    drawCircle(accent.copy(alpha = 0.8f), radius = r + 3f / z, center = Offset(d.x, d.y), style = Stroke(1.2f / z))
                }
            }
        }
    }

    /**
     * Web smart guides: #FF4D1A dashed 4/3, 1.2 px, 16 px overshoot, 10 px mono label.
     * Phase C follow-ups: one label per axis (the winning match only, in list order);
     * an equal-gap label sits above its bracket with a small gap and suppresses any
     * edge or centre label it would overlap.
     */
    fun DrawScope.drawSmartGuides(guides: List<SmartGuide>, zoom: Float, textMeasurer: TextMeasurer, fontScale: Float, themeDark: Boolean = true) {
        val z = zoom.coerceAtLeast(0.1f)
        val dashShort = PathEffect.dashPathEffect(floatArrayOf(4f / z, 3f / z))
        val dashLong = PathEffect.dashPathEffect(floatArrayOf(9f / z, 5f / z))
        val dotted = PathEffect.dashPathEffect(floatArrayOf(1.5f / z, 4f / z))
        val edgeColor = WheelChrome.PolygonHandle
        val centreColor = if (themeDark) Color(0xFF22D3EE) else Color(0xFF0E7490)
        val gapColor = if (themeDark) Color(0xFFFBBF24) else Color(0xFFB45309)
        val guideColor = if (themeDark) Color(0xFFF472B6) else Color(0xFFDB2777)
        val boardColor = if (themeDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
        fun angledOf(g: SmartGuide) = !g.x2.isNaN() && !g.y2.isNaN()
        // Axis key: 1 = vertical line, 2 = horizontal line, 3 = angled guide.
        fun axisOf(g: SmartGuide): Int = if (angledOf(g)) 3 else if (g.isVertical) 1 else 2
        fun isGapId(id: String) = id.startsWith("sg-gap") || id.startsWith("gap-")
        fun colorOf(id: String): Color = when {
            isGapId(id) || id.startsWith("sg-equal") -> gapColor
            id.startsWith("sg-centre") || id.startsWith("sg-grid") || id.startsWith("logo-snap") || id.startsWith("logo-catch") -> centreColor
            id.startsWith("sg-artboard") -> boardColor
            id.startsWith("sg-guide") -> guideColor
            else -> edgeColor
        }
        fun endsOf(g: SmartGuide): Pair<Offset, Offset> = if (angledOf(g)) {
            Offset(g.position, g.start) to Offset(g.x2, g.y2)
        } else if (g.isVertical) {
            Offset(g.position, g.start - 16f) to Offset(g.position, g.end + 16f)
        } else {
            Offset(g.start - 16f, g.position) to Offset(g.end + 16f, g.position)
        }
        val labelStyle = TextStyle(fontSize = worldSp(10f, fontScale), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
        fun textSize(text: String): Size {
            val m = textMeasurer.measure(AnnotatedString(text), labelStyle)
            return Size(m.size.width.toFloat(), m.size.height.toFloat())
        }
        val small = 5f / z

        // Label plan, drawn after the lines so labels stay on top.
        // 1. Equal-gap labels: the gap value of an equal match goes above its bracket.
        val gapLabelByAxis = HashMap<Int, String>()
        guides.forEach { g ->
            val lbl = g.label ?: return@forEach
            if (isGapId(g.id) && !gapLabelByAxis.containsKey(axisOf(g))) gapLabelByAxis[axisOf(g)] = lbl
        }
        val equalLabelByAxis = HashMap<Int, Pair<SmartGuide, String>>()
        guides.forEach { g ->
            if (g.id.startsWith("sg-equal")) {
                val axis = axisOf(g)
                val text = gapLabelByAxis[axis] ?: g.label
                if (text != null && !equalLabelByAxis.containsKey(axis)) equalLabelByAxis[axis] = g to text
            }
        }
        // 2. One label per axis: the first label-carrying guide on it (the winning match).
        val winnerByAxis = HashMap<Int, SmartGuide>()
        guides.forEach { g ->
            if (g.label == null) return@forEach
            val axis = axisOf(g)
            // The gap value of an equal match is already shown above its bracket.
            if (equalLabelByAxis.containsKey(axis) && isGapId(g.id)) return@forEach
            if (!winnerByAxis.containsKey(axis)) winnerByAxis[axis] = g
        }
        val labels = ArrayList<Triple<String, Offset, Color>>()
        val equalRects = ArrayList<Rect>()
        equalLabelByAxis.values.forEach { (bracket, text) ->
            val (p1, p2) = endsOf(bracket)
            val size = textSize(text)
            val topLeft = if (bracket.isVertical) {
                // Above the top end of a vertical bracket, just to its right.
                Offset(p1.x + small, min(p1.y, p2.y) - small - size.height)
            } else {
                // Centred above a horizontal bracket.
                Offset((p1.x + p2.x) / 2f - size.width / 2f, p1.y - small - size.height)
            }
            labels += Triple(text, topLeft, gapColor)
            equalRects += Rect(topLeft, Size(size.width, size.height))
        }
        winnerByAxis.values.forEach { g ->
            val lbl = g.label ?: return@forEach
            val (p1, p2) = endsOf(g)
            val size = textSize(lbl)
            val topLeft = Offset((p1.x + p2.x) / 2f + 4f / z, (p1.y + p2.y) / 2f + 4f / z)
            // Suppress an edge or centre label the equal-gap label would overlap.
            if (equalRects.any { it.overlaps(Rect(topLeft, size)) }) return@forEach
            labels += Triple(lbl, topLeft, colorOf(g.id))
        }

        guides.forEach { g ->
            // Phase C: the id prefix picks the line style so match types read at a glance.
            val id = g.id
            val angled = angledOf(g)
            val isGap = isGapId(id)
            val isEqual = id.startsWith("sg-equal")
            val isCentre = id.startsWith("sg-centre")
            val isGrid = id.startsWith("sg-grid") || id.startsWith("logo-snap") || id.startsWith("logo-catch")
            val isArtboard = id.startsWith("sg-artboard")
            val isGuide = id.startsWith("sg-guide")
            val color = colorOf(id)
            val effect = when {
                isGap -> null
                isEqual -> dashLong
                isCentre -> dashLong
                isGrid -> dotted
                isGuide -> dashShort
                isArtboard -> null
                else -> dashShort
            }
            val stroke = (if (isGap || isEqual) 1.9f else 1.2f) / z
            val (p1, p2) = endsOf(g)
            drawLine(
                color = color,
                start = p1,
                end = p2,
                strokeWidth = stroke,
                pathEffect = effect
            )
            // Gap and equal-spacing brackets get end ticks.
            if ((isGap || isEqual) && !angled) {
                val tick = 7f / z
                if (g.isVertical) {
                    drawLine(color, Offset(g.position - tick, g.start), Offset(g.position + tick, g.start), strokeWidth = stroke)
                    drawLine(color, Offset(g.position - tick, g.end), Offset(g.position + tick, g.end), strokeWidth = stroke)
                } else {
                    drawLine(color, Offset(g.start, g.position - tick), Offset(g.start, g.position + tick), strokeWidth = stroke)
                    drawLine(color, Offset(g.end, g.position - tick), Offset(g.end, g.position + tick), strokeWidth = stroke)
                }
            }
        }
        labels.forEach { (text, topLeft, color) ->
            // Explicit size: a label near or past the canvas edge must not derive negative
            // layout constraints from (canvas size - topLeft), which crashes the draw pass.
            drawText(
                textMeasurer = textMeasurer,
                text = text,
                topLeft = topLeft,
                style = labelStyle.copy(color = color),
                size = textSize(text)
            )
        }
    }

    /** Parametric layout grids on an artboard: column/row tints plus hairline guides. */
    fun DrawScope.drawLayoutGrids(artboard: Artboard, zoom: Float) {
        if (artboard.layoutGrids.isEmpty()) return
        val z = zoom.coerceAtLeast(0.1f)
        for (grid in artboard.layoutGrids) {
            if (!grid.visible) continue
            val alpha = grid.opacity.coerceIn(0f, 1f)
            if (alpha <= 0.01f) continue
            val geo = LayoutGridMath.geometry(artboard.width, artboard.height, grid)
            if (geo.isEmpty) continue
            val base = parseHexColor(grid.colorHex)
            if (grid.type != LayoutGridType.BASELINE) {
                val fill = base.copy(alpha = 0.10f * alpha)
                geo.columns.forEach { c ->
                    geo.rows.forEach { r ->
                        drawRect(
                            color = fill,
                            topLeft = Offset(artboard.x + c.start, artboard.y + r.start),
                            size = Size(c.end - c.start, r.end - r.start)
                        )
                    }
                }
            }
            val lineColor = base.copy(alpha = 0.75f * alpha)
            val spanTop = artboard.y + (geo.rows.minOfOrNull { it.start } ?: 0f)
            val spanBottom = artboard.y + (geo.rows.maxOfOrNull { it.end } ?: artboard.height)
            geo.verticalLines.forEach { x ->
                drawLine(
                    color = lineColor,
                    start = Offset(artboard.x + x, spanTop),
                    end = Offset(artboard.x + x, spanBottom),
                    strokeWidth = 1f / z
                )
            }
            val spanLeft = artboard.x + (geo.columns.minOfOrNull { it.start } ?: 0f)
            val spanRight = artboard.x + (geo.columns.maxOfOrNull { it.end } ?: artboard.width)
            geo.horizontalLines.forEach { y ->
                drawLine(
                    color = lineColor,
                    start = Offset(spanLeft, artboard.y + y),
                    end = Offset(spanRight, artboard.y + y),
                    strokeWidth = 1f / z
                )
            }
        }
    }

    /** User-pinned ruler guides: teal dashed hairlines spanning the artboard. */
    fun DrawScope.drawPinnedGuides(
        artboard: Artboard,
        zoom: Float,
        textMeasurer: TextMeasurer,
        fontScale: Float
    ) {
        if (artboard.pinnedGuides.isEmpty()) return
        val guideColor = Color(0xFF06B6D4)
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f / zoom, 4f / zoom))
        val z = zoom.coerceAtLeast(0.1f)
        artboard.pinnedGuides.forEach { pg ->
            val p1 = if (pg.isVertical) {
                Offset(artboard.x + pg.position, artboard.y - 14f / z)
            } else {
                Offset(artboard.x - 14f / z, artboard.y + pg.position)
            }
            val p2 = if (pg.isVertical) {
                Offset(artboard.x + pg.position, artboard.y + artboard.height + 14f / z)
            } else {
                Offset(artboard.x + artboard.width + 14f / z, artboard.y + pg.position)
            }
            drawLine(
                color = guideColor.copy(alpha = 0.88f),
                start = p1,
                end = p2,
                strokeWidth = 1.25f / z,
                pathEffect = dash
            )
            val labelText = "${pg.position.toInt()}"
            val labelOffset = if (pg.isVertical) {
                Offset(artboard.x + pg.position + 4f / z, artboard.y + 4f / z)
            } else {
                Offset(artboard.x + 4f / z, artboard.y + pg.position + 4f / z)
            }
            drawText(
                textMeasurer = textMeasurer,
                text = labelText,
                topLeft = labelOffset,
                style = TextStyle(
                    color = guideColor,
                    fontSize = worldSp(8.5f, fontScale),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }

    /** Live distance measurements shown while moving a single selected layer. */
    fun DrawScope.drawSpacingMeasurements(
        measurements: List<com.example.inkstudio.engine.LayoutMath.SpacingMeasurement>,
        zoom: Float,
        textMeasurer: TextMeasurer,
        fontScale: Float
    ) {
        if (measurements.isEmpty()) return
        val z = zoom.coerceAtLeast(0.1f)
        val lineColor = Color(0xFFEC4899)
        val boardColor = Color(0xFF8B5CF6)
        val tick = 4f / z

        measurements.forEach { m ->
            val color = if (m.toArtboard) boardColor else lineColor
            val start = if (m.isHorizontal) Offset(m.start, m.crossPos) else Offset(m.crossPos, m.start)
            val end = if (m.isHorizontal) Offset(m.end, m.crossPos) else Offset(m.crossPos, m.end)
            drawLine(
                color = color.copy(alpha = 0.9f),
                start = start,
                end = end,
                strokeWidth = 1.2f / z
            )
            if (m.isHorizontal) {
                drawLine(color, Offset(m.start, m.crossPos - tick), Offset(m.start, m.crossPos + tick), strokeWidth = 1.1f / z)
                drawLine(color, Offset(m.end, m.crossPos - tick), Offset(m.end, m.crossPos + tick), strokeWidth = 1.1f / z)
            } else {
                drawLine(color, Offset(m.crossPos - tick, m.start), Offset(m.crossPos + tick, m.start), strokeWidth = 1.1f / z)
                drawLine(color, Offset(m.crossPos - tick, m.end), Offset(m.crossPos + tick, m.end), strokeWidth = 1.1f / z)
            }
            val measured = textMeasurer.measure(
                AnnotatedString(m.label),
                TextStyle(
                    color = Color.White,
                    fontSize = worldSp(8.5f, fontScale),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            )
            val padX = 3.5f / z
            val padY = 1.5f / z
            val midX = (start.x + end.x) / 2f
            val midY = (start.y + end.y) / 2f
            val pillW = measured.size.width / z + padX * 2f
            val pillH = measured.size.height / z + padY * 2f
            val pillLeft = midX - pillW / 2f
            val pillTop = midY - pillH / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(pillLeft, pillTop),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(3f / z, 3f / z)
            )
            // Draw the label from the layout measured above. Calling drawText(text = ...)
            // here re-measures with an implicit width of (canvas - topLeft.x), which is
            // negative when the pill sits at the left/top edge and crashes the draw pass.
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(pillLeft + padX, pillTop + padY)
            )
        }
    }

    private fun worldSp(worldSize: Float, fontScale: Float) = (worldSize / fontScale.coerceAtLeast(0.1f)).sp

    /** Web pen preview: #2563EB path, #FF4D1A handles, first anchor filled #FF4D1A. */
    fun DrawScope.drawPenDraftOverlay(anchors: List<PathAnchor>, zoom: Float) {
        if (anchors.isEmpty()) return
        val path = VectorMath.buildComposePath(anchors, closed = false)
        drawPath(path, color = WheelChrome.AnchorStroke, style = Stroke(width = 2f / zoom, cap = StrokeCap.Round))
        anchors.forEachIndexed { i, a ->
            drawLine(WheelChrome.PolygonHandle, Offset(a.inX, a.inY), Offset(a.outX, a.outY), strokeWidth = 1f / zoom)
            drawCircle(WheelChrome.PolygonHandle, radius = 3f / zoom, center = Offset(a.inX, a.inY))
            drawCircle(WheelChrome.PolygonHandle, radius = 3f / zoom, center = Offset(a.outX, a.outY))
            val radius = if (i == 0) 6f / zoom else 4.5f / zoom
            drawCircle(
                color = if (i == 0) WheelChrome.PolygonHandle else Color.White,
                radius = radius,
                center = Offset(a.x, a.y)
            )
            drawCircle(
                color = WheelChrome.AnchorStroke,
                radius = radius,
                center = Offset(a.x, a.y),
                style = Stroke(1.8f / zoom)
            )
        }
    }
}
