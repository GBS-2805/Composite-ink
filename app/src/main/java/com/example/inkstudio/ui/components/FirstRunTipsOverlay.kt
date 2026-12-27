package com.example.inkstudio.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.ui.canvas.CoachRect
import com.example.inkstudio.ui.canvas.coachCardPlacement
import com.example.inkstudio.ui.canvas.coachNextLabel
import com.example.inkstudio.ui.canvas.coachPillRect
import com.example.inkstudio.ui.canvas.coachStepLabel
import com.example.inkstudio.ui.theme.Jakarta

private data class CoachStep(
    val title: String,
    val body: String
)

private val COACH_STEPS = listOf(
    CoachStep(
        title = "Tools opens every tool",
        body = "Tap Tools for Select, Direct Select, Pen, Curvature Pen, Text and Picker. Tapping Add opens Shapes, Kits, Images, Icons and Plug-ins."
    ),
    CoachStep(
        title = "Boards and layers",
        body = "The board strip switches boards and shows layer counts. Tap a layer for its quick bar, then Nudge, Color, Fade, Copy or Delete."
    ),
    CoachStep(
        title = "Pen, links and export",
        body = "Pen keeps Open, Close Path and Done on top. Flow links and Export live under More."
    )
)

/** Estimated Tools pill width (label "Tools"), used to place the ring and card. */
private const val TOOLS_PILL_WIDTH_DP = 94f
private const val COACH_CARD_WIDTH_DP = 300f
private const val COACH_CARD_HEIGHT_DP = 224f

/**
 * Stage 11 (mockup 07): the only first-run guide. An anchored coach card sits
 * above the Tools pill, with a dim layer that leaves a hole around the ringed
 * pill so it stays bright and tappable. Only the card, Skip, Next and close
 * take touches. Back closes the guide.
 */
@Composable
fun FirstRunTipsOverlay(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    /** Measured Tools pill bounds in window pixels, from onGloballyPositioned. */
    measuredPillBounds: Rect? = null
) {
    BackHandler { onDismiss() }
    var page by remember { mutableIntStateOf(0) }
    val step = COACH_STEPS[page.coerceIn(COACH_STEPS.indices)]
    val cs = MaterialTheme.colorScheme
    val dark = cs.background.luminance() < 0.5f
    val dim = if (dark) Color.Black.copy(alpha = 0.55f) else Color(0xFF2C2418).copy(alpha = 0.30f)
    val cardW = COACH_CARD_WIDTH_DP
    val cardH = COACH_CARD_HEIGHT_DP

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("first_run_coach")
    ) {
        val density = LocalDensity.current
        val screenW = constraints.maxWidth / density.density
        val screenH = constraints.maxHeight / density.density
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().value
        // Prefer the real Tools pill bounds; fall back to the computed rect before the
        // dock reports its first layout.
        val pill = measuredPillBounds?.let { b ->
            CoachRect(
                left = b.left / density.density,
                top = b.top / density.density,
                right = b.right / density.density,
                bottom = b.bottom / density.density
            )
        } ?: coachPillRect(screenW, screenH, navBottom, TOOLS_PILL_WIDTH_DP)
        val pillW = pill.right - pill.left
        val pillH = pill.bottom - pill.top
        val width = minOf(cardW, screenW - 24f)
        val placement = coachCardPlacement(pill, screenW, screenH, width, cardH)
        val pillHole = Rect(pill.left, pill.top, pill.right, pill.bottom)

        // Dim layer with a rounded hole around the Tools pill. It takes no taps,
        // so the ringed pill stays usable and the canvas is not blocked.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val px = density.density
                    val hole = RoundRect(
                        left = pillHole.left * px - 4.dp.toPx(),
                        top = pillHole.top * px - 4.dp.toPx(),
                        right = pillHole.right * px + 4.dp.toPx(),
                        bottom = pillHole.bottom * px + 4.dp.toPx(),
                        cornerRadius = CornerRadius(999.dp.toPx(), 999.dp.toPx())
                    )
                    val path = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(Rect(0f, 0f, size.width, size.height))
                        addRoundRect(hole)
                    }
                    drawPath(path, dim)
                }
                .semantics { contentDescription = "First-run guide backdrop" }
        )

        // Ring on the real Tools pill position.
        Box(
            modifier = Modifier
                .offset(x = pill.left.dp - 3.dp, y = pill.top.dp - 3.dp)
                .size(width = pillW.dp + 6.dp, height = pillH.dp + 6.dp)
                .border(2.dp, cs.primary, RoundedCornerShape(999.dp))
                .testTag("coach_tools_ring")
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cs.surface,
            shadowElevation = 14.dp,
            modifier = Modifier
                .offset(x = placement.left.dp, y = placement.top.dp)
                .width(width.dp)
                .height(cardH.dp)
                .border(1.dp, cs.outline, RoundedCornerShape(20.dp))
                .testTag("first_run_tips_card")
        ) {
            Column(
                modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(cs.primary)
                        )
                        Text(
                            text = coachStepLabel(page, COACH_STEPS.size),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = cs.primary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("tips_close_button")
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Dismiss tips",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = step.title,
                    fontFamily = Jakarta,
                    fontSize = 17.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = cs.onSurface,
                    modifier = Modifier.padding(end = 8.dp)
                )

                Text(
                    text = step.body,
                    fontFamily = Jakarta,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(end = 8.dp)
                )

                Spacer(Modifier.weight(1f))

                Row(
                    modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, cs.outline, RoundedCornerShape(12.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 16.dp)
                            .testTag("tips_skip_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Skip",
                            fontFamily = Jakarta,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurface
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.primary)
                            .clickable {
                                if (page >= COACH_STEPS.lastIndex) onDismiss() else page += 1
                            }
                            .testTag("tips_next_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = coachNextLabel(page, COACH_STEPS.size),
                            fontFamily = Jakarta,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onPrimary
                        )
                    }
                }
            }
        }
    }
}
