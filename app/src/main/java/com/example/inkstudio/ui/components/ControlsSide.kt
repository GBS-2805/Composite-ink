package com.example.inkstudio.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.ui.theme.Jakarta

/**
 * B9 (one-finger carry-over, mockups/one-finger pick B9): the control set follows the hand
 * that holds the phone. RIGHT is the picked B9b layout (sliders at the right edge, Edit pill
 * at the right of the selection bar). LEFT flips the control side.
 */
enum class ControlsSide { LEFT, RIGHT }

object ControlsSidePrefs {
    private const val PREFS = "ink_controls_side"
    private const val KEY = "controls_side"

    fun get(context: Context): ControlsSide {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null)
        return if (raw == "left") ControlsSide.LEFT else ControlsSide.RIGHT
    }

    fun set(context: Context, side: ControlsSide) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, if (side == ControlsSide.LEFT) "left" else "right")
            .apply()
    }

    fun reset(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY)
            .apply()
    }
}

/** Compose state for the control side: reads the saved value and writes it back on change. */
@Composable
fun rememberControlsSide(): MutableState<ControlsSide> {
    val context = LocalContext.current
    return remember(context) {
        val state = mutableStateOf(ControlsSidePrefs.get(context))
        object : MutableState<ControlsSide> by state {
            override var value: ControlsSide
                get() = state.value
                set(value) {
                    state.value = value
                    ControlsSidePrefs.set(context, value)
                }
        }
    }
}

/** Returns the list in visual order for the side: reversed for LEFT, unchanged for RIGHT. */
fun <T> List<T>.forSide(side: ControlsSide): List<T> =
    if (side == ControlsSide.LEFT) reversed() else this

/** Two-chip toggle: Left / Right. 48 dp chips, selected = ink fill with a check. */
@Composable
fun ControlsSideToggle(
    dark: Boolean,
    side: ControlsSide,
    onChange: (ControlsSide) -> Unit,
    modifier: Modifier = Modifier
) {
    val ink = if (dark) Color(0xFFF1F1F2) else Color(0xFF141414)
    val bg = if (dark) Color(0xFF1E2024) else Color(0xFFFFFFFF)
    val line = if (dark) Color(0x1AFFFFFF) else Color(0x14000000)
    val onBg = if (dark) Color(0xFFF1EBDD) else Color(0xFF232128)
    val onInk = if (dark) Color(0xFF0B0B0E) else Color(0xFFF7F4EC)
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier.testTag("controls_side_toggle"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            Triple(ControlsSide.LEFT, "Left", "Controls on the left"),
            Triple(ControlsSide.RIGHT, "Right", "Controls on the right")
        ).forEach { (value, label, description) ->
            val on = side == value
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(if (on) onBg else bg)
                    .border(0.8.dp, if (on) Color.Transparent else line, shape)
                    .clickable(role = Role.RadioButton) { onChange(value) }
                    .semantics(mergeDescendants = true) {
                        selected = on
                        contentDescription = description
                    }
                    .testTag("controls_side_${value.name.lowercase()}"),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (on) "✓ $label" else label,
                    fontFamily = Jakarta,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (on) onInk else ink,
                    maxLines = 1
                )
            }
        }
    }
}
