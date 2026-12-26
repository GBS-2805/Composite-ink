package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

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
        val start = vm.uiState.value.artboard
        assertEquals("iphone-16-pro", start.device)
        assertEquals(402f, start.width, 0.001f)
        assertEquals(874f, start.height, 0.001f)
        assertEquals("My first board", start.name)
        assertEquals("Board", start.group)
        assertEquals(listOf("board", "ui", "iphone"), start.tags)

        vm.setArtboard(KitsRepository.ARTBOARD_PRESETS.first { it.id == "ab-square" })
        val plainStart = vm.uiState.value.artboard
        assertEquals("", plainStart.device)
        assertEquals(1080f, plainStart.width, 0.001f)

        vm.setDevice("iphone-16-pro")
        shadowOf(Looper.getMainLooper()).idle()
        val phone = vm.uiState.value.artboard
        assertEquals("iphone-16-pro", phone.device)
        assertEquals(402f, phone.width, 0.001f)
        assertEquals(874f, phone.height, 0.001f)
        assertEquals("iPhone 16 Pro", phone.name)
        assertEquals("Phone", phone.group)
        assertEquals(listOf("phone", "iphone"), phone.tags)

        vm.setDevice("galaxy-tab-s9-landscape")
        val tab = vm.uiState.value.artboard
        assertEquals("galaxy-tab-s9-landscape", tab.device)
        assertEquals(1280f, tab.width, 0.001f)
        assertEquals(800f, tab.height, 0.001f)
        assertEquals("Samsung Galaxy Tab S9 Landscape", tab.name)
        assertEquals("Tablet", tab.group)
        assertEquals(listOf("tablet", "samsung"), tab.tags)

        // Clearing the frame leaves a plain board at the same size and name.
        vm.setDevice("")
        val plain = vm.uiState.value.artboard
        assertEquals("", plain.device)
        assertEquals(1280f, plain.width, 0.001f)
        assertEquals(800f, plain.height, 0.001f)
        assertEquals("Samsung Galaxy Tab S9 Landscape", plain.name)
        assertEquals(listOf("tablet", "samsung"), plain.tags)
        vm.updateActiveArtboard { it.copy(width = 900f, height = 600f) }
        assertEquals(900f, vm.uiState.value.artboard.width, 0.001f)
    }

    @Test
    fun devicePresetsUseTheFrameSizeAndPlainPresetsDoNot() {
        val vm = loadedVm()
        vm.setArtboard(KitsRepository.ARTBOARD_PRESETS.first { it.id == "ab-square" })
        assertEquals(1080f, vm.uiState.value.artboard.width, 0.001f)
        vm.updateActiveArtboard { it.copy(width = 640f, height = 480f) }
        assertEquals(640f, vm.uiState.value.artboard.width, 0.001f)

        vm.setArtboard(KitsRepository.ARTBOARD_PRESETS.first { it.id == "ab-galaxy-tab-s9-landscape" })
        val tab = vm.uiState.value.artboard
        assertEquals("galaxy-tab-s9-landscape", tab.device)
        assertEquals(1280f, tab.width, 0.001f)
        assertEquals(800f, tab.height, 0.001f)
    }

    @Test
    fun openFramePickerOpensFrameTab() {
        val vm = loadedVm()
        vm.openFramePicker()
        assertEquals(SheetTab.FRAME, vm.uiState.value.activeSheet)
    }

    @Test
    fun setDeviceKeepsAtMostFourRecentFramesNewestFirst() {
        val vm = loadedVm()
        listOf(
            "iphone-15-pro",
            "iphone-15-pro-max",
            "iphone-16",
            "iphone-16-pro",
            "iphone-16-pro-max"
        ).forEach { vm.setDevice(it) }
        assertEquals(
            listOf("iphone-16-pro-max", "iphone-16-pro", "iphone-16", "iphone-15-pro-max"),
            vm.uiState.value.recentDeviceIds
        )
        vm.setDevice("")
        assertEquals(
            listOf("iphone-16-pro-max", "iphone-16-pro", "iphone-16", "iphone-15-pro-max"),
            vm.uiState.value.recentDeviceIds
        )
    }

    @Test
    fun frameChangeAnnouncesUndoableAndUndoRestoresThePreviousFrame() {
        val vm = loadedVm()
        vm.setArtboard(KitsRepository.ARTBOARD_PRESETS.first { it.id == "ab-square" })
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("", vm.uiState.value.artboard.device)

        vm.setDevice("iphone-16-pro")
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("iphone-16-pro", vm.uiState.value.artboard.device)
        assertEquals(402f, vm.uiState.value.artboard.width, 0.001f)
        assertEquals("iPhone 16 Pro", vm.uiState.value.artboard.name)
        assertTrue(vm.uiState.value.announcement.isNotBlank())
        assertTrue(vm.uiState.value.announcementUndoable)

        vm.undo()
        shadowOf(Looper.getMainLooper()).idle()
        val restored = vm.uiState.value.artboard
        assertEquals("", restored.device)
        assertEquals(1080f, restored.width, 0.001f)
        assertEquals(1080f, restored.height, 0.001f)
        assertEquals("Square", restored.name)
        assertFalse(vm.uiState.value.announcementUndoable)
    }

    @Test
    fun renameArtboardTrimsAndUpdatesName() {
        val vm = loadedVm()
        vm.setArtboard(KitsRepository.ARTBOARD_PRESETS.first { it.id == "ab-first" })
        shadowOf(Looper.getMainLooper()).idle()
        vm.renameArtboard("  Renamed board  ")
        shadowOf(Looper.getMainLooper()).idle()
        val board = vm.uiState.value.artboard
        assertEquals("Renamed board", board.name)
        assertEquals(402f, board.width, 0.001f)
        assertEquals(874f, board.height, 0.001f)
        assertEquals(listOf("board", "ui", "iphone"), board.tags)
        assertTrue(vm.uiState.value.announcement.contains("Renamed board"))
        assertTrue(vm.uiState.value.announcementUndoable)
    }

    @Test
    fun renameArtboardRejectsBlankAndUnchanged() {
        val vm = loadedVm()
        val original = vm.uiState.value.artboard.name
        vm.renameArtboard("   ")
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(original, vm.uiState.value.artboard.name)
        assertFalse(vm.uiState.value.canUndo)
        vm.renameArtboard("  $original  ")
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(original, vm.uiState.value.artboard.name)
        assertFalse(vm.uiState.value.canUndo)
    }

    @Test
    fun renameArtboardUndoRestoresOldName() {
        val vm = loadedVm()
        vm.setArtboard(KitsRepository.ARTBOARD_PRESETS.first { it.id == "ab-first" })
        shadowOf(Looper.getMainLooper()).idle()
        val old = vm.uiState.value.artboard.name
        vm.renameArtboard("New board name")
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("New board name", vm.uiState.value.artboard.name)
        vm.undo()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(old, vm.uiState.value.artboard.name)
        assertEquals(402f, vm.uiState.value.artboard.width, 0.001f)
    }

    @Test
    fun renameArtboardClampsToSixtyCharacters() {
        val vm = loadedVm()
        vm.renameArtboard("x".repeat(80))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(60, vm.uiState.value.artboard.name.length)
    }

    @Test
    fun openFramePickerFocusesNameOnlyWhenAsked() {
        val vm = loadedVm()
        vm.openFramePicker(true)
        assertEquals(SheetTab.FRAME, vm.uiState.value.activeSheet)
        assertTrue(vm.uiState.value.focusArtboardName)
        vm.openFramePicker()
        assertEquals(SheetTab.FRAME, vm.uiState.value.activeSheet)
        assertFalse(vm.uiState.value.focusArtboardName)
        vm.openFramePicker(true)
        vm.openSheet(SheetTab.FRAME)
        assertFalse(vm.uiState.value.focusArtboardName)
        vm.openFramePicker(true)
        vm.clearFrameNameFocus()
        assertFalse(vm.uiState.value.focusArtboardName)
        vm.openFramePicker(true)
        vm.openSheet(null)
        assertFalse(vm.uiState.value.focusArtboardName)
    }

    @Test
    fun plainAnnouncementIsNotUndoableAndClearsAfter2400Ms() {
        val vm = loadedVm()
        val main = shadowOf(Looper.getMainLooper())
        vm.announce("plain")
        main.idle()
        assertEquals("plain", vm.uiState.value.announcement)
        assertFalse(vm.uiState.value.announcementUndoable)

        main.idleFor(2399, TimeUnit.MILLISECONDS)
        assertEquals("plain", vm.uiState.value.announcement)
        main.idleFor(1, TimeUnit.MILLISECONDS)
        assertEquals("", vm.uiState.value.announcement)
        assertFalse(vm.uiState.value.announcementUndoable)
    }

    @Test
    fun undoableAnnouncementStaysAt2400MsAndClearsAfter5000Ms() {
        val vm = loadedVm()
        val main = shadowOf(Looper.getMainLooper())
        vm.setArtboard(KitsRepository.ARTBOARD_PRESETS.first { it.id == "ab-square" })
        main.idle()
        vm.setDevice("iphone-16-pro")
        main.idle()
        val message = vm.uiState.value.announcement
        assertTrue(message.isNotBlank())
        assertTrue(vm.uiState.value.announcementUndoable)

        main.idleFor(2400, TimeUnit.MILLISECONDS)
        assertEquals(message, vm.uiState.value.announcement)
        assertTrue(vm.uiState.value.announcementUndoable)

        main.idleFor(2600, TimeUnit.MILLISECONDS)
        assertEquals("", vm.uiState.value.announcement)
        assertFalse(vm.uiState.value.announcementUndoable)
    }
}
