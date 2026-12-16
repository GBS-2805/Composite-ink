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
import java.util.Locale
import kotlin.math.abs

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

    @Volatile
    private var pathCache: Map<String, String>? = null

    fun entries(context: Context): List<WebIconEntry> {
        loaded?.let { return it }
        val raw = context.assets.open("web_icons.json").bufferedReader().use { it.readText() }
        val list = json.decodeFromString<List<WebIconEntry>>(raw)
        loaded = list
        return list
    }

    fun categories(context: Context): List<String> =
        entries(context).map { it.category }.distinct()

    /** Web App.tsx iconPaths: icon name -> anchorsToPathD(anchors, true) on the 96 grid. */
    fun iconPaths(context: Context): Map<String, String> {
        pathCache?.let { return it }
        val map = LinkedHashMap<String, String>()
        entries(context).forEach { e ->
            runCatching { map[e.name] = pathD(e) }
        }
        pathCache = map
        return map
    }

    /** Port of web vectorMath anchorsToPathD(anchors, closed = true, cornerRadius = 0). */
    fun pathD(entry: WebIconEntry): String {
        val anchors = entry.anchors
        if (anchors.isEmpty()) return ""
        val n = anchors.size
        fun f(v: Float): String = String.format(Locale.US, "%.2f", v)
        fun straight(a: WebIconAnchor, b: WebIconAnchor): Boolean =
            abs(a.outX - a.x) <= 0.05f && abs(a.outY - a.y) <= 0.05f &&
                abs(b.inX - b.x) <= 0.05f && abs(b.inY - b.y) <= 0.05f
        val d = StringBuilder()
        val first = anchors[0]
        d.append("M ${f(first.x)} ${f(first.y)}")
        var subStart = 0
        fun closeSubpath(lastIdx: Int) {
            val last = anchors[lastIdx]
            val startA = anchors[subStart]
            if (!straight(last, startA)) {
                d.append(" C ${f(last.outX)} ${f(last.outY)}, ${f(startA.inX)} ${f(startA.inY)}, ${f(startA.x)} ${f(startA.y)}")
            }
            d.append(" Z")
        }
        for (i in 1 until n) {
            val prev = anchors[i - 1]
            val curr = anchors[i]
            if (curr.gap) {
                if (prev.close) closeSubpath(i - 1)
                d.append(" M ${f(curr.x)} ${f(curr.y)}")
                subStart = i
                continue
            }
            if (!straight(prev, curr)) {
                d.append(" C ${f(prev.outX)} ${f(prev.outY)}, ${f(curr.inX)} ${f(curr.inY)}, ${f(curr.x)} ${f(curr.y)}")
            } else {
                d.append(" L ${f(curr.x)} ${f(curr.y)}")
            }
        }
        val hasGaps = anchors.any { it.gap }
        if (anchors[n - 1].close || (!hasGaps && n > 1)) closeSubpath(n - 1)
        return d.toString()
    }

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
