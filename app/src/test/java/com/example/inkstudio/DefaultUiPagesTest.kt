package com.example.inkstudio

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.DefaultUiPages
import com.example.inkstudio.model.NodeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The debug default file: the app's main pages as editable boards. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DefaultUiPagesTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Test
    fun defaultFileLoadsMainPagesAsEditableBoards() {
        val file = DefaultUiPages.load(app)
        assertNotNull("default board asset decodes", file)
        val project = file!!.project
        assertTrue("14 boards: 13 UI pages plus the starter", project.artboards.size == 14)
        assertEquals("01 · Canvas · Home", project.artboards.first().name)
        assertEquals("14 · Starter · Weekly report", project.artboards.last().name)
        // Every node belongs to a board and is a plain editable layer type.
        val ids = project.artboards.map { it.id }.toSet()
        assertTrue(project.nodes.all { it.artboardId in ids })
        val types = project.nodes.map { it.type }.toSet()
        assertTrue(types.containsAll(listOf(NodeType.RECT, NodeType.TEXT, NodeType.PATH)))
        // Dotted icons are real vector layers: one PATH with one contour per dot.
        val icon = project.nodes.first { it.type == NodeType.PATH && it.name.startsWith("icon · ") }
        assertTrue(icon.evenOddFill)
        assertTrue((icon.extraContours?.size ?: 0) > 3)
        // The brand type is set in the bundled variable fonts.
        val font = project.nodes.first { it.type == NodeType.TEXT && it.fontFamily == "Plus Jakarta Sans" }
        assertTrue(font.fontWeight >= 400)
    }
}
