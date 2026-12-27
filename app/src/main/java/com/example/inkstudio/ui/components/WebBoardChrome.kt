package com.example.inkstudio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.inkstudio.R
import com.example.inkstudio.data.BoardCloud
import com.example.inkstudio.data.CloudSyncStatus
import com.example.inkstudio.data.DeviceFrames
import com.example.inkstudio.data.WheelPalette
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.GridMode
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.StudioDestination
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.canvas.CanvasPoint
import com.example.inkstudio.ui.canvas.canvasWorldToScreen
import com.example.inkstudio.ui.sheets.BoardsSheetContent
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.ui.theme.MockupSheetHandle
import com.example.inkstudio.viewmodel.StudioUiState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/* Web tokens from src/styles.css :root[data-theme='dark'] / light defaults. */
private object WebChromeColors {
    val DarkCanvas = Color(0xFF0E0E10)
    val DarkSurface = Color(0xFF17181B)
    val DarkSurface2 = Color(0xFF1E2024)
    val DarkLine = Color(0x1AFFFFFF)
    val DarkInk = Color(0xFFF1F1F2)
    val DarkMuted = Color(0xFFA4A4A8)

    val LightCanvas = Color(0xFFF9F9F9)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurface2 = Color(0xFFF3F3F3)
    val LightLine = Color(0x14000000)
    val LightInk = Color(0xFF141414)
    val LightMuted = Color(0xFF6B6B6B)
}

private fun chromeInk(dark: Boolean) = if (dark) WebChromeColors.DarkInk else WebChromeColors.LightInk
private fun chromeMuted(dark: Boolean) = if (dark) WebChromeColors.DarkMuted else WebChromeColors.LightMuted
private fun chromeSurface(dark: Boolean) = if (dark) WebChromeColors.DarkSurface else WebChromeColors.LightSurface
private fun chromeSurface2(dark: Boolean) = if (dark) WebChromeColors.DarkSurface2 else WebChromeColors.LightSurface2
private fun chromeLine(dark: Boolean) = if (dark) WebChromeColors.DarkLine else WebChromeColors.LightLine
private fun chromeCanvas(dark: Boolean) = if (dark) WebChromeColors.DarkCanvas else WebChromeColors.LightCanvas

/* ------------------------------------------------------------------ glyphs */

private fun DrawScope.strokeStyle(viewBox: Float, width: Float) =
    Stroke(
        width = width * (size.width / viewBox),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )

private fun DrawScope.pt(x: Float, y: Float): Offset {
    val s = size.width / 24f
    return Offset(x * s, y * s)
}

@Composable
private fun SunGlyph(sizeDp: Dp, color: Color, strokeWidth: Float) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val s = this.size.width / 24f
        val style = strokeStyle(24f, strokeWidth)
        drawCircle(color = color, radius = 4.2f * s, center = Offset(12f * s, 12f * s), style = style)
        fun ray(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(color, Offset(x1 * s, y1 * s), Offset(x2 * s, y2 * s), strokeWidth = style.width, cap = StrokeCap.Round)
        }
        ray(12f, 2.5f, 12f, 4.7f)
        ray(12f, 19.3f, 12f, 21.5f)
        ray(2.5f, 12f, 4.7f, 12f)
        ray(19.3f, 12f, 21.5f, 12f)
        ray(5.2f, 5.2f, 6.8f, 6.8f)
        ray(17.2f, 17.2f, 18.8f, 18.8f)
        ray(18.8f, 5.2f, 17.2f, 6.8f)
        ray(6.8f, 17.2f, 5.2f, 18.8f)
    }
}

@Composable
private fun BackGlyph(sizeDp: Dp, color: Color, strokeWidth: Float) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val style = strokeStyle(24f, strokeWidth)
        val w = style.width
        drawLine(color, pt(19f, 12f), pt(5f, 12f), strokeWidth = w, cap = StrokeCap.Round)
        val p = Path().apply {
            moveTo(11f * size.width / 24f, 6f * size.height / 24f)
            lineTo(5f * size.width / 24f, 12f * size.height / 24f)
            lineTo(11f * size.width / 24f, 18f * size.height / 24f)
        }
        drawPath(p, color, style = style)
    }
}

@Composable
private fun DownloadGlyph(sizeDp: Dp, color: Color, strokeWidth: Float, up: Boolean) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val style = strokeStyle(24f, strokeWidth)
        val w = style.width
        if (!up) {
            drawLine(color, pt(12f, 4f), pt(12f, 15f), strokeWidth = w, cap = StrokeCap.Round)
            val p = Path().apply {
                moveTo(7.5f * size.width / 24f, 10.5f * size.height / 24f)
                lineTo(12f * size.width / 24f, 15f * size.height / 24f)
                lineTo(16.5f * size.width / 24f, 10.5f * size.height / 24f)
            }
            drawPath(p, color, style = style)
        } else {
            drawLine(color, pt(12f, 15f), pt(12f, 4f), strokeWidth = w, cap = StrokeCap.Round)
            val p = Path().apply {
                moveTo(7.5f * size.width / 24f, 8.5f * size.height / 24f)
                lineTo(12f * size.width / 24f, 4f * size.height / 24f)
                lineTo(16.5f * size.width / 24f, 8.5f * size.height / 24f)
            }
            drawPath(p, color, style = style)
        }
        drawLine(color, pt(5f, 19.5f), pt(19f, 19.5f), strokeWidth = w, cap = StrokeCap.Round)
    }
}

@Composable
private fun ShareGlyph(sizeDp: Dp, color: Color, strokeWidth: Float) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val s = size.width / 24f
        val style = strokeStyle(24f, strokeWidth)
        val w = style.width
        drawLine(color, pt(12f, 14f), pt(12f, 3.5f), strokeWidth = w, cap = StrokeCap.Round)
        val arrow = Path().apply {
            moveTo(8.5f * s, 6.5f * s)
            lineTo(12f * s, 3f * s)
            lineTo(15.5f * s, 6.5f * s)
        }
        drawPath(arrow, color, style = style)
        // Tray: M8.5 9.5H7a2 2 0 0 0-2 2V18a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-6.5a2 2 0 0 0-2-2h-1.5
        val tray = Path().apply {
            moveTo(8.5f * s, 9.5f * s)
            lineTo(7f * s, 9.5f * s)
            cubicTo(5.9f * s, 9.5f * s, 5f * s, 10.4f * s, 5f * s, 11.5f * s)
            lineTo(5f * s, 18f * s)
            cubicTo(5f * s, 19.1f * s, 5.9f * s, 20f * s, 7f * s, 20f * s)
            lineTo(17f * s, 20f * s)
            cubicTo(18.1f * s, 20f * s, 19f * s, 19.1f * s, 19f * s, 18f * s)
            lineTo(19f * s, 11.5f * s)
            cubicTo(19f * s, 10.4f * s, 18.1f * s, 9.5f * s, 17f * s, 9.5f * s)
            lineTo(15.5f * s, 9.5f * s)
        }
        drawPath(tray, color, style = style)
    }
}

@Composable
private fun MoreDotsGlyph(sizeDp: Dp, color: Color) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val s = size.width / 24f
        drawCircle(color, 1.7f * s, Offset(5f * s, 12f * s))
        drawCircle(color, 1.7f * s, Offset(12f * s, 12f * s))
        drawCircle(color, 1.7f * s, Offset(19f * s, 12f * s))
    }
}

@Composable
private fun ImageGlyph(sizeDp: Dp, color: Color, strokeWidth: Float) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val s = size.width / 24f
        val style = strokeStyle(24f, strokeWidth)
        drawRoundRect(
            color = color,
            topLeft = Offset(3f * s, 3f * s),
            size = Size(18f * s, 18f * s),
            cornerRadius = CornerRadius(2f * s, 2f * s),
            style = style
        )
        drawCircle(color, 2f * s, Offset(9f * s, 9f * s), style = style)
        val p = Path().apply {
            moveTo(21f * s, 15f * s)
            lineTo(17.4f * s, 11.4f * s)
            quadraticBezierTo(16f * s, 10.3f * s, 14.6f * s, 11.4f * s)
            lineTo(6f * s, 21f * s)
        }
        drawPath(p, color, style = style)
    }
}

/* --------------------------------------------------------------- site bar */

/** One tab inside the mode capsule: 16 dp icon + label, cream fill when active. */
@Composable
private fun ModeCapsuleTab(
    label: String,
    icon: ImageVector,
    active: Boolean,
    activeBg: Color,
    activeInk: Color,
    muted: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(if (active) activeBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) activeInk else muted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            FitText(
                text = label,
                fontFamily = Jakarta,
                fontSize = 13.5.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                color = if (active) activeInk else muted,
                minFontSize = 6.sp,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}

/**
 * I3b (one-finger carry-over, mockups/one-finger pick I3): one 50 dp mode capsule at the top.
 * Brand and tabs share one round capsule; each tab has a 16 dp icon and a label; the active area is filled in cream. The theme toggle
 * is a separate circle at the right. The old full-width bar and divider are gone.
 */
@Composable
fun SiteChromeBar(
    themeDark: Boolean,
    onWordmarkClick: () -> Unit,
    onStudioClick: () -> Unit,
    onExploreClick: () -> Unit,
    onThemeToggle: () -> Unit
) {
    val ink = chromeInk(themeDark)
    val muted = chromeMuted(themeDark)
    val line = chromeLine(themeDark)
    val capsuleBg = if (themeDark) Color(0xFF17161A) else Color(0xFFFFFFFF)
    val capsuleLine = if (themeDark) Color(0xFF34323A) else Color(0xFFDAD5CA)
    val activeBg = if (themeDark) Color(0xFFF1EBDD) else Color(0xFF232128)
    val activeInk = if (themeDark) Color(0xFF0B0B0E) else Color(0xFFF7F4EC)
    val accent = if (themeDark) Color(0xFFCBB6EE) else Color(0xFF6A4CC0)
    val toolBg = if (themeDark) Color(0xFF121116) else Color(0xFFFFFFFF)
    val capsuleShape = RoundedCornerShape(25.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(chromeCanvas(themeDark))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            .testTag("site_chrome")
    ) {
        // 57 dp stays: 7 dp gap + 50 dp capsule. DeviceFramesTest relies on this height.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(57.dp)
                .padding(start = 16.dp, end = 16.dp, top = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .height(50.dp)
                    .shadow(10.dp, capsuleShape)
                    .clip(capsuleShape)
                    .background(capsuleBg)
                    .border(1.dp, capsuleLine, capsuleShape)
                    .padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1.25f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .clickable(onClick = onWordmarkClick)
                        .padding(horizontal = 2.dp)
                        .testTag("site_wordmark"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(accent, CircleShape)
                    )
                    Spacer(Modifier.width(7.dp))
                    FitText(
                        text = "Ink Studio",
                        fontFamily = Jakarta,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.15).sp,
                        color = ink,
                        minFontSize = 6.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
                ModeCapsuleTab(
                    label = "Studio",
                    icon = Icons.Rounded.Layers,
                    active = true,
                    activeBg = activeBg,
                    activeInk = activeInk,
                    muted = muted,
                    tag = "site_tab_studio",
                    onClick = onStudioClick,
                    modifier = Modifier.weight(1f)
                )
                ModeCapsuleTab(
                    label = "Explore",
                    icon = Icons.Rounded.Explore,
                    active = false,
                    activeBg = activeBg,
                    activeInk = activeInk,
                    muted = muted,
                    tag = "site_tab_explore",
                    onClick = onExploreClick,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(toolBg)
                    .border(1.dp, line, CircleShape)
                    .clickable(onClick = onThemeToggle)
                    .clearAndSetSemantics {
                        contentDescription = if (themeDark) "Switch to light mode" else "Switch to dark mode"
                    }
                    .testTag("site_theme_button"),
                contentAlignment = Alignment.Center
            ) {
                if (themeDark) {
                    SunGlyph(sizeDp = 16.dp, color = ink, strokeWidth = 2f)
                } else {
                    Icon(
                        Icons.Rounded.DarkMode,
                        contentDescription = null,
                        tint = ink,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/* ------------------------------------------------------ phone board header */

/** Web TopBar.tsx phone variant: h-[52px], px-[18px], exact 21px line icons. */
@Composable
private fun PhoneIconButton(
    tag: String,
    description: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
fun BoardPhoneHeader(
    state: StudioUiState,
    importMode: Boolean,
    onBack: () -> Unit,
    onBoardNameClick: () -> Unit,
    onToggleTheme: () -> Unit,
    onExport: () -> Unit,
    onModeToggle: () -> Unit,
    onShare: () -> Unit,
    onMore: () -> Unit,
    moreMenu: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = state.themeDark
    val ink = chromeInk(dark)
    val muted = chromeMuted(dark)
    val surface = chromeSurface(dark)
    val line = chromeLine(dark)
    val track = when (state.wheelPalette) {
        WheelPalette.GOO -> Color(0x8CF2A6C8)
        WheelPalette.THERMAL -> Color(0x80FF323C)
    }
    val dot = when (state.wheelPalette) {
        WheelPalette.GOO -> Color(0xFFC9A6E8)
        WheelPalette.THERMAL -> Color(0xFF78D7FF)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("board_phone_header"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(7.dp))
                .clickable(onClick = onBack)
                .semantics { contentDescription = "Back" }
                .testTag("top_back_button"),
            contentAlignment = Alignment.Center
        ) {
            BackGlyph(sizeDp = 22.dp, color = ink, strokeWidth = 1.7f)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(7.dp))
                .clickable(onClick = onBoardNameClick)
                .testTag("artboard_menu_button"),
            contentAlignment = Alignment.CenterStart
        ) {
            FitText(
                text = state.artboard.name,
                fontFamily = Jakarta,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.145.sp,
                color = ink,
                minFontSize = 7.sp,
                modifier = Modifier.fillMaxWidth().padding(end = 4.dp)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            PhoneIconButton(
                tag = "top_theme_button",
                description = if (dark) "Switch to light mode" else "Switch to dark mode",
                onClick = onToggleTheme
            ) {
                if (dark) {
                    SunGlyph(sizeDp = 21.dp, color = ink, strokeWidth = 1.7f)
                } else {
                    Icon(
                        Icons.Rounded.DarkMode,
                        contentDescription = null,
                        tint = ink,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            PhoneIconButton(
                tag = "top_export_button",
                description = if (importMode) "Import image onto board" else "Export poster",
                onClick = onExport
            ) {
                DownloadGlyph(sizeDp = 21.dp, color = ink, strokeWidth = 1.7f, up = importMode)
            }
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .clickable(onClick = onModeToggle)
                    .semantics { contentDescription = "Toggle import mode" }
                    .testTag("top_mode_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 15.dp)
                        .background(track, RoundedCornerShape(999.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .offset(x = (-0.5).dp, y = if (importMode) 9.dp else (-1).dp)
                            .size(5.dp)
                            .background(dot, CircleShape)
                    )
                }
            }
            PhoneIconButton(
                tag = "top_share_button",
                description = "Share poster",
                onClick = onShare
            ) {
                ShareGlyph(sizeDp = 21.dp, color = ink, strokeWidth = 1.7f)
            }
            Box {
                PhoneIconButton(
                    tag = "top_more_button",
                    description = "More studio actions",
                    onClick = onMore
                ) {
                    MoreDotsGlyph(sizeDp = 21.dp, color = ink)
                }
                moreMenu()
            }
        }
    }
}

/* ----------------------------------------------------- whole canvas chrome */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebBoardChromeTopBar(
    state: StudioUiState,
    onDestinationChange: (StudioDestination) -> Unit,
    onSwitchArtboard: (String) -> Unit,
    onAddArtboard: (Artboard) -> Unit,
    onDeleteArtboard: (String) -> Unit,
    onDeleteSelected: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSheet: (SheetTab) -> Unit,
    onOpenFrame: () -> Unit = {},
    onDuplicateSelected: () -> Unit,
    onZoomFit: () -> Unit,
    onZoomOut: () -> Unit = {},
    onZoomIn: () -> Unit = {},
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onOpenBoard: (String) -> Unit,
    onCreateBoard: () -> Unit,
    onCreateBoardFromTemplate: (com.example.inkstudio.data.BoardTemplate) -> Unit = { onCreateBoard() },
    onRenameBoard: (String, String) -> Unit,
    onDuplicateBoard: (String) -> Unit,
    onDeleteBoard: (String) -> Unit,
    onOpenBoardLink: (String) -> Unit,
    onToggleTimelinePocket: () -> Unit,
    onSelectTool: (ToolId) -> Unit = {},
    onSaveAs: () -> Unit = {},
    onOpenBoardFile: () -> Unit = {},
    onExportBoardFile: () -> Unit = {},
    onExportBoardById: (String) -> Unit = { onExportBoardFile() },
    onExportPoster: () -> Unit = {},
    onExportSvg: () -> Unit = {},
    onOpenWheelSettings: () -> Unit = {},
    onToggleFocusMode: () -> Unit = {},
    onToggleGridMode: (() -> Unit)? = null,
    showArtboards: Boolean,
    onShowArtboardsChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showBoards by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var importMode by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cloudState by BoardCloud.uiState.collectAsStateWithLifecycle()
    val surface = chromeSurface(state.themeDark)
    val ink = chromeInk(state.themeDark)
    val muted = chromeMuted(state.themeDark)
    val line = chromeLine(state.themeDark)

    Column(modifier = modifier.fillMaxWidth()) {
        SiteChromeBar(
            themeDark = state.themeDark,
            onWordmarkClick = { onDestinationChange(StudioDestination.CANVAS) },
            onStudioClick = { onDestinationChange(StudioDestination.CANVAS) },
            onExploreClick = { onDestinationChange(StudioDestination.CATALOGUE) },
            onThemeToggle = onToggleTheme
        )
        BoardPhoneHeader(
            state = state,
            importMode = importMode,
            onBack = { showBoards = true },
            onBoardNameClick = onOpenFrame,
            onToggleTheme = onToggleTheme,
            onExport = {
                // Web TopBar: the download icon exports the poster directly.
                if (importMode) onToggleSheet(SheetTab.IMAGES) else onExportPoster()
            },
            onModeToggle = { importMode = !importMode },
            onShare = { onToggleSheet(SheetTab.SHARE) },
            onMore = { showMoreMenu = !showMoreMenu },
            moreMenu = {
                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                    scrollState = rememberScrollState(),
                    containerColor = surface
                ) {
                    @Composable
                    fun MenuItem(
                        icon: ImageVector,
                        label: String,
                        trailing: String? = null,
                        enabled: Boolean = true,
                        action: () -> Unit
                    ) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = muted,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            text = {
                                Text(
                                    text = label,
                                    fontFamily = Jakarta,
                                    fontSize = 12.5.sp,
                                    color = ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            trailingIcon = if (trailing != null) {
                                {
                                    Text(
                                        text = trailing,
                                        fontFamily = Mono,
                                        fontSize = 11.sp,
                                        color = muted,
                                        maxLines = 1
                                    )
                                }
                            } else {
                                null
                            },
                            enabled = enabled,
                            onClick = { showMoreMenu = false; action() }
                        )
                    }
                    MenuItem(Icons.Rounded.Save, "Save") { onSave() }
                    MenuItem(Icons.Rounded.SaveAs, "Save as…") { onSaveAs() }
                    MenuItem(
                        icon = Icons.Rounded.FitScreen,
                        label = "Fit Board",
                        trailing = "${(state.viewport.zoom * 100).roundToInt()}%"
                    ) { onZoomFit() }
                    MenuItem(Icons.Rounded.ZoomOut, "Zoom out") { onZoomOut() }
                    MenuItem(Icons.Rounded.ZoomIn, "Zoom in") { onZoomIn() }
                    MenuItem(Icons.Rounded.Fullscreen, "Focus mode") { onToggleFocusMode() }
                    if (onToggleGridMode != null) {
                        val gridOn = state.gridMode != GridMode.NONE
                        MenuItem(
                            icon = if (gridOn) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                            label = "Grid Mode",
                            trailing = if (gridOn) "ON" else "OFF"
                        ) { onToggleGridMode() }
                    }
                    HorizontalDivider(color = line)
                    MenuItem(Icons.Rounded.Layers, "Layers (${state.nodes.size})") { onToggleSheet(SheetTab.LAYERS) }
                    MenuItem(Icons.Rounded.Animation, "Motion & Export") { onToggleSheet(SheetTab.MOTION) }
                    MenuItem(Icons.Rounded.Image, "Export poster") { onExportPoster() }
                    MenuItem(Icons.Rounded.Code, "Export SVG") { onExportSvg() }
                    MenuItem(Icons.Rounded.Download, "Save board file") { onExportBoardFile() }
                    MenuItem(Icons.Rounded.FileOpen, "Open board file") { onOpenBoardFile() }
                    MenuItem(Icons.Rounded.Settings, "Wheel settings") { onOpenWheelSettings() }
                    HorizontalDivider(color = line)
                    MenuItem(
                        icon = if (state.themeDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        label = if (state.themeDark) "Light mode" else "Dark mode"
                    ) { onToggleTheme() }
                    if (cloudState.account.isSignedIn) {
                        val cloudIcon = when (cloudState.status) {
                            CloudSyncStatus.SYNCING -> Icons.Rounded.CloudSync
                            CloudSyncStatus.SYNCED -> Icons.Rounded.CloudDone
                            CloudSyncStatus.OFFLINE, CloudSyncStatus.SIGNED_OUT -> Icons.Rounded.CloudOff
                        }
                        MenuItem(
                            icon = cloudIcon,
                            label = cloudState.account.displayLabel.ifBlank {
                                stringResource(R.string.cloud_account_fallback)
                            },
                            trailing = stringResource(R.string.cloud_sign_out),
                            enabled = !cloudState.busy
                        ) {
                            scope.launch { BoardCloud.signOut(context) }
                        }
                    } else {
                        MenuItem(
                            icon = Icons.Rounded.CloudQueue,
                            label = if (cloudState.busy) {
                                stringResource(R.string.cloud_signing_in)
                            } else {
                                stringResource(R.string.cloud_sign_in_google)
                            },
                            enabled = !cloudState.busy
                        ) {
                            scope.launch { BoardCloud.signInWithGoogle(context) }
                        }
                    }
                }
            }
        )
    }

    if (showBoards) {
        ModalBottomSheet(
            onDismissRequest = { showBoards = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = surface,
            dragHandle = { MockupSheetHandle() }
        ) {
            BoardsSheetContent(
                state = state,
                onOpenBoard = { id -> showBoards = false; onOpenBoard(id) },
                onCreateBoard = onCreateBoard,
                onCreateBoardFromTemplate = { tpl -> showBoards = false; onCreateBoardFromTemplate(tpl) },
                onRenameBoard = onRenameBoard,
                onDuplicateBoard = onDuplicateBoard,
                onDeleteBoard = onDeleteBoard,
                onOpenBoardLink = { link -> showBoards = false; onOpenBoardLink(link) },
                onOpenBoardFile = { showBoards = false; onOpenBoardFile() },
                onExportBoardFile = { showBoards = false; onExportBoardFile() },
                onExportBoardById = { id -> showBoards = false; onExportBoardById(id) },
                onToggleTheme = onToggleTheme
            )
        }
    }
    if (showArtboards) {
        ModalBottomSheet(
            onDismissRequest = { onShowArtboardsChange(false) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = surface,
            dragHandle = { MockupSheetHandle() }
        ) {
            ArtboardsSheetContent(
                state = state,
                onSwitchArtboard = onSwitchArtboard,
                onAddArtboard = onAddArtboard,
                onDeleteArtboard = onDeleteArtboard,
                onFit = onZoomFit
            )
        }
    }
}

/* -------------------------------------------------- web board chrome pieces */

/** Web App.tsx asset yard tab: right edge, top 38%, 32x36, rounded-l-xl. */
@Composable
fun AssetYardTab(
    themeDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val line = chromeLine(themeDark)
    val ink = chromeInk(themeDark)
    val shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)
    // Web uses bg-surface/90 + backdrop-blur over the paragraph. A translucent
    // fill lets the text bleed through on native, so paint the blurred result
    // opaque: lighter over the white pill on the left, surface tone at the edge.
    val background: Brush = if (themeDark) {
        Brush.horizontalGradient(
            0f to Color(0xFF2B2C2E),
            0.66f to Color(0xFF2A2B2D),
            1f to Color(0xFF1D1E21)
        )
    } else {
        Brush.horizontalGradient(0f to Color(0xFFF4F4F4), 1f to Color(0xFFECECEC))
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(y = maxHeight * 0.38f)
                .size(width = 32.dp, height = 36.dp)
                .clip(shape)
                .background(background)
                .border(1.dp, line, shape)
                .clickable(onClick = onClick)
                .clearAndSetSemantics { contentDescription = "Open asset yard" }
                .testTag("asset_yard_tab"),
            contentAlignment = Alignment.Center
        ) {
            ImageGlyph(sizeDp = 15.dp, color = ink, strokeWidth = 1.75f)
        }
    }
}

/**
 * Web VectorCanvas artboard tags: active artboard gets the accent label chip
 * (16 + label.length * 6.2 wide, 24 high, radius 7) plus the 24px add chip 6px
 * to its right. Both hang 26px above the outer mockup frame (screen + bezel
 * + buttons), start at its left edge, and are pushed below the 74px
 * canvas-local header guard.
 */
@Composable
private fun ArtboardTagChip(
    label: String,
    widthDp: Float,
    background: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    borderColor: Color? = null
) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = modifier
            .size(widthDp.dp, 24.dp)
            .clip(shape)
            .background(background)
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, shape) else Modifier)
    ) {
        Text(
            text = label,
            fontFamily = Mono,
            fontSize = 11.sp,
            lineHeight = 14.96.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.4.sp,
            color = textColor,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 8.dp)
        )
    }
}

@Composable
fun ArtboardTagRow(
    state: StudioUiState,
    onTagClick: (String) -> Unit,
    onAddArtboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val accent = when (state.wheelPalette) {
        WheelPalette.GOO -> Color(0xFFC9A6E8)
        WheelPalette.THERMAL -> Color(0xFFF59E0B)
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthDp = constraints.maxWidth / density.density
        val heightDp = constraints.maxHeight / density.density
        val activeBoard = state.artboard
        val zoom = state.viewport.zoom
        val label = (activeBoard.name.split(' ').firstOrNull() ?: "AB").uppercase()
        val tagW = 16f + label.length * 6.2f
        val boardTop = canvasWorldToScreen(
            CanvasPoint(activeBoard.x, activeBoard.y),
            state.viewport,
            activeBoard,
            widthDp,
            heightDp
        )
        val activeMargins = DeviceFrames.forArtboard(activeBoard.device, activeBoard.deviceFinish)
            ?.let { DeviceFrames.margins(it) }
        val activeLift = zoom * (activeMargins?.top ?: 0f)
        val activeLeftShift = zoom * (activeMargins?.left ?: 0f)
        val tagScreenY = boardTop.y - activeLift - 26f
        val tagPush = if (tagScreenY < 74f) (74f - tagScreenY).roundToInt().toFloat() else 0f
        val tagTop = tagScreenY + tagPush
        val left = boardTop.x - activeLeftShift
        // Other artboards (if any) keep the same hanging placement, neutral ink.
        state.artboards.filter { it.id != activeBoard.id }.forEach { ab ->
            val otherTop = canvasWorldToScreen(
                CanvasPoint(ab.x, ab.y),
                state.viewport,
                activeBoard,
                widthDp,
                heightDp
            )
            val otherMargins = DeviceFrames.forArtboard(ab.device, ab.deviceFinish)
                ?.let { DeviceFrames.margins(it) }
            val otherLift = zoom * (otherMargins?.top ?: 0f)
            val otherLeftShift = zoom * (otherMargins?.left ?: 0f)
            val otherTagScreenY = otherTop.y - otherLift - 26f
            val otherPush = if (otherTagScreenY < 74f) (74f - otherTagScreenY).roundToInt().toFloat() else 0f
            val otherLabel = (ab.name.split(' ').firstOrNull() ?: "AB").uppercase()
            val otherW = 16f + otherLabel.length * 6.2f
            val otherChipW = maxOf(otherW, 48f)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            ((otherTop.x - otherLeftShift) * density.density).roundToInt(),
                            ((otherTagScreenY + otherPush - 12f) * density.density).roundToInt()
                        )
                    }
                    .size(otherChipW.dp, 48.dp)
                    .clickable { onTagClick(ab.id) }
            ) {
                ArtboardTagChip(
                    label = otherLabel,
                    widthDp = otherChipW,
                    background = Color(0xFF2C2C31),
                    textColor = Color(0xFFA8A5AF),
                    borderColor = Color(0x1FFFFFFF),
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            }
        }
        val chipW = maxOf(tagW, 48f)
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (left * density.density).roundToInt(),
                        ((tagTop - 12f) * density.density).roundToInt()
                    )
                }
                .size(width = (chipW + 6f + 24f).dp, height = 48.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(chipW.dp, 48.dp)
                    .clickable { onTagClick(activeBoard.id) }
                    .testTag("artboard_tag_active")
            ) {
                ArtboardTagChip(
                    label = label,
                    widthDp = chipW,
                    background = accent,
                    textColor = Color(0xFF13151A),
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            }
            Box(
                modifier = Modifier
                    .offset(x = (chipW + 6f).dp)
                    .align(Alignment.CenterStart)
                    .size(24.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFF2C2C31))
                    .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(7.dp))
                    .clickable(onClick = onAddArtboard)
                    .testTag("artboard_add_chip")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val px = 1.dp.toPx()
                    drawLine(
                        color = accent,
                        start = Offset(6f * px, 12f * px),
                        end = Offset(18f * px, 12f * px),
                        strokeWidth = 2f * px,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = accent,
                        start = Offset(12f * px, 6f * px),
                        end = Offset(12f * px, 18f * px),
                        strokeWidth = 2f * px,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
