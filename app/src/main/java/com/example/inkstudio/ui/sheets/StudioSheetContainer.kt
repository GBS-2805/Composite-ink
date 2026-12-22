package com.example.inkstudio.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel

/**
 * One sheet stack for every tab: the web phone sheet (WebStudioPhoneSheet).
 * The old Phase2 / FullPage stacks are gone, so a tab always opens the same
 * screen on phone and in the expanded side pane.
 */
@Composable
fun StudioSheetOverlay(
    state: StudioUiState,
    vm: StudioViewModel,
    isExpandedPane: Boolean,
    modifier: Modifier = Modifier
) {
    if (state.activeSheet == null) return
    BackHandler { vm.openSheet(null) }
    if (isExpandedPane) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 8.dp,
            modifier = modifier.padding(top = 72.dp, end = 12.dp, bottom = 12.dp)
        ) {
            WebStudioPhoneSheet(state = state, vm = vm, modifier = Modifier.fillMaxWidth())
        }
    } else {
        val pal = webSheetPalette(state.themeDark)
        val currentPercent by rememberUpdatedState(state.sheetHeightPercent)
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val containerHeightPx = constraints.maxHeight.toFloat()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable { vm.openSheet(null) }
                    .testTag("sheet_scrim")
            )
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = pal.bg,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(state.sheetHeightPercent / 100f)
                    .testTag("sheet_surface")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sheet_handle")
                            .pointerInput(Unit) {
                                var startPercent = 50f
                                var totalDrag = 0f
                                var lastPercent = 50f
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        startPercent = currentPercent
                                        totalDrag = 0f
                                        lastPercent = startPercent
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        totalDrag += dragAmount
                                        lastPercent = SheetMetrics.livePercent(
                                            startPercent,
                                            0f,
                                            totalDrag,
                                            containerHeightPx
                                        )
                                        vm.setSheetHeightPercent(lastPercent)
                                    },
                                    onDragEnd = {
                                        vm.setSheetHeightPercent(SheetMetrics.snapPercent(lastPercent))
                                    },
                                    onDragCancel = {
                                        vm.setSheetHeightPercent(SheetMetrics.snapPercent(lastPercent))
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(pal.muted.copy(alpha = 0.6f))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        WebStudioPhoneSheet(state = state, vm = vm, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}
