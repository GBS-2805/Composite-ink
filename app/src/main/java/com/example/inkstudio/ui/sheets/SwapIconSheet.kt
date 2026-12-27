package com.example.inkstudio.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.ui.studio.WebIcons
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.MockupSheetHandle
import com.example.inkstudio.ui.theme.Mono

/**
 * Web SwapIconSheet: pick a replacement glyph from the 205-mark Ink catalog.
 * The native picker lists the same catalog with search and category chips.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwapIconSheet(
    themeDark: Boolean,
    currentIconId: String?,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val entries = remember { WebIcons.entries(context) }
    val categories = remember(entries) { listOf("All") + entries.map { it.category }.distinct() }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    val shown = remember(entries, query, category) {
        val needle = query.trim().lowercase()
        entries.filter { e ->
            (category == "All" || e.category == category) &&
                (needle.isEmpty() || e.name.lowercase().contains(needle))
        }
    }
    val surface = if (themeDark) Color(0xFF18181C) else Color(0xFFFFFFFF)
    val card = if (themeDark) Color(0xFF202024) else Color(0xFFF6F3EC)
    val ink = if (themeDark) Color(0xFFF2EEE6) else Color(0xFF121211)
    val muted = if (themeDark) Color(0xFF8E8A93) else Color(0xFF726E67)
    val line = if (themeDark) Color(0x22F2EEE6) else Color(0x1F121211)
    val accent = if (themeDark) Color(0xFFE2B6F6) else Color(0xFFB583CE)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = surface,
        dragHandle = { MockupSheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Swap icon", fontFamily = Jakarta, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ink)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(card)
                    .border(1.dp, line, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text("Search icons", fontFamily = Jakarta, fontSize = 12.sp, color = muted)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = ink, fontSize = 12.sp, fontFamily = Jakarta),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.fillMaxWidth().testTag("swap_icon_search")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                categories.forEach { cat ->
                    val on = cat == category
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clickable { category = cat },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (on) accent else card)
                                .border(1.dp, if (on) accent else line, RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                cat,
                                fontFamily = Mono,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (on) Color(0xFF24152E) else muted
                            )
                        }
                    }
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(shown, key = { it.id }) { entry ->
                    val selected = entry.id == currentIconId
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(card)
                            .border(1.dp, if (selected) accent else line, RoundedCornerShape(10.dp))
                            .clickable { onPick(entry.id) }
                            .testTag("swap_icon_${entry.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        val vector = remember(entry.id) { WebIcons.vector(context, entry.id) }
                        if (vector != null) {
                            Icon(
                                imageVector = vector,
                                contentDescription = entry.name,
                                tint = if (selected) accent else ink,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
