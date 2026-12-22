package com.example.inkstudio.ui.canvas

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.ui.components.ToolWordCanvas
import kotlin.math.max
import kotlin.math.roundToInt

enum class CanvasQuickMenuKind { EMPTY, SELECTION }

data class CanvasQuickMenuState(
    val kind: CanvasQuickMenuKind,
    val x: Float,
    val y: Float
)

/**
 * One-finger long-press quick menu. Empty-canvas rows create tools or fit;
 * selection rows edit, duplicate, arrange or delete the selected layers.
 */
@Composable
fun CanvasQuickMenuOverlay(
    state: CanvasQuickMenuState,
    onDismiss: () -> Unit,
    onAddText: () -> Unit,
    onShapes: () -> Unit,
    onFrame: () -> Unit,
    onFit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    onArrange: () -> Unit,
    onCopyStyle: (() -> Unit)? = null,
    onPasteStyle: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    themeDark: Boolean = true
) {
    BackHandler { onDismiss() }
    val rows = if (state.kind == CanvasQuickMenuKind.EMPTY) {
        listOf(
            Triple("quick_menu_add_text", "Add text", onAddText),
            Triple("quick_menu_shapes", "Shapes", onShapes),
            Triple("quick_menu_frame", "Frame", onFrame),
            Triple("quick_menu_fit", "Fit", onFit)
        )
    } else {
        buildList {
            add(Triple("quick_menu_duplicate", "Duplicate", onDuplicate))
            add(Triple("quick_menu_edit", "Edit", onEdit))
            if (onCopyStyle != null) add(Triple("quick_menu_copy_style", "Copy style", onCopyStyle))
            if (onPasteStyle != null) add(Triple("quick_menu_paste_style", "Paste style", onPasteStyle))
            add(Triple("quick_menu_arrange", "Arrange", onArrange))
            add(Triple("quick_menu_delete", "Delete", onDelete))
        }
    }
    val density = LocalDensity.current
    var cardSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val margin = 8f
        val topReserve = 90f
        val bottomReserve = if (state.kind == CanvasQuickMenuKind.SELECTION) 164f else 108f
        val cardW = cardSize.width / density.density
        val cardH = cardSize.height / density.density
        val maxLeft = (maxWidth.value - margin - cardW).coerceAtLeast(margin)
        val maxTop = (maxHeight.value - bottomReserve - cardH).coerceAtLeast(topReserve)
        val left = (state.x - cardW / 2f).coerceIn(margin, maxLeft)
        val top = (state.y - cardH / 2f).coerceIn(topReserve, maxTop)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .testTag("quick_menu_scrim")
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset { IntOffset((left * density.density).roundToInt(), (top * density.density).roundToInt()) }
                .width(176.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                .onSizeChanged { cardSize = it }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("quick_menu")
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                rows.forEach { (tag, label, action) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(onClick = action)
                            .semantics { contentDescription = label }
                            .testTag(tag)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            label.split(" ").forEachIndexed { index, word ->
                                ToolWordCanvas(
                                    word = word,
                                    themeDark = themeDark,
                                    width = max(18, (word.length * 6.4f + 8f).roundToInt()).dp,
                                    height = 18.dp,
                                    fontSize = 12.sp,
                                    fontWeight = 650,
                                    radius = 18.dp,
                                    testTagValue = "${tag}_word_$index"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
