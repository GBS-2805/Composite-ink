package com.example.inkstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.StudioDestination
import com.example.inkstudio.viewmodel.StudioUiState

@Composable
fun StudioTopBar(
    state: StudioUiState,
    onDestinationChange: (StudioDestination) -> Unit,
    onSelectArtboard: (Artboard) -> Unit,
    onDeleteSelected: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSheet: (SheetTab) -> Unit,
    onDuplicateSelected: () -> Unit,
    onZoomFit: () -> Unit,
    onToggleTimelinePocket: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showBoardMenu by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Destination Switcher Pill: Canvas | Bench | Catalogue
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            shadowElevation = 4.dp,
            modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val tabs = listOf(
                    Triple(StudioDestination.CANVAS, "Canvas", "nav_canvas"),
                    Triple(StudioDestination.BENCH, "Bench", "nav_bench"),
                    Triple(StudioDestination.CATALOGUE, "Catalogue", "nav_catalogue")
                )
                tabs.forEach { (dest, label, tag) ->
                    val selected = state.destination == dest
                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { onDestinationChange(dest) }
                            .padding(horizontal = 11.dp)
                            .testTag(tag),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Right Utility Actions Pill
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            shadowElevation = 4.dp,
            modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.destination == StudioDestination.CANVAS) {
                    if (state.selectedIds.isNotEmpty()) {
                        IconButton(
                            onClick = onDeleteSelected,
                            modifier = Modifier.size(44.dp).testTag("top_delete_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete selected", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                        }
                    }

                    Box {
                        Row(
                            modifier = Modifier
                                .height(44.dp)
                                .clip(CircleShape)
                                .clickable { showBoardMenu = true }
                                .padding(horizontal = 8.dp)
                                .testTag("artboard_menu_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.artboard.name.take(9),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1
                            )
                            Icon(Icons.Rounded.ExpandMore, contentDescription = "Artboards", modifier = Modifier.size(15.dp))
                        }
                        DropdownMenu(expanded = showBoardMenu, onDismissRequest = { showBoardMenu = false }) {
                            KitsRepository.ARTBOARD_PRESETS.forEach { preset ->
                                DropdownMenuItem(
                                    text = { Text("${preset.name} (${preset.width.toInt()}×${preset.height.toInt()})") },
                                    onClick = {
                                        onSelectArtboard(preset)
                                        showBoardMenu = false
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { onToggleSheet(SheetTab.INSPECTOR) },
                        modifier = Modifier.size(44.dp).testTag("top_inspector_button")
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "Inspector",
                            tint = if (state.activeSheet == SheetTab.INSPECTOR) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.size(44.dp).testTag("top_theme_button")
                ) {
                    Icon(
                        if (state.themeDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Toggle theme",
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (state.destination == StudioDestination.CANVAS) {
                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.size(44.dp).testTag("top_more_button")
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More tools", modifier = Modifier.size(19.dp))
                        }
                        DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Layers, contentDescription = null) },
                                text = { Text("Layers (${state.nodes.size})") },
                                onClick = { showMoreMenu = false; onToggleSheet(SheetTab.LAYERS) }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Animation, contentDescription = null) },
                                text = { Text("Motion Studio") },
                                onClick = { showMoreMenu = false; onToggleSheet(SheetTab.MOTION) }
                            )
                            DropdownMenuItem(
                                text = { Text(if (state.showTimelinePocket) "Hide Timeline Pocket" else "Show Timeline Pocket") },
                                onClick = { showMoreMenu = false; onToggleTimelinePocket() }
                            )
                            if (state.selectedIds.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Duplicate Selection") },
                                    onClick = { showMoreMenu = false; onDuplicateSelected() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Zoom to Fit / Selection") },
                                onClick = { showMoreMenu = false; onZoomFit() }
                            )
                        }
                    }
                }
            }
        }
    }
}
