package com.example.inkstudio

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.engine.Affine2D
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.canvas.CanvasRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Job 371: drawing a node through the canvas context wrapper paints the same pixels. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CanvasContextRenderTest {

    private fun node(rotation: Float) = SceneNode(
        id = "n",
        name = "n",
        type = NodeType.RECT,
        x = 40f,
        y = 30f,
        width = 120f,
        height = 80f,
        rotation = rotation,
        fill = FillValue("#EB631B")
    )

    private fun render(useContext: Boolean, rotation: Float): Bitmap {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val measurer = TextMeasurer(createFontFamilyResolver(app), Density(1f), LayoutDirection.Ltr)
        val n = node(rotation)
        val eval = MotionEngine.EvaluatedTransform(40f, 30f, 1f, 1f, rotation, 1f, null)
        val camera = Affine2D.camera(20f, 15f, 1.5f, 0f, 0f, 0f)
        val bitmap = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap.asImageBitmap())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, canvas, Size(300f, 300f)) {
            with(CanvasRenderer) {
                if (useContext) {
                    // Same as the live canvas: the context starts with the camera the
                    // world layer transform applies, then each node sets its absolute
                    // transform.
                    val ctx = worldCanvasContext(camera)
                    withTransform({
                        translate(left = 20f, top = 15f)
                        scale(scaleX = 1.5f, scaleY = 1.5f, pivot = Offset.Zero)
                    }) {
                        drawSceneNode(
                            node = n,
                            eval = eval,
                            textMeasurer = measurer,
                            themeDark = false,
                            fontScale = 1f,
                            canvasCtx = ctx
                        )
                        // A second node after the first one must still be drawn right.
                        drawSceneNode(
                            node = n.copy(id = "n2", x = 150f),
                            eval = eval.copy(x = 150f),
                            textMeasurer = measurer,
                            themeDark = false,
                            fontScale = 1f,
                            canvasCtx = ctx
                        )
                    }
                } else {
                    withTransform({
                        translate(left = 20f, top = 15f)
                        scale(scaleX = 1.5f, scaleY = 1.5f, pivot = Offset.Zero)
                    }) {
                        drawSceneNode(n, eval, measurer, themeDark = false, fontScale = 1f)
                        drawSceneNode(n.copy(id = "n2", x = 150f), eval.copy(x = 150f), measurer, themeDark = false, fontScale = 1f)
                    }
                }
            }
        }
        return bitmap
    }

    @Test
    fun wrapperPathPaintsTheSamePixelsAsPlainTransformPath() {
        for (rotation in listOf(0f, 25f)) {
            val plain = render(useContext = false, rotation = rotation)
            val wrapped = render(useContext = true, rotation = rotation)
            val a = IntArray(300 * 300)
            val b = IntArray(300 * 300)
            plain.getPixels(a, 0, 300, 0, 0, 300, 300)
            wrapped.getPixels(b, 0, 300, 0, 0, 300, 300)
            // The scene really paints something (not two blank bitmaps).
            assertTrue("rotation $rotation paints pixels", a.any { it != 0 })
            var different = 0
            for (i in a.indices) if (a[i] != b[i]) different++
            assertEquals("rotation $rotation: $different pixels differ", 0, different)
        }
    }
}
