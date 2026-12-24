package com.example.inkstudio

import com.example.inkstudio.engine.touch.SpacingAlign
import com.example.inkstudio.engine.touch.SpacingAxis
import com.example.inkstudio.engine.touch.SpacingBox
import com.example.inkstudio.engine.touch.SpacingFrom
import com.example.inkstudio.engine.touch.SpacingMath
import com.example.inkstudio.engine.touch.SpacingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacingMathTest {

    private fun box(id: String, x: Float, y: Float, w: Float, h: Float) = SpacingBox(id, x, y, w, h)

    private fun x(r: com.example.inkstudio.engine.touch.SpacingResult, id: String): Float = r.positions.getValue(id).first
    private fun y(r: com.example.inkstudio.engine.touch.SpacingResult, id: String): Float = r.positions.getValue(id).second

    // ---------- default axis and union ----------

    @Test
    fun defaultAxisPicksTheLargerSpanWithHorizontalOnTies() {
        assertEquals(SpacingAxis.HORIZONTAL, SpacingMath.defaultAxis(emptyList()))
        val wide = listOf(box("a", 0f, 0f, 200f, 40f), box("b", 0f, 60f, 40f, 40f))
        assertEquals(SpacingAxis.HORIZONTAL, SpacingMath.defaultAxis(wide))
        val tall = listOf(box("a", 0f, 0f, 40f, 200f), box("b", 60f, 0f, 40f, 40f))
        assertEquals(SpacingAxis.VERTICAL, SpacingMath.defaultAxis(tall))
        val tie = listOf(box("a", 0f, 0f, 100f, 100f), box("b", 10f, 10f, 20f, 20f))
        assertEquals(SpacingAxis.HORIZONTAL, SpacingMath.defaultAxis(tie))
    }

    @Test
    fun unionBoundsCoversAllBoxes() {
        assertNull(SpacingMath.unionBounds(emptyList()))
        val u = SpacingMath.unionBounds(listOf(box("a", 10f, 20f, 30f, 40f), box("b", 70f, 5f, 20f, 15f)))!!
        assertEquals(10f, u.left, 0.001f)
        assertEquals(5f, u.top, 0.001f)
        assertEquals(90f, u.right, 0.001f)
        assertEquals(60f, u.bottom, 0.001f)
    }

    // ---------- equal gaps, horizontal ----------

    @Test
    fun twoBoxesHorizontalFromFirst() {
        val r = SpacingMath.spaceEvenly(
            listOf(box("a", 0f, 0f, 20f, 20f), box("b", 300f, 0f, 40f, 20f)),
            SpacingAxis.HORIZONTAL, 10f, SpacingMode.EQUAL_GAPS, SpacingFrom.FIRST, SpacingAlign.START
        )
        assertTrue(r.ok)
        assertEquals(0f, x(r, "a"), 0.01f)
        assertEquals(30f, x(r, "b"), 0.01f)
        assertEquals(0f, y(r, "a"), 0.01f)
        assertEquals(0f, r.step, 0.001f)
    }

    @Test
    fun threeMixedBoxesHorizontalFromFirstLastCenter() {
        val boxes = listOf(
            box("a", 10f, 0f, 20f, 30f),
            box("b", 60f, 0f, 50f, 20f),
            box("c", 200f, 0f, 10f, 40f)
        )
        // span: 80 + 2*10 = 100.
        val first = SpacingMath.spaceEvenly(boxes, SpacingAxis.HORIZONTAL, 10f, SpacingMode.EQUAL_GAPS, SpacingFrom.FIRST, SpacingAlign.START)
        assertEquals(10f, x(first, "a"), 0.01f)
        assertEquals(40f, x(first, "b"), 0.01f)
        assertEquals(100f, x(first, "c"), 0.01f)
        // From LAST: c ends where it ended (210), so the block starts at 110.
        val last = SpacingMath.spaceEvenly(boxes, SpacingAxis.HORIZONTAL, 10f, SpacingMode.EQUAL_GAPS, SpacingFrom.LAST, SpacingAlign.START)
        assertEquals(110f, x(last, "a"), 0.01f)
        assertEquals(140f, x(last, "b"), 0.01f)
        assertEquals(200f, x(last, "c"), 0.01f)
        // From CENTER: union is 10..210, centre 110; laid span is 100 -> block 60..160.
        val center = SpacingMath.spaceEvenly(boxes, SpacingAxis.HORIZONTAL, 10f, SpacingMode.EQUAL_GAPS, SpacingFrom.CENTER, SpacingAlign.START)
        assertEquals(60f, x(center, "a"), 0.01f)
        assertEquals(90f, x(center, "b"), 0.01f)
        assertEquals(150f, x(center, "c"), 0.01f)
        assertEquals(110f, (x(center, "a") + x(center, "c") + 10f) / 2f, 0.01f)
        // y never changes on the cross axis when all share the top.
        assertEquals(0f, y(first, "b"), 0.01f)
        assertEquals(0f, y(last, "b"), 0.01f)
        assertEquals(0f, y(center, "b"), 0.01f)
    }

    @Test
    fun tenBoxesHorizontalEqualGapsEveryGapIsExact() {
        val sizes = listOf(10f, 30f, 20f, 40f, 15f, 25f, 35f, 12f, 18f, 22f)
        val boxes = sizes.mapIndexed { i, s -> box("b$i", i * 37f, 5f, s, 20f) }
        val gap = 12f
        val r = SpacingMath.spaceEvenly(boxes, SpacingAxis.HORIZONTAL, gap, SpacingMode.EQUAL_GAPS, SpacingFrom.FIRST, SpacingAlign.START)
        assertTrue(r.ok)
        assertEquals(0f, x(r, "b0"), 0.01f)
        for (i in 0 until boxes.size - 1) {
            val end = x(r, "b$i") + sizes[i]
            val next = x(r, "b${i + 1}")
            assertEquals("gap $i", gap, next - end, 0.01f)
        }
    }

    // ---------- equal gaps, vertical ----------

    @Test
    fun threeMixedBoxesVerticalFromFirstLastCenter() {
        val boxes = listOf(
            box("a", 0f, 20f, 30f, 10f),
            box("b", 0f, 100f, 30f, 30f),
            box("c", 0f, 300f, 30f, 20f)
        )
        // laid span = 60 + 2*5 = 70; union 20..320, centre 170.
        val first = SpacingMath.spaceEvenly(boxes, SpacingAxis.VERTICAL, 5f, SpacingMode.EQUAL_GAPS, SpacingFrom.FIRST, SpacingAlign.START)
        assertEquals(20f, y(first, "a"), 0.01f)
        assertEquals(35f, y(first, "b"), 0.01f)
        assertEquals(70f, y(first, "c"), 0.01f)
        assertEquals(0f, x(first, "b"), 0.01f)
        val last = SpacingMath.spaceEvenly(boxes, SpacingAxis.VERTICAL, 5f, SpacingMode.EQUAL_GAPS, SpacingFrom.LAST, SpacingAlign.START)
        assertEquals(250f, y(last, "a"), 0.01f)
        assertEquals(265f, y(last, "b"), 0.01f)
        assertEquals(300f, y(last, "c"), 0.01f)
        val center = SpacingMath.spaceEvenly(boxes, SpacingAxis.VERTICAL, 5f, SpacingMode.EQUAL_GAPS, SpacingFrom.CENTER, SpacingAlign.START)
        assertEquals(135f, y(center, "a"), 0.01f)
        assertEquals(150f, y(center, "b"), 0.01f)
        assertEquals(185f, y(center, "c"), 0.01f)
    }

    @Test
    fun tenBoxesVerticalEqualGapsEveryGapIsExact() {
        val sizes = listOf(8f, 24f, 16f, 32f, 10f, 18f, 26f, 12f, 14f, 20f)
        val boxes = sizes.mapIndexed { i, s -> box("v$i", 50f, 200f - i * 9f, 40f, s) }
        val r = SpacingMath.spaceEvenly(boxes, SpacingAxis.VERTICAL, 7f, SpacingMode.EQUAL_GAPS, SpacingFrom.FIRST, SpacingAlign.START)
        assertTrue(r.ok)
        assertEquals(200f, y(r, "v0"), 0.01f)
        for (i in 0 until boxes.size - 1) {
            val end = y(r, "v$i") + sizes[i]
            assertEquals("gap $i", 7f, y(r, "v${i + 1}") - end, 0.01f)
        }
    }

    // ---------- fixed step ----------

    @Test
    fun fixedStepUsesFirstSizePlusGapAsPitch() {
        val boxes = listOf(
            box("a", 10f, 0f, 20f, 10f),
            box("b", 500f, 0f, 50f, 10f),
            box("c", 900f, 0f, 10f, 10f)
        )
        val r = SpacingMath.spaceEvenly(boxes, SpacingAxis.HORIZONTAL, 5f, SpacingMode.FIXED_STEP, SpacingFrom.FIRST, SpacingAlign.START)
        assertTrue(r.ok)
        assertEquals(25f, r.step, 0.001f)
        assertEquals(10f, x(r, "a"), 0.01f)
        assertEquals(35f, x(r, "b"), 0.01f)
        assertEquals(60f, x(r, "c"), 0.01f)
    }

    @Test
    fun fixedStepFromLastKeepsLastTrailingEdgeAndFromCenterCentres() {
        val boxes = listOf(
            box("a", 0f, 10f, 20f, 10f),
            box("b", 0f, 10f, 60f, 10f),
            box("c", 0f, 10f, 10f, 10f)
        )
        // pitch = 20 + 10 = 30. From LAST: the last item c keeps its leading edge 0 -> start = 0 - 2*30 = -60.
        val last = SpacingMath.spaceEvenly(boxes, SpacingAxis.HORIZONTAL, 10f, SpacingMode.FIXED_STEP, SpacingFrom.LAST, SpacingAlign.START)
        assertEquals(30f, last.step, 0.001f)
        assertEquals(-60f, x(last, "a"), 0.01f)
        assertEquals(-30f, x(last, "b"), 0.01f)
        assertEquals(0f, x(last, "c"), 0.01f)
        // From CENTER: union 0..60, centre 30; laid span = 2*30 + size(c)=10 -> 70 -> start -5, end 65, centre 30.
        val center = SpacingMath.spaceEvenly(boxes, SpacingAxis.HORIZONTAL, 10f, SpacingMode.FIXED_STEP, SpacingFrom.CENTER, SpacingAlign.START)
        assertEquals(-5f, x(center, "a"), 0.01f)
        assertEquals(25f, x(center, "b"), 0.01f)
        assertEquals(55f, x(center, "c"), 0.01f)
        assertEquals(30f, (x(center, "a") + x(center, "c") + 10f) / 2f, 0.01f)
    }

    @Test
    fun fixedStepVerticalWorksWithMixedHeights() {
        val boxes = listOf(box("a", 0f, 100f, 10f, 30f), box("b", 0f, 0f, 10f, 10f), box("c", 0f, 0f, 10f, 50f))
        val r = SpacingMath.spaceEvenly(boxes, SpacingAxis.VERTICAL, 8f, SpacingMode.FIXED_STEP, SpacingFrom.FIRST, SpacingAlign.START)
        assertEquals(38f, r.step, 0.001f)
        assertEquals(100f, y(r, "a"), 0.01f)
        assertEquals(138f, y(r, "b"), 0.01f)
        assertEquals(176f, y(r, "c"), 0.01f)
        assertEquals(0f, x(r, "b"), 0.01f)
    }

    // ---------- cross-axis alignment ----------

    @Test
    fun alignStartCenterEndUseTheFirstItem() {
        val boxes = listOf(
            box("a", 0f, 100f, 20f, 40f),
            box("b", 50f, 0f, 10f, 10f),
            box("c", 90f, -30f, 30f, 60f)
        )
        // first item y 100..140, centre 120, trail 140.
        val start = SpacingMath.spaceEvenly(boxes, SpacingAxis.HORIZONTAL, 0f, SpacingMode.EQUAL_GAPS, SpacingFrom.FIRST, SpacingAlign.START)
        assertEquals(100f, y(start, "b"), 0.01f)
        assertEquals(100f, y(start, "c"), 0.01f)
        val center = SpacingMath.spaceEvenly(boxes, SpacingAxis.HORIZONTAL, 0f, SpacingMode.EQUAL_GAPS, SpacingFrom.FIRST, SpacingAlign.CENTER)
        assertEquals(115f, y(center, "b"), 0.01f)
        assertEquals(90f, y(center, "c"), 0.01f)
        val end = SpacingMath.spaceEvenly(boxes, SpacingAxis.HORIZONTAL, 0f, SpacingMode.EQUAL_GAPS, SpacingFrom.FIRST, SpacingAlign.END)
        assertEquals(130f, y(end, "b"), 0.01f)
        assertEquals(80f, y(end, "c"), 0.01f)
    }

    @Test
    fun alignCenterOnVerticalAxisUsesFirstItemXAndCentre() {
        val boxes = listOf(box("a", 100f, 0f, 40f, 20f), box("b", 0f, 50f, 10f, 20f), box("c", 300f, 90f, 60f, 20f))
        val center = SpacingMath.spaceEvenly(boxes, SpacingAxis.VERTICAL, 4f, SpacingMode.EQUAL_GAPS, SpacingFrom.FIRST, SpacingAlign.CENTER)
        // first x 100..140, centre 120.
        assertEquals(115f, x(center, "b"), 0.01f)
        assertEquals(90f, x(center, "c"), 0.01f)
        val end = SpacingMath.spaceEvenly(boxes, SpacingAxis.VERTICAL, 4f, SpacingMode.EQUAL_GAPS, SpacingFrom.FIRST, SpacingAlign.END)
        assertEquals(130f, x(end, "b"), 0.01f)
        assertEquals(80f, x(end, "c"), 0.01f)
    }

    // ---------- groups and rotation are just boxes ----------

    @Test
    fun rotatedGroupMovesAsOneBoundingBox() {
        // A group "grp" is the rotated bounds of two children; placing it must
        // move the whole box and treat it as one item.
        val boxes = listOf(
            box("a", 0f, 0f, 20f, 20f),
            box("grp", 100f, 100f, 80f, 40f),
            box("c", 300f, 0f, 30f, 20f)
        )
        val r = SpacingMath.spaceEvenly(boxes, SpacingAxis.HORIZONTAL, 15f, SpacingMode.EQUAL_GAPS, SpacingFrom.FIRST, SpacingAlign.START)
        assertEquals(0f, x(r, "a"), 0.01f)
        assertEquals(35f, x(r, "grp"), 0.01f)
        assertEquals(130f, x(r, "c"), 0.01f)
        assertEquals(3, r.positions.size)
    }

    // ---------- errors ----------

    @Test
    fun errorsCoverSmallSelectionNegativeGapZeroOffsetAndBadCount() {
        val one = SpacingMath.spaceEvenly(listOf(box("a", 0f, 0f, 10f, 10f)), SpacingAxis.HORIZONTAL, 10f, SpacingMode.EQUAL_GAPS)
        assertFalse(one.ok)
        assertEquals("Select 2 or more", one.error)
        assertTrue(one.positions.isEmpty())

        val none = SpacingMath.spaceEvenly(emptyList(), SpacingAxis.HORIZONTAL, 10f, SpacingMode.EQUAL_GAPS)
        assertEquals("Select 2 or more", none.error)

        val neg = SpacingMath.spaceEvenly(
            listOf(box("a", 0f, 0f, 10f, 10f), box("b", 30f, 0f, 10f, 10f)),
            SpacingAxis.HORIZONTAL, -1f, SpacingMode.EQUAL_GAPS
        )
        assertEquals("Gap must be 0 or more", neg.error)

        val zero = SpacingMath.stepAndRepeat(box("a", 0f, 0f, 10f, 10f), 0f, 0f, 3, 3)
        assertFalse(zero.ok)
        assertEquals("Offset cannot be 0, 0", zero.error)
        assertTrue(zero.copies.isEmpty())

        val badCount = SpacingMath.stepAndRepeat(box("a", 0f, 0f, 10f, 10f), 10f, 0f, 0, 3)
        assertEquals("Count must be 1 or more", badCount.error)
        val badRows = SpacingMath.stepAndRepeat(box("a", 0f, 0f, 10f, 10f), 10f, 0f, 2, 0)
        assertEquals("Count must be 1 or more", badRows.error)
    }

    // ---------- step and repeat ----------

    @Test
    fun threeByFourGridGivesElevenCopiesRowMajor() {
        val r = SpacingMath.stepAndRepeat(box("a", 0f, 0f, 10f, 10f), 20f, 30f, 3, 4)
        assertTrue(r.ok)
        assertEquals(11, r.copies.size)
        assertEquals(12, r.totalObjects)
        assertFalse(r.capped)
        assertNull(r.note)
        // Column 0 row 0 is the original, so the first copy is column 1 row 0.
        assertEquals(1, r.copies[0].column)
        assertEquals(0, r.copies[0].row)
        assertEquals(20f, r.copies[0].dx, 0.001f)
        assertEquals(0f, r.copies[0].dy, 0.001f)
        assertEquals(2, r.copies[1].column)
        assertEquals(0, r.copies[1].row)
        assertEquals(0, r.copies[2].column)
        assertEquals(1, r.copies[2].row)
        assertEquals(0f, r.copies[2].dx, 0.001f)
        assertEquals(30f, r.copies[2].dy, 0.001f)
        val last = r.copies.last()
        assertEquals(2, last.column)
        assertEquals(3, last.row)
        assertEquals(40f, last.dx, 0.001f)
        assertEquals(90f, last.dy, 0.001f)
        assertTrue(r.copies.none { it.column == 0 && it.row == 0 })
    }

    @Test
    fun rowOnlyAndSingleCopy() {
        val row = SpacingMath.stepAndRepeat(box("a", 0f, 0f, 10f, 10f), 0f, 25f, 1, 5)
        assertTrue(row.ok)
        assertEquals(4, row.copies.size)
        assertEquals(listOf(25f, 50f, 75f, 100f), row.copies.map { it.dy })
        assertTrue(row.copies.all { it.dx == 0f })

        val single = SpacingMath.stepAndRepeat(box("a", 0f, 0f, 10f, 10f), 10f, 10f, 1, 1)
        assertTrue(single.ok)
        assertTrue(single.copies.isEmpty())
        assertEquals(1, single.totalObjects)
        assertFalse(single.capped)
    }

    @Test
    fun capStopsAtTwoHundredCopiesWithNoteAndExactTwoHundredIsNotCapped() {
        val capped = SpacingMath.stepAndRepeat(box("a", 0f, 0f, 10f, 10f), 10f, 10f, 21, 21)
        assertTrue(capped.ok)
        assertTrue(capped.capped)
        assertEquals(SpacingMath.MAX_LIVE_COPIES, capped.copies.size)
        assertEquals("Limited to 200 live copies", capped.note)
        // Row-major fill: 21 columns. Copy k is grid position k+1 (the original is position 0),
        // so the 200th copy (k = 199) is position 200 = row 9, column 11.
        val last = capped.copies.last()
        assertEquals(11, last.column)
        assertEquals(9, last.row)
        assertEquals(110f, last.dx, 0.01f)
        assertEquals(90f, last.dy, 0.01f)

        // Exactly 200 copies (201 objects) must not be flagged as capped.
        val exact = SpacingMath.stepAndRepeat(box("a", 0f, 0f, 10f, 10f), 10f, 0f, 201, 1)
        assertTrue(exact.ok)
        assertFalse(exact.capped)
        assertNull(exact.note)
        assertEquals(200, exact.copies.size)

        // 21 x 10 = 210 objects = 209 copies, so it is capped to 200 copies.
        val over = SpacingMath.stepAndRepeat(box("a", 0f, 0f, 10f, 10f), 10f, 0f, 21, 10)
        assertTrue(over.capped)
        assertEquals(200, over.copies.size)
    }

    @Test
    fun customCapIsHonoured() {
        val r = SpacingMath.stepAndRepeat(box("a", 0f, 0f, 10f, 10f), 5f, 5f, 4, 4, maxCopies = 5)
        assertTrue(r.capped)
        assertEquals(5, r.copies.size)
        assertEquals("Limited to 5 live copies", r.note)
    }

    // ---------- drag gap guide and snap ----------

    @Test
    fun nearestGapsFindsBeforeAndAfterNeighboursOnTheSameRow() {
        val left = box("l", 0f, 0f, 20f, 20f)
        val moving = box("m", 50f, 5f, 30f, 20f)
        val right = box("r", 150f, 0f, 20f, 20f)
        val otherRow = box("o", 100f, 500f, 20f, 20f) // no cross overlap: ignored
        val gaps = SpacingMath.nearestGaps(moving, listOf(left, right, otherRow), SpacingAxis.HORIZONTAL)!!
        assertEquals(30f, gaps.first, 0.01f)   // 50 - 20
        assertEquals(70f, gaps.second, 0.01f)  // 150 - 80
    }

    @Test
    fun nearestGapsUsesNaNForMissingSideAndNullWhenNoOverlap() {
        val left = box("l", 0f, 0f, 20f, 20f)
        val moving = box("m", 50f, 0f, 30f, 20f)
        val gaps = SpacingMath.nearestGaps(moving, listOf(left), SpacingAxis.HORIZONTAL)!!
        assertEquals(30f, gaps.first, 0.01f)
        assertTrue(gaps.second.isNaN())

        val empty = SpacingMath.nearestGaps(moving, emptyList(), SpacingAxis.HORIZONTAL)
        assertNull(empty)
        val offRow = SpacingMath.nearestGaps(moving, listOf(box("o", 0f, 600f, 20f, 20f)), SpacingAxis.HORIZONTAL)
        assertNull(offRow)
        // Corner touch is not an overlap.
        val diagonal = SpacingMath.nearestGaps(box("m", 50f, 20f, 10f, 10f), listOf(box("o", 0f, 0f, 20f, 20f)), SpacingAxis.HORIZONTAL)
        assertNull(diagonal)
    }

    @Test
    fun nearestGapsWorksOnTheVerticalAxisForTheSameColumn() {
        val top = box("t", 0f, 0f, 20f, 20f)
        val moving = box("m", 3f, 40f, 20f, 10f)
        val bottom = box("b", 0f, 100f, 20f, 20f)
        val gaps = SpacingMath.nearestGaps(moving, listOf(top, bottom), SpacingAxis.VERTICAL)!!
        assertEquals(20f, gaps.first, 0.01f)  // 40 - 20
        assertEquals(50f, gaps.second, 0.01f) // 100 - 50
    }

    @Test
    fun snapGapDeltaEqualisesGapsWithinThreshold() {
        val left = box("l", 0f, 0f, 20f, 20f)
        val moving = box("m", 50f, 0f, 30f, 20f) // gap before = 30
        val right = box("r", 96f, 0f, 20f, 20f) // gap after = 16
        // delta = (16 - 30) / 2 = -7; within threshold 10, rejected by threshold 6.
        assertNull(SpacingMath.snapGapDelta(moving, listOf(left, right), SpacingAxis.HORIZONTAL, threshold = 6f))
        val d = SpacingMath.snapGapDelta(moving, listOf(left, right), SpacingAxis.HORIZONTAL, threshold = 10f)!!
        assertEquals(-7f, d, 0.01f)
        val moved = moving.copy(x = moving.x + d)
        val gaps = SpacingMath.nearestGaps(moved, listOf(left, right), SpacingAxis.HORIZONTAL)!!
        assertEquals(23f, gaps.first, 0.01f)
        assertEquals(23f, gaps.second, 0.01f)
        assertEquals(gaps.first, gaps.second, 0.01f)

        // Vertical axis equalising: gap before 20, gap after 36 -> delta +8.
        val top = box("t", 0f, 0f, 20f, 20f)
        val m2 = box("m2", 0f, 40f, 20f, 10f)
        val bottom = box("b", 0f, 86f, 20f, 20f)
        val dv = SpacingMath.snapGapDelta(m2, listOf(top, bottom), SpacingAxis.VERTICAL, threshold = 8f)!!
        assertEquals(8f, dv, 0.01f)
        val movedV = m2.copy(y = m2.y + dv)
        val gapsV = SpacingMath.nearestGaps(movedV, listOf(top, bottom), SpacingAxis.VERTICAL)!!
        assertEquals(28f, gapsV.first, 0.01f)
        assertEquals(28f, gapsV.second, 0.01f)
    }

    @Test
    fun snapGapDeltaRejectsBigCorrectionsAndMissingSides() {
        val left = box("l", 0f, 0f, 20f, 20f)
        val moving = box("m", 50f, 0f, 30f, 20f) // gap before 30
        val farRight = box("r", 400f, 0f, 20f, 20f) // gap after 320
        assertNull(SpacingMath.snapGapDelta(moving, listOf(left, farRight), SpacingAxis.HORIZONTAL, threshold = 6f))
        // Only one side.
        assertNull(SpacingMath.snapGapDelta(moving, listOf(left), SpacingAxis.HORIZONTAL, threshold = 6f))
        assertNull(SpacingMath.snapGapDelta(moving, emptyList(), SpacingAxis.HORIZONTAL, threshold = 6f))
        // No cross overlap.
        assertNull(
            SpacingMath.snapGapDelta(
                moving,
                listOf(left, box("r", 86f, 900f, 20f, 20f)),
                SpacingAxis.HORIZONTAL,
                threshold = 6f
            )
        )
    }
}
