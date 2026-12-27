package com.example.inkstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.canvas.ARTBOARD_SWITCHER_CHIP_HEIGHT_DP
import com.example.inkstudio.ui.canvas.ARTBOARD_SWITCHER_VERTICAL_PADDING_DP
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono

/**
 * Compact floating horizontal artboard switcher anchored below the canvas top bar.
 * Lets users jump between artboards in one tap and see each board's layer count.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArtboardSwitcherStrip(
    artboards: List<Artboard>,
    activeArtboardId: String,
    nodes: List<SceneNode>,
    themeDark: Boolean,
    accentColor: Color,
    onSelectArtboard: (String) -> Unit,
    onOpenBoardsManager: () -> Unit,
    onPreviewPrototype: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (artboards.isEmpty()) return
    val haptic = rememberGatedHaptic()
    val pillBg = if (themeDark) Color(0xE018181C) else Color(0xF2FFFFFF)
    val pillLine = if (themeDark) Color(0x33F2EEE6) else Color(0x2B121211)
    val ink = if (themeDark) Color(0xFFF4F4F5) else Color(0xFF121211)
    val muted = if (themeDark) Color(0xFFA1A1AA) else Color(0xFF5A5651)

    // Chips wrap onto the next line instead of being cut at the right edge (same
    // pattern as the Library sub-tabs): each pill caps its width and the name shrinks
    // to fit, so the name and its layer count always stay whole.
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = 12.dp,
                top = ARTBOARD_SWITCHER_VERTICAL_PADDING_DP.dp,
                end = 4.dp,
                bottom = ARTBOARD_SWITCHER_VERTICAL_PADDING_DP.dp
            )
            .testTag("artboard_switcher_strip"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        artboards.forEach { board ->
            val active = board.id == activeArtboardId
            val layerCount = nodes.count {
                it.artboardId == board.id || (it.artboardId.isBlank() && board.id == artboards.firstOrNull()?.id)
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(ARTBOARD_SWITCHER_CHIP_HEIGHT_DP.dp)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectArtboard(board.id)
                    }
                    .clearAndSetSemantics { contentDescription = "Switch to artboard ${board.name}, $layerCount layers" }
                    .testTag("artboard_chip_${board.id}"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (active) accentColor.copy(alpha = 0.22f) else pillBg)
                        .border(
                            width = 1.dp,
                            color = if (active) accentColor else pillLine,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .widthIn(max = 150.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FitText(
                        text = board.name.ifBlank { "Board" },
                        fontFamily = Jakarta,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) ink else muted,
                        minFontSize = 6.sp,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) accentColor else pillLine)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = layerCount.toString(),
                            fontFamily = Mono,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color(0xFF141417) else ink
                        )
                    }
                }
            }
        }

        // Quick "+" chip to open Boards manager / create another board
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(ARTBOARD_SWITCHER_CHIP_HEIGHT_DP.dp)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenBoardsManager()
                }
                .semantics { contentDescription = "Manage or add boards" }
                .testTag("artboard_switcher_add"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(pillBg)
                    .border(1.dp, pillLine, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
            }
        }

        if (onPreviewPrototype != null) {
            // Stage 1f: an empty board has nothing to play; the button is off and dimmed.
            val activeLayers = nodes.count {
                it.artboardId == activeArtboardId || (it.artboardId.isBlank() && artboards.firstOrNull()?.id == activeArtboardId)
            }
            val playOn = activeLayers > 0
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(ARTBOARD_SWITCHER_CHIP_HEIGHT_DP.dp)
                    .alpha(if (playOn) 1f else 0.35f)
                    .clickable(enabled = playOn) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPreviewPrototype()
                    }
                    .semantics { contentDescription = if (playOn) "Play interactive prototype preview" else "Play prototype preview, board is empty" }
                    .testTag("artboard_switcher_play_prototype"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color(0xFF141417),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}
