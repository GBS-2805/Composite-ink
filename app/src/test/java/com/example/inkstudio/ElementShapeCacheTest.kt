package com.example.inkstudio

import com.example.inkstudio.engine.ElementShapeCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class ElementShapeCacheTest {

    private data class Element(val id: String)

    @Test
    fun shapeIsCachedPerElementObjectAndThemeAndReleasedWhenRegenerated() {
        var generated = 0
        val released = mutableListOf<String>()
        val cache = ElementShapeCache<Any, String> { released += it }
        val element = Element("e1")

        val light = cache.getOrGenerate(element, "light") { "shape-light-${++generated}" }
        assertEquals("shape-light-1", light)
        assertSame(light, cache.getOrGenerate(element, "light") { "should-not-run" })
        assertEquals(1, generated)
        assertEquals(1, cache.hits)
        assertEquals(0, released.size)

        // Another theme regenerates the shape and releases the old one.
        val dark = cache.getOrGenerate(element, "dark") { "shape-dark-${++generated}" }
        assertEquals("shape-dark-2", dark)
        assertEquals(2, generated)
        assertEquals(listOf("shape-light-1"), released)
        assertNull(cache.get(element, "light"))
        assertNull(cache.get(element, null))
        assertSame(dark, cache.get(element, "dark"))
        assertSame(dark, cache.get(element, ElementShapeCache.ANY_THEME))

        // Identity, not value equality: an equal but new element has no entry.
        val copy = Element("e1")
        assertEquals(copy, element)
        assertNull(cache.get(copy, "dark"))
        val copyShape = cache.getOrGenerate(copy, "dark") { generated++; "shape-dark-copy" }
        assertNotSame(dark, copyShape)
        assertEquals(3, generated)

        cache.delete(copy)
        assertEquals(listOf("shape-light-1", "shape-dark-copy"), released)
        cache.clear()
        assertEquals(listOf("shape-light-1", "shape-dark-copy", "shape-dark-2"), released)
    }

}
