package com.example.inkstudio

import com.example.inkstudio.engine.EnginePool
import com.example.inkstudio.engine.StyleDrawList
import com.example.inkstudio.engine.StyleKey
import com.example.inkstudio.engine.StyleKind
import com.example.inkstudio.engine.StyleShapeSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class EnginePoolTest {

    private class Box {
        val parts = mutableListOf<String>()
        var resets = 0
    }

    @Test
    fun poolDoublesCapacityWhenExhaustedAndReusesReleasedObjects() {
        var created = 0
        val pool = EnginePool(
            initialCapacity = 2,
            create = { created++; Box() },
            reset = { it.resets++; it.parts.clear() }
        )
        val a = pool.acquire()
        val b = pool.acquire()
        assertEquals(2, pool.capacity)
        assertEquals(2, created)
        val c = pool.acquire()
        assertEquals(4, pool.capacity)
        assertEquals(3, created)

        a.parts.add("old")
        pool.release(a)
        val reused = pool.acquire()
        assertSame(a, reused)
        assertEquals(1, a.resets)
        assertTrue(a.parts.isEmpty())
        assertEquals(3, pool.created)
        assertEquals(1, pool.reused)
        assertEquals(4, pool.capacity)
    }

    @Test
    fun styleDrawListReleasesTheOldShapeToThePoolWhenGeometryChanges() {
        val pool = EnginePool(
            initialCapacity = 2,
            create = { Box() },
            reset = { it.resets++; it.parts.clear() }
        )
        val fill = StyleKey(StyleKind.FILL, "fill")
        val list = StyleDrawList(
            createPath = { pool.acquire() },
            clearPath = { it.parts.clear() },
            appendPath = { into, shape -> into.parts.addAll(shape.parts) },
            releasePath = { pool.release(it) }
        )
        var builds = 0
        val build: (StyleShapeSpec) -> Box = { spec ->
            builds++
            pool.acquire().also {
                it.parts.clear()
                it.parts.add(spec.geometry.toString())
            }
        }

        list.setFrame(listOf(StyleShapeSpec("a", fill, geometry = "g1")))
        list.render(build)
        val first = list.shapePath(fill, "a")!!
        assertEquals(1, builds)
        assertEquals("g1", first.parts.single())

        // Same geometry: no rebuild and no release.
        list.setFrame(listOf(StyleShapeSpec("a", fill, geometry = "g1")))
        list.render(build)
        assertEquals(1, builds)
        assertSame(first, list.shapePath(fill, "a"))

        // New geometry: the old path goes back to the pool and the builder gets it again.
        list.setFrame(listOf(StyleShapeSpec("a", fill, geometry = "g2")))
        list.render(build)
        val second = list.shapePath(fill, "a")!!
        assertEquals(2, builds)
        assertSame(first, second)
        assertEquals("g2", second.parts.single())
        assertEquals(1, first.resets)
        assertTrue(pool.reused >= 1)
        assertTrue(pool.released >= 1)
    }
}
