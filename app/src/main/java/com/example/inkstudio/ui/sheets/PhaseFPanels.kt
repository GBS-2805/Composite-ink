package com.example.inkstudio.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.engine.ImageTrace
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.components.Pass6CardColors
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel

private val TRACE_MONO = FontFamily.Monospace
private val TRACE_JAKARTA = FontFamily.SansSerif

/**
 * Phase F item 11: "Trace" section for a selected raster image. Colour mode chips
 * (Silhouette = 1 colour, 2, 3, 4, 8), Remove background / High detail / Smooth switches,
 * a summary line, the message line and the "Trace image" button. Every control is at
 * least 48 dp tall and carries a TalkBack label. Settings are remembered per image id.
 */
@Composable
internal fun TraceSection(
    node: SceneNode,
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    pass6Colors: Pass6CardColors,
    modifier: Modifier = Modifier
) {
    if (node.type != NodeType.IMAGE) return
    val accent = pass6Colors.accent
    val settings = vm.traceSettingsOf(node.id)
    val busy = state.traceBusy && node.id in state.selectedIds
    WebSecRow("TRACE", "RASTER → VECTORS", pal, modifier = modifier)
    Column(
        modifier = webCardModifier(pal, 13, 7).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            "COLOURS",
            fontFamily = TRACE_JAKARTA,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = pal.muted
        )
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
            ImageTrace.COLOR_MODES.forEach { k ->
                val selected = settings.colors == k
                val label = if (k == 1) "Silhouette" else k.toString()
                val a11y = if (k == 1) "Trace colours: Silhouette, 1 colour" else "Trace colours: $k colours"
                TraceChip(
                    text = label,
                    a11y = a11y,
                    selected = selected,
                    tag = "trace_mode_$k",
                    accent = accent,
                    pal = pal,
                    onClick = { vm.setTraceColors(node.id, k) },
                    modifier = Modifier.weight(if (k == 1) 1.9f else 1f)
                )
            }
        }
        TraceSwitch(
            label = "Remove background",
            a11y = "Remove background",
            checked = settings.removeBackground,
            tag = "trace_remove_bg",
            accent = accent,
            pal = pal,
            onCheckedChange = { vm.setTraceRemoveBackground(node.id, it) }
        )
        TraceSwitch(
            label = "High detail",
            a11y = "High detail, ${ImageTrace.WORK_LONG_SIDE_DETAIL} px working grid",
            checked = settings.highDetail,
            tag = "trace_high_detail",
            accent = accent,
            pal = pal,
            onCheckedChange = { vm.setTraceHighDetail(node.id, it) }
        )
        TraceSwitch(
            label = "Smooth",
            a11y = "Smooth, light blur before tracing",
            checked = settings.smooth,
            tag = "trace_smooth",
            accent = accent,
            pal = pal,
            onCheckedChange = { vm.setTraceSmooth(node.id, it) }
        )
        Text(
            "GRID ${if (settings.highDetail) ImageTrace.WORK_LONG_SIDE_DETAIL else ImageTrace.WORK_LONG_SIDE} PX · LONG SIDE · ASPECT KEPT",
            fontFamily = TRACE_MONO,
            fontSize = 9.sp,
            letterSpacing = 0.5.sp,
            color = pal.muted
        )
        if (state.traceMessage.isNotBlank()) {
            Text(
                state.traceMessage,
                fontFamily = TRACE_JAKARTA,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                modifier = Modifier.testTag("trace_message")
            )
        }
        PhaseDAction(
            label = if (busy) "Tracing…" else "Trace image",
            primary = true,
            accent = accent,
            pal = pal,
            a11y = if (busy) "Tracing the image" else
                "Trace this image into vectors. ${if (settings.colors == 1) "Silhouette, 1 colour" else "${settings.colors} colours"}",
            tag = "trace_button",
            onClick = { if (!busy) vm.traceSelectedImage() },
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            "One compound path per colour, stacked in a group over the image. The image is hidden, not deleted; Undo removes the group.",
            fontFamily = TRACE_JAKARTA,
            fontSize = 11.sp,
            color = pal.muted
        )
    }
}

/** 48 dp chip with its own TalkBack label. */
@Composable
private fun TraceChip(
    text: String,
    a11y: String,
    selected: Boolean,
    tag: String,
    accent: Color,
    pal: WebSheetPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) accent else pal.bg)
            .border(1.dp, if (selected) accent else pal.line, RoundedCornerShape(13.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .testTag(tag)
            .semantics { contentDescription = a11y }
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = TRACE_JAKARTA,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else pal.ink,
            maxLines = 1
        )
    }
}

/** 48 dp switch row: label on the left, switch track on the right. */
@Composable
private fun TraceSwitch(
    label: String,
    a11y: String,
    checked: Boolean,
    tag: String,
    accent: Color,
    pal: WebSheetPalette,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .toggleable(
                value = checked,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = onCheckedChange
            )
            .testTag(tag)
            .semantics {
                contentDescription = a11y
                stateDescription = if (checked) "On" else "Off"
            }
            .padding(horizontal = 4.dp)
    ) {
        Text(
            text = label,
            fontFamily = TRACE_JAKARTA,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = pal.ink,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(if (checked) accent else pal.line),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}
