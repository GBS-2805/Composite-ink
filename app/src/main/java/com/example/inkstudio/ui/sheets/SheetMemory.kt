package com.example.inkstudio.ui.sheets

import android.content.Context
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.compositionLocalOf
import com.example.inkstudio.model.SheetTab
import kotlin.math.roundToInt

/**
 * I6 (one-finger carry-over, mockups/one-finger pick I6): remember the sheet state per block.
 * A block reopens at the last sheet stop (height), the last top tab and the last scroll
 * position of the Edit list. Stored in SharedPreferences, one record per node id.
 */
internal data class SheetMemoryRecord(
    val heightPercent: Float,
    val tab: SheetTab,
    val scrollPx: Int
)

/**
 * Tab to show when the sheet opens on [requested] for a layer with [saved] memory.
 * Only the plain Edit opener (INSPECTOR) takes the saved tab; any other requested
 * tab is an explicit pick (for example Kits from the Add menu) and wins.
 */
internal fun sheetTabToRestore(requested: SheetTab, saved: SheetTab): SheetTab =
    if (requested == SheetTab.INSPECTOR) saved else requested

internal object SheetMemory {
    private const val PREFS = "ink_sheet_memory"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun save(context: Context, nodeId: String, record: SheetMemoryRecord) {
        prefs(context).edit()
            .putFloat("h_$nodeId", record.heightPercent)
            .putString("t_$nodeId", record.tab.name)
            .putInt("s_$nodeId", record.scrollPx.coerceAtLeast(0))
            .apply()
    }

    fun load(context: Context, nodeId: String): SheetMemoryRecord? {
        val p = prefs(context)
        val tabName = p.getString("t_$nodeId", null) ?: return null
        val tab = runCatching { SheetTab.valueOf(tabName) }.getOrNull() ?: return null
        return SheetMemoryRecord(
            heightPercent = p.getFloat("h_$nodeId", SheetMetrics.DEFAULT_PERCENT),
            tab = tab,
            scrollPx = p.getInt("s_$nodeId", 0)
        )
    }

    fun clear(context: Context, nodeId: String) {
        prefs(context).edit()
            .remove("h_$nodeId")
            .remove("t_$nodeId")
            .remove("s_$nodeId")
            .apply()
    }
}

/**
 * The Edit inspector list owns its vertical scroll. It reads this local when the sheet
 * overlay provides one, so I6 can read and restore the scroll offset.
 */
internal val LocalEditInspectorScroll = compositionLocalOf<ScrollState?> { null }

/** "Restored: Half · Edit tab · scroll 240 dp" (short form when nothing was scrolled). */
internal fun sheetRestoredLabel(heightPercent: Float, tabLabel: String, scrollPx: Int, density: Float): String {
    val stop = SheetMetrics.detentLabel(heightPercent)
    val scrollDp = (scrollPx / density.coerceAtLeast(0.1f)).roundToInt()
    return if (scrollDp > 0) {
        "Restored: $stop · $tabLabel tab · scroll $scrollDp dp"
    } else {
        "Restored: $stop · $tabLabel tab"
    }
}
