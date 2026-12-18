package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.model.BrandId
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Both block drop paths (Catalogue card drop and Bench "Drop on board") must
 * create a live HTML block node, never a static native BlockStyle node.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DropRoutingTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun awaitState(vm: StudioViewModel, pred: (StudioUiState) -> Boolean): StudioUiState {
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            val state = vm.uiState.value
            if (pred(state)) return state
            Thread.sleep(50)
        }
        throw AssertionError("ViewModel state did not load in time")
    }

    @Test
    fun catalogueDropCreatesLiveHtmlBlock() {
        val vm = StudioViewModel(app)
        val loaded = awaitState(vm) { it.catalogueItems.size == 584 && it.htmlBlocks.size >= 584 }
        val item = loaded.catalogueItems.first { it.brand == BrandId.reactbits }
        val before = loaded.nodes.size
        vm.dropCatalogueItemOnCanvas(item)
        val state = vm.uiState.value
        assertEquals(before + 1, state.nodes.size)
        val node = state.nodes.last()
        assertEquals(item.id, node.htmlBlockId)
        assertNull(node.blockStyle)
        assertTrue("dropped node is not a live HTML record",
            state.htmlBlocks.any { it.id == node.htmlBlockId })
    }

    @Test
    fun benchDropCreatesLiveHtmlBlock() {
        val vm = StudioViewModel(app)
        val loaded = awaitState(vm) {
            it.catalogueItems.isNotEmpty() && it.benchBlocks.isNotEmpty() && it.htmlBlocks.isNotEmpty()
        }
        val block = loaded.benchBlocks.first()
        val before = loaded.nodes.size
        vm.promoteBenchBlockToCanvas(block)
        val state = vm.uiState.value
        assertEquals(before + 1, state.nodes.size)
        val node = state.nodes.last()
        assertEquals(block.itemId, node.htmlBlockId)
        assertNull(node.blockStyle)
        assertNotNull(state.htmlBlocks.firstOrNull { it.id == node.htmlBlockId })
    }
}
