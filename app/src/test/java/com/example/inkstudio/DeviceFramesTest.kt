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
            Triple("ab-pixel-8", "Google Pixel 8", 412f to 915f),
            Triple("ab-galaxy-s24", "Samsung Galaxy S24", 360f to 780f),
            Triple("ab-galaxy-z-flip7", "Samsung Galaxy Z Flip7", 360f to 840f),
            Triple("ab-galaxy-z-flip7-cover", "Samsung Galaxy Z Flip7 Cover", 361f to 399f),
            Triple("ab-ipad-pro-11", "iPad Pro 11-inch (M4)", 834f to 1210f),
            Triple("ab-galaxy-tab-s9", "Samsung Galaxy Tab S9", 800f to 1280f),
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
        // Canvas & print presets and the free board stay plain rectangles.
        assertEquals("", preset("ab-first").device)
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
    fun fitBoardIncludesTheDeviceFrame() {
        val iphone = preset("ab-iphone-15-pro")
        val frame = DeviceFrames.find(iphone.device)!!
        val m = DeviceFrames.margins(frame)
        val vp = CanvasViewportMath.fitBoard(393f, 852f, iphone)
        val expected = min(
            (393f - 24f) / (iphone.width + m.left + m.right),
            (852f - 120f - 40f) / (iphone.height + m.top + m.bottom)
        )
        assertEquals(expected, vp.zoom, 0.0001f)
        assertEquals(0f, vp.panX, 0.0001f)
        assertEquals(0f, vp.panY, 0.0001f)

        // A laptop deck sits below the screen, so the fit view moves the frame up.
        val mac = preset("ab-macbook-air-13")
        val mm = DeviceFrames.margins(DeviceFrames.find(mac.device)!!)
        val macVp = CanvasViewportMath.fitBoard(1080f, 2400f, mac)
        assertTrue(mm.bottom > mm.top)
        assertTrue(macVp.panY < 0f)
        assertEquals(-((mm.bottom - mm.top) / 2f) * macVp.zoom, macVp.panY, 0.0001f)

        // On a phone-width canvas the whole laptop frame must still fit, which
        // needs a zoom below the old 0.45 floor.
        val phoneVp = CanvasViewportMath.fitBoard(393f, 852f, mac)
        val expectedWide = (393f - 24f) / (mac.width + mm.left + mm.right)
        assertTrue("laptop fit zoom ${phoneVp.zoom} is below 0.25", phoneVp.zoom < 0.25f)
        assertEquals(expectedWide, phoneVp.zoom, 0.0001f)
        assertTrue(phoneVp.zoom >= 0.15f)
    }
}
