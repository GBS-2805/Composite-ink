package com.example.inkstudio.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.WheelPalette
import com.example.inkstudio.model.LeftWheelAsset
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.theme.StudioColors
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val THERMAL_METABALL_AGSL = """
uniform shader content;
half4 main(float2 fragCoord) {
    half4 c = content.eval(fragCoord);
    float a = smoothstep(0.18, 0.72, c.a);
    float heat = clamp(c.r * 0.55 + c.g * 0.35 + a * 0.35, 0.0, 1.0);
    half3 cold = half3(0.16, 0.42, 0.90);
    half3 warm = half3(0.92, 0.39, 0.11);
    half3 hot  = half3(0.98, 0.82, 0.28);
    half3 col = mix(cold, warm, smoothstep(0.25, 0.65, heat));
    col = mix(col, hot, smoothstep(0.65, 0.95, heat));
    return half4(col * a, a * 0.92);
}
"""

private data class WheelItemUi(
    val id: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Corner Thermal Gooey Wheels:
 * - Left Wheel (ASSETS): Single-tap active orb opens/toggles Assets drawer. Inactive tap rotates & selects silently. NO double-tap.
 * - Right Wheel (TOOLS): Single-tap arms tool. Double-tap on slots 0 or 1 toggles Select<->DirectSelect and Pen<->CurvaturePen.
 */
@Composable
fun CornerThermalWheelsOverlay(
    activeLeftAsset: LeftWheelAsset,
    activeTool: ToolId,
    themeDark: Boolean,
    palette: WheelPalette = WheelPalette.THERMAL,
    isDrawerOpen: Boolean,
    onLeftAssetTap: (LeftWheelAsset, Boolean) -> Unit,
    onRightToolTap: (Int) -> Unit,
    onRightToolDoubleTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val leftItems = remember {
        listOf(
            WheelItemUi("shapes", "Shapes", Icons.Rounded.Category),
            WheelItemUi("kits", "Kits", Icons.Rounded.ViewInAr),
            WheelItemUi("blocks", "Blocks", Icons.Rounded.AutoAwesome),
            WheelItemUi("images", "Images", Icons.Rounded.Image),
            WheelItemUi("icons", "Icons", Icons.Rounded.Widgets),
            WheelItemUi("figma", "Plug-ins", Icons.Rounded.Extension)
        )
    }
    val rightItems = remember(activeTool) {
        val selIcon = if (activeTool == ToolId.DIRECT_SELECT) Icons.Rounded.TouchApp else Icons.Rounded.NearMe
        val penIcon = if (activeTool == ToolId.CURVATURE_PEN) Icons.Rounded.Gesture else Icons.Rounded.Draw
        listOf(
            WheelItemUi("select", if (activeTool == ToolId.DIRECT_SELECT) "Direct" else "Select", selIcon),
            WheelItemUi("pen", if (activeTool == ToolId.CURVATURE_PEN) "Curve" else "Pen", penIcon),
            WheelItemUi("text", "Text", Icons.Rounded.TextFields),
            WheelItemUi("eyedropper", "Picker", Icons.Rounded.Colorize)
        )
    }

    val activeRightIndex = when (activeTool) {
        ToolId.SELECT, ToolId.DIRECT_SELECT -> 0
        ToolId.PEN, ToolId.CURVATURE_PEN -> 1
        ToolId.TEXT -> 2
        ToolId.EYEDROPPER -> 3
        else -> 0
    }

    Box(modifier = modifier.fillMaxSize().navigationBarsPadding()) {
        // LEFT WHEEL — ASSETS (Strict: ZERO double-tap handler)
        CornerArcWheel(
            isLeft = true,
            title = activeLeftAsset.label,
            items = leftItems,
            activeIndex = LeftWheelAsset.entries.indexOf(activeLeftAsset),
            themeDark = themeDark,
            palette = palette,
            enableDoubleTap = false,
            accentBadge = isDrawerOpen,
            testTagPrefix = "left_wheel",
            onSelectIndex = { idx, wasAlreadyActive ->
                val target = LeftWheelAsset.entries[idx]
                onLeftAssetTap(target, wasAlreadyActive)
            },
            onDoubleTapIndex = { /* Intentionally disabled per user requirement */ },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 6.dp, bottom = 36.dp)
        )

        // RIGHT WHEEL — TOOLS (Single-tap selects, Double-tap toggles sub-modes)
        CornerArcWheel(
            isLeft = false,
            title = rightItems[activeRightIndex].label,
            items = rightItems,
            activeIndex = activeRightIndex,
            themeDark = themeDark,
            palette = palette,
            enableDoubleTap = true,
            accentBadge = false,
            testTagPrefix = "right_wheel",
            onSelectIndex = { idx, _ -> onRightToolTap(idx) },
            onDoubleTapIndex = { idx -> onRightToolDoubleTap(idx) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 6.dp, bottom = 36.dp)
        )
    }
}

@Composable
private fun CornerArcWheel(
    isLeft: Boolean,
    title: String,
    items: List<WheelItemUi>,
    activeIndex: Int,
    themeDark: Boolean,
    palette: WheelPalette,
    enableDoubleTap: Boolean,
    accentBadge: Boolean,
    testTagPrefix: String,
    onSelectIndex: (Int, Boolean) -> Unit,
    onDoubleTapIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val wheelSizeDp = 196.dp
    val density = LocalDensity.current
    val wheelPx = with(density) { wheelSizeDp.toPx() }
    // A complete ring keeps every 48 dp orb inside the wheel box and apart from
    // its neighbours. The web wheel is a circular gooey control; the ring keeps
    // that shape without letting targets slide under the home bar.
    val center = remember(wheelPx) { Offset(wheelPx / 2f, wheelPx / 2f) }
    val orbitRadius = wheelPx * 0.33f
    val slotStepDeg = 360f / items.size.coerceAtLeast(1)
    val crestAngleDeg = if (isLeft) -135f else -45f
    val rotationOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(activeIndex) {
        val targetOffset = -activeIndex * slotStepDeg
        rotationOffset.animateTo(
            targetValue = targetOffset,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        )
    }

    val isGoo = palette == WheelPalette.GOO
    val agslModifier = if (!isGoo && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(THERMAL_METABALL_AGSL) }
        Modifier.graphicsLayer {
            renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
        }
    } else Modifier
    val crestGlow = if (isGoo) Color(0xFFFFD6E8) else StudioColors.ThermalGold
    val crestGlowInner = if (isGoo) Color(0xFFC9A6E8) else StudioColors.PrimaryOrange
    val orbGlow = if (isGoo) Color(0xFFF2A6C8) else StudioColors.PrimaryOrange
    val orbGlowInner = if (isGoo) Color(0xFF8B5CF6) else StudioColors.ThermalCobalt
    val crestFill = if (isGoo) Color(0xFFB46BD8) else StudioColors.PrimaryOrange
    val crestBorder = if (isGoo) Color(0xFFF6D9FF) else StudioColors.ThermalGold
    val labelAccent = if (isGoo) Color(0xFFD67AB8) else StudioColors.PrimaryOrange

    Box(
        modifier = modifier
            .size(wheelSizeDp)
            .pointerInput(items.size, activeIndex) {
                var accumAngle = 0f
                detectDragGestures(
                    onDragEnd = {
                        val snappedIndex = ((-rotationOffset.value) / slotStepDeg).roundToInt().coerceIn(0, items.lastIndex)
                        onSelectIndex(snappedIndex, false)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val a1 = atan2(change.previousPosition.y - center.y, change.previousPosition.x - center.x)
                        val a2 = atan2(change.position.y - center.y, change.position.x - center.x)
                        var delta = Math.toDegrees((a2 - a1).toDouble()).toFloat()
                        if (delta > 180f) delta -= 360f
                        if (delta < -180f) delta += 360f
                        accumAngle = (rotationOffset.value + delta).coerceIn(-items.lastIndex * slotStepDeg - 10f, 10f)
                        scope.launch { rotationOffset.snapTo(accumAngle) }
                    }
                )
            }
    ) {
        // Thermal Gooey Metaball Glow Substrate
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(agslModifier)
        ) {
            for (i in items.indices) {
                val deg = crestAngleDeg + (i * slotStepDeg + rotationOffset.value)
                val rad = deg * PI / 180.0
                val pos = Offset(
                    center.x + cos(rad).toFloat() * orbitRadius,
                    center.y + sin(rad).toFloat() * orbitRadius
                )
                val isCrest = i == activeIndex
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            if (isCrest) crestGlow else orbGlow,
                            if (isCrest) crestGlowInner.copy(alpha = 0.7f) else orbGlowInner.copy(alpha = 0.45f),
                            Color.Transparent
                        ),
                        center = pos,
                        radius = if (isCrest) 78f else 54f
                    ),
                    radius = if (isCrest) 78f else 54f,
                    center = pos
                )
            }
        }

        // Interactive Orbs (>= 48.dp touch target each)
        for (i in items.indices) {
            val item = items[i]
            val deg = crestAngleDeg + (i * slotStepDeg + rotationOffset.value)
            val rad = deg * PI / 180.0
            val ox = center.x + cos(rad).toFloat() * orbitRadius
            val oy = center.y + sin(rad).toFloat() * orbitRadius
            val isCrest = i == activeIndex
            val orbPx = with(density) { 48.dp.toPx() }

            val tapModifier = if (enableDoubleTap) {
                Modifier.pointerInput(item.id, activeIndex) {
                    detectTapGestures(
                        onTap = { onSelectIndex(i, isCrest) },
                        onDoubleTap = { onDoubleTapIndex(i) }
                    )
                }
            } else {
                // Strictly NO double-tap on the Left Wheel
                Modifier.pointerInput(item.id, activeIndex) {
                    detectTapGestures(
                        onTap = { onSelectIndex(i, isCrest) }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset((ox - orbPx / 2f).roundToInt(), (oy - orbPx / 2f).roundToInt()) }
                    .size(48.dp)
                    .shadow(if (isCrest) 8.dp else 2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        if (isCrest) crestFill
                        else if (themeDark) StudioColors.StudioDarkSurface2 else StudioColors.StudioLightSurface
                    )
                    .border(
                        width = if (isCrest) 2.dp else 1.dp,
                        color = if (isCrest) crestBorder else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
                    .then(tapModifier)
                    .semantics { contentDescription = item.label }
                    .testTag("${testTagPrefix}_orb_${item.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = if (isCrest) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(if (isCrest) 22.dp else 18.dp)
                )
            }
        }

        // Corner Label Hub
        Surface(
            shape = CircleShape,
            color = if (themeDark) StudioColors.StudioDarkSurface else StudioColors.StudioLightSurface,
            modifier = Modifier
                .align(Alignment.Center)
                .border(1.dp, if (accentBadge) labelAccent else MaterialTheme.colorScheme.outline, CircleShape)
        ) {
            Text(
                text = title.uppercase(),
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = if (accentBadge) labelAccent else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}
