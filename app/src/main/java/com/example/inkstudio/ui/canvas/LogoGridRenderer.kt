package com.example.inkstudio.ui.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.inkstudio.engine.touch.GuideColorRole
import com.example.inkstudio.engine.touch.GuideKind
import com.example.inkstudio.engine.touch.LogoGridMath
import com.example.inkstudio.model.Artboard
import kotlin.math.abs

/**
 * Draws the logo grid builder layer for one board: the square grid, the radial
 * grid, and the construction guides (circles, axis / diagonal / free angle
 * lines, rotation outlines). Guides only: nothing here is exported.
 */
fun DrawScope.drawLogoGrid(board: Artboard, zoom: Float, themeDark: Boolean, showCircleHandle: Boolean = false) {
    val g = board.logoGrid
    if (g.hidden) return
    val z = zoom.coerceAtLeast(0.1f)
    val stroke = 1.2f / z
    val gridColor = if (themeDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val primaryColor = if (themeDark) Color(0xFF22D3EE) else Color(0xFF0E7490)
    val secondaryColor = if (themeDark) Color(0xFFFBBF24) else Color(0xFFB45309)
    val constructionColor = if (themeDark) Color(0xFFF472B6) else Color(0xFFDB2777)

    if (g.visible) {
        if (g.squareOn) {
            val cell = LogoGridMath.squareCell(board.width, g)
            for (line in LogoGridMath.squareLines(board.width, board.height, g)) {
                val a: Offset
                val b: Offset
                if (line.isVertical) {
                    a = Offset(board.x + line.position, board.y + line.start)
                    b = Offset(board.x + line.position, board.y + line.end)
                } else {
                    a = Offset(board.x + line.start, board.y + line.position)
                    b = Offset(board.x + line.end, board.y + line.position)
                }
                val major = cell > 0f && abs((line.position / cell) % 4f) < 0.01f
                drawLine(
                    gridColor.copy(alpha = if (major) 0.62f else 0.34f),
                    a,
                    b,
                    strokeWidth = if (major) stroke * 1.35f else stroke
                )
            }
        }
        if (g.radialOn) {
            val cx = board.x + LogoGridMath.centreOrFallback(g.radialCx, board.width)
            val cy = board.y + LogoGridMath.centreOrFallback(g.radialCy, board.height)
            val radial = LogoGridMath.radial(cx, cy, g)
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f / z, 4f / z), 0f)
            radial.ringRadii.forEach { r ->
                drawCircle(
                    color = secondaryColor.copy(alpha = 0.78f),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = stroke * 1.25f, pathEffect = dash)
                )
            }
            val outer = radial.ringRadii.lastOrNull() ?: 0f
            radial.spokeAngles.forEach { ang ->
                val rad = Math.toRadians(ang.toDouble())
                drawLine(
                    color = secondaryColor.copy(alpha = 0.6f),
                    start = Offset(cx, cy),
                    end = Offset(cx + (Math.cos(rad) * outer).toFloat(), cy + (Math.sin(rad) * outer).toFloat()),
                    strokeWidth = stroke
                )
            }
            drawLine(primaryColor, Offset(cx - 9f / z, cy), Offset(cx + 9f / z, cy), strokeWidth = stroke * 1.5f)
            drawLine(primaryColor, Offset(cx, cy - 9f / z), Offset(cx, cy + 9f / z), strokeWidth = stroke * 1.5f)
            drawCircle(primaryColor, 4f / z, Offset(cx, cy), style = Stroke(stroke * 1.5f))
        }
    }

    // Phase C follow-up: one drag handle for the construction circle. It only
    // exists while the Grid card is open; guides stay unpickable as layers.
    if (showCircleHandle) {
        val hx = board.x + LogoGridMath.centreOrFallback(g.circleCx, board.width)
        val hy = board.y + LogoGridMath.centreOrFallback(g.circleCy, board.height)
        val r = 10f / z
        drawCircle(Color(0xFFFFFFFF), radius = r + 2f / z, center = Offset(hx, hy))
        drawCircle(constructionColor, radius = r, center = Offset(hx, hy))
        drawCircle(Color(0xFFFFFFFF), radius = r * 0.38f, center = Offset(hx, hy))
    }

    for (guide in board.guides) {
        if (guide.locked) continue
        val color = when (guide.colorRole) {
            GuideColorRole.CONSTRUCTION -> constructionColor
            GuideColorRole.SECONDARY -> secondaryColor
            GuideColorRole.GRID -> gridColor
            else -> primaryColor
        }
        when (guide.kind) {
            GuideKind.LINE -> drawLine(
                color = color.copy(alpha = 0.9f),
                start = Offset(board.x + guide.x, board.y + guide.y),
                end = Offset(board.x + guide.x2, board.y + guide.y2),
                strokeWidth = stroke * 1.3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f / z, 4f / z), 0f)
            )
            GuideKind.ARC -> {
                val c = Offset(board.x + guide.x, board.y + guide.y)
                if (abs(guide.sweepAngle) >= 359.9f) {
                    drawCircle(color.copy(alpha = 0.9f), guide.radius, c, style = Stroke(stroke * 1.3f))
                } else {
                    drawArc(
                        color = color.copy(alpha = 0.9f),
                        startAngle = guide.startAngle,
                        sweepAngle = guide.sweepAngle,
                        useCenter = false,
                        topLeft = Offset(c.x - guide.radius, c.y - guide.radius),
                        size = Size(guide.radius * 2f, guide.radius * 2f),
                        style = Stroke(stroke * 1.3f)
                    )
                }
            }
            GuideKind.POINT -> drawCircle(
                color = color.copy(alpha = 0.9f),
                radius = 3.5f / z,
                center = Offset(board.x + guide.x, board.y + guide.y),
                style = Stroke(stroke * 1.3f)
            )
        }
    }
}
