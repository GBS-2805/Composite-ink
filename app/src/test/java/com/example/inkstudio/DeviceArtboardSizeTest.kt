package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Device artboards stay at their frame's real screen size; plain boards stay resizable. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DeviceArtboardSizeTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun loadedVm(): StudioViewModel {
        val vm = StudioViewModel(app)
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (vm.uiState.value.boards.isNotEmpty()) return vm
            Thread.sleep(50)
        }
        throw AssertionError("ViewModel state did not load in time")
    }

    @Test
    fun pickingAFrameSnapsTheBoardToTheDeviceScreenSize() {
        val vm = loadedVm()
        vm.setArtboard(KitsRepository.ARTBOARD_PRESETS.first { it.id == "ab-first" })
        assertEquals(390f, vm.uiState.value.artboard.width, 0.001f)
        assertEquals(700f, vm.uiState.value.artboard.height, 0.001f)

        vm.setDevice("iphone-16-pro")
        shadowOf(Looper.getMainLooper()).idle()
        val phone = vm.uiState.value.artboard
        assertEquals("iphone-16-pro", phone.device)
        assertEquals(402f, phone.width, 0.001f)
        assertEquals(874f, phone.height, 0.001f)

        vm.setDevice("galaxy-tab-s9-landscape")
        val tab = vm.uiState.value.artboard
        assertEquals("galaxy-tab-s9-landscape", tab.device)
        assertEquals(1280f, tab.width, 0.001f)
        assertEquals(800f, tab.height, 0.001f)

        // Clearing the frame leaves a plain board at the same size.
        vm.setDevice("")
        val plain = vm.uiState.value.artboard
        assertEquals("", plain.device)
        assertEquals(1280f, plain.width, 0.001f)
        assertEquals(800f, plain.height, 0.001f)
        vm.updateActiveArtboard { it.copy(width = 900f, height = 600f) }
        assertEquals(900f, vm.uiState.value.artboard.width, 0.001f)
    }

    @Test
    fun devicePresetsUseTheFrameSizeAndPlainPresetsDoNot() {
        val vm = loadedVm()
        vm.setArtboard(KitsRepository.ARTBOARD_PRESETS.first { it.id == "ab-square" })
        assertEquals(512f, vm.uiState.value.artboard.width, 0.001f)
        vm.updateActiveArtboard { it.copy(width = 640f, height = 480f) }
        assertEquals(640f, vm.uiState.value.artboard.width, 0.001f)

        vm.setArtboard(KitsRepository.ARTBOARD_PRESETS.first { it.id == "ab-galaxy-tab-s9-landscape" })
        val tab = vm.uiState.value.artboard
        assertEquals("galaxy-tab-s9-landscape", tab.device)
        assertEquals(1280f, tab.width, 0.001f)
        assertEquals(800f, tab.height, 0.001f)
    }
}
