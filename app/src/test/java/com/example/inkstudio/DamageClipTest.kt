package com.example.inkstudio

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asImageBitmap
import com.example.inkstudio.engine.DirtyRect
import com.example.inkstudio.engine.SceneFrameDamageTracker
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.canvas.DamageClip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DamageClipTest {

    @Test
    fun liveDirtyRegionClipRedrawsOnlyTheDamagedArea() {
        val width = 100
        val height = 100
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = androidx.compose.ui.graphics.Canvas(bitmap.asImageBitmap())
        val blue = Paint().apply { color = Color(0xFF2563EB) }
        val red = Paint().apply { color = Color(0xFFDC2626) }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), blue)

        val tracker = SceneFrameDamageTracker()
        val node = SceneNode(
            id = "rect",
            name = "Box",
            type = NodeType.RECT,
            x = 10f, y = 10f, width = 30f, height = 20f,
            fill = FillValue("#EB631B")
        )
        val first = tracker.compute(
            width = width, height = height, signature = "scene",
            nodes = listOf(node), worldToScreen = { x, y -> x to y }
        )
        // First frame has no previous state, so the whole canvas is dirty and no clip applies.
        assertTrue(DamageClip.isFull(first, width.toFloat(), height.toFloat()))
        assertNull(DamageClip.pathFor(first, width.toFloat(), height.toFloat()))

        val moved = node.copy(x = 60f, y = 60f)
        val damage = tracker.compute(
            width = width, height = height, signature = "scene",
            nodes = listOf(moved), worldToScreen = { x, y -> x to y }
        )
        assertFalse(DamageClip.isFull(damage, width.toFloat(), height.toFloat()))
        val path = DamageClip.pathFor(damage, width.toFloat(), height.toFloat())
        assertTrue(path != null)

        canvas.save()
        val clipped = DamageClip.apply(canvas, damage, width.toFloat(), height.toFloat())
        assertTrue(clipped)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), red)
        canvas.restore()

        // Old and new box areas are inside the dirty region and get the new frame.
        assertEquals(0xFFDC2626.toInt(), bitmap.getPixel(20, 20))
        assertEquals(0xFFDC2626.toInt(), bitmap.getPixel(70, 70))
        // Everything outside the merged damage keeps the previous frame.
        assertEquals(0xFF2563EB.toInt(), bitmap.getPixel(5, 5))
        assertEquals(0xFF2563EB.toInt(), bitmap.getPixel(45, 85))
        assertEquals(0xFF2563EB.toInt(), bitmap.getPixel(90, 10))
    }

    @Test
    fun fullAndEmptyDamageLeaveTheCanvasUnclipped() {
        val noClip = DamageClip.pathFor(emptyList(), 50f, 50f)
        assertNull(noClip)
        val full = DamageClip.pathFor(listOf(DirtyRect(0, 0, 50, 50)), 50f, 50f)
        assertNull(full)
        val partial = DamageClip.pathFor(listOf(DirtyRect(-5, -5, 20, 20)), 50f, 50f)
        assertTrue(partial != null)
        assertEquals(listOf(DirtyRect(0, 0, 15, 15)), DamageClip.rects(listOf(DirtyRect(-5, -5, 20, 20)), 50f, 50f).map {
            DirtyRect(it.left.toInt(), it.top.toInt(), it.width.toInt(), it.height.toInt())
        })
    }
}
