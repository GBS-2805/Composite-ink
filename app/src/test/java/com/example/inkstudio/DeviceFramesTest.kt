package com.example.inkstudio

import com.example.inkstudio.data.DeviceCutoutType
import com.example.inkstudio.data.DeviceFrames
import com.example.inkstudio.data.DeviceKind
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.ui.canvas.CanvasViewportMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.min

class DeviceFramesTest {

    private fun preset(id: String): Artboard =
        KitsRepository.ARTBOARD_PRESETS.first { it.id == id }

    @Test
    fun realDeviceModelsUseTrueScreenSizes() {
        val expected = listOf(
            Triple("ab-iphone-15-pro", "iPhone 15 Pro", 393f to 852f),
            Triple("ab-iphone-15-pro-max", "iPhone 15 Pro Max", 430f to 932f),
            Triple("ab-iphone-16", "iPhone 16", 393f to 852f),
            Triple("ab-iphone-16-pro", "iPhone 16 Pro", 402f to 874f),
            Triple("ab-iphone-16-pro-max", "iPhone 16 Pro Max", 440f to 956f),
            Triple("ab-pixel-8", "Google Pixel 8", 412f to 915f),
            Triple("ab-pixel-9", "Google Pixel 9", 412f to 923f),
            Triple("ab-galaxy-s24", "Samsung Galaxy S24", 360f to 780f),
            Triple("ab-galaxy-s25", "Samsung Galaxy S25", 360f to 780f),
            Triple("ab-galaxy-z-flip7", "Samsung Galaxy Z Flip7", 360f to 840f),
            Triple("ab-galaxy-z-flip7-cover", "Samsung Galaxy Z Flip7 Cover", 361f to 399f),
            Triple("ab-ipad-pro-11", "iPad Pro 11-inch (M4)", 834f to 1210f),
            Triple("ab-ipad-pro-11-landscape", "iPad Pro 11-inch (M4) Landscape", 1210f to 834f),
            Triple("ab-galaxy-tab-s9", "Samsung Galaxy Tab S9", 800f to 1280f),
            Triple("ab-galaxy-tab-s9-landscape", "Samsung Galaxy Tab S9 Landscape", 1280f to 800f),
            Triple("ab-macbook-air-13", "MacBook Air 13-inch (M3)", 1470f to 956f),
            Triple("ab-macbook-pro-14", "MacBook Pro 14-inch (M3)", 1512f to 982f)
        )
        expected.forEach { (id, name, size) ->
            val ab = preset(id)
            assertEquals(name, ab.name)
            assertEquals(size.first, ab.width)
            assertEquals(size.second, ab.height)
            assertTrue("$name has a device frame", ab.device.isNotBlank())
            assertNotNull("$name frame exists", DeviceFrames.find(ab.device))
        }
        // The default board carries an iPhone 16 Pro frame; Canvas & print presets stay plain.
        assertEquals("iphone-16-pro", preset("ab-first").device)
        assertNotNull("default board frame exists", DeviceFrames.find(preset("ab-first").device))
        KitsRepository.ARTBOARD_PRESETS
            .filter { it.group == "Canvas & Print" }
            .forEach { assertEquals("${it.name} is plain", "", it.device) }
    }

    @Test
    fun deviceKindsHaveTheirSignatureHardware() {
        val iphone = DeviceFrames.find(preset("ab-iphone-15-pro").device)!!
        assertEquals(DeviceKind.PHONE, iphone.kind)
        assertEquals(DeviceCutoutType.ISLAND, iphone.cutout.type)
        assertNotNull(iphone.homeIndicator)
        assertTrue("iPhone has side buttons", iphone.buttons.any { it.side == "left" } && iphone.buttons.any { it.side == "right" })
        assertNull(iphone.base)

        val pixel = DeviceFrames.find(preset("ab-pixel-8").device)!!
        assertEquals(DeviceKind.PHONE, pixel.kind)
        assertEquals(DeviceCutoutType.PUNCH, pixel.cutout.type)
        assertNotNull(pixel.homeIndicator)
        assertTrue(pixel.buttons.isNotEmpty())

        val s24 = DeviceFrames.find(preset("ab-galaxy-s24").device)!!
        assertEquals(DeviceCutoutType.PUNCH, s24.cutout.type)
        assertTrue(s24.buttons.any { it.side == "right" })

        // Flip7 unfolded main screen: centered punch hole, right-side buttons.
        val flipMain = DeviceFrames.find(preset("ab-galaxy-z-flip7").device)!!
        assertEquals(DeviceKind.PHONE, flipMain.kind)
        assertEquals(DeviceCutoutType.PUNCH, flipMain.cutout.type)
        assertEquals(24f, flipMain.cutout.width, 0.01f)
        assertNotNull(flipMain.homeIndicator)
        assertTrue(flipMain.buttons.any { it.side == "right" })
        assertEquals(0f, flipMain.hinge, 0.01f)

        // Flip7 folded cover: sharp top corners, big bottom corners, hinge,
        // and the dual camera + flash island in the bottom-right corner.
        val flipCover = DeviceFrames.find(preset("ab-galaxy-z-flip7-cover").device)!!
        assertEquals(DeviceCutoutType.FLIP_COVER, flipCover.cutout.type)
        assertNotNull(flipCover.cutout)
        assertEquals(198.1f, flipCover.cutout.width, 0.01f)
        assertEquals(83.81f, flipCover.cutout.height, 0.01f)
        assertEquals(6.14f, flipCover.screenRadiusTop ?: 0f, 0.01f)
        assertEquals(41.14f, flipCover.screenRadius, 0.01f)
        assertTrue(flipCover.hinge > 0f)
        assertTrue(flipCover.buttons.any { it.side == "right" })
        val coverMargins = DeviceFrames.margins(flipCover)
        assertTrue(coverMargins.left >= flipCover.bezel + flipCover.hinge - 0.01f)

        val ipad = DeviceFrames.find(preset("ab-ipad-pro-11").device)!!
        assertEquals(DeviceKind.TABLET, ipad.kind)
        assertTrue(ipad.cameraDot)
        assertTrue(ipad.homeIndicator != null)
        assertTrue("iPad has top buttons", ipad.buttons.any { it.side == "top" })
        assertNull(ipad.base)

        val tab = DeviceFrames.find(preset("ab-galaxy-tab-s9").device)!!
        assertEquals(DeviceKind.TABLET, tab.kind)
        assertTrue(tab.cameraDot)
        assertTrue(tab.buttons.any { it.side == "right" })

        listOf("ab-macbook-air-13", "ab-macbook-pro-14").forEach { id ->
            val mac = DeviceFrames.find(preset(id).device)!!
            assertEquals(DeviceKind.LAPTOP, mac.kind)
            assertEquals(DeviceCutoutType.NOTCH, mac.cutout.type)
            assertNotNull("${mac.name} has a deck", mac.base)
            assertNull(mac.homeIndicator)
        }
    }

    @Test
    fun devicePresetsUseTheirFrameScreenSize() {
        DeviceFrames.ALL.values.forEach { f ->
            assertTrue("${f.name} screen width", f.screenWidth > 0f)
            assertTrue("${f.name} screen height", f.screenHeight > 0f)
        }
        KitsRepository.ARTBOARD_PRESETS.filter { it.device.isNotBlank() }.forEach { ab ->
            val f = DeviceFrames.find(ab.device)!!
            assertEquals("${ab.name} width", f.screenWidth, ab.width, 0.001f)
            assertEquals("${ab.name} height", f.screenHeight, ab.height, 0.001f)
        }
        // Landscape frames swap the portrait screen size.
        listOf("ipad-pro-11-m4" to "ipad-pro-11-m4-landscape", "galaxy-tab-s9" to "galaxy-tab-s9-landscape").forEach { (portraitId, landscapeId) ->
            val portrait = DeviceFrames.find(portraitId)!!
            val landscape = DeviceFrames.find(landscapeId)!!
            assertEquals(portrait.screenHeight, landscape.screenWidth, 0.001f)
            assertEquals(portrait.screenWidth, landscape.screenHeight, 0.001f)
        }
    }

    @Test
    fun everyDeviceFrameHasAMatchingPresetNameGroupAndTags() {
        DeviceFrames.ALL.values.forEach { f ->
            val preset = KitsRepository.devicePresetFor(f.id)
            assertNotNull("${f.name} preset", preset)
            assertEquals(f.id, preset!!.device)
            assertEquals(f.name, preset.name)
            assertTrue("${f.name} group", preset.group.isNotBlank())
            assertTrue("${f.name} tags", preset.tags.isNotEmpty())
        }
    }

    @Test
    fun everyDeviceFrameHasBezelScreenRadiusAndButtonsOrBase() {
        DeviceFrames.ALL.values.forEach { f ->
            assertTrue("${f.name} bezel", f.bezel > 0f)
            assertTrue("${f.name} rim", f.rim > 0f && f.rim < f.bezel)
            assertTrue("${f.name} screen radius", f.screenRadius > 0f)
            assertTrue("${f.name} has hardware", f.buttons.isNotEmpty() || f.base != null)
            val m = DeviceFrames.margins(f)
            assertTrue("${f.name} margins", m.left > 0f && m.right > 0f && m.top > 0f && m.bottom > 0f)
        }
    }

    @Test
    fun landscapeTabletsRotateTheHardwareInsideTheFrame() {
        val ipad = DeviceFrames.find(preset("ab-ipad-pro-11-landscape").device)!!
        assertEquals(DeviceKind.TABLET, ipad.kind)
        assertEquals("right", ipad.cameraDotSide)
        assertTrue("landscape iPad has side buttons", ipad.buttons.any { it.side == "right" })
        val tab = DeviceFrames.find(preset("ab-galaxy-tab-s9-landscape").device)!!
        assertEquals(DeviceKind.TABLET, tab.kind)
        assertEquals("right", tab.cameraDotSide)
        assertTrue("landscape Tab S9 has top buttons", tab.buttons.any { it.side == "top" })
        listOf(ipad, tab).forEach { f ->
            val m = DeviceFrames.margins(f)
            assertTrue("${f.name} margins", m.left > 0f && m.right > 0f && m.top > 0f && m.bottom > 0f)
        }
        // Portrait keeps the top camera and top buttons.
        val portrait = DeviceFrames.find(preset("ab-ipad-pro-11").device)!!
        assertEquals("top", portrait.cameraDotSide)
        assertTrue(portrait.buttons.any { it.side == "top" })
    }

    @Test
    fun finishesChangeOnlyTheMetalColour() {
        val base = DeviceFrames.find("iphone-16-pro")!!
        assertEquals(4, DeviceFrames.FINISHES.size)
        val gold = DeviceFrames.forArtboard("iphone-16-pro", "gold")!!
        assertEquals("#C7A56A", gold.body)
        assertEquals("#EAD3A2", gold.rimEdge)
        assertEquals(base.bezel, gold.bezel, 0.001f)
        assertEquals(base.screenRadius, gold.screenRadius, 0.001f)
        assertEquals(base.cutout, gold.cutout)
        assertEquals(base.buttons, gold.buttons)
        assertEquals(base.homeIndicator, gold.homeIndicator)
        // Blank or unknown finishes keep the model's own colour.
        assertEquals(base, DeviceFrames.forArtboard("iphone-16-pro", ""))
        assertEquals(base, DeviceFrames.forArtboard("iphone-16-pro", "neon"))
        assertTrue(DeviceFrames.FINISHES.all { it.body.startsWith("#") && it.rimEdge.startsWith("#") })
    }

    @Test
    fun fitBoardIncludesTheDeviceFrame() {
        val iphone = preset("ab-iphone-15-pro")
        val frame = DeviceFrames.find(iphone.device)!!
        val m = DeviceFrames.margins(frame)
        val vp = CanvasViewportMath.fitBoard(393f, 852f, iphone)
        // The frame fits between the switcher pill row and the bottom tools (852 - 250 - 134).
        val band = 852f - CanvasViewportMath.DEVICE_BOTTOM_ROOM - CanvasViewportMath.DEVICE_BAND_TOP
        val expected = min(
            (393f - 24f) / (iphone.width + m.left + m.right),
            band / (iphone.height + m.top + m.bottom)
        )
        assertEquals(expected, vp.zoom, 0.0001f)
        assertEquals(0f, vp.panX, 0.0001f)
        // Fit is canvas-local: the frame sits in the band inside the measured canvas.
        val outerTop = 852f / 2f + vp.panY - vp.zoom * (iphone.height / 2f + m.top)
        assertEquals(CanvasViewportMath.DEVICE_BAND_TOP, outerTop, 0.001f)
        val outerBottom = outerTop + vp.zoom * (iphone.height + m.top + m.bottom)
        assertEquals(852f - CanvasViewportMath.DEVICE_BOTTOM_ROOM, outerBottom, 0.001f)

        // A laptop deck sits below the screen, so the fit view moves the frame up.
        val mac = preset("ab-macbook-air-13")
        val mm = DeviceFrames.margins(DeviceFrames.find(mac.device)!!)
        val macVp = CanvasViewportMath.fitBoard(1080f, 2400f, mac)
        assertTrue(mm.bottom > mm.top)
        val macBand = 2400f - CanvasViewportMath.DEVICE_BOTTOM_ROOM - CanvasViewportMath.DEVICE_BAND_TOP
        val macTop = CanvasViewportMath.DEVICE_BAND_TOP + (macBand - macVp.zoom * (mac.height + mm.top + mm.bottom)) / 2f
        val expectedPanY = macTop - 2400f / 2f + macVp.zoom * (mac.height / 2f + mm.top)
        assertEquals(expectedPanY, macVp.panY, 0.0001f)
        assertTrue(macVp.panY < 0f)

        // On a phone-width canvas the whole laptop frame must still fit, which
        // needs a zoom below the old 0.45 floor.
        val phoneVp = CanvasViewportMath.fitBoard(393f, 852f, mac)
        val expectedWide = (393f - 24f) / (mac.width + mm.left + mm.right)
        assertTrue("laptop fit zoom ${phoneVp.zoom} is below 0.25", phoneVp.zoom < 0.25f)
        assertEquals(expectedWide, phoneVp.zoom, 0.0001f)
        assertTrue(phoneVp.zoom >= 0.15f)
    }

    @Test
    fun fitBoardLeavesRoomForTheArtboardTagOnEveryPreset() {
        val boards = listOf(Artboard("ab-plain", "Plain", 0f, 0f, 390f, 700f)) + KitsRepository.ARTBOARD_PRESETS
        val canvases = listOf(393f to 852f, 502f to 900f, 1280f to 900f)
        for ((w, h) in canvases) {
            for (board in boards) {
                val vp = CanvasViewportMath.fitBoard(w, h, board)
                val topMargin = DeviceFrames.forArtboard(board.device, board.deviceFinish)
                    ?.let { DeviceFrames.margins(it).top } ?: 0f
                // Fit is canvas-local: the top of the frame stays below the switcher row.
                val outerTop = h / 2f + vp.panY - vp.zoom * (board.height / 2f + topMargin)
                assertTrue("${board.name} at ${w}x$h starts at $outerTop, under the tag row", outerTop >= CanvasViewportMath.DEVICE_BAND_TOP - 0.01f)
            }
        }
    }
}
