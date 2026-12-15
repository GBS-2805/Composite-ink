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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AddToQueue
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.KitCategory
import com.example.inkstudio.data.KitDefinition
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.engine.FigmaBridge
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.model.BooleanOp
import com.example.inkstudio.model.CatalogueItem
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.EasingType
import com.example.inkstudio.model.InstalledPlugin
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.MotionAtomType
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.viewmodel.StudioUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShapesTabContent(
    state: StudioUiState,
    onSelectTool: (ToolId) -> Unit,
    onPolygonSidesChange: (Int) -> Unit,
    onApplyBooleanOp: (BooleanOp) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("DRAWING & PATH TOOLS", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
        val shapeTools = listOf(
            ToolId.RECT, ToolId.ELLIPSE, ToolId.LINE, ToolId.POLYGON,
            ToolId.STAR, ToolId.PEN, ToolId.CURVATURE_PEN, ToolId.CARD,
            ToolId.BLOB, ToolId.TEXT, ToolId.EYEDROPPER, ToolId.HAND
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            shapeTools.forEach { tool ->
                FilterChip(
                    selected = state.activeTool == tool,
                    onClick = { onSelectTool(tool) },
                    label = { Text(tool.label) },
                    modifier = Modifier.testTag("shape_tool_${tool.name.lowercase()}")
                )
            }
        }

        if (state.activeTool == ToolId.POLYGON) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Polygon Sides: ${state.polygonSides}", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onPolygonSidesChange(state.polygonSides - 1) }) { Text("-") }
                    OutlinedButton(onClick = { onPolygonSidesChange(state.polygonSides + 1) }) { Text("+") }
                }
            }
        }

        Text("PATHFINDER BOOLEAN OPS (SELECT 2 SHAPES)", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BooleanOp.entries.forEach { op ->
                OutlinedButton(
                    onClick = { onApplyBooleanOp(op) },
                    enabled = state.selectedIds.size >= 2,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("boolean_${op.name.lowercase()}")
                ) {
                    Text(op.label, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun KitsTabContent(
    state: StudioUiState,
    onApplyTokens: (DesignTokens) -> Unit,
    onInsertKit: (KitDefinition) -> Unit,
    modifier: Modifier = Modifier
) {
    var catFilter by remember { mutableStateOf(KitCategory.ALL) }
    val kits = remember(catFilter) {
        if (catFilter == KitCategory.ALL) KitsRepository.KIT_CATALOG
        else KitsRepository.KIT_CATALOG.filter { it.category == catFilter }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("DESIGN TOKENS & COLOR SYSTEMS", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                KitsRepository.COLOR_SYSTEMS.forEach { tok ->
                    FilterChip(
                        selected = state.tokens.name == tok.name,
                        onClick = { onApplyTokens(tok) },
                        label = { Text(tok.name) }
                    )
                }
            }
        }
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                KitCategory.entries.forEach { c ->
                    FilterChip(
                        selected = catFilter == c,
                        onClick = { catFilter = c },
                        label = { Text(c.label) }
                    )
                }
            }
        }
        items(kits, key = { it.id }) { kit ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onInsertKit(kit) }
                    .padding(2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(kit.tag, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                        Text(kit.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(kit.subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = { onInsertKit(kit) }, modifier = Modifier.height(48.dp)) {
                        Text("Drop")
                    }
                }
            }
        }
    }
}

@Composable
fun BlocksQuickTabContent(
    items: List<CatalogueItem>,
    onDropBlock: (CatalogueItem) -> Unit,
    onEditInBench: (CatalogueItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(items, query) {
        val q = query.trim().lowercase()
        items.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.category.lowercase().contains(q) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search ${items.size} Catalogue blocks...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        LazyColumn(modifier = Modifier.height(380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.brand.displayName()} · ${item.category}", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                            Text(item.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onEditInBench(item) }, modifier = Modifier.height(48.dp)) { Text("Bench", fontSize = 11.sp) }
                            Button(onClick = { onDropBlock(item) }, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Rounded.AddToQueue, contentDescription = null, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ImagesTabContent(
    onPickImageUri: (String) -> Unit,
    onPickSvgUri: (String) -> Unit,
    onImportDocument: (String) -> Unit,
    lastImportReport: com.example.inkstudio.engine.imports.ImportReport?,
    svgError: String?,
    onClearSvgError: () -> Unit
) {
    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onPickImageUri(uri.toString())
        }
    }
    val svgLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onPickSvgUri(uri.toString())
        }
    }
    val documentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportDocument(uri.toString())
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("ANDROID PHOTO PICKER (ZERO PERMISSION)", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
        Button(
            onClick = {
                onClearSvgError()
                photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("pick_photo_button")
        ) {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Choose Photo from Device")
        }
        Text(
            text = "Uses Android's built-in Photo Picker without requesting broad storage access.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text("SVG FILE IMPORT", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
        OutlinedButton(
            onClick = {
                onClearSvgError()
                svgLauncher.launch(arrayOf("image/svg+xml"))
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("pick_svg_button")
        ) {
            Icon(Icons.Rounded.Code, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Choose SVG File")
        }
        Text(
            text = "The SVG opens as separate editable vector paths, not as a flat picture.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text("PSD OR ILLUSTRATOR FILE", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
        OutlinedButton(
            onClick = { documentLauncher.launch(DOCUMENT_MIME_TYPES) },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("pick_document_button")
        ) {
            Icon(Icons.Rounded.Layers, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Choose PSD or AI File")
        }
        Text(
            text = "PSD layers stay separate. PDF-compatible AI paths become editable vectors on their own artboards.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        lastImportReport?.let { ImportReportCard(it) }
        if (svgError != null) {
            Text(
                text = svgError,
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("svg_import_error")
            )
        }
    }
}

@Composable
fun FigmaTabContent(
    state: StudioUiState,
    onImportRaw: (String) -> Int,
    onFetchUrl: (String) -> Unit,
    onRunPlugin: (InstalledPlugin) -> Unit,
    onRemovePlugin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var pasteText by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    var exportedPkg by remember { mutableStateOf<FigmaBridge.PluginPackage?>(null) }

    LazyColumn(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("FIGMA & SVG VECTOR IMPORT", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(
                value = pasteText,
                onValueChange = { pasteText = it },
                label = { Text("Paste Figma JSON or <svg>...</svg>") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("figma_paste_input")
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { if (onImportRaw(pasteText) > 0) pasteText = "" },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("figma_import_button")
                ) { Text("Import Vectors") }
                OutlinedButton(
                    onClick = { exportedPkg = FigmaBridge.exportFigmaPluginPackage(state.nodes, state.artboard, state.tokens) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("figma_export_button")
                ) { Text("Export Plugin") }
            }
        }

        item {
            Text("GITHUB / FIGMA PLUGIN URL BRIDGE", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    placeholder = { Text("https://github.com/... or raw SVG/JSON") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { if (urlInput.isNotBlank()) onFetchUrl(urlInput) },
                    enabled = !state.isFetchingPlugin,
                    modifier = Modifier.height(52.dp)
                ) {
                    if (state.isFetchingPlugin) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("Fetch")
                }
            }
        }

        items(state.installedPlugins, key = { it.id }) { plugin ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(plugin.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(plugin.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onRunPlugin(plugin) }) { Icon(Icons.Rounded.PlayArrow, contentDescription = "Run plugin") }
                    IconButton(onClick = { onRemovePlugin(plugin.id) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove plugin") }
                }
            }
        }
    }

    exportedPkg?.let { pkg ->
        AlertDialog(
            onDismissRequest = { exportedPkg = null },
            title = { Text("Figma Plugin Package") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("manifest.json + code.ts (${state.nodes.size} nodes)", fontSize = 12.sp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(10.dp)
                    ) {
                        Text(pkg.codeTs, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "// manifest.json\n${pkg.manifestJson}\n\n// code.ts\n${pkg.codeTs}")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Figma Plugin"))
                }) { Text("Share") }
            },
            dismissButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(pkg.codeTs))
                    exportedPkg = null
                }) { Text("Copy code.ts") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MotionTabContent(
    state: StudioUiState,
    onSetMotionParams: (Long?, Int?, Boolean?, Boolean?) -> Unit,
    onSetMotionLoop: (Boolean) -> Unit,
    onAddKeyframe: (KeyframeProperty?, EasingType) -> Unit,
    onApplyKineticPreset: (MotionEngine.KineticPresetId) -> Unit,
    onApplyBreathingSpring: () -> Unit,
    onToggleEffectAtom: (MotionAtomType) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedEasing by remember { mutableStateOf(EasingType.EXPO_OUT) }
    var codePreviewTitle by remember { mutableStateOf<String?>(null) }
    var codePreviewBody by remember { mutableStateOf("") }

    LazyColumn(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("TIMELINE ENGINE & TEMPO", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1200L to "1.2s", 2400L to "2.4s", 4000L to "4.0s", 6000L to "6.0s").forEach { (ms, lbl) ->
                    FilterChip(
                        selected = state.motion.durationMs == ms,
                        onClick = { onSetMotionParams(ms, null, null, null) },
                        label = { Text(lbl) }
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Beat Snap (${state.motion.bpm} BPM)", fontSize = 13.sp)
                Switch(checked = state.motion.beatSnap, onCheckedChange = { onSetMotionParams(null, null, it, null) })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Cut-on-Motion (12fps Stepped)", fontSize = 13.sp)
                Switch(checked = state.motion.cutOnMotion, onCheckedChange = { onSetMotionParams(null, null, null, it) })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Loop timeline", fontSize = 13.sp)
                Switch(
                    checked = state.motion.loop,
                    onCheckedChange = onSetMotionLoop,
                    modifier = Modifier.testTag("motion_loop")
                )
            }
        }

        item {
            Text("EASING & KEYFRAMES (${(state.motion.currentTimeMs / 100f).roundToInt() / 10f}s)", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                EasingType.entries.forEach { e ->
                    FilterChip(selected = selectedEasing == e, onClick = { selectedEasing = e }, label = { Text(e.label, fontSize = 11.sp) })
                }
            }
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                KeyframeProperty.entries.forEach { prop ->
                    OutlinedButton(onClick = { onAddKeyframe(prop, selectedEasing) }, modifier = Modifier.height(48.dp)) {
                        Text("+ ${prop.name}", fontSize = 11.sp)
                    }
                }
            }
        }

        item {
            Text("KINETIC PRESETS & MOTION ATOMS", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MotionEngine.KineticPresetId.entries.forEach { preset ->
                    Button(onClick = { onApplyKineticPreset(preset) }, modifier = Modifier.height(48.dp)) {
                        Text(preset.label, fontSize = 11.sp)
                    }
                }
                OutlinedButton(onClick = onApplyBreathingSpring, modifier = Modifier.height(48.dp)) {
                    Text("Breathing Spring", fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val selNode = state.nodes.find { it.id == state.selectedIds.firstOrNull() }
                MotionAtomType.entries.forEach { atom ->
                    FilterChip(
                        selected = selNode?.effects?.contains(atom) == true,
                        onClick = { onToggleEffectAtom(atom) },
                        label = { Text(atom.title, fontSize = 11.sp) }
                    )
                }
            }
        }

        item {
            Text("EXPORT RUNTIME CODE", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        codePreviewTitle = "GSAP Timeline Export"
                        codePreviewBody = MotionEngine.exportGsapCode(state.nodes, state.motion.durationMs)
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_gsap_button")
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("GSAP")
                }
                Button(
                    onClick = {
                        codePreviewTitle = "Lottie JSON Export"
                        codePreviewBody = MotionEngine.exportLottieJson(state.nodes, state.artboard, state.motion.durationMs)
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_lottie_button")
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Lottie JSON")
                }
            }
        }
    }

    codePreviewTitle?.let { title ->
        AlertDialog(
            onDismissRequest = { codePreviewTitle = null },
            title = { Text(title) },
            text = {
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    item { Text(codePreviewBody, fontFamily = FontFamily.Monospace, fontSize = 10.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, codePreviewBody)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, title))
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(codePreviewBody))
                    codePreviewTitle = null
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy")
                }
            }
        )
    }
}
