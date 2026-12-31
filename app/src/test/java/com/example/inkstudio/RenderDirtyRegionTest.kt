package com.example.inkstudio

import com.example.inkstudio.engine.DirtyRect
import com.example.inkstudio.engine.RenderDirtyRegion
import com.example.inkstudio.engine.SceneFrameDamageTracker
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RenderDirtyRegionTest {

    @Test
    fun adjacentSameRowRectsMergeIntoOne() {
        val tracking = RenderDirtyRegion(100, 100)
        tracking.add(DirtyRect(0, 0, 10, 10))
        tracking.add(DirtyRect(10, 0, 10, 10))
        val merged = tracking.commit()
        assertEquals(listOf(DirtyRect(0, 0, 20, 10)), merged)
        assertEquals(merged, tracking.merged())
        assertEquals(merged, tracking.dirtyRegions)
    }

    @Test
    fun sameColumnNeighboursMergeIntoOne() {
        val tracking = RenderDirtyRegion(100, 100)
        tracking.add(DirtyRect(5, 0, 10, 10))
        tracking.add(DirtyRect(5, 10, 10, 10))
        assertEquals(listOf(DirtyRect(5, 0, 10, 20)), tracking.commit())
    }

    @Test
    fun containedRectIsDropped() {
        val tracking = RenderDirtyRegion(100, 100)
        tracking.add(DirtyRect(0, 0, 20, 20))
        tracking.add(DirtyRect(5, 5, 5, 5))
        assertEquals(listOf(DirtyRect(0, 0, 20, 20)), tracking.commit())
    }

    @Test
    fun intersectingRectsAreSplitIntoNonOverlappingParts() {
        val tracking = RenderDirtyRegion(100, 100)
        tracking.add(DirtyRect(0, 0, 20, 20))
        tracking.add(DirtyRect(10, 10, 20, 20))
        val merged = tracking.commit()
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
    }

    @Test
    fun addClipsToTargetBoundsAndUsesCoarsePartitions() {
        val tracking = RenderDirtyRegion(64, 64, partitioning = 16)
        tracking.add(DirtyRect(-5, -5, 15, 15))
        assertEquals(listOf(DirtyRect(0, 0, 10, 10)), tracking.commit())
        tracking.add(DirtyRect(40, 40, 10, 10))
        tracking.add(DirtyRect(45, 45, 10, 10))
        assertEquals(
            listOf(
                DirtyRect(40, 40, 10, 10),
                DirtyRect(50, 45, 5, 5),
                DirtyRect(45, 50, 10, 5)
            ),
            tracking.commit()
        )
    }

    @Test
    fun workersCanAddRectsAtTheSameTime() {
        val tracking = RenderDirtyRegion(200, 200, partitioning = 16)
        val pool = Executors.newFixedThreadPool(4)
        val jobs = (0 until 4).map { worker ->
            pool.submit {
                for (i in 0 until 10) {
                    val x = worker * 40 + (i % 5) * 8
                    val y = (i / 5) * 20
                    tracking.add(DirtyRect(x, y, 4, 4))
                }
            }
        }
        jobs.forEach { it.get(10, TimeUnit.SECONDS) }
        pool.shutdownNow()
        val merged = tracking.commit()
        assertEquals(40, merged.size)
        assertEquals(40 * 16, merged.sumOf { it.width * it.height })
    }

    @Test
    fun damageTrackerUsesSceneNonceAndElementNonce() {
        val node = SceneNode(
            id = "n",
            name = "N",
            type = NodeType.RECT,
            x = 10f, y = 10f, width = 20f, height = 20f
        )
        val nodes = listOf(node)
        val tracker = SceneFrameDamageTracker()
        fun compute(sceneNonce: Int, elementNonce: Int): List<DirtyRect> = tracker.compute(
            width = 100,
            height = 100,
            signature = "scene",
            nodes = nodes,
            bounded = true,
            screenPadding = 0f,
            worldToScreen = { x, y -> x to y },
            sceneNonce = sceneNonce,
            elementNonces = mapOf("n" to elementNonce)
        )

        assertEquals(listOf(DirtyRect(0, 0, 100, 100)), compute(1, 1))
        assertTrue(compute(1, 1).isEmpty())

        // A scene update marks the whole canvas, even when an element also changed.
        assertEquals(listOf(DirtyRect(0, 0, 100, 100)), compute(2, 2))

        // An in-place element change without a scene update marks that node's box.
        val elementDamage = compute(2, 3)
        assertTrue(elementDamage.isNotEmpty())
        assertFalse(elementDamage.any { it.width >= 100 && it.height >= 100 })
        assertTrue(elementDamage.any { it.x <= 10 && it.right >= 30 && it.y <= 10 && it.bottom >= 30 })
    }

    @Test
    fun clearResetsPendingAndMergedRects() {
        val tracking = RenderDirtyRegion(32, 32)
        tracking.add(DirtyRect(0, 0, 5, 5))
        assertTrue(tracking.commit().isNotEmpty())
        tracking.clear()
        assertTrue(tracking.merged().isEmpty())
        assertTrue(tracking.commit().isEmpty())
    }
}
