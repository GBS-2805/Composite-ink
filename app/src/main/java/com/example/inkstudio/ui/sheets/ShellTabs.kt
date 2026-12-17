package com.example.inkstudio.ui.sheets

import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.BoardLink
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.data.MotionSnapshot
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.data.WheelPalette
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.GridMode
import com.example.inkstudio.model.NodeType

import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.ui.studio.WebIcons
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import kotlin.math.roundToInt

internal val DOCUMENT_MIME_TYPES = arrayOf(
    "application/pdf",
    "application/postscript",
    "application/illustrator",
    "image/vnd.adobe.photoshop",
    "image/x-photoshop",
    "application/octet-stream",
    "*/*"
)

private val SHELL_SWATCHES = listOf(
    "#F59E0B", "#2563EB", "#E2B6F6", "#10B981", "#8B5CF6", "#F4EFE6", "#18181B", "#EF4444"
)

@Composable
private fun ShellHeader(kicker: String, title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        com.example.inkstudio.ui.theme.MockupMono(
            text = kicker,
            size = 6.4.sp,
            tracking = 1.1.sp,
            weight = FontWeight.Bold
        )
        Text(
            title,
            fontFamily = com.example.inkstudio.ui.theme.Jakarta,
            fontSize = 22.sp,
            lineHeight = 23.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1.2).sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            subtitle,
            fontFamily = com.example.inkstudio.ui.theme.Jakarta,
            fontSize = 8.4.sp,
            lineHeight = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ShellSection(title: String, detail: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        com.example.inkstudio.ui.theme.MockupMono(
            text = title,
            size = 6.5.sp,
            tracking = 1.1.sp,
            weight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        com.example.inkstudio.ui.theme.MockupMono(
            text = detail,
            size = 6.sp,
            tracking = 0.6.sp
        )
    }
}

@Composable
private fun LinkRow(title: String, subtitle: String, button: String, onClick: () -> Unit, tag: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(13.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(13.dp))
            .padding(9.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                fontFamily = com.example.inkstudio.ui.theme.Jakarta,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 9.5.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                subtitle,
                fontFamily = com.example.inkstudio.ui.theme.Jakarta,
                fontSize = 7.2.sp,
                lineHeight = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        com.example.inkstudio.ui.theme.MockupPill(
            label = button,
            selected = false,
            onClick = onClick,
            height = 28.dp,
            fontSize = 7.sp,
            mono = false,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
fun ImportReportCard(report: com.example.inkstudio.engine.imports.ImportReport) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (report.error != null) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        modifier = Modifier.fillMaxWidth().testTag("import_report_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                report.headline,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (report.error != null) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag(if (report.error != null) "import_report_error" else "import_report")
            )
            report.notes.forEach { note ->
                Text(
                    "• $note",
                    fontSize = 10.sp,
                    color = if (report.error != null) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Import is a hub: the real photo/SVG pickers stay in Images and the JSON/SVG mapper stays in Plug-ins. */
@Composable
fun ImportTabContent(
    state: StudioUiState,
    onOpenImages: () -> Unit,
    onOpenPlugins: () -> Unit,
    onImportDocument: (String) -> Unit
) {
    val images = state.nodes.count { it.type == NodeType.IMAGE }
    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { onImportDocument(it.toString()) }
    }
    LazyColumn(
        modifier = Modifier.heightIn(max = 480.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ShellHeader(
                kicker = "IMPORT",
                title = "Bring a file in.",
                subtitle = "Photos, SVG vectors, PDF attachments and JSON layers land on the active board."
            )
        }
        item {
            ShellSection("DOCUMENTS", "PDF · AI · PSD")
            Button(
                onClick = {
                    documentPicker.launch(DOCUMENT_MIME_TYPES)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("import_document_picker")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("Choose PDF, AI or PSD")
            }
            Text(
                "PSD layers open as grouped image nodes with opacity, blend mode and visibility. " +
                    "PDF-compatible AI opens as editable vector paths and artboards. PDF page 1 vectors open as editable paths on a new artboard; a PDF with no extractable vectors falls back to a flat page-1 image.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        state.lastImportReport?.let { report ->
            item { ImportReportCard(report) }
        }
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${state.artboard.name} · ${state.artboard.width.toInt()} × ${state.artboard.height.toInt()}", fontWeight = FontWeight.SemiBold)
                    Text("$images image layer${if (images == 1) "" else "s"} on other boards can be picked from Images.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            ShellSection("NATIVE IMPORT", "TWO SCREENS")
            LinkRow(
                title = "Photo or SVG file",
                subtitle = "Android photo picker and SVG file picker. SVG paths stay editable.",
                button = "Images",
                onClick = onOpenImages,
                tag = "import_open_images"
            )
        }
        item {
            LinkRow(
                title = "JSON or SVG source",
                subtitle = "Paste Figma JSON, SVG markup or a GitHub plug-in URL.",
                button = "Plug-ins",
                onClick = onOpenPlugins,
                tag = "import_open_plugins"
            )
        }
        item {
            Text(
                "Import does not duplicate the pickers. The Images tab owns device files; the Plug-ins tab owns pasted vectors.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorsTabContent(
    state: StudioUiState,
    onApplyTokens: (DesignTokens) -> Unit,
    onOpenKits: () -> Unit,
    onOpenInspector: () -> Unit,
    onOpenBench: () -> Unit
) {
    val selected = state.nodes.firstOrNull { it.id == state.selectedIds.firstOrNull() }
    val tokenRows = listOf(
        "Primary" to state.tokens.primaryHex,
        "Accent" to state.tokens.accentHex,
        "Surface" to state.tokens.surfaceHex,
        "Ink" to state.tokens.inkHex,
        "Muted" to state.tokens.mutedHex
    )
    LazyColumn(
        modifier = Modifier.heightIn(max = 480.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ShellHeader(
                kicker = "COLORS",
                title = "One palette, every layer.",
                subtitle = "Board tokens, selected ink and the controls that already edit them."
            )
        }
        item {
            ShellSection("COLOR SYSTEMS", state.tokens.name.uppercase())
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                KitsRepository.COLOR_SYSTEMS.forEach { system ->
                    FilterChip(
                        selected = state.tokens.name == system.name,
                        onClick = { onApplyTokens(system) },
                        label = { Text(system.name, fontSize = 11.sp) }
                    )
                }
            }
        }
        item {
            ShellSection("BOARD TOKENS", "5")
            tokenRows.forEach { (label, hex) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(28.dp).clip(CircleShape).background(parseHexColor(hex, Color.Gray)))
                    Text(label, modifier = Modifier.weight(1f), fontSize = 12.sp)
                    Text(hex.uppercase(), fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            ShellSection("SELECTED LAYER", if (selected == null) "NONE" else selected.name.uppercase())
            if (selected != null) {
                val fill = selected.fill.solidHex
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(parseHexColor(fill, Color.Gray)))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fill ${fill.uppercase()}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("Stroke ${selected.strokeHex.uppercase()} · ${selected.strokeWidth.roundToInt()} px", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                Text("Select a layer to see its fill and stroke.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onOpenInspector, modifier = Modifier.weight(1f).height(48.dp).testTag("colors_open_inspector")) {
                    Text("Edit in Inspector", fontSize = 11.sp)
                }
                OutlinedButton(onClick = onOpenKits, modifier = Modifier.weight(1f).height(48.dp).testTag("colors_open_kits")) {
                    Text("Open Kits", fontSize = 11.sp)
                }
            }
        }
        item {
            OutlinedButton(onClick = onOpenBench, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("colors_open_bench")) {
                Text("Edit block colors in Bench", fontSize = 11.sp)
            }
            Text(
                "Fill, stroke and gradient live in Inspector; palette systems live in Kits; block color knobs live in Bench. This tab links to them.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StylesTabContent(
    state: StudioUiState,
    onApplyTokens: (DesignTokens) -> Unit,
    onSaveStyleSet: (String) -> Unit,
    onApplyStyleSet: (String) -> Unit,
    onDeleteStyleSet: (String) -> Unit,
    onOpenKits: () -> Unit,
    onOpenInspector: () -> Unit,
    onAnnounce: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var styleName by remember { mutableStateOf("") }
    val selectedBlock = state.nodes.firstOrNull { it.id in state.selectedIds && it.blockStyle != null }
    val textStyles = state.nodes
        .filter { it.type == NodeType.TEXT && !it.text.isNullOrBlank() }
        .map { Triple(it.fontFamily, it.fontSize, it.fontWeight) }
        .distinct()
    val gradient = state.nodes.firstNotNullOfOrNull { it.fill.gradient }
    val stopColors = gradient?.stops?.map { parseHexColor(it.colorHex, Color.Gray) }
        ?: listOf(parseHexColor(state.tokens.primaryHex, Color.Gray), parseHexColor(state.tokens.accentHex, Color.Gray))

    LazyColumn(
        modifier = Modifier.heightIn(max = 480.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ShellHeader(
                kicker = "STYLES",
                title = state.tokens.name,
                subtitle = "${state.nodes.count { it.type == NodeType.TEXT }} text layers · ${textStyles.size} type steps · real board tokens."
            )
        }
        item {
            ShellSection("COLOR", "5 TOKENS")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(state.tokens.primaryHex, state.tokens.accentHex, state.tokens.surfaceHex, state.tokens.inkHex, state.tokens.mutedHex).forEach { hex ->
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(9.dp)).background(parseHexColor(hex, Color.Gray)))
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Primary ${state.tokens.primaryHex.uppercase()} · Accent ${state.tokens.accentHex.uppercase()}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            ShellSection("GRADIENT", if (gradient == null) "TOKEN FALLBACK" else "${gradient.angle.roundToInt()}°")
            Box(
                Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(stopColors))
            )
            Text(
                gradient?.stops?.joinToString("  ") { "${(it.offset * 100).roundToInt()}% ${it.colorHex.uppercase()}" }
                    ?: "Built from Primary and Accent",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            ShellSection("TYPE", "FROM REAL LAYERS")
            if (textStyles.isEmpty()) {
                Text("No text layers on this board.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                textStyles.forEach { (family, size, weight) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(family ?: "Sans", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("${size.roundToInt()} / $weight", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = {
                    val css = ":root {\n" + listOf(
                        "primary" to state.tokens.primaryHex,
                        "accent" to state.tokens.accentHex,
                        "surface" to state.tokens.surfaceHex,
                        "ink" to state.tokens.inkHex,
                        "muted" to state.tokens.mutedHex
                    ).joinToString("\n") { "  --${it.first}: ${it.second};" } + "\n}"
                    clipboard.setText(AnnotatedString(css))
                    onAnnounce("Style tokens copied")
                }, modifier = Modifier.weight(1f).height(48.dp).testTag("styles_copy_tokens")) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(5.dp))
                    Text("Copy tokens", fontSize = 11.sp)
                }
                Button(onClick = { onApplyTokens(state.tokens) }, modifier = Modifier.weight(1f).height(48.dp).testTag("styles_apply_tokens")) {
                    Text("Apply tokens", fontSize = 11.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onOpenKits, modifier = Modifier.weight(1f).height(48.dp).testTag("styles_open_kits")) { Text("Kits palettes", fontSize = 11.sp) }
                OutlinedButton(onClick = onOpenInspector, modifier = Modifier.weight(1f).height(48.dp).testTag("styles_open_inspector")) { Text("Inspector type", fontSize = 11.sp) }
            }
        }
        item {
            ShellSection("SAVED STYLE SETS", "${state.styleSets.size} SETS")
            Text(
                if (selectedBlock == null) {
                    "No component block selected. Save the board tokens, or select a block to save its full style."
                } else {
                    "${selectedBlock.name} will be saved with the board tokens. Apply the set to another block later."
                },
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = styleName,
                onValueChange = { styleName = it.take(48) },
                placeholder = { Text(selectedBlock?.blockStyle?.title ?: state.tokens.name) },
                label = { Text("Style set name", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("styles_set_name")
            )
            Button(
                onClick = {
                    if (styleName.isNotBlank()) {
                        onSaveStyleSet(styleName)
                        styleName = ""
                    }
                },
                enabled = styleName.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("styles_save_set")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.size(5.dp))
                Text(if (selectedBlock == null) "Save board tokens" else "Save block style", fontSize = 11.sp)
            }
        }
        items(state.styleSets, key = { it.id }) { set ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth().testTag("styles_set_${set.id}")
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(set.name, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        Text(
                            if (set.blockStyle == null) "Board tokens" else "Block + board tokens",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { onApplyStyleSet(set.id) },
                        modifier = Modifier.height(48.dp).testTag("styles_apply_set_${set.id}")
                    ) { Text("Apply", fontSize = 10.sp) }
                    TextButton(
                        onClick = { onDeleteStyleSet(set.id) },
                        modifier = Modifier.height(48.dp).testTag("styles_delete_set_${set.id}")
                    ) { Text("Delete", fontSize = 10.sp) }
                }
            }
        }
    }
}

@Composable
fun IconsTabContent(
    onInsertIcon: (String, List<PathAnchor>) -> Unit
) {
    val context = LocalContext.current
    val entries = remember { WebIcons.entries(context) }
    val categories = remember(entries) { listOf("All") + entries.map { it.category }.distinct() }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    val filtered = entries.filter { icon ->
        (category == "All" || icon.category == category) &&
            (query.isBlank() || icon.name.contains(query.trim(), ignoreCase = true))
    }

    LazyColumn(
        modifier = Modifier.heightIn(max = 490.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            ShellHeader(
                kicker = "ICONS",
                title = "${entries.size} monoline marks.",
                subtitle = "Search the same 24-grid marks as the web and drop one as an editable path."
            )
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search icons") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.fillMaxWidth().testTag("icons_search")
            )
        }
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                categories.forEach { c ->
                    FilterChip(
                        selected = category == c,
                        onClick = { category = c },
                        label = { Text(c, fontSize = 10.sp) }
                    )
                }
            }
        }
        item {
            Text("${filtered.size} shown · tap to add", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(filtered, key = { it.id }) { icon ->
            val vector = remember(icon.id) { WebIcons.vector(context, icon.id) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        onInsertIcon(
                            icon.name,
                            icon.anchors.mapIndexed { index, anchor ->
                                PathAnchor(
                                    id = "${icon.id}-$index",
                                    x = anchor.x,
                                    y = anchor.y,
                                    inX = anchor.inX,
                                    inY = anchor.inY,
                                    outX = anchor.outX,
                                    outY = anchor.outY,
                                    mode = when (anchor.mode) {
                                        "smooth" -> AnchorMode.SMOOTH
                                        "symmetric" -> AnchorMode.SYMMETRIC
                                        else -> AnchorMode.CORNER
                                    }
                                )
                            }
                        )
                    }
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("icon_row_${icon.id}"),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                    if (vector != null) {
                        Icon(vector, contentDescription = icon.name, modifier = Modifier.size(22.dp))
                    } else {
                        Text(icon.name.take(2), fontSize = 10.sp)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(icon.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(icon.category, fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Rounded.Add, contentDescription = "Add ${icon.name}", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun ShareTabContent(
    state: StudioUiState,
    onOpenExport: () -> Unit,
    onOpenMotion: () -> Unit,
    onAnnounce: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val summary = "${state.artboard.name} · ${state.artboard.width.toInt()} × ${state.artboard.height.toInt()}\n" +
        "${state.nodes.size} layers · ${state.artboards.size} artboards\n" +
        "Tokens: ${state.tokens.name} · ${state.tokens.primaryHex} / ${state.tokens.accentHex}"
    val boardLink = remember(
        state.nodes, state.artboards, state.activeArtboardId, state.tokens, state.motion
    ) {
        BoardLink.encode(
            ProjectSnapshot(
                nodes = state.nodes,
                artboards = state.artboards,
                activeArtboardId = state.activeArtboardId,
                tokens = state.tokens,
                groups = state.groups,
                motion = MotionSnapshot.from(state.motion)
            )
        )
    }
    LazyColumn(
        modifier = Modifier.heightIn(max = 480.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ShellHeader(
                kicker = "SHARE",
                title = "Send the board.",
                subtitle = "Poster, PNG and SVG share through the native export sheet; the link carries a copy."
            )
        }
        item {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(state.artboard.name, fontWeight = FontWeight.SemiBold)
                    Text("${state.artboard.width.toInt()} × ${state.artboard.height.toInt()} · ${state.nodes.count { (it.artboardId.ifBlank { state.artboard.id }) == state.artboard.id }} layers", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Button(onClick = onOpenExport, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_open_export")) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("Share PNG or SVG")
            }
            OutlinedButton(onClick = onOpenMotion, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_open_motion")) {
                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("Share GSAP or Lottie code")
            }
            OutlinedButton(onClick = {
                clipboard.setText(AnnotatedString(summary))
                onAnnounce("Board summary copied")
            }, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_copy_summary")) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.size(5.dp))
                Text("Copy board summary")
            }
        }
        item {
            ShellSection("WHAT IS REAL", "NATIVE")
            Text("PNG · SVG · ZIP", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            Text("The Export sheet writes files to the app cache and opens the Android share sheet.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text("GSAP · Lottie", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            Text("Motion Studio copies or shares the generated code. No second exporter.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            ShellSection("BOARD LINK", "SHARED COPY")
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                Text(
                    boardLink,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(9.dp)
                )
            }
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(boardLink))
                    onAnnounce("Board link copied")
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_copy_link")
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.size(5.dp))
                Text("Copy board link")
            }
            Text("Open it in this app to make a copy for this phone. Edits made to the copy do not change the original board.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun StatesTabContent(
    state: StudioUiState,
    onOpenShapes: () -> Unit,
    onOpenLayers: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenShare: () -> Unit
) {
    val boardNodes = state.nodes.count { (it.artboardId.ifBlank { state.artboard.id }) == state.artboard.id }
    LazyColumn(
        modifier = Modifier.heightIn(max = 490.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ShellHeader(
                kicker = "STATES",
                title = "Four states, one voice.",
                subtitle = "Board, save, local and error states use real native data."
            )
        }
        item {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth().testTag("state_empty")) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("EMPTY", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = MaterialTheme.colorScheme.primary)
                    Text(if (boardNodes == 0) "No layers yet" else "Board has $boardNodes layers", fontWeight = FontWeight.SemiBold)
                    Text(if (boardNodes == 0) "Draw a shape or drop a block to start." else "The active board has real content.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = onOpenShapes, modifier = Modifier.height(48.dp).testTag("state_empty_action")) { Text(if (boardNodes == 0) "Draw a shape" else "Open Shapes", fontSize = 11.sp) }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth().testTag("state_saved")) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("SAVED", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = MaterialTheme.colorScheme.primary)
                    Text("Autosave is on", fontWeight = FontWeight.SemiBold)
                    Text("project.json writes 250 ms after a change. ${state.nodes.size} layers in the scene.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = onOpenLayers, modifier = Modifier.height(48.dp).testTag("state_saved_action")) { Text("Open Layers", fontSize = 11.sp) }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth().testTag("state_local")) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("LOCAL / OFFLINE", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = MaterialTheme.colorScheme.primary)
                    Text("Changes stay on this device", fontWeight = FontWeight.SemiBold)
                    Text("Native has no cloud read. Autosave and export work without a network.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = onOpenShare, modifier = Modifier.height(48.dp).testTag("state_local_action")) { Text("Open Share", fontSize = 11.sp) }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth().testTag("state_error")) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("ERROR", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = MaterialTheme.colorScheme.primary)
                    Text(if (state.svgError == null) "No import error" else "An import needs attention", fontWeight = FontWeight.SemiBold)
                    Text(state.svgError ?: "The last SVG import completed cleanly.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = onOpenPlugins, modifier = Modifier.height(48.dp).testTag("state_error_action")) { Text("Open Plug-ins", fontSize = 11.sp) }
                }
            }
        }
    }
}

@Composable
fun SettingsTabContent(
    state: StudioUiState,
    onToggleTheme: () -> Unit,
    onSetWheelPalette: (WheelPalette) -> Unit,
    onSetGridMode: (GridMode) -> Unit,
    onSetSnapGrid: (Boolean) -> Unit,
    onSetSnapPixel: (Boolean) -> Unit,
    onSetSmartGuides: (Boolean) -> Unit,
    onToggleTimeline: () -> Unit,
    onOpenMotion: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.heightIn(max = 490.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ShellHeader(
                kicker = "SETTINGS",
                title = "Tune the shell.",
                subtitle = "Theme, canvas grid, snapping and timeline. These are the real native controls."
            )
        }
        item {
            ShellSection("THEME", if (state.themeDark) "DARK" else "LIGHT")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Dark theme", fontSize = 12.sp)
                Switch(checked = state.themeDark, onCheckedChange = { onToggleTheme() }, modifier = Modifier.testTag("settings_theme"))
            }
        }
        item {
            ShellSection("WHEEL PALETTE", state.wheelPalette.name)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WheelPalette.entries.forEach { palette ->
                    FilterChip(
                        selected = state.wheelPalette == palette,
                        onClick = { onSetWheelPalette(palette) },
                        label = {
                            Text(
                                if (palette == WheelPalette.GOO) "Goo · pink / violet" else "Thermal · orange / blue",
                                fontSize = 10.sp
                            )
                        },
                        modifier = Modifier.testTag("settings_wheel_${palette.name.lowercase()}")
                    )
                }
            }
            Text(
                "The left and right corner wheels change together. Thermal is the default; Goo uses the web's pink to violet palette.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            ShellSection("GRID", "BOARD")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GridMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.gridMode == mode,
                        onClick = { onSetGridMode(mode) },
                        label = { Text(mode.label, fontSize = 10.sp) },
                        modifier = Modifier.testTag("settings_grid_${mode.name.lowercase()}")
                    )
                }
            }
        }
        item {
            ShellSection("SNAP", "3 RULES")
            SettingToggle("Snap to grid", state.snapToGrid, onSetSnapGrid, "settings_snap_grid")
            SettingToggle("Snap to pixel", state.snapToPixel, onSetSnapPixel, "settings_snap_pixel")
            SettingToggle("Smart guides", state.smartGuidesEnabled, onSetSmartGuides, "settings_smart_guides")
        }
        item {
            ShellSection("TIMELINE", if (state.showTimelinePocket) "VISIBLE" else "HIDDEN")
            SettingToggle("Timeline pocket", state.showTimelinePocket, { onToggleTimeline() }, "settings_timeline")
            OutlinedButton(onClick = onOpenMotion, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_open_motion")) {
                Text("Open Motion", fontSize = 11.sp)
            }
        }
        item {
            ShellSection("SHORTCUTS", "NATIVE")
            listOf("Undo" to "Undo button", "Redo" to "Redo button", "Duplicate" to "Selection menu", "Deselect" to "Back").forEach { (name, where) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(name, fontSize = 11.sp)
                    Text(where, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit, tag: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp)
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.testTag(tag))
    }
}
