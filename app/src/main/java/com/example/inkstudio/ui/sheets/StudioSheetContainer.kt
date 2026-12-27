package com.example.inkstudio.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.ui.components.rememberGatedHaptic
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import kotlinx.coroutines.delay
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel

/**
 * I6: restore the sheet stop, top tab and Edit scroll for the single selected layer,
 * then save them when the selection or the node changes. Returns the restored pill
 * text for about 3 seconds after a restore.
 */
@Composable
private fun rememberSheetMemory(
    vm: StudioViewModel,
    state: StudioUiState,
    activeTab: SheetTab?,
    editScroll: ScrollState
): String? {
    val memoryContext = LocalContext.current
    val singleId = if (state.selectedIds.size == 1) state.selectedIds[0] else null
    var restoredFor by remember { mutableStateOf<String?>(null) }
    var restoredPill by remember { mutableStateOf<String?>(null) }
    val latestHeight by rememberUpdatedState(state.sheetHeightPercent)
    val latestTab by rememberUpdatedState(activeTab)
    LaunchedEffect(restoredPill) {
        if (restoredPill != null) {
            delay(2800)
            restoredPill = null
        }
    }
    // Restore once per open: saved stop, saved tab and saved Edit scroll.
    LaunchedEffect(singleId, activeTab) {
        val id = singleId ?: return@LaunchedEffect
        val tab = activeTab ?: return@LaunchedEffect
        if (restoredFor == id) return@LaunchedEffect
        restoredFor = id
        val rec = SheetMemory.load(memoryContext, id) ?: return@LaunchedEffect
        val restoredTab = sheetTabToRestore(tab, rec.tab)
        if (restoredTab != tab) vm.openSheet(restoredTab)
        vm.setSheetHeightPercent(rec.heightPercent)
        if (rec.scrollPx > 0) {
            for (i in 0 until 20) {
                delay(50)
                if (editScroll.maxValue > 0) {
                    val target = rec.scrollPx.coerceAtMost(editScroll.maxValue)
                    if (editScroll.value != target) editScroll.scrollTo(target)
                    break
                }
            }
        }
        val densityNow = memoryContext.applicationContext.resources.displayMetrics.density
        restoredPill = sheetRestoredLabel(rec.heightPercent, sheetTabMemoryLabel(restoredTab), rec.scrollPx, densityNow)
    }
    // Save when the sheet closes, the selection changes or the node changes.
    DisposableEffect(singleId) {
        onDispose {
            val id = singleId
            val tab = latestTab
            if (id != null && tab != null && restoredFor == id) {
                SheetMemory.save(memoryContext, id, SheetMemoryRecord(latestHeight, tab, editScroll.value))
            }
        }
    }
    return restoredPill
}

@Composable
private fun SheetRestoredPill(
    pillText: String,
    dark: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (dark) Color(0xFF1E1C22) else Color(0xFFFFFFFF))
            .border(
                1.dp,
                if (dark) Color(0xFF3A3740) else Color(0xFFC7C1B5),
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .testTag("sheet_restored_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            Icons.Rounded.RestartAlt,
            contentDescription = null,
            tint = if (dark) Color(0xFFCBB6EE) else Color(0xFF6A4CC0),
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = pillText,
            fontFamily = Jakarta,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (dark) Color(0xFFF1EBDD) else Color(0xFF1C1B1F),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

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
        // I6: the side pane uses the same sheet memory as the phone sheet.
        val editScroll = rememberScrollState()
        val restoredPill = rememberSheetMemory(vm, state, state.activeSheet, editScroll)
        // Sit below the board top bar: status inset + 57 dp site bar + 52 dp board header + 12 dp gap.
        val topInset = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding()
        Box(modifier = modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topInset + 121.dp, end = 12.dp, bottom = 12.dp)
            ) {
                WebStudioPhoneSheet(
                    state = state,
                    vm = vm,
                    modifier = Modifier.fillMaxWidth(),
                    editScroll = editScroll
                )
            }
            restoredPill?.let { pillText ->
                SheetRestoredPill(
                    pillText = pillText,
                    dark = state.themeDark,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 60.dp, start = 12.dp, end = 24.dp)
                )
            }
        }
    } else {
        val pal = webSheetPalette(state.themeDark)
        val haptic = rememberGatedHaptic()
        // I6: remember the sheet state per block (stop, tab, Edit scroll).
        val editScroll = rememberScrollState()
        val activeTabNow = state.activeSheet
        val restoredPill = rememberSheetMemory(vm, state, activeTabNow, editScroll)
        val currentPercent by rememberUpdatedState(state.sheetHeightPercent)
        var isDragging by remember { mutableStateOf(false) }
        var dragPercent by remember { mutableFloatStateOf(state.sheetHeightPercent) }
        val targetPercent = if (isDragging) dragPercent else state.sheetHeightPercent
        val animatedPercent by animateFloatAsState(
            targetValue = targetPercent,
            animationSpec = if (isDragging) {
                spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioNoBouncy)
            } else {
                spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioLowBouncy)
            },
            label = "sheetHeightPercent"
        )
        val pillWidth by animateDpAsState(
            targetValue = if (isDragging) 54.dp else 38.dp,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "sheetHandlePillWidth"
        )
        val activeDetentLabel = SheetMetrics.detentLabel(targetPercent)

        val density = LocalDensity.current
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val containerHeightPx = constraints.maxHeight.toFloat()
            // Closing pass: no scrim covers the board. The canvas above the sheet stays live, so
            // corner dots and other handles work while a card is open (item 19). An empty canvas
            // tap still closes the sheet through the canvas tap gesture.
            val sheetHeightPx = containerHeightPx * (animatedPercent / 100f).coerceIn(0.24f, 0.94f)
            val sheetTopDp = (containerHeightPx - sheetHeightPx) / density.density
            // F6: soft scrim over the board that follows the sheet stop.
            // Peek 0 %, Half 20 %, Full 40 %. No pointer input, so visible blocks still take taps.
            val scrimAlpha = when {
                animatedPercent <= 30f -> 0f
                animatedPercent <= 50f -> 0.20f * ((animatedPercent - 30f) / 20f)
                animatedPercent <= 92f -> 0.20f + 0.20f * ((animatedPercent - 50f) / 42f)
                else -> 0.40f
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .testTag("sheet_scrim")
            )
            LaunchedEffect(state.activeSheet, state.selectedIds, animatedPercent, isDragging) {
                if (!isDragging && state.activeSheet != null) vm.revealSelectionAboveSheet(sheetTopDp)
            }
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = pal.bg,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight((animatedPercent / 100f).coerceIn(0.24f, 0.94f))
                    .testTag("sheet_surface")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                val next = SheetMetrics.nextDetent(currentPercent)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.setSheetHeightPercent(next)
                            }
                            .semantics {
                                contentDescription = "Resize sheet: $activeDetentLabel. Tap or drag to adjust"
                            }
                            .testTag("sheet_handle")
                            .pointerInput(Unit) {
                                var startPercent = 50f
                                var totalDrag = 0f
                                var lastPercent = 50f
                                val velocityTracker = VelocityTracker()
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        startPercent = currentPercent
                                        totalDrag = 0f
                                        lastPercent = startPercent
                                        dragPercent = startPercent
                                        isDragging = true
                                        velocityTracker.resetTracking()
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        totalDrag += dragAmount
                                        lastPercent = SheetMetrics.livePercent(
                                            startPercent,
                                            0f,
                                            totalDrag,
                                            containerHeightPx
                                        )
                                        dragPercent = lastPercent
                                    },
                                    onDragEnd = {
                                        val velY = velocityTracker.calculateVelocity().y
                                        val snapped = SheetMetrics.snapWithVelocity(lastPercent, velY)
                                        isDragging = false
                                        if (snapped != SheetMetrics.snapPercent(startPercent)) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        vm.setSheetHeightPercent(snapped)
                                    },
                                    onDragCancel = {
                                        isDragging = false
                                        vm.setSheetHeightPercent(SheetMetrics.snapPercent(lastPercent))
                                    }
                                )
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(width = pillWidth, height = 4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (isDragging) pal.lav else pal.muted.copy(alpha = 0.65f))
                        )
                        // Subtle right-aligned quick detent switcher (Peek / Half / Full)
                        Row(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedVisibility(
                                visible = isDragging,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Text(
                                    text = "${activeDetentLabel.uppercase()} · ${targetPercent.toInt()}%",
                                    fontFamily = Mono,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    color = pal.lav,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(pal.lav.copy(alpha = 0.14f))
                                        .border(1.dp, pal.lav.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .testTag("sheet_detent_badge")
                                )
                            }
                            if (!isDragging) {
                                SheetMetrics.SNAP_PERCENTS.forEach { stop ->
                                    val selected = SheetMetrics.snapPercent(targetPercent) == stop
                                    Box(
                                        modifier = Modifier
                                            .size(if (selected) 8.dp else 5.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (selected) pal.lav else pal.muted.copy(alpha = 0.35f))
                                    )
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        WebStudioPhoneSheet(state = state, vm = vm, modifier = Modifier.fillMaxSize(), editScroll = editScroll)
                    }
                }
            }
            // I6: restored pill above the sheet for about 3 seconds.
            restoredPill?.let { pillText ->
                val pillTop = (sheetTopDp.dp - 46.dp).coerceAtLeast(8.dp)
                SheetRestoredPill(
                    pillText = pillText,
                    dark = state.themeDark,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = pillTop, start = 12.dp, end = 12.dp)
                )
            }
        }
    }
}
