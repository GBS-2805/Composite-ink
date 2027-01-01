package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.MotionTween
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.Keyframe
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MotionTweenTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun eval(x: Float, anchors: List<PathAnchor>? = null) = MotionEngine.EvaluatedTransform(
        x = x, y = x * 2f, scaleX = 1f, scaleY = 1f, rotation = 0f, opacity = 1f, anchors = anchors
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
    fun blendTransformAndTweenInterpolateAndFallBack() {
        val from = eval(0f, listOf(PathAnchor("a", 0f, 0f, 0f, 0f, 0f, 0f)))
        val to = eval(100f, listOf(PathAnchor("a", 50f, 20f, 0f, 0f, 0f, 0f, AnchorMode.SMOOTH)))
        val mid = MotionEngine.blendTransform(from, to, 0.5f)
        assertEquals(50f, mid.x, 0.001f)
        assertEquals(100f, mid.y, 0.001f)
        assertEquals(25f, mid.anchors!![0].x, 0.001f)
        assertEquals(10f, mid.anchors!![0].y, 0.001f)
        assertEquals(0f, MotionEngine.blendTransform(from, to, -1f).x, 0f)
        assertEquals(100f, MotionEngine.blendTransform(from, to, 2f).x, 0f)

        val tween = MotionTween()
        // Inactive and missing keys use normal evaluation.
        assertEquals(7f, tween.evaluate("missing") { eval(7f) }.x, 0f)
        tween.capture("n1", from, to)
        tween.begin(0.25f)
        assertTrue(tween.active)
        assertEquals(25f, tween.evaluate("n1") { eval(999f) }.x, 0.001f)
        assertEquals(999f, tween.evaluate("other") { eval(999f) }.x, 0f)
        tween.discard()
        assertFalse(tween.active)
        assertEquals(999f, tween.evaluate("n1") { eval(999f) }.x, 0f)
    }

    @Test
    fun viewModelTweenTimelineCapturesTargetAndNormalScrubDiscardsIt() {
        val vm = readyVm()
        vm.addNode(SceneNode(
            id = "tween-node", name = "Move", type = NodeType.RECT,
            x = 0f, y = 0f, width = 20f, height = 20f,
            keyframes = mapOf(
                KeyframeProperty.Y to listOf(Keyframe("a", 0L, 0f), Keyframe("b", 1000L, 100f))
            )
        ))
        vm.setTimelineScrub(0L)
        assertTrue(vm.tweenTimelineTo(1000L, 200L))
        val tweening = vm.uiState.value
        assertTrue(tweening.motionTweenActive)
        assertEquals(0f, tweening.motionTweenFrom["tween-node"]!!.y, 0.001f)
        assertEquals(100f, tweening.motionTweenTo["tween-node"]!!.y, 0.001f)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(80))
        val progress = vm.uiState.value.motionTweenProgress
        assertTrue("progress should advance: $progress", progress >= 0f && progress <= 1f)

        // A normal frame call discards the tween.
        vm.setTimelineScrub(400L)
        val normal = vm.uiState.value
        assertFalse(normal.motionTweenActive)
        assertTrue(normal.motionTweenFrom.isEmpty())
        assertTrue(normal.motionTweenTo.isEmpty())
        assertEquals(400L, normal.motion.currentTimeMs)

        // Target equal to the current time is a no-op.
        assertFalse(vm.tweenTimelineTo(400L, 200L))
    }
}
