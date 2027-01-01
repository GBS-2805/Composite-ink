package com.example.inkstudio

import com.example.inkstudio.engine.FramePosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FramePositionTest {

    @Test
    fun rawFrameIsKeptApartAndTruncatedForDisplayByDefault() {
        val pos = FramePosition(firstFrame = 0f, segmentStart = 0f, segmentEnd = 9f, totalFrames = 9f)
        pos.seek(2.75f)
        assertEquals(2f, pos.gotoFrame()!!, 0f)
        assertEquals(2f, pos.currentFrame, 0f)
        assertEquals(1, pos.renderCalls)
        assertEquals(2.75f, pos.rawFrame, 0f)

        // Asking for the frame already shown returns early.
        assertNull(pos.gotoFrame())
        assertEquals(1, pos.renderCalls)
        assertEquals(1, pos.skippedRenders)

        // Moving the raw clock inside the same integer frame still does not redraw.
        pos.advance(0.2f)
        assertNull(pos.gotoFrame())
        assertEquals(2, pos.skippedRenders)
        assertEquals(2f, pos.currentFrame, 0f)
    }

    @Test
    fun subframeSwitchKeepsTheFractionalFrame() {
        val pos = FramePosition(firstFrame = 0f, segmentStart = 0f, segmentEnd = 9f, totalFrames = 9f)
        pos.setSubframe(true)
        pos.seek(2.75f)
        assertEquals(2.75f, pos.gotoFrame()!!, 0f)
        assertNull(pos.gotoFrame())
        pos.setSubframe(false)
        assertEquals(2f, pos.gotoFrame()!!, 0f)
    }

    @Test
    fun firstFrameOffsetIsAddedAndAnimationAndSegmentLimitsClamp() {
        val pos = FramePosition(firstFrame = 10f, segmentStart = 3f, segmentEnd = 6f, totalFrames = 9f)
        pos.seek(-4f)
        assertEquals(13f, pos.gotoFrame()!!, 0f)
        assertEquals(3f, pos.currentFrame, 0f)

        pos.seek(99f)
        assertEquals(16f, pos.gotoFrame()!!, 0f)
        assertEquals(6f, pos.currentFrame, 0f)

        pos.seek(4.9f)
        assertEquals(14f, pos.gotoFrame()!!, 0f)
        assertEquals(4f, pos.currentFrame, 0f)

        // The animation limit also caps the segment when the total is shorter.
        val short = FramePosition(firstFrame = 0f, segmentStart = 2f, segmentEnd = 20f, totalFrames = 5f)
        short.seek(10f)
        assertEquals(5f, short.gotoFrame()!!, 0f)
        assertEquals(0L, short.timeMs(0f))
        assertEquals(500L, short.timeMs(10f))
    }
}
