package com.example.inkstudio.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.viewmodel.StudioUiState
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * I4 (one-finger carry-over, mockups/one-finger pick I4): find a control.
 * A static index of the sheet controls, with the path to each one.
 */
internal data class SheetControlEntry(
    val name: String,
    val path: String,
    val tab: SheetTab
)

internal fun sheetControlIndex(state: StudioUiState, node: com.example.inkstudio.model.SceneNode?): List<SheetControlEntry> {
    val out = mutableListOf<SheetControlEntry>()
    fun add(name: String, path: String, tab: SheetTab = SheetTab.INSPECTOR) {
        if (out.none { it.name == name && it.tab == tab }) out.add(SheetControlEntry(name, path, tab))
    }
    if (node != null) {
        if (node.type != NodeType.TEXT && node.type != NodeType.IMAGE) {
            add("Wrap mode", "Edit › Wrap")
            add("Wrap offset", "Edit › Wrap")
        }
        if (node.type == NodeType.IMAGE) {
            add("Crop tool", "Edit › Photo › Crop & adjust")
            add("Straighten", "Edit › Photo › Crop & adjust")
            add("Reset crop", "Edit › Photo › Crop & adjust")
            add("Brightness", "Edit › Photo › Adjust")
            add("Contrast", "Edit › Photo › Adjust")
            add("Saturation", "Edit › Photo › Adjust")
            add("Temperature", "Edit › Photo › Adjust")
            add("Exposure", "Edit › Photo › Adjust")
            add("Reset adjustments", "Edit › Photo › Adjust")
        }
        if (node.type == NodeType.TEXT) {
            add("Outline text", "Edit › Text")
        }
        add("Blur radius", "Edit › Layer effects")
        add("Grain amount", "Edit › Layer effects › Grain")
        add("Grain size", "Edit › Layer effects › Grain")
        add("Texture", "Edit › Layer effects › Texture")
        add("Texture blend", "Edit › Layer effects › Texture")
        add("Texture amount", "Edit › Layer effects › Texture")
        add("Layer opacity", "Edit › Layer effects")
        add("Clear effects", "Edit › Layer effects")
        add("Position and size", "Edit › Layout")
        add("Corner radius", "Edit › Style")
        add("Fill colour", "Edit › Style")
        add("Stroke", "Edit › Style")
    }
    when (state.activeTool) {
        ToolId.LASSO -> {
            add("Lasso mode", "Edit › Tool options › Lasso")
            add("Lasso action", "Edit › Tool options › Lasso")
            add("Lasso tolerance", "Edit › Tool options › Lasso")
            add("Close loop", "Edit › Tool options › Lasso")
        }
        ToolId.BRUSH -> {
            add("Brush width", "Edit › Tool options › Brush")
            add("Brush taper", "Edit › Tool options › Brush")
        }
        ToolId.PENCIL -> add("Pencil width", "Edit › Tool options › Pencil")
        ToolId.MAGIC_WAND, ToolId.BUCKET -> add("Colour tolerance", "Edit › Tool options")
        else -> {}
    }
    add("Layer order", "Layers › Order", SheetTab.LAYERS)
    add("Rename layer", "Layers › Layer", SheetTab.LAYERS)
    add("Style presets", "Styles › Presets", SheetTab.STYLES)
    add("Text style", "Styles › Text", SheetTab.STYLES)
    add("Shapes library", "Library › Shapes", SheetTab.SHAPES)
    add("Motion easing", "Motion › Easing", SheetTab.MOTION)
    add("Motion duration", "Motion › Timing", SheetTab.MOTION)
    add("Frame name", "Library › Frame", SheetTab.FRAME)
    add("Export poster", "More › Export", SheetTab.EXPORT)
    add("Export SVG", "More › Export", SheetTab.EXPORT)
    add("Board background", "Edit › Board", SheetTab.INSPECTOR)
    return out
}

internal fun filterSheetControls(entries: List<SheetControlEntry>, query: String): List<SheetControlEntry> {
    val q = query.trim().lowercase(Locale.US)
    if (q.isEmpty()) return entries
    val tokens = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
    return entries.filter { entry ->
        val hay = (entry.name + " " + entry.path + " " + entry.tab.name).lowercase(Locale.US)
        tokens.all { hay.contains(it) }
    }
}

/** "Find a control" view shown in the sheet body in place of the active tab. */
@Composable
internal fun SheetFindView(
    entries: List<SheetControlEntry>,
    pal: WebSheetPalette,
    query: String,
    onQuery: (String) -> Unit,
    onPick: (SheetControlEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val results = filterSheetControls(entries, query)
    val shown = results.take(40)
    val focus = FocusRequester()
    val keyboard = LocalSoftwareKeyboardController.current
    // No auto-focus: the sheet does not resize for the keyboard, so results would be hidden
    // under it. The field stays visible; tap it to type, then close the keyboard to see the list.
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp)
            .testTag("sheet_find_view")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(pal.card)
                .border(1.dp, pal.line, RoundedCornerShape(14.dp))
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = null,
                tint = pal.muted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search controls",
                        fontFamily = Jakarta,
                        fontSize = 14.sp,
                        color = pal.muted,
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = Jakarta,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = pal.ink
                    ),
                    cursorBrush = SolidColor(pal.lav),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focus)
                        .testTag("sheet_find_field")
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onQuery("") }
                        .semantics { contentDescription = "Clear search" }
                        .testTag("sheet_find_clear"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = null,
                        tint = pal.muted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
        }
        Text(
            text = if (query.isBlank()) {
                "${results.size} CONTROLS"
            } else if (results.size == 1) {
                "1 RESULT"
            } else {
                "${results.size} RESULTS"
            },
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            letterSpacing = 1.1.sp,
            color = pal.muted,
            modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 6.dp)
        )
        if (shown.isEmpty()) {
            Column(
                modifier = Modifier.padding(start = 4.dp, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "No controls found",
                    fontFamily = Jakarta,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pal.ink
                )
                Text(
                    text = "Try grain, texture, wrap or opacity.",
                    fontFamily = Jakarta,
                    fontSize = 12.5.sp,
                    color = pal.muted
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(shown, key = { index, item -> "${item.tab.name}_${item.name}_$index" }) { index, entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(pal.surface)
                            .border(1.dp, pal.line, RoundedCornerShape(14.dp))
                            .clickable { keyboard?.hide(); onPick(entry) }
                            .semantics { contentDescription = "${entry.name}, ${entry.path}" }
                            .testTag("sheet_find_result_$index")
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(pal.card)
                                .border(1.dp, pal.line, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = pal.lav,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.name,
                                fontFamily = Jakarta,
                                fontSize = 14.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = pal.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.heightIn(min = 2.dp))
                            Text(
                                text = entry.path.uppercase(Locale.US),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                                letterSpacing = 0.7.sp,
                                color = pal.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
