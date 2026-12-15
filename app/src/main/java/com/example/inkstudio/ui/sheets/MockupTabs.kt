package com.example.inkstudio.ui.sheets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.WheelPalette
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.GridMode
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.ui.studio.WebIcons
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.MockupActionButton
import com.example.inkstudio.ui.theme.MockupCard
import com.example.inkstudio.ui.theme.MockupMono
import com.example.inkstudio.ui.theme.MockupPill
import com.example.inkstudio.ui.theme.MockupSection
import com.example.inkstudio.ui.theme.MockupSwitch
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.viewmodel.StudioUiState

/** Shared 27/9.5 mockup page heading. */
@Composable
private fun PageHeading(title: String, subtitle: String) {
    Column {
        Text(
            text = title,
            fontFamily = Jakarta,
            fontSize = 23.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1.35).sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            fontFamily = Jakarta,
            fontSize = 8.6.sp,
            lineHeight = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun CompactSearch(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(11.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(11.dp))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(13.dp)
        )
        Box(modifier = Modifier.weight(1f).padding(start = 7.dp)) {
            if (value.isEmpty()) {
                Text(
                    placeholder,
                    fontFamily = Jakarta,
                    fontSize = 8.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = Jakarta,
                    fontSize = 8.5.sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().testTag(tag)
            )
        }
    }
}

/* ------------------------------------------------------------------ import */

@Composable
fun MockupImportTab(
    state: StudioUiState,
    onOpenImages: () -> Unit,
    onOpenPlugins: () -> Unit,
    onImportDocument: (String) -> Unit
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { onImportDocument(it.toString()) }
    }
    LazyColumn(
        modifier = Modifier.heightIn(max = 490.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item {
            PageHeading(
                title = "Bring a file in.",
                subtitle = "JSON, SVG, PDF, AI or PSD. It lands on this board."
            )
        }

        item {
            // Mockup .drop zone, 156 dp, with the real Android picker behind it.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(Color(0xFFA78BFA).copy(alpha = 0.07f), RoundedCornerShape(18.dp))
                    .border(1.5.dp, Color(0xFFA78BFA), RoundedCornerShape(18.dp))
                    .clickable { picker.launch(DOCUMENT_MIME_TYPES) }
                    .testTag("import_document_picker"),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(Color(0xFFA78BFA), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.UploadFile,
                        contentDescription = null,
                        tint = Color(0xFF190D2E),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "Drop a file here",
                    fontFamily = Jakarta,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFA78BFA),
                    modifier = Modifier.padding(top = 7.dp)
                )
                Text(
                    text = "or choose from your device",
                    fontFamily = Jakarta,
                    fontSize = 8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
                MockupPill(
                    label = "Upload file",
                    selected = false,
                    onClick = { picker.launch(DOCUMENT_MIME_TYPES) },
                    height = 28.dp,
                    fontSize = 8.sp,
                    mono = false,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }
        }

        item {
            // import.html: code block + purple Map button. The block lists the accepted fields.
            MockupSection(title = "Or paste", detail = "JSON / SVG")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp)
                    .background(MaterialTheme.colorScheme.background, RoundedCornerShape(11.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(11.dp))
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text("// target: active board · layers kept editable", fontFamily = Mono, fontSize = 6.2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("{", fontFamily = Mono, fontSize = 6.4.sp, color = Color(0xFFA78BFA))
                Text("  \"file\": \"*.json | *.svg | *.pdf | *.ai | *.psd\",", fontFamily = Mono, fontSize = 6.4.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("  \"into\": \"${state.artboard.name}\"", fontFamily = Mono, fontSize = 6.4.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("}", fontFamily = Mono, fontSize = 6.4.sp, color = Color(0xFFA78BFA))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .height(35.dp)
                    .background(Color(0xFFA78BFA), RoundedCornerShape(10.dp))
                    .clickable { picker.launch(DOCUMENT_MIME_TYPES) }
                    .testTag("import_map_button"),
                contentAlignment = Alignment.Center
            ) {
                Text("Map JSON / SVG to Board", fontFamily = Jakarta, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF190D2E))
            }
        }

        item {
            MockupSection(title = "Supported", detail = "PDF · AI · PSD · SVG · JSON")
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf("JSON", "SVG", "PDF", "AI", "PSD").forEach { label ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(10.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.FileOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(12.dp)
                        )
                        MockupMono(
                            text = label,
                            size = 5.8.sp,
                            tracking = 0.5.sp,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }
            }
        }

        state.lastImportReport?.let { report ->
            item { ImportReportCard(report) }
        }

        item {
            MockupSection(title = "Or map directly", detail = "JSON / SVG")
            ImportLinkRow(
                icon = Icons.Rounded.Image,
                title = "Photo or SVG file",
                subtitle = "Android photo picker and SVG file picker. SVG paths stay editable.",
                action = "Images",
                onClick = onOpenImages,
                tag = "import_open_images"
            )
            Spacer(Modifier.height(7.dp))
            ImportLinkRow(
                icon = Icons.Rounded.Code,
                title = "JSON or SVG source",
                subtitle = "Paste Figma JSON, SVG markup or a GitHub plug-in URL.",
                action = "Plug-ins",
                onClick = onOpenPlugins,
                tag = "import_open_plugins"
            )
        }

        item {
            MockupMono(
                text = "STAYS ON THIS DEVICE · ${state.nodes.count { it.imageUri != null }} IMAGE LAYERS",
                size = 6.2.sp,
                tracking = 0.8.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun ImportLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    action: String,
    onClick: () -> Unit,
    tag: String
) {
    MockupCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    fontFamily = Jakarta,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    subtitle,
                    fontFamily = Jakarta,
                    fontSize = 7.2.sp,
                    lineHeight = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            MockupPill(
                label = action,
                selected = false,
                onClick = onClick,
                height = 28.dp,
                fontSize = 7.sp,
                mono = false,
                modifier = Modifier.testTag(tag)
            )
        }
    }
}

/* ---------------------------------------------------------------- settings */

@Composable
fun MockupSettingsTab(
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
        modifier = Modifier.heightIn(max = 500.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            // Mockup .seg theme control
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(9.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(9.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf(true to "Dark", false to "Light").forEach { (dark, label) ->
                    val on = state.themeDark == dark
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(
                                if (on) MaterialTheme.colorScheme.primary else Color.Transparent,
                                RoundedCornerShape(7.dp)
                            )
                            .clickable { if (!on) onToggleTheme() }
                            .testTag(if (dark) "settings_theme" else "settings_theme_light"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (dark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                contentDescription = null,
                                tint = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                label,
                                fontFamily = Jakarta,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            MockupSection(title = "Wheels", detail = "PALETTE")
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WheelPalette.entries.forEach { palette ->
                    val on = state.wheelPalette == palette
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                            .border(
                                if (on) 1.5.dp else 1.dp,
                                if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSetWheelPalette(palette) }
                            .padding(horizontal = 8.dp)
                            .testTag("settings_wheel_${palette.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(
                                    brush = if (palette == WheelPalette.GOO) {
                                        Brush.radialGradient(
                                            listOf(Color(0xFFFFC4C8), Color(0xFFF6B3D4), Color(0xFFC98FE0), Color(0xFF638BFF))
                                        )
                                    } else {
                                        Brush.radialGradient(
                                            listOf(Color(0xFFFFF2B0), Color(0xFFFF8A3D), Color(0xFFFB4F8F), Color(0xFF3A2A55))
                                        )
                                    },
                                    shape = CircleShape
                                )
                        )
                        Column(modifier = Modifier.padding(start = 7.dp)) {
                            Text(
                                if (palette == WheelPalette.GOO) "Goo" else "Thermal",
                                fontFamily = Jakarta,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            MockupMono(
                                text = if (palette == WheelPalette.GOO) "PINK TO VIOLET" else "FLIR RAMP",
                                size = 5.sp,
                                tracking = 0.3.sp
                            )
                        }
                    }
                }
            }
        }

        item {
            MockupSection(title = "Grid", detail = "BOARD")
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GridMode.entries.forEach { mode ->
                    MockupPill(
                        label = mode.label,
                        selected = state.gridMode == mode,
                        onClick = { onSetGridMode(mode) },
                        height = 26.dp,
                        fontSize = 6.4.sp,
                        modifier = Modifier.weight(1f),
                        testTag = "settings_grid_${mode.name.lowercase()}"
                    )
                }
            }
            val gridLine = MaterialTheme.colorScheme.outline
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .padding(top = 7.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(9.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(9.dp))
                    .padding(horizontal = 7.dp),
                contentAlignment = Alignment.BottomEnd
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 8.dp.toPx()
                    when (state.gridMode) {
                        GridMode.DOTS -> {
                            var x = step
                            while (x < size.width) {
                                var y = step
                                while (y < size.height) {
                                    drawCircle(gridLine, radius = 0.7.dp.toPx(), center = Offset(x, y))
                                    y += step
                                }
                                x += step
                            }
                        }
                        GridMode.LINES -> {
                            var x = step
                            while (x < size.width) {
                                drawLine(gridLine, Offset(x, 0f), Offset(x, size.height), 1f)
                                x += step
                            }
                            var y = step
                            while (y < size.height) {
                                drawLine(gridLine, Offset(0f, y), Offset(size.width, y), 1f)
                                y += step
                            }
                        }
                        GridMode.ISOMETRIC -> {
                            val gap = 9.dp.toPx()
                            var x = -size.height
                            while (x < size.width) {
                                drawLine(gridLine, Offset(x, size.height), Offset(x + size.height, 0f), 1f)
                                x += gap
                            }
                        }
                        GridMode.NONE -> Unit
                    }
                }
                MockupMono(
                    text = "8 PX",
                    size = 5.sp,
                    tracking = 0.5.sp,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }

        item {
            MockupSection(title = "Snap", detail = "3 RULES")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(13.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(13.dp))
                    .padding(horizontal = 10.dp)
            ) {
                SettingsRow("Snap to grid", state.snapToGrid, onSetSnapGrid, "settings_snap_grid")
                SettingsRow("Snap to pixel", state.snapToPixel, onSetSnapPixel, "settings_snap_pixel")
                SettingsRow("Smart guides", state.smartGuidesEnabled, onSetSmartGuides, "settings_smart_guides")
                SettingsRow("Timeline pocket", state.showTimelinePocket, { onToggleTimeline() }, "settings_timeline")
            }
        }

        item {
            MockupSection(title = "Shortcuts", detail = "GESTURES")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(13.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(13.dp))
                    .padding(horizontal = 10.dp)
            ) {
                SettingsInfoRow("Drop block", "Tap card")
                SettingsInfoRow("Edit in Bench", "Long press")
                SettingsInfoRow("Undo / Redo", "${if (state.canUndo) "Ready" else "Empty"} / ${if (state.canRedo) "Ready" else "Empty"}")
                SettingsInfoRow("Motion sheet", "Motion tab")
            }
        }
        item {
            MockupSection(title = "About", detail = "INK STUDIO")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(13.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(13.dp))
                    .padding(horizontal = 10.dp)
            ) {
                SettingsInfoRow("Boards", "${state.artboards.size} open")
                SettingsInfoRow("Layers on board", "${state.nodes.size}")
                SettingsInfoRow("Storage", "On this device")
            }
        }
    }
}

@Composable
private fun SettingsInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().height(34.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontFamily = Jakarta, fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = Mono, fontSize = 7.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SettingsRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontFamily = Jakarta,
            fontSize = 8.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        MockupSwitch(checked = checked, onCheckedChange = onChange)
    }
}

/* ------------------------------------------------------------------ states */

@Composable
fun MockupStatesTab(
    state: StudioUiState,
    onOpenShapes: () -> Unit,
    onOpenLayers: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenShare: () -> Unit
) {
    val boardNodes = state.nodes.count { (it.artboardId.ifBlank { state.artboard.id }) == state.artboard.id }
    LazyColumn(
        modifier = Modifier.heightIn(max = 490.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            PageHeading(
                title = "Four states, one voice.",
                subtitle = "Every panel uses these. Same frame, same copy, same weight."
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StateCard(
                    modifier = Modifier.weight(1f),
                    tag = "state_empty",
                    label = "EMPTY",
                    icon = if (boardNodes == 0) Icons.Rounded.Add else Icons.Rounded.Check,
                    title = if (boardNodes == 0) "No layers yet" else "$boardNodes layers",
                    body = if (boardNodes == 0) "Draw a shape or drop a block to start the board."
                    else "The active board has real content.",
                    action = if (boardNodes == 0) "Draw a shape" else "Open shapes",
                    primary = true,
                    onAction = onOpenShapes,
                    actionTag = "state_empty_action"
                )
                StateCard(
                    modifier = Modifier.weight(1f),
                    tag = "state_saved",
                    label = "SAVED",
                    icon = Icons.Rounded.Check,
                    title = "Autosave is on",
                    body = "Project writes 250 ms after a change. ${state.nodes.size} layers in the scene.",
                    action = "Open layers",
                    primary = false,
                    onAction = onOpenLayers,
                    actionTag = "state_saved_action"
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StateCard(
                    modifier = Modifier.weight(1f),
                    tag = "state_local",
                    label = "OFFLINE",
                    icon = Icons.Rounded.CloudOff,
                    title = "Changes stay here",
                    body = "Native has no cloud read. Autosave and export work without a network.",
                    action = "Open share",
                    primary = false,
                    onAction = onOpenShare,
                    actionTag = "state_local_action"
                )
                StateCard(
                    modifier = Modifier.weight(1f),
                    tag = "state_error",
                    label = "ERROR",
                    icon = Icons.Rounded.ErrorOutline,
                    title = if (state.svgError == null) "No import error" else "An import needs attention",
                    body = state.svgError ?: "The last SVG import completed cleanly.",
                    action = "Open plug-ins",
                    primary = false,
                    onAction = onOpenPlugins,
                    actionTag = "state_error_action"
                )
            }
        }
        item {
            MockupMono(
                text = "COPY: SHORT TITLE, ONE LINE OF HELP. NEVER BLAME THE PERSON.",
                size = 5.8.sp,
                tracking = 0.4.sp,
                maxLines = 2,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun StateCard(
    modifier: Modifier = Modifier,
    tag: String,
    label: String,
    icon: ImageVector,
    title: String,
    body: String,
    action: String,
    primary: Boolean,
    onAction: () -> Unit,
    actionTag: String
) {
    Column(
        modifier = modifier
            .height(208.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(13.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(13.dp))
            .padding(8.dp)
            .testTag(tag)
    ) {
        MockupMono(text = label, size = 5.2.sp, tracking = 0.9.sp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .padding(top = 6.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), RoundedCornerShape(9.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (label == "ERROR") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            text = title,
            fontFamily = Jakarta,
            fontSize = 8.8.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 7.dp)
        )
        Text(
            text = body,
            fontFamily = Jakarta,
            fontSize = 6.8.sp,
            lineHeight = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 3.dp)
        )
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .background(
                    if (primary) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceVariant,
                    RoundedCornerShape(7.dp)
                )
                .clickable(onClick = onAction)
                .testTag(actionTag),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = action,
                fontFamily = Jakarta,
                fontSize = 6.6.sp,
                fontWeight = FontWeight.Bold,
                color = if (primary) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}

/* ------------------------------------------------------------------- icons */

@Composable
fun MockupIconsTab(
    onInsertIcon: (String, List<PathAnchor>) -> Unit
) {
    val context = LocalContext.current
    val entries = remember { WebIcons.entries(context) }
    val filtered = entries
    val groups = filtered.groupBy { it.category }.toList()

    LazyColumn(
        modifier = Modifier.heightIn(max = 520.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            // icons.html: one small lead line, then the grouped 4-column grid.
            Text(
                text = "${entries.size} monoline marks on a 24 grid. Tap one to drop it as a real vector path you can pull.",
                fontFamily = Jakarta,
                fontSize = 8.6.sp,
                lineHeight = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("icons_lead")
            )
        }
        groups.forEach { (category, icons) ->
            item(key = "sec-$category") {
                MockupSection(
                    title = category,
                    detail = "${icons.size}",
                    topPadding = 0.dp,
                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                )
            }
            items(icons.chunked(4), key = { row -> row.joinToString { it.id } }) { rowIcons ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rowIcons.forEach { icon ->
                        val vector = remember(icon.id) { WebIcons.vector(context, icon.id) }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp)
                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(11.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(11.dp))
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
                                .padding(horizontal = 4.dp, vertical = 5.dp)
                                .testTag("icon_row_${icon.id}"),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (vector != null) {
                                Icon(
                                    vector,
                                    contentDescription = icon.name,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    icon.name.take(2),
                                    fontFamily = Jakarta,
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = icon.name,
                                fontFamily = Jakarta,
                                fontSize = 6.2.sp,
                                lineHeight = 7.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                    }
                    repeat(4 - rowIcons.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
