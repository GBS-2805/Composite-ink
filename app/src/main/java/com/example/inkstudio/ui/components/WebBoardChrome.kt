package com.example.inkstudio.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import com.example.inkstudio.ui.theme.DottedIcon
import com.example.inkstudio.ui.theme.DottedIconButton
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

/* --------------------------------------------------------------- site bar */

/** One tab in the flat app bar: dotted icon + label, lavender pill when active. */
@Composable
private fun ModeCapsuleTab(
    label: String,
    icon: String,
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
            DottedIcon(
                name = icon,
                modifier = Modifier.size(17.dp),
                tint = if (active) activeInk else muted
            )
            Spacer(Modifier.width(6.dp))
            FitText(
                text = label,
                fontFamily = Jakarta,
                fontSize = 13.5.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                color = if (active) activeInk else muted,
                minFontSize = 6.sp,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}

/**
 * Dotted brand app bar: flat bar, one hairline under it. Wordmark with the dotted mark,
 * Studio (lavender pill, dotted layers), Explore (dotted spark) and a flat hairline theme
 * button. Height stays 57 dp (56 dp row + 1 dp hairline): DeviceFramesTest relies on it.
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
    val activeBg = if (themeDark) Color(0xFFE2B6F6) else Color(0xFFB583CE)
    val activeInk = if (themeDark) Color(0xFF24152E) else Color(0xFF2A1735)
    val mark = if (themeDark) Color(0xFFE2B6F6) else Color(0xFF121211)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(chromeCanvas(themeDark))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            .testTag("site_chrome")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = 16.dp, end = 12.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1.25f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onWordmarkClick)
                    .padding(horizontal = 2.dp)
                    .testTag("site_wordmark"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                DottedIcon(name = "spark", modifier = Modifier.size(17.dp), tint = mark)
                FitText(
                    text = "Ink Studio",
                    fontFamily = Jakarta,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.15).sp,
                    color = ink,
                    minFontSize = 6.sp,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            ModeCapsuleTab(
                label = "Studio",
                icon = "layers",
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
                icon = "spark",
                active = false,
                activeBg = activeBg,
                activeInk = activeInk,
                muted = muted,
                tag = "site_tab_explore",
                onClick = onExploreClick,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            DottedIconButton(
                name = if (themeDark) "sun" else "moon",
                description = if (themeDark) "Switch to light mode" else "Switch to dark mode",
                onClick = onThemeToggle,
                tag = "site_theme_button",
                size = 40.dp,
                circle = 34.dp,
                iconSize = 17.dp,
                tint = ink,
                border = line
            )
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(line))
    }
}

/* ------------------------------------------------------ phone board header */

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
        DottedIconButton(
            name = "back",
            description = "Back",
            onClick = onBack,
            tag = "top_back_button",
            tint = ink,
            border = line
        )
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
            DottedIconButton(
                name = if (dark) "sun" else "moon",
                description = if (dark) "Switch to light mode" else "Switch to dark mode",
                onClick = onToggleTheme,
                tag = "top_theme_button",
                tint = ink,
                border = line
            )
            DottedIconButton(
                name = if (importMode) "upload" else "download",
                description = if (importMode) "Import image onto board" else "Export poster",
                onClick = onExport,
                tag = "top_export_button",
                tint = ink,
                border = line
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onModeToggle)
                    .semantics { contentDescription = "Toggle import mode" }
                    .testTag("top_mode_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(1.dp, line, CircleShape),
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
            }
            DottedIconButton(
                name = "upload",
                description = "Share poster",
                onClick = onShare,
                tag = "top_share_button",
                tint = ink,
                border = line
            )
            Box {
                DottedIconButton(
                    name = "more",
                    description = "More studio actions",
                    onClick = onMore,
                    tag = "top_more_button",
                    tint = ink,
                    border = line
                )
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
            onExploreClick = { onDestinationChange(StudioDestination.EXPLORE) },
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
                // Dotted / lighter menu: flat surface, hairline, compact rows, dotted icon each.
                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                    scrollState = rememberScrollState(),
                    shape = RoundedCornerShape(16.dp),
                    containerColor = surface,
                    tonalElevation = 0.dp,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, line)
                ) {
                    @Composable
                    fun MenuItem(
                        icon: String,
                        label: String,
                        trailing: String? = null,
                        enabled: Boolean = true,
                        action: () -> Unit
                    ) {
                        DropdownMenuItem(
                            leadingIcon = {
                                DottedIcon(
                                    name = icon,
                                    modifier = Modifier.size(18.dp),
                                    tint = if (enabled) muted else muted.copy(alpha = 0.4f)
                                )
                            },
                            text = {
                                Text(
                                    text = label,
                                    fontFamily = Jakarta,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (enabled) ink else ink.copy(alpha = 0.4f),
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
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier.heightIn(min = 44.dp),
                            onClick = { showMoreMenu = false; action() }
                        )
                    }
                    MenuItem("save", "Save") { onSave() }
                    MenuItem("save-as", "Save as…") { onSaveAs() }
                    MenuItem(
                        icon = "fit",
                        label = "Fit Board",
                        trailing = "${(state.viewport.zoom * 100).roundToInt()}%"
                    ) { onZoomFit() }
                    MenuItem("zoom-out", "Zoom out") { onZoomOut() }
                    MenuItem("zoom-in", "Zoom in") { onZoomIn() }
                    MenuItem("focus", "Focus mode") { onToggleFocusMode() }
                    if (onToggleGridMode != null) {
                        val gridOn = state.gridMode != GridMode.NONE
                        MenuItem(
                            icon = "grid",
                            label = "Grid Mode",
                            trailing = if (gridOn) "ON" else "OFF"
                        ) { onToggleGridMode() }
                    }
                    HorizontalDivider(color = line)
                    MenuItem("layers", "Layers (${state.nodes.size})") { onToggleSheet(SheetTab.LAYERS) }
                    MenuItem("motion", "Motion & Export") { onToggleSheet(SheetTab.MOTION) }
                    MenuItem("download", "Export poster") { onExportPoster() }
                    MenuItem("trace", "Export SVG") { onExportSvg() }
                    MenuItem("save", "Save board file") { onExportBoardFile() }
                    MenuItem("upload", "Open board file") { onOpenBoardFile() }
                    MenuItem("gear", "Wheel settings") { onOpenWheelSettings() }
                    HorizontalDivider(color = line)
                    MenuItem(
                        icon = if (state.themeDark) "sun" else "moon",
                        label = if (state.themeDark) "Light mode" else "Dark mode"
                    ) { onToggleTheme() }
                    if (cloudState.account.isSignedIn) {
                        MenuItem(
                            icon = "cloud",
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
                            icon = "cloud",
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
    // Dotted / lighter: flat surface and a hairline, no glass or gradient.
    val background = if (themeDark) Color(0xFF17181B) else Color(0xFFFFFFFF)
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(y = maxHeight * 0.38f)
                .padding(end = 12.dp)
                .size(width = 32.dp, height = 40.dp)
                .clip(shape)
                .background(background)
                .border(1.dp, line, shape)
                .clickable(onClick = onClick)
                .clearAndSetSemantics { contentDescription = "Open asset yard" }
                .testTag("asset_yard_tab"),
            contentAlignment = Alignment.Center
        ) {
            DottedIcon(name = "eye", modifier = Modifier.size(16.dp), tint = ink)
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
