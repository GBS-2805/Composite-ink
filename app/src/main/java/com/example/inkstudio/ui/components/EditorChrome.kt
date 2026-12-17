package com.example.inkstudio.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import com.example.inkstudio.R
import com.example.inkstudio.model.LeftWheelAsset
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import kotlin.math.roundToInt

/* ------------------------------------------------------------ editor chrome */

/** The mockup's right-edge layers chip with a real layer count badge. */
@Composable
fun EditorLayersChip(
    count: Int,
    themeDark: Boolean = true,
    badgeColor: Color = Color(0xFFF59E0B),
    badgeInk: Color = Color(0xFF190D06),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chipBg = if (themeDark) Color(0xCC18181C) else Color(0xCCFFFFFF)
    val chipLine = if (themeDark) Color(0x22F2EEE6) else Color(0x1F121211)
    val chipInk = if (themeDark) Color(0xFFF2EEE6) else Color(0xFF121211)
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                // Chip right edge at 365 dp, badge right edge at 369 dp: 24 dp
                // clear of the 393 dp screen edge, 10 dp above the wheel box top
                // (642 dp) and 56 dp above the measured blob top edge (~688 dp).
                .padding(bottom = 220.dp, end = 28.dp)
                .size(40.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(chipBg)
                    .border(1.dp, chipLine, RoundedCornerShape(14.dp))
                    .clickable(onClick = onClick)
                    .testTag("layers_chip"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Layers,
                    contentDescription = "Layers",
                    tint = chipInk,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .size(14.dp)
                    .background(badgeColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = count.toString(),
                    fontFamily = Mono,
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeInk
                )
            }
        }
    }
}

/** Zoom pill (out / fit / in) and the undo-redo row under it, per editor.html. */
@Composable
fun EditorBottomControls(
    canUndo: Boolean,
    canRedo: Boolean,
    themeDark: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomFit: () -> Unit,
    onZoomIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Web App.tsx phone controls at 393 x 852: the zoom pill is fixed
    // bottom-[87px] (y 727-765) and the undo/redo row is fixed bottom-[4px]
    // (40 px buttons, y 809-849, gap 16). Both are separate fixed layers, not
    // a stacked column, so the 43 px gap between them matches web.
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 87.dp)
                .background(
                    if (themeDark) Color(0xF026262C) else Color(0xF09B9BA1),
                    RoundedCornerShape(999.dp)
                )
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            androidx.compose.foundation.layout.Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(20.dp)
            ) {
                val pillTint = if (themeDark) Color(0xFFA8A8B2) else Color.White
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onZoomOut)
                        .testTag("zoom_out_button")
                ) {
                    val s = 2.dp.toPx()
                    drawLine(pillTint, androidx.compose.ui.geometry.Offset(size.width * 6f / 24f, size.height / 2f), androidx.compose.ui.geometry.Offset(size.width * 18f / 24f, size.height / 2f), s, androidx.compose.ui.graphics.StrokeCap.Round)
                }
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onZoomFit)
                        .testTag("zoom_fit_button")
                ) {
                    val s = 2.dp.toPx()
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h / 2f
                    drawCircle(pillTint, radius = w * 3.4f / 24f, center = androidx.compose.ui.geometry.Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(s))
                    val inner = w * 3f / 24f
                    val outer = w * 9f / 24f
                    drawLine(pillTint, androidx.compose.ui.geometry.Offset(cx, cy - inner), androidx.compose.ui.geometry.Offset(cx, cy - outer), s, androidx.compose.ui.graphics.StrokeCap.Round)
                    drawLine(pillTint, androidx.compose.ui.geometry.Offset(cx, cy + inner), androidx.compose.ui.geometry.Offset(cx, cy + outer), s, androidx.compose.ui.graphics.StrokeCap.Round)
                    drawLine(pillTint, androidx.compose.ui.geometry.Offset(cx - inner, cy), androidx.compose.ui.geometry.Offset(cx - outer, cy), s, androidx.compose.ui.graphics.StrokeCap.Round)
                    drawLine(pillTint, androidx.compose.ui.geometry.Offset(cx + inner, cy), androidx.compose.ui.geometry.Offset(cx + outer, cy), s, androidx.compose.ui.graphics.StrokeCap.Round)
                }
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onZoomIn)
                        .testTag("zoom_in_button")
                ) {
                    val s = 2.dp.toPx()
                    drawLine(pillTint, androidx.compose.ui.geometry.Offset(size.width / 2f, size.height * 5f / 24f), androidx.compose.ui.geometry.Offset(size.width / 2f, size.height * 19f / 24f), s, androidx.compose.ui.graphics.StrokeCap.Round)
                    drawLine(pillTint, androidx.compose.ui.geometry.Offset(size.width * 5f / 24f, size.height / 2f), androidx.compose.ui.geometry.Offset(size.width * 19f / 24f, size.height / 2f), s, androidx.compose.ui.graphics.StrokeCap.Round)
                }
            }
        }
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clickable(enabled = canUndo, onClick = onUndo)
                    .testTag("undo_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo",
                    tint = Color(0xFF8E8A93),
                    modifier = Modifier.size(22.dp).alpha(if (canUndo) 1f else 0.35f)
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clickable(enabled = canRedo, onClick = onRedo)
                    .testTag("redo_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = "Redo",
                    tint = Color(0xFF8E8A93),
                    modifier = Modifier.size(22.dp).alpha(if (canRedo) 1f else 0.35f)
                )
            }
        }
    }
}

/* --------------------------------------------------------- corner wheels */

private data class WheelSlot(
    val label: String,
    val icon: ImageVector,
    val cx: Dp,
    val cy: Dp,
    val tag: String
)

/**
 * Mockup corner fans: three asset tools bottom-left (ASSETS) and three right tools
 * bottom-right (TOOLS) on a thermal blob. The remaining tools live in the More menu.
 */
@Composable
fun MockupCornerWheels(
    activeLeftAsset: LeftWheelAsset,
    activeTool: ToolId,
    themeDark: Boolean,
    isDrawerOpen: Boolean,
    onLeftAssetTap: (LeftWheelAsset, Boolean) -> Unit,
    onRightToolTap: (Int) -> Unit,
    onRightToolDoubleTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val leftAssets = listOf(LeftWheelAsset.IMAGES, LeftWheelAsset.BLOCKS, LeftWheelAsset.KITS)
    val leftSlots = listOf(
        WheelSlot("Images", Icons.Rounded.Image, 25.dp, 137.dp, "left_wheel_orb_images"),
        WheelSlot("Blocks", Icons.Rounded.GridView, 45.dp, 161.dp, "left_wheel_orb_blocks"),
        WheelSlot("Kits", Icons.Rounded.Widgets, 50.dp, 188.dp, "left_wheel_orb_kits")
    )
    val rightSlots = listOf(
        WheelSlot("Pen", Icons.Rounded.Edit, 140.dp, 132.dp, "right_wheel_orb_pen"),
        WheelSlot(
            if (activeTool == ToolId.DIRECT_SELECT) "Direct" else "Select",
            if (activeTool == ToolId.DIRECT_SELECT) Icons.Rounded.TouchApp else Icons.Rounded.NearMe,
            131.dp, 161.dp, "right_wheel_orb_select"
        ),
        WheelSlot("Curve", Icons.Rounded.Draw, 124.dp, 188.dp, "right_wheel_orb_curve")
    )
    val activeLeftIndex = leftAssets.indexOf(activeLeftAsset)
    val activeRightIndex = when (activeTool) {
        ToolId.PEN -> 0
        ToolId.CURVATURE_PEN -> 2
        else -> 1
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Left ASSETS fan
        Box(modifier = Modifier.align(Alignment.BottomStart).size(172.dp, 210.dp)) {
            Image(
                painter = painterResource(if (themeDark) R.drawable.wheel_left_goo_dark else R.drawable.wheel_left_goo_light),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
            Text(
                text = "ASSETS",
                fontFamily = Mono,
                fontSize = 6.2.sp,
                letterSpacing = 1.sp,
                color = Color(0xFFF2EEE6),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 9.dp, top = 84.dp)
            )
            leftSlots.forEachIndexed { idx, slot ->
                WheelOrb(
                    slot = slot,
                    active = idx == activeLeftIndex || (isDrawerOpen && idx == activeLeftIndex),
                    onClick = { onLeftAssetTap(leftAssets[idx], idx == activeLeftIndex) },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = slot.cx - 24.dp, y = slot.cy - 24.dp)
                )
            }
        }
        // Right TOOLS fan
        Box(modifier = Modifier.align(Alignment.BottomEnd).size(172.dp, 210.dp)) {
            Image(
                painter = painterResource(if (themeDark) R.drawable.wheel_right_goo_dark else R.drawable.wheel_right_goo_light),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
            Text(
                text = "TOOLS",
                fontFamily = Mono,
                fontSize = 6.2.sp,
                letterSpacing = 1.sp,
                color = Color(0xFFF2EEE6),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 9.dp, top = 84.dp)
            )
            rightSlots.forEachIndexed { idx, slot ->
                WheelOrb(
                    slot = slot,
                    active = idx == activeRightIndex,
                    onClick = { onRightToolTap(idx) },
                    onDoubleTap = { onRightToolDoubleTap(idx) },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = slot.cx - 24.dp, y = slot.cy - 24.dp)
                )
            }
        }
    }
}

@Composable
private fun WheelOrb(
    slot: WheelSlot,
    active: Boolean,
    onClick: () -> Unit,
    onDoubleTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .pointerInput(slot.tag, active, onDoubleTap) {
                if (onDoubleTap != null) {
                    detectTapGestures(onTap = { onClick() }, onDoubleTap = { onDoubleTap() })
                } else {
                    detectTapGestures(onTap = { onClick() })
                }
            }
            .semantics { contentDescription = slot.label }
            .testTag(slot.tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = if (active) 0.30f else 0.16f))
                .then(
                    if (active) Modifier.border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = slot.icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = if (active) 1f else 0.86f),
                modifier = Modifier.size(if (active) 22.dp else 20.dp)
            )
        }
    }
}
