package com.example.inkstudio.ui.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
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
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.GridMode
import com.example.inkstudio.model.MotionAtomType
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SmartGuide
import com.example.inkstudio.model.ToolId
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

// The bundled Jakarta/Mono files are static Regular (weight 400). Web browsers
// fake-bold them for 600/700; a single-weight family lets Compose do the same
// synthesis on canvas text instead of matching a fake Bold entry to Regular.
private val CanvasJakarta = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
private val CanvasMono = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))

object CanvasRenderer {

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
        gridSize: Float = 8f
    ) {
        if (gridMode == GridMode.NONE) return
        val zoomFactor = when {
            viewport.zoom < 0.5f -> 4f
            viewport.zoom < 1.2f -> 2f
            else -> 1f
        }
        val spacingWorld = gridSize.coerceIn(1f, 256f) * zoomFactor
        val step = spacingWorld * viewport.zoom
        if (step < 5f) return

        val dotColor = if (themeDark) Color(0x38FFFFFF) else Color(0x3213151A)
        val lineColor = if (themeDark) Color(0x16FFFFFF) else Color(0x1613151A)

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
        val borderColor = if (themeDark) Color(0x33FFFFFF) else Color(0x3313151A)
        val bgColor = if (artboard.backgroundHex.equals("transparent", true)) {
            if (themeDark) Color(0xFF141417).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.82f)
        } else {
            parseHexColor(artboard.backgroundHex)
        }
        drawRoundRect(
            color = bgColor,
            topLeft = Offset(artboard.x, artboard.y),
            size = Size(artboard.width, artboard.height),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(artboard.x, artboard.y),
            size = Size(artboard.width, artboard.height),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(width = 1.5f)
        )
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
        drawText(labelLayout, topLeft = Offset(artboard.x, artboard.y - 20f))
    }

    fun DrawScope.drawSceneNode(
        node: SceneNode,
        eval: MotionEngine.EvaluatedTransform,
        textMeasurer: TextMeasurer,
        themeDark: Boolean,
        fontScale: Float,
        htmlPreview: ImageBitmap? = null
    ) {
        if (!node.visible) return
        val w = max(2f, node.width)
        val h = max(2f, node.height)
        val cx = eval.x + w / 2f
        val cy = eval.y + h / 2f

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
        }
        val solidColor = parseHexColor(node.fill.solidHex, StudioColors.PrimaryOrange)
        val strokeColor = parseHexColor(node.strokeHex, Color.Transparent)
        val blend = toComposeBlendMode(node.blendMode)

        withTransform({
            translate(left = eval.x, top = eval.y)
            rotate(degrees = eval.rotation, pivot = Offset(w / 2f, h / 2f))
            scale(scaleX = eval.scaleX, scaleY = eval.scaleY, pivot = Offset(w / 2f, h / 2f))
        }) {
            if (node.shadowBlur > 0f) {
                val shadowBase = parseHexColor(node.shadowColorHex, Color.Black)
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

            if (!node.htmlBlockId.isNullOrBlank()) {
                // Real block nodes: cached picture while the board moves; live WebView when resting.
                // Separate pieces are rendered ONLY by their clipped live WebView; drawing the
                // source block's cached picture under each atom rect would duplicate the block
                // and smear its text across every piece.
                if (node.pieceClip == null) {
                    val corner = CornerRadius(node.cornerRadius, node.cornerRadius)
                    drawRoundRect(Color.White.copy(alpha = eval.opacity), size = Size(w, h), cornerRadius = corner)
                    if (htmlPreview != null) {
                        val clip = Path().apply { addRoundRect(RoundRect(0f, 0f, w, h, corner)) }
                        clipPath(clip) {
                            val s = min(w / htmlPreview.width, h / htmlPreview.height)
                            val dw = htmlPreview.width * s
                            val dh = htmlPreview.height * s
                            drawImage(
                                image = htmlPreview,
                                dstOffset = IntOffset(((w - dw) / 2f).roundToInt(), ((h - dh) / 2f).roundToInt()),
                                dstSize = IntSize(dw.roundToInt(), dh.roundToInt()),
                                alpha = eval.opacity,
                                filterQuality = FilterQuality.Medium
                            )
                        }
                    } else {
                        drawRoundRect(Color(0xFFF4F1EA).copy(alpha = eval.opacity), size = Size(w, h), cornerRadius = corner)
                    }
                    if (strokeColor != Color.Transparent && node.strokeWidth > 0f) {
                        drawRoundRect(strokeColor.copy(alpha = eval.opacity), size = Size(w, h), cornerRadius = corner, style = Stroke(node.strokeWidth))
                    }
                }
            } else when (node.type) {
                NodeType.RECT -> {
                    if (solidColor != Color.Transparent) {
                        if (fillBrush != null) {
                            drawRoundRect(fillBrush, size = Size(w, h), cornerRadius = CornerRadius(node.cornerRadius, node.cornerRadius), alpha = eval.opacity, blendMode = blend)
                        } else {
                            drawRoundRect(solidColor.copy(alpha = solidColor.alpha * eval.opacity), size = Size(w, h), cornerRadius = CornerRadius(node.cornerRadius, node.cornerRadius), blendMode = blend)
                        }
                    }
                    if (strokeColor != Color.Transparent && node.strokeWidth > 0f) {
                        drawRoundRect(strokeColor.copy(alpha = eval.opacity), size = Size(w, h), cornerRadius = CornerRadius(node.cornerRadius, node.cornerRadius), style = Stroke(node.strokeWidth))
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
                        drawOval(strokeColor.copy(alpha = eval.opacity), size = Size(w, h), style = Stroke(node.strokeWidth))
                    }
                }
                NodeType.LINE -> {
                    val lineStroke = if (strokeColor != Color.Transparent) strokeColor else solidColor
                    val sw = if (node.strokeWidth > 0f) node.strokeWidth else 3f
                    drawLine(
                        color = lineStroke.copy(alpha = eval.opacity),
                        start = Offset(0f, h / 2f),
                        end = Offset(w, h / 2f),
                        strokeWidth = sw,
                        cap = StrokeCap.Round
                    )
                }
                NodeType.POLYGON, NodeType.STAR, NodeType.PATH, NodeType.BLOB -> {
                    val (anchors, closed) = if (!eval.anchors.isNullOrEmpty()) {
                        eval.anchors to node.closed
                    } else {
                        VectorMath.nodeToAnchors(node.copy(width = w, height = h))
                    }
                    val path = VectorMath.buildComposePath(anchors, closed, node.cornerRadius)
                    if (closed && solidColor != Color.Transparent) {
                        if (fillBrush != null) {
                            drawPath(path, brush = fillBrush, alpha = eval.opacity, blendMode = blend)
                        } else {
                            drawPath(path, color = solidColor.copy(alpha = solidColor.alpha * eval.opacity), blendMode = blend)
                        }
                    }
                    if ((strokeColor != Color.Transparent && node.strokeWidth > 0f) || !closed) {
                        val sCol = if (strokeColor != Color.Transparent) strokeColor else solidColor
                        drawPath(
                            path = path,
                            color = sCol.copy(alpha = eval.opacity),
                            style = Stroke(width = max(1.5f, node.strokeWidth), cap = StrokeCap.Round)
                        )
                    }
                }
                NodeType.TEXT -> {
                    // Web VectorCanvas text: Plus Jakarta Sans (or Mono), SVG whitespace
                    // collapse, web tracking (0.08em small / -0.025em large), baseline y=fs*0.95.
                    val txtColor = if (node.textColorHex.isNullOrBlank()) solidColor else parseHexColor(node.textColorHex, solidColor)
                    val fam = when (node.fontFamily) {
                        "Serif" -> FontFamily.Serif
                        "Mono", "Monospace" -> CanvasMono
                        "Cursive" -> FontFamily.Cursive
                        else -> CanvasJakarta
                    }
                    val fw = if (node.fontWeight >= 700) FontWeight.Bold else if (node.fontWeight >= 600) FontWeight.SemiBold else if (node.fontWeight >= 500) FontWeight.Medium else FontWeight.Normal
                    val fs = node.fontSize.coerceIn(10f, 96f)
                    val raw = (node.text ?: node.name).replace(Regex("\\s+"), " ").trim()
                    val tracking = if (fs < 16f) fs * 0.08f else -fs * 0.025f
                    val measured = textMeasurer.measure(
                        text = raw,
                        style = TextStyle(
                            color = txtColor.copy(alpha = eval.opacity),
                            fontSize = worldSp(fs, fontScale),
                            fontWeight = fw,
                            fontFamily = fam,
                            letterSpacing = worldSp(tracking, fontScale)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        constraints = Constraints(maxWidth = w.roundToInt().coerceAtLeast(1))
                    )
                    drawText(measured, topLeft = Offset(0f, fs * 0.95f - measured.firstBaseline))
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

            if (MotionAtomType.ASCII_MATRIX in node.effects) {
                val res = textMeasurer.measure(":: ## // **", TextStyle(color = StudioColors.ThermalCyan.copy(alpha = 0.55f), fontSize = worldSp(10f, fontScale), fontFamily = FontFamily.Monospace))
                drawText(res, topLeft = Offset(8f, 8f))
            }
        }
    }

    /**
     * Port of the web selection chrome: one box for the whole selection, handles
     * only for a single selection, and 24 dp rotation stem (22 dp hit radius).
     * The zoom argument is viewport.zoom so sizes stay constant on screen.
     */
    fun DrawScope.drawSelectionChrome(
        boxX: Float,
        boxY: Float,
        boxW: Float,
        boxH: Float,
        rotation: Float,
        activeTool: ToolId,
        zoom: Float,
        singleNode: SceneNode?
    ) {
        val w = max(2f, boxW)
        val h = max(2f, boxH)
        val z = max(0.05f, zoom)
        val accent = StudioColors.PrimaryOrange

        withTransform({
            translate(left = boxX + w / 2f, top = boxY + h / 2f)
            rotate(degrees = rotation, pivot = Offset.Zero)
            translate(left = -w / 2f, top = -h / 2f)
        }) {
            drawRect(
                color = accent,
                size = Size(w, h),
                style = Stroke(width = 1.6f / z)
            )

            if (activeTool == ToolId.DIRECT_SELECT && singleNode != null) {
                val (anchors, _) = VectorMath.nodeToAnchors(singleNode)
                anchors.forEach { a ->
                    drawLine(
                        StudioColors.ThermalGold.copy(alpha = 0.8f),
                        Offset(a.x, a.y),
                        Offset(a.inX, a.inY),
                        strokeWidth = 1.2f / z
                    )
                    drawLine(
                        StudioColors.ThermalGold.copy(alpha = 0.8f),
                        Offset(a.x, a.y),
                        Offset(a.outX, a.outY),
                        strokeWidth = 1.2f / z
                    )
                    drawCircle(StudioColors.ThermalGold, radius = 3.5f / z, center = Offset(a.inX, a.inY))
                    drawCircle(StudioColors.ThermalGold, radius = 3.5f / z, center = Offset(a.outX, a.outY))
                    val half = 4.5f / z
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(a.x - half, a.y - half),
                        size = Size(half * 2f, half * 2f)
                    )
                    drawRect(
                        color = accent,
                        topLeft = Offset(a.x - half, a.y - half),
                        size = Size(half * 2f, half * 2f),
                        style = Stroke(1.5f / z)
                    )
                }
                if (singleNode.type == NodeType.POLYGON && !singleNode.anchorsModified) {
                    val pHandle = VectorMath.getPolygonSidesHandleLocal(singleNode)
                    drawCircle(
                        color = StudioColors.ThermalGold,
                        radius = 4.5f / z,
                        center = Offset(pHandle.x, pHandle.y)
                    )
                }
            } else if (activeTool == ToolId.SELECT && singleNode != null) {
                val handleSize = 10f / z
                // 4 corner resize handles at the node corners (22 dp hit radius).
                listOf(
                    Offset(0f, 0f),
                    Offset(w, 0f),
                    Offset(w, h),
                    Offset(0f, h)
                ).forEach { pt ->
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(pt.x - handleSize * 0.5f, pt.y - handleSize * 0.5f),
                        size = Size(handleSize, handleSize)
                    )
                    drawRect(
                        color = accent,
                        topLeft = Offset(pt.x - handleSize * 0.5f, pt.y - handleSize * 0.5f),
                        size = Size(handleSize, handleSize),
                        style = Stroke(1.4f / z)
                    )
                }
                // Rotation stem ends 24 dp above the top edge, like the web handle.
                val rotHandleOffset = 24f / z
                drawLine(
                    color = accent,
                    start = Offset(w / 2f, 0f),
                    end = Offset(w / 2f, -rotHandleOffset),
                    strokeWidth = 1.4f / z
                )
                drawCircle(
                    color = accent,
                    radius = 4.5f / z,
                    center = Offset(w / 2f, -rotHandleOffset)
                )
                drawCircle(
                    color = Color.White,
                    radius = 2f / z,
                    center = Offset(w / 2f, -rotHandleOffset)
                )
                if (singleNode.type == NodeType.POLYGON && !singleNode.anchorsModified) {
                    val pHandle = VectorMath.getPolygonSidesHandleLocal(singleNode)
                    drawCircle(
                        color = StudioColors.ThermalGold,
                        radius = 4.5f / z,
                        center = Offset(pHandle.x, pHandle.y)
                    )
                }
            }
        }
    }

    fun DrawScope.drawSmartGuides(guides: List<SmartGuide>, zoom: Float, textMeasurer: TextMeasurer, fontScale: Float) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f / zoom, 4f / zoom))
        guides.forEach { g ->
            val p1 = if (g.isVertical) Offset(g.position, g.start) else Offset(g.start, g.position)
            val p2 = if (g.isVertical) Offset(g.position, g.end) else Offset(g.end, g.position)
            drawLine(
                color = StudioColors.SmartGuidePink,
                start = p1,
                end = p2,
                strokeWidth = 1.3f / zoom,
                pathEffect = dash
            )
            g.label?.let { lbl ->
                drawText(
                    textMeasurer = textMeasurer,
                    text = lbl,
                    topLeft = Offset((p1.x + p2.x) / 2f + 4f / zoom, (p1.y + p2.y) / 2f + 4f / zoom),
                    style = TextStyle(color = StudioColors.SmartGuidePink, fontSize = worldSp(10f, fontScale), fontFamily = FontFamily.Monospace)
                )
            }
        }
    }

    private fun worldSp(worldSize: Float, fontScale: Float) = (worldSize / fontScale.coerceAtLeast(0.1f)).sp

    fun DrawScope.drawPenDraftOverlay(anchors: List<PathAnchor>, zoom: Float) {
        if (anchors.isEmpty()) return
        val path = VectorMath.buildComposePath(anchors, closed = false)
        drawPath(path, color = StudioColors.PrimaryOrange, style = Stroke(width = 2.4f / zoom, cap = StrokeCap.Round))
        anchors.forEachIndexed { i, a ->
            drawLine(StudioColors.ThermalCyan, Offset(a.x, a.y), Offset(a.inX, a.inY), strokeWidth = 1.2f / zoom)
            drawLine(StudioColors.ThermalCyan, Offset(a.x, a.y), Offset(a.outX, a.outY), strokeWidth = 1.2f / zoom)
            val radius = if (i == 0 && anchors.size >= 3) 8f / zoom else 5.5f / zoom
            drawCircle(
                color = if (i == 0) StudioColors.ThermalGold else Color.White,
                radius = radius,
                center = Offset(a.x, a.y)
            )
            drawCircle(
                color = StudioColors.PrimaryOrange,
                radius = radius,
                center = Offset(a.x, a.y),
                style = Stroke(1.5f / zoom)
            )
        }
    }
}
