package com.example.inkstudio.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.inkstudio.ui.theme.DottedIcon
import androidx.compose.ui.unit.sp
import com.example.inkstudio.ui.theme.Jakarta

/**
 * I2 carry-over fix (fixed 48 dp chip rows, see mockups/one-finger/PICKS.md).
 * Every chip is 48 dp high with round corners. A toggle chip ([selected] true or false)
 * is filled with the ink colour and shows a check mark when selected. An action chip
 * ([selected] null) is a plain button, for example +, − or Reset.
 */
internal data class SheetChipItem(
    val label: String,
    val selected: Boolean?,
    val tag: String,
    val description: String,
    val maxLines: Int = 1,
    val preview: (@Composable () -> Unit)? = null,
    val onClick: () -> Unit
)

/** One chip: fixed 48 dp high, check mark when selected. */
@Composable
internal fun SheetChip(item: SheetChipItem, pal: WebSheetPalette, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    val on = item.selected == true
    val press = if (item.selected != null) {
        Modifier.selectable(selected = item.selected, role = Role.RadioButton, onClick = item.onClick)
    } else {
        Modifier.clickable(role = Role.Button, onClick = item.onClick)
    }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 56.dp)
            .clip(shape)
            .background(if (on) pal.ink else pal.bg)
            .border(0.8.dp, if (on) Color.Transparent else pal.line, shape)
            .then(press)
            .testTag(item.tag)
            .semantics { contentDescription = item.description }
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (on) {
            DottedIcon(name = "check", modifier = Modifier.size(14.dp), tint = pal.bg)
        }
        item.preview?.invoke()
        Text(
            text = item.label,
            fontFamily = Jakarta,
            fontSize = 11.5.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (on) pal.bg else pal.ink,
            maxLines = item.maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Plain action chip with no selected state, for example +, −, Reset or Clear. */
@Composable
internal fun SheetActionChip(label: String, tag: String, description: String, pal: WebSheetPalette, onClick: () -> Unit) {
    SheetChip(SheetChipItem(label, null, tag, description, onClick = onClick), pal)
}

/** I2b: equal-width chips, [perRow] per row (for example 3 + 2 for the five texture chips). */
@Composable
internal fun SheetChipWrap(
    items: List<SheetChipItem>,
    perRow: Int,
    pal: WebSheetPalette,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item -> SheetChip(item, pal, Modifier.weight(1f)) }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** I2a: one horizontal scroll row of fixed 48 dp chips. */
@Composable
internal fun SheetChipScrollRow(
    items: List<SheetChipItem>,
    pal: WebSheetPalette,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item -> SheetChip(item, pal, Modifier.widthIn(min = 92.dp)) }
    }
}
