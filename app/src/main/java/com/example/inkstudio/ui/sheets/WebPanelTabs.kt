package com.example.inkstudio.ui.sheets

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as CanvasSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.inkstudio.data.BenchoProp
import com.example.inkstudio.data.BenchoSettings
import com.example.inkstudio.data.BenchoSwatch
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.GradientStop
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.ParagraphStyle
import com.example.inkstudio.model.CharacterStyle
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.studio.WebIcons
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/* Web panel colours: dark tokens plus the mockup's light tokens. */
internal object PC {
    @Volatile var dark: Boolean = true
    val bg: Color get() = if (dark) Color(0xFF0A0A0C) else Color(0xFFEFECE4)
    val ink: Color get() = if (dark) Color(0xFFF2EEE6) else Color(0xFF121211)       // --ns-ink
    val textInk: Color get() = if (dark) Color(0xFFF1F1F2) else Color(0xFF121211)   // text-ink
    val ink2: Color get() = if (dark) Color(0xFFD3D3D6) else Color(0xFF3F3B36)
    val textMuted: Color get() = if (dark) Color(0xFFA4A4A8) else Color(0xFF726E67)
    val muted: Color get() = if (dark) Color(0xFF8E8A93) else Color(0xFF6B675F)     // --ns-muted (>= 4.5:1)
    val line: Color get() = if (dark) Color(0x21F2EEE6) else Color(0x24121211)      // --ns-line
    val lineStrong: Color get() = if (dark) Color(0x2EFFFFFF) else Color(0x3D121211)
    val tailLine: Color get() = if (dark) Color(0x1AFFFFFF) else Color(0x24121211)
    val card: Color get() = if (dark) Color(0x0BF2EEE6) else Color(0x80FFFFFF)      // --ns-card
    val surface: Color get() = if (dark) Color(0xFF17181B) else Color(0xFFFFFFFF)
    val surface2: Color get() = if (dark) Color(0xFF1E2024) else Color(0xFFF3F3F3)
    val accent: Color get() = if (dark) Color(0xFFC9A6E8) else Color(0xFFB583CE)
    val cobalt: Color get() = if (dark) Color(0xFF3466E8) else Color(0xFF2457D6)
    val cobaltInk: Color get() = if (dark) Color(0xFFF7F4FF) else Color(0xFFF7F4FF)
    val bench: Color get() = if (dark) Color(0xFFF7F5EF) else Color(0xFFFFFFFF)
}

internal fun setWebPanelTabsDark(dark: Boolean) {
    PC.dark = dark
}

private fun hexArgb(hex: String, fallback: Color = Color.Transparent): Color =
    colorFromHex(hex, fallback)

/* ============================================================== SHAPES */

internal data class ShapeItem(val id: String, val label: String)

internal val WEB_SHAPES = listOf(
    ShapeItem("rect", "Rectangle"),
    ShapeItem("polygon", "Polygon"),
    ShapeItem("ellipse", "Ellipse"),
    ShapeItem("star", "Star"),
    ShapeItem("line", "Line"),
    ShapeItem("blob", "Organic Blob")
)

/** Live parameters a shape is inserted with (Stage 8, mockup 29 Adjust card). */
internal data class ShapeParams(
    val cornerRadius: Float,
    val sides: Int,
    val pointsCount: Int,
    val innerRadius: Float,
    val rotation: Float
)

internal fun shapeParamsFor(
    corner: Float,
    sides: Int,
    points: Int,
    innerPercent: Float,
    rotation: Float
): ShapeParams = ShapeParams(
    cornerRadius = corner.coerceIn(0f, 40f),
    sides = sides.coerceIn(3, 24),
    pointsCount = points.coerceIn(3, 12),
    innerRadius = innerPercent.coerceIn(15f, 90f) / 100f,
    rotation = ((rotation % 360f) + 360f) % 360f
)

internal fun filterWebShapes(query: String, all: List<ShapeItem> = WEB_SHAPES): List<ShapeItem> {
    val q = query.trim()
    return if (q.isEmpty()) all else all.filter { it.label.contains(q, ignoreCase = true) }
}

@Composable
internal fun WebShapesTab(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    var pickedId by remember { mutableStateOf("star") }
    var query by remember { mutableStateOf("") }
    var corner by remember { mutableStateOf(8f) }
    var points by remember { mutableStateOf(5f) }
    var innerPct by remember { mutableStateOf(45f) }
    var rotate by remember { mutableStateOf(0f) }
    val picked = WEB_SHAPES.firstOrNull { it.id == pickedId } ?: WEB_SHAPES.first()
    val visible = filterWebShapes(query)
    val shapesPass6Colors = com.example.inkstudio.ui.components.Pass6CardColors(
        bg = PC.surface2,
        card = PC.surface2,
        line = PC.tailLine,
        ink = PC.textInk,
        muted = PC.textMuted,
        accent = PC.accent
    )
    val insertShape: (ShapeItem) -> Unit = { item ->
        pickedId = item.id
        val params = shapeParamsFor(corner, state.polygonSides, points.roundToInt(), innerPct, rotate)
        vm.dropWebShape(item.id, item.label)
        vm.updateSelectedNode(recordHistory = false) { n ->
            val next = n.copy(
                cornerRadius = params.cornerRadius,
                sides = params.sides,
                pointsCount = params.pointsCount,
                innerRadius = params.innerRadius,
                rotation = params.rotation
            )
            next.copy(anchors = VectorMath.nodeToAnchors(next).first)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("web_shapes_tab")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "UNIFIED VECTOR SHAPES",
                fontFamily = Mono,
                fontSize = 15.sp,
                lineHeight = 19.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.075).sp,
                color = PC.textMuted,
                maxLines = 1
            )
            Text(
                text = "REAL PATH NODES",
                fontFamily = Mono,
                fontSize = 13.5.sp,
                lineHeight = 20.2.sp,
                color = PC.textInk,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(71.6.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(PC.surface2)
                .border(0.8.dp, PC.tailLine, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Polygon Default Sides",
                    fontFamily = Jakarta,
                    fontSize = 14.sp,
                    lineHeight = 18.7.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PC.ink2
                )
                Text(
                    text = "${state.polygonSides} pts",
                    fontFamily = Mono,
                    fontSize = 14.sp,
                    lineHeight = 18.7.sp,
                    fontWeight = FontWeight.Bold,
                    color = PC.textInk
                )
            }
            Spacer(Modifier.height(8.dp))
            WebRangeSlider(
                value = state.polygonSides,
                min = 3,
                max = 24,
                onChange = vm::setPolygonSides,
                modifier = Modifier.fillMaxWidth().height(16.dp).testTag("polygon_sides_slider")
            )
        }
        Spacer(Modifier.height(16.dp))

        com.example.inkstudio.ui.components.QuickItemsStrip(
            stayOpen = state.stayOpenOnDrop,
            colors = shapesPass6Colors,
            onToggleStayOpen = vm::toggleStayOpenOnDrop,
            onDropQuickItem = vm::dropQuickItem
        )
        Spacer(Modifier.height(14.dp))

        if (state.savedComponents.isNotEmpty()) {
            com.example.inkstudio.ui.components.SavedSymbolsStrip(
                symbols = state.savedComponents,
                colors = shapesPass6Colors,
                onInsert = vm::insertSavedComponent,
                onDelete = vm::deleteSavedComponent
            )
            Spacer(Modifier.height(12.dp))
        }

        // Source chip + search (same rule as Kits: filter the active source by name).
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(PC.surface)
                    .border(0.8.dp, PC.lineStrong, RoundedCornerShape(11.dp))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Basic shapes ${WEB_SHAPES.size}",
                    fontFamily = Jakarta,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PC.textInk,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(PC.surface)
                    .border(0.8.dp, PC.line, RoundedCornerShape(11.dp))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text("Search shapes", fontFamily = Jakarta, fontSize = 13.5.sp, color = PC.textMuted)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Jakarta, fontSize = 13.5.sp, color = PC.textInk),
                    modifier = Modifier.fillMaxWidth().testTag("shapes_search")
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        if (visible.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No shapes match", fontFamily = Jakarta, fontSize = 14.sp, color = PC.textMuted)
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().testTag("shapes_grid"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                visible.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { item ->
                            val active = item.id == pickedId
                            val shape = RoundedCornerShape(12.dp)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(76.dp)
                                    .clip(shape)
                                    .background(if (active) PC.surface2 else PC.surface)
                                    .border(0.8.dp, if (active) PC.accent else PC.tailLine, shape)
                                    .clickable { insertShape(item) }
                                    .padding(6.dp)
                                    .testTag("shape_card_${item.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(PC.surface2),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ShapeGlyph(
                                        id = item.id,
                                        tint = if (active) PC.accent else PC.textInk,
                                        modifier = Modifier.size(20.dp),
                                        corner = corner,
                                        sides = state.polygonSides,
                                        points = points.roundToInt(),
                                        innerPct = innerPct,
                                        rotate = rotate
                                    )
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    text = item.label.uppercase(Locale.US),
                                    fontFamily = Mono,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.5.sp,
                                    color = if (active) PC.accent else PC.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // Adjust card: the same scrub chips as the Inspector shape screen (Stage 3b).
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ADJUST · ${picked.label.uppercase(Locale.US)}",
                fontFamily = Mono,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.7.sp,
                fontWeight = FontWeight.SemiBold,
                color = PC.textMuted,
                maxLines = 1
            )
            Text(
                text = "LIVE SHAPE",
                fontFamily = Mono,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.7.sp,
                color = PC.textInk,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.example.inkstudio.ui.components.ScrubMetricChip(
                    label = "CORNER",
                    value = corner,
                    min = 0f,
                    max = 40f,
                    step = 1f,
                    colors = shapesPass6Colors,
                    tag = "shape_scrub_corner",
                    onValueChange = { corner = it },
                    modifier = Modifier.weight(1f)
                )
                com.example.inkstudio.ui.components.ScrubMetricChip(
                    label = "SIDES",
                    value = state.polygonSides.toFloat(),
                    min = 3f,
                    max = 24f,
                    step = 1f,
                    colors = shapesPass6Colors,
                    tag = "shape_scrub_sides",
                    onValueChange = { vm.setPolygonSides(it.roundToInt()) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.example.inkstudio.ui.components.ScrubMetricChip(
                    label = "POINTS",
                    value = points,
                    min = 3f,
                    max = 12f,
                    step = 1f,
                    colors = shapesPass6Colors,
                    tag = "shape_scrub_points",
                    onValueChange = { points = it },
                    modifier = Modifier.weight(1f)
                )
                com.example.inkstudio.ui.components.ScrubMetricChip(
                    label = "INNER",
                    value = innerPct,
                    min = 15f,
                    max = 90f,
                    step = 1f,
                    suffix = "%",
                    colors = shapesPass6Colors,
                    tag = "shape_scrub_inner",
                    onValueChange = { innerPct = it },
                    modifier = Modifier.weight(1f)
                )
            }
            com.example.inkstudio.ui.components.ScrubMetricChip(
                label = "ROTATE",
                value = rotate,
                min = 0f,
                max = 360f,
                step = 15f,
                suffix = "°",
                colors = shapesPass6Colors,
                tag = "shape_scrub_rotate",
                onValueChange = { rotate = it },
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(0.8.dp, PC.lineStrong, RoundedCornerShape(12.dp))
                .clickable {
                    vm.selectTool(ToolId.PEN)
                    vm.openSheet(null)
                    vm.announce("Pen tool active — tap points on canvas")
                }
                .testTag("start_pen_path"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            PenGlyph(Color(0xFFF1F1F2), Modifier.size(15.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Start Freehand Pen Path",
                fontFamily = Jakarta,
                fontSize = 14.sp,
                lineHeight = 18.7.sp,
                fontWeight = FontWeight.SemiBold,
                color = PC.textInk
            )
        }
        Spacer(Modifier.height(16.dp))

        Text(
            text = buildAnnotatedString {
                append("Every shape stores real path vertices underneath. Open ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = PC.textInk)) { append("Direct Select") }
                append(" from the Tools pop-up to pull any vertex or handle.")
            },
            fontFamily = Jakarta,
            fontSize = 14.sp,
            lineHeight = 22.8.sp,
            letterSpacing = 0.2.sp,
            color = PC.textMuted
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun WebRangeSlider(
    value: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val fraction = ((value - min).toFloat() / (max - min).coerceAtLeast(1)).coerceIn(0f, 1f)
    val latestValue by rememberUpdatedState(value)
    val latestOnChange by rememberUpdatedState(onChange)
    Canvas(
        modifier = modifier
            .pointerInput(min, max) {
                val left = 1.2.dp.toPx()
                val r = 7.5.dp.toPx()
                fun usable(w: Float): Float {
                    val right = (w - 3.4.dp.toPx()).coerceAtLeast(left + 1f)
                    return (right - left - 2f * r).coerceAtLeast(1f)
                }
                sheetSliderGestures(
                    min = min.toFloat(),
                    max = max.toFloat(),
                    thumbX = { v, w -> left + r + ((v - min) / (max - min).coerceAtLeast(1)).coerceIn(0f, 1f) * usable(w) },
                    valueAtX = { x, w -> min + ((x - left - r) / usable(w)).coerceIn(0f, 1f) * (max - min) },
                    hitRadiusPx = r + 12.dp.toPx(),
                    currentValue = { latestValue.toFloat() },
                    onValueChange = { raw ->
                        val next = raw.roundToInt().coerceIn(min, max)
                        if (next != latestValue) latestOnChange(next)
                    }
                )
            }
            .testTag("polygon_range")
    ) {
        // Chromium's accent-colored range input at 393 px: 336 px wide, 9 px beveled
        // groove, 7 px fill, 15 px thumb (measured from web-01-shapes.png pixels).
        val left = 1.2.dp.toPx()
        val right = (size.width - 3.4.dp.toPx()).coerceAtLeast(left + 1f)
        val trackW = right - left
        val cy = size.height / 2f
        val trackH = 9.dp.toPx()
        val fillH = 7.dp.toPx()
        val thumbR = 7.5.dp.toPx()
        drawRoundRect(
            color = Color(0xFF3C3C3C),
            topLeft = Offset(left, cy - trackH / 2f),
            size = CanvasSize(trackW, trackH),
            cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
        )
        drawRoundRect(
            color = Color(0xFF666666),
            topLeft = Offset(left, cy - trackH / 2f),
            size = CanvasSize(trackW, trackH),
            cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
            style = Stroke(width = 1.dp.toPx())
        )
        val tx = (left + thumbR + fraction * (trackW - 2f * thumbR))
            .coerceIn(left + thumbR, (right - thumbR).coerceAtLeast(left + thumbR))
        // Web thumb/groove centre is 189.5 px; the native groove centre is 190 px.
        val thumbCy = cy - 0.5.dp.toPx()
        drawRoundRect(
            color = PC.accent,
            topLeft = Offset(left + 0.4.dp.toPx(), thumbCy - fillH / 2f),
            size = CanvasSize((tx - left).coerceAtLeast(fillH), fillH),
            cornerRadius = CornerRadius(fillH / 2f, fillH / 2f)
        )
        drawCircle(PC.accent, radius = thumbR, center = Offset(tx, thumbCy))
    }
}

@Composable
private fun ShapeGlyph(
    id: String,
    tint: Color,
    modifier: Modifier = Modifier,
    corner: Float = 8f,
    sides: Int = 6,
    points: Int = 5,
    innerPct: Float = 45f,
    rotate: Float = 0f
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = 1.6.dp.toPx()
        val stroke = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        rotate(rotate, pivot = Offset(w / 2f, h / 2f)) {
            when (id) {
                "rect" -> drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.17f, h * 0.17f),
                    size = CanvasSize(w * 0.66f, h * 0.66f),
                    cornerRadius = CornerRadius(w * (0.08f + 0.30f * (corner.coerceIn(0f, 40f) / 40f))),
                    style = stroke
                )
                "polygon" -> {
                    val n = sides.coerceIn(3, 24)
                    val cx = w / 2f
                    val cy = h / 2f
                    val r = w * 0.38f
                    val path = androidx.compose.ui.graphics.Path()
                    for (i in 0 until n) {
                        val a = Math.toRadians(360.0 * i / n - 90.0)
                        val x = cx + (r * kotlin.math.cos(a)).toFloat()
                        val y = cy + (r * kotlin.math.sin(a)).toFloat()
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    drawPath(path, tint, style = stroke)
                }
                "ellipse" -> drawCircle(tint, radius = w * 0.33f, center = Offset(w / 2f, h / 2f), style = stroke)
                "star" -> {
                    val n = points.coerceIn(3, 12)
                    val cx = w / 2f
                    val cy = h / 2f
                    val ro = w * 0.38f
                    val ri = ro * (innerPct.coerceIn(15f, 90f) / 100f)
                    val path = androidx.compose.ui.graphics.Path()
                    for (i in 0 until n * 2) {
                        val a = Math.toRadians(180.0 * i / n - 90.0)
                        val r = if (i % 2 == 0) ro else ri
                        val x = cx + (r * kotlin.math.cos(a)).toFloat()
                        val y = cy + (r * kotlin.math.sin(a)).toFloat()
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    drawPath(path, tint, style = stroke)
                }
                "line" -> drawLine(tint, Offset(w * 0.12f, h / 2f), Offset(w * 0.88f, h / 2f), sw, StrokeCap.Round)
                else -> {
                    // Lucide waves glyph: two short wavy strokes.
                    for (row in 0..1) {
                        val y0 = h * (0.35f + row * 0.3f)
                        val path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(w * 0.08f, y0)
                            cubicTo(w * 0.25f, y0 - h * 0.2f, w * 0.35f, y0 - h * 0.2f, w * 0.5f, y0)
                            cubicTo(w * 0.65f, y0 + h * 0.2f, w * 0.75f, y0 + h * 0.2f, w * 0.92f, y0)
                        }
                        drawPath(path, tint, style = stroke)
                    }
                }
            }
        }
    }
}

@Composable
private fun PenGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        // Lucide PenTool on a 24 grid (web StudioSheet uses <PenTool size={15} />).
        val s = size.width / 24f
        val stroke = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val nib = androidx.compose.ui.graphics.Path().apply {
            moveTo(18f * s, 13f * s)
            lineTo(16.65f * s, 6.5f * s)
            lineTo(15.75f * s, 5.45f * s)
            lineTo(3.3f * s, 2.1f * s)
            lineTo(2.1f * s, 3.3f * s)
            lineTo(5.45f * s, 15.75f * s)
            lineTo(6.5f * s, 16.65f * s)
            lineTo(13f * s, 18f * s)
        }
        drawPath(nib, tint, style = stroke)
        val tail = androidx.compose.ui.graphics.Path().apply {
            moveTo(15.7f * s, 21.3f * s)
            lineTo(14.1f * s, 19.7f * s)
            lineTo(19.7f * s, 14.1f * s)
            lineTo(21.3f * s, 15.7f * s)
            close()
        }
        drawPath(tail, tint, style = stroke)
        drawLine(tint, Offset(2.3f * s, 2.3f * s), Offset(9.6f * s, 9.6f * s), stroke.width, StrokeCap.Round)
        drawCircle(tint, radius = 2f * s, center = Offset(11f * s, 11f * s), style = stroke)
    }
}

/* ============================================================== IMAGES */

private data class MediaPlate(val title: String, val asset: String)

private val MEDIA_PLATES = listOf(
    MediaPlate("Thermal Bloom", "thermal_bloom.png"),
    MediaPlate("Grid Blueprint", "grid_blueprint.png"),
    MediaPlate("Studio Mono", "studio_mono.png")
)

@Composable
internal fun WebImagesTab(
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val entries = remember { WebIcons.entries(context) }
    var assetTab by remember { mutableStateOf("all") }
    var query by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.insertImageUri(uri.toString())
    }
    val q = query.trim().lowercase(Locale.US)
    val media = MEDIA_PLATES.filter { q.isEmpty() || it.title.lowercase(Locale.US).contains(q) }
    val icons = entries.filter { q.isEmpty() || it.name.lowercase(Locale.US).contains(q) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("web_images_tab")
    ) {
        // Mockup `.seg`: 2.5px pad, 25dp buttons, radius 9 / 7, Jakarta 7.2 weight 650.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(33.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(PC.card)
                .border(1.dp, PC.line, RoundedCornerShape(9.dp))
                .padding(2.5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf("all" to "All", "icons" to "Icons", "media" to "Media").forEach { (id, label) ->
                val on = assetTab == id
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(25.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (on) PC.ink else Color.Transparent)
                        .clickable { assetTab = id }
                        .testTag("asset_seg_$id"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = Jakarta,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight(650),
                        color = if (on) PC.bg else PC.muted
                    )
                }
            }
        }
        Spacer(Modifier.height(7.dp))

        // .as-search
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(PC.card)
                .border(0.8.dp, PC.line, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Canvas(Modifier.size(11.dp)) {
                val tint = PC.muted
                val sw = 1.4.dp.toPx()
                drawCircle(tint, radius = size.width * 0.29f, center = Offset(size.width * 0.42f, size.height * 0.42f), style = Stroke(sw))
                drawLine(tint, Offset(size.width * 0.65f, size.height * 0.65f), Offset(size.width * 0.92f, size.height * 0.92f), sw, StrokeCap.Round)
            }
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search icons and media",
                        fontFamily = Jakarta,
                        fontSize = 12.sp,
                        color = PC.muted
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Jakarta, fontSize = 12.sp, color = PC.ink),
                    cursorBrush = SolidColor(PC.ink),
                    modifier = Modifier.fillMaxWidth().testTag("asset_search")
                )
            }
        }

        if (assetTab != "icons") {
            Spacer(Modifier.height(13.dp))
            AssetSec(
                "MEDIA",
                "${media.size} ITEM${if (media.size == 1) "" else "S"}"
            )
            Spacer(Modifier.height(7.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                media.forEach { plate ->
                    val shape = RoundedCornerShape(10.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(80.dp)
                            .clip(shape)
                            .background(PC.card)
                            .border(0.8.dp, PC.line, shape)
                            .clickable { vm.insertPlate(plate.asset, plate.title) }
                            .testTag("asset_plate_${plate.asset}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            AssetPlateImage(plate.asset, plate.title, Modifier.fillMaxSize())
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 5.dp, bottom = 5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0x8C0A0A0C))
                                    .padding(horizontal = 3.dp, vertical = 1.5.dp)
                            ) {
                                Text(
                                    text = "SVG",
                                    fontFamily = Mono,
                                    fontSize = 10.5.sp,
                                    lineHeight = 15.8.sp,
                                    letterSpacing = 0.288.sp,
                                    color = PC.ink
                                )
                            }
                        }
                        Text(
                            text = plate.title,
                            fontFamily = Jakarta,
                            fontSize = 11.sp,
                            lineHeight = 16.5.sp,
                            color = PC.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 5.dp, end = 5.dp, top = 3.dp, bottom = 4.dp)
                        )
                    }
                }
                if (media.isEmpty()) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(7.dp))
            Row(
                modifier = Modifier.fillMaxWidth().height(30.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(PC.card)
                        .border(0.8.dp, PC.line, RoundedCornerShape(8.dp))
                        .clickable { picker.launch(arrayOf("image/*")) }
                        .padding(horizontal = 8.dp)
                        .testTag("asset_upload"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Canvas(Modifier.size(11.dp)) {
                        val tint = PC.ink
                        val sw = 1.2.dp.toPx()
                        drawLine(tint, Offset(size.width / 2f, size.height * 0.15f), Offset(size.width / 2f, size.height * 0.66f), sw, StrokeCap.Round)
                        drawLine(tint, Offset(size.width * 0.28f, size.height * 0.38f), Offset(size.width / 2f, size.height * 0.15f), sw, StrokeCap.Round)
                        drawLine(tint, Offset(size.width * 0.72f, size.height * 0.38f), Offset(size.width / 2f, size.height * 0.15f), sw, StrokeCap.Round)
                        drawLine(tint, Offset(size.width * 0.15f, size.height * 0.62f), Offset(size.width * 0.15f, size.height * 0.86f), sw, StrokeCap.Round)
                        drawLine(tint, Offset(size.width * 0.85f, size.height * 0.62f), Offset(size.width * 0.85f, size.height * 0.86f), sw, StrokeCap.Round)
                        drawLine(tint, Offset(size.width * 0.15f, size.height * 0.86f), Offset(size.width * 0.85f, size.height * 0.86f), sw, StrokeCap.Round)
                    }
                    Text("Upload", fontFamily = Jakarta, fontSize = 11.5.sp, lineHeight = 17.2.sp, fontWeight = FontWeight.SemiBold, color = PC.ink)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(PC.card)
                        .border(0.8.dp, PC.line, RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (url.isEmpty()) {
                        Text("Paste image URL", fontFamily = Jakarta, fontSize = 11.5.sp, color = PC.muted)
                    }
                    BasicTextField(
                        value = url,
                        onValueChange = { url = it },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = Jakarta, fontSize = 11.5.sp, color = PC.ink),
                        cursorBrush = SolidColor(PC.ink),
                        modifier = Modifier.fillMaxWidth().testTag("asset_url")
                    )
                }
                val canInsert = url.trim().isNotEmpty()
                Box(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(PC.card)
                        .border(0.8.dp, PC.line, RoundedCornerShape(8.dp))
                        .clickable(enabled = canInsert) {
                            val u = url.trim()
                            if (u.isNotEmpty()) {
                                vm.insertImageUri(u)
                                url = ""
                            }
                        }
                        .padding(horizontal = 8.dp)
                        // Web's disabled .as-link keeps opacity 1 (only clicks are blocked).
                        .testTag("asset_insert"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Insert", fontFamily = Jakarta, fontSize = 11.5.sp, lineHeight = 17.2.sp, fontWeight = FontWeight.SemiBold, color = PC.ink)
                }
            }
        }

        if (assetTab != "media") {
            Spacer(Modifier.height(13.dp))
            AssetSec("ICONS", "${entries.size} MARKS")
            Spacer(Modifier.height(7.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                icons.take(6).forEach { icon ->
                    val shape = RoundedCornerShape(9.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(shape)
                            .background(PC.card)
                            .border(0.8.dp, PC.line, shape)
                            .clickable { vm.insertWebIcon(icon) }
                            .testTag("asset_icon_${icon.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        val vector = remember(icon.id) { WebIcons.vector(context, icon.id) }
                        if (vector != null) {
                            androidx.compose.material3.Icon(
                                imageVector = vector,
                                contentDescription = "Place ${icon.name}",
                                tint = PC.ink,
                                modifier = Modifier.size(17.dp).alpha(0.85f)
                            )
                        }
                    }
                }
                if (icons.isEmpty()) {
                    Text("No icons match this search.", fontFamily = Jakarta, fontSize = 12.sp, color = PC.muted)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AssetSec(title: String, right: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = title.uppercase(Locale.US),
            fontFamily = Mono,
            fontSize = 11.sp,
            lineHeight = 13.5.sp,
            letterSpacing = 1.105.sp,
            fontWeight = FontWeight.Medium,
            color = PC.ink.copy(alpha = 0.82f),
            maxLines = 1
        )
        Text(
            text = right.uppercase(Locale.US),
            fontFamily = Mono,
            fontSize = 11.sp,
            lineHeight = 14.7.sp,
            letterSpacing = 0.6.sp,
            color = PC.muted,
            maxLines = 1
        )
    }
}

@Composable
private fun AssetPlateImage(asset: String, title: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, asset) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("plates/$asset").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            }.getOrNull()
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier.background(PC.card))
    }
}

/** Drops a WebIcons entry as a real path (maps the web anchors onto PathAnchor). */
private fun StudioViewModel.insertWebIcon(icon: com.example.inkstudio.ui.studio.WebIconEntry) {
    val anchors = icon.anchors.map { a ->
        PathAnchor(
            id = a.id,
            x = a.x,
            y = a.y,
            inX = a.inX,
            inY = a.inY,
            outX = a.outX,
            outY = a.outY,
            mode = if (a.mode == "symmetric") AnchorMode.SYMMETRIC else AnchorMode.CORNER
        )
    }
    insertIconPath(icon.name, anchors)
}

/* ============================================================== ICONS */

private val ICON_SECTION_ORDER = listOf(
    "Currency" to "CURRENCY",
    "Interface" to "INTERFACE",
    "Marks" to "MARKS",
    "Media" to "MEDIA",
    "Weather" to "WEATHER",
    "Arrows" to "ARROWS",
    "Communication" to "COMMUNICATION",
    "Files" to "FILES",
    "Tech" to "TECH",
    "Objects" to "OBJECTS",
    "Symbols" to "SYMBOLS"
)

@Composable
internal fun WebIconsTab(
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val entries = remember { WebIcons.entries(context) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("web_icons_tab")
    ) {
        // Dotted brand set: all 99 marks, the same family the app UI uses.
        Text(
            text = "DOTTED BRAND · 99 MARKS",
            fontFamily = Mono,
            fontSize = 11.sp,
            lineHeight = 16.5.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.122.sp,
            color = PC.ink.copy(alpha = 0.82f)
        )
        Spacer(Modifier.height(7.dp))
        val dottedNames = remember { com.example.inkstudio.ui.theme.DottedIcons.names.toList() }
        Column(
            modifier = Modifier.fillMaxWidth().testTag("dotted_icons_section"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            dottedNames.chunked(4).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowItems.forEach { name ->
                        val shape = RoundedCornerShape(11.dp)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp)
                                .clip(shape)
                                .background(PC.card)
                                .border(0.8.dp, PC.line, shape)
                                .clickable { vm.insertDottedIcon(name) }
                                .padding(start = 4.dp, end = 4.dp, top = 5.dp, bottom = 6.dp)
                                .testTag("dotted_icon_card_$name"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                        ) {
                            com.example.inkstudio.ui.theme.DottedIcon(
                                name = name,
                                modifier = Modifier.size(28.dp),
                                tint = PC.ink,
                                contentDescription = name
                            )
                            Text(
                                text = name,
                                fontFamily = Jakarta,
                                fontSize = 11.5.sp,
                                lineHeight = 13.3.sp,
                                color = PC.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Monoline marks on a 24 grid. Tap one to drop it at the board center as a real vector path, then pull its vertices in direct select.",
            fontFamily = Jakarta,
            fontSize = 12.5.sp,
            lineHeight = 18.8.sp,
            letterSpacing = 0.043.sp,
            color = PC.muted,
            modifier = Modifier.widthIn(max = 344.dp)
        )
        ICON_SECTION_ORDER.forEach { (id, label) ->
            val list = entries.filter { it.category.equals(id, ignoreCase = true) || it.category.equals(label, ignoreCase = true) }
            if (list.isEmpty()) return@forEach
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = label,
                    fontFamily = Mono,
                    fontSize = 11.sp,
                    lineHeight = 16.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.122.sp,
                    color = PC.ink.copy(alpha = 0.82f)
                )
                Text(
                    text = list.size.toString(),
                    fontFamily = Mono,
                    fontSize = 11.sp,
                    lineHeight = 16.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp,
                    color = PC.muted.copy(alpha = 0.9f)
                )
            }
            Spacer(Modifier.height(7.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                list.chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowItems.forEach { icon ->
                            val shape = RoundedCornerShape(11.dp)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(60.dp)
                                    .clip(shape)
                                    .background(PC.card)
                                    .border(0.8.dp, PC.line, shape)
                                    .clickable { vm.insertWebIcon(icon) }
                                    .padding(start = 4.dp, end = 4.dp, top = 5.dp, bottom = 6.dp)
                                    .testTag("icon_card_${icon.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                            ) {
                                val vector = remember(icon.id) { WebIcons.vector(context, icon.id) }
                                if (vector != null) {
                                    androidx.compose.material3.Icon(
                                        imageVector = vector,
                                        contentDescription = icon.name,
                                        tint = PC.ink,
                                        modifier = Modifier.size(28.dp).alpha(0.86f)
                                    )
                                }
                                Text(
                                    text = icon.name,
                                    fontFamily = Jakarta,
                                    fontSize = 11.5.sp,
                                    lineHeight = 13.3.sp,
                                    color = PC.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/* ============================================================== COLORS */

@Composable
internal fun WebColorsTab(
    state: StudioUiState,
    vm: StudioViewModel,
    selectedNode: SceneNode?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val node = selectedNode
    val spec = remember(node?.benchoBlock) { BenchoSettings.spec(context, node?.benchoBlock) }
    if (node == null || spec == null) {
        // No Bencho block selected: show the board palette so shapes, icons and
        // tokens can still be recoloured from this tab.
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .testTag("web_colors_tab")
        ) {
            Text(
                text = if (node == null) "Board colors" else "Colors for ${node.name}",
                fontFamily = Jakarta,
                fontSize = 15.sp,
                lineHeight = 19.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.075).sp,
                color = PC.textMuted
            )
            Spacer(Modifier.height(8.dp))
            TokenPaletteSection(state = state, vm = vm)
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (node == null) {
                    "Select a shape, icon or block on the board, then open Inspector to change its fill and stroke color."
                } else {
                    "This layer's own colors are in Inspector → COLOR. Select a Bencho block to edit its extra color props here."
                },
                fontFamily = Jakarta,
                fontSize = 13.5.sp,
                lineHeight = 20.2.sp,
                color = PC.textMuted
            )
            Spacer(Modifier.height(20.dp))
        }
        return
    }
    val overrides = node.blockColors
    var picker by remember { mutableStateOf<ColorPickTarget?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("web_colors_tab")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${spec.name} colors",
                fontFamily = Jakarta,
                fontSize = 15.sp,
                lineHeight = 19.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.075).sp,
                color = PC.textMuted
            )
            Text(
                text = spec.cat.uppercase(Locale.US),
                fontFamily = Mono,
                fontSize = 13.5.sp,
                lineHeight = 20.2.sp,
                letterSpacing = 0.5.sp,
                color = PC.textMuted
            )
        }
        Spacer(Modifier.height(8.dp))

        spec.swatches.forEach { sw ->
            val cur = overrides[sw.key]?.takeIf { isHex6Local(it) } ?: sw.hex
            val overridden = overrides[sw.key]?.let { isHex6Local(it) } == true
            ColorRow(
                label = sw.label,
                hex = cur.uppercase(Locale.US),
                overridden = overridden,
                onClick = {
                    picker = ColorPickTarget(key = sw.key, label = sw.label, current = cur, isProp = false)
                },
                onReset = {
                    val next = overrides.toMutableMap().apply { remove(sw.key) }
                    vm.setBlockColors(node.id, next, "Reset ${sw.label}")
                },
                tag = "color_swatch_${sw.key}"
            )
            Spacer(Modifier.height(8.dp))
        }

        BenchoSettings.colorProps(spec).forEach { prop ->
            val raw = overrides[prop.name]?.takeIf { isHex6Local(it) }
            val def = BenchoSettings.defaultColor(spec, prop, overrides)
            val cur = raw ?: def
            ColorRow(
                label = prop.label,
                hex = cur?.uppercase(Locale.US),
                overridden = raw != null,
                filled = cur != null,
                onClick = {
                    if (cur != null) {
                        picker = ColorPickTarget(key = prop.name, label = prop.label, current = cur, isProp = true)
                    }
                },
                onReset = {
                    val next = overrides.toMutableMap().apply { remove(prop.name) }
                    vm.setBlockColors(node.id, next, "Reset ${prop.label}")
                },
                tag = "color_prop_${prop.name}"
            )
            Spacer(Modifier.height(8.dp))
        }

        BenchoSettings.paletteProps(spec).forEach { prop ->
            val raw = overrides[prop.name].orEmpty()
            val hexes = Regex("#[0-9a-fA-F]{6}").findAll(raw).map { it.value }.toList()
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(prop.label, fontFamily = Jakarta, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = PC.textMuted)
                Text(
                    "Add",
                    fontFamily = Jakarta,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PC.textInk,
                    modifier = Modifier.clickable {
                        val next = overrides.toMutableMap()
                        next[prop.name] = (hexes + "#7c6cff").joinToString(", ")
                        vm.setBlockColors(node.id, next, "Added ${prop.label} color")
                    }
                )
            }
            if (hexes.isEmpty()) {
                Text(
                    "Built-in palette. Add colors to override.",
                    fontFamily = Jakarta,
                    fontSize = 14.sp,
                    color = PC.textMuted,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            hexes.forEach { hx ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clickable { picker = ColorPickTarget(prop.name, prop.label, hx, true) },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                                    .background(hexArgb(hx)).border(0.8.dp, PC.lineStrong, RoundedCornerShape(8.dp))
                            )
                        }
                        Text(hx.uppercase(Locale.US), fontFamily = Mono, fontSize = 13.5.sp, color = PC.textMuted)
                    }
                    Text(
                        "Remove",
                        fontFamily = Jakarta,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PC.textMuted,
                        modifier = Modifier.clickable {
                            val next = overrides.toMutableMap()
                            val rest = hexes.filterNot { it == hx }
                            if (rest.isEmpty()) next.remove(prop.name) else next[prop.name] = rest.joinToString(", ")
                            vm.setBlockColors(node.id, next, "Removed ${prop.label} color")
                        }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(16.dp))
    }

    picker?.let { target ->
        ColorPickerDialog(
            target = target,
            onDismiss = { picker = null },
            onPick = { hex ->
                val next = overrides.toMutableMap()
                next[target.key] = hex
                vm.setBlockColors(node.id, next, "Updated ${target.label}")
                picker = null
            }
        )
    }
}

internal data class ColorPickTarget(val key: String, val label: String, val current: String, val isProp: Boolean)

private fun isHex6Local(value: String): Boolean = Regex("^#[0-9a-fA-F]{6}$").matches(value)

@Composable
private fun ColorRow(
    label: String,
    hex: String?,
    overridden: Boolean,
    filled: Boolean = true,
    onClick: () -> Unit,
    onReset: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("color_row_$tag"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val shape = RoundedCornerShape(8.dp)
            // 44 dp tap target around the 32 dp swatch.
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clickable(onClick = onClick)
                    .testTag(tag),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(shape)
                        .border(0.8.dp, PC.lineStrong, shape),
                    contentAlignment = Alignment.Center
                ) {
                    // Web uses <input type="color">: 32 px rounded box with a transparent
                    // 2–3 px gutter, then Chromium's 26.4 x 22.4 px swatch with a grey ring.
                    if (filled && hex != null) {
                        val chip = RoundedCornerShape(1.dp)
                        Box(
                            modifier = Modifier
                                .width(26.4.dp)
                                .height(22.4.dp)
                                .clip(chip)
                                .background(hexArgb(hex))
                                .border(0.8.dp, Color(0xFF777777), chip)
                        )
                    }
                }
            }
            Text(
                text = label,
                fontFamily = Jakarta,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.SemiBold,
                color = PC.textMuted
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (hex != null) {
                Text(
                    text = hex,
                    fontFamily = Mono,
                    fontSize = 13.5.sp,
                    color = PC.textMuted
                )
            }
            if (overridden) {
                                        Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onReset)
                        .padding(horizontal = 6.dp)
                        .testTag("${tag}_reset"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Reset",
                        fontFamily = Jakarta,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PC.textInk
                    )
                }
            }
        }
    }
}

/**
 * Editable board palette: the five design tokens, each opened in the full
 * colour picker, plus the built-in colour systems as one-tap palettes.
 * Used by the Styles tab and by the Colors tab when the selection is not a
 * Bencho block (which has its own props).
 */
@Composable
internal fun TokenPaletteSection(
    state: StudioUiState,
    vm: StudioViewModel,
    heading: String = "COLOR",
    modifier: Modifier = Modifier
) {
    val tokens = state.tokens
    val rows = listOf(
        Triple("primary", "Primary", tokens.primaryHex),
        Triple("accent", "Accent", tokens.accentHex),
        Triple("surface", "Surface", tokens.surfaceHex),
        Triple("ink", "Ink", tokens.inkHex),
        Triple("muted", "Muted", tokens.mutedHex)
    )
    var pickerKey by remember { mutableStateOf<String?>(null) }
    val pickerRow = pickerKey?.let { k -> rows.firstOrNull { it.first == k } }
    Column(modifier = modifier.fillMaxWidth().testTag("token_palette_section")) {
        PanelSectionHead(heading, "${rows.size} TOKENS · TAP TO EDIT")
        Spacer(Modifier.height(7.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(PC.card)
                .border(0.8.dp, PC.line, RoundedCornerShape(10.dp))
        ) {
            rows.forEachIndexed { i, (key, label, hex) ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(PC.line))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { pickerKey = key }
                        .padding(horizontal = 9.dp)
                        .testTag("token_row_$key"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(hexArgb(hex))
                            .border(1.dp, PC.lineStrong, RoundedCornerShape(8.dp))
                    )
                    Text(
                        text = label,
                        fontFamily = Jakarta,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PC.textMuted,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = hex.uppercase(Locale.US),
                        fontFamily = Mono,
                        fontSize = 12.5.sp,
                        color = PC.textMuted
                    )
                    Text(
                        text = "Edit",
                        fontFamily = Jakarta,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = PC.textInk
                    )
                }
            }
        }
        Spacer(Modifier.height(11.dp))
        val systems = com.example.inkstudio.data.KitsRepository.COLOR_SYSTEMS
        PanelSectionHead("COLOR SYSTEMS", "${systems.size} PALETTES")
        Spacer(Modifier.height(7.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            systems.forEach { sys ->
                val hexes = listOf(sys.primaryHex, sys.accentHex, sys.surfaceHex, sys.inkHex, sys.mutedHex)
                val on = state.tokens.name == sys.name
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(PC.card)
                        .border(if (on) 1.6.dp else 0.8.dp, if (on) PC.accent else PC.line, RoundedCornerShape(10.dp))
                        .clickable {
                            vm.applyTokens(sys)
                            vm.announce("Applied ${sys.name} palette")
                        }
                        .padding(horizontal = 5.dp, vertical = 6.dp)
                        .testTag("color_system_${sys.name.lowercase(Locale.US).replace(' ', '_')}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(6.dp)),
                    ) {
                        hexes.forEach { hx ->
                            Box(Modifier.weight(1f).fillMaxHeight().background(hexArgb(hx)))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = sys.name.split(' ').first().uppercase(Locale.US),
                        fontFamily = Mono,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.4.sp,
                        color = if (on) PC.textInk else PC.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Tap a token to pick any colour. Changes apply to token-bound layers; tap a palette to apply it to the board.",
            fontFamily = Jakarta,
            fontSize = 12.5.sp,
            lineHeight = 18.2.sp,
            color = PC.muted
        )
    }
    pickerRow?.let { (key, label, hex) ->
        ColorPickerDialog(
            target = ColorPickTarget(key = key, label = label, current = hex, isProp = false),
            onDismiss = { pickerKey = null },
            onPick = { picked ->
                vm.updateTokenColor(key, picked)
                pickerKey = null
            }
        )
    }
}

@Composable
internal fun ColorPickerDialog(
    target: ColorPickTarget,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
    alpha: Float? = null,
    onAlphaChange: ((Float) -> Unit)? = null,
    onStartPick: (() -> Unit)? = null
) {
    SheetColorPickerDialog(
        target = target,
        onDismiss = onDismiss,
        onPick = onPick,
        alpha = alpha,
        onAlphaChange = onAlphaChange,
        onStartPick = onStartPick
    )
}

/* ============================================================== STYLES */

private data class TypeStep(val fam: String, val size: Int, val weight: Int)

private fun panelFontFamily(raw: String?): String {
    val f = raw?.trim().orEmpty()
    return when {
        f.isEmpty() || f.equals("Sans", true) -> "Plus Jakarta Sans"
        f.equals("Mono", true) || f.contains("mono", true) -> "JetBrains Mono"
        f.equals("Serif", true) -> "Serif"
        else -> f
    }
}

@Composable
internal fun WebStylesTab(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val panelPal = webSheetPalette(state.themeDark)

    val tokens = state.tokens
    val clipboard = LocalClipboardManager.current
    var styleName by remember { mutableStateOf("") }
    val colors = listOf(
        "Primary" to tokens.primaryHex,
        "Accent" to tokens.accentHex,
        "Surface" to tokens.surfaceHex,
        "Ink" to tokens.inkHex,
        "Muted" to tokens.mutedHex
    )
    val storedGrad = state.nodes.firstNotNullOfOrNull { it.fill.gradient }
    val gradAngle = storedGrad?.angle ?: 100f
    val stops = storedGrad?.stops?.takeIf { it.isNotEmpty() } ?: listOf(
        GradientStop(0f, tokens.primaryHex),
        GradientStop(1f, tokens.accentHex)
    )
    val typeStyles = ArrayList<TypeStep>()
    val seen = HashSet<String>()
    state.nodes.forEach { n ->
        if (n.type != NodeType.TEXT || n.text.isNullOrBlank()) return@forEach
        val fam = panelFontFamily(n.fontFamily)
        val size = (if (n.fontSize > 0f) n.fontSize else 20f).roundToInt()
        val weight = if (n.fontWeight > 0) n.fontWeight else 600
        val key = "$fam|$size|$weight"
        if (seen.add(key)) typeStyles.add(TypeStep(fam, size, weight))
    }
    if (typeStyles.isEmpty()) typeStyles.add(TypeStep("Plus Jakarta Sans", 18, 700))
    val family = typeStyles.first().fam
    fun roleOf(size: Int): String = when {
        size >= 36 -> "Display"
        size >= 20 -> "Heading"
        size >= 12 -> "Body"
        else -> "Mono"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("web_styles_tab")
    ) {
        Text(
            text = tokens.name.uppercase(Locale.US),
            fontFamily = Jakarta,
            fontSize = 20.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.9).sp,
            color = PC.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
            modifier = Modifier.wrapContentHeight(align = Alignment.Top, unbounded = true)
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = "${colors.size} colors, 1 gradient, ${typeStyles.size} type ${if (typeStyles.size == 1) "step" else "steps"}. Applied from this board's real values.",
            fontFamily = Jakarta,
            fontSize = 12.5.sp,
            lineHeight = 18.1.sp,
            color = PC.muted
        )
        Spacer(Modifier.height(13.dp))

        // Phase G3: named paragraph and character styles: apply, long-press edit, new from selection.
        TypeStylesSection(state = state, vm = vm)
        Spacer(Modifier.height(13.dp))

        // Saved styles (web StyleSets)
        PanelSectionHead("SAVED STYLES", "${state.styleSets.size} ${if (state.styleSets.size == 1) "SET" else "SETS"}")
        Spacer(Modifier.height(7.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(PC.card)
                .border(0.8.dp, PC.line, RoundedCornerShape(10.dp))
                .padding(horizontal = 9.dp, vertical = 8.8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 6.dp).height(26.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(PC.bg)
                        .border(0.8.dp, PC.line, RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (styleName.isEmpty()) {
                        Text(tokens.name, fontFamily = Jakarta, fontSize = 11.5.sp, color = PC.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    BasicTextField(
                        value = styleName,
                        onValueChange = { styleName = it.take(48) },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = Jakarta, fontSize = 11.5.sp, color = PC.ink),
                        cursorBrush = SolidColor(PC.ink),
                        modifier = Modifier.fillMaxWidth().testTag("style_set_name")
                    )
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable {
                            val label = styleName.trim().ifBlank { tokens.name }
                            vm.saveStyleSet(label)
                            styleName = ""
                        }
                        .padding(horizontal = 8.dp)
                        .testTag("style_set_save"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .height(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(PC.ink)
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Save style", fontFamily = Jakarta, fontSize = 11.sp, lineHeight = 16.5.sp, fontWeight = FontWeight.Bold, color = PC.bg)
                    }
                }
            }
            if (state.styleSets.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "No saved styles yet. Save this board's current values as the first set.",
                    fontFamily = Jakarta,
                    fontSize = 12.sp,
                    lineHeight = 17.4.sp,
                    color = PC.muted,
                    modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 9.dp, bottom = 9.dp)
                )
            } else {
                state.styleSets.forEachIndexed { idx, set ->
                    if (idx > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(PC.line))
                    Row(
                        modifier = Modifier.fillMaxWidth().height(28.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            set.name.uppercase(Locale.US),
                            fontFamily = Mono,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.54.sp,
                            color = PC.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable { vm.applyStyleSet(set.id) }
                                    .padding(horizontal = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(20.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .border(0.8.dp, PC.lineStrong, RoundedCornerShape(5.dp))
                                        .padding(horizontal = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Apply", fontFamily = Mono, fontSize = 10.5.sp, letterSpacing = 0.336.sp, color = PC.ink)
                                }
                            }
                            Box(
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clickable { vm.deleteStyleSet(set.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("×", fontFamily = Jakarta, fontSize = 14.sp, color = PC.muted)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(13.dp))

        TokenPaletteSection(state = state, vm = vm)
        Spacer(Modifier.height(13.dp))

        PanelSectionHead("GRADIENT", "${gradAngle.roundToInt()}° · ${stops.size} STOPS")
        Spacer(Modifier.height(8.dp))
        GradientBar(stops = stops, angle = gradAngle)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            stops.forEach { s ->
                Text(
                    text = "${(s.offset * 100f).roundToInt()}% ${s.colorHex.removePrefix("#").uppercase(Locale.US)}",
                    fontFamily = Mono,
                    fontSize = 10.5.sp,
                    lineHeight = 15.8.sp,
                    letterSpacing = 0.204.sp,
                    color = PC.muted
                )
            }
        }
        if (storedGrad == null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "No stored gradient on the board. This one is built from the board's Primary and Accent tokens.",
                fontFamily = Jakarta,
                fontSize = 11.5.sp,
                lineHeight = 16.1.sp,
                color = PC.muted
            )
        }
        Spacer(Modifier.height(13.dp))

        PanelSectionHead("TYPE", family.uppercase(Locale.US))
        Spacer(Modifier.height(8.dp))
        // Web .st-spec: 65.8 px tall, Aa is a 59.63 × 43.2 px line box (54 px / 43.2 px
        // line-height). Compose keeps the font's natural ~65 dp line height, so center the
        // full line box in 43.2 dp and let the glyph overflow the line box like CSS does.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(65.8.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(PC.card)
                .border(0.8.dp, PC.line, RoundedCornerShape(13.dp))
                .padding(start = 12.dp, end = 12.dp, top = 10.8.dp, bottom = 11.8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.width(59.6.dp).height(43.2.dp),
                contentAlignment = Alignment.TopStart
            ) {
                Text(
                    text = "Aa",
                    fontFamily = Jakarta,
                    fontSize = 54.sp,
                    lineHeight = 43.2.sp,
                    fontWeight = FontWeight.ExtraBold,
                    // Same 400 advances as web; web st-aa tracking -0.06em = -3.24 px.
                    letterSpacing = (-3.24).sp,
                    color = PC.ink,
                    maxLines = 1,
                    // Unbounded width lets the whole "Aa" draw; the 59.6 dp wrapper keeps
                    // the label column at web's x (98.4 dp) without wrapping the "a".
                    modifier = Modifier
                        .offset(y = (-0.75).dp)
                        .wrapContentHeight(align = Alignment.CenterVertically, unbounded = true)
                        .wrapContentWidth(align = Alignment.Start, unbounded = true)
                )
            }
            Column(modifier = Modifier.weight(1f).padding(bottom = 2.dp)) {
                Text(
                    text = family,
                    fontFamily = Jakarta,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = PC.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "FROM ${typeStyles.size} REAL TEXT LAYER${if (typeStyles.size == 1) "" else "S"}",
                    fontFamily = Mono,
                    fontSize = 10.5.sp,
                    lineHeight = 15.8.sp,
                    letterSpacing = 0.275.sp,
                    color = PC.muted,
                    maxLines = 1
                )
            }
            Text(
                text = "${typeStyles.size} STYLES",
                fontFamily = Mono,
                fontSize = 10.5.sp,
                lineHeight = 15.8.sp,
                letterSpacing = 0.204.sp,
                color = PC.muted,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(PC.card)
                .border(0.8.dp, PC.line, RoundedCornerShape(10.dp))
                .padding(horizontal = 9.dp, vertical = 1.4.dp)
        ) {
            typeStyles.forEachIndexed { i, t ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(0.8.dp).background(PC.line))
                Row(
                    modifier = Modifier.fillMaxWidth().height(26.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = roleOf(t.size),
                        fontFamily = Jakarta,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight(t.weight.coerceIn(100, 900)),
                        color = PC.muted
                    )
                    Text(
                        text = "${t.size} / ${t.weight}",
                        fontFamily = Mono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = PC.ink
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            MockBtn(
                label = "Copy tokens",
                style = MockBtnStyle.CARD,
                pal = panelPal,
                onClick = {
                    val css = buildString {
                        append(":root {\n")
                        colors.forEach { (name, hex) ->
                            append("  --${name.lowercase(Locale.US)}: $hex;\n")
                        }
                        append("}")
                    }
                    clipboard.setText(AnnotatedString(css))
                    vm.announce("Style tokens copied")
                },
                modifier = Modifier.weight(1f),
                tag = "style_copy_tokens"
            )
            MockBtn(
                label = "Apply to board",
                style = MockBtnStyle.INK,
                pal = panelPal,
                onClick = {
                    vm.applyTokens(tokens)
                    vm.announce("Style tokens applied to the board")
                },
                modifier = Modifier.weight(1f),
                tag = "style_apply_board"
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(PC.card)
                .border(0.8.dp, PC.line, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "Live-sync tokens across all blocks",
                    fontFamily = Jakarta,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PC.ink
                )
                Text(
                    text = "Auto-updates token-bound layers & live HTML blocks on every artboard",
                    fontFamily = Jakarta,
                    fontSize = 10.5.sp,
                    color = PC.muted
                )
            }
            MockSwitch(
                on = state.liveTokenSyncEnabled,
                pal = panelPal,
                onClick = { vm.setLiveTokenSyncEnabled(!state.liveTokenSyncEnabled) },
                tag = "style_live_token_sync"
            )
        }
        Spacer(Modifier.height(8.dp))
        MockBtn(
            label = "Sync All Blocks Now",
            style = MockBtnStyle.CARD,
            pal = panelPal,
            onClick = { vm.syncTokensToAllBlocks() },
            modifier = Modifier.fillMaxWidth(),
            tag = "style_sync_all_blocks"
        )
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun PanelSectionHead(title: String, right: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = title.uppercase(Locale.US),
            fontFamily = Mono,
            fontSize = 11.sp,
            lineHeight = 13.5.sp,
            letterSpacing = 1.105.sp,
            fontWeight = FontWeight.Medium,
            color = PC.ink.copy(alpha = 0.82f),
            maxLines = 1
        )
        Text(
            text = right.uppercase(Locale.US),
            fontFamily = Mono,
            fontSize = 11.sp,
            lineHeight = 14.7.sp,
            letterSpacing = 0.6.sp,
            color = PC.muted,
            maxLines = 1
        )
    }
}

@Composable
private fun GradientBar(stops: List<GradientStop>, angle: Float) {
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .border(0.8.dp, PC.line, shape)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // CSS linear-gradient angle: 0deg points up, 90deg right.
            val rad = Math.toRadians(angle.toDouble())
            val dx = kotlin.math.sin(rad).toFloat()
            val dy = -kotlin.math.cos(rad).toFloat()
            val half = (kotlin.math.abs(dx) * w + kotlin.math.abs(dy) * h) / 2f
            val cx = w / 2f
            val cy = h / 2f
            val start = Offset(cx - dx * half, cy - dy * half)
            val end = Offset(cx + dx * half, cy + dy * half)
            val colorStops = stops.map { it.offset.coerceIn(0f, 1f) to hexArgb(it.colorHex) }.toTypedArray()
            drawRect(brush = Brush.linearGradient(colorStops = colorStops, start = start, end = end))
            stops.forEach { s ->
                val px = (s.offset.coerceIn(0f, 1f) * w) - 6.dp.toPx()
                val py = 20.dp.toPx()
                val r = 6.dp.toPx()
                val center = Offset(px + r, py + r)
                drawCircle(Color(0x1F0A0A0C), radius = r + 0.5.dp.toPx(), center = center)
                drawCircle(Color(0xBFFFFFFF), radius = r, center = center)
                drawCircle(PC.bg, radius = r, center = center, style = Stroke(2.dp.toPx()))
            }
        }
    }
}


/* ============================================================== TYPE STYLES (Phase G3) */

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun TypeStyleRow(
    name: String,
    meta: String,
    badge: String,
    a11y: String,
    tag: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag(tag)
            .semantics(mergeDescendants = true) { contentDescription = a11y }
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                fontFamily = Jakarta,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = PC.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = meta,
                fontFamily = Mono,
                fontSize = 10.sp,
                color = PC.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (badge.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(PC.accent.copy(alpha = 0.22f))
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badge,
                    fontFamily = Mono,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = PC.ink,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TypeStyleButton(
    label: String,
    a11y: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (primary) PC.accent else PC.card)
            .border(0.8.dp, if (primary) PC.accent else PC.line, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .testTag(tag)
            .semantics { contentDescription = a11y }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = Jakarta,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (primary) Color(0xFF17131C) else PC.ink,
            maxLines = 1
        )
    }
}

@Composable
private fun StyleEditField(
    label: String,
    value: String,
    a11y: String,
    tag: String,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    onChange: (String) -> Unit
) {
    Column(modifier = modifier) {
        Text(
            text = label.uppercase(Locale.US),
            fontFamily = Mono,
            fontSize = 9.sp,
            letterSpacing = 0.5.sp,
            color = PC.muted,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(top = 4.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(PC.bg)
                .border(0.8.dp, PC.line, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = value,
                onValueChange = { raw ->
                    if (numeric) onChange(raw.filter { ch -> ch.isDigit() || ch == '.' }.take(6))
                    else onChange(raw.take(24))
                },
                singleLine = true,
                textStyle = TextStyle(color = PC.ink, fontFamily = Jakarta, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(PC.ink),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = if (numeric) androidx.compose.ui.text.input.KeyboardType.Decimal else androidx.compose.ui.text.input.KeyboardType.Text
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(tag)
                    .semantics { contentDescription = a11y }
            )
        }
    }
}

@Composable
private fun StyleChoiceRow(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    tagPrefix: String,
    a11yPrefix: String,
    onSelect: (String) -> Unit
) {
    Column {
        Text(
            text = label.uppercase(Locale.US),
            fontFamily = Mono,
            fontSize = 9.sp,
            letterSpacing = 0.5.sp,
            color = PC.muted,
            maxLines = 1
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { (value, shown) ->
                val sel = value == selected
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) PC.accent.copy(alpha = 0.25f) else PC.bg)
                        .border(if (sel) 1.2.dp else 0.8.dp, if (sel) PC.accent else PC.line, RoundedCornerShape(10.dp))
                        .clickable { onSelect(value) }
                        .testTag("${tagPrefix}_$value")
                        .semantics { contentDescription = "$a11yPrefix $shown" }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = shown,
                        fontFamily = Jakarta,
                        fontSize = 11.5.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        color = PC.ink,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private val STYLE_WEIGHTS = listOf(
    "400" to "Regular", "500" to "Medium", "600" to "Semi", "700" to "Bold", "800" to "Heavy"
)
private val STYLE_ALIGNS = listOf("left" to "Left", "center" to "Center", "right" to "Right")
private val STYLE_CASES = listOf("none" to "None", "uppercase" to "UPPER", "lowercase" to "lower", "title" to "Title")

@Composable
private fun TypeStylesSection(state: StudioUiState, vm: StudioViewModel) {
    val selected = state.nodes.firstOrNull { it.id in state.selectedIds && it.type == NodeType.TEXT }
    var editingParagraph by remember { mutableStateOf<String?>(null) }
    var editingCharacter by remember { mutableStateOf<String?>(null) }
    var pendingParagraph by remember { mutableStateOf<String?>(null) }
    val cardShape = RoundedCornerShape(10.dp)
    PanelSectionHead("TYPE STYLES", "${state.paragraphStyles.size + state.characterStyles.size + state.groupStyles.size} SAVED")
    Spacer(Modifier.height(7.dp))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(PC.card)
            .border(0.8.dp, PC.line, cardShape)
            .padding(horizontal = 9.dp, vertical = 8.dp)
            .testTag("type_styles_section"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "PARAGRAPH STYLES",
            fontFamily = Mono,
            fontSize = 9.5.sp,
            letterSpacing = 0.6.sp,
            color = PC.muted
        )
        if (state.paragraphStyles.isEmpty()) {
            Text(
                text = "No paragraph styles yet. Select a text frame and make one from its settings.",
                fontFamily = Jakarta,
                fontSize = 11.5.sp,
                color = PC.muted
            )
        }
        state.paragraphStyles.forEachIndexed { i, st ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(0.8.dp).background(PC.line))
            val users = state.nodes.count { it.paragraphStyleId == st.id }
            val onFrame = selected?.paragraphStyleId == st.id
            val size = kotlin.math.round(st.fontSize).toInt()
            TypeStyleRow(
                name = st.name,
                meta = "$size px / ${st.fontWeight} / ${st.align} / spacing ${st.spaceBefore.toInt()}+${st.spaceAfter.toInt()} / $users frame${if (users == 1) "" else "s"}",
                badge = if (onFrame) "SELECTED FRAME" else "",
                a11y = "Paragraph style ${st.name}, $size pixels, weight ${st.fontWeight}, ${st.align} align, used by $users frames" +
                    (if (onFrame) ", used by the selected frame" else "") + ". Tap to apply, long press to edit.",
                tag = "para_style_row_${st.id}",
                onClick = { pendingParagraph = st.id },
                onLongClick = {
                    editingParagraph = st.id
                    editingCharacter = null
                }
            )
        }
        val pending = pendingParagraph?.let { id -> state.paragraphStyles.firstOrNull { it.id == id } }
        if (pending != null) {
            Text(
                text = "Apply ${pending.name}: keep or drop overrides?",
                fontFamily = Jakarta,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = PC.ink
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                com.example.inkstudio.engine.StyleOverrideChoice.entries.forEach { choice ->
                    TypeStyleButton(
                        label = choice.label,
                        a11y = "Apply ${pending.name}, ${choice.label}",
                        tag = "apply_para_${choice.name.lowercase()}",
                        onClick = {
                            vm.applyParagraphStyle(pending.id, choice)
                            pendingParagraph = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TypeStyleButton(
                label = "Next style",
                a11y = "Apply the Next Style of the selected frame",
                tag = "apply_next_style",
                onClick = { vm.applyNextParagraphStyle() },
                modifier = Modifier.weight(1f)
            )
            TypeStyleButton(
                label = "Apply chain",
                a11y = "Apply the style chain to the selected text frames",
                tag = "apply_style_chain",
                onClick = {
                    val start = selected?.paragraphStyleId ?: state.paragraphStyles.firstOrNull()?.id
                    if (start != null) vm.applyParagraphStyleSequence(start)
                },
                modifier = Modifier.weight(1f)
            )
            TypeStyleButton(
                label = "Clear local",
                a11y = "Clear local formatting but keep styles",
                tag = "clear_local_formatting",
                onClick = { vm.clearLocalFormatting() },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "CHARACTER STYLES",
            fontFamily = Mono,
            fontSize = 9.5.sp,
            letterSpacing = 0.6.sp,
            color = PC.muted
        )
        if (state.characterStyles.isEmpty()) {
            Text(
                text = "No character styles yet. Make one from the selected text frame's font, weight, size, tracking, case and colour.",
                fontFamily = Jakarta,
                fontSize = 11.5.sp,
                color = PC.muted
            )
        }
        state.characterStyles.forEachIndexed { i, st ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(0.8.dp).background(PC.line))
            val users = state.nodes.count { it.characterStyleId == st.id }
            val onFrame = selected?.characterStyleId == st.id
            val size = kotlin.math.round(st.fontSize).toInt()
            TypeStyleRow(
                name = st.name,
                meta = "${st.fontFamily} / $size px / ${st.fontWeight} / ${st.textTransform} / $users frame${if (users == 1) "" else "s"}",
                badge = if (onFrame) "SELECTED FRAME" else "",
                a11y = "Character style ${st.name}, ${st.fontFamily} $size pixels, weight ${st.fontWeight}, ${st.textTransform}, used by $users frames" +
                    (if (onFrame) ", used by the selected frame" else "") + ". Tap to apply, long press to edit.",
                tag = "char_style_row_${st.id}",
                onClick = { vm.applyCharacterStyle(st.id) },
                onLongClick = {
                    editingCharacter = st.id
                    editingParagraph = null
                }
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "GROUP STYLES",
                fontFamily = Mono,
                fontSize = 9.5.sp,
                letterSpacing = 0.6.sp,
                color = PC.muted
            )
            TypeStyleButton(
                label = "Group from selection",
                a11y = "Make a group style from the selected frame styles",
                tag = "new_group_style",
                onClick = { vm.newGroupStyleFromSelection() },
                modifier = Modifier.weight(0.6f)
            )
        }
        state.groupStyles.forEachIndexed { i, gs ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(0.8.dp).background(PC.line))
            TypeStyleRow(
                name = gs.name,
                meta = "${gs.paragraphStyleIds.size} paragraph / ${gs.characterStyleIds.size} character",
                badge = "",
                a11y = "Group style ${gs.name}. Tap to apply.",
                tag = "group_style_row_${gs.id}",
                onClick = { vm.applyGroupStyle(gs.id) },
                onLongClick = { }
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TypeStyleButton(
                label = "New paragraph style",
                a11y = "New paragraph style from the selected text frame",
                tag = "new_paragraph_style",
                primary = true,
                onClick = { vm.newParagraphStyleFromSelection() },
                modifier = Modifier.weight(1f)
            )
            TypeStyleButton(
                label = "New character style",
                a11y = "New character style from the selected text frame",
                tag = "new_character_style",
                onClick = { vm.newCharacterStyleFromSelection() },
                modifier = Modifier.weight(1f)
            )
        }
    }
    val pEdit = editingParagraph?.let { id -> state.paragraphStyles.firstOrNull { it.id == id } }
    if (pEdit != null) {
        Spacer(Modifier.height(8.dp))
        ParagraphStyleEditor(
            style = pEdit,
            onSave = { vm.updateParagraphStyle(it); editingParagraph = null },
            onCancel = { editingParagraph = null }
        )
    }
    val cEdit = editingCharacter?.let { id -> state.characterStyles.firstOrNull { it.id == id } }
    if (cEdit != null) {
        Spacer(Modifier.height(8.dp))
        CharacterStyleEditor(
            style = cEdit,
            onSave = { vm.updateCharacterStyle(it); editingCharacter = null },
            onCancel = { editingCharacter = null }
        )
    }
}

@Composable
private fun ParagraphStyleEditor(style: ParagraphStyle, onSave: (ParagraphStyle) -> Unit, onCancel: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    var name by remember(style.id) { mutableStateOf(style.name) }
    var size by remember(style.id) { mutableStateOf(style.fontSize.toString()) }
    var lineH by remember(style.id) { mutableStateOf(style.lineHeight.toString()) }
    var track by remember(style.id) { mutableStateOf(style.letterSpacingEm.toString()) }
    var before by remember(style.id) { mutableStateOf(style.spaceBefore.toString()) }
    var after by remember(style.id) { mutableStateOf(style.spaceAfter.toString()) }
    var colour by remember(style.id) { mutableStateOf(style.colorHex.orEmpty()) }
    var weight by remember(style.id) { mutableStateOf(style.fontWeight.toString()) }
    var align by remember(style.id) { mutableStateOf(style.align) }
    var basedOn by remember(style.id) { mutableStateOf(style.basedOnId.orEmpty()) }
    var nextStyle by remember(style.id) { mutableStateOf(style.nextStyleId.orEmpty()) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PC.card)
            .border(1.dp, PC.accent, shape)
            .padding(horizontal = 9.dp, vertical = 8.dp)
            .testTag("paragraph_style_editor"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "EDIT PARAGRAPH STYLE / ${style.fontFamily.uppercase(Locale.US)}",
            fontFamily = Mono,
            fontSize = 9.5.sp,
            letterSpacing = 0.6.sp,
            color = PC.muted
        )
        StyleEditField("Name", name, "Style name", "para_style_name") { name = it }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StyleEditField("Size px", size, "Style font size", "para_style_size", numeric = true, onChange = { size = it }, modifier = Modifier.weight(1f))
            StyleEditField("Line height", lineH, "Style line height", "para_style_line_height", numeric = true, onChange = { lineH = it }, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StyleEditField("Tracking em", track, "Style letter spacing", "para_style_tracking", numeric = true, onChange = { track = it }, modifier = Modifier.weight(1f))
            StyleEditField("Before", before, "Style space before", "para_style_space_before", numeric = true, onChange = { before = it }, modifier = Modifier.weight(1f))
            StyleEditField("After", after, "Style space after", "para_style_space_after", numeric = true, onChange = { after = it }, modifier = Modifier.weight(1f))
        }
        StyleChoiceRow("Weight", STYLE_WEIGHTS, weight, "para_style_weight", "Style weight") { weight = it }
        StyleChoiceRow("Align", STYLE_ALIGNS, align, "para_style_align", "Style align") { align = it }
        StyleEditField("Colour hex", colour, "Style colour hex", "para_style_colour") { colour = it }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StyleEditField("Based on id", basedOn, "Based on style id", "para_style_based_on", onChange = { basedOn = it }, modifier = Modifier.weight(1f))
            StyleEditField("Next style id", nextStyle, "Next style id", "para_style_next", onChange = { nextStyle = it }, modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TypeStyleButton(
                label = "Save style",
                a11y = "Save paragraph style and update every frame that uses it",
                tag = "para_style_save",
                primary = true,
                onClick = {
                    onSave(
                        style.copy(
                            name = name.trim().ifBlank { style.name },
                            fontWeight = weight.toIntOrNull() ?: style.fontWeight,
                            fontSize = (size.toFloatOrNull() ?: style.fontSize).coerceIn(8f, 96f),
                            lineHeight = (lineH.toFloatOrNull() ?: style.lineHeight).coerceIn(0.6f, 3f),
                            letterSpacingEm = (track.toFloatOrNull() ?: style.letterSpacingEm).coerceIn(-0.2f, 1f),
                            align = align,
                            colorHex = normalizeStyleHex(colour) ?: style.colorHex,
                            spaceBefore = (before.toFloatOrNull() ?: style.spaceBefore).coerceIn(0f, 200f),
                            spaceAfter = (after.toFloatOrNull() ?: style.spaceAfter).coerceIn(0f, 200f),
                            basedOnId = basedOn.trim().ifBlank { null },
                            nextStyleId = nextStyle.trim().ifBlank { null }
                        )
                    )
                },
                modifier = Modifier.weight(1f)
            )
            TypeStyleButton(
                label = "Cancel",
                a11y = "Cancel style edit",
                tag = "para_style_cancel",
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CharacterStyleEditor(style: CharacterStyle, onSave: (CharacterStyle) -> Unit, onCancel: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    var name by remember(style.id) { mutableStateOf(style.name) }
    var size by remember(style.id) { mutableStateOf(style.fontSize.toString()) }
    var track by remember(style.id) { mutableStateOf(style.letterSpacingEm.toString()) }
    var colour by remember(style.id) { mutableStateOf(style.colorHex.orEmpty()) }
    var weight by remember(style.id) { mutableStateOf(style.fontWeight.toString()) }
    var textCase by remember(style.id) { mutableStateOf(style.textTransform) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PC.card)
            .border(1.dp, PC.accent, shape)
            .padding(horizontal = 9.dp, vertical = 8.dp)
            .testTag("character_style_editor"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "EDIT CHARACTER STYLE / ${style.fontFamily.uppercase(Locale.US)}",
            fontFamily = Mono,
            fontSize = 9.5.sp,
            letterSpacing = 0.6.sp,
            color = PC.muted
        )
        StyleEditField("Name", name, "Style name", "char_style_name") { name = it }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StyleEditField("Size px", size, "Style font size", "char_style_size", numeric = true, onChange = { size = it }, modifier = Modifier.weight(1f))
            StyleEditField("Tracking em", track, "Style tracking", "char_style_tracking", numeric = true, onChange = { track = it }, modifier = Modifier.weight(1f))
        }
        StyleChoiceRow("Weight", STYLE_WEIGHTS, weight, "char_style_weight", "Style weight") { weight = it }
        StyleChoiceRow("Case", STYLE_CASES, textCase, "char_style_case", "Style case") { textCase = it }
        StyleEditField("Colour hex", colour, "Style colour hex", "char_style_colour") { colour = it }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TypeStyleButton(
                label = "Save style",
                a11y = "Save character style and update every frame that uses it",
                tag = "char_style_save",
                primary = true,
                onClick = {
                    onSave(
                        style.copy(
                            name = name.trim().ifBlank { style.name },
                            fontWeight = weight.toIntOrNull() ?: style.fontWeight,
                            fontSize = (size.toFloatOrNull() ?: style.fontSize).coerceIn(8f, 96f),
                            letterSpacingEm = (track.toFloatOrNull() ?: style.letterSpacingEm).coerceIn(-0.2f, 1f),
                            textTransform = textCase,
                            colorHex = normalizeStyleHex(colour) ?: style.colorHex
                        )
                    )
                },
                modifier = Modifier.weight(1f)
            )
            TypeStyleButton(
                label = "Cancel",
                a11y = "Cancel style edit",
                tag = "char_style_cancel",
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Accepts #RGB or #RRGGBB and returns it in upper case, or null when it is not a colour. */
private fun normalizeStyleHex(raw: String): String? {
    val t = raw.trim()
    return when {
        Regex("^#[0-9a-fA-F]{6}$").matches(t) -> t.uppercase(Locale.US)
        Regex("^#[0-9a-fA-F]{3}$").matches(t) -> ("#" + t.drop(1).map { "$it$it" }.joinToString("")).uppercase(Locale.US)
        else -> null
    }
}
