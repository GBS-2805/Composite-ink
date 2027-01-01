package com.example.inkstudio.ui.sheets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.ExportFiles
import com.example.inkstudio.engine.LayerFx as LayerFxGen
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.PhotoFx
import com.example.inkstudio.engine.TimelineMath
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.BooleanOp
import com.example.inkstudio.model.EasingType
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.NodeConstraints
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.LayerFx
import com.example.inkstudio.model.PhotoAdjust
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.toggleable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription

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
                fontSize = 13.5.sp,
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
                fontSize = 10.5.sp,
                letterSpacing = 0.57.sp,
                color = pal.muted,
                maxLines = 1
            )
        }
        Text(
            text = pct,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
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
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .heightIn(min = 60.dp)
            .clip(shape)
            .background(pal.card)
            .border(1.dp, pal.line, shape)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label.uppercase(Locale.US),
            fontFamily = FontFamily.Monospace,
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            letterSpacing = 0.7.sp,
            color = pal.muted,
            maxLines = 1
        )
        if (editable) {
            val current = value.toFloatOrNull()
            var text by remember(value) { mutableStateOf(value) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { raw ->
                        text = raw.filter { it.isDigit() || it == '.' || it == '-' }.take(7)
                        text.toFloatOrNull()?.let(onValue)
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = pal.ink
                    ),
                    cursorBrush = SolidColor(pal.lav),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.weight(1f).then(if (tag.isNotBlank()) Modifier.testTag("${tag}_input") else Modifier)
                )
                if (numeric) {
                    FieldStep("−", pal, if (tag.isNotBlank()) Modifier.testTag("${tag}_minus") else Modifier) {
                        val next = (current ?: 0f) - 1f
                        text = Math.round(next).toString()
                        onValue(next)
                    }
                    FieldStep("+", pal, if (tag.isNotBlank()) Modifier.testTag("${tag}_plus") else Modifier) {
                        val next = (current ?: 0f) + 1f
                        text = Math.round(next).toString()
                        onValue(next)
                    }
                }
            }
        } else {
            Text(
                text = value,
                fontFamily = FontFamily.Monospace,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = pal.ink,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FieldStep(label: String, pal: WebSheetPalette, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .size(30.dp, 30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(pal.surface)
            .border(1.dp, pal.line, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = Jakarta,
            fontSize = 17.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.Bold,
            color = pal.ink
        )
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
            BooleanOp.TRIM -> {
                // Both shapes stay; the overlap is cut out.
                drawRoundRect(ink, a, sz, r, style = st)
                drawRoundRect(ink, b, sz, r, style = st)
                drawRect(palBg, Offset(9f * s, 9f * s), Size(6f * s, 6f * s))
            }
            BooleanOp.DIVIDE -> {
                // Every separate piece (a only, b only, overlap) is its own path.
                drawRoundRect(ink, a, sz, r, style = Stroke(sw * 0.7f))
                drawRoundRect(ink, b, sz, r, style = Stroke(sw * 0.7f))
                drawRect(ink.copy(alpha = 0.30f), Offset(9f * s, 9f * s), Size(6f * s, 6f * s))
                drawRect(ink, Offset(9f * s, 9f * s), Size(6f * s, 6f * s), style = Stroke(sw * 0.7f))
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
    val pass6Colors = com.example.inkstudio.ui.components.Pass6CardColors(
        bg = pal.bg,
        card = pal.card,
        line = pal.line,
        ink = pal.ink,
        muted = pal.muted,
        accent = Color(0xFF3466E8)
    )
    Column(modifier = modifier.fillMaxWidth()) {
        if (selectedNodes.size == 1 && selectedNode != null) {
            // Pinned above the layer title so Layout / Style / Flow / Motion never scroll away.
            com.example.inkstudio.ui.components.InspectorSubTabBar(
                selected = state.inspectorSubTab,
                colors = pass6Colors,
                onSelect = vm::setInspectorSubTab,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
        val editScroll = LocalEditInspectorScroll.current ?: rememberScrollState()
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(editScroll)
                .padding(bottom = 32.dp)
        ) {
        // Phase H1: options for the active tool, above the layer or board card.
        ToolOptionsCard(state, vm, pal)
        if (isSketchTool(state.activeTool)) Spacer(Modifier.height(10.dp))
        if (selectedNodes.size == 1 && selectedNode != null) {
            val isTrueSource = !selectedNode.htmlBlockId.isNullOrBlank() && selectedNode.benchoBlock.isNullOrBlank()
            if (isTrueSource) {
                TrueSourceCard(selectedNode, pal, vm)
                Spacer(Modifier.height(14.dp))
            }
            val pick = state.atomPick
            if (pick != null && pick.nodeId == selectedNode.id) {
                BlockPieceCard(pick, selectedNode, pal, vm)
                Spacer(Modifier.height(14.dp))
            }
            if (selectedNode.type == NodeType.TEXT) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    MockBtn(
                        label = if (com.example.inkstudio.data.TextFrames.isArtisticText(selectedNode)) "Convert to frame text" else "Outline text",
                        style = MockBtnStyle.INK,
                        pal = pal,
                        onClick = {
                            if (com.example.inkstudio.data.TextFrames.isArtisticText(selectedNode)) {
                                vm.convertSelectedArtisticTextToFrame()
                            } else {
                                vm.outlineSelectedText()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        tag = "outline_text_button"
                    )
                }
            } else if (com.example.inkstudio.data.TextFrames.canBecomeFrame(selectedNode) &&
                selectedNode.type != NodeType.IMAGE && selectedNode.type != NodeType.COMPONENT
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    MockBtn(
                        label = "Convert to text frame",
                        style = MockBtnStyle.INK,
                        pal = pal,
                        onClick = { vm.convertSelectedShapeToTextFrame() },
                        modifier = Modifier.fillMaxWidth(),
                        tag = "convert_text_frame_button"
                    )
                }
            }
            // Phase G5: master object — repeats on every page.
            MasterCard(selectedNode, vm, pal)
            Spacer(Modifier.height(14.dp))
            if (selectedNode.type != NodeType.TEXT && selectedNode.type != NodeType.IMAGE) {
                // Phase G4: text wrap around this shape.
                WrapCard(selectedNode, vm, pal)
                Spacer(Modifier.height(14.dp))
            }
            // Phase H2 item 16: photo adjustments and non-destructive crop, in a card of the Edit tab.
            if (selectedNode.type == NodeType.IMAGE) {
                ImagePhotoCard(selectedNode, state, vm, pal)
                Spacer(Modifier.height(14.dp))
            }
            // Phase H2 item 17: layer effects (blur, grain, texture) for every layer type, in the Edit tab.
            LayerFxCard(selectedNode, vm, pal)
            Spacer(Modifier.height(14.dp))
            if (isVectorType(selectedNode.type)) {
                WebVectorInspector(selectedNode, state, vm, pal, state.inspectorSubTab, pass6Colors)
            } else {
                WebLayerInspector(selectedNode, state, vm, pal, state.inspectorSubTab, pass6Colors)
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
            // Phase G6: linked assets of the current page.
            LinksCard(state, vm, pal)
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
            com.example.inkstudio.ui.components.MultiSelectBatchCard(
                selectedNodes = selectedNodes,
                hasCopiedStyle = state.copiedStyle != null,
                colors = pass6Colors,
                onBatchFill = vm::batchFillSelected,
                onBatchOpacity = vm::batchOpacitySelected,
                onBatchRadius = vm::batchRadiusSelected,
                onBatchStrokeWidth = { w -> vm.batchStrokeSelected(strokeWidth = w) },
                onBatchSpace = vm::batchSpaceSelected,
                onAlign = vm::alignSelection,
                onCopyStyle = vm::copySelectedStyle,
                onPasteStyle = vm::pasteStyleToSelected
            )
            // Phase D: outline every selected stroke in one tap.
            OutlineStrokeSection(state, vm, pal, pass6Colors)
            // Phase E: blend, exactly two shapes selected.
            if (count == 2) {
                BlendSection(state, vm, pal, pass6Colors)
            }
            // Phase H3: boolean commands for the current selection. Trim and Divide make one
            // editable path per piece; the other modes make one path.
            if (count >= 2) {
                Spacer(Modifier.height(10.dp))
                WebSecRow("BOOLEAN", "$count SHAPES", pal)
                BooleanOpButtons(vm, pal, activeOp = null, modifier = Modifier.padding(top = 7.dp))
            }
            Spacer(Modifier.height(10.dp))
            val actions = listOf(
                "Duplicate" to { vm.duplicateSelected() },
                "Clip mask" to { vm.makeClipMask() },
                "Group" to { vm.groupSelected() },
                "Ungroup" to { vm.ungroupSelected() },
                "Delete" to { vm.deleteSelected() }
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                actions.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { (label, action) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pal.card)
                                    .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                                    .clickable { action() }
                                    .testTag("inspector_action_${label.lowercase(Locale.US)}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = Jakarta,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (label == "Delete") Color(0xFFF28B8B) else pal.ink
                                )
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun WebVectorInspector(
    node: SceneNode,
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    subTab: com.example.inkstudio.engine.InspectorSubTab,
    pass6Colors: com.example.inkstudio.ui.components.Pass6CardColors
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
        node.name.lowercase(Locale.US).startsWith("trim") -> BooleanOp.TRIM
        node.name.lowercase(Locale.US).startsWith("divide") -> BooleanOp.DIVIDE
        else -> null
    }
    // Live shapes get the five parametric chips (mockup 30). A PATH keeps Rotation + Radius.
    val shapeKind = when (node.type) {
        NodeType.RECT -> "Rectangle"
        NodeType.POLYGON -> "Polygon"
        NodeType.ELLIPSE -> "Ellipse"
        NodeType.STAR -> "Star"
        NodeType.LINE -> "Line"
        NodeType.BLOB -> "Organic Blob"
        else -> null
    }

    val fillHex = node.fill.solidHex.takeIf { isHex6(it) && !it.equals("transparent", true) }
    val strokeHexVal = node.strokeHex.takeIf { isHex6(it) && !it.equals("transparent", true) }
    var colorTarget by remember { mutableStateOf<String?>(null) }
    fun applyColor(hex: String) {
        if (fillHex == null && strokeHexVal != null) {
            vm.updateSelectedNode(true) { n ->
                n.copy(strokeHex = hex, strokeWidth = if (n.strokeWidth <= 0f) 2f else n.strokeWidth)
            }
            vm.announce("Stroke color $hex")
        } else {
            vm.updateSelectedNode(true) { n -> n.copy(fill = com.example.inkstudio.model.FillValue(hex)) }
            vm.announce("Fill color $hex")
        }
        vm.recordRecentColor(hex)
    }

    if (subTab == com.example.inkstudio.engine.InspectorSubTab.LAYOUT) {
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
            // The highlighted chip follows the real canvas tool, not a fixed default.
            val tool = state.activeTool
            listOf(
                Triple("NODE", tool == ToolId.SELECT) {
                    vm.selectTool(ToolId.SELECT)
                    vm.openSheet(null)
                },
                Triple("DIRECT", tool == ToolId.DIRECT_SELECT) {
                    vm.selectTool(ToolId.DIRECT_SELECT)
                    vm.openSheet(null)
                },
                Triple("PEN", tool == ToolId.PEN || tool == ToolId.CURVATURE_PEN) {
                    vm.selectTool(ToolId.PEN)
                    vm.openSheet(null)
                    vm.announce("Pen tool active — tap points on canvas")
                }
            ).forEach { (label, on, action) ->
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (on) Color(0xFF638BFF) else pal.bg)
                        .border(1.dp, if (on) Color.Transparent else pal.line, RoundedCornerShape(8.dp))
                        .clickable { action() }
                        .padding(horizontal = 10.dp)
                        .testTag("vector_hud_${label.lowercase(Locale.US)}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.5.sp,
                        letterSpacing = 0.4.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (on) Color(0xFF08102A) else pal.muted,
                        maxLines = 1
                    )
                }
            }
        }
        Text(
            text = "100%",
            fontFamily = FontFamily.Monospace,
            fontSize = 12.5.sp,
            color = pal.muted,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 8.dp)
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
                    fontSize = 12.sp,
                    letterSpacing = 0.4.sp,
                    color = pal.muted,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = value.toString(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = pal.ink,
                    maxLines = 1
                )
            }
        }
    }

    WebSecRow("BOOLEAN", if (node.name.contains("Path")) "LIVE PATH" else "SELECT 2+", pal)
    BooleanOpButtons(vm, pal, activeOp, Modifier.padding(top = 7.dp))
    WebSecRow("POSITION & SIZE", "DRAG TO SCRUB", pal)
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val ab = state.artboard
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            com.example.inkstudio.ui.components.ScrubMetricChip(
                label = "X", value = node.x, min = -200f, max = ab.x + ab.width + 200f, step = 1f,
                colors = pass6Colors, tag = "vector_field_x",
                onValueChange = { v -> vm.updateSelectedNode(false) { it.copy(x = v) } },
                modifier = Modifier.weight(1f)
            )
            com.example.inkstudio.ui.components.ScrubMetricChip(
                label = "Y", value = node.y, min = -200f, max = ab.y + ab.height + 400f, step = 1f,
                colors = pass6Colors, tag = "vector_field_y",
                onValueChange = { v -> vm.updateSelectedNode(false) { it.copy(y = v) } },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            com.example.inkstudio.ui.components.ScrubMetricChip(
                label = "WIDTH", value = node.width, min = 8f, max = 1400f, step = 2f,
                colors = pass6Colors, tag = "vector_field_width",
                onValueChange = { v -> vm.updateSelectedNode(false) { it.copy(width = v) } },
                modifier = Modifier.weight(1f)
            )
            com.example.inkstudio.ui.components.ScrubMetricChip(
                label = "HEIGHT", value = node.height, min = 8f, max = 1400f, step = 2f,
                colors = pass6Colors, tag = "vector_field_height",
                onValueChange = { v -> vm.updateSelectedNode(false) { it.copy(height = v) } },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.card)
                    .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                    .clickable { vm.centerSelectedOnArtboard() }
                    .testTag("vector_quick_center"),
                contentAlignment = Alignment.Center
            ) { Text("Center", fontFamily = Jakarta, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = pal.ink) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.card)
                    .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                    .clickable { vm.fullWidthSelected() }
                    .testTag("vector_quick_full_width"),
                contentAlignment = Alignment.Center
            ) { Text("Full W", fontFamily = Jakarta, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = pal.ink) }
        }
    }

    if (shapeKind != null) {
        // Shape layers: Corner, Sides, Points, Inner and a full-width Rotate chip (mockup 30).
        WebSecRow("SHAPE", "LIVE SHAPE", pal)
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                com.example.inkstudio.ui.components.ScrubMetricChip(
                    label = "CORNER", value = com.example.inkstudio.engine.CornerMath.radiiOf(node).tl, min = 0f, max = com.example.inkstudio.engine.CornerMath.maxRadius(node.width, node.height).coerceAtLeast(1f), step = 1f,
                    colors = pass6Colors, tag = "inspector_shape_corner",
                    onValueChange = { v -> vm.setCornerRadius(state.cornerActiveIndex, v, false) },
                    modifier = Modifier.weight(1f)
                )
                com.example.inkstudio.ui.components.ScrubMetricChip(
                    label = "SIDES", value = node.sides.toFloat(), min = 3f, max = 16f, step = 1f,
                    colors = pass6Colors, tag = "inspector_shape_sides",
                    onValueChange = { v -> vm.updateSelectedNode(false) { it.copy(sides = v.roundToInt()) } },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                com.example.inkstudio.ui.components.ScrubMetricChip(
                    label = "POINTS", value = node.pointsCount.toFloat(), min = 3f, max = 24f, step = 1f,
                    colors = pass6Colors, tag = "inspector_shape_points",
                    onValueChange = { v -> vm.updateSelectedNode(false) { it.copy(pointsCount = v.roundToInt()) } },
                    modifier = Modifier.weight(1f)
                )
                com.example.inkstudio.ui.components.ScrubMetricChip(
                    label = "INNER", value = node.innerRadius * 100f, min = 15f, max = 90f, step = 1f, suffix = "%",
                    colors = pass6Colors, tag = "inspector_shape_inner",
                    onValueChange = { v -> vm.updateSelectedNode(false) { it.copy(innerRadius = v / 100f) } },
                    modifier = Modifier.weight(1f)
                )
            }
            com.example.inkstudio.ui.components.ScrubMetricChip(
                label = "ROTATE", value = node.rotation, min = -180f, max = 180f, step = 1f, suffix = "°",
                colors = pass6Colors, tag = "inspector_shape_rotate",
                onValueChange = { v -> vm.updateSelectedNode(false) { it.copy(rotation = v) } },
                modifier = Modifier.fillMaxWidth()
            )
        }
    } else {
        WebSecRow("GEOMETRY", "SCRUB PX", pal)
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                com.example.inkstudio.ui.components.ScrubMetricChip(
                    label = "ROTATION", value = node.rotation, min = -180f, max = 180f, step = 1f, suffix = "°",
                    colors = pass6Colors, tag = "vector_field_rotation",
                    onValueChange = { v -> vm.updateSelectedNode(false) { it.copy(rotation = v) } },
                    modifier = Modifier.weight(1f)
                )
                com.example.inkstudio.ui.components.ScrubMetricChip(
                    label = "RADIUS", value = com.example.inkstudio.engine.CornerMath.radiiOf(node).tl, min = 0f, max = com.example.inkstudio.engine.CornerMath.maxRadius(node.width, node.height).coerceAtLeast(1f), step = 1f,
                    colors = pass6Colors, tag = "vector_field_radius",
                    onValueChange = { v -> vm.setCornerRadius(state.cornerActiveIndex, v, false) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WebFieldBox("POINTS", anchors.size.toString(), pal, Modifier.weight(1f), tag = "vector_field_points")
            }
        }
    }

    // Phase D: round corners and outline stroke for shapes and paths.
    CornersSection(node, state, vm, pal, pass6Colors)
    OutlineStrokeSection(state, vm, pal, pass6Colors)
    // Phase E: offset path.
    OffsetSection(node, state, vm, pal, pass6Colors)
    // Phase F: image trace (image layers only).
    if (node.type == com.example.inkstudio.model.NodeType.IMAGE) TraceSection(node, state, vm, pal, pass6Colors)

    WebSecRow("ALIGN", "TO BOARD", pal)
    com.example.inkstudio.ui.components.AlignCard(
        colors = pass6Colors,
        onAlign = vm::alignSelection,
        modifier = Modifier.padding(top = 7.dp).testTag("inspector_align_card")
    )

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
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        MockBtn(
            label = "Clip mask",
            style = MockBtnStyle.CARD,
            pal = pal,
            onClick = { vm.makeClipMask() },
            modifier = Modifier.weight(1f),
            tag = "vector_make_clip_mask"
        )
        MockBtn(
            label = "Release clip",
            style = MockBtnStyle.CARD,
            pal = pal,
            onClick = { vm.releaseClipMask() },
            modifier = Modifier.weight(1f),
            tag = "vector_release_clip_mask"
        )
    }
    if (state.selectedAnchorIndex != null) {
        val idx = state.selectedAnchorIndex!!
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            com.example.inkstudio.engine.PathNodeType.entries.forEach { type ->
                MockBtn(
                    label = type.label,
                    style = MockBtnStyle.CARD,
                    pal = pal,
                    onClick = { vm.convertSelectedAnchor(type) },
                    modifier = Modifier.weight(1f),
                    tag = "vector_anchor_type_${type.name.lowercase()}"
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MockBtn(
                label = "Delete anchor ${idx + 1}",
                style = MockBtnStyle.INK,
                pal = pal,
                onClick = { vm.deleteSelectedAnchor(com.example.inkstudio.engine.NodeDeleteMode.KEEP_GEOMETRY) },
                modifier = Modifier.weight(1f),
                tag = "vector_delete_anchor"
            )
            MockBtn(
                label = "Fit curve delete",
                style = MockBtnStyle.CARD,
                pal = pal,
                onClick = { vm.deleteSelectedAnchor(com.example.inkstudio.engine.NodeDeleteMode.FIT_TO_CURVE) },
                modifier = Modifier.weight(1f),
                tag = "vector_fit_delete_anchor"
            )
        }
    }
    } else if (subTab == com.example.inkstudio.engine.InspectorSubTab.STYLE) {
    WebSecRow("COLOR", if (fillHex == null && strokeHexVal != null) "STROKE ONLY" else "FILL · STROKE", pal, top = 0.dp)
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        VectorColorRow(
            label = "FILL",
            hex = fillHex,
            pal = pal,
            tag = "vector_color_fill",
            onClick = { colorTarget = "fill" }
        )
        VectorColorRow(
            label = "STROKE",
            hex = strokeHexVal,
            pal = pal,
            tag = "vector_color_stroke",
            onClick = { colorTarget = "stroke" }
        )
    }
    Spacer(Modifier.height(8.dp))
    val boardBg = state.artboard.backgroundHex.takeIf { it.startsWith("#") }
        ?: if (state.themeDark) "#121211" else "#F4F1EA"
    com.example.inkstudio.ui.components.ColorContrastBar(
        foregroundHex = if (fillHex == null && strokeHexVal != null) strokeHexVal else fillColor,
        backgroundHex = boardBg,
        recentColors = state.recentColors,
        onSelectSwatch = { hex -> applyColor(hex) }
    )
    PosterInkControls(
        node = node,
        pal = pal,
        onPickInk = { hex -> applyColor(hex) },
        onPickBlend = { mode -> vm.setSelectedBlendMode(mode) }
    )
    Spacer(Modifier.height(8.dp))
    com.example.inkstudio.ui.components.GradientStopEditorCard(
        node = node,
        colors = pass6Colors,
        onUpdateGradient = { grad, record -> vm.updateGradientFill(node.id, grad, recordHistory = record) },
        onClearGradient = { vm.updateSelectedNode(true) { it.copy(fill = it.fill.copy(gradient = null, radial = null)) } },
        onUpdateRadial = { grad, record -> vm.updateRadialGradientFill(node.id, grad, recordHistory = record) }
    )
    com.example.inkstudio.ui.components.StyleAndRepeatCard(
        hasCopiedStyle = state.copiedStyle != null,
        colors = pass6Colors,
        onCopyStyle = vm::copySelectedStyle,
        onPasteStyle = vm::pasteStyleToSelected,
        onSaveSymbol = { vm.saveSelectedAsComponent() },
        onRepeatGrid = vm::repeatSelectedGrid,
        onRepeatRadial = vm::repeatSelectedRadial
    )
    VectorStrokeControls(node, pal, vm)
    } else if (subTab == com.example.inkstudio.engine.InspectorSubTab.FLOW) {
    com.example.inkstudio.ui.components.PrototypeLinkCard(
        node = node,
        artboards = state.artboards,
        activeArtboardId = state.activeArtboardId,
        colors = pass6Colors,
        onSetLink = { targetId, transition, trigger, delayMs ->
            vm.setPrototypeLink(node.id, targetId, transition, trigger, delayMs)
        },
        onSetStartBoard = vm::setPrototypeStartBoard,
        onPreview = { vm.setPrototypePreviewOpen(true) }
    )
    com.example.inkstudio.ui.components.SavedSymbolsStrip(
        symbols = state.savedComponents,
        colors = pass6Colors,
        onInsert = vm::insertSavedComponent,
        onDelete = vm::deleteSavedComponent
    )
    } else {
    com.example.inkstudio.ui.components.OneTapAnimationPresetsCard(
        colors = pass6Colors,
        onApplySimple = { preset ->
            vm.applySimpleAnimationPreset(preset)
            ensurePlaying(vm)
        },
        onApplyKinetic = { preset ->
            vm.applyKineticPresetToSelected(preset)
            ensurePlaying(vm)
        },
        onClear = vm::clearSelectedKeyframes
    )
    Spacer(Modifier.height(8.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(pal.ink)
            .clickable { vm.openSheet(SheetTab.MOTION) }
            .testTag("vector_open_timeline"),
        contentAlignment = Alignment.Center
    ) {
        Text("Open Timeline & Motion", fontFamily = Jakarta, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = pal.bg)
    }
    }
    colorTarget?.let { which ->
        val current = if (which == "fill") (fillHex ?: "") else (strokeHexVal ?: fillHex ?: "")
        ColorPickerDialog(
            target = ColorPickTarget(
                key = which,
                label = if (which == "fill") "Fill" else "Stroke",
                current = current,
                isProp = false
            ),
            onDismiss = { colorTarget = null },
            alpha = node.opacity,
            onAlphaChange = { v -> vm.updateSelectedNode(false) { it.copy(opacity = v.coerceIn(0.05f, 1f)) } },
            onStartPick = {
                colorTarget = null
                vm.selectTool(ToolId.EYEDROPPER)
                vm.announce("Tap a layer to sample its colour")
            },
            onPick = { hex ->
                colorTarget = null
                if (which == "stroke") {
                    vm.updateSelectedNode(true) { n ->
                        n.copy(strokeHex = hex, strokeWidth = if (n.strokeWidth <= 0f) 2f else n.strokeWidth)
                    }
                    vm.recordRecentColor(hex)
                    vm.announce("Stroke color $hex")
                } else {
                    applyColor(hex)
                }
            }
        )
    }
}

/** Tap-to-edit colour row for the vector inspector: swatch, label, hex value. */
@Composable
private fun VectorColorRow(
    label: String,
    hex: String?,
    pal: WebSheetPalette,
    tag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(pal.card)
            .border(1.dp, pal.line, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (hex != null) colorFromHex(hex, Color.Transparent) else Color.Transparent)
                .border(1.dp, mockLine2(pal), RoundedCornerShape(7.dp))
        )
        Text(
            text = label,
            fontFamily = Jakarta,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = pal.muted,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = hex?.uppercase(Locale.US) ?: "NONE",
            fontFamily = FontFamily.Monospace,
            fontSize = 13.5.sp,
            color = pal.ink
        )
        Text(
            text = "EDIT",
            fontFamily = Jakarta,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = pal.ink
        )
    }
}

@Composable
private fun WebLayerInspector(
    node: SceneNode,
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    subTab: com.example.inkstudio.engine.InspectorSubTab,
    pass6Colors: com.example.inkstudio.ui.components.Pass6CardColors
) {
    val artboard = state.artboard
    val typeLabel = if (node.type == NodeType.COMPONENT) "CARD" else node.type.name
    var fillPick by remember { mutableStateOf(false) }
    var strokePick by remember { mutableStateOf(false) }

    InspectorHead(
        pal = pal,
        name = node.name,
        sub = "$typeLabel · 1 ITEM",
        pct = "${Math.round(node.opacity * 100)}%",
        icon = { InspectorLayerIcon(pal) }
    )
    Spacer(Modifier.height(10.dp))

    when (subTab) {
        com.example.inkstudio.engine.InspectorSubTab.LAYOUT -> {
    WebSecRow("POSITION & SIZE", "DRAG TO SCRUB", pal, top = 0.dp)
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val isLiveBlock = !node.htmlBlockId.isNullOrBlank()
        val liveFitClass = if (isLiveBlock) {
            val rec = state.htmlBlocks.firstOrNull { it.id == node.htmlBlockId }
            if (rec != null) com.example.inkstudio.data.BlockFitClasses.classFor(rec, state.blockContentBox[node.id])
            else com.example.inkstudio.data.BlockFitClass.LAYOUT
        } else com.example.inkstudio.data.BlockFitClass.LAYOUT
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            com.example.inkstudio.ui.components.ScrubMetricChip(
                label = "X", value = node.x, min = -200f, max = artboard.x + artboard.width + 200f, step = 1f,
                colors = pass6Colors, tag = "inspector_field_x",
                onValueChange = { v -> vm.updateSelectedNode(false) { it.copy(x = v) } },
                modifier = Modifier.weight(1f)
            )
            com.example.inkstudio.ui.components.ScrubMetricChip(
                label = "Y", value = node.y, min = -200f, max = artboard.y + artboard.height + 400f, step = 1f,
                colors = pass6Colors, tag = "inspector_field_y",
                onValueChange = { v -> vm.updateSelectedNode(false) { it.copy(y = v) } },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            com.example.inkstudio.ui.components.ScrubMetricChip(
                label = "WIDTH", value = node.width, min = 12f, max = 1400f, step = 2f,
                colors = pass6Colors, tag = "inspector_field_width",
                onValueChange = { v ->
                    if (isLiveBlock) vm.setBlockWidth(node.id, v)
                    else vm.updateSelectedNode(false) { it.copy(width = v) }
                },
                modifier = Modifier.weight(1f)
            )
            com.example.inkstudio.ui.components.ScrubMetricChip(
                label = "HEIGHT", value = node.height, min = 1f, max = 2000f, step = 2f,
                enabled = !isLiveBlock, colors = pass6Colors, tag = "inspector_field_height",
                onValueChange = { v -> vm.updateSelectedNode(false) { it.copy(height = v) } },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            com.example.inkstudio.ui.components.ScrubMetricChip(
                label = "ROTATION", value = node.rotation, min = -180f, max = 180f, step = 1f, suffix = "°",
                colors = pass6Colors, tag = "inspector_field_rotation",
                onValueChange = { v -> vm.updateSelectedNode(false) { it.copy(rotation = v) } },
                modifier = Modifier.weight(1f)
            )
            com.example.inkstudio.ui.components.ScrubMetricChip(
                label = "RADIUS", value = node.cornerRadius, min = 0f, max = 120f, step = 1f,
                colors = pass6Colors, tag = "inspector_field_radius",
                onValueChange = { v -> vm.updateSelectedNode(false) { it.copy(cornerRadius = v) } },
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.card)
                    .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                    .clickable { vm.centerSelectedOnArtboard() }
                    .testTag("inspector_quick_center"),
                contentAlignment = Alignment.Center
            ) { Text("Center", fontFamily = Jakarta, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = pal.ink) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.card)
                    .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                    .clickable { vm.fullWidthSelected() }
                    .testTag("inspector_quick_full_width"),
                contentAlignment = Alignment.Center
            ) { Text("Full W", fontFamily = Jakarta, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = pal.ink) }
        }
        if (isLiveBlock) {
            // Width step buttons and fit actions as full-width buttons.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(pal.card)
                        .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                        .clickable { vm.setBlockWidth(node.id, node.width - 8f) }
                        .testTag("inspector_width_minus"),
                    contentAlignment = Alignment.Center
                ) { Text("− Width", fontFamily = Jakarta, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = pal.ink) }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(pal.card)
                        .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                        .clickable { vm.setBlockWidth(node.id, node.width + 8f) }
                        .testTag("inspector_width_plus"),
                    contentAlignment = Alignment.Center
                ) { Text("+ Width", fontFamily = Jakarta, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = pal.ink) }
            }
            if (liveFitClass == com.example.inkstudio.data.BlockFitClass.LAYOUT) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(pal.ink)
                        .clickable { vm.fitBlockToBoard(node.id, fill = true) }
                        .testTag("inspector_fit_board"),
                    contentAlignment = Alignment.Center
                ) { Text("Fit to board", fontFamily = Jakarta, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = pal.bg) }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(pal.card)
                            .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                            .clickable { vm.fitBlockToBoard(node.id, fill = false) }
                            .testTag("inspector_fit_content"),
                        contentAlignment = Alignment.Center
                    ) { Text("Fit content", fontFamily = Jakarta, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = pal.ink) }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(pal.ink)
                            .clickable { vm.fitBlockToBoard(node.id, fill = true) }
                            .testTag("inspector_fill_width"),
                        contentAlignment = Alignment.Center
                    ) { Text("Fill board width", fontFamily = Jakarta, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = pal.bg) }
                }
            }
        }
    }

    if (node.type == NodeType.IMAGE) {
        WebSecRow("IMAGE FIT", if (node.imageFit == "fit") "WHOLE IMAGE" else "FILL BOX", pal)
        MockSeg(
            options = listOf("Fit" to (node.imageFit == "fit"), "Fill" to (node.imageFit != "fit")),
            pal = pal,
            onSelect = { idx ->
                vm.updateSelectedNode(true) { it.copy(imageFit = if (idx == 0) "fit" else "fill") }
                vm.announce(if (idx == 0) "Image fit: whole image" else "Image fit: fill box")
            },
            modifier = Modifier.padding(top = 7.dp),
            tags = listOf("inspector_image_fit", "inspector_image_fill")
        )
    }

    // Mockup 21 order: summary -> scrub grid -> typography -> align.
    if (node.type == NodeType.TEXT) {
        val boardBg = state.artboard.backgroundHex.takeIf { it.startsWith("#") }
            ?: if (state.themeDark) "#121211" else "#F4F1EA"
        com.example.inkstudio.ui.components.TextTypographyCard(
            node = node,
            backgroundHex = boardBg,
            recentColors = state.recentColors,
            onUpdateNode = { record, updater -> vm.updateSelectedNode(record, updater) },
            onApplyTextColor = { hex ->
                vm.updateSelectedNode(true) { n -> n.copy(textColorHex = hex) }
                vm.recordRecentColor(hex)
                vm.announce("Applied text color $hex")
            }
        )
    }

    WebSecRow("ALIGN", "TO BOARD", pal)
    com.example.inkstudio.ui.components.AlignCard(
        colors = pass6Colors,
        onAlign = vm::alignSelection,
        modifier = Modifier.padding(top = 7.dp).testTag("inspector_align_card")
    )
    Spacer(Modifier.height(10.dp))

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
                    fontSize = 12.sp,
                    lineHeight = 14.6.sp,
                    fontWeight = FontWeight(650),
                    color = pal.ink,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = desc,
                    fontFamily = Jakarta,
                    fontSize = 11.5.sp,
                    lineHeight = 15.5.sp,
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
            fontSize = 10.5.sp,
            lineHeight = 15.sp,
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
                fontSize = 11.sp,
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
        }

        com.example.inkstudio.engine.InspectorSubTab.STYLE -> {
    // Fill, opacity and stroke: colour rows open the wheel picker; opacity has a slider + field.
    val fillHexNow = node.fill.solidHex.takeIf { isHex6(it) && !it.equals("transparent", true) }
    val strokeHexNow = node.strokeHex.takeIf { isHex6(it) && !it.equals("transparent", true) }
    WebSecRow("FILL & STROKE", "1 / 1", pal, top = 0.dp)
    Column(
        modifier = webCardModifier(pal, 13, 7).padding(horizontal = 11.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clickable { fillPick = true }
                .testTag("inspector_fill_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PickerSwatch(hex = fillHexNow, pal = pal, size = 30.dp, modifier = Modifier.testTag("inspector_fill_swatch"))
            Column(Modifier.weight(1f)) {
                Text(
                    "Fill",
                    fontFamily = Jakarta,
                    fontSize = 13.5.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pal.ink
                )
                Text(
                    text = if (node.fill.gradient != null) "Gradient" else (fillHexNow?.uppercase(Locale.US) ?: "None"),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    color = pal.muted,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Edit", fontFamily = Jakarta, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = pal.ink)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Opacity",
                fontFamily = Jakarta,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = pal.ink,
                modifier = Modifier.width(66.dp)
            )
            WebRangeSlider(
                value = node.opacity * 100f,
                min = 0f,
                max = 100f,
                pal = pal,
                onValueChange = { raw ->
                    val v = raw.coerceIn(0f, 100f) / 100f
                    vm.updateSelectedNode(true) { it.copy(opacity = v) }
                },
                modifier = Modifier.weight(1f).height(28.dp).testTag("inspector_opacity_slider")
            )
            InlineNumberField(
                value = Math.round(node.opacity * 100).toString(),
                pal = pal,
                width = 56.dp,
                tag = "inspector_opacity",
                onValue = { raw ->
                    val v = raw.coerceIn(0f, 100f) / 100f
                    vm.updateSelectedNode(true) { it.copy(opacity = v) }
                }
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clickable(enabled = node.strokeWidth > 0f) { strokePick = true }
                .testTag("inspector_stroke_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PickerSwatch(hex = strokeHexNow, pal = pal, size = 30.dp, modifier = Modifier.testTag("inspector_stroke_swatch"))
            Column(Modifier.weight(1f)) {
                Text(
                    "Stroke",
                    fontFamily = Jakarta,
                    fontSize = 13.5.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pal.ink
                )
                Text(
                    text = if (node.strokeWidth <= 0f) "No stroke" else (strokeHexNow?.uppercase(Locale.US) ?: "None"),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    color = pal.muted,
                    maxLines = 1
                )
            }
            if (node.strokeWidth > 0f) {
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Edit", fontFamily = Jakarta, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = pal.ink)
                }
            }
        }
        if (node.strokeWidth > 0f) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Stroke width",
                    fontFamily = Jakarta,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pal.ink,
                    modifier = Modifier.weight(1f)
                )
                InlineNumberField(
                    value = Math.round(node.strokeWidth).toString(),
                    pal = pal,
                    width = 56.dp,
                    tag = "inspector_stroke_width",
                    onValue = { raw ->
                        val v = raw.coerceAtLeast(0f)
                        vm.updateSelectedNode(true) { it.copy(strokeWidth = v) }
                    }
                )
                Text("px", fontFamily = Jakarta, fontSize = 13.5.sp, color = pal.muted)
            }
        }
    }
    com.example.inkstudio.ui.components.GradientStopEditorCard(
        node = node,
        colors = pass6Colors,
        onUpdateGradient = { grad, record -> vm.updateGradientFill(node.id, grad, recordHistory = record) },
        onClearGradient = { vm.updateSelectedNode(true) { it.copy(fill = it.fill.copy(gradient = null, radial = null)) } },
        onUpdateRadial = { grad, record -> vm.updateRadialGradientFill(node.id, grad, recordHistory = record) }
    )
    PosterInkControls(
        node = node,
        pal = pal,
        onPickInk = { hex ->
            vm.updateSelectedNode(true) { it.copy(fill = it.fill.copy(solidHex = hex)) }
            vm.recordRecentColor(hex)
            vm.announce("Fill color $hex")
        },
        onPickBlend = { mode -> vm.setSelectedBlendMode(mode) }
    )
    // Style order: Fill & Stroke card -> gradient -> Poster inks -> Style & Repeat (one place only).
    com.example.inkstudio.ui.components.StyleAndRepeatCard(
        hasCopiedStyle = state.copiedStyle != null,
        colors = pass6Colors,
        onCopyStyle = vm::copySelectedStyle,
        onPasteStyle = vm::pasteStyleToSelected,
        onSaveSymbol = { vm.saveSelectedAsComponent() },
        onRepeatGrid = vm::repeatSelectedGrid,
        onRepeatRadial = vm::repeatSelectedRadial
    )
    if (node.type == NodeType.TEXT) {
        // Phase D: text frames round as a clip (glyphs stay text).
        CornersSection(node, state, vm, pal, pass6Colors)
    }
    OutlineStrokeSection(state, vm, pal, pass6Colors)
    OffsetSection(node, state, vm, pal, pass6Colors)
    // Phase F: image trace (image layers only).
    if (node.type == com.example.inkstudio.model.NodeType.IMAGE) TraceSection(node, state, vm, pal, pass6Colors)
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
                            fontSize = 12.sp,
                            lineHeight = 15.4.sp,
                            fontWeight = FontWeight(650),
                            color = pal.ink,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = "MOTION EFFECT",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp,
                            lineHeight = 13.4.sp,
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

        }

        com.example.inkstudio.engine.InspectorSubTab.FLOW -> {
    com.example.inkstudio.ui.components.PrototypeLinkCard(
        node = node,
        artboards = state.artboards,
        activeArtboardId = state.activeArtboardId,
        colors = pass6Colors,
        onSetLink = { targetId, transition, trigger, delayMs ->
            vm.setPrototypeLink(node.id, targetId, transition, trigger, delayMs)
        },
        onSetStartBoard = vm::setPrototypeStartBoard,
        onPreview = { vm.setPrototypePreviewOpen(true) }
    )
    com.example.inkstudio.ui.components.SavedSymbolsStrip(
        symbols = state.savedComponents,
        colors = pass6Colors,
        onInsert = vm::insertSavedComponent,
        onDelete = vm::deleteSavedComponent
    )
        }

        com.example.inkstudio.engine.InspectorSubTab.MOTION -> {
    com.example.inkstudio.ui.components.OneTapAnimationPresetsCard(
        colors = pass6Colors,
        onApplySimple = { preset ->
            vm.applySimpleAnimationPreset(preset)
            ensurePlaying(vm)
        },
        onApplyKinetic = { preset ->
            vm.applyKineticPresetToSelected(preset)
            ensurePlaying(vm)
        },
        onClear = vm::clearSelectedKeyframes
    )
    Spacer(Modifier.height(10.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(pal.card)
                .border(1.dp, pal.line, RoundedCornerShape(12.dp))
                .clickable { vm.toggleTimelinePocketVisible() }
                .testTag("inspector_toggle_timeline_pocket"),
            contentAlignment = Alignment.Center
        ) {
            Text("Timeline Bar", fontFamily = Jakarta, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = pal.ink)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(pal.ink)
                .clickable { vm.openSheet(SheetTab.MOTION) }
                .testTag("inspector_open_motion"),
            contentAlignment = Alignment.Center
        ) {
            Text("Full Motion", fontFamily = Jakarta, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = pal.bg)
        }
    }
        }
    }
    Spacer(Modifier.height(12.dp))
    if (fillPick) {
        ColorPickerDialog(
            target = ColorPickTarget(
                key = "inspector_fill",
                label = "Fill",
                current = if (isHex6(node.fill.solidHex)) node.fill.solidHex else "#",
                isProp = false
            ),
            onDismiss = { fillPick = false },
            alpha = node.opacity,
            onAlphaChange = { v -> vm.updateSelectedNode(false) { it.copy(opacity = v.coerceIn(0.05f, 1f)) } },
            onStartPick = {
                fillPick = false
                vm.selectTool(ToolId.EYEDROPPER)
                vm.announce("Tap a layer to sample its colour")
            },
            onPick = { hex ->
                fillPick = false
                vm.updateSelectedNode(true) { it.copy(fill = it.fill.copy(solidHex = hex)) }
                vm.recordRecentColor(hex)
                vm.announce("Fill color $hex")
            }
        )
    }
    if (strokePick) {
        ColorPickerDialog(
            target = ColorPickTarget(
                key = "inspector_stroke",
                label = "Stroke",
                current = if (isHex6(node.strokeHex)) node.strokeHex else "#",
                isProp = false
            ),
            onDismiss = { strokePick = false },
            onPick = { hex ->
                strokePick = false
                vm.updateSelectedNode(true) { it.copy(strokeHex = hex, strokeWidth = if (it.strokeWidth <= 0f) 2f else it.strokeWidth) }
                vm.recordRecentColor(hex)
                vm.announce("Stroke color $hex")
            }
        )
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
            fontSize = 12.sp,
            color = pal.muted
        )
        trailing()
    }
}

private data class OutputFieldSpec(
    val label: String,
    val value: Int,
    val tag: String,
    val onValue: (Int) -> Unit
)

@Composable
private fun OutputIntRow(pal: WebSheetPalette, fields: List<OutputFieldSpec>) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        fields.forEach { spec ->
            OutputIntField(
                label = spec.label,
                value = spec.value,
                pal = pal,
                tag = spec.tag,
                modifier = Modifier.weight(1f),
                onValue = spec.onValue
            )
        }
    }
}

@Composable
private fun OutputIntField(
    label: String,
    value: Int,
    pal: WebSheetPalette,
    tag: String,
    modifier: Modifier = Modifier,
    onValue: (Int) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var text by remember(value) { mutableStateOf(value.toString()) }
    val shape = RoundedCornerShape(10.dp)
    Column(modifier = modifier) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            letterSpacing = 0.6.sp,
            color = pal.muted
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(shape)
                .background(pal.bg)
                .border(1.dp, pal.line, shape)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicTextField(
                value = text,
                onValueChange = { raw ->
                    text = raw.filter { it.isDigit() }.take(4)
                    text.toIntOrNull()?.let(onValue)
                },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pal.ink,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                ),
                cursorBrush = SolidColor(pal.lav),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth().testTag(tag)
            )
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
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .width(width)
            .height(38.dp)
            .clip(shape)
            .background(pal.bg)
            .border(1.dp, pal.line, shape)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicTextField(
            value = text,
            onValueChange = { raw ->
                text = raw.filter { it.isDigit() || it == '.' }.take(5)
                text.toFloatOrNull()?.let(onValue)
            },
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = pal.ink,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            ),
            cursorBrush = SolidColor(pal.lav),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth().testTag(tag)
        )
    }
}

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
            fontSize = 11.sp,
            letterSpacing = 0.896.sp,
            color = pal.muted
        )
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.5.sp,
            letterSpacing = 0.28.sp,
            color = pal.ink
        )
    }
}

private data class WebExportFormat(val id: String, val label: String, val kind: String, val glyph: String)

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
    var xpFormat by remember { mutableStateOf("png") }
    var formatMenuOpen by remember { mutableStateOf(false) }
    var pngScale by remember { mutableStateOf(2) }
    var pngTransparent by remember { mutableStateOf(false) }
    var exportAllBoards by remember { mutableStateOf(false) }
    var posterAspect by remember { mutableStateOf(com.example.inkstudio.engine.LayoutMath.PosterAspect.PORTRAIT_4_5) }
    var includePosterHud by remember { mutableStateOf(true) }
    var output by remember { mutableStateOf<WebCodeOutput?>(null) }
    var encodingMp4 by remember { mutableStateOf(false) }
    var mp4Progress by remember { mutableStateOf(0f) }
    var encodingLabel by remember { mutableStateOf("MP4") }
    var mp4Resolution by remember { mutableStateOf(com.example.inkstudio.engine.SceneVideoExporter.ExportResolution.HD_720) }
    val mainPlan = com.example.inkstudio.engine.OutputPlan
        .forExport(state.outputs, state.motion.durationMs)
    val mp4Fps = mainPlan.fps
    var exportLoopMode by remember { mutableStateOf(state.motion.loopMode) }
    val poster = rememberPosterBitmap(state)
    val artboard = state.artboard
    val scopedFormats = setOf("pdf", "svg", "png", "zip", "ai", "psd")
    val multiBoard = state.artboards.size > 1
    val scopeAll = xpFormat in scopedFormats && exportAllBoards && multiBoard
    // Dotted / lighter: the export CTA follows the wheel accent (lavender, or amber for thermal).
    val exportAccent = if (state.wheelPalette == com.example.inkstudio.data.WheelPalette.THERMAL) {
        if (state.themeDark) Color(0xFFF59E0B) else Color(0xFFB45309)
    } else pal.lav
    val exportAccentInk = if (state.wheelPalette == com.example.inkstudio.data.WheelPalette.THERMAL) Color(0xFF18181B) else pal.lavInk

    fun exportMp4() {
        if (encodingMp4) return
        encodingMp4 = true
        encodingLabel = "MP4 (${mp4Resolution.label} · ${mp4Fps} FPS)"
        mp4Progress = 0f
        scope.launch {
            val result = ExportFiles.mp4File(
                context = context,
                artboard = artboard,
                nodes = state.nodes,
                sceneDurationMs = state.motion.durationMs,
                fontResolver = fontResolver,
                resolution = mp4Resolution,
                outputs = state.outputs,
                loopMode = exportLoopMode,
                onProgress = { p -> mp4Progress = p }
            )
            encodingMp4 = false
            mp4Progress = 0f
            result.onSuccess { file ->
                ExportFiles.share(context, listOf(file), "video/mp4", "Export MP4 video")
                vm.announce("Exported ${file.name}")
            }.onFailure { err ->
                vm.announce("MP4 export failed: ${err.message ?: "encoder unavailable"}")
            }
        }
    }

    fun exportGif() {
        if (encodingMp4) return
        encodingMp4 = true
        val gifFps = com.example.inkstudio.engine.OutputPlan.forExport(state.outputs, state.motion.durationMs, legacyDefaultFps = 12).fps
        encodingLabel = "GIF (${gifFps} FPS · ${exportLoopMode.label})"
        mp4Progress = 0f
        scope.launch {
            val result = ExportFiles.gifFile(
                context = context,
                artboard = artboard,
                nodes = state.nodes,
                sceneDurationMs = state.motion.durationMs,
                loopMode = exportLoopMode,
                fontResolver = fontResolver,
                outputs = state.outputs,
                onProgress = { p -> mp4Progress = p }
            )
            encodingMp4 = false
            mp4Progress = 0f
            result.onSuccess { file ->
                ExportFiles.share(context, listOf(file), "image/gif", "Export animated GIF")
                vm.announce("Exported ${file.name}")
            }.onFailure { err ->
                vm.announce("GIF export failed: ${err.message ?: "export failed"}")
            }
        }
    }

    fun sharePoster(shareTitle: String) {
        scope.launch {
            val file = runCatching {
                ExportFiles.posterFile(
                    context = context,
                    artboard = artboard,
                    nodes = state.nodes,
                    themeDark = state.themeDark,
                    timeMs = state.motion.currentTimeMs,
                    fontResolver = fontResolver,
                    aspect = posterAspect,
                    includeHud = includePosterHud,
                    outputs = state.outputs,
                    sceneDurationMs = state.motion.durationMs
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
            if (scopeAll) {
                val all = runCatching {
                    ExportFiles.svgAllFile(
                        context = context,
                        artboards = state.artboards,
                        nodes = state.nodes,
                        activeArtboardId = state.activeArtboardId,
                        includeBackground = true,
                        timeMs = state.motion.currentTimeMs,
                        outputs = state.outputs,
                        sceneDurationMs = state.motion.durationMs
                    )
                }.getOrNull()
                if (all != null) {
                    ExportFiles.share(context, listOf(all.first), "image/svg+xml", "Export SVG")
                    vm.announce("Exported ${all.first.name}" + missingLinksSuffix(state.nodes, context))
                } else {
                    vm.announce("Could not export SVG")
                }
                return@launch
            }
            val files = runCatching {
                ExportFiles.svgFiles(
                    context = context,
                    artboards = listOf(artboard),
                    nodes = state.nodes,
                    includeBackground = true,
                    timeMs = state.motion.currentTimeMs,
                    allArtboards = state.artboards,
                    outputs = state.outputs,
                    sceneDurationMs = state.motion.durationMs
                )
            }.getOrNull()
            val first = files?.firstOrNull()
            if (first != null) {
                ExportFiles.share(context, listOf(first.first), "image/svg+xml", "Export SVG")
                vm.announce("Exported ${first.first.name}" + missingLinksSuffix(state.nodes, context))
            } else {
                vm.announce("Could not export SVG")
            }
        }
    }

    fun exportPng() {
        scope.launch {
            if (scopeAll) {
                val file = runCatching {
                    ExportFiles.pngAllFile(
                        context = context,
                        artboards = state.artboards,
                        nodes = state.nodes,
                        activeArtboardId = state.activeArtboardId,
                        scale = pngScale,
                        includeBackground = !pngTransparent,
                        timeMs = state.motion.currentTimeMs,
                        fontResolver = fontResolver,
                        outputs = state.outputs,
                        sceneDurationMs = state.motion.durationMs
                    )
                }.getOrNull()
                if (file != null) {
                    ExportFiles.share(context, listOf(file), "image/png", "Export PNG")
                    vm.announce("Exported ${file.name}")
                } else {
                    vm.announce("Could not export PNG")
                }
                return@launch
            }
            val files = runCatching {
                ExportFiles.pngFiles(
                    context = context,
                    artboards = listOf(artboard),
                    nodes = state.nodes,
                    scale = pngScale,
                    includeBackground = !pngTransparent,
                    timeMs = state.motion.currentTimeMs,
                    fontResolver = fontResolver,
                    outputs = state.outputs,
                    sceneDurationMs = state.motion.durationMs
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

    fun exportPdf() {
        if (encodingMp4) return
        val boards = if (scopeAll) state.artboards else listOf(artboard)
        encodingMp4 = true
        encodingLabel = "PDF (${boards.size} page${if (boards.size == 1) "" else "s"})"
        mp4Progress = 0f
        scope.launch {
            val result = ExportFiles.pdfFile(
                context = context,
                artboards = boards,
                nodes = state.nodes,
                activeArtboardId = state.activeArtboardId,
                includeBackground = true,
                themeDark = state.themeDark,
                timeMs = state.motion.currentTimeMs,
                fontResolver = fontResolver,
                startFirst = true,
                allArtboards = state.artboards,
                bleeds = state.pages.associate { it.id to it.bleed },
                cropMarks = state.exportIncludeCropMarks,
                onProgress = { p -> mp4Progress = p },
                outputs = state.outputs,
                sceneDurationMs = state.motion.durationMs
            )
            encodingMp4 = false
            mp4Progress = 0f
            result.onSuccess { file ->
                ExportFiles.share(context, listOf(file), "application/pdf", "Export PDF")
                vm.announce("Exported ${file.name}" + missingLinksSuffix(state.nodes, context))
            }.onFailure { err ->
                vm.announce("PDF export failed: ${err.message ?: "export failed"}")
            }
        }
    }

    fun exportZip() {
        if (encodingMp4) return
        val boards = if (scopeAll) state.artboards else listOf(artboard)
        encodingMp4 = true
        encodingLabel = "ZIP"
        mp4Progress = 0f
        scope.launch {
            val result = runCatching {
                ExportFiles.zipFiles(
                    context = context,
                    artboards = boards,
                    nodes = state.nodes,
                    scale = pngScale,
                    includeBackground = !pngTransparent,
                    timeMs = state.motion.currentTimeMs,
                    fontResolver = fontResolver,
                    outputs = state.outputs,
                    sceneDurationMs = state.motion.durationMs
                )
            }
            encodingMp4 = false
            mp4Progress = 0f
            result.onSuccess { file ->
                ExportFiles.share(context, listOf(file), "application/zip", "Export ZIP")
                vm.announce("Exported ${file.name}")
            }.onFailure { err ->
                vm.announce("ZIP export failed: ${err.message ?: "export failed"}")
            }
        }
    }

    fun exportAi() {
        if (encodingMp4) return
        val boards = if (scopeAll) state.artboards else listOf(artboard)
        encodingMp4 = true
        encodingLabel = "AI (PDF-compatible · ${boards.size} page${if (boards.size == 1) "" else "s"})"
        mp4Progress = 0f
        scope.launch {
            val result = ExportFiles.aiFile(
                context = context,
                artboards = boards,
                nodes = state.nodes,
                activeArtboardId = state.activeArtboardId,
                includeBackground = true,
                themeDark = state.themeDark,
                timeMs = state.motion.currentTimeMs,
                fontResolver = fontResolver,
                onProgress = { p -> mp4Progress = p },
                outputs = state.outputs,
                sceneDurationMs = state.motion.durationMs
            )
            encodingMp4 = false
            mp4Progress = 0f
            result.onSuccess { file ->
                ExportFiles.share(context, listOf(file), "application/postscript", "Export AI")
                vm.announce("Exported PDF-compatible ${file.name}")
            }.onFailure { err ->
                vm.announce("AI export failed: ${err.message ?: "export failed"}")
            }
        }
    }

    fun exportPsd() {
        if (encodingMp4) return
        encodingMp4 = true
        encodingLabel = "PSD (${if (scopeAll) "${state.artboards.size} layers" else "1 layer"} · ${pngScale}×)"
        mp4Progress = 0f
        scope.launch {
            val result = runCatching {
                ExportFiles.psdFile(
                    context = context,
                    artboards = state.artboards,
                    nodes = state.nodes,
                    activeArtboardId = state.activeArtboardId,
                    allBoards = scopeAll,
                    scale = pngScale,
                    includeBackground = !pngTransparent,
                    timeMs = state.motion.currentTimeMs,
                    fontResolver = fontResolver,
                    outputs = state.outputs,
                    sceneDurationMs = state.motion.durationMs
                )
            }
            encodingMp4 = false
            mp4Progress = 0f
            result.onSuccess { file ->
                ExportFiles.share(context, listOf(file), "image/vnd.adobe.photoshop", "Export PSD")
                vm.announce("Exported ${file.name} (raster layers only)")
            }.onFailure { err ->
                vm.announce("PSD export failed: ${err.message ?: "export failed"}")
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
            WebPanelTitle("Take it with you.", pal, "Twelve formats in one pull-down. One board, or one file for every board.")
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
                                fontSize = 11.sp,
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
                        fontSize = 11.sp,
                        letterSpacing = 0.732.sp,
                        color = pal.muted
                    )
                    Text(
                        text = "100%",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = pal.ink
                    )
                }
            }

            WebSecRow("FORMAT", "12 FORMATS", pal)
            val exportFormats = listOf(
                WebExportFormat("poster", "Poster", "print", "download"),
                WebExportFormat("pdf", "PDF", "pages", "download"),
                WebExportFormat("mp4", "MP4", "video", "play"),
                WebExportFormat("gif", "GIF", "loop", "play"),
                WebExportFormat("svg", "SVG", "vector", "code"),
                WebExportFormat("png", "PNG", "still", "download"),
                WebExportFormat("zip", "ZIP", "archive", "fileJson"),
                WebExportFormat("ai", "AI", "vector", "code"),
                WebExportFormat("psd", "PSD", "layers", "fileJson"),
                WebExportFormat("gsap", "GSAP", "code", "code"),
                WebExportFormat("lottie", "Lottie", "motion", "fileJson"),
                WebExportFormat("board", "Board", "app", "fileJson")
            )
            val pickedFormat = exportFormats.firstOrNull { it.id == xpFormat } ?: exportFormats.first()
            val fieldShape = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp)
                    .height(52.dp)
                    .clip(fieldShape)
                    .background(if (formatMenuOpen) pal.ink.copy(alpha = 0.08f) else pal.card)
                    .border(1.dp, if (formatMenuOpen) pal.ink else pal.line, fieldShape)
                    .clickable { formatMenuOpen = !formatMenuOpen }
                    .padding(horizontal = 10.dp)
                    .testTag("export_format_field"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                val icoShape = RoundedCornerShape(9.dp)
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(icoShape)
                        .background(pal.bg)
                        .border(1.dp, pal.line, icoShape),
                    contentAlignment = Alignment.Center
                ) {
                    WebGlyph(pickedFormat.glyph, 14.dp, pal.ink)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = pickedFormat.label,
                        fontFamily = Jakarta,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = pal.ink,
                        maxLines = 1
                    )
                    Text(
                        text = pickedFormat.kind.uppercase(Locale.US) + if (xpFormat == "png") " · ${pngScale}×" else "",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        letterSpacing = 0.5.sp,
                        color = pal.muted,
                        maxLines = 1
                    )
                }
                Text(
                    text = if (formatMenuOpen) "▴" else "▾",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    color = pal.muted
                )
            }
            if (formatMenuOpen) {
                val listShape = RoundedCornerShape(14.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clip(listShape)
                        .background(pal.card)
                        .border(1.dp, pal.line, listShape)
                        .padding(5.dp)
                        .testTag("export_format_list"),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    exportFormats.forEach { fmt ->
                        val on = xpFormat == fmt.id
                        val rowShape = RoundedCornerShape(9.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(rowShape)
                                .background(if (on) pal.ink.copy(alpha = 0.08f) else Color.Transparent)
                                .border(1.dp, if (on) pal.ink else Color.Transparent, rowShape)
                                .clickable {
                                    xpFormat = fmt.id
                                    formatMenuOpen = false
                                }
                                .padding(horizontal = 8.dp)
                                .testTag("export_fmt_${fmt.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WebGlyph(fmt.glyph, 13.dp, if (on) pal.ink else pal.muted)
                            Text(
                                text = fmt.label,
                                fontFamily = Jakarta,
                                fontSize = 13.sp,
                                fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                                color = pal.ink,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = fmt.kind.uppercase(Locale.US),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                letterSpacing = 0.5.sp,
                                color = pal.muted,
                                maxLines = 1
                            )
                            if (on) {
                                Text(
                                    text = "✓",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = pal.ink
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(11.dp))
            WebSecRow("OUTPUT RANGES", "SAVED WITH THE SCENE", pal, top = 0.dp)
            Text(
                text = "Main sets exports. Preview sets live playback and the poster.",
                fontFamily = Jakarta,
                fontSize = 12.sp,
                color = pal.muted,
                modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
            )
            Text(
                text = "MAIN · START, END, FPS",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp,
                letterSpacing = 0.7.sp,
                color = pal.muted
            )
            OutputIntRow(
                pal = pal,
                fields = listOf(
                    OutputFieldSpec("START", state.outputs.main.rangeStart, "output_main_start") { raw ->
                        vm.updateSceneOutputs { it.copy(main = it.main.copy(rangeStart = raw)) }
                    },
                    OutputFieldSpec("END", state.outputs.main.rangeEnd, "output_main_end") { raw ->
                        vm.updateSceneOutputs { it.copy(main = it.main.copy(rangeEnd = raw)) }
                    },
                    OutputFieldSpec("FPS", Math.round(state.outputs.main.fps).toInt(), "output_main_fps") { raw ->
                        vm.updateSceneOutputs { it.copy(main = it.main.copy(fps = raw.toDouble())) }
                    }
                )
            )
            Text(
                text = "PREVIEW · START, END, SHRINK",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp,
                letterSpacing = 0.7.sp,
                color = pal.muted,
                modifier = Modifier.padding(top = 8.dp)
            )
            OutputIntRow(
                pal = pal,
                fields = listOf(
                    OutputFieldSpec("START", state.outputs.preview.rangeStart, "output_preview_start") { raw ->
                        vm.updateSceneOutputs { it.copy(preview = it.preview.copy(rangeStart = raw)) }
                    },
                    OutputFieldSpec("END", state.outputs.preview.rangeEnd, "output_preview_end") { raw ->
                        vm.updateSceneOutputs { it.copy(preview = it.preview.copy(rangeEnd = raw)) }
                    },
                    OutputFieldSpec("SHRINK", state.outputs.preview.shrink, "output_preview_shrink") { raw ->
                        vm.updateSceneOutputs { it.copy(preview = it.preview.copy(shrink = raw)) }
                    }
                )
            )
            val sceneFrames = Math.round(state.motion.durationMs / 1000.0 * mainPlan.fps).toInt()
            Text(
                text = "Frame numbers. Scene: $sceneFrames frames at ${mainPlan.fps} FPS. End 0 means the scene end.",
                fontFamily = Jakarta,
                fontSize = 11.5.sp,
                color = pal.muted,
                modifier = Modifier.padding(top = 5.dp)
            )
            Spacer(Modifier.height(11.dp))
            if (xpFormat == "mp4" || xpFormat == "gif") {
                Text(
                    text = if (xpFormat == "mp4") "VIDEO RESOLUTION, FPS & LOOP" else "ANIMATED GIF LOOP MODE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    letterSpacing = 0.896.sp,
                    color = pal.muted,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                if (xpFormat == "mp4") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        com.example.inkstudio.engine.SceneVideoExporter.ExportResolution.entries.forEach { res ->
                            val active = mp4Resolution == res
                            val shape = RoundedCornerShape(8.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(shape)
                                    .background(if (active) pal.ink else pal.card)
                                    .border(1.dp, if (active) Color.Transparent else pal.line, shape)
                                    .clickable { mp4Resolution = res }
                                    .testTag("export_res_${res.label}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = res.label,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) pal.bg else pal.muted
                                )
                            }
                        }
                        listOf(24, 30).forEach { fpsOpt ->
                            val active = mp4Fps == fpsOpt
                            val shape = RoundedCornerShape(8.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(shape)
                                    .background(if (active) pal.ink else pal.card)
                                    .border(1.dp, if (active) Color.Transparent else pal.line, shape)
                                    .clickable {
                                        vm.updateSceneOutputs { it.copy(main = it.main.copy(fps = fpsOpt.toDouble())) }
                                    }
                                    .testTag("export_fps_$fpsOpt"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${fpsOpt}fps",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) pal.bg else pal.muted
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    com.example.inkstudio.model.PlaybackLoopMode.entries.forEach { mode ->
                        val active = exportLoopMode == mode
                        val shape = RoundedCornerShape(8.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(shape)
                                .background(if (active) pal.ink else pal.card)
                                .border(1.dp, if (active) Color.Transparent else pal.line, shape)
                                .clickable { exportLoopMode = mode }
                                .testTag("export_loop_${mode.name.lowercase(Locale.US)}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) pal.bg else pal.muted
                            )
                        }
                    }
                }
            }
            if (xpFormat == "poster") {
                Text(
                    text = "POSTER RATIO & HUD",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    letterSpacing = 0.896.sp,
                    color = pal.muted,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    com.example.inkstudio.engine.LayoutMath.PosterAspect.entries.forEach { preset ->
                        val active = posterAspect == preset
                        val shape = RoundedCornerShape(8.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(shape)
                                .background(if (active) pal.ink else pal.card)
                                .border(1.dp, if (active) Color.Transparent else pal.line, shape)
                                .clickable { posterAspect = preset }
                                .testTag("poster_ratio_${preset.id.replace(':', '_')}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.label,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) pal.bg else pal.muted,
                                maxLines = 1
                            )
                        }
                    }
                    val hudShape = RoundedCornerShape(8.dp)
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp)
                            .clip(hudShape)
                            .background(if (includePosterHud) pal.ink else pal.card)
                            .border(1.dp, if (includePosterHud) Color.Transparent else pal.line, hudShape)
                            .clickable { includePosterHud = !includePosterHud }
                            .testTag("poster_hud_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (includePosterHud) "HUD ON" else "CLEAN",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (includePosterHud) pal.bg else pal.muted,
                            maxLines = 1
                        )
                    }
                }
                InlineColorRow("POSTER", "${posterAspect.width} × ${posterAspect.height}", pal)
                Spacer(Modifier.height(6.dp))
            }
            if (xpFormat == "png") {
                Text(
                    text = "PNG SCALE & BACKGROUND",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    letterSpacing = 0.896.sp,
                    color = pal.muted,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf(1, 2, 3).forEach { sc ->
                        val active = pngScale == sc
                        val shape = RoundedCornerShape(8.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(shape)
                                .background(if (active) pal.ink else pal.card)
                                .border(1.dp, if (active) Color.Transparent else pal.line, shape)
                                .clickable { pngScale = sc }
                                .testTag("export_png_scale_$sc"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${sc}×",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) pal.bg else pal.muted
                            )
                        }
                    }
                    val bgShape = RoundedCornerShape(8.dp)
                    Box(
                        modifier = Modifier
                            .weight(1.5f)
                            .heightIn(min = 48.dp)
                            .clip(bgShape)
                            .background(if (pngTransparent) pal.ink else pal.card)
                            .border(1.dp, if (pngTransparent) Color.Transparent else pal.line, bgShape)
                            .clickable { pngTransparent = !pngTransparent }
                            .testTag("export_png_transparent"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (pngTransparent) "TRANSPARENT" else "WITH BG",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (pngTransparent) pal.bg else pal.muted,
                            maxLines = 1
                        )
                    }
                }
            }
            if (xpFormat in scopedFormats) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val picks = listOf(
                        Triple(false, "This board", "export_scope_this"),
                        Triple(true, "All boards · ${state.artboards.size}", "export_scope_all")
                    )
                    picks.forEach { (all, label, tag) ->
                        val active = scopeAll == all
                        val enabled = !all || multiBoard
                        val shape = RoundedCornerShape(8.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(shape)
                                .background(if (active) pal.ink else pal.card)
                                .border(1.dp, if (active) Color.Transparent else pal.line, shape)
                                .alpha(if (enabled) 1f else 0.45f)
                                .clickable(enabled = enabled) { exportAllBoards = all }
                                .testTag(tag),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) pal.bg else pal.muted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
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
                    fontSize = 11.sp,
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
                        fontSize = 11.5.sp,
                        letterSpacing = 0.28.sp,
                        color = pal.ink
                    )
                }
            }

            if (encodingMp4) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "ENCODING $encodingLabel",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            color = pal.muted
                        )
                        Text(
                            text = "${(mp4Progress * 100f).roundToInt()}%",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = pal.ink
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(pal.line)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(mp4Progress.coerceIn(0.02f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(pal.ink)
                        )
                    }
                }
            }

            if (xpFormat == "pdf") {
                // Phase G7: crop marks toggle. It writes the existing export crop marks setting;
                // bleed comes from the page value (Page sheet, Bleed).
                val cropOn = state.exportIncludeCropMarks
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(pal.line.copy(alpha = 0.35f))
                        .clickable { vm.setExportIncludeCropMarks(!cropOn) }
                        .testTag("export_crop_marks")
                        .semantics { contentDescription = if (cropOn) "Crop marks, on" else "Crop marks, off" }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("CROP MARKS", fontFamily = FontFamily.Monospace, fontSize = 11.sp, letterSpacing = 0.8.sp, color = pal.ink)
                    Text(if (cropOn) "ON" else "OFF", fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (cropOn) pal.ink else pal.muted)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (encodingMp4) exportAccent.copy(alpha = 0.55f) else exportAccent)
                    .clickable(enabled = !encodingMp4) {
                        when (xpFormat) {
                            "poster" -> sharePoster("Export poster")
                            // Phase G7: preflight runs first. Export starts at once when nothing is unresolved;
                            // otherwise the preflight sheet opens and this run is held until the sheet says go.
                            "pdf" -> if (!encodingMp4) vm.requestExport("PDF") { exportPdf() }
                            "mp4" -> exportMp4()
                            "gif" -> exportGif()
                            "svg" -> exportSvg()
                            "png" -> exportPng()
                            "zip" -> exportZip()
                            "ai" -> exportAi()
                            "psd" -> exportPsd()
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
                WebGlyph("download", 14.dp, exportAccentInk, stroke = 2f)
                Text(
                    text = when {
                        encodingMp4 -> "Encoding $encodingLabel…"
                        xpFormat == "poster" -> "Export poster"
                        xpFormat == "pdf" -> "Export PDF (${if (scopeAll) state.artboards.size else 1} page${if ((if (scopeAll) state.artboards.size else 1) == 1) "" else "s"})"
                        xpFormat == "mp4" -> "Export MP4 ${mp4Resolution.label} (${String.format(Locale.US, "%.1fs", state.motion.durationMs / 1000f)})"
                        xpFormat == "gif" -> "Export GIF (${exportLoopMode.label})"
                        xpFormat == "svg" -> if (scopeAll) "Export one SVG (all boards)" else "Export SVG"
                        xpFormat == "png" -> "Export PNG ${pngScale}×" + if (scopeAll) " (all boards)" else ""
                        xpFormat == "zip" -> "Export ZIP (${if (scopeAll) "all boards" else "this board"})"
                        xpFormat == "ai" -> "Export AI (PDF-compatible)"
                        xpFormat == "psd" -> "Export PSD (${if (scopeAll) "all boards" else "this board"})"
                        xpFormat == "board" -> "Export board file"
                        else -> "Export ${xpFormat.uppercase(Locale.US)}"
                    },
                    fontFamily = Jakarta,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.09).sp,
                    color = exportAccentInk
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.card)
                    .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                    .clickable { sharePoster("Share poster") }
                    .testTag("export_share_poster"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
            ) {
                WebGlyph("share", 12.dp, pal.ink)
                Text("Share poster", fontFamily = Jakarta, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = pal.ink)
            }
            Text(
                text = "Poster · PDF · MP4 · GIF · SVG · PNG · ZIP · AI · PSD · GSAP · Lottie · Board",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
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
    // Stage 7: the last picked kinetic preset stays lit until the selection changes or Clear. A marker, not saved state.
    var pickedPreset by remember { mutableStateOf<MotionEngine.KineticPresetId?>(null) }
    LaunchedEffect(selectedNode?.id) { pickedPreset = null }
    val lanes = remember(state.nodes, selectedNode?.id) { TimelineMath.timelineLanes(state.nodes, selectedNode?.id) }
    val animatedCount = remember(state.nodes) { TimelineMath.animatedNodes(state.nodes).size }
    val seek: (Float, Int) -> Unit = { x, w ->
        val fraction = (x / w.coerceAtLeast(1)).coerceIn(0f, 1f)
        vm.tweenTimelineTo(TimelineMath.timeForFraction(fraction, duration, motion.beatSnap, motion.bpm))
    }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            WebPanelTitle("Set it in motion.", pal, "Play the beat. Shape the spring. Send the timeline.")

            // 2. Playback: loop mode pills.
            WebSecRow("PLAYBACK", "Loop · Bounce · Once", pal)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                com.example.inkstudio.model.PlaybackLoopMode.entries.forEach { mode ->
                    val active = motion.loopMode == mode
                    val shape = RoundedCornerShape(999.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(shape)
                            .background(if (active) cobalt else pal.card)
                            .border(1.dp, if (active) Color.Transparent else pal.line, shape)
                            .clickable { vm.setPlaybackLoopMode(mode) }
                            .testTag("motion_loop_${mode.name.lowercase(Locale.US)}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            fontFamily = Jakarta,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (active) cobaltInk else pal.muted,
                            maxLines = 1
                        )
                    }
                }
            }

            // 3. Canvas overlays: three icon pills and a live "N on" count.
            val overlaysOn = listOf(state.showMotionPaths, state.showOnionSkin, state.showPrototypeLinks).count { it }
            WebSecRow("CANVAS OVERLAYS", "$overlaysOn on", pal)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    Triple("PATHS", state.showMotionPaths, vm::toggleMotionPaths),
                    Triple("ONION SKIN", state.showOnionSkin, vm::toggleOnionSkin),
                    Triple("LINKS", state.showPrototypeLinks, vm::togglePrototypeLinks)
                ).forEach { (label, on, action) ->
                    val shape = RoundedCornerShape(999.dp)
                    val tint = if (on) cobaltInk else pal.muted
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(shape)
                            .background(if (on) cobalt else pal.card)
                            .border(1.dp, if (on) Color.Transparent else pal.line, shape)
                            .clickable(onClick = action)
                            .padding(horizontal = 4.dp)
                            .testTag("motion_overlay_${label.lowercase(Locale.US).replace(' ', '_')}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                    ) {
                        when (label) {
                            "PATHS" -> WebGlyph("eye", 12.dp, tint)
                            "ONION SKIN" -> OnionRingsGlyph(13.dp, tint)
                            else -> WebGlyph("link", 12.dp, tint)
                        }
                        Text(
                            text = label,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }

            // 4. One-tap presets: 2 x 2 kinetic grid with meta, then the simple presets card below it.
            WebSecRow("ONE-TAP PRESETS", MotionEngine.KineticPresetId.entries.size.toString(), pal)
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MotionEngine.KineticPresetId.entries.toList().chunked(2).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { preset ->
                            val on = pickedPreset == preset
                            val shape = RoundedCornerShape(12.dp)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .clip(shape)
                                    .background(if (on) cobalt.copy(alpha = 0.16f) else pal.card)
                                    .border(if (on) 1.5.dp else 1.dp, if (on) cobalt else pal.line, shape)
                                    .clickable {
                                        vm.applyKineticPresetToSelected(preset)
                                        if (selectedNode != null) {
                                            pickedPreset = preset
                                            ensurePlaying(vm)
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("motion_kinetic_${preset.name.lowercase(Locale.US)}"),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = preset.label,
                                    fontFamily = Jakarta,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = pal.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = TimelineMath.kineticPresetMeta(preset),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.2.sp,
                                    color = if (on) cobalt else pal.muted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            if (selectedNode != null) {
                com.example.inkstudio.ui.components.OneTapAnimationPresetsCard(
                    colors = com.example.inkstudio.ui.components.Pass6CardColors(
                        bg = pal.bg,
                        card = pal.card,
                        line = pal.line,
                        ink = pal.ink,
                        muted = pal.muted,
                        accent = cobalt
                    ),
                    onApplySimple = { preset ->
                        vm.applySimpleAnimationPreset(preset)
                        ensurePlaying(vm)
                    },
                    onApplyKinetic = { preset ->
                        vm.applyKineticPresetToSelected(preset)
                        pickedPreset = preset
                        ensurePlaying(vm)
                    },
                    onClear = {
                        vm.clearSelectedKeyframes()
                        pickedPreset = null
                    }
                )
            }

            // 5. Timeline: compact card with the LOOP chip, toggles, ruler, up to two lanes and a playhead.
            WebSecRow("TIMELINE", TimelineMath.formatSeconds(motion.currentTimeMs), pal)
            val trackShape = RoundedCornerShape(14.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp)
                    .clip(trackShape)
                    .background(pal.card)
                    .border(1.dp, pal.line, trackShape)
                    .padding(start = 10.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(cobalt)
                            .clickable { vm.togglePlayback() }
                            .padding(horizontal = 11.dp)
                            .testTag("motion_play"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        WebGlyph(if (motion.isPlaying) "pause" else "play", 11.dp, cobaltInk)
                        Text(
                            text = if (motion.isPlaying) "Pause" else "Play",
                            fontFamily = Jakarta,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = cobaltInk,
                            maxLines = 1
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Card · ${lanes.size} of $animatedCount tracks",
                            fontFamily = Jakarta,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = pal.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Timeline · ${TimelineMath.formatSeconds(motion.currentTimeMs)} / ${TimelineMath.formatSeconds(duration)}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 0.2.sp,
                            color = pal.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val loopOn = motion.loopMode != com.example.inkstudio.model.PlaybackLoopMode.ONCE
                    val loopShape = RoundedCornerShape(8.dp)
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(loopShape)
                            .background(if (loopOn) cobalt.copy(alpha = 0.16f) else Color.Transparent)
                            .border(1.dp, if (loopOn) cobalt else pal.line, loopShape)
                            .clickable { vm.cyclePlaybackLoopMode() }
                            .padding(horizontal = 9.dp)
                            .testTag("motion_loop_chip"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "LOOP",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 0.4.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (loopOn) pal.ink else pal.muted,
                            maxLines = 1
                        )
                    }
                    val tcShape = RoundedCornerShape(8.dp)
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(tcShape)
                            .background(if (state.showOnionSkin) cobalt.copy(alpha = 0.16f) else Color.Transparent)
                            .border(1.dp, if (state.showOnionSkin) cobalt else pal.line, tcShape)
                            .clickable { vm.toggleOnionSkin() }
                            .testTag("motion_timeline_onion"),
                        contentAlignment = Alignment.Center
                    ) {
                        OnionRingsGlyph(14.dp, if (state.showOnionSkin) pal.ink else pal.muted)
                    }
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(tcShape)
                            .background(if (state.showMotionPaths) cobalt.copy(alpha = 0.16f) else Color.Transparent)
                            .border(1.dp, if (state.showMotionPaths) cobalt else pal.line, tcShape)
                            .clickable { vm.toggleMotionPaths() }
                            .testTag("motion_timeline_paths"),
                        contentAlignment = Alignment.Center
                    ) {
                        WebGlyph("eye", 13.dp, if (state.showMotionPaths) pal.ink else pal.muted)
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(tcShape)
                            .clickable { onOpenTimeline() }
                            .padding(horizontal = 8.dp)
                            .testTag("motion_timeline"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Full timeline",
                            fontFamily = Jakarta,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = cobalt,
                            maxLines = 1
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                        .pointerInput(duration, motion.beatSnap, motion.bpm) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                seek(down.position.x, size.width)
                                down.consume()
                                drag(down.id) { change -> seek(change.position.x, size.width); change.consume() }
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        (0..4).forEach { i ->
                            Text(
                                text = TimelineMath.formatSeconds(duration * i / 4L),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp,
                                letterSpacing = 0.2.sp,
                                color = pal.muted,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (lanes.isEmpty()) {
                    WebNote("Add a keyframe to a layer to see its keyframe lanes here.", pal)
                } else {
                    lanes.forEach { lane ->
                        val times = TimelineMath.keyframeTimes(lane)
                        Row(
                            modifier = Modifier.fillMaxWidth().height(34.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.width(62.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(cobalt))
                                Text(
                                    text = lane.name,
                                    fontFamily = Jakarta,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = pal.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .pointerInput(lane.id, duration, motion.beatSnap, motion.bpm) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown()
                                            seek(down.position.x, size.width)
                                            down.consume()
                                            drag(down.id) { change -> seek(change.position.x, size.width); change.consume() }
                                        }
                                    }
                            ) {
                                Canvas(Modifier.fillMaxSize()) {
                                    val y = size.height / 2f
                                    drawLine(
                                        pal.ink.copy(alpha = 0.18f),
                                        Offset(0f, y),
                                        Offset(size.width, y),
                                        strokeWidth = 2.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    times.forEach { t ->
                                        val x = size.width * TimelineMath.fractionFor(t, duration)
                                        val r = 4.5.dp.toPx()
                                        val diamond = Path().apply {
                                            moveTo(x, y - r)
                                            lineTo(x + r, y)
                                            lineTo(x, y + r)
                                            lineTo(x - r, y)
                                            close()
                                        }
                                        drawPath(diamond, pal.ink.copy(alpha = 0.9f))
                                    }
                                    val px = size.width * TimelineMath.fractionFor(motion.currentTimeMs, duration)
                                    drawLine(
                                        cobalt,
                                        Offset(px, 3.dp.toPx()),
                                        Offset(px, size.height - 3.dp.toPx()),
                                        strokeWidth = 2.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    drawCircle(cobalt, 3.dp.toPx(), Offset(px, 3.dp.toPx()))
                                }
                            }
                        }
                    }
                }
            }

            // 6. Below the four sections: CUT-ON-MOTION pill, beat grid, easing, keyframe editor, export.
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val cutShape = RoundedCornerShape(7.dp)
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(cutShape)
                        .background(if (motion.cutOnMotion) pal.ink else Color.Transparent)
                        .border(1.dp, if (motion.cutOnMotion) Color.Transparent else pal.line, cutShape)
                        .clickable { vm.setMotionParams(cutOnMotion = !motion.cutOnMotion) }
                        .padding(horizontal = 10.dp)
                        .testTag("motion_cut"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFFFF6A2B)))
                    Text(
                        text = "CUT-ON-MOTION",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        letterSpacing = 0.4.sp,
                        color = if (motion.cutOnMotion) pal.bg else pal.muted,
                        maxLines = 1
                    )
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
                        fontSize = 11.sp,
                        letterSpacing = 0.31.sp,
                        color = pal.muted
                    )
                    Text(
                        text = "${motion.bpm} BPM",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        letterSpacing = 0.31.sp,
                        fontWeight = FontWeight.Medium,
                        color = pal.ink
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "BEAT SNAP ",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        letterSpacing = 0.31.sp,
                        color = pal.muted
                    )
                    Text(
                        text = if (motion.beatSnap) "ON" else "OFF",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        letterSpacing = 0.31.sp,
                        fontWeight = FontWeight.Medium,
                        color = pal.ink
                    )
                }
            }

            WebSecRow("NON-LINEAR EASING & STAGGER", selectedEasing.label.uppercase(Locale.US), pal)
            com.example.inkstudio.ui.components.InteractiveEasingCard(
                selected = selectedEasing,
                onSelect = onEasingChange,
                accent = cobalt,
                cardColor = pal.card,
                lineColor = pal.line,
                inkColor = pal.ink,
                mutedColor = pal.muted,
                modifier = Modifier.padding(top = 7.dp)
            )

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
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight(750),
                            color = pal.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "KEYFRAMES",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp,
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
                                Text("Spring Breath", fontFamily = Jakarta, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = cobaltInk)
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
                                Text(label, fontFamily = Jakarta, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = pal.ink)
                                Text(
                                    text = "+${selectedNode.keyframes[prop]?.size ?: 0}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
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
                            fontSize = 10.5.sp,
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
                                    fontSize = 11.sp,
                                    color = if (on) pal.bg else pal.muted
                                )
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
                    fontSize = 11.sp,
                    lineHeight = 13.2.sp,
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
                        Text("Export GSAP", fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = cobaltInk)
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
                        Text("Export Lottie", fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = pal.ink)
                    }
                }
            }
        }
        output?.let { out ->
            WebCodeDialog(out, pal, webTwPalette(state.themeDark), onDismiss = { output = null }, onAnnounce = vm::announce)
        }
    }
}

/** Three concentric rings for the Onion skin toggle (the WebGlyph set has no rings mark). */
@Composable
private fun OnionRingsGlyph(size: Dp, color: Color) {
    Canvas(Modifier.size(size)) {
        val stroke = 1.6.dp.toPx()
        val centre = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(color, this.size.minDimension * 0.44f, centre, style = Stroke(stroke))
        drawCircle(color, this.size.minDimension * 0.28f, centre, style = Stroke(stroke))
        drawCircle(color, this.size.minDimension * 0.12f, centre)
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
    data class Track(
        val label: String,
        val dot: Color,
        val times: List<Long>,
        val prop: KeyframeProperty?
    )
    val allTracks = listOf(
        Track("POSITION", Color(0xFFD8B4FE), posTimes, KeyframeProperty.Y),
        Track("SCALE", Color(0xFF638BFF), kf[KeyframeProperty.SCALE].orEmpty().map { it.timeMs }, KeyframeProperty.SCALE),
        Track("OPACITY", Color(0xFFFF8A5B), kf[KeyframeProperty.OPACITY].orEmpty().map { it.timeMs }, KeyframeProperty.OPACITY),
        Track("ROTATION", Color(0xFFFAD147), kf[KeyframeProperty.ROTATION].orEmpty().map { it.timeMs }, KeyframeProperty.ROTATION),
        Track("MORPH", Color(0xFF59B8EB), kf[KeyframeProperty.MORPH].orEmpty().map { it.timeMs }, KeyframeProperty.MORPH)
    )
    val realTracks = allTracks.filter { it.times.isNotEmpty() }
    val shown = allTracks
    val hasKeyAtPlayhead = selectedNode != null && listOf(
        KeyframeProperty.X, KeyframeProperty.Y, KeyframeProperty.SCALE, KeyframeProperty.ROTATION, KeyframeProperty.OPACITY
    ).all { p -> kf[p].orEmpty().any { abs(it.timeMs - motion.currentTimeMs) < 35L } }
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
                sub = "Keyframes on ${selectedNode?.name ?: "the selected layer"}. Tap a diamond to seek or +/− to toggle.",
                pal = pal
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(mockCobalt(pal))
                        .clickable { vm.togglePlayback() }
                        .padding(horizontal = 12.dp)
                        .testTag("timeline_play"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WebGlyph(if (motion.isPlaying) "pause" else "play", 12.dp, mockCobaltInk())
                    Text(
                        text = if (motion.isPlaying) "Pause" else "Play",
                        fontFamily = Jakarta,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = mockCobaltInk(),
                        maxLines = 1
                    )
                }
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (hasKeyAtPlayhead) Color(0x33EF4444) else pal.card)
                        .border(1.dp, if (hasKeyAtPlayhead) Color(0xFFEF4444) else pal.line, RoundedCornerShape(10.dp))
                        .clickable { vm.toggleKeyframeAtCurrentTime() }
                        .padding(horizontal = 10.dp)
                        .semantics { contentDescription = if (hasKeyAtPlayhead) "Remove keyframe at playhead" else "Add keyframe at playhead" }
                        .testTag("timeline_sheet_kf_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (hasKeyAtPlayhead) "− Key" else "+ Key",
                        fontFamily = Jakarta,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (hasKeyAtPlayhead) Color(0xFFFCA5A5) else pal.ink,
                        maxLines = 1
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = String.format(Locale.US, "%.2fs", motion.currentTimeMs / 1000f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = pal.ink,
                        maxLines = 1
                    )
                    Text(
                        text = " / ${String.format(Locale.US, "%.2fs", motion.durationMs / 1000f)}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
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
                        modifier = Modifier.fillMaxWidth().padding(start = 9.dp, end = 4.dp, top = 9.dp, bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 78.dp, end = 54.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { f ->
                                Text(
                                    text = String.format(Locale.US, "%.2f", duration / 1000f * f),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = pal.muted
                                )
                            }
                        }
                        shown.forEachIndexed { idx, track ->
                            if (idx > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
                            val laneHasNow = track.times.any { abs(it - motion.currentTimeMs) < 35L }
                            Row(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.width(72.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(Modifier.size(5.dp).clip(CircleShape).background(track.dot))
                                    Text(
                                        text = track.label,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.25.sp,
                                        color = pal.muted,
                                        maxLines = 1
                                    )
                                }
                                BoxWithConstraints(Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    val laneW = maxWidth
                                    Canvas(Modifier.fillMaxSize()) {
                                        for (i in 0..3) {
                                            val x = size.width * i / 4f
                                            drawLine(pal.line, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                                        }
                                        drawLine(webLineStrong(pal), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1.dp.toPx())
                                    }
                                    track.times.forEachIndexed { i, ms ->
                                        val leftPct = ((ms.toFloat() / duration.toFloat()) * 100f).coerceIn(0f, 100f)
                                        val past = ms <= motion.currentTimeMs
                                        Box(
                                            modifier = Modifier
                                                .offset(x = laneW * (leftPct / 100f) - 24.dp, y = 0.dp)
                                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                .clickable { vm.tweenTimelineTo(ms) }
                                                .semantics { contentDescription = "Seek ${track.label} keyframe at ${String.format(Locale.US, "%.2fs", ms / 1000f)}" }
                                                .testTag("timeline_kf_${track.label}_${ms}_$i"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .rotate(45f)
                                                    .clip(RoundedCornerShape(1.5.dp))
                                                    .background(if (past) Color(0xFF638BFF) else pal.ink)
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val prop = track.prop
                                            if (prop != null) vm.toggleKeyframeAtCurrentTime(prop)
                                        }
                                        .semantics {
                                            contentDescription = if (laneHasNow) "Remove ${track.label} keyframe" else "Add ${track.label} keyframe"
                                        }
                                        .testTag("timeline_lane_toggle_${track.label.lowercase(Locale.US)}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (laneHasNow) "−" else "+",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (laneHasNow) Color(0xFFEF4444) else pal.muted
                                    )
                                }
                            }
                        }
                    }
                    val px = 87.dp + (cardW - 145.dp) * pct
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
            com.example.inkstudio.ui.components.InteractiveEasingCard(
                selected = selectedEasing,
                onSelect = onEasingChange,
                accent = mockAccent(pal),
                cardColor = pal.card,
                lineColor = pal.line,
                inkColor = pal.ink,
                mutedColor = pal.muted,
                modifier = Modifier.padding(top = 8.dp)
            )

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
                                fontSize = 10.5.sp,
                                letterSpacing = 0.51.sp,
                                color = pal.muted
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = value,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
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
                        fontSize = 11.sp,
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


@Composable
private fun VectorStrokeControls(node: SceneNode, pal: WebSheetPalette, vm: StudioViewModel) {
    WebSecRow(
        "STROKE STYLE",
        "${node.strokeCap.uppercase(Locale.US)} · ${node.strokeJoin.uppercase(Locale.US)} · ${node.strokeAlign.uppercase(Locale.US)}",
        pal,
        top = 10.dp
    )
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("butt" to "Butt", "round" to "Round", "square" to "Square").forEach { (value, label) ->
                MockBtn(
                    label = label,
                    style = if (node.strokeCap.equals(value, true)) MockBtnStyle.INK else MockBtnStyle.CARD,
                    pal = pal,
                    onClick = { vm.updateSelectedNode(true) { it.copy(strokeCap = value) } },
                    modifier = Modifier.weight(1f),
                    tag = "stroke_cap_$value"
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("miter" to "Miter", "round" to "Round", "bevel" to "Bevel").forEach { (value, label) ->
                MockBtn(
                    label = label,
                    style = if (node.strokeJoin.equals(value, true)) MockBtnStyle.INK else MockBtnStyle.CARD,
                    pal = pal,
                    onClick = { vm.updateSelectedNode(true) { it.copy(strokeJoin = value) } },
                    modifier = Modifier.weight(1f),
                    tag = "stroke_join_$value"
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("center" to "Center", "inside" to "Inside", "outside" to "Outside").forEach { (value, label) ->
                MockBtn(
                    label = label,
                    style = if (node.strokeAlign.equals(value, true)) MockBtnStyle.INK else MockBtnStyle.CARD,
                    pal = pal,
                    onClick = { vm.updateSelectedNode(true) { it.copy(strokeAlign = value) } },
                    modifier = Modifier.weight(1f),
                    tag = "stroke_align_$value"
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MockBtn(
                label = if (node.dashOn > 0.1f) "Dash on" else "Dash off",
                style = if (node.dashOn > 0.1f) MockBtnStyle.INK else MockBtnStyle.CARD,
                pal = pal,
                onClick = {
                    vm.updateSelectedNode(true) {
                        if (it.dashOn > 0.1f) it.copy(dashOn = 0f) else it.copy(dashOn = 8f, dashOff = 6f)
                    }
                },
                modifier = Modifier.weight(1f),
                tag = "stroke_dash_toggle"
            )
            val pass6Colors = com.example.inkstudio.ui.components.Pass6CardColors(
                bg = pal.bg,
                card = pal.card,
                line = pal.line,
                ink = pal.ink,
                muted = pal.muted,
                accent = Color(0xFF3466E8)
            )
            com.example.inkstudio.ui.components.ScrubMetricChip(
                label = "DASH",
                value = node.dashOn,
                min = 0f,
                max = 80f,
                step = 1f,
                colors = pass6Colors,
                tag = "stroke_dash_on",
                onValueChange = { v ->
                    vm.updateSelectedNode(false) { n ->
                        if (v <= 0.1f) n.copy(dashOn = 0f) else n.copy(dashOn = v, dashOff = if (n.dashOff > 0.1f) n.dashOff else 6f)
                    }
                },
                modifier = Modifier.weight(1f)
            )
            com.example.inkstudio.ui.components.ScrubMetricChip(
                label = "GAP",
                value = node.dashOff,
                min = 1f,
                max = 80f,
                step = 1f,
                colors = pass6Colors,
                tag = "stroke_dash_off",
                onValueChange = { v -> vm.updateSelectedNode(false) { it.copy(dashOff = v) } },
                modifier = Modifier.weight(1f)
            )
        }
    }
}


/* ============================================================== TOOL OPTIONS (Phase H1) */

/** True for the Phase H1 tools that have options in the Edit tab. */
private fun isSketchTool(tool: ToolId): Boolean =
    tool == ToolId.LASSO || tool == ToolId.PENCIL || tool == ToolId.BRUSH || tool == ToolId.MAGIC_WAND || tool == ToolId.BUCKET || tool == ToolId.CROP

/** Phase H1: options of the active tool. Existing Edit tab card, 48 dp chips with TalkBack labels. */
@Composable
private fun ToolOptionsCard(state: StudioUiState, vm: StudioViewModel, pal: WebSheetPalette) {
    val tool = state.activeTool
    if (!isSketchTool(tool)) return
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.card)
            .border(0.8.dp, pal.line, shape)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("tool_options_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "${tool.label.uppercase()} OPTIONS",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = pal.muted
        )
        when (tool) {
            ToolId.LASSO -> {
                // I2: fixed 48 dp chips in equal columns.
                SheetChipWrap(
                    items = listOf(
                        SheetChipItem("Freehand", state.lassoMode == "freehand", "lasso_mode_freehand", "Lasso freehand mode") { vm.setLassoMode("freehand") },
                        SheetChipItem("Polygon", state.lassoMode == "polygon", "lasso_mode_polygon", "Lasso polygon mode, tap points") { vm.setLassoMode("polygon") }
                    ),
                    perRow = 2,
                    pal = pal
                )
                SheetChipWrap(
                    items = listOf(
                        SheetChipItem("New", state.lassoAction == "new", "lasso_action_new", "Lasso replaces the selection") { vm.setLassoAction("new") },
                        SheetChipItem("Add", state.lassoAction == "add", "lasso_action_add", "Lasso adds to the selection") { vm.setLassoAction("add") },
                        SheetChipItem("Subtract", state.lassoAction == "subtract", "lasso_action_subtract", "Lasso subtracts from the selection") { vm.setLassoAction("subtract") }
                    ),
                    perRow = 3,
                    pal = pal
                )
                if (state.lassoMode == "polygon") {
                    SheetChipWrap(
                        items = listOf(
                            SheetChipItem("Close loop (${state.lassoDraft.size})", state.lassoDraft.size >= 3, "lasso_close_loop", "Close the lasso loop and select") { vm.closeLassoPolygon() },
                            SheetChipItem("Clear", state.lassoDraft.isNotEmpty(), "lasso_clear", "Clear the lasso points") { vm.clearLassoDraft() }
                        ),
                        perRow = 2,
                        pal = pal
                    )
                }
                Text(
                    text = if (state.lassoMode == "polygon") "Tap points around the shapes, then Close loop. Two fingers pan and zoom."
                    else "Drag a loop around the shapes. Two fingers pan and zoom.",
                    fontFamily = Jakarta,
                    fontSize = 11.sp,
                    color = pal.muted
                )
            }
            ToolId.PENCIL, ToolId.BRUSH -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    SheetActionChip("−", "freehand_width_minus", "Thinner stroke", pal) { vm.setFreehandWidth(state.freehandWidth - 2f) }
                    Text(
                        text = "${Math.round(state.freehandWidth)} px",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = pal.ink,
                        modifier = Modifier.testTag("freehand_width_value")
                    )
                    SheetActionChip("+", "freehand_width_plus", "Thicker stroke", pal) { vm.setFreehandWidth(state.freehandWidth + 2f) }
                    if (tool == ToolId.BRUSH) {
                        SheetChip(SheetChipItem(if (state.brushTaper) "Taper on" else "Taper off", state.brushTaper, "brush_taper", "Brush taper, " + if (state.brushTaper) "on" else "off") { vm.setBrushTaper(!state.brushTaper) }, pal)
                    }
                }
                Text(
                    text = if (tool == ToolId.BRUSH) "Draw a brush stroke. It becomes a filled path with editable nodes." else "Draw a line. It becomes a smoothed path with editable nodes.",
                    fontFamily = Jakarta,
                    fontSize = 11.sp,
                    color = pal.muted
                )
            }
            ToolId.CROP -> {
                val img = state.nodes.firstOrNull { it.id == state.selectedIds.singleOrNull() && it.type == NodeType.IMAGE }
                Text(
                    text = if (img != null) "Drag the four handles on the board to crop this image. Straighten and Reset crop are in the PHOTO card."
                    else "Select an image on the board. The crop handles, straighten and Reset crop are in the PHOTO card.",
                    fontFamily = Jakarta,
                    fontSize = 11.sp,
                    color = pal.muted
                )
            }
            else -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    SheetActionChip("−", "color_tolerance_minus", "Lower colour tolerance", pal) { vm.setColorTolerance(state.colorTolerance - 5) }
                    Text(
                        text = "Tolerance ${state.colorTolerance}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = pal.ink,
                        modifier = Modifier.testTag("color_tolerance_value")
                    )
                    SheetActionChip("+", "color_tolerance_plus", "Higher colour tolerance", pal) { vm.setColorTolerance(state.colorTolerance + 5) }
                }
                Text(
                    text = if (tool == ToolId.MAGIC_WAND) "Tap a shape or an image colour. Touching objects with a similar fill join the selection."
                    else "Tap a closed shape to fill it with the current colour, or tap an image colour region to replace it.",
                    fontFamily = Jakarta,
                    fontSize = 11.sp,
                    color = pal.muted
                )
            }
        }
    }
}

/* ============================================================== PHOTO + LAYER FX (Phase H2 items 16 and 17) */

private fun adjustValueOf(adjust: PhotoAdjust?, field: String): Float = when (field) {
    "brightness" -> adjust?.brightness ?: 0f
    "contrast" -> adjust?.contrast ?: 0f
    "saturation" -> adjust?.saturation ?: 0f
    "temperature" -> adjust?.temperature ?: 0f
    else -> adjust?.exposure ?: 0f
}

/** Phase H2 item 16: crop, straighten and photo adjustments of the selected image, in the existing Edit tab. */
@Composable
private fun ImagePhotoCard(node: SceneNode, state: StudioUiState, vm: StudioViewModel, pal: WebSheetPalette) {
    val shape = RoundedCornerShape(13.dp)
    val crop = node.crop
    val cropToolOn = state.activeTool == ToolId.CROP
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.card)
            .border(0.8.dp, pal.line, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("photo_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        WebSecRow("PHOTO", "CROP & ADJUST", pal, top = 0.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SheetChip(SheetChipItem(if (cropToolOn) "Crop on" else "Crop tool", cropToolOn, "photo_crop_tool", "Crop tool: drag the frame handles on the image") {
                vm.selectTool(if (cropToolOn) ToolId.SELECT else ToolId.CROP)
                vm.announce(if (cropToolOn) ToolId.SELECT.label else "Crop tool")
            }, pal)
            Text(
                text = if (crop == null || crop.isIdentity) "Whole image" else "Cropped",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = pal.muted,
                modifier = Modifier.testTag("photo_crop_status")
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SheetActionChip("− 1°", "photo_angle_minus", "Straighten one degree counterclockwise", pal) { vm.cropStraighten(-1f) }
            Text(
                text = String.format(Locale.US, "%+.0f°", crop?.angle ?: 0f),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = pal.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 40.dp).testTag("photo_angle_value")
            )
            SheetActionChip("+ 1°", "photo_angle_plus", "Straighten one degree clockwise", pal) { vm.cropStraighten(1f) }
            SheetActionChip("Reset crop", "photo_crop_reset", "Reset crop and straighten to the whole image", pal) { vm.resetImageCrop() }
        }
        Text(
            text = "The image file is not changed. Crop and straighten are saved on this layer and Reset restores it.",
            fontFamily = Jakarta,
            fontSize = 11.sp,
            color = pal.muted
        )
        WebSecRow("ADJUST", "LIVE", pal, top = 6.dp)
        val adj = node.adjust
        listOf(
            "brightness" to "Brightness",
            "contrast" to "Contrast",
            "saturation" to "Saturation",
            "temperature" to "Temperature",
            "exposure" to "Exposure"
        ).forEach { (field, label) ->
            val v = adjustValueOf(adj, field)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = label,
                    fontFamily = Jakarta,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pal.ink,
                    modifier = Modifier.weight(1f)
                )
                SheetActionChip("−", "photo_${field}_minus", "$label down 5", pal) { vm.setImageAdjust(field, v - 5f) }
                Text(
                    text = (if (v > 0f) "+" else "") + v.roundToInt(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = pal.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 36.dp).testTag("photo_${field}_value")
                )
                SheetActionChip("+", "photo_${field}_plus", "$label up 5", pal) { vm.setImageAdjust(field, v + 5f) }
            }
        }
        if (adj != null && !adj.isNeutral) {
            Row(modifier = Modifier.fillMaxWidth()) {
                SheetActionChip("Reset adjustments", "photo_adjust_reset", "Reset all photo adjustments", pal) { vm.resetImageAdjust() }
            }
        }
    }
}

/** Phase H2 item 17: blur radius slider, grain amount and size, texture chips with blend mode. */
@Composable
private fun LayerFxCard(node: SceneNode, vm: StudioViewModel, pal: WebSheetPalette) {
    val shape = RoundedCornerShape(13.dp)
    val fx = node.fx ?: LayerFx()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.card)
            .border(0.8.dp, pal.line, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("layer_fx_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        WebSecRow("LAYER EFFECTS", if (node.fx == null) "OFF" else "ON", pal, top = 0.dp)
        FxSliderRow(
            label = "Blur radius",
            value = fx.blur,
            range = 0f..LayerFxGen.BLUR_MAX,
            display = "${fx.blur.roundToInt()} px",
            tag = "fx_blur",
            pal = pal,
            defaultValue = 0f,
            defaultLabel = "0 px",
            onChange = { vm.setLayerFx("blur", it) },
            onEnd = { vm.endFxChange() }
        )
        FxSliderRow(
            label = "Grain amount",
            value = fx.grain,
            range = 0f..LayerFxGen.GRAIN_MAX,
            display = "${fx.grain.roundToInt()}%",
            tag = "fx_grain",
            pal = pal,
            defaultValue = 0f,
            defaultLabel = "0%",
            onChange = { vm.setLayerFx("grain", it) },
            onEnd = { vm.endFxChange() }
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Grain size",
                fontFamily = Jakarta,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = pal.ink,
                modifier = Modifier.weight(1f)
            )
            SheetActionChip("−", "fx_grain_size_minus", "Smaller grain", pal) {
                vm.beginFxChange()
                vm.setLayerFx("grainSize", fx.grainSize - 1f)
                vm.endFxChange()
            }
            Text(
                text = "${fx.grainSize.roundToInt()} px",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = pal.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 44.dp).testTag("fx_grain_size_value")
            )
            // C4: reset arrow only when grain size differs from its default (1 px).
            SheetResetAction(
                value = fx.grainSize,
                defaultValue = 1f,
                defaultLabel = "1 px",
                description = "Reset Grain size to default 1 px",
                accent = pal.lav,
                muted = pal.muted,
                onReset = {
                    vm.beginFxChange()
                    vm.setLayerFx("grainSize", 1f)
                    vm.endFxChange()
                }
            )
            SheetActionChip("+", "fx_grain_size_plus", "Larger grain", pal) {
                vm.beginFxChange()
                vm.setLayerFx("grainSize", fx.grainSize + 1f)
                vm.endFxChange()
            }
        }
        Text(
            text = "TEXTURE",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = pal.muted
        )
        // I2: fixed 48 dp chip rows. Texture chips wrap 3 + 2; blend chips scroll in one row.
        SheetChipWrap(
            items = buildList {
                add(SheetChipItem("None", fx.texture == null, "fx_texture_none", "No texture") { vm.setLayerFxTexture(null) })
                LayerFxGen.TEXTURES.forEach { (id, label) ->
                    add(SheetChipItem(label, fx.texture == id, "fx_texture_$id", "$label texture") { vm.setLayerFxTexture(id) })
                }
            },
            perRow = 3,
            pal = pal
        )
        SheetChipScrollRow(
            items = PhotoFx.TEXTURE_BLENDS.map { mode ->
                val label = PhotoFx.blendLabel(mode)
                // D4: each blend chip carries a static preview tile of this node with that blend.
                SheetChipItem(
                    label,
                    fx.texture != null && fx.textureBlend == mode,
                    "fx_texture_blend_${mode.name.lowercase()}",
                    "Texture blend $label",
                    preview = { BlendPreviewTile(mode, node.fill.solidHex, pal) }
                ) {
                    vm.setLayerFxTextureBlend(mode)
                }
            },
            pal = pal
        )
        FxSliderRow(
            label = "Texture amount",
            value = fx.textureAmount,
            range = 0f..LayerFxGen.TEXTURE_AMOUNT_MAX,
            display = "${fx.textureAmount.roundToInt()}%",
            tag = "fx_texture_amount",
            pal = pal,
            enabled = fx.texture != null,
            defaultValue = 50f,
            defaultLabel = "50%",
            onChange = { vm.setLayerFx("textureAmount", it) },
            onEnd = { vm.endFxChange() }
        )
        Text(
            text = "Effects stay on this layer and can be changed or cleared at any time.",
            fontFamily = Jakarta,
            fontSize = 11.sp,
            color = pal.muted
        )
        if (node.fx != null) {
            Row(modifier = Modifier.fillMaxWidth()) {
                SheetActionChip("Clear effects", "fx_clear", "Clear blur, grain and texture", pal) { vm.resetLayerFx() }
            }
        }
    }
}

/** D4: small static sample of the node colour with a texture blended in that mode. */
@Composable
private fun BlendPreviewTile(mode: BlendModeType, fillHex: String?, pal: WebSheetPalette) {
    val base = colorFromHex(fillHex, Color(0xFFB8523D)).let { if (it.alpha < 0.05f) Color(0xFFB8523D) else it }
    fun mix(c: Color, t: Float) = Color(c.red + (1f - c.red) * t, c.green + (1f - c.green) * t, c.blue + (1f - c.blue) * t, 1f)
    fun shade(c: Color, f: Float) = Color(c.red * f, c.green * f, c.blue * f, 1f)
    val start: Color
    val end: Color
    val dot: Color
    var alternate = false
    when (mode) {
        BlendModeType.OVERLAY -> {
            start = shade(base, 0.5f); end = mix(base, 0.55f); dot = Color(1f, 0.96f, 0.9f, 0.8f); alternate = true
        }
        BlendModeType.MULTIPLY -> {
            start = shade(base, 0.55f); end = shade(base, 0.32f); dot = shade(base, 0.16f).copy(alpha = 0.85f)
        }
        BlendModeType.SCREEN -> {
            start = mix(base, 0.38f); end = mix(base, 0.78f); dot = Color.White.copy(alpha = 0.8f)
        }
        BlendModeType.LIGHTEN -> {
            start = mix(base, 0.58f); end = mix(base, 0.93f); dot = Color.White.copy(alpha = 0.92f)
        }
        else -> {
            start = base; end = mix(base, 0.25f); dot = Color.White.copy(alpha = 0.45f)
        }
    }
    val shape = RoundedCornerShape(8.dp)
    Canvas(
        modifier = Modifier
            .size(28.dp)
            .clip(shape)
            .border(0.8.dp, pal.line, shape)
            .testTag("fx_blend_tile_${mode.name.lowercase()}")
    ) {
        drawRect(brush = Brush.linearGradient(listOf(start, end), start = Offset.Zero, end = Offset(size.width, size.height)))
        val step = size.width / 5f
        val r = size.width / 22f
        for (row in 0..4) {
            for (col in 0..4) {
                val c = if (alternate && (row + col) % 2 == 0) shade(base, 0.2f).copy(alpha = 0.85f) else dot
                drawCircle(color = c, radius = r, center = Offset(step * (col + 0.5f), step * (row + 0.5f)))
            }
        }
    }
}

/** One slider row: label and value on top, the slider below. The whole row is at least 48 dp high. */
@Composable
private fun FxSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    tag: String,
    pal: WebSheetPalette,
    enabled: Boolean = true,
    defaultValue: Float? = null,
    defaultLabel: String = "",
    onChange: (Float) -> Unit,
    onEnd: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                fontFamily = Jakarta,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) pal.ink else pal.muted,
                modifier = Modifier.weight(1f)
            )
            if (defaultValue != null && enabled) {
                // C4: reset arrow + "default N" hint show only when the value differs.
                SheetResetAction(
                    value = value,
                    defaultValue = defaultValue,
                    defaultLabel = defaultLabel,
                    description = "Reset $label to default $defaultLabel",
                    accent = pal.lav,
                    muted = pal.muted,
                    onReset = {
                        onChange(defaultValue)
                        onEnd()
                    },
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
            Text(
                text = display,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = pal.muted,
                modifier = Modifier.testTag("${tag}_value")
            )
        }
        SheetSlider(
            value = value.coerceIn(range.start, range.endInclusive),
            min = range.start,
            max = range.endInclusive,
            trackColor = pal.line,
            onValueChange = { v -> onChange(v.roundToInt().toFloat().coerceIn(range.start, range.endInclusive)) },
            onValueChangeFinished = { onEnd() },
            enabled = enabled,
            accent = if (enabled) pal.ink else pal.muted,
            thumbRadius = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("${tag}_slider")
                .semantics { contentDescription = "$label, $display" }
        )
    }
}

/* ============================================================== LINKED ASSETS (Phase G6) */

/** Phase G6: links of the current page. A row shows the file name and status; tap it to relink or embed. */
@Composable
private fun LinksCard(state: StudioUiState, vm: StudioViewModel, pal: WebSheetPalette) {
    val context = LocalContext.current
    val firstBoardId = state.artboards.firstOrNull()?.id.orEmpty()
    val links = remember(state.nodes, state.activeArtboardId) {
        com.example.inkstudio.data.AssetLinks.pageLinks(state.nodes, state.activeArtboardId, firstBoardId) { n ->
            com.example.inkstudio.data.AssetLinks.probeUri(context, n.imageUri)
        }
    }
    var openId by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val id = openId
        if (uri != null && id != null) vm.relinkAsset(id, uri.toString())
        openId = null
    }
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.card)
            .border(0.8.dp, pal.line, shape)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("links_card"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "LINKS",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = pal.muted
        )
        if (links.isEmpty()) {
            Text(
                text = "No linked files on this page",
                fontFamily = Jakarta,
                fontSize = 11.5.sp,
                color = pal.muted,
                modifier = Modifier.testTag("links_empty")
            )
        }
        links.forEach { link ->
            val expanded = openId == link.nodeId
            val statusColor = if (state.colorBlindMode) {
                when (link.status) {
                    com.example.inkstudio.data.AssetLinks.OK -> Color(0xFF2563EB)
                    com.example.inkstudio.data.AssetLinks.MISSING -> Color(0xFFF59E0B)
                    else -> Color(0xFF7C3AED)
                }
            } else {
                when (link.status) {
                    com.example.inkstudio.data.AssetLinks.OK -> Color(0xFF22C55E)
                    com.example.inkstudio.data.AssetLinks.MISSING -> Color(0xFFE5484D)
                    else -> Color(0xFFF59E0B)
                }
            }
            val statusGlyph = when (link.status) {
                com.example.inkstudio.data.AssetLinks.OK -> "✓"
                com.example.inkstudio.data.AssetLinks.MISSING -> "✕"
                else -> "~"
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(pal.bg)
                        .clickable { openId = if (expanded) null else link.nodeId }
                        .testTag("link_row_${link.nodeId}")
                        .semantics {
                            contentDescription = "Link ${link.fileName}, ${link.status}. Tap to relink or embed"
                        }
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = link.fileName,
                        fontFamily = Jakarta,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = pal.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$statusGlyph ${link.status.uppercase()}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        color = statusColor
                    )
                }
                if (expanded) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(pal.bg)
                                .border(0.8.dp, pal.line, RoundedCornerShape(10.dp))
                                .clickable { picker.launch(arrayOf("image/*")) }
                                .testTag("link_relink_${link.nodeId}")
                                .semantics { contentDescription = "Relink ${link.fileName} to a new file" },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Relink…", fontFamily = Jakarta, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = pal.ink)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(pal.bg)
                                .border(0.8.dp, pal.line, RoundedCornerShape(10.dp))
                                .clickable { openId = null; vm.embedAsset(link.nodeId) }
                                .testTag("link_embed_${link.nodeId}")
                                .semantics { contentDescription = "Embed copy of ${link.fileName} into the document" },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Embed copy", fontFamily = Jakarta, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = pal.ink)
                        }
                    }
                }
            }
        }
    }
}

/** Phase G6: a short warning text for links whose source file cannot be read. */
private fun missingLinksSuffix(nodes: List<SceneNode>, context: android.content.Context): String {
    val missing = nodes.count { n ->
        com.example.inkstudio.data.AssetLinks.isLink(n) &&
            com.example.inkstudio.data.AssetLinks.probeUri(context, n.imageUri) == null
    }
    return if (missing > 0) " · $missing missing link${if (missing == 1) "" else "s"}" else ""
}

/* ============================================================== MASTER OBJECTS (Phase G5) */

/** Master toggle for a selected layer: show it on every page or on its own page only. */
@Composable
private fun MasterCard(node: SceneNode, vm: StudioViewModel, pal: WebSheetPalette) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(pal.card)
            .border(0.8.dp, pal.line, shape)
            .toggleable(
                value = node.master,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = { vm.setMaster(node.id, it) }
            )
            .testTag("master_card")
            .semantics {
                contentDescription = "Show on every page"
                stateDescription = if (node.master) "On" else "Off"
            }
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "MASTER",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = pal.muted
            )
            Text(
                text = if (node.master) "On every page" else "This page only",
                fontFamily = Jakarta,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = pal.ink
            )
        }
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(if (node.master) Color(0xFF3466E8) else pal.line),
            contentAlignment = if (node.master) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

/* ============================================================== TEXT WRAP (Phase G4) */

/** Wrap controls for a selected shape: None / Around box / Around shape and the offset in px. */
@Composable
private fun WrapCard(node: SceneNode, vm: StudioViewModel, pal: WebSheetPalette) {
    val shape = RoundedCornerShape(12.dp)
    // Short labels stay readable at large system fonts; the full name is in the TalkBack description.
    val modes = listOf("none" to "None", "box" to "Box", "shape" to "Shape")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
            .clip(shape)
            .background(pal.card)
            .border(0.8.dp, pal.line, shape)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("wrap_card"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "WRAP",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = pal.muted
        )
        // I2: fixed 48 dp chips in three equal columns.
        SheetChipWrap(
            items = modes.map { (value, label) ->
                val full = when (value) { "none" -> "none"; "box" -> "Around box"; else -> "Around shape" }
                SheetChipItem(label, node.wrapMode == value, "wrap_mode_$value", "Wrap $full", maxLines = 2) {
                    vm.setWrapMode(node.id, value)
                }
            },
            perRow = 3,
            pal = pal
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "OFFSET",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                letterSpacing = 0.6.sp,
                color = pal.muted
            )
            Spacer(Modifier.width(6.dp))
            SheetSlider(
                value = node.wrapOffset.coerceIn(0f, 80f),
                min = 0f,
                max = 80f,
                onValueChange = { vm.setWrapOffsetLive(node.id, it) },
                onValueChangeFinished = { vm.endWrapOffsetDrag() },
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                accent = MaterialTheme.colorScheme.primary,
                thumbRadius = 10.dp,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("wrap_offset_slider")
                    .semantics { contentDescription = "Wrap offset, ${Math.round(node.wrapOffset)} pixels" }
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "${Math.round(node.wrapOffset)} px",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = pal.ink,
                maxLines = 1,
                modifier = Modifier
                    .widthIn(min = 44.dp)
                    .testTag("wrap_offset_value")
                    .semantics { contentDescription = "Wrap offset value ${Math.round(node.wrapOffset)} pixels" }
            )
            // C4: reset arrow + "default 0 px" hint show only when the offset differs from 0.
            SheetResetAction(
                value = node.wrapOffset,
                defaultValue = 0f,
                defaultLabel = "0 px",
                description = "Reset Wrap offset to default 0 px",
                accent = MaterialTheme.colorScheme.primary,
                muted = pal.muted,
                onReset = {
                    vm.setWrapOffsetLive(node.id, 0f)
                    vm.endWrapOffsetDrag()
                },
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}


/** Phase H3: the boolean commands. Shared by the vector inspector and the multi-selection panel. */
@Composable
private fun BooleanOpButtons(
    vm: StudioViewModel,
    pal: WebSheetPalette,
    activeOp: BooleanOp?,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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
                    .height(66.dp)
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
                    fontSize = 12.sp,
                    letterSpacing = 0.2.sp,
                    color = if (on) pal.ink else pal.muted,
                    maxLines = 1
                )
            }
        }
    }
    // Phase H3: the two multi-path modes. Each result piece becomes its own editable path.
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(
            BooleanOp.TRIM to "TRIM",
            BooleanOp.DIVIDE to "DIVIDE"
        ).forEach { (op, label) ->
            val on = activeOp == op
            val shape = RoundedCornerShape(10.dp)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(if (on) mockCard2(pal) else pal.card)
                    .border(1.dp, if (on) mockLine2(pal) else pal.line, shape)
                    .clickable { vm.applyBooleanOp(op) }
                    .semantics {
                        contentDescription = if (op == BooleanOp.TRIM) {
                            "Trim: remove the overlap between the selected shapes"
                        } else {
                            "Divide: split the selected shapes into separate pieces"
                        }
                    }
                    .testTag("vector_bool_${op.name.lowercase(Locale.US)}"),
                horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VectorBoolIcon(op, pal.ink, mockCard2(pal), pal.bg)
                Text(
                    text = label,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    letterSpacing = 0.2.sp,
                    color = if (on) pal.ink else pal.muted,
                    maxLines = 1
                )
            }
        }
    }
    }
}
