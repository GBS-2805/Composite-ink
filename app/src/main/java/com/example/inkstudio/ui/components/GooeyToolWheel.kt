package com.example.inkstudio.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.R
import com.example.inkstudio.data.WheelPalette
import com.example.inkstudio.model.LeftWheelAsset
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Native port of `src/ink/components/GooeyToolWheel.tsx`.
 *
 * The web wheel is the source of truth: same 172 x 210 corner box, same
 * WHEEL_SILHOUETTE reservoir, same goo/thermal shader ramps, same three-orb
 * window, same 44 dp hit boxes, 19/16 dp icons at 60% inactive opacity, and
 * the same ASSETS / TOOLS caption row. The only native substitution is a CPU
 * raster of the web fragment shader, because the editor canvas is not WebGL.
 */
internal const val MAX_BLOBS = 34
internal const val WHEEL_WIDTH_DP = 172f
internal const val WHEEL_HEIGHT_DP = 210f

// WebGL renders the wheel canvas at CSS size * min(dpr, 2) = 344 x 420.
// Native GL renders into the same backing grid, so the goo edge, thermal edge
// and riso grain have the same sampling density and aspect as the web canvas.
internal const val WHEEL_BUFFER_SCALE = 2f

/** Readable wheel caption on the canvas corner background (>= 4.5:1 both themes). */
internal fun wheelCaptionColor(dark: Boolean): Color = if (dark) Color(0xFFE3B4F5) else Color(0xFF3B1F4A)
internal fun wheelCaptionBg(dark: Boolean): Color = if (dark) Color(0xFF17181B) else Color(0xFFF7F7F8)
private const val CORNER_DISTANCE_DP = 4f
private const val BASE_ORBIT_DP = 92f
private const val DOCK_ORBIT_DP = 58f

/**
 * Lucide stroke icons. The web wheel renders inactive icons at strokeWidth 2.1
 * and active icons at strokeWidth 2.5, so each icon ships both vectors.
 */
private data class WheelIcon(val normal: ImageVector, val active: ImageVector)

private fun lucide(name: String, vararg paths: String): WheelIcon {
    fun build(strokeWidth: Float): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        paths.forEach { d ->
            builder.addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
        return builder.build()
    }
    return WheelIcon(normal = build(2.1f), active = build(2.5f))
}

// Icon geometry copied from the installed lucide-react 1.88.0 package
// (SVG rect/circle elements converted to equivalent path commands).
private val IconShapes = lucide(
    "Shapes",
    "M8.3 10a.7.7 0 0 1-.626-1.079L11.4 3a.7.7 0 0 1 1.198-.043L16.3 8.9a.7.7 0 0 1-.572 1.1Z",
    "M4 14h5a1 1 0 0 1 1 1v5a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1v-5a1 1 0 0 1 1-1Z",
    "M17.5 14a3.5 3.5 0 1 0 0 7 3.5 3.5 0 0 0 0-7z"
)
private val IconGrid = lucide(
    "LayoutGrid",
    "M4 3h5a1 1 0 0 1 1 1v5a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1Z",
    "M15 3h5a1 1 0 0 1 1 1v5a1 1 0 0 1-1 1h-5a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1Z",
    "M15 14h5a1 1 0 0 1 1 1v5a1 1 0 0 1-1 1h-5a1 1 0 0 1-1-1v-5a1 1 0 0 1 1-1Z",
    "M4 14h5a1 1 0 0 1 1 1v5a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1v-5a1 1 0 0 1 1-1Z"
)
private val IconImage = lucide(
    "Image",
    "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2Z",
    "M9 9a2 2 0 1 0 0 4 2 2 0 0 0 0-4z",
    "m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21"
)
private val IconSticker = lucide(
    "Sticker",
    "M21 9a2.4 2.4 0 0 0-.706-1.706l-3.588-3.588A2.4 2.4 0 0 0 15 3H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2z",
    "M15 3v5a1 1 0 0 0 1 1h5",
    "M8 13h.01",
    "M16 13h.01",
    "M10 16s.8 1 2 1c1.3 0 2-1 2-1"
)
private val IconFileCode = lucide(
    "FileCode",
    "M6 22a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h8a2.4 2.4 0 0 1 1.704.706l3.588 3.588A2.4 2.4 0 0 1 20 8v12a2 2 0 0 1-2 2z",
    "M14 2v5a1 1 0 0 0 1 1h5",
    "M10 12.5 8 15l2 2.5",
    "m14 12.5 2 2.5-2 2.5"
)
private val IconMousePointer = lucide(
    "MousePointer",
    "M12.79 14.52a3 3 0 0 1 1.73-1.73l4.98-1.92a1 1 0 0 0-.13-1.8l-15-6a1 1 0 0 0-1.3 1.3l6 15a1 1 0 0 0 1.86-.01z",
    "M13.47 13.47 21 21"
)
private val IconMousePointer2 = lucide(
    "MousePointer2",
    "M13.97 15.76a3 3 0 0 1 1.8-1.8l5.71-2.08a1 1 0 0 0-.1-1.8l-17-7a1 1 0 0 0-1.3 1.3l7 17a1 1 0 0 0 1.86-.04z"
)
private val IconPenTool = lucide(
    "PenTool",
    "m18 13-.654-4.736a4 4 0 0 0-2.756-3.266l-9.163-2.9a2 2 0 0 0-2.017.493l-.82.819a2 2 0 0 0-.492 2.017l2.9 9.163a4 4 0 0 0 3.266 2.756L13 18",
    "M18.648 12.352a1.205 1.205 0 0 1 1.704 0l1.296 1.296a1.205 1.205 0 0 1 0 1.704l-6.296 6.296a1.205 1.205 0 0 1-1.704 0l-1.296-1.296a1.205 1.205 0 0 1 0-1.704z",
    "m3 3 6.586 6.586",
    "M11 11a2 2 0 1 0 0 4 2 2 0 0 0 0-4z"
)
private val IconType = lucide(
    "Type",
    "M12 4v16",
    "M4 7V5a1 1 0 0 1 1-1h14a1 1 0 0 1 1 1v2",
    "M9 20h6"
)
private val IconPipette = lucide(
    "Pipette",
    "m12 9-8.414 8.414A2 2 0 0 0 3 18.828v1.344a2 2 0 0 1-.586 1.414A2 2 0 0 1 3.828 21h1.344a2 2 0 0 0 1.414-.586L15 12",
    "m18 9 .4.4a1 1 0 1 1-3 3l-3.8-3.8a1 1 0 1 1 3-3l.4.4 3.4-3.4a1 1 0 1 1 3 3z",
    "m2 22 .414-.414"
)

private data class WheelItemUi(
    val id: String,
    val label: String,
    val icon: WheelIcon,
    val asset: LeftWheelAsset? = null,
    val toolIndex: Int? = null
)

private data class WheelBlob(
    val x: Float,
    val y: Float,
    val sigma: Float,
    val weight: Float,
    val cool: Float
)

private data class IconSpot(
    val x: Float,
    val y: Float,
    val visible: Boolean,
    val scale: Float
)

private data class WheelExclusion(
    val cx: Float,
    val cy: Float,
    val hx: Float,
    val hy: Float
)

private data class WheelFrame(
    val blobs: List<WheelBlob>,
    val spots: List<IconSpot>,
    val hotX: Float,
    val hotY: Float,
    val hotRadius: Float,
    val heatOn: Float,
    val time: Float,
    val exclusions: List<WheelExclusion>
)

/** Per-wheel refs mirroring the web component's refs (angle, velocity, drag, snap, heat). */
private class WheelMotion {
    var angle = 0f
    var velocity = 0f
    var dragging = false
    var moved = false
    var wasDragged = false
    var snapTarget: Float? = null
    var lastAngle = 0f
    var lastTimeMs = 0L
    var lastLockedItemId: String? = null
    var heatLevel = 1f
    var needsFrameEmit = true
}

private data class WheelGeometry(
    val width: Float = WHEEL_WIDTH_DP,
    val height: Float = WHEEL_HEIGHT_DP,
    val isLeft: Boolean
) {
    val pivotX: Float = if (isLeft) CORNER_DISTANCE_DP else width - CORNER_DISTANCE_DP
    val pivotY: Float = height - CORNER_DISTANCE_DP
    val crestDeg: Float = if (isLeft) -50f else -130f

    fun radiusForDeg(thetaDeg: Float): Float {
        val d = abs(wrapAngleDeg(thetaDeg - crestDeg))
        return BASE_ORBIT_DP - (BASE_ORBIT_DP - DOCK_ORBIT_DP) * exp(-((d / 16f).pow(2)))
    }
}

// Corner goo silhouette (Dec 5, approved v14 master), copied verbatim from
// GooeyToolWheel.tsx: [x from the screen edge, y up from the bottom, sigma, weight].
private val WHEEL_SILHOUETTE: List<FloatArray> = listOf(
    floatArrayOf(133.8f, 3.5f, 12.1f, 0.94f),
    floatArrayOf(106.9f, 15.4f, 9.0f, 0.94f),
    floatArrayOf(95.7f, 25.4f, 9.0f, 0.94f),
    floatArrayOf(86.5f, 34.2f, 9.0f, 0.94f),
    floatArrayOf(96.0f, 51.6f, 9.0f, 0.94f),
    floatArrayOf(91.3f, 63.9f, 9.6f, 0.94f),
    floatArrayOf(73.2f, 65.1f, 9.0f, 0.94f),
    floatArrayOf(67.1f, 75.5f, 9.0f, 0.94f),
    floatArrayOf(67.8f, 97.0f, 9.0f, 0.94f),
    floatArrayOf(56.2f, 104.5f, 9.8f, 0.94f),
    floatArrayOf(37.1f, 93.9f, 9.0f, 0.94f),
    floatArrayOf(26.2f, 98.6f, 9.0f, 0.94f),
    floatArrayOf(15.4f, 106.9f, 9.0f, 0.94f),
    floatArrayOf(3.8f, 145.7f, 10.5f, 0.94f),
    floatArrayOf(8.0f, 127.0f, 10.0f, 0.94f),
    floatArrayOf(3.5f, 151.0f, 7.0f, 0.94f),
    floatArrayOf(2.5f, 6.0f, 11.0f, 0.94f),
    floatArrayOf(5.0f, 34.0f, 11.0f, 0.94f),
    floatArrayOf(2.5f, 62.0f, 11.0f, 0.94f),
    floatArrayOf(6.0f, 90.0f, 11.0f, 0.94f),
    floatArrayOf(3.0f, 118.0f, 11.0f, 0.94f),
    floatArrayOf(4.0f, 140.0f, 9.5f, 0.94f),
    floatArrayOf(10.0f, 2.5f, 11.0f, 0.94f),
    floatArrayOf(42.0f, 2.5f, 11.0f, 0.94f),
    floatArrayOf(74.0f, 2.5f, 11.0f, 0.94f),
    floatArrayOf(106.0f, 2.5f, 11.0f, 0.94f),
    floatArrayOf(150.0f, 2.5f, 11.0f, 0.94f),
    floatArrayOf(24.0f, 28.0f, 16.0f, 0.94f),
    floatArrayOf(66.0f, 40.0f, 16.0f, 0.94f),
    floatArrayOf(30.0f, 112.0f, 16.0f, 0.94f),
    floatArrayOf(108.0f, 28.0f, 16.0f, 0.94f),
    floatArrayOf(78.0f, 82.0f, 16.0f, 0.94f),
    floatArrayOf(36.0f, 70.0f, 16.0f, 0.94f)
)

private fun wrapAngleDeg(a: Float): Float {
    return (((a + 180f) % 360f) + 360f) % 360f - 180f
}

private fun smoothstep(e0: Float, e1: Float, x: Float): Float {
    val v = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
    return v * v * (3f - 2f * v)
}

private fun mix(a: Float, b: Float, k: Float): Float = a + (b - a) * k

private fun mix3(a: FloatArray, b: FloatArray, k: Float): FloatArray = floatArrayOf(
    mix(a[0], b[0], k),
    mix(a[1], b[1], k),
    mix(a[2], b[2], k)
)

/** Thermal ramp copied from the web shader's CPU fallback. */
private fun thermalRamp(t: Float): FloatArray {
    val stops = arrayOf(
        0f to floatArrayOf(1.000f, 0.259f, 0.224f),
        0.10f to floatArrayOf(1.000f, 0.259f, 0.224f),
        0.26f to floatArrayOf(0.984f, 0.576f, 0.306f),
        0.40f to floatArrayOf(0.533f, 0.788f, 0.431f),
        0.52f to floatArrayOf(0.239f, 0.737f, 0.663f),
        0.63f to floatArrayOf(0.337f, 0.631f, 0.820f),
        0.77f to floatArrayOf(0.286f, 0.439f, 0.694f),
        0.90f to floatArrayOf(0.192f, 0.271f, 0.514f),
        1f to floatArrayOf(0.153f, 0.212f, 0.451f)
    )
    var k = 0
    while (k < stops.size - 2 && t > stops[k + 1].first) k++
    val (t0, c0) = stops[k]
    val (t1, c1) = stops[k + 1]
    val f = ((t - t0) / (t1 - t0)).coerceIn(0f, 1f)
    return mix3(c0, c1, f)
}

private fun gooColor(field: Float, edge: Float, reveal: Float): FloatArray {
    val d = ((field - edge) / 0.22f + reveal * 0.15f).coerceIn(0f, 1f)
    val cRim = floatArrayOf(184f / 255f, 142f / 255f, 224f / 255f)
    val cLilac = floatArrayOf(201f / 255f, 166f / 255f, 232f / 255f)
    val cPink = floatArrayOf(244f / 255f, 160f / 255f, 200f / 255f)
    val cCore = floatArrayOf(1f, 196f / 255f, 210f / 255f)
    var col = mix3(cRim, cLilac, smoothstep(0f, 0.30f, d))
    col = mix3(col, cPink, smoothstep(0.30f, 0.62f, d))
    col = mix3(col, cCore, smoothstep(0.62f, 1f, d))
    return col
}

private fun initialAngle(slots: List<WheelItemUi>, activeId: String?, isLeft: Boolean): Float {
    val crest = if (isLeft) -50f else -130f
    val idx = slots.indexOfFirst { it.id == activeId }.coerceAtLeast(0)
    return crest - (idx.toFloat() / slots.size.coerceAtLeast(1)) * 360f
}

private fun nearestSlotIndex(slots: List<WheelItemUi>, angle: Float, isLeft: Boolean): Int {
    val crest = if (isLeft) -50f else -130f
    var bestIdx = 0
    var bestDiff = 999f
    slots.forEachIndexed { idx, _ ->
        val theta = (idx.toFloat() / slots.size.coerceAtLeast(1)) * 360f + angle
        val d = wrapAngleDeg(crest - theta)
        if (abs(d) < abs(bestDiff)) {
            bestDiff = d
            bestIdx = idx
        }
    }
    return bestIdx
}

private fun desiredAngle(slots: List<WheelItemUi>, idx: Int, isLeft: Boolean): Float {
    val crest = if (isLeft) -50f else -130f
    return crest - (idx.toFloat() / slots.size.coerceAtLeast(1)) * 360f
}

/** Web findNearestMatchingSlot: snap an active change to the closest copy of that item. */
private fun nearestMatchingSlotIndex(
    slots: List<WheelItemUi>,
    activeId: String?,
    angle: Float,
    isLeft: Boolean
): Int {
    if (activeId == null) return -1
    var bestIdx = -1
    var bestAbs = 999f
    slots.forEachIndexed { idx, item ->
        if (item.id != activeId) return@forEachIndexed
        val d = abs(wrapAngleDeg(desiredAngle(slots, idx, isLeft) - angle))
        if (d < bestAbs) {
            bestAbs = d
            bestIdx = idx
        }
    }
    return bestIdx
}

private fun computeFrame(
    slots: List<WheelItemUi>,
    activeId: String?,
    angle: Float,
    isLeft: Boolean,
    exclusions: List<WheelExclusion>,
    timeSec: Float,
    velocity: Float,
    dragging: Boolean,
    moved: Boolean,
    heatLevel: Float,
    heatFactor: Float
): WheelFrame {
    val g = WheelGeometry(isLeft = isLeft)
    val blobs = ArrayList<WheelBlob>(40)
    val spots = ArrayList<IconSpot>(slots.size)
    val anchorX = if (isLeft) 20f else g.width - 20f
    val anchorY = g.height - 5f

    // Web computeBlobState: reservoir wobble, same 1.1/0.9/1.3 hz phases,
    // 1.0 / 0.8 px amplitudes.
    WHEEL_SILHOUETTE.forEachIndexed { i, b ->
        val wx = sin(timeSec * 1.1f + i * 0.9f) * 1.0f
        val wy = cos(timeSec * 0.9f + i * 1.3f) * 0.8f
        blobs.add(
            WheelBlob(
                x = (if (isLeft) b[0] else g.width - b[0]) + (if (isLeft) wx else -wx),
                y = g.height - b[1] + wy,
                sigma = b[2],
                weight = b[3],
                cool = 0f
            )
        )
    }

    var nearestIdx = 0
    var nearestDist = 999f
    slots.forEachIndexed { idx, _ ->
        val theta = (idx.toFloat() / slots.size.coerceAtLeast(1)) * 360f + angle
        val d = wrapAngleDeg(g.crestDeg - theta)
        if (abs(d) < abs(nearestDist)) {
            nearestDist = d
            nearestIdx = idx
        }
    }

    var activeIdx = -1
    var activeBestAbs = 999f
    slots.forEachIndexed { idx, item ->
        if (item.id != activeId) return@forEachIndexed
        val theta = (idx.toFloat() / slots.size.coerceAtLeast(1)) * 360f + angle
        val d = abs(wrapAngleDeg(g.crestDeg - theta))
        if (d < activeBestAbs) {
            activeBestAbs = d
            activeIdx = idx
        }
    }

    val show3 = slots.indices
        .sortedBy { idx ->
            val theta = (idx.toFloat() / slots.size.coerceAtLeast(1)) * 360f + angle
            abs(wrapAngleDeg(g.crestDeg - theta))
        }
        .take(min(3, slots.size))
        .toSet()

    val crestX = g.pivotX + cos(g.crestDeg * PI.toFloat() / 180f) * DOCK_ORBIT_DP
    val crestY = g.pivotY + sin(g.crestDeg * PI.toFloat() / 180f) * DOCK_ORBIT_DP

    val trioUpAngle = g.crestDeg + if (isLeft) -37.6f else 37.6f
    val trioDownAngle = g.crestDeg + if (isLeft) 46.1f else -46.1f
    val trioUpSpot = Offset(
        g.pivotX + cos(trioUpAngle * PI.toFloat() / 180f) * 79.3f,
        g.pivotY + sin(trioUpAngle * PI.toFloat() / 180f) * 79.3f
    )
    val trioDownSpot = Offset(
        g.pivotX + cos(trioDownAngle * PI.toFloat() / 180f) * 45.1f,
        g.pivotY + sin(trioDownAngle * PI.toFloat() / 180f) * 45.1f
    )

    fun trioFlowFor(idx: Int): Triple<Float, Float, Float> {
        val sepT = wrapAngleDeg(
            (idx.toFloat() / slots.size.coerceAtLeast(1)) * 360f + angle - g.crestDeg
        )
        val up = if (isLeft) sepT < 0f else sepT > 0f
        val span = if (up) {
            if (isLeft) -30f else 30f
        } else {
            if (isLeft) 30f else -30f
        }
        val t = (sepT / span).coerceIn(0f, 2.2f)
        val spot = if (up) trioUpSpot else trioDownSpot
        return Triple(
            crestX + (spot.x - crestX) * t,
            crestY + (spot.y - crestY) * t,
            0.95f + 0.35f * exp(-(sepT * sepT) / 484f)
        )
    }

    var hotX = crestX
    var hotY = crestY
    var nearestX = crestX
    var nearestY = crestY
    var activeSpotFound = false
    val visiblePoints = ArrayList<WheelBlob>(3)

    slots.forEachIndexed { idx, _ ->
        val thetaDeg = (idx.toFloat() / slots.size.coerceAtLeast(1)) * 360f + angle
        val theta = thetaDeg * PI.toFloat() / 180f
        val rSlot = g.radiusForDeg(thetaDeg)
        val wx = sin(timeSec * 1.25f + idx * 1.7f) * 1.0f
        val wy = cos(timeSec * 1.05f + idx * 2.1f) * 1.0f

        var bx = g.pivotX + cos(theta) * rSlot + wx
        var by = g.pivotY + sin(theta) * rSlot + wy
        var orbScale = 1f
        if (show3.contains(idx)) {
            val flow = trioFlowFor(idx)
            orbScale = flow.third
            if (idx != nearestIdx) {
                bx = flow.first + wx
                by = flow.second + wy
            }
        }

        val inWindow = bx >= -14f && bx <= g.width + 14f && by >= 4f && by <= g.height + 16f
        val visible = show3.contains(idx) && inWindow
        spots.add(IconSpot(bx, by, visible, orbScale))

        if (show3.contains(idx) && inWindow) {
            val isNearest = idx == nearestIdx
            val crestWeight = if (isNearest) max(0f, 1f - abs(nearestDist) / 18f) else 0f
            val cool = if (isNearest) {
                0f
            } else {
                val dSign = wrapAngleDeg(thetaDeg - g.crestDeg)
                val towardQueue = if (isLeft) dSign < 0f else dSign > 0f
                if (towardQueue) 1f else 0.55f
            }
            blobs.add(
                WheelBlob(
                    x = bx,
                    y = by,
                    sigma = (11.5f + crestWeight * 8f) * orbScale,
                    weight = 0.80f + crestWeight * 0.18f,
                    cool = cool
                )
            )
            if (visible) {
                visiblePoints.add(WheelBlob(bx, by, 0f, 0f, cool))
            }
            if (isNearest) {
                nearestX = crestX * 0.25f + bx * 0.75f
                nearestY = crestY * 0.25f + by * 0.75f
            }
            if (idx == activeIdx) {
                hotX = bx
                hotY = by
                activeSpotFound = true
            }
        }
    }

    if (!activeSpotFound || (dragging && moved)) {
        hotX = nearestX
        hotY = nearestY
    }

    // Viscous tendril bridges, exactly as the web wheel adds them. With the
    // 33-blob reservoir these normally do not fit under MAX_BLOBS, but keeping
    // the same guards means the native field cannot drift from the web field.
    val speedNorm = min(1f, abs(velocity) / 6.0f)
    val trailShiftRad = -velocity * 0.032f
    for (i in visiblePoints.indices) {
        for (j in i + 1 until visiblePoints.size) {
            val a = visiblePoints[i]
            val b = visiblePoints[j]
            val distAB = hypot(b.x - a.x, b.y - a.y)
            if (distAB < 72f && blobs.size < MAX_BLOBS - 3) {
                val mx = (a.x + b.x) * 0.5f + sin(timeSec * 1.8f + (i + j).toFloat()) * 1.1f
                val my = (a.y + b.y) * 0.5f + cos(timeSec * 1.5f + (i + j).toFloat()) * 1.1f
                blobs.add(
                    WheelBlob(
                        x = mx,
                        y = my,
                        sigma = 11.4f + speedNorm * 3.4f,
                        weight = 0.58f + speedNorm * 0.24f,
                        cool = (a.cool + b.cool) / 2f
                    )
                )
            }
        }
    }

    if (blobs.size < MAX_BLOBS - 2) {
        blobs.add(
            WheelBlob(
                x = anchorX * 0.46f + hotX * 0.54f + trailShiftRad * 16f,
                y = anchorY * 0.46f + hotY * 0.54f,
                sigma = 14.5f + speedNorm * 2.4f,
                weight = 0.74f,
                cool = 0f
            )
        )
    }

    if (blobs.size < MAX_BLOBS) {
        val satAngle = (
            g.crestDeg + (if (isLeft) 28f else -28f) + sin(timeSec * 0.85f) * 10f
            ) * PI.toFloat() / 180f
        val satRadius = g.radiusForDeg(satAngle) - 26f
        blobs.add(
            WheelBlob(
                x = g.pivotX + cos(satAngle) * satRadius,
                y = g.pivotY + sin(satAngle) * satRadius,
                sigma = 8.8f,
                weight = 0.60f,
                cool = 0.55f
            )
        )
    }

    // Guaranteed thermal retention, per-frame 0.24 heat easing.
    val hasAnyActive = activeIdx >= 0
    val lockProximity = max(0f, 1f - abs(nearestDist) / 16f)
    val targetHeat = when {
        hasAnyActive -> 1f
        dragging && moved -> 0.58f + 0.34f * lockProximity
        else -> 0f
    }
    val nextHeat = heatLevel + (targetHeat - heatLevel) * heatFactor

    return WheelFrame(
        blobs = blobs.take(MAX_BLOBS),
        spots = spots,
        hotX = hotX,
        hotY = hotY,
        hotRadius = 33f,
        heatOn = nextHeat,
        time = timeSec,
        exclusions = exclusions
    )
}

/** Pack the frame exactly as the web uploads uniforms (34 slots, zero padded). */
private fun WheelFrame.toGlState(
    palette: WheelPalette,
    exclusions: List<WheelExclusion>,
    interactive: Boolean
): WheelGlState {
    val blobData = FloatArray(MAX_BLOBS * 4)
    val coolData = FloatArray(MAX_BLOBS)
    val count = min(blobs.size, MAX_BLOBS)
    for (i in 0 until count) {
        val b = blobs[i]
        blobData[i * 4] = b.x
        blobData[i * 4 + 1] = b.y
        blobData[i * 4 + 2] = b.sigma
        blobData[i * 4 + 3] = b.weight
        coolData[i] = b.cool
    }
    val excl = FloatArray(8)
    exclusions.getOrNull(0)?.let {
        excl[0] = it.cx
        excl[1] = it.cy
        excl[2] = it.hx
        excl[3] = it.hy
    }
    exclusions.getOrNull(1)?.let {
        excl[4] = it.cx
        excl[5] = it.cy
        excl[6] = it.hx
        excl[7] = it.hy
    }
    return WheelGlState(
        blobData = blobData,
        coolData = coolData,
        count = count,
        hotX = hotX,
        hotY = hotY,
        hotRadius = hotRadius,
        heatOn = heatOn,
        time = time,
        heat = palette == WheelPalette.THERMAL,
        excl = excl,
        interactive = interactive
    )
}

/**
 * Corner Thermal Gooey Wheels, ported from the web component:
 * - Left ASSETS wheel: Shapes, Kits, Images, Icons, Plug-ins.
 * - Right TOOLS wheel: Select, Pen, Text, Color Picker.
 * - Three visible orbs, endless 12-slot rotation, magnetic crest, drag to spin.
 */
@Composable
fun CornerThermalWheelsOverlay(
    activeLeftAsset: LeftWheelAsset,
    activeTool: ToolId,
    themeDark: Boolean,
    palette: WheelPalette = WheelPalette.GOO,
    isDrawerOpen: Boolean,
    collapsed: Boolean = true,
    expandedSide: String? = null,
    paused: Boolean = false,
    hideCompact: Boolean = false,
    onExpand: (String) -> Unit = {},
    onCollapse: () -> Unit = {},
    magneticDock: Boolean = true,
    flingInertia: Boolean = true,
    fadeUnused: Boolean = true,
    showIcons: Boolean = true,
    wheelSize: Float = 1f,
    cornerDistance: Float = 4f,
    onLeftAssetTap: (LeftWheelAsset, Boolean) -> Unit,
    onRightToolTap: (Int) -> Unit,
    onRightToolDoubleTap: (Int) -> Unit,
    onRightToolSnap: (Int) -> Unit = onRightToolTap,
    wheelClockOverrideMs: Long? = null,
    modifier: Modifier = Modifier
) {
    val haptic = rememberGatedHaptic()
    val leftItems = remember {
        listOf(
            WheelItemUi("shapes", "Shapes", IconShapes, asset = LeftWheelAsset.SHAPES),
            WheelItemUi("kits", "Kits", IconGrid, asset = LeftWheelAsset.KITS),
            WheelItemUi("images", "Images", IconImage, asset = LeftWheelAsset.IMAGES),
            WheelItemUi("icons", "Icons", IconSticker, asset = LeftWheelAsset.ICONS),
            WheelItemUi("figma", "Plug-ins", IconFileCode, asset = LeftWheelAsset.FIGMA)
        )
    }
    val rightItems = remember(activeTool) {
        listOf(
            WheelItemUi(
                "select",
                if (activeTool == ToolId.DIRECT_SELECT) "Direct Select" else "Select",
                if (activeTool == ToolId.DIRECT_SELECT) IconMousePointer2 else IconMousePointer,
                toolIndex = 0
            ),
            WheelItemUi("pen", "Pen Tool", IconPenTool, toolIndex = 1),
            WheelItemUi("text", "Text", IconType, toolIndex = 2),
            WheelItemUi("eyedropper", "Color Picker", IconPipette, toolIndex = 3)
        )
    }

    val leftActiveIndex = leftItems.indexOfFirst { it.asset == activeLeftAsset }
    val rightActiveIndex = when (activeTool) {
        ToolId.SELECT, ToolId.DIRECT_SELECT -> 0
        ToolId.PEN, ToolId.CURVATURE_PEN -> 1
        ToolId.TEXT -> 2
        ToolId.EYEDROPPER -> 3
        else -> -1
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenW = maxWidth.value
        val screenH = maxHeight.value
        // Web wheel keep-out measured from the live undo/redo buttons at
        // 393 x 852: 40 x 40 buttons at screen centers 168.8 / 224.8 dp, 23.2 dp
        // above the bottom, each half extent 27 dp (20 + 7 margin).
        val relY = WHEEL_HEIGHT_DP - 24f
        val undoX = screenW / 2f - 27.7f
        val redoX = screenW / 2f + 28.3f
        val leftExclusions = listOf(
            WheelExclusion(undoX, relY, 27f, 27f),
            WheelExclusion(redoX, relY, 27f, 27f)
        )
        val rightOrigin = screenW - WHEEL_WIDTH_DP
        val rightExclusions = leftExclusions.map { it.copy(cx = it.cx - rightOrigin) }
        val showCompact = !paused && collapsed && !hideCompact
        val wantsLeft = expandedSide == null || expandedSide == "left"
        val wantsRight = expandedSide == null || expandedSide == "right"

        AnimatedVisibility(
            visible = showCompact,
            enter = fadeIn(tween(160)) + scaleIn(
                animationSpec = tween(160),
                initialScale = 0.94f,
                transformOrigin = TransformOrigin(0f, 1f)
            ),
            exit = fadeOut(tween(120)) + scaleOut(
                animationSpec = tween(120),
                targetScale = 0.94f,
                transformOrigin = TransformOrigin(0f, 1f)
            ),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 12.dp, bottom = 72.dp)
        ) {
            CompactCornerButton(
                side = "left",
                label = "Add",
                description = "Open assets",
                themeDark = themeDark
            ) { onExpand("left") }
        }

        AnimatedVisibility(
            visible = showCompact,
            enter = fadeIn(tween(160)) + scaleIn(
                animationSpec = tween(160),
                initialScale = 0.94f,
                transformOrigin = TransformOrigin(1f, 1f)
            ),
            exit = fadeOut(tween(120)) + scaleOut(
                animationSpec = tween(120),
                targetScale = 0.94f,
                transformOrigin = TransformOrigin(1f, 1f)
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 12.dp, bottom = 72.dp)
        ) {
            CompactCornerButton(
                side = "right",
                label = "Tools",
                description = "Open tools",
                themeDark = themeDark
            ) { onExpand("right") }
        }

        AnimatedVisibility(
            visible = !paused && !collapsed && wantsLeft,
            enter = fadeIn(tween(160)) + scaleIn(
                animationSpec = tween(160),
                initialScale = 0.94f,
                transformOrigin = TransformOrigin(0f, 1f)
            ),
            exit = fadeOut(tween(120)) + scaleOut(
                animationSpec = tween(120),
                targetScale = 0.94f,
                transformOrigin = TransformOrigin(0f, 1f)
            ),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (cornerDistance - 4f).dp)
        ) {
            WebCornerWheel(
                isLeft = true,
                caption = "ASSETS",
                items = leftItems,
                activeIndex = leftActiveIndex,
                themeDark = themeDark,
                palette = palette,
                enableDoubleTap = false,
                testTagPrefix = "left_wheel",
                exclusions = leftExclusions,
                paused = paused,
                magneticDock = magneticDock,
                flingInertia = flingInertia,
                fadeUnused = fadeUnused,
                showIcons = showIcons,
                wheelSize = wheelSize,
                clockOverrideMs = wheelClockOverrideMs,
                onSelect = { idx, _ ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    leftItems[idx].asset?.let { onLeftAssetTap(it, true) }
                    onCollapse()
                },
                onDoubleTap = { onCollapse() },
                onSnap = { idx ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    leftItems[idx].asset?.let { onLeftAssetTap(it, false) }
                },
                modifier = Modifier.semantics { stateDescription = "Expanded" }
            )
        }

        AnimatedVisibility(
            visible = !paused && !collapsed && wantsRight,
            enter = fadeIn(tween(160)) + scaleIn(
                animationSpec = tween(160),
                initialScale = 0.94f,
                transformOrigin = TransformOrigin(1f, 1f)
            ),
            exit = fadeOut(tween(120)) + scaleOut(
                animationSpec = tween(120),
                targetScale = 0.94f,
                transformOrigin = TransformOrigin(1f, 1f)
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = -(cornerDistance - 4f).dp)
        ) {
            WebCornerWheel(
                isLeft = false,
                caption = "TOOLS",
                items = rightItems,
                activeIndex = rightActiveIndex,
                themeDark = themeDark,
                palette = palette,
                enableDoubleTap = true,
                testTagPrefix = "right_wheel",
                exclusions = rightExclusions,
                paused = paused,
                magneticDock = magneticDock,
                flingInertia = flingInertia,
                fadeUnused = fadeUnused,
                showIcons = showIcons,
                wheelSize = wheelSize,
                clockOverrideMs = wheelClockOverrideMs,
                onSelect = { idx, _ ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRightToolTap(idx)
                    onCollapse()
                },
                onDoubleTap = { idx ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onRightToolDoubleTap(idx)
                    onCollapse()
                },
                onSnap = { idx ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRightToolSnap(idx)
                },
                modifier = Modifier.semantics { stateDescription = "Expanded" }
            )
        }
    }
}

@Composable
private fun CompactCornerButton(
    side: String,
    label: String,
    description: String,
    themeDark: Boolean,
    onClick: () -> Unit
) {
    val isLeft = side == "left"
    val bg = if (themeDark) Color(0xE6212125) else Color(0xE6FFFFFF)
    val line = if (themeDark) Color(0x33FFFFFF) else Color(0x1F000000)
    val ink = if (themeDark) Color(0xFFF1F1F2) else Color(0xFF141414)
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 76.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, line, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = description
                stateDescription = "Collapsed"
            }
            .testTag(if (isLeft) "corner_add_button" else "corner_tools_button")
            .padding(start = 10.dp, end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isLeft) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(15.dp)
            )
        } else {
            Icon(
                imageVector = IconMousePointer2.normal,
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(15.dp)
            )
        }
        ToolWordCanvas(
            word = label,
            themeDark = themeDark,
            width = if (isLeft) 30.dp else 44.dp,
            height = 22.dp,
            fontSize = 13.sp,
            fontWeight = 700,
            radius = 22.dp,
            testTagValue = if (isLeft) "corner_add_word" else "corner_tools_word"
        )
    }
}

@Composable
private fun WebCornerWheel(
    isLeft: Boolean,
    caption: String,
    items: List<WheelItemUi>,
    activeIndex: Int,
    themeDark: Boolean,
    palette: WheelPalette,
    enableDoubleTap: Boolean,
    testTagPrefix: String,
    exclusions: List<WheelExclusion>,
    paused: Boolean = false,
    magneticDock: Boolean = true,
    flingInertia: Boolean = true,
    fadeUnused: Boolean = true,
    showIcons: Boolean = true,
    wheelSize: Float = 1f,
    clockOverrideMs: Long?,
    onSelect: (Int, Boolean) -> Unit,
    onDoubleTap: (Int) -> Unit,
    onSnap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val slots = remember(items) {
        if (items.isNotEmpty() && items.size <= 5) items + items + items else items
    }
    val activeId = items.getOrNull(activeIndex)?.id
    val itemCount = items.size.coerceAtLeast(1)
    val crest = if (isLeft) -50f else -130f
    val motion = remember {
        WheelMotion().apply {
            angle = initialAngle(slots, activeId, isLeft)
            heatLevel = if (activeId != null && slots.any { it.id == activeId }) 1f else 0f
        }
    }
    val initialFrame = remember {
        computeFrame(
            slots, activeId, motion.angle, isLeft, exclusions,
            timeSec = 0f, velocity = 0f, dragging = false, moved = false,
            heatLevel = motion.heatLevel, heatFactor = 0.24f
        )
    }
    var frame by remember { mutableStateOf(initialFrame) }
    val density = LocalDensity.current

    val currentSlots by rememberUpdatedState(slots)
    val currentActiveId by rememberUpdatedState(activeId)
    val currentExclusions by rememberUpdatedState(exclusions)
    val currentClock by rememberUpdatedState(clockOverrideMs)
    val currentOnSnap by rememberUpdatedState(onSnap)
    val currentMagneticDock by rememberUpdatedState(magneticDock)
    val currentFlingInertia by rememberUpdatedState(flingInertia)
    var isSoftwareGl by remember { mutableStateOf(false) }
    var isInteractive by remember { mutableStateOf(false) }

    LaunchedEffect(activeId, slots, palette, exclusions) {
        motion.needsFrameEmit = true
        val idx = nearestMatchingSlotIndex(slots, activeId, motion.angle, isLeft)
        if (idx >= 0) {
            motion.lastLockedItemId = slots[idx].id
            val desired = desiredAngle(slots, idx, isLeft)
            val diff = wrapAngleDeg(desired - motion.angle)
            if (!motion.dragging && abs(diff) > 1f) {
                motion.snapTarget = motion.angle + diff
            }
        }
    }

    // Web render loop, ported 1:1: snapTarget pull 0.28/frame, fling decay
    // 0.85/frame above 0.08 deg/frame, magnetic pull 0.26/frame below 2.4,
    // slot lock inside 0.18 deg, and per-frame heat easing. Steps run at web's
    // 60 hz rAF cadence from real elapsed time, so slow frames (software GL)
    // catch up instead of stretching the fling/snap timings.
    LaunchedEffect(isLeft, paused) {
        // A full-screen studio sheet hides the wheels; stop stepping the loop
        // so the software-GL emulator is not busy recomposing behind the sheet.
        if (paused) return@LaunchedEffect
        // A fixed proof clock draws one static frame and stops: proof captures
        // must not keep the software-GL emulator busy recomposing forever.
        if (clockOverrideMs != null) {
            val t = clockOverrideMs * 0.001f
            motion.heatLevel = if (activeId != null && slots.any { it.id == activeId }) 1f else 0f
            frame = computeFrame(
                slots, activeId, motion.angle, isLeft, exclusions,
                timeSec = t, velocity = 0f, dragging = false, moved = false,
                heatLevel = motion.heatLevel, heatFactor = 0f
            )
            return@LaunchedEffect
        }
        val stepMs = 1000f / 60f
        var startNanos: Long? = null
        var lastNanos = 0L
        var lastEmitNanos = 0L
        var accumMs = 0f
        while (isActive) {
            val frameNanos = withFrameNanos { it }
            if (startNanos == null) {
                startNanos = frameNanos
                lastNanos = frameNanos
            }
            val elapsedMs = (frameNanos - startNanos) / 1_000_000.0
            val nowMs = currentClock?.toDouble() ?: elapsedMs
            val timeSec = (nowMs * 0.001).toFloat()
            val list = currentSlots
            val dtMs = ((frameNanos - lastNanos) / 1_000_000.0).coerceIn(0.0, 100.0).toFloat()
            lastNanos = frameNanos
            accumMs += dtMs
            var steps = 0
            while (accumMs >= stepMs && steps < 6) {
                accumMs -= stepMs
                steps++
                if (!motion.dragging) {
                    val snap = motion.snapTarget
                    if (snap != null) {
                        val diff = snap - motion.angle
                        if (abs(diff) < 0.2f) {
                            motion.angle = snap
                            motion.snapTarget = null
                        } else {
                            motion.angle += diff * 0.28f
                        }
                        motion.velocity = 0f
                    } else {
                        if (currentFlingInertia && abs(motion.velocity) > 0.08f) {
                            motion.angle += motion.velocity
                            motion.velocity *= 0.85f
                        } else {
                            motion.velocity = 0f
                        }
                        if (currentMagneticDock && abs(motion.velocity) < 2.4f) {
                            var bestDiff = 999f
                            var bestIdx = 0
                            list.forEachIndexed { idx, _ ->
                                val thetaDeg = (idx.toFloat() / list.size.coerceAtLeast(1)) * 360f + motion.angle
                                val d = wrapAngleDeg(crest - thetaDeg)
                                if (abs(d) < abs(bestDiff)) {
                                    bestDiff = d
                                    bestIdx = idx
                                }
                            }
                            if (abs(bestDiff) > 0.18f) {
                                motion.angle += bestDiff * 0.26f
                            } else {
                                motion.angle += bestDiff
                            }
                            if (abs(bestDiff) < 2.4f && motion.wasDragged) {
                                val lockedItem = list.getOrNull(bestIdx)
                                if (lockedItem != null && motion.lastLockedItemId != lockedItem.id) {
                                    motion.lastLockedItemId = lockedItem.id
                                    motion.wasDragged = false
                                    currentOnSnap(bestIdx % itemCount)
                                }
                            }
                        }
                    }
                }
            }
            val interactive = motion.dragging || motion.snapTarget != null || abs(motion.velocity) > 0.08f
            if (isInteractive != interactive) isInteractive = interactive
            val needsEmit = motion.needsFrameEmit
            val minEmitNs = when {
                interactive -> 0L
                isSoftwareGl -> 1_000_000_000L
                else -> 66_000_000L
            }
            if (!interactive && !needsEmit && lastEmitNanos != 0L && (frameNanos - lastEmitNanos) < minEmitNs) {
                continue
            }
            if (!interactive && !needsEmit && isSoftwareGl && lastEmitNanos != 0L) {
                continue
            }
            motion.needsFrameEmit = false
            lastEmitNanos = frameNanos
            // N applications of the web's 0.24 heat easing = 1 - 0.76^N.
            val heatFactor = if (steps > 0) 1f - 0.76f.pow(steps) else 0f
            val f = computeFrame(
                list, currentActiveId, motion.angle, isLeft, currentExclusions,
                timeSec, motion.velocity, motion.dragging, motion.moved,
                motion.heatLevel, heatFactor
            )
            motion.heatLevel = f.heatOn
            frame = f
        }
    }

    var glUnavailable by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .width(WHEEL_WIDTH_DP.dp)
            .height(WHEEL_HEIGHT_DP.dp)
            .graphicsLayer {
                scaleX = wheelSize
                scaleY = wheelSize
                transformOrigin = if (isLeft) TransformOrigin(0f, 1f) else TransformOrigin(1f, 1f)
            }
            // Spin-drag handler lives on the parent container in PointerEventPass.Initial
            // so dragging directly on an orb icon rotates the wheel smoothly, while taps
            // below the 8dp slop pass straight through to each orb's tap/double-tap handler.
            .pointerInput(isLeft) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    val d = density.density
                    val downDp = Offset(down.position.x / d, down.position.y / d)
                    motion.dragging = true
                    motion.moved = false
                    motion.wasDragged = false
                    motion.snapTarget = null
                    motion.velocity = 0f
                    motion.lastAngle = pointerAngle(downDp, isLeft)
                    motion.lastTimeMs = System.nanoTime() / 1_000_000L
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            val up = change.changedToUpIgnoreConsumed()
                            if (up) {
                                if (motion.moved) {
                                    change.consume()
                                }
                                break
                            }
                            val posDp = Offset(change.position.x / d, change.position.y / d)
                            if (!motion.moved) {
                                if ((posDp - downDp).getDistance() < 8f) continue
                                motion.moved = true
                                motion.wasDragged = true
                                motion.lastLockedItemId = null
                                motion.needsFrameEmit = true
                                motion.lastAngle = pointerAngle(posDp, isLeft)
                                motion.lastTimeMs = System.nanoTime() / 1_000_000L
                                change.consume()
                                continue
                            }
                            change.consume()
                            val next = pointerAngle(posDp, isLeft)
                            var delta = next - motion.lastAngle
                            if (delta > 180f) delta -= 360f
                            if (delta < -180f) delta += 360f
                            val now = System.nanoTime() / 1_000_000L
                            val dt = max(8L, now - motion.lastTimeMs)
                            motion.velocity = (delta / dt) * 16f
                            motion.lastAngle = next
                            motion.lastTimeMs = now
                            motion.angle += delta
                            motion.needsFrameEmit = true
                        }
                    } finally {
                        motion.dragging = false
                        motion.needsFrameEmit = true
                    }
                }
            }
    ) {
        val shownFrame = frame
        if (glUnavailable) {
            if (palette == WheelPalette.GOO) {
                val resId = when {
                    isLeft && themeDark -> R.drawable.wheel_left_goo_dark
                    isLeft -> R.drawable.wheel_left_goo_light
                    themeDark -> R.drawable.wheel_right_goo_dark
                    else -> R.drawable.wheel_right_goo_light
                }
                Image(
                    painter = painterResource(resId),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val corner = if (isLeft) Offset(0f, size.height) else Offset(size.width, size.height)
                val baseRadius = (size.maxDimension * 0.72f).coerceAtLeast(1f)
                val gooCore = if (themeDark) Color(0xFFB388EB) else Color(0xFFCFA8F0)
                val gooMid = if (themeDark) Color(0xFF7B5EA7) else Color(0xFFE7CCF7)
                val gooEdge = if (themeDark) Color(0xFF3E2A5E) else Color(0xFFF3E6FC)

                if (palette == WheelPalette.THERMAL) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xAA273473),
                                Color(0x553DBCAA),
                                Color.Transparent
                            ),
                            center = corner,
                            radius = baseRadius * 1.18f
                        ),
                        radius = baseRadius * 1.18f,
                        center = corner
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFF5A4F),
                                Color(0xFFFB934E),
                                Color(0xFF3DBCAA),
                                Color(0xFF273473),
                                Color.Transparent
                            ),
                            center = corner,
                            radius = baseRadius * 0.98f
                        ),
                        radius = baseRadius * 0.98f,
                        center = corner
                    )
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                gooCore.copy(alpha = if (themeDark) 0.34f else 0.28f),
                                gooMid.copy(alpha = if (themeDark) 0.16f else 0.14f),
                                Color.Transparent
                            ),
                            center = corner,
                            radius = baseRadius * 1.05f
                        ),
                        radius = baseRadius * 1.05f,
                        center = corner
                    )
                }

                val scaleX = if (WHEEL_WIDTH_DP > 0f) size.width / WHEEL_WIDTH_DP else 1f
                val scaleY = if (WHEEL_HEIGHT_DP > 0f) size.height / WHEEL_HEIGHT_DP else 1f
                shownFrame.spots.forEachIndexed { idx, spot ->
                    if (!spot.visible) return@forEachIndexed
                    val isSpotActive = slots.getOrNull(idx)?.id == activeId
                    val lobeCenter = Offset(spot.x * scaleX, spot.y * scaleY)
                    val lobeRadius = (if (isSpotActive) 34f else 24f) * ((scaleX + scaleY) * 0.5f)
                    if (lobeRadius <= 1f) return@forEachIndexed
                    val lobeColors = if (palette == WheelPalette.THERMAL) {
                        if (isSpotActive) {
                            listOf(Color(0x99FFE0B2), Color(0x55FF6B57), Color.Transparent)
                        } else {
                            listOf(Color(0x553DBCAA), Color(0x22273473), Color.Transparent)
                        }
                    } else {
                        if (isSpotActive) {
                            listOf(
                                (if (themeDark) Color(0xAAFFFFFF) else Color(0xAAFFF5FF)),
                                gooCore.copy(alpha = if (themeDark) 0.42f else 0.30f),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                gooEdge.copy(alpha = if (themeDark) 0.28f else 0.24f),
                                gooMid.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        }
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = lobeColors,
                            center = lobeCenter,
                            radius = lobeRadius
                        ),
                        radius = lobeRadius,
                        center = lobeCenter
                    )
                }
            }
        } else {
            val glState = remember(shownFrame, palette, currentExclusions, isInteractive) {
                shownFrame.toGlState(palette, currentExclusions, isInteractive)
            }
            AndroidView(
                factory = { ctx ->
                    WheelGlTextureView(
                        context = ctx,
                        onGlFailure = { glUnavailable = true },
                        onRendererDetected = { software -> isSoftwareGl = software }
                    )
                },
                update = { view -> view.submit(glState) },
                modifier = Modifier.fillMaxSize()
            )
        }

        Text(
            text = caption,
            fontFamily = Mono,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.4.sp,
            color = wheelCaptionColor(themeDark),
            modifier = Modifier
                .align(if (isLeft) Alignment.BottomStart else Alignment.BottomEnd)
                .padding(
                    start = if (isLeft) 10.dp else 0.dp,
                    end = if (isLeft) 0.dp else 10.dp,
                    // Web caption box sits 128 px above the corner; its line
                    // box carries the glyph about 5 dp higher than Compose's
                    // tighter text metrics, so the native baseline lands here.
                    bottom = 122.5.dp
                )
        )

        slots.forEachIndexed { idx, item ->
            val spot = frame.spots.getOrNull(idx) ?: return@forEachIndexed
            if (!spot.visible) return@forEachIndexed
            val active = item.id == activeId
            val cx = spot.x.coerceIn(22f, WHEEL_WIDTH_DP - 22f)
            val cy = spot.y.coerceIn(22f, WHEEL_HEIGHT_DP - 22f)
            Box(
                modifier = Modifier
                    // Layer translation instead of relayout: the blurred icon
                    // shadows stay cached while the orb wobbles/rotates.
                    .graphicsLayer {
                        translationX = (cx - 22f).dp.toPx()
                        translationY = (cy - 22f).dp.toPx()
                    }
                    .size(44.dp)
                    .pointerInput(item.id, active, enableDoubleTap) {
                        detectTapGestures(
                            onTap = {
                                motion.lastLockedItemId = item.id
                                val diff = wrapAngleDeg(desiredAngle(slots, idx, isLeft) - motion.angle)
                                if (abs(diff) > 1f) motion.snapTarget = motion.angle + diff
                                onSelect(idx % itemCount, active)
                            },
                            onDoubleTap = if (enableDoubleTap) {
                                { onDoubleTap(idx % itemCount) }
                            } else {
                                null
                            }
                        )
                    }
                    .semantics { contentDescription = item.label }
                    .testTag("${testTagPrefix}_orb_${item.id}"),
                contentAlignment = Alignment.Center
            ) {
                // Web scales each icon by its orb scale (1.30 at the crest)
                // with a CSS transform on the glyph span, switches stroke
                // 2.1 -> 2.5 when active, and adds a drop shadow: 0 1px 4px
                // black/75 active, 0 1px 2px black/65 idle. Kept as a layer
                // scale so the size never relayouts during rotation.
                val iconSize = (if (active) 19f else 16f).dp
                val vector = if (active) item.icon.active else item.icon.normal
                if (showIcons) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.graphicsLayer {
                            scaleX = spot.scale
                            scaleY = spot.scale
                            transformOrigin = TransformOrigin.Center
                        }
                    ) {
                        Icon(
                            imageVector = vector,
                            contentDescription = null,
                            // CSS drop-shadow uses the source alpha too: the idle
                            // icon is 60% opaque, so its shadow is 0.60 * 0.65.
                            tint = Color.Black.copy(alpha = if (active) 0.75f else if (fadeUnused) 0.39f else 0.65f),
                            modifier = Modifier
                                .offset(y = 1.dp)
                                .size(iconSize)
                                .blur(
                                    radius = if (active) 4.dp else 2.dp,
                                    edgeTreatment = BlurredEdgeTreatment.Unbounded
                                )
                        )
                        Icon(
                            imageVector = vector,
                            contentDescription = null,
                            tint = if (active) Color.White else Color(0xFFECEEF4).copy(alpha = if (fadeUnused) 0.60f else 1f),
                            modifier = Modifier.size(iconSize)
                        )
                    }
                }
            }
        }
    }
}

private fun pointerAngle(offset: Offset, isLeft: Boolean): Float {
    val pivotX = if (isLeft) CORNER_DISTANCE_DP else WHEEL_WIDTH_DP - CORNER_DISTANCE_DP
    val pivotY = WHEEL_HEIGHT_DP - CORNER_DISTANCE_DP
    return atan2(offset.y - pivotY, offset.x - pivotX) * 180f / PI.toFloat()
}
