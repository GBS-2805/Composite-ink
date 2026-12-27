package com.example.inkstudio.data

import android.content.Context
import com.example.inkstudio.model.GridMode
import com.example.inkstudio.model.LayoutGrid
import com.example.inkstudio.model.SavedComponent
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/** The two wheel palettes the web offers. Goo (pink/violet) is the web default. */
@Serializable
enum class WheelPalette {
    GOO,
    THERMAL
}

@Serializable
data class AppSettings(
    val wheelPalette: WheelPalette = WheelPalette.GOO,
    /** Web wheelSettings.ts defaults. */
    val magneticDock: Boolean = true,
    val flingInertia: Boolean = true,
    val fadeUnused: Boolean = true,
    val showIcons: Boolean = true,
    val wheelSize: Float = 1f,
    val cornerDistance: Float = 4f,
    val favoriteBlockIds: List<String> = emptyList(),
    val recentBlockIds: List<String> = emptyList(),
    val onboardingDismissed: Boolean = false,
    val snapThreshold: Float = 6f,
    val gridOpacity: Float = 1f,
    val gridMode: GridMode = GridMode.DOTS,
    val gridSize: Float = 8f,
    /** Last layout grid the user edited. Used as the template when a new grid is added. */
    val layoutGridDefaults: LayoutGrid? = null,
    val defaultBoardPresetId: String = "ab-first",
    val exportIncludeCropMarks: Boolean = false,
    val exportBackgroundMode: String = "paper",
    val recentColors: List<String> = emptyList(),
    val savedComponents: List<SavedComponent> = emptyList(),
    val liveTokenSyncEnabled: Boolean = true,
    val stayOpenOnDrop: Boolean = false,
    /** Settings > Editing > Haptics. Short tick on pick and step. */
    val hapticsEnabled: Boolean = true,
    /** Settings > Accessibility > Colour-blind safe palette. */
    val colorBlindMode: Boolean = false,
    /** Settings > Accessibility > Reduce motion. */
    val reduceMotion: Boolean = false,
    /** Settings > Accessibility > High contrast. */
    val highContrast: Boolean = false,
    /** Settings > Editing > Snap to guides. */
    val snapToGuides: Boolean = true,
    /** Settings > Snap > Snap to grid and Snap to pixel. */
    val snapToGrid: Boolean = true,
    val snapToPixel: Boolean = true,
    /** Floating one-handed right-edge canvas tool strip. */
    val compactToolStrip: Boolean = false,
    /** Phase F: last image trace settings per image node id, encoded as "colors,removeBg,detail,smooth". */
    val imageTrace: Map<String, String> = emptyMap()
)

/** Small app-level preference store. It is separate from the saved boards. */
object AppSettingsStore {
    const val FILE_NAME = "app-settings.json"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(settings: AppSettings): String =
        json.encodeToString(AppSettings.serializer(), settings)

    fun decode(raw: String): AppSettings? =
        runCatching { json.decodeFromString(AppSettings.serializer(), raw) }.getOrNull()

    // Saves run on worker threads; one writer at a time keeps the tmp-file swap atomic.
    @Synchronized
    fun load(context: Context): AppSettings {
        val target = File(context.filesDir, FILE_NAME)
        if (!target.exists()) return AppSettings()
        return runCatching { target.readText() }.getOrNull()?.let(::decode) ?: AppSettings()
    }

    @Synchronized
    fun save(context: Context, settings: AppSettings): Boolean {
        val target = File(context.filesDir, FILE_NAME)
        val tmp = File(context.filesDir, "$FILE_NAME.tmp")
        return runCatching {
            tmp.writeText(encode(settings))
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }.getOrDefault(false)
    }
}
