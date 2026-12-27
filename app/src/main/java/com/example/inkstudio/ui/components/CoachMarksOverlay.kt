package com.example.inkstudio.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.ui.theme.Jakarta

/**
 * H3 (one-finger carry-over, mockups/one-finger pick H3): first-run coach marks.
 * Three numbered bubbles teach the three one-finger gestures once, then never again.
 * The Next pill steps through 1/3..3/3; a tap outside the bubbles or Skip closes it.
 */
object CoachMarksPrefs {
    private const val FILE = "coach_marks"
    private const val KEY_DONE = "h3_done"

    fun shouldShow(context: Context): Boolean =
        !context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_DONE, false)

    fun markDone(context: Context) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_DONE, true).apply()
    }

    fun reset(context: Context) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().remove(KEY_DONE).apply()
    }
}

private data class CoachMark(val text: String, val widthDp: Float)

private val H3_MARKS = listOf(
    CoachMark("Tap a block to select it", 170f),
    CoachMark("Drag up for more controls", 172f),
    CoachMark("Hold a block for actions", 186f)
)

@Composable
private fun CoachBubble(
    number: Int,
    mark: CoachMark,
    active: Boolean,
    dark: Boolean,
    accent: Color,
    textColor: Color,
    line: Color,
    maxWidthDp: Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val bg = if (dark) Color(0xFF1E1C22) else Color(0xFFFFFFFF)
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .offset(x = 10.dp, y = 10.dp)
                .width(minOf(mark.widthDp, maxWidthDp).dp)
                .background(bg, shape)
                .border(if (active) 1.5.dp else 1.dp, if (active) accent else line, shape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)
                .semantics {
                    contentDescription = "Coach mark $number of ${H3_MARKS.size}: ${mark.text}"
                }
                .testTag("coach_bubble_$number")
        ) {
            Text(
                text = mark.text,
                fontFamily = Jakarta,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                color = if (active) textColor else textColor.copy(alpha = 0.78f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        // Number badge sits on the top-left corner of the bubble, like the mockup.
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number.toString(),
                fontFamily = Jakarta,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF15131A),
                maxLines = 1
            )
        }
    }
}

@Composable
fun CoachMarksOverlay(
    dark: Boolean,
    show: Boolean,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!show) return
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val accent = cs.primary
    val textColor = if (dark) Color(0xFFEDE8F0) else Color(0xFF1C1B1F)
    val line = if (dark) Color(0xFF3A3740) else Color(0xFFC7C1B5)
    val creamBg = if (dark) Color(0xFFF1EBDD) else Color(0xFF232128)
    val creamInk = if (dark) Color(0xFF0B0B0E) else Color(0xFFF7F4EC)
    var step by remember { mutableIntStateOf(0) }
    val last = H3_MARKS.lastIndex

    fun finish() {
        CoachMarksPrefs.markDone(context)
        onDone()
    }

    fun advance() {
        if (step >= last) finish() else step += 1
    }

    val transparentClick = Modifier.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = { finish() }
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("coach_marks")
    ) {
        val density = LocalDensity.current.density
        val w = constraints.maxWidth / density
        val h = constraints.maxHeight / density
        val maxBubbleW = (w - 44f).coerceAtLeast(120f)

        // Tap layer behind everything: a tap outside the bubbles or pill skips the marks.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(transparentClick)
                .semantics { contentDescription = "Coach marks backdrop. Tap to skip." }
        )

        CoachBubble(
            number = 1,
            mark = H3_MARKS[0],
            active = step == 0,
            dark = dark,
            accent = accent,
            textColor = textColor,
            line = line,
            maxWidthDp = maxBubbleW,
            modifier = Modifier.offset(
                x = (w * 0.44f + 10f).coerceAtMost(w - 190f).coerceAtLeast(16f).dp,
                y = (h * 0.22f).dp
            ),
            onClick = { advance() }
        )
        CoachBubble(
            number = 2,
            mark = H3_MARKS[1],
            active = step == 1,
            dark = dark,
            accent = accent,
            textColor = textColor,
            line = line,
            maxWidthDp = maxBubbleW,
            modifier = Modifier.offset(
                x = 12.dp,
                y = (h * 0.66f).dp
            ),
            onClick = { advance() }
        )
        CoachBubble(
            number = 3,
            mark = H3_MARKS[2],
            active = step == 2,
            dark = dark,
            accent = accent,
            textColor = textColor,
            line = line,
            maxWidthDp = maxBubbleW,
            modifier = Modifier.offset(
                x = (w * 0.46f + 10f).coerceAtMost(w - 206f).coerceAtLeast(16f).dp,
                y = (h * 0.55f).dp
            ),
            onClick = { advance() }
        )

        // Bottom row: Skip on the left, cream Next pill on the right.
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = 28.dp)
                .then(Modifier.widthIn(max = (w - 32f).dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = { finish() })
                    .padding(horizontal = 10.dp)
                    .testTag("coach_skip"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Skip",
                    fontFamily = Jakarta,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor.copy(alpha = 0.8f),
                    maxLines = 1
                )
            }
            Box(modifier = Modifier.weight(1f).height(1.dp))
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .background(creamBg, RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button, onClick = { advance() })
                    .padding(horizontal = 16.dp)
                    .testTag("coach_next"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (step >= last) "Done · ${H3_MARKS.size}/${H3_MARKS.size}" else "Next · ${step + 1}/${H3_MARKS.size}",
                    fontFamily = Jakarta,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = creamInk,
                    maxLines = 1
                )
            }
        }
    }
}
