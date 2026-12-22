package com.example.inkstudio

import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.canvas.ATOM_TEXT_BAR_LABEL
import com.example.inkstudio.ui.canvas.PenBarState
import com.example.inkstudio.ui.canvas.coachCardPlacement
import com.example.inkstudio.ui.canvas.coachNextLabel
import com.example.inkstudio.ui.canvas.coachPillRect
import com.example.inkstudio.ui.canvas.coachStepLabel
import com.example.inkstudio.ui.canvas.showsBottomChrome
import com.example.inkstudio.ui.canvas.textBarLabel
import com.example.inkstudio.viewmodel.AtomInlineEdit
import com.example.inkstudio.viewmodel.StudioUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure helpers for Stages 2, 11 and 12: pen bar, anchored coach, text top bar. */
class CanvasTextEditTest {

    private fun node(name: String, type: NodeType) = SceneNode(
        id = "n1",
        name = name,
        type = type,
        x = 0f,
        y = 0f,
        width = 100f,
        height = 100f
    )

    /* ------------------------------------------------------- Stage 2: pen bar */

    @Test
    fun penBar_zeroPoints_hasDraftFalse_andButtonsOff() {
        val s = PenBarState(0)
        assertFalse(s.hasDraft)
        assertFalse(s.canOpen)
        assertFalse(s.canClose)
        assertFalse(s.doneCommits)
    }

    @Test
    fun penBar_onePoint_hasDraftTrue_butButtonsStillOff() {
        val s = PenBarState(1)
        assertTrue(s.hasDraft)
        assertFalse(s.canOpen)
        assertFalse(s.canClose)
        assertFalse(s.doneCommits)
    }

    @Test
    fun penBar_twoPoints_openOn_closeOff_doneCommits() {
        val s = PenBarState(2)
        assertTrue(s.canOpen)
        assertFalse(s.canClose)
        assertTrue(s.doneCommits)
    }

    @Test
    fun penBar_threePoints_openAndCloseOn() {
        val s = PenBarState(3)
        assertTrue(s.canOpen)
        assertTrue(s.canClose)
        assertTrue(s.doneCommits)
        assertEquals("3 pts", s.countLabel(compact = false))
        assertEquals("3", s.countLabel(compact = true))
    }

    /* --------------------------------------------------- Stage 12: text bar */

    @Test
    fun textBarLabel_cardSaysEditingTitle_textUsesName() {
        assertEquals("Editing title", textBarLabel(node("Card", NodeType.CARD)))
        assertEquals("Editing Heading", textBarLabel(node("Heading", NodeType.TEXT)))
        assertEquals("Editing text", textBarLabel(node("  ", NodeType.TEXT)))
        assertEquals("Editing text", textBarLabel(null))
        assertEquals("Editing block text", ATOM_TEXT_BAR_LABEL)
    }

    @Test
    fun bottomChromeHidesWhileEditingTextOrAtom() {
        assertTrue(showsBottomChrome(StudioUiState()))
        assertFalse(showsBottomChrome(StudioUiState(editingTextNodeId = "n1")))
        assertFalse(showsBottomChrome(StudioUiState(atomInlineEdit = AtomInlineEdit("n1", "a1", "Hi"))))
    }

    /* ------------------------------------------------ Stage 11: anchored coach */

    @Test
    fun coachPlacement_staysOnScreenAtAllWidths() {
        val nav = 24f
        for (w in listOf(320f, 343f, 393f, 430f)) {
            val pill = coachPillRect(w, 852f, nav, pillWidth = 94f)
            assertEquals(w - 14f, pill.right, 0.01f)
            assertEquals(852f - nav - 74f, pill.bottom, 0.01f)
            assertEquals(48f, pill.height, 0.01f)
            val cardW = minOf(300f, w - 24f)
            val cardH = 224f
            val p = coachCardPlacement(pill, w, 852f, cardW, cardH)
            assertTrue("card left >= 12 at $w", p.left >= 12f)
            assertTrue("card right inside screen at $w", p.left + cardW <= w - 12f + 0.01f)
            assertTrue("card above pill at $w", p.top >= 12f)
            assertTrue("card does not cover pill at $w", p.top + cardH <= pill.top - 12f + 0.01f)
            assertTrue("arrow inside card at $w", p.arrowX in 22f..(cardW - 22f))
            assertTrue(p.above)
        }
    }

    @Test
    fun coachPlacement_narrowScreenShrinksCardToMargins() {
        val pill = coachPillRect(320f, 852f, 0f, pillWidth = 94f)
        val p = coachCardPlacement(pill, 320f, 852f, 296f, 196f)
        assertEquals(12f, p.left, 0.01f)
        assertEquals(12f + 296f, p.left + 296f, 0.01f)
    }

    @Test
    fun coachStepAndNextLabels() {
        assertEquals("Step 1 of 3", coachStepLabel(0))
        assertEquals("Step 2 of 3", coachStepLabel(1))
        assertEquals("Step 3 of 3", coachStepLabel(2))
        assertEquals("Next", coachNextLabel(0))
        assertEquals("Next", coachNextLabel(1))
        assertEquals("Done", coachNextLabel(2))
    }
}
