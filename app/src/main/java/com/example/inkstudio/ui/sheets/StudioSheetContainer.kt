package com.example.inkstudio.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
        WebStudioPhoneSheet(state = state, vm = vm, modifier = modifier.fillMaxWidth())
    }
}
