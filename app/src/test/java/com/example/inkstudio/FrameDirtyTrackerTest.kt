package com.example.inkstudio

import com.example.inkstudio.engine.DirtyRect
import com.example.inkstudio.engine.FrameDirtyTracker
import com.example.inkstudio.engine.SceneFrameDamageTracker
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FrameDirtyTrackerTest {

    @Test
    fun twoChangesInOneFrameMergeIntoNonOverlappingParts() {
        val tracker = FrameDirtyTracker(100, 100)
        tracker.beginFrame(100, 100)
        tracker.commit() // first frame is full
        tracker.beginFrame(100, 100)
        tracker.add(DirtyRect(0, 0, 20, 20))
        tracker.add(DirtyRect(10, 10, 20, 20))
        val merged = tracker.commit()
        assertEquals(
            listOf(
                DirtyRect(0, 0, 20, 20),
                DirtyRect(20, 10, 10, 10),
                DirtyRect(10, 20, 20, 10)
            ),
            merged
        )
        for (i in merged.indices) {
            for (j in i + 1 until merged.size) {
                assertFalse("rects must not overlap", merged[i].intersects(merged[j]))
            }
        }
        assertEquals(700, merged.sumOf { it.width * it.height })
    }

    @Test
    fun clipIsAddedToTargetBounds() {
        val tracker = FrameDirtyTracker(60, 60)
        tracker.beginFrame(60, 60)
        tracker.commit()
        tracker.beginFrame(60, 60)
        tracker.add(DirtyRect(-5, -5, 15, 15))
        tracker.add(DirtyRect(55, 55, 20, 20))
        assertEquals(
            listOf(
                DirtyRect(0, 0, 10, 10),
                DirtyRect(55, 55, 5, 5)
            ),
            tracker.commit()
        )
    }

    @Test
    fun fullCanvasChangeMarksEverythingDirty() {
        val tracker = FrameDirtyTracker(320, 480)
        tracker.beginFrame(320, 480)
        assertEquals(listOf(DirtyRect(0, 0, 320, 480)), tracker.commit())
        tracker.beginFrame(320, 480)
        tracker.add(DirtyRect(10, 10, 20, 20))
        tracker.markFull()
        assertEquals(listOf(DirtyRect(0, 0, 320, 480)), tracker.commit())
        assertTrue(tracker.lastWasFull)
    }

    private val rect = SceneNode(
        id = "r1",
        name = "Box",
        type = NodeType.RECT,
        x = 10f,
        y = 10f,
        width = 20f,
        height = 20f,
        fill = FillValue("#EB631B")
    )

    @Test
    fun sceneTrackerBoundsASimpleMoveAndFallsBackToFullForComplexChanges() {
        val tracker = SceneFrameDamageTracker()
        val identity: (Float, Float) -> Pair<Float, Float> = { x, y -> x to y }
        val first = tracker.compute(100, 100, signature = "ui", nodes = listOf(rect), bounded = true, worldToScreen = identity)
        assertEquals(listOf(DirtyRect(0, 0, 100, 100)), first)
        val same = tracker.compute(100, 100, signature = "ui", nodes = listOf(rect), bounded = true, worldToScreen = identity)
        assertEquals(emptyList<DirtyRect>(), same)
        val moved = tracker.compute(
            100, 100, signature = "ui", nodes = listOf(rect.copy(x = 40f)), bounded = true, worldToScreen = identity
        )
        assertEquals(2, moved.size)
        assertTrue(moved.any { it.x <= 10 && it.right >= 30 })
        assertTrue(moved.any { it.x <= 40 && it.right >= 60 })
        val textChanged = tracker.compute(
            100, 100, signature = "ui",
            nodes = listOf(rect.copy(x = 40f, type = NodeType.TEXT, text = "hi")),
            bounded = true, worldToScreen = identity
        )
        assertEquals(listOf(DirtyRect(0, 0, 100, 100)), textChanged)
        val uiChanged = tracker.compute(
            100, 100, signature = "other", nodes = listOf(rect.copy(x = 40f)), bounded = true, worldToScreen = identity
        )
        assertEquals(listOf(DirtyRect(0, 0, 100, 100)), uiChanged)
    }
}
