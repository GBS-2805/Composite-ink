package com.example.inkstudio.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.BoardMeta
import com.example.inkstudio.viewmodel.StudioUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun modifiedLabel(ts: Long): String {
    if (ts <= 0L) return "Not saved yet"
    val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    return "Saved ${fmt.format(Date(ts))}"
}

@Composable
fun BoardsSheetContent(
    state: StudioUiState,
    onOpenBoard: (String) -> Unit,
    onCreateBoard: () -> Unit,
    onRenameBoard: (String, String) -> Unit,
    onDuplicateBoard: (String) -> Unit,
    onDeleteBoard: (String) -> Unit,
    onOpenBoardLink: (String) -> Unit
) {
    var menuId by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<BoardMeta?>(null) }
    var deleteTarget by remember { mutableStateOf<BoardMeta?>(null) }
    var linkOpen by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var linkDraft by remember { mutableStateOf("") }
    val sorted = state.boards.sortedByDescending { it.savedAt }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 560.dp)
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
            .testTag("boards_sheet"),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text("BOARDS", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
            Text("Your boards.", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                "${state.boards.size} board${if (state.boards.size == 1) "" else "s"} · each name is a file on this phone",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
        }

        items(sorted, key = { it.id }) { board ->
            val active = board.id == state.activeBoardId
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth().testTag("board_row_${board.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).clickable { onOpenBoard(board.id) }.padding(vertical = 2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                board.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (active) {
                                Spacer(Modifier.size(5.dp))
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Open board",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            "${board.width.toInt()} × ${board.height.toInt()} · ${board.artboardCount} artboard${if (board.artboardCount == 1) "" else "s"}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            modifiedLabel(board.savedAt),
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { menuId = board.id },
                            modifier = Modifier.testTag("board_menu_${board.id}")
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Board options", modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(expanded = menuId == board.id, onDismissRequest = { menuId = null }) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                text = { Text("Rename") },
                                onClick = {
                                    menuId = null
                                    draft = board.name
                                    renameTarget = board
                                },
                                modifier = Modifier.testTag("board_rename")
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                text = { Text("Duplicate") },
                                onClick = {
                                    menuId = null
                                    onDuplicateBoard(board.id)
                                },
                                modifier = Modifier.testTag("board_duplicate")
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menuId = null
                                    deleteTarget = board
                                },
                                modifier = Modifier.testTag("board_delete")
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onCreateBoard,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("board_new")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("New board")
            }
        }
        item {
            OutlinedButton(
                onClick = { linkOpen = true },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("board_open_link")
            ) {
                Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("Open board link")
            }
        }
        item {
            Text(
                "A board link carries a copy of the board. It never changes the board it came from.",
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    renameTarget?.let { board ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename board") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(60) },
                    label = { Text("Board name") },
                    singleLine = true,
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
                ) { Text("Save name") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { board ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete board?") },
            text = { Text("Delete “${board.name}”? This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBoard(board.id)
                        deleteTarget = null
                    },
                    modifier = Modifier.testTag("board_delete_confirm")
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Keep board") } }
        )
    }

    if (linkOpen) {
        AlertDialog(
            onDismissRequest = { linkOpen = false },
            title = { Text("Open board link") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Paste a Motion Lab board link.", fontSize = 12.sp)
                    OutlinedTextField(
                        value = linkDraft,
                        onValueChange = { linkDraft = it },
                        placeholder = { Text("motionlab://board#board=…") },
                        minLines = 2,
                        maxLines = 4,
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
                    modifier = Modifier.testTag("board_link_open_action")
                ) { Text("Open") }
            },
            dismissButton = { TextButton(onClick = { linkOpen = false }) { Text("Cancel") } }
        )
    }
}
