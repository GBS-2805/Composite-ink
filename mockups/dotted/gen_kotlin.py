#!/usr/bin/env python3
"""Emit the Kotlin dotted icon source from icons.py (mockup source of truth).

Writes ink-native/app/src/main/java/com/example/inkstudio/ui/theme/DottedIcons.kt
Run:  python3 mockups/dotted/gen_kotlin.py
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
sys.path.insert(0, HERE)
import icons  # noqa: E402

OUT = os.path.join(
    ROOT, "ink-native", "app", "src", "main", "java", "com", "example", "inkstudio", "ui", "theme", "DottedIcons.kt"
)

HEADER = '''package com.example.inkstudio.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The dotted icon brand (mockups/dotted, approved 1.1.23).
 *
 * One 9 x 9 dot grid in a 24-unit box: pitch 2.4, origin 2.4, dot radius 0.95.
 * Round dots only. Same 24-unit footprint and meaning as the line icons.
 * Generated from mockups/dotted/icons.py by mockups/dotted/gen_kotlin.py.
 */
object DottedIcons {
    const val GRID = 9
    const val PITCH = 2.4f
    const val ORIGIN = 2.4f
    const val DOT_R = 0.95f

    /** Two 64-bit words per icon: rows 0..6 in word 0 (63 bits), rows 7..8 in word 1. */
    private val masks: Map<String, LongArray> = mapOf(
'''

FOOTER = '''    )

    private val zero = LongArray(2)

    val names: Set<String> get() = masks.keys

    fun has(name: String): Boolean = masks.containsKey(name)

    fun bits(name: String): LongArray = masks[name] ?: zero
}

/** Draws one dotted icon in a square Canvas. [modifier] sets the size. */
@Composable
fun DottedIcon(
    name: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    contentDescription: String? = null
) {
    val color = if (tint == Color.Unspecified) MaterialTheme.colorScheme.onSurface else tint
    val bits = DottedIcons.bits(name)
    Canvas(
        modifier = modifier.then(
            if (contentDescription != null) {
                Modifier.clearAndSetSemantics { this.contentDescription = contentDescription }
            } else {
                Modifier
            }
        )
    ) {
        val k = size.minDimension / 24f
        val r = DottedIcons.DOT_R * k
        val low = bits.getOrElse(0) { 0L }
        val high = bits.getOrElse(1) { 0L }
        for (row in 0 until DottedIcons.GRID) {
            for (col in 0 until DottedIcons.GRID) {
                val idx = row * DottedIcons.GRID + col
                val word = if (idx < 63) low else high
                val bit = if (idx < 63) idx else idx - 63
                if (((word ushr bit) and 1L) != 0L) {
                    drawCircle(
                        color = color,
                        radius = r,
                        center = Offset(
                            (DottedIcons.ORIGIN + col * DottedIcons.PITCH) * k,
                            (DottedIcons.ORIGIN + row * DottedIcons.PITCH) * k
                        )
                    )
                }
            }
        }
    }
}

/**
 * Flat icon button for the dotted brand: a hairline circle, no shadow, and a
 * [size] x [size] tap target (48 dp default, never below 44 dp).
 */
@Composable
fun DottedIconButton(
    name: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    tag: String? = null,
    size: Dp = 48.dp,
    circle: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    background: Color = Color.Transparent,
    border: Color = MaterialTheme.colorScheme.outline,
    active: Boolean = false,
    activeTint: Color = MaterialTheme.colorScheme.primary
) {
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick)
            .clearAndSetSemantics { contentDescription = description }
            .then(if (tag != null) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(circle)
                .clip(shape)
                .background(if (active) activeTint.copy(alpha = 0.16f) else background)
                .border(1.dp, if (active) activeTint else border, shape),
            contentAlignment = Alignment.Center
        ) {
            DottedIcon(
                name = name,
                modifier = Modifier.size(iconSize),
                tint = if (active) activeTint else tint
            )
        }
    }
}
'''


def main():
    lines = []
    for name in sorted(icons.DOTS):
        mask = 0
        for col, row in icons.DOTS[name]:
            mask |= 1 << (row * icons.GRID + col)
        low = mask & ((1 << 63) - 1)
        high = mask >> 63
        if low >= 1 << 62:
            low -= 1 << 63  # signed Long literal
        lines.append(f'        "{name}" to longArrayOf({low}L, {high}L),')
    with open(OUT, "w") as f:
        f.write(HEADER)
        f.write("\n".join(lines))
        f.write("\n")
        f.write(FOOTER)
    print("wrote", OUT, len(icons.DOTS), "icons")


if __name__ == "__main__":
    main()
