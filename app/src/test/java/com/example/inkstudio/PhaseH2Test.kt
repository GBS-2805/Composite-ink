package com.example.inkstudio

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.engine.LayerFx
import com.example.inkstudio.engine.PhotoFx
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.ImageCrop
import com.example.inkstudio.model.LayerFx as LayerFxModel
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PhotoAdjust
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.viewmodel.StudioViewModel
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.Duration
import kotlin.math.abs

/** Phase H2: item 16 crop + photo adjustments, item 17 blur / grain / texture. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class PhaseH2Test {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun imgNode(
        id: String = "img",
        page: String = "p1",
        uri: String? = null,
        x: Float = 50f,
        y: Float = 60f,
        w: Float = 200f,
        h: Float = 100f
    ) = SceneNode(
        id = id, name = id, type = NodeType.IMAGE, x = x, y = y, width = w, height = h,
        fill = FillValue("#CCCCCC"), artboardId = page, imageUri = uri
    )

    // ---------- item 16: photo colour matrix ----------

    private fun argb(a: Int, r: Int, g: Int, b: Int) = (a shl 24) or (r shl 16) or (g shl 8) or b

    @Test
    fun neutralAdjustKeepsEveryColourAndIsTheIdentityMatrix() {
        val m = PhotoFx.colorMatrix(null)
        assertEquals(1f, m[0], 0.0001f)
        assertEquals(1f, m[6], 0.0001f)
        assertEquals(1f, m[12], 0.0001f)
        assertEquals(1f, m[18], 0.0001f)
        assertEquals(0f, m[1], 0.0001f)
        assertEquals(0f, m[4], 0.0001f)
        assertEquals(0f, m[14], 0.0001f)
        listOf(argb(255, 0, 0, 0), argb(255, 255, 255, 255), argb(128, 40, 120, 200), argb(255, 250, 3, 90)).forEach { c ->
            assertEquals("neutral keeps $c", c, PhotoFx.adjustArgb(c, PhotoAdjust()))
            assertEquals("null adjust keeps $c", c, PhotoFx.adjustArgb(c, null))
        }
        // Alpha is never changed by an adjustment.
        assertEquals(128, (PhotoFx.adjustArgb(argb(128, 40, 60, 80), PhotoAdjust(brightness = 100f, exposure = 100f)) ushr 24) and 0xFF)
    }

    @Test
    fun eachAdjustmentMovesPixelsInItsOwnDirection() {
        val mid = argb(255, 100, 120, 140)
        fun r(c: Int) = (c shr 16) and 0xFF
        fun g(c: Int) = (c shr 8) and 0xFF
        fun b(c: Int) = c and 0xFF
        // Brightness: both dark and light go up.
        assertTrue(r(PhotoFx.adjustArgb(argb(255, 80, 80, 80), PhotoAdjust(brightness = 50f))) > 80)
        assertTrue(r(PhotoFx.adjustArgb(argb(255, 180, 180, 180), PhotoAdjust(brightness = -50f))) < 180)
        // Exposure: multiplicative gain (dark pixel gains proportionally more than a near-white one clips).
        val expDark = PhotoFx.adjustArgb(argb(255, 40, 40, 40), PhotoAdjust(exposure = 100f))
        assertTrue("exposure +100 brightens 40 to about 80", abs(r(expDark) - 80) <= 2)
        val expDown = PhotoFx.adjustArgb(argb(255, 200, 200, 200), PhotoAdjust(exposure = -100f))
        assertTrue("exposure -100 halves 200 to about 100", abs(r(expDown) - 100) <= 2)
        // Contrast: dark darker, light lighter around the pivot.
        assertTrue(r(PhotoFx.adjustArgb(argb(255, 60, 60, 60), PhotoAdjust(contrast = 60f))) < 60)
        assertTrue(r(PhotoFx.adjustArgb(argb(255, 200, 200, 200), PhotoAdjust(contrast = 60f))) > 200)
        // Saturation -100: grey (all channels equal); +100: red pulls further from blue.
        val grey = PhotoFx.adjustArgb(mid, PhotoAdjust(saturation = -100f))
        assertEquals(r(grey), g(grey))
        assertEquals(g(grey), b(grey))
        val vivid = PhotoFx.adjustArgb(mid, PhotoAdjust(saturation = 100f))
        assertTrue("saturated red-blue gap grows", abs(r(vivid) - b(vivid)) > abs(r(mid) - b(mid)))
        // Temperature: warm raises red over blue, cool does the opposite.
        val warm = PhotoFx.adjustArgb(argb(255, 128, 128, 128), PhotoAdjust(temperature = 100f))
        assertTrue(r(warm) > g(warm) && g(warm) > b(warm))
        val cool = PhotoFx.adjustArgb(argb(255, 128, 128, 128), PhotoAdjust(temperature = -100f))
        assertTrue(b(cool) > r(cool))
    }

    // ---------- item 16: crop maths ----------

    @Test
    fun cropRectClampsToTheSourceAndKeepsAMinimumSpan() {
        val full = PhotoFx.sourceRect(null, 400, 200)
        assertEquals(listOf(0, 0, 400, 200), full.toList())
        val half = PhotoFx.sourceRect(ImageCrop(left = 0.25f, top = 0.5f, right = 0.75f, bottom = 1f), 400, 200)
        assertEquals(listOf(100, 100, 200, 100), half.toList())
        val clamped = PhotoFx.clampCrop(ImageCrop(left = -2f, top = 0.6f, right = 3f, bottom = 0.61f, angle = 90f))
        assertEquals(0f, clamped.left, 0f)
        assertEquals(1f, clamped.right, 0f)
        assertTrue("minimum span", clamped.bottom - clamped.top >= PhotoFx.MIN_CROP_SPAN - 0.0001f)
        assertEquals(45f, clamped.angle, 0f)
        assertTrue(ImageCrop().isIdentity)
        assertFalse(ImageCrop(left = 0.1f).isIdentity)
        assertFalse(ImageCrop(angle = 3f).isIdentity)
    }

    @Test
    fun cropFrameMovesOverAFixedImageAndRespectsTheSourceBounds() {
        // 400x400 source shown cover in a 200x100 box: scale 0.5 world per px, content is 200x200 centred.
        val base = PhotoFx.cropBase(null, 50f, 60f, 200f, 100f, 400, 400)
        assertEquals(0.5f, base.scale, 0.0001f)
        assertEquals(50f, base.originX, 0.01f)
        assertEquals(10f, base.originY, 0.01f)
        assertEquals(50f to 10f, PhotoFx.cornerWorld(base, 0f, 0f))
        assertEquals(250f to 210f, PhotoFx.cornerWorld(base, 1f, 1f))

        // Drag the top-left handle to (100, 60): crop becomes 0.25..1 in both axes, box follows the frame.
        val tl = PhotoFx.dragCropCorner(base, 0, 100f, 60f)
        assertEquals(0.25f, tl.crop.left, 0.001f)
        assertEquals(0.25f, tl.crop.top, 0.001f)
        assertEquals(1f, tl.crop.right, 0.001f)
        assertEquals(1f, tl.crop.bottom, 0.001f)
        assertEquals(100f, tl.x, 0.01f)
        assertEquals(60f, tl.y, 0.01f)
        assertEquals(150f, tl.w, 0.01f)
        assertEquals(150f, tl.h, 0.01f)
        // The image did not move: the frame corner for the new crop is the drag point.
        val next = PhotoFx.cropBase(tl.crop, tl.x, tl.y, tl.w, tl.h, 400, 400)
        assertEquals(base.originX, next.originX, 0.01f)
        assertEquals(base.originY, next.originY, 0.01f)
        assertEquals(base.scale, next.scale, 0.001f)

        // Dragging past the image edge clamps to the source.
        val outside = PhotoFx.dragCropCorner(base, 2, 9999f, 9999f)
        assertEquals(1f, outside.crop.right, 0.001f)
        assertEquals(1f, outside.crop.bottom, 0.001f)
        // Dragging a handle across the opposite corner keeps the minimum span.
        val crossed = PhotoFx.dragCropCorner(base, 0, 9999f, 9999f)
        assertTrue(crossed.crop.right - crossed.crop.left >= PhotoFx.MIN_CROP_SPAN - 0.0001f)
        assertTrue(crossed.w >= 2f)

        // Reset: the whole image box, crop cleared.
        val full = PhotoFx.fullImageBox(tl.crop, tl.x, tl.y, tl.w, tl.h, 400, 400)
        assertEquals(50f, full.x, 0.01f)
        assertEquals(10f, full.y, 0.01f)
        assertEquals(200f, full.w, 0.01f)
        assertEquals(200f, full.h, 0.01f)
        assertTrue(full.crop.isIdentity)
    }

    // ---------- item 17: blur, grain, texture maths ----------

    @Test
    fun boxBlurSpreadsAnImpulseAndKeepsTheArraySize() {
        val n = 11
        val px = IntArray(n * n) { argb(255, 0, 0, 0) }
        px[5 * n + 5] = argb(255, 255, 255, 255)
        PhotoFx.blurPixels(px, n, n, 2f)
        assertEquals(n * n, px.size)
        val centre = (px[5 * n + 5] shr 16) and 0xFF
        val neighbour = (px[5 * n + 6] shr 16) and 0xFF
        assertTrue("centre of the impulse softens: $centre", centre in 1..250)
        assertTrue("energy reaches the neighbour: $neighbour", neighbour > 0)
        assertEquals("alpha is kept opaque", 255, (px[5 * n + 6] ushr 24) and 0xFF)
        // Radius 0 changes nothing.
        val flat = IntArray(16) { argb(255, 10, 20, 30) }
        PhotoFx.blurPixels(flat, 4, 4, 0f)
        assertTrue(flat.all { it == argb(255, 10, 20, 30) })
    }

    @Test
    fun grainAndTextureAreDeterministicAndHonourZeroAmount() {
        val w = 16
        val h = 16
        val base = IntArray(w * h) { argb(255, 128, 128, 128) }
        val a = base.copyOf()
        val b = base.copyOf()
        LayerFx.applyGrain(a, w, h, 60f, 2)
        LayerFx.applyGrain(b, w, h, 60f, 2)
        assertTrue("grain changes pixels", a.any { it != argb(255, 128, 128, 128) })
        assertArrayEqualsInt(a, b)
        // All pixels in one 2x2 grain cell share one value; the next cell differs.
        assertEquals(a[0], a[1])
        assertEquals(a[0], a[w])
        assertTrue(a.any { it != a[0] })
        val zero = base.copyOf()
        LayerFx.applyGrain(zero, w, h, 0f, 2)
        assertArrayEqualsInt(base, zero)

        val tex = LayerFx.texturePixels("canvas")
        assertEquals(LayerFx.TILE * LayerFx.TILE, tex.size)
        val zeroTex = base.copyOf()
        LayerFx.applyTexture(zeroTex, w, h, "canvas", BlendModeType.OVERLAY, 0f)
        assertTrue(zeroTex.all { p -> p == argb(255, 128, 128, 128) })
        val t1 = base.copyOf()
        LayerFx.applyTexture(t1, w, h, "paper", BlendModeType.MULTIPLY, 80f)
        assertTrue("texture changes pixels", t1.any { it != argb(255, 128, 128, 128) })
        assertTrue("texture keeps alpha", t1.all { ((it ushr 24) and 0xFF) == 255 })
        // Blend maths: multiply of mid greys darkens, screen lightens.
        assertEquals(64, LayerFx.blendChannel(128, 128, BlendModeType.MULTIPLY))
        assertTrue(LayerFx.blendChannel(128, 128, BlendModeType.SCREEN) > 128)
        // Built-in texture set has ids and labels, and every built-in generates a tile.
        assertEquals(listOf("paper", "canvas", "halftone", "speckle"), LayerFx.TEXTURES.map { it.first })
        LayerFx.TEXTURES.forEach { assertEquals(LayerFx.TILE * LayerFx.TILE, LayerFx.texturePixels(it.first).size) }
        assertEquals("Paper", LayerFx.textureLabel("paper"))
        assertEquals("None", LayerFx.textureLabel(null))
    }

    private fun assertArrayEqualsInt(a: IntArray, b: IntArray) {
        assertEquals(a.size, b.size)
        for (i in a.indices) assertEquals("index $i", a[i], b[i])
    }

    // ---------- raster pipeline on a real bitmap ----------

    private fun halfRedHalfBlue(w: Int = 40, h: Int = 20): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val px = IntArray(w * h) { i -> if (i % w < w / 2) argb(255, 220, 30, 30) else argb(255, 30, 30, 220) }
        bmp.setPixels(px, 0, w, 0, 0, w, h)
        return bmp
    }

    private fun pixel(bmp: Bitmap, x: Int, y: Int) = bmp.getPixel(x, y)

    @Test
    fun applyReturnsTheSameBitmapWhenNeutralAndCropsStraightensAdjusts() {
        val src = halfRedHalfBlue()
        val node = imgNode()
        assertSame("neutral node returns the source", src, PhotoFx.apply(src, node))

        // Crop to the right half: the result is 20x20 and blue.
        val cropped = PhotoFx.apply(src, node.copy(crop = ImageCrop(left = 0.5f)))
        assertEquals(20, cropped.width)
        assertEquals(20, cropped.height)
        val c = pixel(cropped, 10, 10)
        assertTrue("right half is blue", ((c shr 16) and 0xFF) < 80 && (c and 0xFF) > 180)
        // The source bitmap is not modified by the crop.
        assertTrue("source stays red on the left", ((pixel(src, 5, 5) shr 16) and 0xFF) > 180)

        // Straighten keeps the same size and makes the horizontal edge diagonal (top-left turns transparent/dark mix).
        val tilted = PhotoFx.apply(src, node.copy(crop = ImageCrop(angle = 15f)))
        assertEquals(src.width, tilted.width)
        assertEquals(src.height, tilted.height)
        assertTrue("tilt is non-destructive on the source", pixel(src, 2, 2) == argb(255, 220, 30, 30))

        // Adjustments: brightness up brightens a dark-ish pixel.
        val blue = argb(255, 30, 30, 220)
        val bright = PhotoFx.apply(src, node.copy(adjust = PhotoAdjust(brightness = 80f)))
        assertTrue(((pixel(bright, 35, 10) shr 8) and 0xFF) > ((blue shr 8) and 0xFF))

        // Blur softens the red/blue seam.
        val sharp = PhotoFx.apply(src, node.copy(crop = null))
        assertSame(src, sharp)
        val blurred = PhotoFx.apply(src, node.copy(fx = LayerFxModel(blur = 6f)))
        val leftOfSeam = pixel(src, 19, 10)
        val leftOfSeamBlurred = pixel(blurred, 19, 10)
        assertTrue("seam pixel mixes towards blue", (leftOfSeamBlurred and 0xFF) > (leftOfSeam and 0xFF))

        // Grain and texture change pixels of a flat image.
        val flatSrc = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
        flatSrc.eraseColor(argb(255, 128, 128, 128))
        val grain = PhotoFx.apply(flatSrc, node.copy(width = 24f, height = 24f, fx = LayerFxModel(grain = 80f, grainSize = 2f)))
        assertTrue("grain touches pixels", (0 until 24).any { y -> (0 until 24).any { x -> pixel(grain, x, y) != argb(255, 128, 128, 128) } })
        val textured = PhotoFx.apply(flatSrc, node.copy(width = 24f, height = 24f, fx = LayerFxModel(texture = "canvas", textureAmount = 80f, textureBlend = BlendModeType.OVERLAY)))
        assertTrue("texture touches pixels", (0 until 24).any { y -> (0 until 24).any { x -> pixel(textured, x, y) != argb(255, 128, 128, 128) } })
    }

    // ---------- JSON ----------

    @Test
    fun nodeJsonRoundTripsCropAdjustAndFxAndOldJsonLoads() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val node = imgNode().copy(
            crop = ImageCrop(0.2f, 0.1f, 0.9f, 0.8f, 4f),
            adjust = PhotoAdjust(brightness = 10f, contrast = -5f, saturation = 20f, temperature = 15f, exposure = -10f),
            fx = LayerFxModel(blur = 8f, grain = 30f, grainSize = 3f, texture = "paper", textureBlend = BlendModeType.SCREEN, textureAmount = 60f)
        )
        val text = json.encodeToString(SceneNode.serializer(), node)
        val back = json.decodeFromString(SceneNode.serializer(), text)
        assertEquals(node.crop, back.crop)
        assertEquals(node.adjust, back.adjust)
        assertEquals(node.fx, back.fx)
        // Old boards have none of the H2 fields.
        val compact = Json { ignoreUnknownKeys = true }
        val old = compact.encodeToString(SceneNode.serializer(), imgNode())
        assertFalse(old.contains("\"crop\""))
        val decoded = compact.decodeFromString(SceneNode.serializer(), old)
        assertNull(decoded.crop)
        assertNull(decoded.adjust)
        assertNull(decoded.fx)
    }

    // ---------- ViewModel: one undo step per change ----------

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

    private fun writeTestImage(): String {
        val dir = File(app.filesDir, "images").apply { mkdirs() }
        val file = File(dir, "h2-test.png")
        halfRedHalfBlue(80, 40).compress(Bitmap.CompressFormat.PNG, 100, file.outputStream())
        return "file://${file.absolutePath}"
    }

    @Test
    fun viewModelPhotoAdjustmentsAreLiveAndOneUndoStepEach() {
        val vm = readyVm()
        val page = vm.uiState.value.artboard.id
        val node = imgNode(id = "photo1", page = page, uri = writeTestImage(), x = 40f, y = 40f, w = 160f, h = 80f)
        vm.addNode(node, selectNew = false)
        vm.selectNodes(listOf("photo1"))
        shadowOf(Looper.getMainLooper()).idle()
        fun cur() = vm.uiState.value.nodes.first { it.id == "photo1" }

        vm.setImageAdjust("brightness", 20f)
        assertEquals(20f, cur().adjust?.brightness ?: 0f, 0f)
        vm.undo()
        assertNull("one undo step removes the brightness change", cur().adjust)
        vm.redo()
        assertEquals(20f, cur().adjust?.brightness ?: 0f, 0f)

        // Each field keeps its own value; a second field is a second undo step.
        vm.setImageAdjust("temperature", -15f)
        vm.setImageAdjust("exposure", 25f)
        vm.setImageAdjust("contrast", 10f)
        vm.setImageAdjust("saturation", -30f)
        val a = cur().adjust!!
        assertEquals(20f, a.brightness, 0f)
        assertEquals(-15f, a.temperature, 0f)
        assertEquals(25f, a.exposure, 0f)
        assertEquals(10f, a.contrast, 0f)
        assertEquals(-30f, a.saturation, 0f)
        // Clamped to -100..100.
        vm.setImageAdjust("exposure", 500f)
        assertEquals(100f, cur().adjust!!.exposure, 0f)
        vm.undo()
        assertEquals(25f, cur().adjust!!.exposure, 0f)
        // Reset clears all adjustments in one step.
        vm.resetImageAdjust()
        assertNull(cur().adjust)
        vm.undo()
        assertNotNull("undo brings the adjustments back", cur().adjust)
    }

    @Test
    fun viewModelCropToolDragStraightenAndReset() {
        val vm = readyVm()
        val page = vm.uiState.value.artboard.id
        // 80x40 source in a 160x80 box: scale 2 world per px, box covers the whole image.
        val node = imgNode(id = "crop1", page = page, uri = writeTestImage(), x = 40f, y = 40f, w = 160f, h = 80f)
        vm.addNode(node, selectNew = false)
        vm.selectNodes(listOf("crop1"))
        vm.selectTool(ToolId.CROP)
        vm.refreshCropFrame()
        val frame = vm.uiState.value.cropFrame
        assertEquals("four crop corners", 4, frame.size)
        assertEquals(40f, frame[0].x, 0.01f)
        assertEquals(40f, frame[0].y, 0.01f)
        assertEquals(200f, frame[2].x, 0.01f)
        assertEquals(120f, frame[2].y, 0.01f)
        fun cur() = vm.uiState.value.nodes.first { it.id == "crop1" }

        // Drag the top-left handle to the centre of the image: one undo step for the whole drag.
        vm.beginCropDrag(0)
        vm.cropDragTo(0, 100f, 70f)
        vm.cropDragTo(0, 120f, 80f)
        vm.endCropDrag()
        val c1 = cur()
        assertEquals(120f, c1.x, 0.01f)
        assertEquals(80f, c1.y, 0.01f)
        assertEquals(80f, c1.width, 0.01f)
        assertEquals(40f, c1.height, 0.01f)
        assertEquals(0.5f, c1.crop?.left ?: -1f, 0.001f)
        assertEquals(0.5f, c1.crop?.top ?: -1f, 0.001f)
        assertEquals(4, vm.uiState.value.cropFrame.size)
        vm.undo()
        val c0 = cur()
        assertEquals("one undo step restores position, size and crop", 40f, c0.x, 0.01f)
        assertEquals(160f, c0.width, 0.01f)
        assertNull("undo restores the uncropped node", c0.crop)
        vm.redo()
        assertEquals(120f, cur().x, 0.01f)

        // Straighten by angle: +1° per tap, one undo step per tap, clamped to ±45°.
        vm.cropStraighten(1f)
        assertEquals(1f, cur().crop?.angle ?: 0f, 0.001f)
        vm.cropStraighten(1f)
        assertEquals(2f, cur().crop?.angle ?: 0f, 0.001f)
        vm.undo()
        assertEquals(1f, cur().crop?.angle ?: 0f, 0.001f)
        repeat(60) { vm.cropStraighten(1f) }
        assertEquals(45f, cur().crop?.angle ?: 0f, 0.001f)

        // Reset crop: whole image visible again, crop cleared, straighten 0.
        vm.resetImageCrop()
        val reset = cur()
        assertNull(reset.crop)
        assertEquals(40f, reset.x, 0.01f)
        assertEquals(40f, reset.y, 0.01f)
        assertEquals(160f, reset.width, 0.01f)
        assertEquals(80f, reset.height, 0.01f)
        vm.undo()
        assertNotNull("undo brings the crop back", cur().crop)
    }

    @Test
    fun viewModelLayerEffectsAreLiveAndOneUndoStepPerChange() {
        val vm = readyVm()
        val page = vm.uiState.value.artboard.id
        val shape = SceneNode(
            id = "fx1", name = "fx1", type = NodeType.RECT, x = 60f, y = 60f, width = 100f, height = 80f,
            fill = FillValue("#FF0000"), artboardId = page
        )
        vm.addNode(shape, selectNew = false)
        vm.selectNodes(listOf("fx1"))
        shadowOf(Looper.getMainLooper()).idle()
        fun cur() = vm.uiState.value.nodes.first { it.id == "fx1" }

        // --- blur slider drag: many changes, one undo step.
        vm.beginFxChange()
        vm.setLayerFx("blur", 5f)
        vm.setLayerFx("blur", 12f)
        vm.setLayerFx("blur", 20f)
        vm.endFxChange()
        assertEquals(20f, cur().fx?.blur ?: 0f, 0f)
        vm.undo()
        assertNull("one undo step clears the whole blur drag", cur().fx)
        vm.redo()
        assertEquals(20f, cur().fx?.blur ?: 0f, 0f)

        // --- grain amount slider drag, then grain size step (separate undo steps).
        vm.beginFxChange()
        vm.setLayerFx("grain", 20f)
        vm.setLayerFx("grain", 55f)
        vm.endFxChange()
        assertEquals(55f, cur().fx?.grain ?: 0f, 0f)
        vm.beginFxChange()
        vm.setLayerFx("grainSize", 4f)
        vm.endFxChange()
        assertEquals(4f, cur().fx?.grainSize ?: 0f, 0f)
        vm.undo()
        assertEquals(1f, cur().fx?.grainSize ?: 0f, 0f)
        assertEquals("grain amount stays after one undo", 55f, cur().fx?.grain ?: 0f, 0f)

        // --- texture, its blend mode and its amount.
        vm.setLayerFxTexture("canvas")
        assertEquals("canvas", cur().fx?.texture)
        vm.undo()
        assertNull("one undo step clears the texture", cur().fx?.texture)
        vm.redo()
        vm.setLayerFxTextureBlend(BlendModeType.SCREEN)
        assertEquals(BlendModeType.SCREEN, cur().fx?.textureBlend)
        vm.undo()
        assertEquals(BlendModeType.OVERLAY, cur().fx?.textureBlend)
        // Texture amount slider: one undo step per drag.
        vm.beginFxChange()
        vm.setLayerFx("textureAmount", 30f)
        vm.setLayerFx("textureAmount", 70f)
        vm.endFxChange()
        assertEquals(70f, cur().fx?.textureAmount ?: 0f, 0f)
        vm.undo()
        assertEquals(50f, cur().fx?.textureAmount ?: 0f, 0f)
        // Clamps.
        vm.beginFxChange()
        vm.setLayerFx("blur", 500f)
        vm.setLayerFx("grainSize", 99f)
        vm.setLayerFx("grain", -20f)
        vm.endFxChange()
        assertEquals(LayerFx.BLUR_MAX, cur().fx?.blur ?: 0f, 0f)
        assertEquals(LayerFx.GRAIN_SIZE_MAX, cur().fx?.grainSize ?: 0f, 0f)
        assertEquals(0f, cur().fx?.grain ?: 0f, 0f)
        // Clear effects: one step, and undo restores them.
        vm.resetLayerFx()
        assertNull(cur().fx)
        vm.undo()
        assertNotNull(cur().fx)
        assertEquals("OVERLAY", cur().fx?.textureBlend?.name)
        // Effects stay on this layer only.
        assertEquals(1, vm.uiState.value.nodes.count { it.fx != null })
    }
}
