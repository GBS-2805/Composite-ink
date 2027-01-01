package com.example.inkstudio

import com.example.inkstudio.engine.Affine2D
import com.example.inkstudio.engine.PlacementCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PlacementCacheTest {

    @Test
    fun childPlacementIsParentTimesLocalAndCachedPerFrame() {
        val cache = PlacementCache<String>()
        val page = cache.placement("page", null, 1L, "page-token") { Affine2D.translate(10f, 0f) }
        val child = cache.placement("child", "page", 1L, "local-1") { Affine2D.translate(0f, 5f) }
        assertEquals(10f, page.mapX(0f, 0f), 0.001f)
        assertEquals(10f, child.mapX(0f, 0f), 0.001f)
        assertEquals(5f, child.mapY(0f, 0f), 0.001f)
        assertEquals(11f, child.mapX(1f, 1f), 0.001f)
        assertEquals(6f, child.mapY(1f, 1f), 0.001f)

        val hitsBefore = cache.hits
        val again = cache.placement("child", "page", 1L, "local-1") { error("local not rebuilt") }
        assertEquals(child, again)
        assertEquals(hitsBefore + 2, cache.hits)

        // A new frame recomputes the parent, the local and the absolute placement,
        // even when the child is asked for before the parent.
        val framed = cache.placement("child", "page", 2L, "local-1") { Affine2D.translate(0f, 7f) }
        assertEquals(10f, framed.mapX(0f, 0f), 0.001f)
        assertEquals(7f, framed.mapY(0f, 0f), 0.001f)
        assertEquals(4, cache.localComputes)
    }

    @Test
    fun aChangeInvalidatesDownTheTreeAndParentTimesLocalStillHolds() {
        val cache = PlacementCache<String>()
        cache.placement("root", null, 1L, "r1") { Affine2D.translate(1f, 0f) }
        cache.placement("child", "root", 1L, "c1") { Affine2D.translate(0f, 2f) }
        val grandchild = cache.placement("grand", "child", 1L, "g1") { Affine2D.scale(2f) }
        assertEquals(1f, grandchild.mapX(0f, 0f), 0.001f)
        assertEquals(2f, grandchild.mapY(0f, 0f), 0.001f)
        assertEquals(3f, grandchild.mapX(1f, 0f), 0.001f)
        assertNotNull(cache.cached("grand"))

        // A local change on the child invalidates the child and its grandchild.
        cache.placement("child", "root", 1L, "c2") { Affine2D.translate(0f, 6f) }
        assertNull(cache.cached("grand"))
        val moved = cache.placement("grand", "child", 1L, "g1") { Affine2D.scale(2f) }
        assertEquals(1f, moved.mapX(0f, 0f), 0.001f)
        assertEquals(6f, moved.mapY(0f, 0f), 0.001f)
        assertEquals(3f, moved.mapX(1f, 0f), 0.001f)

        // A change at the root invalidates the whole tree below it.
        cache.placement("root", null, 1L, "r2") { Affine2D.translate(5f, 0f) }
        assertNull(cache.cached("child"))
        assertNull(cache.cached("grand"))
        val afterRoot = cache.placement("grand", "child", 1L, "g1") { Affine2D.scale(2f) }
        assertEquals(5f, afterRoot.mapX(0f, 0f), 0.001f)
        assertEquals(6f, afterRoot.mapY(0f, 0f), 0.001f)
        assertEquals(7f, afterRoot.mapX(1f, 0f), 0.001f)
    }

    @Test
    fun aChildAskedBeforeItsParentIsRecomputedWhenTheParentArrives() {
        val cache = PlacementCache<String>()
        // No parent entry yet: the child falls back to an identity parent.
        val early = cache.placement("child", "root", 1L, "c1") { Affine2D.translate(0f, 2f) }
        assertEquals(0f, early.mapX(0f, 0f), 0.001f)
        // Placing the parent invalidates the child, which recomputes from it.
        cache.placement("root", null, 1L, "r1") { Affine2D.translate(5f, 0f) }
        assertNull(cache.cached("child"))
        val moved = cache.placement("child", "root", 1L, "c1") { error("local not rebuilt") }
        assertEquals(5f, moved.mapX(0f, 0f), 0.001f)
        assertEquals(2f, moved.mapY(0f, 0f), 0.001f)
    }
}
