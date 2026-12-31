package com.example.inkstudio

import com.example.inkstudio.ui.theme.DottedIcons
import com.example.inkstudio.ui.theme.PixelIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The UI icons come from Pixelarticons; the old dotted names are only keys. */
class PixelIconsTest {
    /** Icon names written at DottedIcon / icon = call sites in app/src/main/java. */
    private val callSiteNames = setOf(
        "align-bottom", "align-center-x", "align-center-y", "align-left", "align-right", "align-top",
        "arrow-down", "arrow-left", "arrow-right", "arrow-up", "arrow-up-right", "back", "bookmark",
        "check", "chevron-down", "close", "cloud", "code", "copy", "distribute-h", "distribute-v",
        "download", "eye", "fit", "focus", "frame", "gradient", "grid", "layers", "link", "minus",
        "more", "motion", "move", "paste", "pencil", "play", "plus", "refresh", "save", "search",
        "select", "share", "space", "spark", "swap", "swap-v", "trash", "unlock", "wrap"
    )

    @Test
    fun everyDottedNameHasPixelarticonPaths() {
        assertEquals(99, DottedIcons.names.size)
        for (name in DottedIcons.names) {
            assertTrue("no Pixelarticons mapping for $name", PixelIcons.has(name))
            val paths = PixelIcons.pathData(name)
            assertTrue("$name has no paths", paths.isNotEmpty())
            assertTrue("$name has an empty path", paths.none { it.isBlank() })
        }
    }

    @Test
    fun pathsUseOnlyPixelarticonsCommands() {
        val allowed = Regex("[MmLlHhVvZz0-9.,\\- ]+")
        for (name in DottedIcons.names + "circle") {
            for (d in PixelIcons.pathData(name)) {
                assertTrue("$name has an unsupported path command", allowed.matches(d))
            }
        }
    }

    @Test
    fun callSiteNamesAreCovered() {
        for (name in callSiteNames) {
            assertTrue("call site icon $name has no mapping", PixelIcons.has(name))
            assertTrue("call site icon $name has no path", PixelIcons.pathData(name).isNotEmpty())
        }
    }

    @Test
    fun unknownNameFallsBackToCircle() {
        assertFalse(PixelIcons.has("not-a-real-icon"))
        assertEquals(PixelIcons.pathData("circle"), PixelIcons.pathData("not-a-real-icon"))
    }
}
