package com.example.inkstudio.ui.studio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.model.BlockStyle
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun BenchoHeatWordBlock(
    style: BlockStyle,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily
) {
    val inf = rememberInfiniteTransition(label = "heat")
    val glow by inf.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
        label = "glow"
    )
    var tapped by remember { mutableStateOf(false) }
    val pulse by animateFloatAsState(
        targetValue = if (tapped) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pulse"
    )
    val word = style.title.ifBlank { "HEAT" }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { tapped = !tapped }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = word,
            fontSize = (style.size + 10).coerceIn(20, 40).sp,
            fontWeight = FontWeight.Black,
            fontFamily = fontFamily,
            letterSpacing = style.tracking.sp,
            color = accent.copy(alpha = 0.28f + glow * 0.35f),
            modifier = Modifier
                .scale(pulse * 1.04f)
                .offset(y = 1.dp)
        )
        Text(
            text = word,
            fontSize = (style.size + 10).coerceIn(20, 40).sp,
            fontWeight = FontWeight.Black,
            fontFamily = fontFamily,
            letterSpacing = style.tracking.sp,
            color = if (tapped) accent else ink,
            modifier = Modifier.scale(pulse)
        )
    }
}

@Composable
fun BenchoDragBallBlock(
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    interactive: Boolean
) {
    val scope = rememberCoroutineScope()
    val offX = remember { Animatable(0f) }
    val offY = remember { Animatable(0f) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(RoundedCornerShape(style.radius.dp))
            .background(surface.copy(alpha = 0.6f))
            .border(1.dp, ink.copy(alpha = 0.14f), RoundedCornerShape(style.radius.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "DRAG & RELEASE",
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            color = ink.copy(alpha = 0.5f)
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(offX.value.roundToInt(), offY.value.roundToInt()) }
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.65f), accent)))
                .then(
                    if (interactive) {
                        Modifier.pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = {
                                    scope.launch {
                                        launch { offX.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)) }
                                        launch { offY.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)) }
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    scope.launch {
                                        offX.snapTo((offX.value + dragAmount.x).coerceIn(-110f, 110f))
                                        offY.snapTo((offY.value + dragAmount.y).coerceIn(-36f, 36f))
                                    }
                                }
                            )
                        }
                    } else Modifier
                )
        )
    }
}

@Composable
fun BenchoLiquidToggleBlock(
    style: BlockStyle,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily
) {
    var checked by remember { mutableStateOf(true) }
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 28.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "knob"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { checked = !checked }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(style.title, color = ink, fontWeight = FontWeight.SemiBold, fontFamily = fontFamily, fontSize = style.size.sp)
            Text(if (checked) "Liquid state: Active" else "Liquid state: Idle", color = ink.copy(alpha = 0.62f), fontSize = 11.sp)
        }
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(30.dp)
                .clip(CircleShape)
                .background(if (checked) accent else ink.copy(alpha = 0.2f))
        ) {
            Box(
                modifier = Modifier
                    .offset(x = knobOffset, y = 3.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@Composable
fun BenchoLikeAndSliderBlock(
    isSlider: Boolean,
    style: BlockStyle,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily
) {
    if (isSlider) {
        var progress by remember { mutableFloatStateOf(0.64f) }
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(style.title, color = ink, fontWeight = FontWeight.SemiBold, fontFamily = fontFamily, fontSize = 14.sp)
                Text("${(progress * 100).roundToInt()}%", color = accent, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
            Slider(
                value = progress,
                onValueChange = { progress = it },
                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
            )
        }
    } else {
        var liked by remember { mutableStateOf(true) }
        var count by remember { mutableIntStateOf(42) }
        val pop by animateFloatAsState(if (liked) 1.15f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "like")
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                .clickable {
                    liked = !liked
                    count += if (liked) 1 else -1
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = "Like",
                tint = accent,
                modifier = Modifier.size(18.dp).scale(pop)
            )
            Text(
                text = "${style.title} · $count",
                color = ink,
                fontFamily = fontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
fun BenchoSignatureBlock(
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    interactive: Boolean
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    val current = remember { mutableStateListOf<Offset>() }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(style.title, color = ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            IconButton(
                onClick = { strokes.clear(); current.clear() },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Clear signature", tint = ink.copy(alpha = 0.65f), modifier = Modifier.size(16.dp))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(style.radius.dp))
                .background(surface.copy(alpha = 0.65f))
                .border(1.dp, ink.copy(alpha = 0.16f), RoundedCornerShape(style.radius.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (interactive) {
                            Modifier.pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        current.clear()
                                        current.add(start)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        current.add(change.position)
                                    },
                                    onDragEnd = {
                                        if (current.isNotEmpty()) {
                                            strokes.add(current.toList())
                                            current.clear()
                                        }
                                    }
                                )
                            }
                        } else Modifier
                    )
            ) {
                if (strokes.isEmpty() && current.isEmpty()) {
                    val demo = Path().apply {
                        moveTo(size.width * 0.15f, size.height * 0.65f)
                        cubicTo(size.width * 0.35f, size.height * 0.2f, size.width * 0.55f, size.height * 0.8f, size.width * 0.85f, size.height * 0.35f)
                    }
                    drawPath(demo, color = accent.copy(alpha = 0.38f), style = Stroke(3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                (strokes + listOf(current)).forEach { pts ->
                    if (pts.size >= 2) {
                        val p = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                        }
                        drawPath(p, color = accent, style = Stroke(3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
        }
    }
}
