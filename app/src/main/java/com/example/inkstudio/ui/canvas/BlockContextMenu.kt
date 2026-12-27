package com.example.inkstudio.ui.canvas

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.WrapText
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.ui.theme.Jakarta
import kotlin.math.roundToInt

/**
 * A6 (one-finger carry-over, mockups/one-finger pick A6): contextual chip row that slides up
 * above the block on a long-press. Six chips in two rows of three: Edit (cream, primary),
 * Duplicate, Link, Wrap, Delete (red) and More. A transparent scrim closes the row on an
 * outside tap.
 *
 * Colors follow the mockup tokens (dark card #1E1C22 / line #3A3740; light card #FFFFFF /
 * line #C7C1B5) so this file has no dependency on the sheet palette.
 */
@Composable
fun BlockContextMenu(
    anchor: Rect?,
    nodeName: String,
    dark: Boolean,
    canWrap: Boolean = true,
    canLink: Boolean = true,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onLink: () -> Unit,
    onWrap: () -> Unit,
    onDelete: () -> Unit,
    onMore: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onDismiss() }
    val cardBg = if (dark) Color(0xFF1E1C22) else Color(0xFFFFFFFF)
    val cardLine = if (dark) Color(0xFF3A3740) else Color(0xFFC7C1B5)
    val ink = if (dark) Color(0xFFF2EDE4) else Color(0xFF1C1B1F)
    val chipBg = if (dark) Color(0xFF1A181E) else Color(0xFFFFFFFF)
    val chipLine = if (dark) Color(0xFF3A3740) else Color(0xFFC7C1B5)
    val cream = if (dark) Color(0xFFF1EBDD) else Color(0xFF232128)
    val creamInk = if (dark) Color(0xFF0B0B0E) else Color(0xFFF7F4EC)
    val red = if (dark) Color(0xFFFF9C8C) else Color(0xFFB3261E)
    val density = LocalDensity.current
    val cardShape = RoundedCornerShape(20.dp)
    val gapPx = with(density) { 8.dp.toPx() }
    val edgePx = with(density) { 10.dp.toPx() }
    // Card is 318 dp wide (mockup) with 12 dp padding, two 48 dp rows and an 8 dp gap.
    val cardWidthPx = with(density) { 318.dp.toPx() }
    val cardHeightPx = with(density) { (12 + 48 + 8 + 48 + 12).dp.toPx() }

    BoxWithConstraints(modifier = modifier.fillMaxSize().testTag("contextual_chip_container")) {
        // Scrim: closes the row on a tap outside the card. It also stops that tap reaching the board.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onDismiss)
                .testTag("contextual_chip_scrim")
        )
        val screenW = constraints.maxWidth.toFloat()
        val screenH = constraints.maxHeight.toFloat()
        val widthPx = minOf(cardWidthPx, screenW - edgePx * 2f)
        val (left, top) = blockContextMenuPlacement(
            anchor = anchor,
            cardWidthPx = widthPx,
            cardHeightPx = cardHeightPx,
            screenW = screenW,
            screenH = screenH,
            gapPx = gapPx,
            edgePx = edgePx
        )
        Column(
            modifier = Modifier
                .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                .size(width = with(density) { widthPx.toDp() }, height = with(density) { cardHeightPx.toDp() })
                .shadow(14.dp, cardShape)
                .clip(cardShape)
                .background(cardBg)
                .border(1.dp, cardLine, cardShape)
                .padding(12.dp)
                .testTag("contextual_chip_row")
                .semantics { contentDescription = "Actions for $nodeName" },
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ContextChip(
                    label = "Edit",
                    icon = Icons.Rounded.Edit,
                    description = "Edit $nodeName",
                    tag = "ctx_chip_edit",
                    bg = cream,
                    fg = creamInk,
                    line = cream,
                    weight = 1f,
                    onClick = onEdit
                )
                ContextChip(
                    label = "Duplicate",
                    icon = Icons.Rounded.ContentCopy,
                    description = "Duplicate $nodeName",
                    tag = "ctx_chip_duplicate",
                    bg = chipBg,
                    fg = ink,
                    line = chipLine,
                    weight = 1f,
                    onClick = onDuplicate
                )
                ContextChip(
                    label = "Link",
                    icon = Icons.Rounded.Link,
                    description = "Link $nodeName",
                    tag = "ctx_chip_link",
                    bg = chipBg,
                    fg = ink,
                    line = chipLine,
                    weight = 1f,
                    enabled = canLink,
                    onClick = onLink
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ContextChip(
                    label = "Wrap",
                    icon = Icons.Rounded.WrapText,
                    description = "Wrap $nodeName",
                    tag = "ctx_chip_wrap",
                    bg = chipBg,
                    fg = ink,
                    line = chipLine,
                    weight = 1f,
                    enabled = canWrap,
                    onClick = onWrap
                )
                ContextChip(
                    label = "Delete",
                    icon = Icons.Rounded.DeleteOutline,
                    description = "Delete $nodeName",
                    tag = "ctx_chip_delete",
                    bg = chipBg,
                    fg = red,
                    line = chipLine,
                    weight = 1f,
                    onClick = onDelete
                )
                ContextChip(
                    label = "More",
                    icon = Icons.Rounded.MoreHoriz,
                    description = "More actions for $nodeName",
                    tag = "ctx_chip_more",
                    bg = chipBg,
                    fg = ink,
                    line = chipLine,
                    weight = 1f,
                    onClick = onMore
                )
            }
        }
    }
}

/**
 * Pure placement rule for the chip row: above the block when there is room, else below it;
 * clamped to the screen edges. All values are pixels. Exposed for a unit test.
 */
internal fun blockContextMenuPlacement(
    anchor: Rect?,
    cardWidthPx: Float,
    cardHeightPx: Float,
    screenW: Float,
    screenH: Float,
    gapPx: Float,
    edgePx: Float
): Pair<Float, Float> {
    val maxLeft = (screenW - cardWidthPx - edgePx).coerceAtLeast(edgePx)
    if (anchor == null) {
        return Pair(maxLeft / 2f, edgePx)
    }
    val above = anchor.top - gapPx - cardHeightPx
    val top = if (above >= edgePx) {
        above
    } else {
        (anchor.bottom + gapPx).coerceAtMost((screenH - cardHeightPx - edgePx).coerceAtLeast(edgePx))
    }
    val centered = anchor.left + (anchor.width - cardWidthPx) / 2f
    val left = centered.coerceIn(edgePx, maxLeft)
    return Pair(left, top)
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ContextChip(
    label: String,
    icon: ImageVector,
    description: String,
    tag: String,
    bg: Color,
    fg: Color,
    line: Color,
    weight: Float,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .weight(weight)
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(shape)
            .background(bg)
            .border(1.dp, line, shape)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .testTag(tag)
            .semantics { contentDescription = description }
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(17.dp))
                    Text(
            text = label,
            fontFamily = Jakarta,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
