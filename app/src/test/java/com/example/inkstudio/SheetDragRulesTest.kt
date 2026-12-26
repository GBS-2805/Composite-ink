package com.example.inkstudio

import com.example.inkstudio.ui.sheets.SheetDragOwner
import com.example.inkstudio.ui.sheets.SheetDragRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** I1 whole-sheet scroll: only a thumb drag is captured by a slider. */
class SheetDragRulesTest {
    private val slop = 24f

    @Test
    fun thumbHitUsesTheHitRadius() {
        assertTrue(SheetDragRules.isThumbHit(100f, 100f, 20f))
        assertTrue(SheetDragRules.isThumbHit(120f, 100f, 20f))
        assertTrue(SheetDragRules.isThumbHit(80f, 100f, 20f))
        assertFalse(SheetDragRules.isThumbHit(121f, 100f, 20f))
        assertFalse(SheetDragRules.isThumbHit(79f, 100f, 20f))
    }

    @Test
    fun noOwnerBeforeTouchSlop() {
        assertNull(SheetDragRules.dragOwner(true, 0f, 0f, slop))
        assertNull(SheetDragRules.dragOwner(true, 20f, 0f, slop))
        assertNull(SheetDragRules.dragOwner(true, 0f, -23f, slop))
        assertNull(SheetDragRules.dragOwner(false, 10f, 10f, slop))
    }

    @Test
    fun thumbSidewaysDragIsCapturedByTheSlider() {
        assertEquals(SheetDragOwner.SLIDER, SheetDragRules.dragOwner(true, slop, 0f, slop))
        assertEquals(SheetDragOwner.SLIDER, SheetDragRules.dragOwner(true, -slop, 10f, slop))
        assertEquals(SheetDragOwner.SLIDER, SheetDragRules.dragOwner(true, 40f, -30f, slop))
    }

    @Test
    fun thumbUpDownDragScrollsTheSheet() {
        assertEquals(SheetDragOwner.SCROLL, SheetDragRules.dragOwner(true, 0f, slop, slop))
        assertEquals(SheetDragOwner.SCROLL, SheetDragRules.dragOwner(true, -10f, -slop, slop))
        // Equal sideways and up movement cannot be told apart from a scroll: the sheet wins.
        assertEquals(SheetDragOwner.SCROLL, SheetDragRules.dragOwner(true, slop, slop, slop))
        // Up before the sideways slop is reached: the sheet wins too.
        assertEquals(SheetDragOwner.SCROLL, SheetDragRules.dragOwner(true, 10f, slop, slop))
    }

    @Test
    fun dragsOffTheThumbAreNotCapturedByTheSlider() {
        // A sideways drag that starts on the track is not a thumb drag.
        assertEquals(SheetDragOwner.NONE, SheetDragRules.dragOwner(false, slop, 0f, slop))
        assertEquals(SheetDragOwner.NONE, SheetDragRules.dragOwner(false, -60f, 5f, slop))
        // A drag up from the track scrolls the body.
        assertEquals(SheetDragOwner.SCROLL, SheetDragRules.dragOwner(false, 0f, -slop, slop))
        assertEquals(SheetDragOwner.SCROLL, SheetDragRules.dragOwner(false, 15f, 40f, slop))
    }

    @Test
    fun steppedSliderSnapsToDiscreteTicks() {
        // steps = 3 -> ticks at 0, 25, 50, 75, 100
        assertEquals(0f, SheetDragRules.snapToSteps(4f, 0f, 100f, 3), 0.001f)
        assertEquals(25f, SheetDragRules.snapToSteps(20f, 0f, 100f, 3), 0.001f)
        assertEquals(50f, SheetDragRules.snapToSteps(62f, 0f, 100f, 3), 0.001f)
        assertEquals(100f, SheetDragRules.snapToSteps(99f, 0f, 100f, 3), 0.001f)
        // steps = 0 keeps the raw value, clamped to the range
        assertEquals(42.5f, SheetDragRules.snapToSteps(42.5f, 0f, 100f, 0), 0.001f)
        assertEquals(100f, SheetDragRules.snapToSteps(140f, 0f, 100f, 0), 0.001f)
        // wheel size: 0.7..1.3 with 11 steps -> 0.05 ticks
        assertEquals(1.0f, SheetDragRules.snapToSteps(0.98f, 0.7f, 1.3f, 11), 0.0001f)
    }

    @Test
    fun trackTapNeedsTheFingerToStayInsideSlop() {
        assertTrue(SheetDragRules.isTap(0f, 0f, slop))
        assertTrue(SheetDragRules.isTap(slop, -slop, slop))
        assertFalse(SheetDragRules.isTap(slop + 1f, 0f, slop))
        assertFalse(SheetDragRules.isTap(0f, -(slop + 1f), slop))
    }
}
