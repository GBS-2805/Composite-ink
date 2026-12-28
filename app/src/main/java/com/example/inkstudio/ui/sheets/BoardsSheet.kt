package com.example.inkstudio.ui.sheets

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.inkstudio.ui.theme.DottedIcon
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.inkstudio.data.BoardCloud
import com.example.inkstudio.data.BoardIndex
import com.example.inkstudio.data.BoardMeta
import com.example.inkstudio.data.BoardStore
import com.example.inkstudio.data.BoardTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.MockupMono
import com.example.inkstudio.ui.theme.MockupPill
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.ui.theme.PhotoLightPaper
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.min

private fun modifiedLabel(ts: Long): String {
    if (ts <= 0L) return "Not saved yet"
    val saved = Calendar.getInstance().apply { timeInMillis = ts }
    val now = Calendar.getInstance()
    val sameDay = saved.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
        saved.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
    val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(ts))
    return if (sameDay) "Modified today, $time"
    else "Modified " + SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(ts))
}

/**
 * Rebuilt from `public/mockups/native/home.html` ("Boards home").
 *
 * Header, one row per real board with a generated thumbnail, name, meta line,
 * artboard count, round theme toggle and the three-dot menu, then the New
 * board row. No emoji: every mark is from the app's Material icon set.
 */
@Composable
fun BoardsSheetContent(
    state: StudioUiState,
    onOpenBoard: (String) -> Unit,
    onCreateBoard: () -> Unit,
    onCreateBoardFromTemplate: (BoardTemplate) -> Unit = { onCreateBoard() },
    onRenameBoard: (String, String) -> Unit,
    onDuplicateBoard: (String) -> Unit,
    onDeleteBoard: (String) -> Unit,
    onOpenBoardLink: (String) -> Unit,
    onOpenBoardFile: () -> Unit = {},
    onExportBoardFile: () -> Unit = {},
    onExportBoardById: (String) -> Unit = { onExportBoardFile() },
    onToggleTheme: () -> Unit = {}
) {
    var menuId by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<BoardMeta?>(null) }
    var deleteTarget by remember { mutableStateOf<BoardMeta?>(null) }
    var linkOpen by remember { mutableStateOf(false) }
    var templatesOpen by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var linkDraft by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cloudState by BoardCloud.uiState.collectAsStateWithLifecycle()
    var localIndex by remember { mutableStateOf<BoardIndex?>(null) }

    LaunchedEffect(Unit) {
        BoardCloud.refreshAuthState(context)
        localIndex = withContext(Dispatchers.IO) { BoardStore.readIndex(context) }
        if (BoardCloud.uiState.value.account.isSignedIn) {
            BoardCloud.pullAndMergeAsync(context)
        }
    }

    LaunchedEffect(cloudState.revision, state.boards) {
        localIndex = withContext(Dispatchers.IO) { BoardStore.readIndex(context) }
    }

    val effectiveBoards = remember(state.boards, localIndex) {
        val disk = localIndex?.boards
        if (disk != null && disk.isNotEmpty()) disk else state.boards
    }
    val sorted = effectiveBoards.sortedByDescending { it.savedAt }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val active = effectiveBoards.firstOrNull { it.id == state.activeBoardId }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 700.dp)
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .testTag("boards_sheet"),
        contentPadding = PaddingValues(top = 2.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "Boards",
                    fontFamily = Jakarta,
                    fontSize = 34.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.9).sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                MockupMono(
                    text = "${sorted.size} BOARD${if (sorted.size == 1) "" else "S"}",
                    size = 12.sp,
                    tracking = 1.1.sp,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }
        }

        item(key = "cloud_sync_row") {
            BoardsCloudRow(
                cloudState = cloudState,
                onSignInClick = {
                    scope.launch { BoardCloud.signInWithGoogle(context) }
                },
                onSignOutClick = {
                    scope.launch { BoardCloud.signOut(context) }
                },
                onRetrySyncClick = {
                    BoardCloud.pullAndMergeAsync(context)
                }
            )
        }

        items(sorted, key = { it.id }) { board ->
            BoardRow(
                board = board,
                isActive = board.id == state.activeBoardId,
                state = state,
                dark = dark,
                onOpen = { onOpenBoard(board.id) },
                onToggleTheme = onToggleTheme,
                onMenu = { menuId = board.id },
                menuOpen = menuId == board.id,
                onDismissMenu = { menuId = null },
                onRename = {
                    menuId = null
                    draft = board.name
                    renameTarget = board
                },
                onDuplicate = {
                    menuId = null
                    onDuplicateBoard(board.id)
                },
                onExportJson = {
                    menuId = null
                    onExportBoardById(board.id)
                },
                onDelete = {
                    menuId = null
                    deleteTarget = board
                }
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .background(Color.Transparent, RoundedCornerShape(18.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .clickable { templatesOpen = true }
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("board_new"),
                horizontalArrangement = Arrangement.spacedBy(13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    DottedIcon(
                        name = "plus",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "New board",
                        fontFamily = Jakarta,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    MockupMono(
                        text = "choose a blank canvas or starter template",
                        size = 11.5.sp,
                        tracking = 0.3.sp,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .clickable { onExportBoardFile() }
                        .padding(horizontal = 12.dp)
                        .testTag("board_save_json"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DottedIcon(
                        name = "download",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Save JSON",
                        fontFamily = Jakarta,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .clickable { onOpenBoardFile() }
                        .padding(horizontal = 12.dp)
                        .testTag("board_open_json"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DottedIcon(
                        name = "upload",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Open JSON",
                        fontFamily = Jakarta,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { linkOpen = true }
                    .padding(horizontal = 4.dp, vertical = 10.dp)
                    .testTag("board_open_link"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DottedIcon(
                    name = "link",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Open board link",
                    fontFamily = Jakarta,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MockupMono(
                    text = "PASTE A LINK",
                    size = 11.sp,
                    tracking = 0.7.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, start = 2.dp, end = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MockupMono(
                    text = if ((active?.savedAt ?: 0L) > 0L) "ALL CHANGES SAVED" else "NOT SAVED YET",
                    size = 11.sp,
                    tracking = 0.8.sp
                )
                MockupMono(
                    text = "${sorted.size} BOARD${if (sorted.size == 1) "" else "S"} · LOCAL",
                    size = 11.sp,
                    tracking = 0.8.sp
                )
            }
        }
    }

    renameTarget?.let { board ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            title = { Text("Rename board", fontFamily = Jakarta, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(60) },
                    label = { Text("Board name", fontSize = 13.5.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.fillMaxWidth().testTag("board_rename_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = draft.trim()
                        if (name.isNotEmpty()) onRenameBoard(board.id, name)
                        renameTarget = null
                    },
                    enabled = draft.trim().isNotEmpty(),
                    modifier = Modifier.testTag("board_rename_save")
                ) { Text("Save name", fontFamily = Jakarta, fontSize = 12.5.sp) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel", fontFamily = Jakarta, fontSize = 12.5.sp)
                }
            }
        )
    }

    deleteTarget?.let { board ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            title = { Text("Delete board?", fontFamily = Jakarta, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) },
            text = {
                Text(
                    "Delete “${board.name}”? This cannot be undone.",
                    fontFamily = Jakarta,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBoard(board.id)
                        deleteTarget = null
                    },
                    modifier = Modifier.testTag("board_delete_confirm")
                ) { Text("Delete", color = MaterialTheme.colorScheme.error, fontFamily = Jakarta, fontSize = 12.5.sp) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Keep board", fontFamily = Jakarta, fontSize = 12.5.sp)
                }
            }
        )
    }

    if (templatesOpen) {
        AlertDialog(
            onDismissRequest = { templatesOpen = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    "Choose a starter",
                    fontFamily = Jakarta,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BoardTemplate.entries.forEach { tpl ->
                        val accent = parseHexColor(tpl.accentHex, MaterialTheme.colorScheme.primary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                .clickable {
                                    templatesOpen = false
                                    onCreateBoardFromTemplate(tpl)
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("board_template_${tpl.id}"),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(accent.copy(alpha = 0.22f), RoundedCornerShape(7.dp))
                                    .border(1.2.dp, accent, RoundedCornerShape(7.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tpl.title,
                                    fontFamily = Jakarta,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tpl.subtitle,
                                    fontFamily = Jakarta,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { templatesOpen = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", fontFamily = Jakarta, fontSize = 14.sp)
                }
            }
        )
    }

    if (linkOpen) {
        AlertDialog(
            onDismissRequest = { linkOpen = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            title = { Text("Open board link", fontFamily = Jakarta, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Paste an Ink Studio board link.",
                        fontFamily = Jakarta,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = linkDraft,
                        onValueChange = { linkDraft = it },
                        placeholder = { Text("motionlab://board#board=…", fontSize = 12.sp) },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.fillMaxWidth().testTag("board_link_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onOpenBoardLink(linkDraft)
                        linkOpen = false
                        linkDraft = ""
                    },
                    enabled = linkDraft.isNotBlank(),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("board_link_open_action")
                ) { Text("Open", fontFamily = Jakarta, fontSize = 14.sp) }
            },
            dismissButton = {
                TextButton(onClick = { linkOpen = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel", fontFamily = Jakarta, fontSize = 14.sp)
                }
            }
        )
    }
}

@Composable
private fun BoardRow(
    board: BoardMeta,
    isActive: Boolean,
    state: StudioUiState,
    dark: Boolean,
    onOpen: () -> Unit,
    onToggleTheme: () -> Unit,
    onMenu: () -> Unit,
    menuOpen: Boolean,
    onDismissMenu: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onExportJson: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .padding(start = 11.dp, top = 11.dp, bottom = 11.dp, end = 6.dp)
            .testTag("board_row_${board.id}"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BoardThumbnail(
            board = board,
            isActive = isActive,
            state = state,
            dark = dark
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = board.name,
                fontFamily = Jakarta,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.3).sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = modifiedLabel(board.savedAt),
                fontFamily = Jakarta,
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(top = 4.dp)
            )
            MockupMono(
                text = "${board.artboardCount} ARTBOARD${if (board.artboardCount == 1) "" else "S"} · " +
                    "${board.width.toInt()} × ${board.height.toInt()}",
                size = 11.sp,
                tracking = 0.8.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        IconButton(
            onClick = onToggleTheme,
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("boards_theme_toggle")
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.tertiary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                DottedIcon(
                    name = if (dark) "sun" else "moon",
                    contentDescription = if (dark) "Switch to light theme" else "Switch to dark theme",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Box {
            IconButton(
                onClick = onMenu,
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("board_menu_${board.id}")
            ) {
                DottedIcon(
                    name = "more",
                    contentDescription = "Board options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = onDismissMenu,
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = 2.dp,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                DropdownMenuItem(
                    leadingIcon = { DottedIcon(name = "pencil", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface) },
                    text = { Text("Rename", fontSize = 14.sp) },
                    onClick = onRename,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("board_rename")
                )
                DropdownMenuItem(
                    leadingIcon = { DottedIcon(name = "copy", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface) },
                    text = { Text("Duplicate", fontSize = 14.sp) },
                    onClick = onDuplicate,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("board_duplicate")
                )
                DropdownMenuItem(
                    leadingIcon = { DottedIcon(name = "download", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface) },
                    text = { Text("Export JSON", fontSize = 14.sp) },
                    onClick = onExportJson,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("board_export_json")
                )
                DropdownMenuItem(
                    leadingIcon = {
                        DottedIcon(name = "trash", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error)
                    },
                    text = { Text("Delete", color = MaterialTheme.colorScheme.error, fontSize = 14.sp) },
                    onClick = onDelete,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("board_delete")
                )
            }
        }
    }
}

/** 56 dp thumbnail generated from the board's real size and, when open, its real nodes. */
@Composable
private fun BoardThumbnail(
    board: BoardMeta,
    isActive: Boolean,
    state: StudioUiState,
    dark: Boolean
) {
    val paper = PhotoLightPaper
    Box(
        modifier = Modifier
            .size(56.dp)
            .background(if (dark) Color(0xFF232326) else Color(0xFFF6F3EC), RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        BoxWithDots()
        Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
            val w = board.width.takeIf { it > 0f } ?: 390f
            val h = board.height.takeIf { it > 0f } ?: 700f
            val scale = min(size.width / w, size.height / h)
            val ow = w * scale
            val oh = h * scale
            val ox = (size.width - ow) / 2f
            val oy = (size.height - oh) / 2f
            drawRect(
                color = paper,
                topLeft = Offset(ox, oy),
                size = Size(ow, oh)
            )
            drawRect(
                color = Color(0x33121211),
                topLeft = Offset(ox, oy),
                size = Size(ow, oh),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
            )
            if (isActive) {
                clipRect(ox, oy, ox + ow, oy + oh) {
                    state.nodes
                        .filter { (it.artboardId.ifBlank { state.artboard.id }) == state.artboard.id && it.visible }
                        .forEach { node ->
                            val fill = node.fill.gradient?.stops?.firstOrNull()?.colorHex ?: node.fill.solidHex
                            drawRect(
                                color = parseHexColor(fill, Color(0xFFF59E0B)).copy(alpha = node.opacity.coerceIn(0f, 1f)),
                                topLeft = Offset(ox + node.x * scale, oy + node.y * scale),
                                size = Size(
                                    (node.width * scale).coerceAtLeast(1f),
                                    (node.height * scale).coerceAtLeast(1f)
                                )
                            )
                        }
                }
            }
        }
    }
}

@Composable
private fun BoxWithDots() {
    val dot = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f)
    Canvas(modifier = Modifier.fillMaxSize()) {
        var x = 3.dp.toPx()
        while (x < size.width) {
            var y = 3.dp.toPx()
            while (y < size.height) {
                drawCircle(dot, radius = 0.85.dp.toPx(), center = Offset(x, y))
                y += 6.dp.toPx()
            }
            x += 6.dp.toPx()
        }
    }
}
