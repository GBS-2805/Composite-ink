package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HistoryWiringTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun node(id: String, x: Float) = SceneNode(
        id = id, name = id, type = NodeType.RECT, x = x, y = 0f, width = 20f, height = 20f
    )

    private fun readyVm(): StudioViewModel {
        val vm = StudioViewModel(app)
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60))
            val s = vm.uiState.value
            if (s.canvasWidthDp > 0f && s.catalogueItems.isNotEmpty() && s.activeBoardId.isNotBlank()) break
            Thread.sleep(30)
        }
        return vm
    }

    @Test
    fun undoRecompilesBranchAndPreviewCanContinueWithNewEdits() {
        val vm = readyVm()
        vm.addNode(node("hg1", 10f))
        vm.addNode(node("hg2", 20f))
        assertTrue(vm.uiState.value.nodes.any { it.id == "hg2" })

        vm.undo()
        assertFalse(vm.uiState.value.nodes.any { it.id == "hg2" })
        assertTrue(vm.uiState.value.nodes.any { it.id == "hg1" })
        assertTrue(vm.historyStepCount() > 0)

        // New edits after undo make a new branch; the old branch stays a tip.
        vm.addNode(node("hg3", 30f))
        vm.addNode(node("hg4", 40f))
        assertTrue(vm.historyTips().size >= 2)

        val oldTip = vm.historyTips().firstOrNull { id ->
            vm.previewHistoryStep(id)
            vm.uiState.value.nodes.any { it.id == "hg2" }
        }
        assertNotNull("the pre-undo branch must stay previewable", oldTip)
        assertTrue(vm.uiState.value.nodes.any { it.id == "hg2" })

        // Edits continue from the previewed step.
        vm.addNode(node("hg5", 50f))
        assertTrue(vm.uiState.value.nodes.any { it.id == "hg5" })
        assertTrue(vm.historyStepCount() >= 4)
    }
}
