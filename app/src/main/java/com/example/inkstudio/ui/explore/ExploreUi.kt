package com.example.inkstudio.ui.explore

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.ExploreFetch
import com.example.inkstudio.engine.TraceColours
import com.example.inkstudio.engine.TracedLayer
import com.example.inkstudio.engine.TracedPath
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.MockupMono
import com.example.inkstudio.ui.theme.StudioColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min

/** Accent for Trace / Add to canvas buttons: the app's existing orange token. */
val ExploreAccent: Color = StudioColors.MockupOrange
val ExploreAccentInk: Color = StudioColors.MockupOrangeInk

/** Paper colour behind a vector preview when the trace has no background layer. */
@Composable
fun explorePaper(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFFF3F1EC) else Color.White

private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/** 48 dp round outline button used in the Explore headers. */
@Composable
fun ExploreRoundButton(
    icon: ImageVector,
    desc: String,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = desc, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
        }
    }
}

/** Explore header: back circle, title + mono meta, optional trailing buttons. */
@Composable
fun ExploreHeader(
    title: String,
    meta: String,
    backTag: String,
    onBack: () -> Unit,
    testTag: String = "explore_header",
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ExploreRoundButton(
            icon = androidx.compose.material.icons.Icons.AutoMirrored.Rounded.ArrowBack,
            desc = "Back",
            tag = backTag,
            onClick = onBack
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = Jakarta,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.3).sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            MockupMono(text = meta, size = 8.5.sp, tracking = 1.1.sp, modifier = Modifier.padding(top = 2.dp))
        }
        trailing()
    }
}

private val remoteCache = ConcurrentHashMap<String, ImageBitmap>()

/**
 * Fetches a CC0 image by URL for a library card preview (in-memory cache, no disk pack).
 * Returns null while loading or when offline.
 */
@Composable
fun rememberRemoteBitmap(url: String): ImageBitmap? {
    val cached = remoteCache[url]
    val state by produceState<ImageBitmap?>(initialValue = cached, key1 = url) {
        if (value != null) return@produceState
        val bmp = withContext(Dispatchers.IO) {
            when (val r = ExploreFetch.fetch(url)) {
                is ExploreFetch.Result.Ok -> runCatching {
                    BitmapFactory.decodeByteArray(r.bytes, 0, r.bytes.size)?.asImageBitmap()
                }.getOrNull()
                else -> null
            }
        }
        if (bmp != null) remoteCache[url] = bmp
        value = bmp
    }
    return state
}

/** Decodes a local cached preview file to an ImageBitmap. */
@Composable
fun rememberLocalBitmap(path: String?): ImageBitmap? {
    val state by produceState<ImageBitmap?>(initialValue = null, key1 = path) {
        value = if (path.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
        }
    }
    return state
}

/** Draws traced layers (working-grid pixels) scaled to fit the composable, aspect kept. */
@Composable
fun VectorPreview(
    layers: List<TracedLayer>,
    gridW: Int,
    gridH: Int,
    modifier: Modifier = Modifier,
    paper: Color = explorePaper()
) {
    // Build the Compose paths once per layer set: a detailed trace has thousands of paths and
    // the sheet recomposes on every slider tick.
    val built = androidx.compose.runtime.remember(layers) {
        layers.map { l -> l to l.paths.mapNotNull { composePath(it) } }
    }
    Canvas(modifier.background(paper)) {
        if (gridW <= 0 || gridH <= 0 || built.isEmpty()) return@Canvas
        val scale = min(size.width / gridW, size.height / gridH)
        val ox = (size.width - gridW * scale) / 2f
        val oy = (size.height - gridH * scale) / 2f
        withTransform({
            translate(ox, oy)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            for ((layer, paths) in built) {
                val fill = layer.fillHex?.let { Color(TraceColours.rgb(it)) }
                for (path in paths) {
                    if (fill != null) {
                        drawPath(path, color = fill, style = Fill)
                    } else {
                        drawPath(
                            path,
                            color = Color.Black,
                            style = Stroke(
                                width = layer.strokeWidth.coerceAtLeast(0.6f),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }
        }
    }
}

private fun composePath(tp: TracedPath): Path? {
    val a = tp.anchors
    if (a.size < 2) return null
    val path = Path()
    path.fillType = PathFillType.EvenOdd
    path.moveTo(a[0].x, a[0].y)
    val n = a.size
    val segs = if (tp.closed) n else n - 1
    for (i in 0 until segs) {
        val p = a[i]
        val q = a[(i + 1) % n]
        path.cubicTo(p.outX, p.outY, q.inX, q.inY, q.x, q.y)
    }
    if (tp.closed) path.close()
    return path
}

/** Horizontal strip of colour blocks (the palette row on a Saved card). */
@Composable
fun PaletteStrip(colours: List<String>, modifier: Modifier = Modifier, max: Int = 5) {
    if (colours.isEmpty()) return
    Row(modifier = modifier.fillMaxWidth().height(22.dp)) {
        colours.take(max).forEach { hex ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
                    .background(Color(TraceColours.rgb(hex)))
            )
        }
        if (colours.size > max) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Text("+${colours.size - max}", fontFamily = Jakarta, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Rounded card container with a hairline, matching the app's card token. */
@Composable
fun ExploreCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
    ) { content() }
}
