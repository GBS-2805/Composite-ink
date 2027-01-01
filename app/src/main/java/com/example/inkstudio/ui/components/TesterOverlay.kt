package com.example.inkstudio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.ui.canvas.STUDIO_TOP_CHROME_DP
import com.example.inkstudio.ui.canvas.TESTER_TAB_BOTTOM_DP
import com.example.inkstudio.ui.canvas.TESTER_TAB_MULTI_BOTTOM_DP
import com.example.inkstudio.ui.canvas.TESTER_TAB_SELECTED_BOTTOM_DP
import com.example.inkstudio.ui.studio.BlockPreviewStore
import com.example.inkstudio.viewmodel.StudioUiState
import java.util.Locale

private val TESTER_CREAM = Color(0xFFF4EFE6)
private val TESTER_MUTED = Color(0xFFA89EC4)
private val TESTER_SEL = Color(0xE6B9A7F2)

/** Visible width and height of the eye tab; its left border sits off-screen. */
private val EYE_TAB_WIDTH = 44.dp
private val EYE_TAB_HEIGHT = 64.dp
private val EYE_TAB_BORDER = 3.dp

/** Web TesterOverlay MODES: id, label and the 3x3 Viénot-style matrix. */
private val TESTER_MODES: List<Triple<String, String, FloatArray?>> = listOf(
    Triple("none", "NONE", null),
    Triple("prot", "PROT", floatArrayOf(0.567f, 0.433f, 0f, 0.558f, 0.442f, 0f, 0f, 0.242f, 0.758f)),
    Triple("deut", "DEUT", floatArrayOf(0.625f, 0.375f, 0f, 0.7f, 0.3f, 0f, 0f, 0.3f, 0.7f)),
    Triple("trit", "TRIT", floatArrayOf(0.95f, 0.05f, 0f, 0f, 0.433f, 0.567f, 0f, 0.475f, 0.525f)),
    Triple("achro", "ACHRO", floatArrayOf(0.299f, 0.587f, 0.114f, 0.299f, 0.587f, 0.114f, 0.299f, 0.587f, 0.114f))
)

private fun cvdColorFilter(mode: String): ColorFilter? {
    val m = TESTER_MODES.firstOrNull { it.first == mode }?.third ?: return null
    val matrix = ColorMatrix(
        floatArrayOf(
            m[0], m[1], m[2], 0f, 0f,
            m[3], m[4], m[5], 0f, 0f,
            m[6], m[7], m[8], 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    return ColorFilter.colorMatrix(matrix)
}

private fun testerBadge(r: Float): Pair<String, Color> = when {
    r >= 7f -> "AAA" to Color(0xFF6EB478)
    r >= 4.5f -> "AA" to Color(0xFF6EB478)
    r >= 3f -> "AA-L" to Color(0xFFD9A94A)
    else -> "FAIL" to Color(0xFFEB6E6E)
}

/**
 * Web TesterOverlay: the accessibility tester for the Bencho block ecosystem.
 * A floating eye tab sits flush on the left edge above the left wheel and only
 * exists while the board carries at least one Bencho block. The panel applies a
 * CVD filter to the selected Bencho block (live WebView filter in
 * LiveBlockWebSurface), previews it and lists real WCAG contrast readouts.
 */
@Composable
fun TesterOverlay(
    state: StudioUiState,
    onSetOpen: (Boolean) -> Unit,
    onSetMode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val hasBencho = state.nodes.any { !it.benchoBlock.isNullOrBlank() }
    if (!hasBencho) return
    val selectedBencho = state.selectedIds.singleOrNull()?.let { id ->
        state.nodes.firstOrNull { it.id == id && !it.benchoBlock.isNullOrBlank() }
    }
    val open = state.testerOpen
    val mode = state.testerMode
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val panelW = minOf(310f, maxWidth.value * 0.84f).dp
        val panelMaxH = (maxHeight - 168.dp).coerceAtLeast(160.dp)
        if (open) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSetOpen(false) }
                    .testTag("tester_scrim")
            )
        }
        // Eye tab: flush left, above the bottom bars. The box is one border wider
        // than the visible tab and shifted left by that border, so the border sits
        // off-screen and the visible tab touches the screen edge. It lifts above
        // the selection bar and the multi-select quick bar while those are shown.
        val eyeBottom = when {
            state.selectedIds.size >= 2 -> TESTER_TAB_MULTI_BOTTOM_DP
            state.selectedIds.isNotEmpty() -> TESTER_TAB_SELECTED_BOTTOM_DP
            else -> TESTER_TAB_BOTTOM_DP
        }
        val eyeShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = -EYE_TAB_BORDER)
                .navigationBarsPadding()
                .padding(bottom = eyeBottom.dp)
                .size(width = EYE_TAB_WIDTH + EYE_TAB_BORDER, height = EYE_TAB_HEIGHT)
                .clip(eyeShape)
                .background(Color(0xF018181A))
                .border(EYE_TAB_BORDER, TESTER_SEL, eyeShape)
                .clickable { onSetOpen(!open) }
                .testTag("tester_tab"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(24.dp)) {
                val w = size.width
                val h = size.height
                drawOval(
                    color = TESTER_CREAM,
                    topLeft = Offset(w * 0.125f, h * 0.27f),
                    size = Size(w * 0.75f, h * 0.46f),
                    style = Stroke(width = 2.4.dp.toPx())
                )
                drawCircle(TESTER_CREAM, radius = 3.6.dp.toPx(), center = Offset(w / 2f, h / 2f))
            }
        }
        if (open) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(top = (STUDIO_TOP_CHROME_DP + 8f).dp)
                    .width(panelW)
                    .heightIn(max = panelMaxH)
                    .clip(RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp))
                    .background(Color(0xE6161618))
                    .border(1.dp, Color(0xE65A5078), RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 18.dp)
                    .testTag("tester_panel")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "TESTER",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 20.sp,
                        letterSpacing = 1.sp,
                        color = TESTER_CREAM
                    )
                    Text(
                        "×",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 22.sp,
                        color = TESTER_CREAM,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onSetOpen(false) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("tester_close")
                    )
                }
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x1FFFFFFF)))
                Spacer(Modifier.height(16.dp))
                Text(
                    "COLOR BLIND",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                    color = TESTER_MUTED
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TESTER_MODES.forEach { (id, label, _) ->
                        val on = id == mode
                        val shape = RoundedCornerShape(17.dp)
                        Box(
                            modifier = Modifier
                                .clip(shape)
                                .background(if (on) TESTER_CREAM else Color.Transparent)
                                .border(1.dp, if (on) TESTER_CREAM else Color(0x38FFFFFF), shape)
                                .clickable(enabled = selectedBencho != null) { onSetMode(id) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("tester_mode_$id"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = if (on) Color(0xFF1E1C22) else Color(0xCCF4EFE6)
                            )
                        }
                    }
                }
                if (selectedBencho != null) {
                    val bmp = selectedBencho.htmlBlockId?.let { BlockPreviewStore.images[it] }
                    Spacer(Modifier.height(14.dp))
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Block preview",
                            contentScale = ContentScale.Fit,
                            colorFilter = cvdColorFilter(mode),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .testTag("tester_preview")
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        "CONTRAST",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                        color = TESTER_MUTED
                    )
                    Spacer(Modifier.height(8.dp))
                    if (state.testerContrast.isEmpty()) {
                        Text(
                            "READING THE BLOCK…",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color(0x80F4EFE6)
                        )
                    }
                    state.testerContrast.forEach { p ->
                        val (label, color) = testerBadge(p.ratio)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                p.name,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color(0xD9F4EFE6),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    String.format(Locale.US, "%.1f:1", p.ratio),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = TESTER_CREAM
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, color, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(label, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = color)
                                }
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        "TAP A BENCHO BLOCK TO TEST IT",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 20.sp,
                        color = Color(0x8CF4EFE6)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    "APPLIES TO THE SELECTED BLOCK ONLY · ${mode.uppercase(Locale.US)}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 0.5.sp,
                    color = Color(0x66F4EFE6)
                )
            }
        }
    }
}
