package com.example.inkstudio.ui.explore

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.SavedAssetRules
import com.example.inkstudio.engine.TraceColours
import com.example.inkstudio.engine.TraceMode
import com.example.inkstudio.engine.TraceSettings
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.MockupMono
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Trace sheet (mockups e3 and e9): source preview, Colours / Line art / B&W modes, the
 * controls of each mode, the engine summary line and the "Trace image" button. The trace runs
 * in the view model; its result (before/after, palette, name, Save to Saved) shows here.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TraceSheet(state: StudioUiState, vm: StudioViewModel) {
    val e = state.explore
    val s = e.traceSettings
    val source = state.exploreSources.firstOrNull { it.id == e.traceSourceId }
    val busy = e.traceBusy
    val doc = e.traceDoc
    val paper = explorePaper()
    val preview = rememberLocalBitmap(e.tracePreviewPath)
    val clipboard = LocalClipboardManager.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var copied by remember(doc) { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(copied) {
        if (copied != null) {
            kotlinx.coroutines.delay(2500)
            copied = null
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            // Keep the name field and the Save button above the keyboard.
            .imePadding()
            .testTag("trace_sheet")
    ) {
        ExploreHeader(
            title = "Trace",
            meta = "RASTER → VECTORS",
            backTag = "trace_back",
            onBack = { if (!busy) vm.closeTraceSheet() },
            testTag = "trace_header"
        ) {
            ExploreRoundButton(
                icon = Icons.Rounded.Close,
                desc = "Close trace",
                tag = "trace_close",
                onClick = { if (!busy) vm.closeTraceSheet() }
            )
        }
        // Source preview (mockup e3: 230 dp dark rounded box, image fit inside).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 6.dp)
                .height(220.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0A0A0C))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (preview != null) {
                Image(
                    bitmap = preview,
                    contentDescription = source?.title ?: "Source image",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().testTag("trace_preview")
                )
            } else if (doc != null) {
                VectorPreview(
                    layers = doc.layers,
                    gridW = doc.width,
                    gridH = doc.height,
                    modifier = Modifier.fillMaxSize().testTag("trace_preview_vector")
                )
            } else {
                Text(
                    text = if (busy) "Fetching image…" else "The CC0 image loads here when you trace",
                    fontFamily = Jakarta,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // Drag handle + mode selector.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.width(44.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.outline))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TraceMode.entries.forEach { mode ->
                    val selected = s.mode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                enabled = !busy
                            ) { vm.updateTraceSettings { it.copy(mode = mode) } }
                            .testTag(
                                when (mode) {
                                    TraceMode.COLOURS -> "trace_mode_colours"
                                    TraceMode.LINE_ART -> "trace_mode_lineart"
                                    TraceMode.BW -> "trace_mode_bw"
                                }
                            )
                            .semantics { contentDescription = "Trace mode: ${mode.label}" },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            fontFamily = Jakarta,
                            fontSize = 13.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            when (s.mode) {
                TraceMode.COLOURS -> {
                    // Colours: any count up to 256 with a stepper (mockup e3).
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            TraceLabel("Colours")
                            TraceSub("Any count, up to 256")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StepButton("−", "trace_colors_minus", enabled = !busy && s.colors > 1) {
                                vm.updateTraceSettings { it.copy(colors = (it.colors - 1).coerceIn(1, TraceSettings.MAX_COLORS)) }
                            }
                            Text(
                                text = s.colors.toString(),
                                fontFamily = Mono,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = ExploreAccent,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.width(46.dp).testTag("trace_colors_value")
                            )
                            StepButton("+", "trace_colors_plus", enabled = !busy && s.colors < TraceSettings.MAX_COLORS) {
                                vm.updateTraceSettings { it.copy(colors = (it.colors + 1).coerceIn(1, TraceSettings.MAX_COLORS)) }
                            }
                        }
                    }
                    SliderRow(
                        title = "Remove specks",
                        value = s.speckle.toFloat(),
                        range = 0f..TraceSettings.MAX_SPECKLE.toFloat(),
                        valueText = "${s.speckle} px",
                        tag = "trace_speckle",
                        enabled = !busy
                    ) { v -> vm.updateTraceSettings { it.copy(speckle = v.roundToInt().coerceIn(0, TraceSettings.MAX_SPECKLE)) } }
                    SliderRow(
                        title = "Simplify",
                        value = s.simplifyX100 / 100f,
                        range = 0f..4f,
                        valueText = String.format(Locale.US, "%.1f px", s.simplifyX100 / 100f),
                        tag = "trace_simplify",
                        enabled = !busy
                    ) { v -> vm.updateTraceSettings { it.copy(simplifyX100 = ((v * 10f).roundToInt() * 10).coerceIn(0, TraceSettings.MAX_SIMPLIFY_X100)) } }
                    ToggleRow(
                        title = "Keep sharp corners",
                        sub = "DrPTrace Bezier fit",
                        checked = s.keepCorners,
                        tag = "trace_keep_corners",
                        enabled = !busy
                    ) { on -> vm.updateTraceSettings { it.copy(keepCorners = on) } }
                    ToggleRow(
                        title = "High detail",
                        sub = "1600 px working grid",
                        checked = s.highDetail,
                        tag = "trace_high_detail",
                        enabled = !busy
                    ) { on -> vm.updateTraceSettings { it.copy(highDetail = on) } }
                    ToggleRow(
                        title = "Smooth edges",
                        sub = "Light blur before trace",
                        checked = s.smooth,
                        tag = "trace_smooth",
                        enabled = !busy
                    ) { on -> vm.updateTraceSettings { it.copy(smooth = on) } }
                    TraceSummary("STACKED SHAPES · NO HOLES · VTRACER 1.1 + DRPTRACE")
                }
                TraceMode.LINE_ART -> {
                    SliderRow(
                        title = "Threshold",
                        sub = "Ink below, paper above",
                        value = s.threshold.toFloat(),
                        range = 1f..254f,
                        valueText = s.threshold.toString(),
                        tag = "trace_threshold",
                        enabled = !busy
                    ) { v -> vm.updateTraceSettings { it.copy(threshold = v.roundToInt().coerceIn(1, 254), autoThreshold = false) } }
                    SliderRow(
                        title = "Remove specks",
                        value = s.speckle.toFloat(),
                        range = 0f..TraceSettings.MAX_SPECKLE.toFloat(),
                        valueText = "${s.speckle} px",
                        tag = "trace_speckle",
                        enabled = !busy
                    ) { v -> vm.updateTraceSettings { it.copy(speckle = v.roundToInt().coerceIn(0, TraceSettings.MAX_SPECKLE)) } }
                    SliderRow(
                        title = "Simplify",
                        value = s.simplifyX100 / 100f,
                        range = 0f..4f,
                        valueText = String.format(Locale.US, "%.1f px", s.simplifyX100 / 100f),
                        tag = "trace_simplify",
                        enabled = !busy
                    ) { v -> vm.updateTraceSettings { it.copy(simplifyX100 = ((v * 10f).roundToInt() * 10).coerceIn(0, TraceSettings.MAX_SIMPLIFY_X100)) } }
                    ToggleRow(
                        title = "Keep sharp corners",
                        sub = "DrPTrace Bezier fit",
                        checked = s.keepCorners,
                        tag = "trace_keep_corners",
                        enabled = !busy
                    ) { on -> vm.updateTraceSettings { it.copy(keepCorners = on) } }
                    ToggleRow(
                        title = "High detail",
                        sub = "1600 px working grid",
                        checked = s.highDetail,
                        tag = "trace_high_detail",
                        enabled = !busy
                    ) { on -> vm.updateTraceSettings { it.copy(highDetail = on) } }
                    TraceSummary("CENTRELINE STROKES · ONE COLOUR · VTRACER 1.1 + DRPTRACE")
                }
                TraceMode.BW -> {
                    // B&W (mockup e9): threshold, invert, specks, simplify, corners, high detail.
                    SliderRow(
                        title = "Threshold",
                        sub = "Ink below, paper above",
                        value = s.threshold.toFloat(),
                        range = 1f..254f,
                        valueText = s.threshold.toString(),
                        tag = "trace_threshold",
                        enabled = !busy
                    ) { v -> vm.updateTraceSettings { it.copy(threshold = v.roundToInt().coerceIn(1, 254), autoThreshold = false) } }
                    ToggleRow(
                        title = "Invert ink and paper",
                        sub = "White lines out of black",
                        checked = s.invert,
                        tag = "trace_invert",
                        enabled = !busy
                    ) { on -> vm.updateTraceSettings { it.copy(invert = on) } }
                    SliderRow(
                        title = "Remove specks",
                        value = s.speckle.toFloat(),
                        range = 0f..TraceSettings.MAX_SPECKLE.toFloat(),
                        valueText = "${s.speckle} px",
                        tag = "trace_speckle",
                        enabled = !busy
                    ) { v -> vm.updateTraceSettings { it.copy(speckle = v.roundToInt().coerceIn(0, TraceSettings.MAX_SPECKLE)) } }
                    SliderRow(
                        title = "Simplify",
                        value = s.simplifyX100 / 100f,
                        range = 0f..4f,
                        valueText = String.format(Locale.US, "%.1f px", s.simplifyX100 / 100f),
                        tag = "trace_simplify",
                        enabled = !busy
                    ) { v -> vm.updateTraceSettings { it.copy(simplifyX100 = ((v * 10f).roundToInt() * 10).coerceIn(0, TraceSettings.MAX_SIMPLIFY_X100)) } }
                    ToggleRow(
                        title = "Keep sharp corners",
                        sub = "DrPTrace Bezier fit",
                        checked = s.keepCorners,
                        tag = "trace_keep_corners",
                        enabled = !busy
                    ) { on -> vm.updateTraceSettings { it.copy(keepCorners = on) } }
                    ToggleRow(
                        title = "High detail",
                        sub = "1600 px working grid",
                        checked = s.highDetail,
                        tag = "trace_high_detail",
                        enabled = !busy
                    ) { on -> vm.updateTraceSettings { it.copy(highDetail = on) } }
                    TraceSummary("ONE COLOUR · VECTOR SHAPES · NO WHITE BOX")
                }
            }
            if (busy) {
                Spacer(Modifier.height(10.dp))
                val pct = (e.traceProgress * 100f).roundToInt()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 12.dp)
                        .testTag("trace_progress"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = e.traceProgressLabel.ifBlank { "Tracing" },
                        fontFamily = Jakarta,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text("$pct%", fontFamily = Mono, fontSize = 12.sp, color = ExploreAccent)
                }
            }
            if (e.traceMessage.isNotBlank()) {
                Text(
                    text = e.traceMessage,
                    fontFamily = Jakarta,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ExploreAccent,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp).testTag("trace_message")
                )
            }
            if (doc != null && !busy) {
                Spacer(Modifier.height(14.dp))
                // Before / after side by side: the fetched photo and the traced vector.
                Row(
                    modifier = Modifier.fillMaxWidth().testTag("trace_result"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ResultPane("PHOTO", Modifier.weight(1f)) {
                        if (preview != null) {
                            Image(
                                bitmap = preview,
                                contentDescription = "Source photo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().testTag("trace_result_photo")
                            )
                        } else {
                            Box(Modifier.fillMaxSize().background(paper))
                        }
                    }
                    ResultPane("VECTOR", Modifier.weight(1f)) {
                        VectorPreview(
                            layers = doc.layers,
                            gridW = doc.width,
                            gridH = doc.height,
                            modifier = Modifier.fillMaxSize().testTag("trace_result_vector")
                        )
                    }
                }
                // Palette tokens (tap to copy).
                MockupMono(
                    text = if (copied != null) "COPIED $copied" else "COLOUR TOKENS · TAP TO COPY",
                    size = 8.sp,
                    tracking = 1.1.sp,
                    color = if (copied != null) ExploreAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 14.dp)
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    maxItemsInEachRow = 5
                ) {
                    doc.palette.forEach { hex ->
                        val bg = Color(TraceColours.rgb(hex))
                        val ink = if (TraceColours.luminance(hex) > 0.55f) Color(0xFF141416) else Color.White
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(bg)
                                .clickable {
                                    clipboard.setText(AnnotatedString(hex))
                                    copied = hex
                                    android.widget.Toast.makeText(ctx, "Copied $hex", android.widget.Toast.LENGTH_SHORT).show()
                                }
                                .testTag("trace_token_$hex"),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Text(hex, fontFamily = Mono, fontSize = 6.8.sp, color = ink, modifier = Modifier.padding(start = 5.dp, bottom = 4.dp))
                        }
                    }
                }
                MockupMono(
                    text = e.traceEngineLine.uppercase(),
                    size = 7.5.sp,
                    tracking = 1.0.sp,
                    maxLines = 2,
                    modifier = Modifier.padding(top = 10.dp).testTag("trace_engine_line")
                )
                // Name field for the saved asset.
                MockupMono(text = "NAME", size = 8.sp, tracking = 1.1.sp, modifier = Modifier.padding(top = 12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .heightIn(min = 46.dp)
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = e.traceName,
                        onValueChange = vm::setTraceName,
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = Jakarta, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.fillMaxWidth().testTag("trace_name_field")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (e.traceSavedId == null) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ExploreAccent)
                                .clickable { vm.saveTraceResult() }
                                .testTag("trace_save_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Save to Saved",
                                fontFamily = Jakarta,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ExploreAccentInk
                            )
                        }
                    } else {
                        val saved = SavedAssetRules.find(state.savedAssets, e.traceSavedId)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ExploreAccent)
                                .clickable { if (saved != null) vm.placeSavedAssetOnCanvas(saved.id) }
                                .testTag("trace_add_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Add to canvas",
                                fontFamily = Jakarta,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ExploreAccentInk
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                                .clickable {
                                    vm.setExploreChip("Saved")
                                    vm.closeTraceSheet()
                                }
                                .testTag("trace_view_saved"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "View in Saved",
                                fontFamily = Jakarta,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        // Bottom actions: quick trace (small copy) and full quality trace (1600 px).
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 6.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (busy) ExploreAccent.copy(alpha = 0.55f) else ExploreAccent)
                    .clickable(enabled = !busy) { vm.runExploreTrace() }
                    .testTag("trace_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (busy) "Tracing…" else "Trace image",
                    fontFamily = Jakarta,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ExploreAccentInk
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .clickable(enabled = !busy) { vm.runExploreTrace(fullQuality = true) }
                    .testTag("trace_full_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (busy) "Tracing…" else "Trace full quality",
                    fontFamily = Jakarta,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun ResultPane(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier = modifier) {
        MockupMono(text = label, size = 8.sp, tracking = 1.1.sp, modifier = Modifier.padding(bottom = 4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0A0A0C))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
        ) { content() }
    }
}

@Composable
private fun TraceLabel(text: String) {
    Text(text, fontFamily = Jakarta, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun TraceSub(text: String) {
    Text(text, fontFamily = Jakarta, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 1.dp))
}

@Composable
private fun TraceSummary(text: String) {
    MockupMono(
        text = text,
        size = 8.sp,
        tracking = 1.1.sp,
        modifier = Modifier.padding(top = 16.dp).testTag("trace_summary")
    )
}

@Composable
private fun StepButton(label: String, tag: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 44.dp, minHeight = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag)
            .semantics { contentDescription = if (label == "+") "More colours" else "Fewer colours" },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = Jakarta,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        )
    }
}

@Composable
private fun SliderRow(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    tag: String,
    enabled: Boolean,
    sub: String? = null,
    onChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(0.9f)) {
            TraceLabel(title)
            if (sub != null) TraceSub(sub)
        }
        TraceSlider(
            value = value,
            range = range,
            enabled = enabled,
            onChange = onChange,
            modifier = Modifier.weight(1.1f).testTag(tag)
        )
        Text(
            text = valueText,
            fontFamily = Mono,
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.width(54.dp).testTag(tag + "_value")
        )
    }
}

/** Thin track, round white thumb (mockup e3) instead of the Material slider bar. */
@Composable
private fun TraceSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val span = (range.endInclusive - range.start).takeIf { it > 0f } ?: 1f
    val active = MaterialTheme.colorScheme.onSurface
    val inactive = MaterialTheme.colorScheme.outline
    val thumb = Color.White
    val alpha = if (enabled) 1f else 0.45f
    val inset = with(androidx.compose.ui.platform.LocalDensity.current) { 8.dp.toPx() }
    fun valueAt(x: Float, width: Int): Float {
        val track = width - 2f * inset
        if (track <= 0f) return value
        val f = ((x - inset) / track).coerceIn(0f, 1f)
        return range.start + f * span
    }
    Canvas(
        modifier = modifier
            .height(44.dp)
            .pointerInput(enabled, range) {
                if (enabled) detectTapGestures { off -> onChange(valueAt(off.x, size.width)) }
            }
            .pointerInput(enabled, range) {
                if (enabled) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onChange(valueAt(change.position.x, size.width))
                    }
                }
            }
            .semantics {
                contentDescription = "Slider"
                stateDescription = value.toString()
            }
    ) {
        val cy = size.height / 2f
        val r = 8.dp.toPx()
        val trackH = 3.dp.toPx()
        val f = ((value - range.start) / span).coerceIn(0f, 1f)
        val x = r + (size.width - 2f * r) * f
        val corner = CornerRadius(trackH / 2f, trackH / 2f)
        drawRoundRect(
            color = inactive.copy(alpha = alpha),
            topLeft = Offset(r, cy - trackH / 2f),
            size = Size(size.width - 2f * r, trackH),
            cornerRadius = corner
        )
        drawRoundRect(
            color = active.copy(alpha = alpha),
            topLeft = Offset(r, cy - trackH / 2f),
            size = Size((x - r).coerceAtLeast(0f), trackH),
            cornerRadius = corner
        )
        drawCircle(color = thumb.copy(alpha = alpha), radius = r, center = Offset(x, cy))
    }
}

@Composable
private fun ToggleRow(
    title: String,
    sub: String?,
    checked: Boolean,
    tag: String,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(11.dp))
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = onCheckedChange
            )
            .testTag(tag)
            .semantics { stateDescription = if (checked) "On" else "Off" }
    ) {
        Column(modifier = Modifier.weight(1f)) {
            TraceLabel(title)
            if (sub != null) TraceSub(sub)
        }
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (checked) ExploreAccent else MaterialTheme.colorScheme.outline),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (checked) Color(0xFF141416) else Color.White)
            )
        }
    }
}
