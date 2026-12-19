package com.example.inkstudio.ui.sheets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.ExportFiles
import com.example.inkstudio.data.ProjectStore
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.BooleanOp
import com.example.inkstudio.model.EasingType
import com.example.inkstudio.model.Keyframe
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.MotionAtomType
import com.example.inkstudio.model.NodeConstraints
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/* ============================ INSPECTOR ============================ */

@Composable
private fun InspectorHead(
    pal: WebSheetPalette,
    name: String,
    sub: String,
    pct: String,
    icon: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(pal.card)
                .border(1.dp, pal.line, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) { icon() }
        Column(Modifier.weight(1f).widthIn(min = 0.dp)) {
            Text(
                text = name,
                fontFamily = Jakarta,
                fontSize = 10.sp,
                fontWeight = FontWeight(750),
                letterSpacing = (-0.15).sp,
                color = pal.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = sub,
                fontFamily = FontFamily.Monospace,
                fontSize = 5.7.sp,
                letterSpacing = 0.57.sp,
                color = pal.muted,
                maxLines = 1
            )
        }
        Text(
            text = pct,
            fontFamily = FontFamily.Monospace,
            fontSize = 6.4.sp,
            color = pal.muted
        )
    }
}

@Composable
private fun InspectorBoardIcon(pal: WebSheetPalette) {
    Canvas(Modifier.size(15.dp)) {
        val s = size.width / 24f
        val st = Stroke(2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRect(pal.ink, Offset(4f * s, 4f * s), Size(16f * s, 16f * s), style = st)
        drawLine(pal.ink, Offset(4f * s, 10f * s), Offset(20f * s, 10f * s), 2f * s)
        drawLine(pal.ink, Offset(10f * s, 10f * s), Offset(10f * s, 20f * s), 2f * s)
    }
}

@Composable
private fun InspectorLayerIcon(pal: WebSheetPalette) {
    Canvas(Modifier.size(15.dp)) {
        val s = size.width / 24f
        val st = Stroke(1.8f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            pal.ink, Offset(8f * s, 3f * s), Size(12f * s, 15f * s),
            CornerRadius(2f * s, 2f * s), style = st
        )
        val p = Path().apply {
            moveTo(4f * s, 7f * s)
            lineTo(4f * s, 19f * s)
            quadraticBezierTo(4f * s, 21f * s, 6f * s, 21f * s)
            lineTo(16f * s, 21f * s)
        }
        drawPath(p, pal.ink, style = st)
    }
}

@Composable
private fun InspectorMultiIcon(pal: WebSheetPalette) {
    Canvas(Modifier.size(15.dp)) {
        val s = size.width / 24f
        val st = Stroke(2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRect(pal.ink, Offset(4f * s, 4f * s), Size(11f * s, 11f * s), style = st)
        drawRect(pal.ink, Offset(9f * s, 9f * s), Size(11f * s, 11f * s), style = st)
    }
}

@Composable
private fun WebFieldBox(
    label: String,
    value: String,
    pal: WebSheetPalette,
    modifier: Modifier = Modifier,
    editable: Boolean = false,
    onValue: (Float) -> Unit = {},
    numeric: Boolean = true,
    tag: String = ""
) {
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(9.dp)
    Column(
        modifier = modifier
            .height(33.dp)
            .clip(shape)
            .background(pal.card)
            .border(1.dp, pal.line, shape)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label.uppercase(Locale.US),
            fontFamily = FontFamily.Monospace,
            fontSize = 5.3.sp,
            lineHeight = 6.36.sp,
            letterSpacing = 0.53.sp,
            color = pal.muted,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        if (editable) {
            var text by remember(value) { mutableStateOf(value) }
            BasicTextField(
                value = text,
                onValueChange = { raw ->
                    text = raw
                    raw.toFloatOrNull()?.let(onValue)
                },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 7.8.sp,
                    lineHeight = 9.4.sp,
                    fontWeight = FontWeight.Medium,
                    color = pal.ink
                ),
                cursorBrush = SolidColor(pal.lav),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text(
                text = value,
                fontFamily = FontFamily.Monospace,
                fontSize = 7.8.sp,
                lineHeight = 9.4.sp,
                fontWeight = FontWeight.Medium,
                color = pal.ink,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VectorBoolIcon(op: BooleanOp, ink: Color, bgCard: Color, palBg: Color) {
    Canvas(Modifier.size(15.dp)) {
        val s = size.width / 24f
        val sw = 1.5f * s
        val st = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val r = CornerRadius(2f * s, 2f * s)
        val a = Offset(4f * s, 4f * s)
        val b = Offset(9f * s, 9f * s)
        val sz = Size(11f * s, 11f * s)
        when (op) {
            BooleanOp.UNION -> {
                drawRoundRect(ink, a, sz, r, style = st)
                drawRoundRect(ink, b, sz, r, style = st)
            }
            BooleanOp.SUBTRACT -> {
                drawRoundRect(ink, a, sz, r, style = st)
                drawRoundRect(ink, b, sz, r, style = Stroke(sw))
                drawRect(ink.copy(alpha = 0.22f), b, sz)
            }
            BooleanOp.INTERSECT -> {
                val dashed = PathEffect.dashPathEffect(floatArrayOf(2.5f * s, 2.5f * s))
                drawRoundRect(ink, a, sz, r, style = Stroke(sw, pathEffect = dashed))
                drawRoundRect(ink, b, sz, r, style = Stroke(sw, pathEffect = dashed))
                drawRect(ink, b, Size(6f * s, 6f * s))
            }
            BooleanOp.EXCLUDE -> {
                drawRoundRect(ink, a, sz, r, style = st)
                drawRoundRect(ink, b, sz, r, style = st)
                drawRect(ink.copy(alpha = 0.22f), b, sz)
                drawRect(palBg, b, Size(6f * s, 6f * s))
            }
        }
    }
}

@Composable
internal fun WebInspectorTabB(
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    selectedNode: SceneNode?,
    modifier: Modifier = Modifier
) {
    val selectedNodes = state.nodes.filter { it.id in state.selectedIds }
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(bottom = 32.dp)
    ) {
        if (selectedNodes.size == 1 && selectedNode != null) {
            val isTrueSource = !selectedNode.htmlBlockId.isNullOrBlank() && selectedNode.benchoBlock.isNullOrBlank()
            if (isTrueSource) {
                TrueSourceCard(selectedNode, pal, vm)
                Spacer(Modifier.height(20.dp))
            }
            val pick = state.atomPick
            if (pick != null && pick.nodeId == selectedNode.id) {
                BlockPieceCard(pick, selectedNode, pal, vm)
                Spacer(Modifier.height(20.dp))
            }
            if (isVectorType(selectedNode.type)) {
                WebVectorInspector(selectedNode, state, vm, pal)
            } else {
                WebLayerInspector(selectedNode, state, vm, pal)
            }
        } else if (selectedNodes.isEmpty()) {
            InspectorHead(
                pal = pal,
                name = "No layer selected",
                sub = "BOARD · ${Math.round(state.artboard.width)} × ${Math.round(state.artboard.height)}",
                pct = "100%",
                icon = { InspectorBoardIcon(pal) }
            )
            Spacer(Modifier.height(10.dp))
            WebSecRow("POSITION & SIZE", "FRAME 01", pal, top = 0.dp)
            val ab = state.artboard
            val fields = listOf(
                "X" to Math.round(ab.x).toString(),
                "Y" to Math.round(ab.y).toString(),
                "WIDTH" to Math.round(ab.width).toString(),
                "HEIGHT" to Math.round(ab.height).toString(),
                "ROTATION" to "0°",
                "RADIUS" to Math.round(ab.radius).toString()
            )
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                fields.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { (label, value) ->
                            WebFieldBox(label, value, pal, Modifier.weight(1f), tag = "inspector_board_${label.lowercase(Locale.US)}")
                        }
                    }
                }
            }
            WebNote(
                "Select a layer on the board to see its real position, size, effects and fill.",
                pal,
                Modifier.padding(top = 8.dp)
            )
        } else {
            val count = selectedNodes.size
            InspectorHead(
                pal = pal,
                name = "$count layers",
                sub = "MULTI-SELECTION",
                pct = "100%",
                icon = { InspectorMultiIcon(pal) }
            )
            Spacer(Modifier.height(10.dp))
            val actions = mutableListOf<Pair<String, () -> Unit>>()
            actions += "Duplicate" to { vm.duplicateSelected() }
            actions += "Group" to { vm.groupSelected() }
            actions += "Ungroup" to { vm.ungroupSelected() }
            actions += "Delete" to { vm.deleteSelected() }
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                actions.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        row.forEach { (label, action) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(pal.card)
                                    .border(1.dp, pal.line, RoundedCornerShape(8.dp))
                                    .clickable { action() }
                                    .testTag("inspector_action_${label.lowercase(Locale.US)}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = Jakarta,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (label == "Delete") Color(0xFFF28B8B) else pal.ink
                                )
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            WebNote(
                "One layer at a time shows the full inspector. Use Duplicate or Group here.",
                pal,
                Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun WebVectorInspector(
    node: SceneNode,
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette
) {
    val parsed = VectorMath.nodeToAnchors(node)
    val anchors = if (!node.anchors.isNullOrEmpty()) node.anchors!! else parsed.first
    val closed = if (!node.anchors.isNullOrEmpty()) node.closed else parsed.second
    val curves = anchors.count { a ->
        hypot(a.outX - a.x, a.outY - a.y) > 0.6f || hypot(a.inX - a.x, a.inY - a.y) > 0.6f
    }
    val subpaths = 1
    val fillColor = node.fill.gradient?.stops?.firstOrNull()?.colorHex?.takeIf { it.startsWith("#") }
        ?: node.fill.solidHex.takeIf { it.startsWith("#") } ?: "#638BFF"
    val strokeColor = if (isHex6(node.strokeHex) && node.strokeHex != "#000000") node.strokeHex else "#638BFF"
    val activeOp = when {
        node.name.lowercase(Locale.US).startsWith("union") -> BooleanOp.UNION
        node.name.lowercase(Locale.US).startsWith("subtract") -> BooleanOp.SUBTRACT
        node.name.lowercase(Locale.US).startsWith("intersect") -> BooleanOp.INTERSECT
        node.name.lowercase(Locale.US).startsWith("exclude") -> BooleanOp.EXCLUDE
        else -> null
    }

    MockTitle(
        text = "Pull the vertices.",
        sub = "${anchors.size} nodes on one ${if (closed) "closed" else "open"} path. Handles stay round, booleans stay live.",
        pal = pal
    )
    Spacer(Modifier.height(8.dp))
    val stageShape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(188.dp)
            .clip(stageShape)
            .background(pal.card)
            .border(1.dp, pal.line, stageShape)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val step = 12.dp.toPx()
            val dot = 0.7.dp.toPx()
            val gridColor = mockLine2(pal).copy(alpha = 0.7f)
            var gy = step / 2f
            while (gy < size.height) {
                var gx = step / 2f
                while (gx < size.width) {
                    drawCircle(gridColor, radius = dot, center = Offset(gx, gy))
                    gx += step
                }
                gy += step
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            val w = max(node.width, 8f)
            val h = max(node.height, 8f)
            val vw = w + 36f
            val vh = h + 36f
            val scale = min(size.width / vw, size.height / vh)
            val ox = (size.width - vw * scale) / 2f
            val oy = (size.height - vh * scale) / 2f
            fun mx(x: Float) = ox + (x + 18f) * scale
            fun my(y: Float) = oy + (y + 18f) * scale
            val mapped = anchors.map { a ->
                a.copy(
                    x = mx(a.x), y = my(a.y),
                    inX = mx(a.inX), inY = my(a.inY),
                    outX = mx(a.outX), outY = my(a.outY)
                )
            }
            val path = VectorMath.buildComposePath(mapped, closed, node.cornerRadius * scale)
            val fill = colorFromHex(fillColor, Color(0xFF638BFF))
            val stroke = colorFromHex(strokeColor, Color(0xFF638BFF))
            if (closed) drawPath(path, fill.copy(alpha = 0.16f))
            drawPath(
                path, stroke,
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            anchors.forEach { a ->
                val curved = hypot(a.outX - a.x, a.outY - a.y) > 0.6f || hypot(a.inX - a.x, a.inY - a.y) > 0.6f
                if (curved) {
                    val handle = Color(0x8CF2EEE6)
                    drawLine(handle, Offset(mx(a.x), my(a.y)), Offset(mx(a.inX), my(a.inY)), 1.dp.toPx())
                    drawLine(handle, Offset(mx(a.x), my(a.y)), Offset(mx(a.outX), my(a.outY)), 1.dp.toPx())
                }
                val sq = 10f * scale
                val cx = mx(a.x)
                val cy = my(a.y)
                drawRoundRect(
                    pal.bg, Offset(cx - sq / 2f, cy - sq / 2f), Size(sq, sq),
                    CornerRadius(1.5f * scale, 1.5f * scale)
                )
                drawRoundRect(
                    stroke, Offset(cx - sq / 2f, cy - sq / 2f), Size(sq, sq),
                    CornerRadius(1.5f * scale, 1.5f * scale),
                    style = Stroke(1.5.dp.toPx())
                )
                if (hypot(a.outX - a.x, a.outY - a.y) > 0.6f) {
                    val p = Offset(mx(a.outX), my(a.outY))
                    drawCircle(stroke, 3.4f * scale, p)
                    drawCircle(pal.bg, 3.4f * scale, p, style = Stroke(1.2.dp.toPx()))
                }
                if (hypot(a.inX - a.x, a.inY - a.y) > 0.6f) {
                    val p = Offset(mx(a.inX), my(a.inY))
                    drawCircle(stroke, 3.4f * scale, p)
                    drawCircle(pal.bg, 3.4f * scale, p, style = Stroke(1.2.dp.toPx()))
                }
            }
        }
        // HUD
        Row(
            modifier = Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                Triple("NODE", false) {
                    vm.selectTool(ToolId.SELECT)
                    vm.openSheet(null)
                },
                Triple("DIRECT", true) {
                    vm.selectTool(ToolId.DIRECT_SELECT)
                    vm.openSheet(null)
                },
                Triple("PEN", false) {
                    vm.selectTool(ToolId.PEN)
                    vm.openSheet(null)
                    vm.announce("Pen tool active — tap points on canvas")
                }
            ).forEach { (label, on, action) ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (on) Color(0xFF638BFF) else pal.bg)
                        .border(1.dp, if (on) Color.Transparent else pal.line, RoundedCornerShape(5.dp))
                        .clickable { action() }
                        .padding(horizontal = 4.dp, vertical = 2.5.dp)
                        .testTag("vector_hud_${label.lowercase(Locale.US)}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 5.4.sp,
                        letterSpacing = 0.432.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (on) Color(0xFF08102A) else pal.muted
                    )
                }
            }
        }
        Text(
            text = "100%",
            fontFamily = FontFamily.Monospace,
            fontSize = 5.4.sp,
            color = pal.muted,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 7.dp)
        )
    }
    Spacer(Modifier.height(9.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        listOf(
            "NODES" to anchors.size,
            "CURVES" to curves,
            "SUBPATHS" to subpaths
        ).forEach { (label, value) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.card)
                    .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    text = label,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 5.2.sp,
                    letterSpacing = 0.52.sp,
                    color = pal.muted
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = value.toString(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Medium,
                    color = pal.ink
                )
            }
        }
    }

    WebSecRow("BOOLEAN", if (node.name.contains("Path")) "LIVE PATH" else "SELECT 2+", pal)
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(
            BooleanOp.UNION to "UNION",
            BooleanOp.SUBTRACT to "SUBTRACT",
            BooleanOp.INTERSECT to "INTERSECT",
            BooleanOp.EXCLUDE to "EXCLUDE"
        ).forEach { (op, label) ->
            val on = activeOp == op
            val shape = RoundedCornerShape(10.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(shape)
                    .background(if (on) mockCard2(pal) else pal.card)
                    .border(1.dp, if (on) mockLine2(pal) else pal.line, shape)
                    .clickable { vm.applyBooleanOp(op) }
                    .testTag("vector_bool_${op.name.lowercase(Locale.US)}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                VectorBoolIcon(op, pal.ink, mockCard2(pal), pal.bg)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = label,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 5.4.sp,
                    letterSpacing = 0.324.sp,
                    color = if (on) pal.ink else pal.muted,
                    maxLines = 1
                )
            }
        }
    }

    WebSecRow("GEOMETRY", "PX", pal)
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        val rows = listOf(
            listOf(Triple("X", "x", 0f), Triple("Y", "y", 0f)),
            listOf(Triple("WIDTH", "width", 1f), Triple("HEIGHT", "height", 1f)),
            listOf(Triple("RADIUS", "cornerRadius", 0f), null)
        )
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                row.forEach { field ->
                    if (field == null) {
                        WebFieldBox("POINTS", anchors.size.toString(), pal, Modifier.weight(1f), tag = "vector_field_points")
                    } else {
                        val (label, key, minV) = field
                        val value = when (key) {
                            "x" -> node.x
                            "y" -> node.y
                            "width" -> node.width
                            "height" -> node.height
                            else -> node.cornerRadius
                        }
                        WebFieldBox(
                            label = label,
                            value = Math.round(value).toString(),
                            pal = pal,
                            modifier = Modifier.weight(1f),
                            editable = true,
                            onValue = { raw ->
                                val v = max(minV, raw)
                                vm.updateSelectedNode(true) { n ->
                                    when (key) {
                                        "x" -> n.copy(x = v)
                                        "y" -> n.copy(y = v)
                                        "width" -> n.copy(width = v)
                                        "height" -> n.copy(height = v)
                                        else -> n.copy(cornerRadius = v)
                                    }
                                }
                            },
                            tag = "vector_field_${label.lowercase(Locale.US)}"
                        )
                    }
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        MockBtn(
            label = "Edit points",
            style = MockBtnStyle.CARD,
            pal = pal,
            onClick = {
                vm.selectTool(ToolId.DIRECT_SELECT)
                vm.openSheet(null)
                vm.announce("Direct Select — pull any vertex or handle")
            },
            modifier = Modifier.weight(1f),
            tag = "vector_edit_points"
        )
        MockBtn(
            label = if (closed) "Open path" else "Close path",
            style = MockBtnStyle.INK,
            pal = pal,
            onClick = {
                vm.updateSelectedNode(true) { n ->
                    n.copy(closed = !closed, anchors = anchors)
                }
            },
            modifier = Modifier.weight(1f),
            tag = "vector_toggle_closed"
        )
    }
}

@Composable
private fun WebLayerInspector(
    node: SceneNode,
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette
) {
    val artboard = state.artboard
    val typeLabel = if (node.type == NodeType.COMPONENT) "CARD" else node.type.name
    InspectorHead(
        pal = pal,
        name = node.name,
        sub = "$typeLabel · 1 ITEM",
        pct = "${Math.round(node.opacity * 100)}%",
        icon = { InspectorLayerIcon(pal) }
    )
    Spacer(Modifier.height(10.dp))

    WebSecRow("POSITION & SIZE", "FRAME 01", pal, top = 0.dp)
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val fields = listOf(
            Triple("X", "x", 0f),
            Triple("Y", "y", 0f),
            Triple("WIDTH", "width", 1f),
            Triple("HEIGHT", "height", 1f),
            Triple("ROTATION", "rotation", 0f),
            Triple("RADIUS", "cornerRadius", 0f)
        )
        fields.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (label, key, minV) ->
                    val value = when (key) {
                        "x" -> node.x
                        "y" -> node.y
                        "width" -> node.width
                        "height" -> node.height
                        "rotation" -> node.rotation
                        else -> node.cornerRadius
                    }
                    WebFieldBox(
                        label = label,
                        value = Math.round(value).toString(),
                        pal = pal,
                        modifier = Modifier.weight(1f),
                        editable = true,
                        onValue = { raw ->
                            val v = max(minV, raw)
                            vm.updateSelectedNode(true) { n ->
                                when (key) {
                                    "x" -> n.copy(x = v)
                                    "y" -> n.copy(y = v)
                                    "width" -> n.copy(width = v)
                                    "height" -> n.copy(height = v)
                                    "rotation" -> n.copy(rotation = v)
                                    else -> n.copy(cornerRadius = v)
                                }
                            }
                        },
                        tag = "inspector_field_${label.lowercase(Locale.US)}"
                    )
                }
            }
        }
    }

    WebSecRow("CONSTRAINTS", "PINS", pal)
    Column(
        modifier = webCardModifier(pal, 13, 7).padding(horizontal = 11.dp, vertical = 10.dp)
    ) {
        val cur = node.constraints
        val curH = cur?.h ?: "fixed"
        val curV = cur?.v ?: "fixed"
        val leftD = cur?.left ?: node.x
        val rightD = cur?.right ?: (artboard.width - node.x - node.width)
        val topD = cur?.top ?: node.y
        val bottomD = cur?.bottom ?: (artboard.height - node.y - node.height)
        fun setConstraint(h: String = curH, v: String = curV) {
            vm.updateSelectedNode(true) { n ->
                n.copy(
                    constraints = NodeConstraints(
                        h = h, v = v,
                        left = n.x,
                        right = artboard.width - n.x - n.width,
                        top = n.y,
                        bottom = artboard.height - n.y - n.height
                    )
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp, 40.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(mockCard2(pal))
                    .border(1.dp, mockLine2(pal), RoundedCornerShape(6.dp))
            ) {
                listOf(
                    Triple(curH == "left", (-4).dp, 16.5.dp),
                    Triple(curH == "right", 55.dp, 16.5.dp),
                    Triple(curV == "top", 25.5.dp, (-4).dp),
                    Triple(curV == "bottom", 25.5.dp, 37.dp)
                ).forEach { (on, px, py) ->
                    Box(
                        modifier = Modifier
                            .offset(x = px, y = py)
                            .size(7.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (on) mockCobalt(pal) else pal.bg)
                            .border(1.dp, if (on) mockCobalt(pal) else pal.muted, RoundedCornerShape(2.dp))
                    )
                }
            }
            Column(Modifier.weight(1f).widthIn(min = 0.dp)) {
                val hLabel = when (curH) {
                    "left" -> "Left"; "right" -> "Right"; "center" -> "Center"; else -> "Fixed"
                }
                val vLabel = when (curV) {
                    "top" -> "Top"; "bottom" -> "Bottom"; "center" -> "Center"; else -> "Fixed"
                }
                val hPhrase = when (curH) {
                    "left" -> "${Math.round(leftD)} from the left"
                    "right" -> "${Math.round(rightD)} from the right"
                    "center" -> "centered horizontally"
                    else -> "fixed in width"
                }
                val vPhrase = when (curV) {
                    "top" -> "${Math.round(topD)} from the top"
                    "bottom" -> "${Math.round(bottomD)} from the bottom"
                    "center" -> "centered vertically"
                    else -> "fixed in height"
                }
                val desc = when {
                    curH == "fixed" && curV == "fixed" ->
                        "This layer keeps its exact position and size on every frame."
                    curH == "left" && curV == "top" ->
                        "Keep this layer ${Math.round(leftD)} from the left and ${Math.round(topD)} from the top. Width and height stay fixed."
                    else -> "Keep this layer $hPhrase and $vPhrase."
                }
                Text(
                    text = "$hLabel · $vLabel",
                    fontFamily = Jakarta,
                    fontSize = 8.2.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight(650),
                    color = pal.ink,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = desc,
                    fontFamily = Jakarta,
                    fontSize = 7.sp,
                    lineHeight = 9.45.sp,
                    color = pal.muted
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("fixed" to "Fixed", "left" to "Pin left", "right" to "Right", "center" to "Center").forEach { (hPin, label) ->
                MockPill(
                    label = label,
                    on = curH == hPin,
                    pal = pal,
                    onClick = { setConstraint(h = hPin, v = curV) },
                    modifier = Modifier.weight(1f),
                    tag = "constraint_h_$hPin"
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("fixed" to "Fixed", "top" to "Pin top", "bottom" to "Bottom", "center" to "Center").forEach { (vPin, label) ->
                MockPill(
                    label = label,
                    on = curV == vPin,
                    pal = pal,
                    onClick = { setConstraint(h = curH, v = vPin) },
                    modifier = Modifier.weight(1f),
                    tag = "constraint_v_$vPin"
                )
            }
        }
        Text(
            text = "Strides L ${Math.round(leftD)} · R ${Math.round(rightD)} · T ${Math.round(topD)} · B ${Math.round(bottomD)}",
            fontFamily = FontFamily.Monospace,
            fontSize = 5.6.sp,
            lineHeight = 8.sp,
            letterSpacing = 0.336.sp,
            color = pal.muted,
            modifier = Modifier.padding(top = 7.dp)
        )
    }

    // Status card (web capability, kept in the mockup row language)
    Column(
        modifier = webCardModifier(pal, 13, 7).padding(horizontal = 11.dp, vertical = 4.dp)
    ) {
        InspectorStatusRow("Position", pal, first = true) {
            Text(
                text = "Absolute · X ${Math.round(node.x)} / Y ${Math.round(node.y)}",
                fontFamily = FontFamily.Monospace,
                fontSize = 6.2.sp,
                letterSpacing = 0.372.sp,
                color = pal.ink,
                maxLines = 1
            )
        }
        InspectorStatusRow("Locked", pal, first = false) {
            MockSwitch(node.locked, pal, { vm.updateSelectedNode(true) { it.copy(locked = !it.locked) } }, "inspector_locked")
        }
        InspectorStatusRow("Visible", pal, first = false) {
            MockSwitch(node.visible, pal, { vm.updateSelectedNode(true) { it.copy(visible = !it.visible) } }, "inspector_visible")
        }
    }

    WebSecRow("EFFECTS", "${node.effects.size} ON", pal)
    Column(
        modifier = webCardModifier(pal, 13, 7).padding(horizontal = 11.dp, vertical = 4.dp)
    ) {
        if (node.effects.isEmpty()) {
            Box(Modifier.padding(vertical = 7.dp)) {
                WebNote("No effects on this layer.", pal)
            }
        } else {
            node.effects.forEachIndexed { idx, eff ->
                if (idx > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    val heat = eff.id.contains("heat", true) || eff.id.contains("thermal", true)
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                Brush.linearGradient(
                                    if (heat) listOf(Color(0xFFFF8A3D), Color(0xFFFB4F8F))
                                    else listOf(Color(0x80E2B6F6), Color(0x59638BFF)),
                                    start = Offset(0f, 0f), end = Offset(22f, 22f)
                                )
                            )
                            .border(1.dp, pal.line, RoundedCornerShape(7.dp))
                    )
                    Column(Modifier.weight(1f).widthIn(min = 0.dp)) {
                        Text(
                            text = eff.id.split("-").joinToString(" ") { w ->
                                w.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
                            },
                            fontFamily = Jakarta,
                            fontSize = 7.8.sp,
                            lineHeight = 10.sp,
                            fontWeight = FontWeight(650),
                            color = pal.ink,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = "MOTION EFFECT",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 5.5.sp,
                            lineHeight = 7.sp,
                            letterSpacing = 0.33.sp,
                            color = pal.muted,
                            maxLines = 1
                        )
                    }
                    MockSwitch(true, pal, {
                        vm.updateSelectedNode(true) { n -> n.copy(effects = n.effects.filter { it != eff }) }
                    }, "inspector_effect_${eff.id}")
                }
            }
        }
    }

    // Fill & stroke
    WebSecRow("FILL & STROKE", "1 / 1", pal)
    Column(
        modifier = webCardModifier(pal, 13, 7).padding(horizontal = 11.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 26.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                ColorSwatch(
                    hex = node.fill.solidHex,
                    pal = pal,
                    tag = "inspector_fill_swatch",
                    onPick = { hex -> vm.updateSelectedNode(true) { it.copy(fill = it.fill.copy(solidHex = hex)) } }
                )
                Text(
                    text = if (node.fill.gradient != null) "gradient" else node.fill.solidHex,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 6.sp,
                    letterSpacing = 0.36.sp,
                    color = pal.muted,
                    maxLines = 1
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                InlineNumberField(
                    value = Math.round(node.opacity * 100).toString(),
                    pal = pal,
                    width = 28.dp,
                    tag = "inspector_opacity",
                    onValue = { raw ->
                        val v = raw.coerceIn(0f, 100f) / 100f
                        vm.updateSelectedNode(true) { it.copy(opacity = v) }
                    }
                )
                Text("%", fontFamily = FontFamily.Monospace, fontSize = 6.2.sp, letterSpacing = 0.372.sp, color = pal.ink)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 26.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                if (node.strokeWidth > 0f) {
                    ColorSwatch(
                        hex = node.strokeHex,
                        pal = pal,
                        tag = "inspector_stroke_swatch",
                        onPick = { hex -> vm.updateSelectedNode(true) { it.copy(strokeHex = hex) } }
                    )
                    Text(
                        text = node.strokeHex,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 6.sp,
                        letterSpacing = 0.36.sp,
                        color = pal.muted,
                        maxLines = 1
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .border(1.dp, mockLine2(pal), RoundedCornerShape(5.dp))
                    )
                    Text(
                        text = "NO STROKE",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 6.sp,
                        letterSpacing = 0.36.sp,
                        color = pal.muted,
                        maxLines = 1
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                InlineNumberField(
                    value = Math.round(node.strokeWidth).toString(),
                    pal = pal,
                    width = 28.dp,
                    tag = "inspector_stroke_width",
                    onValue = { raw ->
                        val v = raw.coerceAtLeast(0f)
                        vm.updateSelectedNode(true) { it.copy(strokeWidth = v) }
                    }
                )
                Text("PX", fontFamily = FontFamily.Monospace, fontSize = 6.2.sp, letterSpacing = 0.372.sp, color = pal.muted)
            }
        }
    }
}

@Composable
private fun InspectorStatusRow(
    label: String,
    pal: WebSheetPalette,
    first: Boolean,
    trailing: @Composable () -> Unit
) {
    if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 29.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = Jakarta,
            fontSize = 7.8.sp,
            color = pal.muted
        )
        trailing()
    }
}

@Composable
private fun SmallToggle(label: String, pressed: Boolean, pal: WebSheetPalette, onClick: () -> Unit, tag: String) {
    Box(
        modifier = Modifier
            .height(20.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (pressed) pal.ink else Color.Transparent)
            .border(1.dp, if (pressed) Color.Transparent else pal.line, RoundedCornerShape(5.dp))
            .clickable { onClick() }
            .padding(horizontal = 7.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 5.8.sp,
            color = if (pressed) pal.bg else pal.muted
        )
    }
}

@Composable
private fun ColorSwatch(hex: String, pal: WebSheetPalette, tag: String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(colorFromHex(hex, Color.Black))
                .border(1.dp, mockLine2(pal), RoundedCornerShape(5.dp))
                .clickable { open = true }
                .testTag(tag)
        )
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier = Modifier.background(pal.surface)
        ) {
            HEX_PRESETS.forEach { preset ->
                DropdownMenuItem(
                    text = { Text(preset, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = pal.ink) },
                    onClick = {
                        open = false
                        onPick(preset)
                    }
                )
            }
        }
    }
}

@Composable
private fun InlineNumberField(
    value: String,
    pal: WebSheetPalette,
    width: Dp,
    tag: String,
    onValue: (Float) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var text by remember(value) { mutableStateOf(value) }
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .width(width)
            .height(18.dp)
            .clip(shape)
            .background(pal.bg)
            .border(1.dp, pal.line, shape)
            .padding(horizontal = 3.dp, vertical = 2.dp)
            .testTag(tag),
        contentAlignment = Alignment.CenterStart
    ) {
        BasicTextField(
            value = text,
            onValueChange = { raw ->
                text = raw
                raw.toFloatOrNull()?.let(onValue)
            },
            singleLine = true,
            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 6.2.sp, lineHeight = 8.sp, color = pal.muted),
            cursorBrush = SolidColor(pal.lav),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/* ================================ EXPORT ================================ */

@Composable
private fun InlineColorRow(label: String, value: String, pal: WebSheetPalette) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 6.4.sp,
            letterSpacing = 0.896.sp,
            color = pal.muted
        )
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontSize = 7.sp,
            letterSpacing = 0.28.sp,
            color = pal.ink
        )
    }
}

@Composable
internal fun WebExportTab(
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fontResolver = LocalFontFamilyResolver.current
    val textMeasurer = remember(fontResolver) {
        TextMeasurer(fontResolver, Density(1f, 1f), LayoutDirection.Ltr)
    }
    var xpFormat by remember { mutableStateOf("poster") }
    var output by remember { mutableStateOf<WebCodeOutput?>(null) }
    val poster = rememberPosterBitmap(state)
    val artboard = state.artboard

    fun sharePoster(shareTitle: String) {
        scope.launch {
            val file = runCatching {
                ExportFiles.posterFile(
                    context = context,
                    artboard = artboard,
                    nodes = state.nodes,
                    themeDark = state.themeDark,
                    timeMs = state.motion.currentTimeMs,
                    textMeasurer = textMeasurer
                )
            }.getOrNull()
            if (file != null) {
                ExportFiles.share(context, listOf(file), "image/png", shareTitle)
                vm.announce("Exported ${file.name}")
            } else {
                vm.announce("Could not render poster")
            }
        }
    }

    fun exportSvg() {
        scope.launch {
            val files = runCatching {
                ExportFiles.svgFiles(
                    context = context,
                    artboards = listOf(artboard),
                    nodes = state.nodes,
                    includeBackground = true,
                    timeMs = state.motion.currentTimeMs
                )
            }.getOrNull()
            val first = files?.firstOrNull()
            if (first != null) {
                ExportFiles.share(context, listOf(first.first), "image/svg+xml", "Export SVG")
                vm.announce("Exported ${first.first.name}")
            } else {
                vm.announce("Could not export SVG")
            }
        }
    }

    fun exportPng() {
        scope.launch {
            val files = runCatching {
                ExportFiles.pngFiles(
                    context = context,
                    artboards = listOf(artboard),
                    nodes = state.nodes,
                    scale = 2,
                    includeBackground = true,
                    timeMs = state.motion.currentTimeMs,
                    textMeasurer = textMeasurer
                )
            }.getOrNull()
            val first = files?.firstOrNull()
            if (first != null) {
                ExportFiles.share(context, listOf(first), "image/png", "Export PNG")
                vm.announce("Exported ${first.name}")
            } else {
                vm.announce("Could not export PNG")
            }
        }
    }

    fun exportBoardFile() {
        scope.launch {
            // Web boardFile.ts: one portable .motionlab.json envelope.
            val name = com.example.inkstudio.data.BoardLink.boardFileName(artboard.name)
            val text = com.example.inkstudio.data.BoardLink.encodeBoardFile(currentSnapshot(state), artboard.name)
            val file = ExportFiles.write(context, name, text.toByteArray(Charsets.UTF_8))
            ExportFiles.share(context, listOf(file), "application/json", "Save board file")
            vm.announce("Saved ${file.name}")
        }
    }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            WebPanelTitle("Take it with you.", pal, "Poster, SVG, PNG, GSAP or Lottie. One board at a time.")
            val wrapShape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .clip(wrapShape)
                    .background(Color(0xFFF3EFE6))
                    .border(1.dp, pal.ink, wrapShape)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(188.dp).background(Color(0xFFF3EFE6)).clipToBounds(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (poster != null) {
                        // Web: .xp-poster img fills the 360px width (4:5 → 450px tall) and is
                        // clipped to the 188px preview from the top. Draw the bitmap anchored
                        // top-left at full poster aspect so the Box clips the lower part.
                        Canvas(modifier = Modifier.fillMaxWidth().height(188.dp).clipToBounds()) {
                            val w = size.width
                            val h = w / 0.8f
                            drawImage(
                                image = poster,
                                dstOffset = IntOffset(0, 0),
                                dstSize = IntSize(w.toInt(), h.toInt())
                            )
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = artboard.name,
                                fontFamily = Jakarta,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.8).sp,
                                color = Color(0xFF151513)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${Math.round(artboard.width)} × ${Math.round(artboard.height)}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 6.sp,
                                letterSpacing = 0.6.sp,
                                color = Color(0xFF7C7468)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .background(pal.card)
                        .border(width = 1.dp, color = pal.line)
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "POSTER / ${Math.round(artboard.width)} × ${Math.round(artboard.height)}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 6.1.sp,
                        letterSpacing = 0.732.sp,
                        color = pal.muted
                    )
                    Text(
                        text = "100%",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 6.1.sp,
                        fontWeight = FontWeight.Medium,
                        color = pal.ink
                    )
                }
            }

            WebSecRow("FORMAT", "EXPORT", pal)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple("poster", "Poster", "download"),
                    Triple("svg", "SVG", "code"),
                    Triple("png", "PNG", "download"),
                    Triple("gsap", "GSAP", "code"),
                    Triple("lottie", "Lottie", "fileJson"),
                    Triple("board", "Board", "fileJson")
                ).forEach { (id, label, icon) ->
                    val on = xpFormat == id
                    val shape = RoundedCornerShape(10.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(shape)
                            .background(if (on) pal.ink else pal.card)
                            .border(1.dp, if (on) Color.Transparent else pal.line, shape)
                            .clickable { xpFormat = id }
                            .testTag("export_fmt_$id"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        WebGlyph(icon, 11.dp, if (on) pal.bg else pal.muted)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = label,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 6.sp,
                            letterSpacing = 0.36.sp,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (on) pal.bg else pal.muted,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(11.dp))
            InlineColorRow("CANVAS", "${Math.round(artboard.width)} × ${Math.round(artboard.height)}", pal)
            Spacer(Modifier.height(11.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BACKGROUND",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 6.4.sp,
                    letterSpacing = 0.896.sp,
                    color = pal.muted
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    val bg = artboard.backgroundHex
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                when {
                                    bg.isBlank() || bg == "transparent" -> Color.Transparent
                                    else -> colorFromHex(bg, Color.White)
                                }
                            )
                            .border(1.dp, pal.line, RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = bg.ifBlank { "default" },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 7.sp,
                        letterSpacing = 0.28.sp,
                        color = pal.ink
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(pal.ink)
                    .clickable {
                        when (xpFormat) {
                            "poster" -> sharePoster("Export poster")
                            "svg" -> exportSvg()
                            "png" -> exportPng()
                            "gsap" -> {
                                output = WebCodeOutput(
                                    "GSAP 3 Timeline Code",
                                    MotionEngine.exportGsapCode(state.nodes, state.motion.durationMs),
                                    "timeline.ts"
                                )
                                vm.announce("Generated GSAP timeline code")
                            }
                            "lottie" -> {
                                output = WebCodeOutput(
                                    "Lottie JSON (v5.7)",
                                    MotionEngine.exportLottieJson(state.nodes, artboard, state.motion.durationMs),
                                    "animation.json"
                                )
                                vm.announce("Generated Lottie JSON")
                            }
                            else -> exportBoardFile()
                        }
                    }
                    .testTag("export_go"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                WebGlyph("download", 14.dp, pal.bg, stroke = 2f)
                Text(
                    text = when (xpFormat) {
                        "poster" -> "Export poster"
                        "board" -> "Export board file"
                        else -> "Export ${xpFormat.uppercase(Locale.US)}"
                    },
                    fontFamily = Jakarta,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.09).sp,
                    color = pal.bg
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.card)
                    .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                    .clickable { sharePoster("Share poster") }
                    .testTag("export_share_poster"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
            ) {
                WebGlyph("share", 12.dp, pal.ink)
                Text("Share poster", fontFamily = Jakarta, fontSize = 7.8.sp, fontWeight = FontWeight.Bold, color = pal.ink)
            }
            Text(
                text = "SVG · PNG · GSAP · Lottie · .ink board file",
                fontFamily = FontFamily.Monospace,
                fontSize = 5.8.sp,
                letterSpacing = 0.464.sp,
                color = pal.muted.copy(alpha = 0.8f),
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        output?.let { out ->
            WebCodeDialog(out, pal, webTwPalette(state.themeDark), onDismiss = { output = null }, onAnnounce = vm::announce)
        }
    }
}

/* ================================ MOTION ================================ */

private fun ensurePlaying(vm: StudioViewModel) {
    if (!vm.uiState.value.motion.isPlaying) vm.togglePlayback()
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun WebMotionTab(
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    selectedNode: SceneNode?,
    selectedEasing: EasingType,
    onEasingChange: (EasingType) -> Unit,
    onOpenTimeline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = state.motion
    val duration = max(1L, motion.durationMs)
    var output by remember { mutableStateOf<WebCodeOutput?>(null) }
    val cobalt = Color(0xFF3466E8)
    val cobaltInk = Color(0xFFF7F4FF)
    val beatMs = 60000.0 / motion.bpm.toDouble()
    val beatTimes = (0..(motion.durationMs / beatMs).toInt().coerceAtLeast(0)).map { i -> Math.round(i * beatMs) }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            WebPanelTitle("Set it in motion.", pal, "Play the beat. Shape the spring. Send the timeline.")

            val playerShape = RoundedCornerShape(14.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .clip(playerShape)
                    .background(pal.card)
                    .border(1.dp, pal.line, playerShape)
                    .padding(start = 10.dp, end = 10.dp, top = 9.dp, bottom = 9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(cobalt)
                            .clickable { vm.togglePlayback() }
                            .padding(start = 9.dp, end = 12.dp)
                            .testTag("motion_play"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WebGlyph(if (motion.isPlaying) "pause" else "play", 12.dp, cobaltInk)
                        Text(
                            text = if (motion.isPlaying) "Pause" else "Play",
                            fontFamily = Jakarta,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = cobaltInk,
                            maxLines = 1
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = String.format(Locale.US, "%.2fs", motion.currentTimeMs / 1000f),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 7.sp,
                            letterSpacing = 0.28.sp,
                            fontWeight = FontWeight.Medium,
                            color = pal.ink,
                            maxLines = 1
                        )
                        Text(
                            text = " / ${String.format(Locale.US, "%.2fs", motion.durationMs / 1000f)}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 7.sp,
                            letterSpacing = 0.28.sp,
                            color = pal.muted,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    val cutShape = RoundedCornerShape(7.dp)
                    Row(
                        modifier = Modifier
                            .height(26.dp)
                            .clip(cutShape)
                            .background(if (motion.cutOnMotion) pal.ink else Color.Transparent)
                            .border(1.dp, if (motion.cutOnMotion) Color.Transparent else pal.line, cutShape)
                            .clickable { vm.setMotionParams(cutOnMotion = !motion.cutOnMotion) }
                            .padding(horizontal = 9.dp)
                            .testTag("motion_cut"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(4.dp).clip(CircleShape).background(Color(0xFFFF6A2B)))
                        Text(
                            text = "CUT-ON-MOTION",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 5.9.sp,
                            letterSpacing = 0.472.sp,
                            color = if (motion.cutOnMotion) pal.bg else pal.muted,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .height(26.dp)
                            .clip(cutShape)
                            .border(1.dp, pal.line, cutShape)
                            .clickable { onOpenTimeline() }
                            .padding(horizontal = 9.dp)
                            .testTag("motion_timeline"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "TIMELINE",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 5.9.sp,
                            letterSpacing = 0.472.sp,
                            color = pal.muted,
                            maxLines = 1
                        )
                    }
                }

                val pct = ((motion.currentTimeMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f))
                val trackBoxShape = RoundedCornerShape(3.dp)
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 13.dp, start = 1.dp, end = 1.dp)
                        .height(23.dp)
                        .pointerInput(motion.durationMs, motion.beatSnap, motion.bpm) {
                            val d = max(1L, motion.durationMs)
                            val step = if (motion.beatSnap) (60000.0 / motion.bpm).roundToInt().coerceAtLeast(1) else 20
                            fun seek(x: Float) {
                                val f = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val raw = f * d
                                val snapped = (Math.round(raw / step.toDouble()) * step.toLong()).coerceIn(0L, d)
                                vm.setTimelineScrub(snapped)
                            }
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                seek(down.position.x)
                                down.consume()
                                drag(down.id) { change ->
                                    seek(change.position.x)
                                    change.consume()
                                }
                            }
                        }
                ) {
                    val trackW = maxWidth
                    Canvas(Modifier.fillMaxWidth().height(3.dp)) {
                        drawRoundRect(pal.ink.copy(alpha = 0.10f), size = size, cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()))
                        if (pct > 0f) {
                            drawRoundRect(
                                pal.ink.copy(alpha = 0.85f),
                                size = Size(size.width * pct, size.height),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            )
                        }
                    }
                    beatTimes.forEach { bt ->
                        val bp = ((bt.toFloat() / duration.toFloat()).coerceIn(0f, 1f))
                        Box(
                            modifier = Modifier
                                .offset(x = trackW * bp - 4.dp, y = 1.5.dp - 8.dp)
                                .size(8.dp, 16.dp)
                                .clickable { vm.setTimelineScrub(bt.toLong()) },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(Modifier.width(1.5.dp).height(9.dp).clip(RoundedCornerShape(2.dp)).background(webLineStrong(pal)))
                        }
                    }
                    Canvas(
                        Modifier
                            .offset(x = trackW * pct - 5.5.dp, y = 1.5.dp - 5.5.dp)
                            .size(11.dp)
                    ) {
                        drawCircle(cobalt, radius = size.width / 2f)
                        drawCircle(pal.bg, radius = size.width / 2f - 1.dp.toPx())
                        drawCircle(cobalt, radius = size.width / 2f - 3.dp.toPx())
                    }
                    Row(
                        modifier = Modifier
                            .offset(y = 10.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 1.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf(0, 500, 1000, 1500, 2000).forEach { ms ->
                            Text(
                                text = "${ms}ms",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 5.6.sp,
                                letterSpacing = 0.224.sp,
                                color = pal.muted.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 7.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .clickable { vm.setMotionParams(beatSnap = !motion.beatSnap) }
                        .padding(top = 9.dp)
                        .testTag("motion_beat_grid"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "BEAT GRID ",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 6.2.sp,
                            letterSpacing = 0.31.sp,
                            color = pal.muted
                        )
                        Text(
                            text = "${motion.bpm} BPM",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 6.2.sp,
                            letterSpacing = 0.31.sp,
                            fontWeight = FontWeight.Medium,
                            color = pal.ink
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "BEAT SNAP ",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 6.2.sp,
                            letterSpacing = 0.31.sp,
                            color = pal.muted
                        )
                        Text(
                            text = if (motion.beatSnap) "ON" else "OFF",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 6.2.sp,
                            letterSpacing = 0.31.sp,
                            fontWeight = FontWeight.Medium,
                            color = pal.ink
                        )
                    }
                }
            }

            WebSecRow("NON-LINEAR EASING & STAGGER", "SPRING", pal)
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf(
                    EasingType.SPRING,
                    EasingType.EXPO_OUT,
                    EasingType.QUINT_OUT,
                    EasingType.OVERSHOOT,
                    EasingType.ELASTIC
                ).forEach { ez ->
                    val on = selectedEasing == ez
                    val shape = RoundedCornerShape(8.dp)
                    Box(
                        modifier = Modifier
                            .height(30.dp)
                            .clip(shape)
                            .background(if (on) pal.ink else pal.card)
                            .border(1.dp, if (on) Color.Transparent else pal.line, shape)
                            .clickable { onEasingChange(ez) }
                            .padding(horizontal = 12.dp)
                            .testTag("motion_ease_${ez.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = easeDisplayName(ez),
                            fontFamily = Jakarta,
                            fontSize = 7.6.sp,
                            fontWeight = FontWeight(650),
                            color = if (on) pal.bg else pal.muted,
                            maxLines = 1
                        )
                    }
                }
            }

            if (selectedNode == null) {
                WebNote("Select an object to add keyframes or apply spring breathing.", pal, Modifier.padding(top = 8.dp))
            } else {
                val selShape = RoundedCornerShape(10.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(selShape)
                        .border(1.dp, pal.line, selShape)
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedNode.name,
                            fontFamily = Jakarta,
                            fontSize = 9.sp,
                            fontWeight = FontWeight(750),
                            color = pal.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "KEYFRAMES",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 5.4.sp,
                            letterSpacing = 0.486.sp,
                            color = pal.muted
                        )
                    }
                    val props = listOf(
                        "x" to KeyframeProperty.X,
                        "y" to KeyframeProperty.Y,
                        "scale" to KeyframeProperty.SCALE,
                        "rotation" to KeyframeProperty.ROTATION,
                        "opacity" to KeyframeProperty.OPACITY,
                        "morph" to KeyframeProperty.MORPH
                    )
                    val cells = listOf<@Composable (Modifier) -> Unit>(
                        { m ->
                            val shape = RoundedCornerShape(6.dp)
                            Row(
                                modifier = m
                                    .heightIn(min = 25.dp)
                                    .clip(shape)
                                    .background(cobalt)
                                    .clickable {
                                        vm.applyBreathingSpringToSelected()
                                        ensurePlaying(vm)
                                    }
                                    .padding(horizontal = 7.dp)
                                    .testTag("motion_spring_breath"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                            ) {
                                WebGlyph("flame", 11.dp, cobaltInk)
                                Text("Spring Breath", fontFamily = Jakarta, fontSize = 7.sp, fontWeight = FontWeight.SemiBold, color = cobaltInk)
                            }
                        }
                    ) + props.map { (label, prop) ->
                        @Composable { m: Modifier ->
                            val shape = RoundedCornerShape(6.dp)
                            Row(
                                modifier = m
                                    .heightIn(min = 25.dp)
                                    .clip(shape)
                                    .background(pal.card)
                                    .border(1.dp, pal.line, shape)
                                    .clickable { vm.addKeyframeAtCurrentTime(prop, selectedEasing) }
                                    .padding(horizontal = 7.dp)
                                    .testTag("motion_kf_$label"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                            ) {
                                Text(label, fontFamily = Jakarta, fontSize = 7.sp, fontWeight = FontWeight.SemiBold, color = pal.ink)
                                Text(
                                    text = "+${selectedNode.keyframes[prop]?.size ?: 0}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 6.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = pal.muted
                                )
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        cells.chunked(2).forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                row.forEach { cell -> cell(Modifier.weight(1f)) }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "STAGGER",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 5.4.sp,
                            letterSpacing = 0.54.sp,
                            color = pal.muted
                        )
                        Spacer(Modifier.weight(1f))
                        listOf(0L, 30L, 50L, 80L).forEach { ms ->
                            val on = selectedNode.staggerMs == ms
                            val shape = RoundedCornerShape(6.dp)
                            Box(
                                modifier = Modifier
                                    .height(22.dp)
                                    .clip(shape)
                                    .background(if (on) pal.ink else Color.Transparent)
                                    .border(1.dp, if (on) Color.Transparent else pal.line, shape)
                                    .clickable { vm.updateSelectedNode(true) { it.copy(staggerMs = ms) } }
                                    .padding(horizontal = 7.dp)
                                    .testTag("motion_stagger_$ms"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${ms}ms",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 6.sp,
                                    color = if (on) pal.bg else pal.muted
                                )
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val kinetics = listOf(
                            MotionEngine.KineticPresetId.SPLIT_RISE to "Split Rise",
                            MotionEngine.KineticPresetId.THERMAL_PULSE to "Thermal Pulse",
                            MotionEngine.KineticPresetId.ELASTIC_POP to "Elastic Pop",
                            MotionEngine.KineticPresetId.WAVE_STAGGER to "Wave Stagger"
                        )
                        kinetics.chunked(2).forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                row.forEach { (preset, label) ->
                                    val shape = RoundedCornerShape(6.dp)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 25.dp)
                                            .clip(shape)
                                            .background(pal.card)
                                            .border(1.dp, pal.line, shape)
                                            .clickable {
                                                vm.applyKineticPresetToSelected(preset)
                                                ensurePlaying(vm)
                                            }
                                            .testTag("motion_kinetic_${preset.name.lowercase(Locale.US)}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(label, fontFamily = Jakarta, fontSize = 7.sp, fontWeight = FontWeight.SemiBold, color = pal.ink)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
            ) {
                Text(
                    text = "EXPORT TIMELINE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 6.4.sp,
                    lineHeight = 7.68.sp,
                    letterSpacing = 1.088.sp,
                    fontWeight = FontWeight.Medium,
                    color = pal.muted
                )
                Spacer(Modifier.height(7.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(cobalt)
                            .clickable {
                                output = WebCodeOutput(
                                    "GSAP 3 Timeline Code",
                                    MotionEngine.exportGsapCode(state.nodes, motion.durationMs),
                                    "timeline.ts"
                                )
                                vm.announce("Generated GSAP timeline code")
                            }
                            .testTag("motion_export_gsap"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        WebGlyph("code", 12.dp, cobaltInk)
                        Text("Export GSAP", fontFamily = Jakarta, fontSize = 7.8.sp, fontWeight = FontWeight.ExtraBold, color = cobaltInk)
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(pal.card)
                            .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                            .clickable {
                                output = WebCodeOutput(
                                    "Lottie JSON (v5.7)",
                                    MotionEngine.exportLottieJson(state.nodes, state.artboard, motion.durationMs),
                                    "animation.json"
                                )
                                vm.announce("Generated Lottie JSON")
                            }
                            .testTag("motion_export_lottie"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        WebGlyph("fileJson", 12.dp, pal.ink)
                        Text("Export Lottie", fontFamily = Jakarta, fontSize = 7.8.sp, fontWeight = FontWeight.Bold, color = pal.ink)
                    }
                }
            }
        }
        output?.let { out ->
            WebCodeDialog(out, pal, webTwPalette(state.themeDark), onDismiss = { output = null }, onAnnounce = vm::announce)
        }
    }
}

/* ================================ TIMELINE ================================ */

@Composable
internal fun WebTimelineTab(
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    selectedNode: SceneNode?,
    selectedEasing: EasingType,
    onEasingChange: (EasingType) -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = state.motion
    val duration = max(1L, motion.durationMs)
    val kf = selectedNode?.keyframes ?: emptyMap()
    val posTimes = (kf[KeyframeProperty.X].orEmpty().map { it.timeMs } + kf[KeyframeProperty.Y].orEmpty().map { it.timeMs })
        .distinct().sorted()
    data class Track(val label: String, val dot: Color, val times: List<Long>)
    val allTracks = listOf(
        Track("POSITION", Color(0xFFD8B4FE), posTimes),
        Track("SCALE", Color(0xFF638BFF), kf[KeyframeProperty.SCALE].orEmpty().map { it.timeMs }),
        Track("OPACITY", Color(0xFFFF8A5B), kf[KeyframeProperty.OPACITY].orEmpty().map { it.timeMs }),
        Track("ROTATION", Color(0xFFFAD147), kf[KeyframeProperty.ROTATION].orEmpty().map { it.timeMs }),
        Track("MORPH", Color(0xFF59B8EB), kf[KeyframeProperty.MORPH].orEmpty().map { it.timeMs })
    )
    val realTracks = allTracks.filter { it.times.isNotEmpty() }
    val shown = allTracks.take(3) + realTracks.filter { it.label != "POSITION" && it.label != "SCALE" && it.label != "OPACITY" }
    val pct = ((motion.currentTimeMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f))
    val posKfs = kf[KeyframeProperty.X].orEmpty().sortedBy { it.timeMs }
    val detail = posKfs.firstOrNull { it.timeMs >= motion.currentTimeMs } ?: posKfs.lastOrNull()
    val detailIdx = if (detail != null) posKfs.indexOf(detail) + 1 else 0
    val yAt = detail?.let { d -> kf[KeyframeProperty.Y].orEmpty().firstOrNull { abs(it.timeMs - d.timeMs) < 2 }?.value }
    val easeName = easeDisplayName(selectedEasing)
    var output by remember { mutableStateOf<WebCodeOutput?>(null) }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            MockTitle(
                text = "Three moves, one beat.",
                sub = "Keyframes on ${selectedNode?.name ?: "the selected layer"}. Tap a diamond to seek.",
                pal = pal
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(mockCobalt(pal))
                        .clickable { vm.togglePlayback() }
                        .padding(start = 9.dp, end = 12.dp)
                        .testTag("timeline_play"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WebGlyph(if (motion.isPlaying) "pause" else "play", 11.dp, mockCobaltInk())
                    Text(
                        text = if (motion.isPlaying) "Pause" else "Play",
                        fontFamily = Jakarta,
                        fontSize = 8.6.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = mockCobaltInk(),
                        maxLines = 1
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = String.format(Locale.US, "%.2fs", motion.currentTimeMs / 1000f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 6.4.sp,
                        fontWeight = FontWeight.Medium,
                        color = pal.ink,
                        maxLines = 1
                    )
                    Text(
                        text = " / ${String.format(Locale.US, "%.2fs", motion.durationMs / 1000f)}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 6.4.sp,
                        color = pal.muted,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, pal.line, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${motion.bpm} BPM · SNAP ${if (motion.beatSnap) "ON" else "OFF"}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 5.9.sp,
                        letterSpacing = 0.472.sp,
                        color = pal.muted,
                        maxLines = 1
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth().padding(top = 11.dp)
            ) {
                val cardW = maxWidth
                val cardShape = RoundedCornerShape(13.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(pal.card)
                        .border(1.dp, pal.line, cardShape)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(start = 9.dp, end = 9.dp, top = 9.dp, bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 58.dp, end = 1.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { f ->
                                Text(
                                    text = String.format(Locale.US, "%.2f", duration / 1000f * f),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 5.2.sp,
                                    color = pal.muted
                                )
                            }
                        }
                        shown.forEachIndexed { idx, track ->
                            if (idx > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
                            Row(
                                modifier = Modifier.fillMaxWidth().height(31.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(
                                    modifier = Modifier.width(52.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(Modifier.size(4.dp).clip(CircleShape).background(track.dot))
                                    Text(
                                        text = track.label,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 5.5.sp,
                                        letterSpacing = 0.33.sp,
                                        color = pal.muted,
                                        maxLines = 1
                                    )
                                }
                                BoxWithConstraints(Modifier.weight(1f).height(31.dp)) {
                                    val laneW = maxWidth
                                    Canvas(Modifier.fillMaxSize()) {
                                        for (i in 0..3) {
                                            val x = size.width * i / 4f
                                            drawLine(pal.line, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                                        }
                                        drawLine(webLineStrong(pal), Offset(0f, 15.dp.toPx()), Offset(size.width, 15.dp.toPx()), 1.dp.toPx())
                                    }
                                    track.times.forEachIndexed { i, ms ->
                                        val leftPct = ((ms.toFloat() / duration.toFloat()) * 100f).coerceIn(0f, 100f)
                                        val past = ms <= motion.currentTimeMs
                                        Box(
                                            modifier = Modifier
                                                .offset(x = laneW * (leftPct / 100f) - 4.5.dp, y = 11.dp)
                                                .size(9.dp)
                                                .rotate(45f)
                                                .clip(RoundedCornerShape(1.5.dp))
                                                .background(if (past) Color(0xFF638BFF) else pal.ink)
                                                .clickable { vm.setTimelineScrub(ms) }
                                                .testTag("timeline_kf_${track.label}_${ms}_$i"),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    val px = 68.dp + (cardW - 77.dp) * pct
                    Box(Modifier.matchParentSize()) {
                        Box(
                            modifier = Modifier
                                .offset(x = px - 3.5.dp, y = 24.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(mockAccent(pal))
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(top = 28.dp, bottom = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .offset(x = px)
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(mockAccent(pal))
                            )
                        }
                    }
                }
            }

            if (realTracks.isEmpty()) {
                WebNote(
                    "No keyframes on this layer yet. Add one below, or select a layer with keyframes.",
                    pal,
                    Modifier.padding(top = 8.dp)
                )
            }

            WebSecRow("EASING", "$easeName · ${motion.bpm}", pal)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val curveShape = RoundedCornerShape(9.dp)
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(curveShape)
                        .background(pal.card)
                        .border(1.dp, pal.line, curveShape)
                        .padding(2.dp)
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val s = size.width / 46f
                        val p = Path().apply {
                            moveTo(6f * s, 40f * s)
                            cubicTo(26f * s, 40f * s, 22f * s, 8f * s, 40f * s, 6f * s)
                        }
                        drawPath(
                            p, pal.ink.copy(alpha = 0.75f),
                            style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawCircle(pal.ink, 2.4f * s, Offset(6f * s, 40f * s))
                        drawCircle(pal.ink, 2.4f * s, Offset(40f * s, 6f * s))
                    }
                }
                Column(Modifier.weight(1f).widthIn(min = 0.dp)) {
                    Text(
                        text = easeName,
                        fontFamily = Jakarta,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = pal.ink
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = easeCurveText(selectedEasing),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 5.6.sp,
                        letterSpacing = 0.224.sp,
                        color = pal.muted,
                        maxLines = 1
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(EasingType.SPRING to "Spring", EasingType.EXPO_OUT to "Expo").forEach { (e, label) ->
                        val on = selectedEasing == e
                        val shape = RoundedCornerShape(999.dp)
                        Box(
                            modifier = Modifier
                                .clip(shape)
                                .background(if (on) pal.ink else Color.Transparent)
                                .border(1.dp, if (on) Color.Transparent else pal.line, shape)
                                .clickable { onEasingChange(e) }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                                .testTag("timeline_pill_${e.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = Jakarta,
                                fontSize = 6.4.sp,
                                color = if (on) pal.bg else pal.muted
                            )
                        }
                    }
                }
            }

            if (detail != null) {
                val idxLabel = detailIdx.toString().padStart(2, '0')
                val totalLabel = posKfs.size.toString().padStart(2, '0')
                WebSecRow("KEYFRAME $idxLabel / $totalLabel", "POSITION", pal)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "TIME" to String.format(Locale.US, "%.2fs", detail.timeMs / 1000f),
                        "X" to Math.round(detail.value).toString(),
                        "Y" to (yAt?.let { Math.round(it).toString() } ?: "—"),
                        "EASE" to easeDisplayName(detail.easing)
                    ).forEach { (label, value) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(min = 0.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(pal.card)
                                .border(1.dp, pal.line, RoundedCornerShape(9.dp))
                                .padding(horizontal = 7.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = label,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 5.1.sp,
                                letterSpacing = 0.51.sp,
                                color = pal.muted
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = value,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 7.4.sp,
                                fontWeight = FontWeight.Medium,
                                color = pal.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            WebSecRow("PLAYBACK", "FRAME 01", pal)
            Column(
                modifier = webCardModifier(pal, 13, 7).padding(horizontal = 11.dp, vertical = 4.dp)
            ) {
                InspectorStatusRow("Loop", pal, first = true) {
                    MockSwitch(motion.loop, pal, { vm.setMotionLoop(!motion.loop) }, "timeline_loop")
                }
                InspectorStatusRow("Beat snap", pal, first = false) {
                    MockSwitch(motion.beatSnap, pal, { vm.setMotionParams(beatSnap = !motion.beatSnap) }, "timeline_beat_snap")
                }
                InspectorStatusRow("Cut-on-motion", pal, first = false) {
                    MockSwitch(motion.cutOnMotion, pal, { vm.setMotionParams(cutOnMotion = !motion.cutOnMotion) }, "timeline_cut")
                }
                InspectorStatusRow("Duration", pal, first = false) {
                    Text(
                        text = String.format(Locale.US, "%.2fs", motion.durationMs / 1000f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 6.6.sp,
                        color = pal.ink
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                val hasKeyframeHere = selectedNode?.keyframes?.get(KeyframeProperty.X)
                    ?.any { abs(it.timeMs - motion.currentTimeMs) < 30L } == true
                MockBtn(
                    label = if (hasKeyframeHere) "Remove keyframe" else "Add keyframe",
                    style = MockBtnStyle.CARD,
                    pal = pal,
                    enabled = selectedNode != null,
                    onClick = { vm.toggleKeyframeAtCurrentTime() },
                    modifier = Modifier.weight(1f),
                    tag = "timeline_add_keyframe"
                )
                MockBtn(
                    label = "Export GSAP",
                    style = MockBtnStyle.INK,
                    pal = pal,
                    onClick = {
                        output = WebCodeOutput(
                            "GSAP 3 Timeline Code",
                            MotionEngine.exportGsapCode(state.nodes, motion.durationMs),
                            "timeline.ts"
                        )
                        vm.announce("Generated GSAP timeline code")
                    },
                    modifier = Modifier.weight(1f),
                    tag = "timeline_export_gsap"
                )
            }
        }
        output?.let { out ->
            WebCodeDialog(out, pal, webTwPalette(state.themeDark), onDismiss = { output = null }, onAnnounce = vm::announce)
        }
    }
}
