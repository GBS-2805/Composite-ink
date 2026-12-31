package com.example.inkstudio

import com.example.inkstudio.engine.SceneNonce
import com.example.inkstudio.engine.SceneRenderMemo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneNonceTest {

    @Test
    fun sceneUpdateBumpsTheNonceAndNotifiesSubscribers() {
        val values = ArrayDeque(listOf(7, 11, 13))
        val nonce = SceneNonce { values.removeFirst() }
        var notices = 0
        val callback: () -> Unit = { notices += 1 }
        nonce.onUpdate(callback)
        assertEquals(7, nonce.value)

        val bumped = nonce.triggerUpdate()
        assertEquals(11, bumped)
        assertNotEquals(7, nonce.value)
        assertEquals(1, notices)

        assertThrows(IllegalArgumentException::class.java) { nonce.onUpdate(callback) }
        nonce.offUpdate(callback)
        nonce.triggerUpdate()
        assertEquals(1, notices)
        assertThrows(IllegalArgumentException::class.java) { nonce.offUpdate(callback) }
    }

    @Test
    fun memoKeyUsesSceneNonceAndFoldsInPlaceElementNonce() {
        var next = 100
        val nonce = SceneNonce { next++ }
        val memo = SceneRenderMemo<String>()
        var builds = 0
        fun visible(elementNonce: Int? = null): String = memo.get(
            nonce.memoKey(elementNonce = elementNonce, inputs = "viewport"),
            build = { builds++; "elements-$builds" }
        )

        assertEquals("elements-1", visible())
        assertEquals("elements-1", visible())

        // An element mutated in place without a scene update has its own nonce.
        assertEquals("elements-2", visible(elementNonce = 5))
        assertEquals("elements-2", visible(elementNonce = 5))

        // A scene update invalidates the old key even for an unchanged viewport.
        nonce.triggerUpdate()
        assertEquals("elements-3", visible(elementNonce = 5))
        assertTrue(builds == 3)
    }
}
