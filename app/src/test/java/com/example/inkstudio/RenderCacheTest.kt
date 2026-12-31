package com.example.inkstudio

import com.example.inkstudio.engine.EffectStep
import com.example.inkstudio.engine.RenderCacheManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class RenderCacheTest {

    private fun chain(amount: String = "50") = listOf(
        EffectStep("grain", mapOf("amount" to amount, "seed" to "7")),
        EffectStep("texture", mapOf("name" to "paper"))
    )

    @Test
    fun sameChainParamsAndFrameReusesTheCachedResult() {
        val cache = RenderCacheManager<String>()
        var builds = 0
        val first = cache.getOrBuild(chain(), 12) { builds++; "frame-12" }
        val second = cache.getOrBuild(chain(), 12) { builds++; "again" }
        assertSame(first, second)
        assertEquals(1, builds)
        assertEquals(1, cache.size())
    }

    @Test
    fun changedParamsGiveANewAliasAndKeepOldEntryToAgeOut() {
        val cache = RenderCacheManager<String>()
        val first = cache.getOrBuild(chain("50"), 12) { "a" }
        val second = cache.getOrBuild(chain("80"), 12) { "b" }
        assertNotEquals(cache.alias(chain("50"), 12), cache.alias(chain("80"), 12))
        assertEquals("a", first)
        assertEquals("b", second)
        assertEquals(2, cache.size())
        var rebuilds = 0
        assertEquals("a", cache.getOrBuild(chain("50"), 12) { rebuilds++; "c" })
        assertEquals(0, rebuilds)
    }

    @Test
    fun changedFrameGivesANewAlias() {
        val cache = RenderCacheManager<String>()
        assertNotEquals(cache.alias(chain(), 1), cache.alias(chain(), 2))
        cache.getOrBuild(chain(), 1) { "f1" }
        cache.getOrBuild(chain(), 2) { "f2" }
        assertEquals(2, cache.size())
    }

    @Test
    fun aliasIncludesTheWholeEffectChainInOrder() {
        val cache = RenderCacheManager<String>()
        val a = listOf(EffectStep("grain", mapOf("amount" to "10")), EffectStep("texture"))
        val b = listOf(EffectStep("texture"), EffectStep("grain", mapOf("amount" to "10")))
        assertNotEquals(cache.alias(a, 1), cache.alias(b, 1))
    }

    @Test
    fun frameContextReleasesOnlyThatPreviewFrame() {
        val released = mutableListOf<String>()
        val cache = RenderCacheManager<String> { released += it }
        cache.getOrBuild(chain(), 1) { "f1" }
        val context = cache.frameContext(2)
        assertEquals("f2", context.getOrBuild(chain()) { "f2" })
        assertEquals("f2", context.getOrBuild(chain()) { "unused" })
        context.release()
        assertEquals(listOf("f2"), released)
        assertEquals(1, cache.size())
        var builds = 0
        assertEquals("f1", cache.getOrBuild(chain(), 1) { builds++; "new" })
        assertEquals(0, builds)
        assertTrue(cache.alias(chain(), 1).contains("frame=1"))
    }

    @Test
    fun clearReleasesEveryCachedEntry() {
        val released = mutableListOf<String>()
        val cache = RenderCacheManager<String> { released += it }
        cache.getOrBuild(chain("10"), 1) { "a" }
        cache.getOrBuild(chain("20"), 2) { "b" }
        cache.clear()
        assertEquals(setOf("a", "b"), released.toSet())
        assertEquals(0, cache.size())
    }
}
