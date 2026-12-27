package com.example.inkstudio

import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.ui.sheets.SheetMetrics
import com.example.inkstudio.ui.sheets.sheetTabToRestore
import org.junit.Assert.assertEquals
import org.junit.Test

class SheetMetricsTest {
    @Test
    fun defaultsAndSnapTableMatchWeb() {
        assertEquals(50f, SheetMetrics.DEFAULT_PERCENT, 0.001f)
        assertEquals(listOf(30f, 50f, 92f), SheetMetrics.SNAP_PERCENTS)
        assertEquals(30f, SheetMetrics.snapPercent(38f), 0.001f)
        assertEquals(30f, SheetMetrics.snapPercent(40f), 0.001f)
        assertEquals(50f, SheetMetrics.snapPercent(41f), 0.001f)
        assertEquals(50f, SheetMetrics.snapPercent(45f), 0.001f)
        assertEquals(50f, SheetMetrics.snapPercent(71f), 0.001f)
        assertEquals(92f, SheetMetrics.snapPercent(72f), 0.001f)
        assertEquals(92f, SheetMetrics.snapPercent(80f), 0.001f)
        assertEquals(30f, SheetMetrics.snapPercent(24f), 0.001f)
        assertEquals(92f, SheetMetrics.snapPercent(100f), 0.001f)
    }

    @Test
    fun fingerFollowClampsTo24And92() {
        assertEquals(60f, SheetMetrics.livePercent(50f, 1000f, 776.4f, 2236f), 0.02f)
        assertEquals(24f, SheetMetrics.livePercent(50f, 500f, 2200f, 2236f), 0.001f)
        assertEquals(92f, SheetMetrics.livePercent(50f, 1600f, 0f, 2236f), 0.001f)
    }

    @Test
    fun releaseSnapsFromClampedLiveValue() {
        assertEquals(30f, SheetMetrics.snapPercent(SheetMetrics.livePercent(50f, 500f, 2200f, 2236f)), 0.001f)
        assertEquals(50f, SheetMetrics.snapPercent(SheetMetrics.livePercent(50f, 1000f, 900f, 2236f)), 0.001f)
        assertEquals(92f, SheetMetrics.snapPercent(SheetMetrics.livePercent(50f, 1600f, 450f, 2236f)), 0.001f)
    }

    @Test
    fun sheetsOpenAtPeekOrHalfNeverFullAndRememberTheirTab() {
        // No memory yet: Half.
        assertEquals(50f, SheetMetrics.openPercent(null), 0.001f)
        // A tab left at Peek reopens at Peek; one left at Half reopens at Half.
        assertEquals(30f, SheetMetrics.openPercent(30f), 0.001f)
        assertEquals(50f, SheetMetrics.openPercent(50f), 0.001f)
        // A tab left at Full (or dragged taller) reopens at Half so the board stays in view.
        assertEquals(50f, SheetMetrics.openPercent(92f), 0.001f)
        assertEquals(50f, SheetMetrics.openPercent(70f), 0.001f)
        // Never below the minimum.
        assertEquals(24f, SheetMetrics.openPercent(10f), 0.001f)
    }

    @Test
    fun explicitTabRequestWinsOverSheetMemory() {
        // Kits picked from the Add menu stays Kits even when the layer memory says Edit.
        assertEquals(SheetTab.KITS, sheetTabToRestore(SheetTab.KITS, SheetTab.INSPECTOR))
        assertEquals(SheetTab.KITS, sheetTabToRestore(SheetTab.KITS, SheetTab.LAYERS))
        // Other explicit tabs also stay.
        assertEquals(SheetTab.SHAPES, sheetTabToRestore(SheetTab.SHAPES, SheetTab.LAYERS))
        assertEquals(SheetTab.MOTION, sheetTabToRestore(SheetTab.MOTION, SheetTab.INSPECTOR))
        // The plain Edit opener still restores the saved tab.
        assertEquals(SheetTab.LAYERS, sheetTabToRestore(SheetTab.INSPECTOR, SheetTab.LAYERS))
        assertEquals(SheetTab.KITS, sheetTabToRestore(SheetTab.INSPECTOR, SheetTab.KITS))
        assertEquals(SheetTab.INSPECTOR, sheetTabToRestore(SheetTab.INSPECTOR, SheetTab.INSPECTOR))
    }
}
