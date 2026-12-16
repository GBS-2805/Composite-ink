package com.example.inkstudio.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.WheelPalette
import com.example.inkstudio.model.LeftWheelAsset
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.theme.Mono
import kotlinx.coroutines.Dispatchers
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
private const val MAX_BLOBS = 34
private const val WHEEL_WIDTH_DP = 172f
private const val WHEEL_HEIGHT_DP = 210f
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
    val exclusions: List<WheelExclusion>
)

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
    exclusions: List<WheelExclusion>
): WheelFrame {
    val g = WheelGeometry(isLeft = isLeft)
    val blobs = ArrayList<WheelBlob>(40)
    val spots = ArrayList<IconSpot>(slots.size)

    WHEEL_SILHOUETTE.forEach { b ->
        blobs.add(
            WheelBlob(
                x = (if (isLeft) b[0] else g.width - b[0]),
                y = g.height - b[1],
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

        var bx = g.pivotX + cos(theta) * rSlot
        var by = g.pivotY + sin(theta) * rSlot
        var orbScale = 1f
        if (show3.contains(idx)) {
            val flow = trioFlowFor(idx)
            orbScale = flow.third
            if (idx != nearestIdx) {
                bx = flow.first
                by = flow.second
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

    if (!activeSpotFound) {
        hotX = nearestX
        hotY = nearestY
    }

    // Viscous tendril bridges, exactly as the web wheel adds them. With the
    // 33-blob reservoir these normally do not fit under MAX_BLOBS, but keeping
    // the same guards means the native field cannot drift from the web field.
    for (i in visiblePoints.indices) {
        for (j in i + 1 until visiblePoints.size) {
            val a = visiblePoints[i]
            val b = visiblePoints[j]
            val distAB = hypot(b.x - a.x, b.y - a.y)
            if (distAB < 72f && blobs.size < MAX_BLOBS - 3) {
                blobs.add(
                    WheelBlob(
                        x = (a.x + b.x) * 0.5f,
                        y = (a.y + b.y) * 0.5f,
                        sigma = 11.4f,
                        weight = 0.58f,
                        cool = (a.cool + b.cool) / 2f
                    )
                )
            }
        }
    }

    if (blobs.size < MAX_BLOBS - 2) {
        val anchorX = if (isLeft) 20f else g.width - 20f
        val anchorY = g.height - 5f
        blobs.add(
            WheelBlob(
                x = anchorX * 0.46f + hotX * 0.54f,
                y = anchorY * 0.46f + hotY * 0.54f,
                sigma = 14.5f,
                weight = 0.74f,
                cool = 0f
            )
        )
    }

    if (blobs.size < MAX_BLOBS) {
        val satAngle = (
            g.crestDeg + (if (isLeft) 28f else -28f)
            ) * PI.toFloat() / 180f
        blobs.add(
            WheelBlob(
                x = g.pivotX + cos(satAngle) * (g.radiusForDeg(satAngle * 180f / PI.toFloat()) - 26f),
                y = g.pivotY + sin(satAngle) * (g.radiusForDeg(satAngle * 180f / PI.toFloat()) - 26f),
                sigma = 8.8f,
                weight = 0.60f,
                cool = 0.55f
            )
        )
    }

    return WheelFrame(
        blobs = blobs.take(MAX_BLOBS),
        spots = spots,
        hotX = hotX,
        hotY = hotY,
        hotRadius = 33f,
        heatOn = if (activeIdx >= 0) 1f else 0f,
        exclusions = exclusions
    )
}

private fun renderWheelBitmap(
    frame: WheelFrame,
    widthPx: Int,
    heightPx: Int,
    palette: WheelPalette
): ImageBitmap {
    // The web shader runs on WebGL; its CPU fallback rasterises at roughly
    // width/1.9 x height/2.6. Native uses a slightly denser raster so the
    // silhouette edge stays soft without turning into a visible staircase.
    val pw = max(60, (widthPx / 1.6f).roundToInt())
    val ph = max(46, (heightPx / 2.0f).roundToInt())
    // Blob coordinates are in the web wheel's 172 x 210 dp space, not pixels.
    val sx = WHEEL_WIDTH_DP / pw
    val sy = WHEEL_HEIGHT_DP / ph
    val pixels = IntArray(pw * ph)
    val edge = 0.40f
    val heat = palette == WheelPalette.THERMAL
    val fw = if (heat) 0.042f else 0.085f
    val blobs = frame.blobs

    for (py in 0 until ph) {
        val y = (py + 0.5f) * sy
        for (px in 0 until pw) {
            val x = (px + 0.5f) * sx
            var field = 0f
            var coolAcc = 0f
            for (b in blobs) {
                val dx = x - b.x
                val dy = y - b.y
                val g = b.weight * exp(-(dx * dx + dy * dy) / (2f * b.sigma * b.sigma))
                field += g
                coolAcc += b.cool * g
            }
            // The web wheel carves itself around the undo/redo controls.
            for (e in frame.exclusions) {
                val qx = abs(x - e.cx) - e.hx
                val qy = abs(y - e.cy) - e.hy
                val dx = max(qx, 0f)
                val dy = max(qy, 0f)
                val d = hypot(dx, dy) + min(max(qx, qy), 0f)
                field -= 1.4f * exp(-max(d, 0f) / 7f)
            }

            val aNorm = ((field - (edge - fw)) / (fw * 2f)).coerceIn(0f, 1f)
            val alpha = aNorm * aNorm * (3f - 2f * aNorm)
            if (alpha <= 0.004f) continue

            val dxH = x - frame.hotX
            val dyH = y - frame.hotY
            val distH = hypot(dxH, dyH)
            val col: FloatArray
            if (heat) {
                val rCore = max(12f, frame.hotRadius * 0.35f)
                val coreFall = exp(-(distH * distH) / (2f * rCore * rCore))
                val r = max(90f, frame.hotRadius * 4.2f)
                val radial = (1f - distH / r).coerceIn(0f, 1f)
                val reveal = (radial + 0.26f * coreFall * frame.heatOn * frame.heatOn)
                    .coerceIn(0f, 1f)
                val t = (1f - reveal).pow(0.90f)
                val ramp = thermalRamp(t)
                // Riso grain from the web shader, frozen at t = 0 for a still frame.
                val gn = (sin(x * 12.9898f + y * 78.233f) * 43758.5453f).let { it - floor(it) }
                val mut = (0.85f + 0.15f * frame.heatOn) * (0.94f + 0.12f * gn)
                col = floatArrayOf(ramp[0] * mut, ramp[1] * mut, ramp[2] * mut)
            } else {
                val disc = exp(-(distH * distH) / (2f * frame.hotRadius * frame.hotRadius))
                val reveal = (disc * frame.heatOn).coerceIn(0f, 1f)
                col = gooColor(field, edge, reveal)
            }

            val coolMask = if (field > 0.0001f) (coolAcc / field).coerceIn(0f, 1f) else 0f
            val alphaOut = alpha * (1f - 0.38f * coolMask)
            val a = (alphaOut * 255f).roundToInt().coerceIn(0, 255)
            val r = (col[0] * 255f).roundToInt().coerceIn(0, 255)
            val g = (col[1] * 255f).roundToInt().coerceIn(0, 255)
            val b = (col[2] * 255f).roundToInt().coerceIn(0, 255)
            pixels[py * pw + px] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    val bitmap = Bitmap.createBitmap(pw, ph, Bitmap.Config.ARGB_8888)
    bitmap.setPixels(pixels, 0, pw, 0, 0, pw, ph)
    return bitmap.asImageBitmap()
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
    onLeftAssetTap: (LeftWheelAsset, Boolean) -> Unit,
    onRightToolTap: (Int) -> Unit,
    onRightToolDoubleTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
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
            onSelect = { idx, _ ->
                leftItems[idx].asset?.let { onLeftAssetTap(it, true) }
            },
            onDoubleTap = {},
            onSnap = { idx ->
                leftItems[idx].asset?.let { onLeftAssetTap(it, false) }
            },
            modifier = Modifier.align(Alignment.BottomStart)
        )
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
            onSelect = { idx, _ -> onRightToolTap(idx) },
            onDoubleTap = { idx -> onRightToolDoubleTap(idx) },
            onSnap = { idx -> onRightToolTap(idx) },
            modifier = Modifier.align(Alignment.BottomEnd)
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
    onSelect: (Int, Boolean) -> Unit,
    onDoubleTap: (Int) -> Unit,
    onSnap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val slots = remember(items) {
        if (items.isNotEmpty() && items.size <= 5) items + items + items else items
    }
    val activeId = items.getOrNull(activeIndex)?.id
    val crest = if (isLeft) -50f else -130f
    var angle by remember { mutableFloatStateOf(initialAngle(slots, activeId, isLeft)) }
    var snapTarget by remember { mutableStateOf<Float?>(null) }
    val density = LocalDensity.current
    val widthPx = with(density) { WHEEL_WIDTH_DP.dp.toPx() }.roundToInt()
    val heightPx = with(density) { WHEEL_HEIGHT_DP.dp.toPx() }.roundToInt()
    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    val frame = remember(angle, activeId, slots, exclusions) {
        computeFrame(slots, activeId, angle, isLeft, exclusions)
    }

    LaunchedEffect(frame, widthPx, heightPx, palette) {
        bitmap = withContext(Dispatchers.Default) {
            renderWheelBitmap(frame, widthPx, heightPx, palette)
        }
    }

    LaunchedEffect(activeId, slots.size) {
        val idx = nearestMatchingSlotIndex(slots, activeId, angle, isLeft)
        if (idx >= 0) {
            val desired = desiredAngle(slots, idx, isLeft)
            val diff = wrapAngleDeg(desired - angle)
            if (abs(diff) > 1f) snapTarget = angle + diff
        }
    }

    LaunchedEffect(snapTarget) {
        val target = snapTarget ?: return@LaunchedEffect
        animate(
            initialValue = angle,
            targetValue = target,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f)
        ) { value, _ ->
            angle = value
        }
        snapTarget = null
    }

    Box(
        modifier = modifier
            .width(WHEEL_WIDTH_DP.dp)
            .height(WHEEL_HEIGHT_DP.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            bitmap?.let { image ->
                drawImage(
                    image = image,
                    dstOffset = IntOffset.Zero,
                    dstSize = androidx.compose.ui.unit.IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.Medium
                )
            }
        }

        // Drag layer: the web wheel's corner hit region. Icons sit above it and
        // keep their own taps; empty goo area spins the wheel.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(slots.size, activeId) {
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial
                        )
                        // Consume the down so the board underneath cannot start
                        // panning while the wheel is being spun.
                        down.consume()
                        snapTarget = null
                        var lastAngle = pointerAngle(down.position, isLeft)
                        var dragging = false
                        var moved = false
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.changedToUpIgnoreConsumed()) break
                            if (!dragging) {
                                if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                    dragging = true
                                    moved = true
                                    lastAngle = pointerAngle(change.position, isLeft)
                                }
                            }
                            if (dragging) {
                                change.consume()
                                val next = pointerAngle(change.position, isLeft)
                                var delta = next - lastAngle
                                if (delta > 180f) delta -= 360f
                                if (delta < -180f) delta += 360f
                                lastAngle = next
                                angle += delta
                            }
                        }
                        if (moved) {
                            val idx = nearestSlotIndex(slots, angle, isLeft)
                            snapTarget = desiredAngle(slots, idx, isLeft)
                            onSnap(idx)
                        }
                    }
                }
        )

        Text(
            text = caption,
            fontFamily = Mono,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.4.sp,
            color = (if (themeDark) Color(0xFFE3B4F5) else Color(0xFF3B1F4A)).copy(alpha = 0.85f),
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
                    .offset {
                        IntOffset(
                            (cx - 22f).dp.roundToPx(),
                            (cy - 22f).dp.roundToPx()
                        )
                    }
                    .size(44.dp)
                    .pointerInput(item.id, active, enableDoubleTap) {
                        detectTapGestures(
                            onTap = {
                                snapTarget = desiredAngle(slots, idx, isLeft)
                                onSelect(idx, active)
                            },
                            onDoubleTap = if (enableDoubleTap) {
                                { onDoubleTap(idx) }
                            } else {
                                null
                            }
                        )
                    }
                    .semantics { contentDescription = item.label }
                    .testTag("${testTagPrefix}_orb_${item.id}"),
                contentAlignment = Alignment.Center
            ) {
                // Web scales each icon by its orb scale (1.30 at the crest),
                // switches stroke 2.1 -> 2.5 when active, and adds a drop
                // shadow: 0 1px 4px black/75 active, 0 1px 2px black/65 idle.
                val iconSize = ((if (active) 19f else 16f) * spot.scale).dp
                val vector = if (active) item.icon.active else item.icon.normal
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = vector,
                        contentDescription = null,
                        // CSS drop-shadow uses the source alpha too: the idle
                        // icon is 60% opaque, so its shadow is 0.60 * 0.65.
                        tint = Color.Black.copy(alpha = if (active) 0.75f else 0.39f),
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
                        tint = if (active) Color.White else Color(0xFFECEEF4).copy(alpha = 0.60f),
                        modifier = Modifier.size(iconSize)
                    )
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
