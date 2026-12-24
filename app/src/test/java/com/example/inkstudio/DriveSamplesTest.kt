package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.DriveSamples
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Local demo source for the Asset Yard Drive tab: no token, no network.
 * Verifies that sample SVGs and images place on the canvas by tap and by drag.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DriveSamplesTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun awaitState(vm: StudioViewModel, pred: (StudioUiState) -> Boolean): StudioUiState {
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            val state = vm.uiState.value
            if (pred(state)) return state
            Thread.sleep(40)
        }
        val s = vm.uiState.value
        throw AssertionError("ViewModel state did not load in time: nodes=${s.nodes.size} types=${s.nodes.map { it.type }} placing=${s.drivePlacingId} groups=${s.groups.map { it.name }} announcement=${s.announcement} error=${s.driveError}")
    }

    @Test
    fun samplesCoverSvgVectorsAndImages() {
        val kinds = DriveSamples.items.map { it.kind }
        assertTrue(DriveSamples.items.all { it.isSample && it.placeable })
        assertEquals(3, kinds.count { it.badge == "SVG" })
        assertEquals(1, kinds.count { it.badge == "IMG" })
        assertTrue(DriveSamples.items.any { it.extension == "png" })
    }

    @Test
    fun tapAddPlacesSampleSvgAndImageWithoutDriveToken() {
        val vm = StudioViewModel(app)
        awaitState(vm) { it.canvasWidthDp > 0f && it.catalogueItems.isNotEmpty() }
        assertTrue(vm.uiState.value.driveToken == null)
        val before = vm.uiState.value.nodes.size

        val star = DriveSamples.items.first { it.name == "Demo Star.svg" }
        vm.addDriveAsset(star)
        val afterSvg = awaitState(vm) {
            it.drivePlacingId == null && it.nodes.size > before && it.groups.any { g -> g.name == "Demo Star" }
        }
        assertTrue("sample SVG should become vector layers", afterSvg.nodes.size > before)
        assertTrue(afterSvg.groups.any { it.name == "Demo Star" })
        assertEquals("Added Demo Star to canvas", afterSvg.announcement)
        assertEquals(null, afterSvg.driveError)

        val smiley = DriveSamples.items.first { it.name == "Demo Smiley.png" }
        val beforeImg = afterSvg.nodes.size
        vm.addDriveAsset(smiley)
        val afterImg = awaitState(vm) {
            it.drivePlacingId == null && it.nodes.size > beforeImg && it.nodes.last().type == NodeType.IMAGE
        }
        val node = afterImg.nodes.last()
        assertEquals("Demo Smiley", node.name)
        assertTrue(node.imageUri.orEmpty().startsWith("file://"))
        assertTrue(java.io.File(node.imageUri!!.removePrefix("file://")).exists())
        assertEquals("Added Demo Smiley to canvas", afterImg.announcement)
    }

    @Test
    fun dragDropPlacesSampleSvgAtTheDropPoint() {
        val vm = StudioViewModel(app)
        awaitState(vm) { it.canvasWidthDp > 0f && it.catalogueItems.isNotEmpty() }
        vm.setCanvasOrigin(0f, 80f)
        val badge = DriveSamples.items.first { it.name == "Demo Badge.svg" }
        val before = vm.uiState.value.nodes.size

        vm.beginDriveDrag(badge, 200f, 1900f)
        assertNotNull("drag ghost state should exist", vm.uiState.value.driveDrag)
        vm.moveDriveDrag(210f, 180f)
        assertEquals(180f, vm.uiState.value.driveDrag!!.y)
        vm.dropDriveDrag()
        val after = awaitState(vm) { it.drivePlacingId == null && it.nodes.size > before }
        assertTrue(after.groups.any { it.name == "Demo Badge" })
        assertEquals("Added Demo Badge to canvas", after.announcement)

        // The dropped shapes should sit near the pointer in board space.
        val ab = after.artboard
        val worldX = (210f - 0f - after.canvasWidthDp / 2f - after.viewport.panX) / after.viewport.zoom + ab.x + ab.width / 2f
        val added = after.nodes.filter { n -> n.groupId == after.groups.first { it.name == "Demo Badge" }.id }
        assertTrue(added.isNotEmpty())
        val centerX = (added.minOf { it.x } + added.maxOf { it.x + it.width }) / 2f
        assertEquals(worldX, centerX, 6f)
    }

    @Test
    fun dropBelowTheSheetTopCancelsSampleDrag() {
        val vm = StudioViewModel(app)
        awaitState(vm) { it.canvasWidthDp > 0f && it.catalogueItems.isNotEmpty() }
        vm.setCanvasOrigin(0f, 80f)
        val heart = DriveSamples.items.first { it.name == "Demo Heart.svg" }
        val before = vm.uiState.value.nodes.size
        vm.beginDriveDrag(heart, 200f, 1900f)
        vm.dropDriveDrag()
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(300)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(before, vm.uiState.value.nodes.size)
        assertEquals("Drop on the canvas above the sheet", vm.uiState.value.announcement)
    }
}
