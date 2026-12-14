package com.example.inkstudio.ui.studio

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.unit.dp
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class WebIconAnchor(
    val id: String,
    val x: Float,
    val y: Float,
    val inX: Float,
    val inY: Float,
    val outX: Float,
    val outY: Float,
    val mode: String = "corner",
    val gap: Boolean = false,
    val close: Boolean = false
)

@Serializable
data class WebIconEntry(
    val id: String,
    val name: String,
    val category: String,
    val anchors: List<WebIconAnchor> = emptyList()
)

/**
 * The 205 monoline marks from the web Icons sheet.
 *
 * The paths are stored as anchors on a 96x96 grid. A gap starts a new subpath,
 * and a close ends the current one. The vector is built once per id and cached.
 */
object WebIcons {
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var loaded: List<WebIconEntry>? = null

    private val vectors = mutableMapOf<String, ImageVector>()

    fun entries(context: Context): List<WebIconEntry> {
        loaded?.let { return it }
        val raw = context.assets.open("web_icons.json").bufferedReader().use { it.readText() }
        val list = json.decodeFromString<List<WebIconEntry>>(raw)
        loaded = list
        return list
    }

    fun categories(context: Context): List<String> =
        entries(context).map { it.category }.distinct()

    fun vector(context: Context, id: String): ImageVector? {
        if (id.isBlank()) return null
        vectors[id]?.let { return it }
        val entry = entries(context).firstOrNull { it.id == id } ?: return null
        val built = build(entry)
        vectors[id] = built
        return built
    }

    private fun build(entry: WebIconEntry): ImageVector {
        val builder = ImageVector.Builder(
            name = "WebIcon_${entry.id}",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 96f,
            viewportHeight = 96f
        )
        val path = PathBuilder()

        entry.anchors.forEachIndexed { index, anchor ->
            if (index == 0 || anchor.gap) {
                path.moveTo(anchor.x, anchor.y)
            } else {
                val previous = entry.anchors[index - 1]
                path.curveTo(
                    previous.outX,
                    previous.outY,
                    anchor.inX,
                    anchor.inY,
                    anchor.x,
                    anchor.y
                )
            }
            if (anchor.close) path.close()
        }

        builder.addPath(
            pathData = path.nodes,
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
        return builder.build()
    }
}
