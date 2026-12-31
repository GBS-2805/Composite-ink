package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.BoardStore
import com.example.inkstudio.model.SceneOutputs
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** The export tab output controls change the saved main and preview blocks. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class OutputControlsTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun readyVm(): StudioViewModel {
        val vm = StudioViewModel(app)
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60))
            val s = vm.uiState.value
            if (s.canvasWidthDp > 0f && s.catalogueItems.isNotEmpty() && s.activeBoardId.isNotBlank()) return vm
            Thread.sleep(30)
        }
        throw AssertionError("ViewModel did not load in time")
    }

    @Test
    fun controlUpdateSetsMainAndPreviewAndAutosavesThem() {
        val vm = readyVm()
        val boardId = vm.uiState.value.activeBoardId
        val expected = SceneOutputs(
            main = vm.uiState.value.outputs.main.copy(rangeStart = 12, rangeEnd = 48, fps = 30.0),
            preview = vm.uiState.value.outputs.preview.copy(rangeStart = 4, rangeEnd = 24, shrink = 3)
        )
        vm.updateSceneOutputs {
            it.copy(
                main = it.main.copy(rangeStart = 12, rangeEnd = 48, fps = 30.0),
                preview = it.preview.copy(rangeStart = 4, rangeEnd = 24, shrink = 3)
            )
        }
        assertEquals(expected, vm.uiState.value.outputs)

        val deadline = System.currentTimeMillis() + 15_000
        var saved: SceneOutputs? = null
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(80))
            saved = BoardStore.loadBoard(app, boardId)?.project?.outputs
            if (saved == expected) break
            Thread.sleep(30)
        }
        assertEquals(expected, saved)

        vm.updateSceneOutputs {
            it.copy(
                main = it.main.copy(rangeStart = -3, fps = 0.0),
                preview = it.preview.copy(shrink = 0)
            )
        }
        val clean = vm.uiState.value.outputs
        assertEquals(0, clean.main.rangeStart)
        assertEquals(24.0, clean.main.fps, 0.0)
        assertEquals(1, clean.preview.shrink)
    }
}
