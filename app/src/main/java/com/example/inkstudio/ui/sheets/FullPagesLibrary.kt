package com.example.inkstudio.ui.sheets

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ChangeHistory
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.engine.FigmaBridge
import com.example.inkstudio.model.BooleanOp
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.InstalledPlugin
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.MockupMono
import com.example.inkstudio.ui.theme.MockupPill
import com.example.inkstudio.ui.theme.MockupSection
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import kotlin.math.roundToInt

/* --------------------------------------------------------------- shared bits */

@Composable
private fun libField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    height: Dp = 34.dp,
    mono: Boolean = false,
    singleLine: Boolean = true,
    tag: String = ""
) {
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(horizontal = 9.dp, vertical = 7.dp),
        contentAlignment = if (height > 40.dp) Alignment.TopStart else Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                fontFamily = if (mono) Mono else Jakarta,
                fontSize = if (mono) 6.4.sp else 7.6.sp,
                lineHeight = if (mono) 10.sp else 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (singleLine) 1 else 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = singleLine,
            textStyle = TextStyle(
                fontFamily = if (mono) Mono else Jakarta,
                fontSize = if (mono) 6.8.sp else 8.sp,
                lineHeight = if (mono) 10.sp else 11.sp,
                color = MaterialTheme.colorScheme.onSurface
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier)
        )
    }
}

@Composable
private fun libHeadline(title: String, sub: String, tag: String = "", subSize: TextUnit = 7.7.sp) {
    Text(
        text = title,
        fontFamily = Jakarta,
        fontSize = 20.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.9).sp,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier
    )
    Text(
        text = sub,
        fontFamily = Jakarta,
        fontSize = subSize,
        lineHeight = 11.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 5.dp)
    )
}

/* ------------------------------------------------------------------ colors */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullColorsTab(
    state: StudioUiState,
    onApplyTokens: (DesignTokens) -> Unit,
    onOpenKits: () -> Unit,
    onOpenInspector: () -> Unit,
    onOpenBench: () -> Unit,
    onBack: () -> Unit,
    onTab: (SheetTab?) -> Unit
) {
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val selected = state.nodes.firstOrNull { it.id == state.selectedIds.firstOrNull() }
    val tokenSwatches = listOf(
        state.tokens.primaryHex,
        state.tokens.accentHex,
        state.tokens.surfaceHex,
        state.tokens.inkHex,
        state.tokens.mutedHex
    )
    val tokenRows = listOf(
        "Primary" to state.tokens.primaryHex,
        "Accent" to state.tokens.accentHex,
        "Ink" to state.tokens.inkHex,
        "Surface" to state.tokens.surfaceHex,
        "Muted" to state.tokens.mutedHex
    )
    val gradient = state.nodes.firstNotNullOfOrNull { it.fill.gradient }
    val stops: List<Pair<Float, String>> = gradient?.stops?.map { it.offset.coerceIn(0f, 1f) to it.colorHex }
        ?: listOf(0f to state.tokens.primaryHex, 1f to state.tokens.accentHex)
    val stopColors = stops.map { parseHexColor(it.second, Color.Gray) }

    FullSheetScaffold(
        title = "Colors",
        meta = "STYLES / COLOR TOKENS",
        tabs = listOf(
            "Import" to SheetTab.IMPORT,
            "Board" to null,
            "Shapes" to SheetTab.SHAPES,
            "Colors" to SheetTab.COLORS,
            "Styles" to SheetTab.STYLES,
            "Kits" to SheetTab.KITS,
            "Motion" to SheetTab.MOTION
        ),
        activeLabel = "Colors",
        onBack = onBack,
        onTab = onTab,
        footerLeft = "${state.tokens.name} · 5 tokens",
        footerRight = "5 colors · 1 gradient"
    ) {
        libHeadline(
            title = state.tokens.name.uppercase(),
            sub = "Five board colors, one gradient and live color controls for the selected layer.",
            tag = "colors_title"
        )

        MockupSection(title = "Color", detail = "5 tokens", topPadding = 13.dp)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tokenSwatches.forEach { hex ->
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(parseHexColor(hex, Color.Gray))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(11.dp))
                    )
                    MockupMono(
                        text = hex.uppercase().removePrefix("#"),
                        size = 4.9.sp,
                        tracking = 0.1.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(fullCard())
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(13.dp))
                .padding(horizontal = 11.dp)
        ) {
            tokenRows.forEachIndexed { index, (label, hex) ->
                if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outline))
                Row(
                    modifier = Modifier.fillMaxWidth().height(24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, fontFamily = Jakarta, fontSize = 7.8.sp, color = secondary)
                    MockupMono(text = hex.uppercase(), size = 6.2.sp, tracking = 0.4.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        MockupSection(
            title = "Gradient",
            detail = if (gradient == null) "token fallback" else "${gradient.angle.roundToInt()}° · ${stops.size} stops",
            topPadding = 13.dp
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .height(46.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Brush.horizontalGradient(stopColors))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(11.dp))
        ) {
            val w = maxWidth
            stops.forEach { (offset, _) ->
                Box(
                    modifier = Modifier
                        .offset(x = (w - 12.dp) * offset)
                        .padding(top = 20.dp)
                        .size(12.dp)
                        .background(Color.White.copy(alpha = 0.75f), CircleShape)
                        .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            stops.forEach { (offset, hex) ->
                MockupMono(
                    text = "${(offset * 100).roundToInt()}% ${hex.uppercase().removePrefix("#")}",
                    size = 5.1.sp,
                    tracking = 0.2.sp
                )
            }
        }

        MockupSection(title = "Color systems", detail = "${KitsRepository.COLOR_SYSTEMS.size} systems", topPadding = 13.dp)
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            KitsRepository.COLOR_SYSTEMS.forEach { system ->
                val on = state.tokens.name == system.name
                val shape = RoundedCornerShape(99.dp)
                Row(
                    modifier = Modifier
                        .height(27.dp)
                        .clip(shape)
                        .background(if (on) MaterialTheme.colorScheme.primary else fullCard())
                        .then(if (on) Modifier else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, shape))
                        .clickable { onApplyTokens(system) }
                        .padding(horizontal = 7.dp)
                        .testTag("colors_system_${system.name.lowercase().replace(' ', '_')}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(parseHexColor(system.primaryHex, Color.Gray), CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    )
                    Text(
                        text = system.name,
                        fontFamily = Jakarta,
                        fontSize = 6.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }

        MockupSection(title = "Selected layer", detail = selected?.name?.uppercase() ?: "NONE", topPadding = 13.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp)) {
            if (selected != null) {
                val fill = selected.fill.solidHex
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(parseHexColor(fill, Color.Gray), RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Fill ${fill.uppercase()}",
                            fontFamily = Jakarta,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        MockupMono(
                            text = "STROKE ${selected.strokeHex.uppercase()} · ${selected.strokeWidth.roundToInt()} PX",
                            size = 5.7.sp,
                            tracking = 0.4.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = "Select a layer to see its fill and stroke.",
                    fontFamily = Jakarta,
                    fontSize = 7.8.sp,
                    color = secondary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            FullButton(
                text = "Edit in Inspector",
                onClick = onOpenInspector,
                modifier = Modifier.weight(1f),
                tag = "colors_open_inspector"
            )
            FullButton(
                text = "Open Kits",
                onClick = onOpenKits,
                modifier = Modifier.weight(1f),
                ink = true,
                tag = "colors_open_kits"
            )
        }

        Spacer(Modifier.height(8.dp))
        MockupSection(title = "More color actions", detail = "BELOW MOCKUP", topPadding = 0.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp)) {
            FullButton(
                text = "Edit block colors in Bench",
                onClick = onOpenBench,
                modifier = Modifier.fillMaxWidth(),
                height = 30.dp,
                fontSize = 7.sp,
                tag = "colors_open_bench"
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

/* ------------------------------------------------------------------ shapes */

private fun shapeGlyph(tool: ToolId): ImageVector = when (tool) {
    ToolId.RECT -> Icons.Rounded.CropSquare
    ToolId.ELLIPSE -> Icons.Rounded.Circle
    ToolId.LINE -> Icons.Rounded.HorizontalRule
    ToolId.POLYGON -> Icons.Rounded.ChangeHistory
    ToolId.STAR -> Icons.Rounded.Star
    ToolId.PEN -> Icons.Rounded.Create
    ToolId.CURVATURE_PEN -> Icons.Rounded.Edit
    ToolId.CARD -> Icons.Rounded.CropSquare
    ToolId.BLOB -> Icons.Rounded.Gesture
    ToolId.TEXT -> Icons.Rounded.TextFields
    ToolId.EYEDROPPER -> Icons.Rounded.Colorize
    ToolId.HAND -> Icons.Rounded.PanTool
    else -> Icons.Rounded.CropSquare
}

@Composable
fun FullShapesTab(
    state: StudioUiState,
    onSelectTool: (ToolId) -> Unit,
    onPolygonSidesChange: (Int) -> Unit,
    onApplyBooleanOp: (BooleanOp) -> Unit,
    onBack: () -> Unit,
    onTab: (SheetTab?) -> Unit
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val outline = MaterialTheme.colorScheme.outline
    val shapeTools = listOf(
        ToolId.RECT, ToolId.ELLIPSE, ToolId.LINE, ToolId.POLYGON,
        ToolId.STAR, ToolId.PEN, ToolId.CURVATURE_PEN, ToolId.CARD,
        ToolId.BLOB, ToolId.TEXT, ToolId.EYEDROPPER, ToolId.HAND
    )
    val canBoolean = state.selectedIds.size >= 2

    FullSheetScaffold(
        title = "Shapes",
        meta = "BOARD / DRAW & PATH",
        tabs = mockBoardTabs(),
        activeLabel = "Shapes",
        onBack = onBack,
        onTab = onTab,
        footerLeft = "${state.activeTool.label} · ${state.selectedIds.size} selected",
        footerRight = "Polygon ${state.polygonSides} sides"
    ) {
        libHeadline(
            title = "Draw on the grid.",
            sub = "Twelve drawing tools, polygon sides and pathfinder booleans on the selected layers.",
            tag = "shapes_title"
        )

        MockupSection(title = "Drawing tools", detail = "12 tools", topPadding = 13.dp)
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            shapeTools.chunked(3).forEach { rowTools ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowTools.forEach { tool ->
                        val on = state.activeTool == tool
                        val shape = RoundedCornerShape(10.dp)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(shape)
                                .background(if (on) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else fullCard())
                                .border(
                                    if (on) 1.5.dp else 1.dp,
                                    if (on) MaterialTheme.colorScheme.primary else outline,
                                    shape
                                )
                                .clickable { onSelectTool(tool) }
                                .testTag("shape_tool_${tool.name.lowercase()}"),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                shapeGlyph(tool),
                                contentDescription = null,
                                tint = if (on) MaterialTheme.colorScheme.primary else ink,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = tool.label,
                                fontFamily = Jakarta,
                                fontSize = 6.4.sp,
                                lineHeight = 7.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (on) ink else muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        MockupSection(title = "Polygon sides", detail = "${state.polygonSides} sides", topPadding = 13.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sides on the next polygon",
                        fontFamily = Jakarta,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = ink
                    )
                    MockupMono(
                        text = "3 TO 24 · USED BY POLYGON & STAR",
                        size = 5.6.sp,
                        tracking = 0.4.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    FullButton(
                        text = "−",
                        onClick = { onPolygonSidesChange(state.polygonSides - 1) },
                        modifier = Modifier.width(32.dp),
                        height = 30.dp,
                        fontSize = 11.sp,
                        tag = "shape_sides_minus"
                    )
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.onSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.polygonSides.toString(),
                            fontFamily = Mono,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.background
                        )
                    }
                    FullButton(
                        text = "+",
                        onClick = { onPolygonSidesChange(state.polygonSides + 1) },
                        modifier = Modifier.width(32.dp),
                        height = 30.dp,
                        fontSize = 11.sp,
                        tag = "shape_sides_plus"
                    )
                }
            }
        }

        MockupSection(title = "Pathfinder boolean ops", detail = "SELECT 2 SHAPES", topPadding = 13.dp)
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BooleanOp.entries.chunked(2).forEach { rowOps ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rowOps.forEach { op ->
                        val shape = RoundedCornerShape(10.dp)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(shape)
                                .background(fullCard())
                                .border(1.dp, outline, shape)
                                .clickable(enabled = canBoolean) { onApplyBooleanOp(op) }
                                .padding(horizontal = 9.dp)
                                .testTag("boolean_${op.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val glyphColor = if (canBoolean) ink else muted.copy(alpha = 0.5f)
                            BooleanGlyph(op = op, ink = glyphColor, card = fullCard())
                            Text(
                                text = op.label,
                                fontFamily = Jakarta,
                                fontSize = 7.6.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (canBoolean) ink else muted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = if (canBoolean) {
                "${state.selectedIds.size} layers selected. Tap an op to merge them."
            } else {
                "Select two shapes on the board to enable the four boolean ops."
            },
            fontFamily = Jakarta,
            fontSize = 7.sp,
            lineHeight = 10.sp,
            color = muted,
            modifier = Modifier.padding(top = 7.dp)
        )
        Spacer(Modifier.height(16.dp))
    }
}

/* ------------------------------------------------------------------ images */

@Composable
private fun LibraryMediaTile(node: SceneNode, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            MockupMono(
                text = "IMG",
                size = 4.8.sp,
                color = Color(0xFFF2EEE6),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(5.dp)
                    .background(Color(0x8C0A0A0C), RoundedCornerShape(3.dp))
                    .padding(horizontal = 3.dp, vertical = 1.5.dp)
            )
        }
        Text(
            text = node.name,
            fontFamily = Jakarta,
            fontSize = 6.4.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 5.dp, end = 5.dp, top = 3.dp, bottom = 4.dp)
        )
    }
}

@Composable
fun FullImagesTab(
    state: StudioUiState,
    onPickImageUri: (String) -> Unit,
    onPickSvgUri: (String) -> Unit,
    onImportDocument: (String) -> Unit,
    lastImportReport: com.example.inkstudio.engine.imports.ImportReport?,
    svgError: String?,
    onClearSvgError: () -> Unit,
    onOpenAssets: () -> Unit,
    onBack: () -> Unit,
    onTab: (SheetTab?) -> Unit
) {
    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImageUri(uri.toString())
    }
    val svgLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPickSvgUri(uri.toString())
    }
    val documentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportDocument(uri.toString())
    }
    val media = state.nodes.filter { !it.imageUri.isNullOrBlank() }
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val outline = MaterialTheme.colorScheme.outline

    FullSheetScaffold(
        title = "Images",
        meta = "IMAGES / BOARD MEDIA",
        tabs = listOf(
            "Import" to SheetTab.IMPORT,
            "Board" to null,
            "Images" to SheetTab.IMAGES,
            "Icons" to SheetTab.ICONS,
            "Kits" to SheetTab.KITS,
            "Motion" to SheetTab.MOTION
        ),
        activeLabel = "Images",
        onBack = onBack,
        onTab = onTab,
        footerLeft = "${media.size} image layer${if (media.size == 1) "" else "s"}",
        footerRight = "Photo · SVG · PSD · AI"
    ) {
        libHeadline(
            title = "Drop images in.",
            sub = "Pick a photo, import editable SVG, or bring a layered PSD or AI file onto this board.",
            tag = "images_title"
        )

        MockupSection(title = "Media", detail = "${media.size} items", topPadding = 13.dp)
        if (media.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .height(62.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(fullCard())
                    .border(1.dp, outline, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No image layers on this board yet.",
                    fontFamily = Jakarta,
                    fontSize = 7.6.sp,
                    color = muted
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                media.chunked(3).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        rowItems.forEach { node ->
                            LibraryMediaTile(node = node, modifier = Modifier.weight(1f))
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FullButton(
                text = "Choose photo",
                onClick = {
                    onClearSvgError()
                    photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f),
                height = 32.dp,
                fontSize = 6.4.sp,
                icon = Icons.Rounded.AddPhotoAlternate,
                tag = "pick_photo_button"
            )
            FullButton(
                text = "Choose SVG",
                onClick = {
                    onClearSvgError()
                    svgLauncher.launch(arrayOf("image/svg+xml"))
                },
                modifier = Modifier.weight(1f),
                height = 32.dp,
                fontSize = 6.4.sp,
                icon = Icons.Rounded.Create,
                tag = "pick_svg_button"
            )
            FullButton(
                text = "PSD or AI",
                onClick = { documentLauncher.launch(DOCUMENT_MIME_TYPES) },
                modifier = Modifier.weight(1f),
                height = 32.dp,
                fontSize = 6.4.sp,
                icon = Icons.Rounded.Widgets,
                tag = "pick_document_button"
            )
        }

        if (svgError != null) {
            Text(
                text = svgError,
                color = MaterialTheme.colorScheme.error,
                fontFamily = Jakarta,
                fontSize = 7.2.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 7.dp).testTag("svg_import_error")
            )
        }
        lastImportReport?.let { report ->
            Box(modifier = Modifier.padding(top = 8.dp)) { ImportReportCard(report) }
        }

        MockupSection(title = "Import notes", detail = "3 sources", topPadding = 13.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(fullCard())
                .border(1.dp, outline, RoundedCornerShape(13.dp))
                .padding(horizontal = 11.dp)
        ) {
            listOf(
                "Photo" to "Android built-in Photo Picker, no broad storage access.",
                "SVG" to "Opens as separate editable vector paths, not a flat picture.",
                "PSD or AI" to "PSD layers stay separate. PDF-compatible AI paths become editable vectors."
            ).forEachIndexed { index, (label, note) ->
                if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(outline))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, outline, RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            when (index) {
                                0 -> Icons.Rounded.Image
                                1 -> Icons.Rounded.Gesture
                                else -> Icons.Rounded.Widgets
                            },
                            contentDescription = null,
                            tint = ink,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, fontFamily = Jakarta, fontSize = 7.8.sp, fontWeight = FontWeight.Bold, color = ink)
                        Text(
                            text = note,
                            fontFamily = Jakarta,
                            fontSize = 7.sp,
                            lineHeight = 10.sp,
                            color = muted,
                            modifier = Modifier.padding(top = 1.dp)
                        )
                    }
                }
            }
        }

        MockupSection(title = "Assets library", detail = "SEPARATE PAGE", topPadding = 13.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Assets library",
                        fontFamily = Jakarta,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = ink
                    )
                    Text(
                        text = "Icons, media and sounds live on a separate page.",
                        fontFamily = Jakarta,
                        fontSize = 7.sp,
                        lineHeight = 10.sp,
                        color = muted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                FullButton(
                    text = "Open library",
                    onClick = onOpenAssets,
                    height = 30.dp,
                    fontSize = 6.6.sp,
                    tag = "images_open_assets"
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/* ----------------------------------------------------------------- plugins */

@Composable
fun FullPluginsTab(
    state: StudioUiState,
    onImportRaw: (String) -> Int,
    onFetchUrl: (String) -> Unit,
    onRunPlugin: (InstalledPlugin) -> Unit,
    onRemovePlugin: (String) -> Unit,
    onBack: () -> Unit,
    onTab: (SheetTab?) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var pasteText by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    var exportedPkg by remember { mutableStateOf<FigmaBridge.PluginPackage?>(null) }
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val outline = MaterialTheme.colorScheme.outline

    FullSheetScaffold(
        title = "Plug-ins",
        meta = "PLUG-INS / VECTOR",
        tabs = listOf(
            "Import" to SheetTab.IMPORT,
            "Board" to null,
            "Shapes" to SheetTab.SHAPES,
            "Kits" to SheetTab.KITS,
            "Images" to SheetTab.IMAGES,
            "Plug-ins" to SheetTab.FIGMA,
            "Motion" to SheetTab.MOTION
        ),
        activeLabel = "Plug-ins",
        onBack = onBack,
        onTab = onTab,
        footerLeft = "${state.installedPlugins.size} plug-in${if (state.installedPlugins.size == 1) "" else "s"} installed",
        footerRight = "Figma · SVG · GitHub"
    ) {
        libHeadline(
            title = "Bring tools in.",
            sub = "Paste Figma JSON or SVG, fetch a plugin from GitHub, and run installed tools on this board.",
            tag = "plugins_title",
            subSize = 7.4.sp
        )

        MockupSection(title = "Vector import", detail = "FIGMA / SVG", topPadding = 13.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp)) {
            libField(
                value = pasteText,
                onChange = { pasteText = it },
                placeholder = "Paste Figma JSON or <svg>...</svg>",
                modifier = Modifier.fillMaxWidth(),
                height = 58.dp,
                mono = true,
                singleLine = false,
                tag = "figma_paste_input"
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FullButton(
                    text = "Import Vectors",
                    onClick = { if (onImportRaw(pasteText) > 0) pasteText = "" },
                    enabled = pasteText.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    height = 32.dp,
                    fontSize = 7.sp,
                    tag = "figma_import_button"
                )
                FullButton(
                    text = "Export Plugin",
                    onClick = { exportedPkg = FigmaBridge.exportFigmaPluginPackage(state.nodes, state.artboard, state.tokens) },
                    modifier = Modifier.weight(1f),
                    height = 32.dp,
                    fontSize = 7.sp,
                    tag = "figma_export_button"
                )
            }
        }

        MockupSection(title = "Plugin URL bridge", detail = "GITHUB / RAW", topPadding = 13.dp)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            libField(
                value = urlInput,
                onChange = { urlInput = it },
                placeholder = "https://github.com/... or raw SVG/JSON",
                modifier = Modifier.weight(1f),
                height = 36.dp,
                mono = true,
                singleLine = true,
                tag = "plugin_url_input"
            )
            FullButton(
                text = if (state.isFetchingPlugin) "Fetching…" else "Fetch",
                onClick = { if (urlInput.isNotBlank()) onFetchUrl(urlInput) },
                enabled = !state.isFetchingPlugin && urlInput.isNotBlank(),
                height = 36.dp,
                fontSize = 7.sp,
                tag = "plugin_fetch_button"
            )
        }

        exportedPkg?.let { pkg ->
            MockupSection(title = "Figma plugin package", detail = "${state.nodes.size} nodes", topPadding = 13.dp)
            FullCardBox(modifier = Modifier.padding(top = 7.dp)) {
                MockupMono(
                    text = "MANIFEST.JSON + CODE.TS",
                    size = 5.8.sp,
                    tracking = 0.5.sp,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .border(1.dp, outline, RoundedCornerShape(8.dp))
                        .padding(7.dp)
                ) {
                    Text(
                        text = pkg.codeTs,
                        fontFamily = Mono,
                        fontSize = 5.2.sp,
                        lineHeight = 8.sp,
                        color = muted,
                        maxLines = 9,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    FullButton(
                        text = "Share",
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "// manifest.json\n${pkg.manifestJson}\n\n// code.ts\n${pkg.codeTs}")
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Figma Plugin"))
                        },
                        modifier = Modifier.weight(1f),
                        height = 30.dp,
                        fontSize = 6.5.sp,
                        ink = true,
                        tag = "plugin_package_share"
                    )
                    FullButton(
                        text = "Copy code.ts",
                        onClick = {
                            clipboard.setText(AnnotatedString(pkg.codeTs))
                            exportedPkg = null
                        },
                        modifier = Modifier.weight(1f),
                        height = 30.dp,
                        fontSize = 6.5.sp,
                        tag = "plugin_package_copy"
                    )
                    FullButton(
                        text = "Close",
                        onClick = { exportedPkg = null },
                        modifier = Modifier.width(42.dp),
                        height = 30.dp,
                        fontSize = 6.5.sp,
                        tag = "plugin_package_close"
                    )
                }
            }
        }

        MockupSection(
            title = "Installed plug-ins",
            detail = "${state.installedPlugins.size} tool${if (state.installedPlugins.size == 1) "" else "s"}",
            topPadding = 13.dp
        )
        if (state.installedPlugins.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(fullCard())
                    .border(1.dp, outline, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No plug-ins installed yet. Fetch a URL above.",
                    fontFamily = Jakarta,
                    fontSize = 7.4.sp,
                    color = muted
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.installedPlugins.forEach { plugin ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(fullCard())
                            .border(1.dp, outline, RoundedCornerShape(11.dp))
                            .padding(horizontal = 9.dp, vertical = 8.dp)
                            .testTag("plugin_row_${plugin.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = plugin.name,
                                fontFamily = Jakarta,
                                fontSize = 8.2.sp,
                                fontWeight = FontWeight.Bold,
                                color = ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = plugin.description.ifBlank { plugin.kind },
                                fontFamily = Jakarta,
                                fontSize = 6.8.sp,
                                lineHeight = 9.sp,
                                color = muted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        FullButton(
                            text = "Run",
                            onClick = { onRunPlugin(plugin) },
                            height = 28.dp,
                            fontSize = 6.2.sp,
                            icon = Icons.Rounded.PlayArrow,
                            ink = true,
                            tag = "plugin_run_${plugin.id}"
                        )
                        FullButton(
                            text = "Remove",
                            onClick = { onRemovePlugin(plugin.id) },
                            height = 28.dp,
                            fontSize = 6.2.sp,
                            icon = Icons.Rounded.DeleteOutline,
                            tag = "plugin_remove_${plugin.id}"
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
