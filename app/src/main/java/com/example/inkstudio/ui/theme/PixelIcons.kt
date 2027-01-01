package com.example.inkstudio.ui.theme

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import java.util.concurrent.ConcurrentHashMap

/**
 * Clean pixel-style UI icons, generated from Pixelarticons.
 *
 * Source: https://github.com/halfmage/pixelarticons (Iconify set "pixelarticons",
 * 24 x 24 grid, filled paths). License: MIT, Copyright (c) 2019 Gerrit Halfmann.
 *
 * The old dotted brand names stay as the keys so every call site keeps working.
 * Dot-mask art for the canvas insert tool is still in [DottedIcons.bits].
 */
object PixelIcons {
    private const val FALLBACK = "circle"

    /** One entry per dotted icon name: the Pixelarticons path data for that name. */
    private val paths: Map<String, List<String>> = mapOf(
        "align-bottom" to listOf(
            "M16 4H8v12h8zm-6 10V6h4v8zm10 6v-2H4v2z",
        ),
        "align-center-x" to listOf(
            "M5 2h4v2H5zm10 3h4v2h-4zm0 14h4v-2h-4zM3 15h2v5H3zM3 4h2v5H3zm10 3h2v2h-2zm0 10h2v-2h-2zm-8 3h4v2H5zm4-5h2v5H9zM9 4h2v5H9zm10 3h2v2h-2zm0 10h2v-2h-2zM2 11h20v2H2z",
        ),
        "align-center-y" to listOf(
            "M22 5v4h-2V5zm-3 10v4h-2v-4zM5 15v4h2v-4zM9 3v2H4V3zm11 0v2h-5V3zm-3 10v2h-2v-2zM7 13v2h2v-2zM4 5v4H2V5zm5 4v2H4V9zm11 0v2h-5V9zm-3 10v2h-2v-2zM7 19v2h2v-2zm6-17v20h-2V2z",
        ),
        "align-left" to listOf(
            "M20 5H4v2h16zm-8 4H4v2h8zm8 4v2H4v-2zm-8 4H4v2h8z",
        ),
        "align-right" to listOf(
            "M4 5h16v2H4zm8 4h8v2h-8zm-8 4v2h16v-2zm8 4h8v2h-8z",
        ),
        "align-top" to listOf(
            "M16 20H8V8h8zm-6-10v8h4v-8zm10-6v2H4V4z",
        ),
        "arrow-down" to listOf(
            "M13 12h6v2h-2v2h-2v2h-2v2h-2v-2H9v-2H7v-2H5v-2h6V4h2z",
        ),
        "arrow-left" to listOf(
            "M20 11v2H4v-2zM8 13v2H6v-2zm2 2v2H8v-2zm2 2v2h-2v-2zm-4-6V9H6v2z",
            "M10 15V7H8v8zm2 2V5h-2v12z",
        ),
        "arrow-right" to listOf(
            "M4 11v2h16v-2zm12 2v2h2v-2zm-2 2v2h2v-2zm-2 2v2h2v-2zm4-6V9h2v2z",
            "M14 15V7h2v8zm-2 2V5h2v12z",
        ),
        "arrow-up" to listOf(
            "M11 20h2V4h-2zm2-12h2V6h-2zm2 2h2V8h-2zm2 2h2v-2h-2zm-6-4H9V6h2z",
            "M15 10H7V8h8zm2 2H5v-2h12z",
        ),
        "arrow-up-right" to listOf(
            "M6 8h14v2H6zm-2 2h2v10H4zm12 4h-2v-2h2zm2-2h-2v-2h2zm0-4h-2V6h2z",
            "M16 12h-2V4h2z",
        ),
        "back" to listOf(
            "M20 11v2H4v-2zM8 13v2H6v-2zm2 2v2H8v-2zm2 2v2h-2v-2zm-4-6V9H6v2z",
            "M10 15V7H8v8zm2 2V5h-2v12z",
        ),
        "blob" to listOf(
            "M13 2h-2v2H9v4H7v4H5v6h2v2h2v2h6v-2h2v-2h2v-6h-2V8h-2V4h-2zm0 2v4h2v4h2v6h-2v2H9v-2H7v-6h2V8h2V4z",
        ),
        "bolt" to listOf(
            "M4 13h8v6h2v2h-2v2h-2v-8H2v-4h2zm12 6h-2v-2h2zm2-2h-2v-2h2zm2-2h-2v-2h2zm-6-6h8v4h-2v-2h-8V5h-2V3h2V1h2zm-8 2H4V9h2zm2-2H6V7h2zm2-2H8V5h2z",
        ),
        "bookmark" to listOf(
            "M6 2h12v2H6zM4 4h2v18H4zm14 0h2v18h-2zm-2 16h2v2h-2zm-2-2h2v2h-2zm-8 2h2v2H6zm2-2h2v2H8zm2-2h4v2h-4z",
        ),
        "brush" to listOf(
            "M7 2h10v2H7zM5 4h2v10H5zm12-2h2v12h-2z",
            "M13 2h2v6h-2zM9 2h2v4H9zm-4 8h14v2H5zm2 4h10v2H7zm2 2h2v4H9zm4 0h2v4h-2zm-4 4h6v2H9z",
        ),
        "bucket" to listOf(
            "M8 3h8v2H8zm0 2H6v4H4v12h16V9h-2V5h-2v4H8zm8 6h2v8H6v-8h2v6h2v-4h2v2h2v-2h2z",
        ),
        "card" to listOf(
            "M4 4h16v2H4zm0 14h16v2H4zM2 6h2v12H2zm18 0h2v12h-2z",
        ),
        "check" to listOf(
            "M10 18H8v-2h2zm-2-2H6v-2h2zm4-2v2h-2v-2zm-6 0H4v-2h2zm8 0h-2v-2h2zm2-2h-2v-2h2zm2-2h-2V8h2zm2-2h-2V6h2z",
        ),
        "checkbox" to listOf(
            "M4 2h16v2H4zm0 18h16v2H4zM2 4h2v16H2zm18 0h2v16h-2zM7 12h2v2H7zm2 2h2v2H9zm2-2h2v2h-2zm2-2h2v2h-2zm2-2h2v2h-2z",
        ),
        "checkbox-empty" to listOf(
            "M4 2h16v2H4zm0 18h16v2H4zM2 4h2v16H2zm18 0h2v16h-2z",
        ),
        "chevron" to listOf(
            "M16 13v-2h-2v2zm-2-2V9h-2v2zm0 4v-2h-2v2zm-2-6V7h-2v2zm0 8v-2h-2v2zM10 7V5H8v2zm0 12v-2H8v2z",
        ),
        "chevron-down" to listOf(
            "M13 16h-2v-2h2zm-2-2H9v-2h2zm4 0h-2v-2h2zm-6-2H7v-2h2zm8 0h-2v-2h2zM7 10H5V8h2zm12 0h-2V8h2z",
        ),
        "chevron-up" to listOf(
            "M13 8h-2v2h2zm-2 2H9v2h2zm4 0h-2v2h2zm-6 2H7v2h2zm8 0h-2v2h2zM7 14H5v2h2zm12 0h-2v2h2z",
        ),
        "close" to listOf(
            "M7 19H5v-2h2zm12 0h-2v-2h2zM9 15v2H7v-2zm8 2h-2v-2h2zm-6-2H9v-2h2zm4 0h-2v-2h2zm-2-2h-2v-2h2zm-2-2H9V9h2zm4 0h-2V9h2zM9 9H7V7h2zm8 0h-2V7h2zM7 7H5V5h2zm12 0h-2V5h2z",
        ),
        "cloud" to listOf(
            "M22 10h-4v2h4zm2 2h-2v6h2zm-2 6H2v2h20zM2 12H0v6h2zm2-2H2v2h2zm4-2H4v2h4zm8-4h-6v2h6zm-6 2H8v2h2zm0 4H8v2h2zm8-4h-2v2h2z",
            "M20 8h-2v4h2zm-2 4h-2v2h2z",
        ),
        "code" to listOf(
            "M11 18H9v-4h2zm-4-1H5v-2h2zm12-2v2h-2v-2zM5 15H3v-2h2zm16 0h-2v-2h2zm-8-1h-2v-4h2zM3 13H1v-2h2zm20 0h-2v-2h2zM5 11H3V9h2zm16 0h-2V9h2zm-6-1h-2V6h2zM7 9H5V7h2zm12 0h-2V7h2z",
        ),
        "copy" to listOf(
            "M8 6h12v2H8zM4 2h12v2H4zm2 6h2v12H6zM2 4h2v12H2zm6 16h12v2H8zM20 8h2v12h-2zm-4-4h2v2h-2zM4 16h2v2H4z",
        ),
        "crop" to listOf(
            "M18 16h4v2h-4v4h-2V8h2zm-4 2H8v-2h6zm-6-2H6v-6h2zM8 6h8v2H2V6h4V2h2z",
        ),
        "curvature-pen" to listOf(
            "M6 16h2v2H6zm-2 0h2v2H4zm-2 0h2v6H2zm2 4h2v2H4zm2-2h2v4H6zM16 2h2v6h-2zm2 0h2v2h-2zm2 0h2v6h-2zm-2 4h2v2h-2zM8 14h2v2H8zm2-2h2v2h-2zm2-2h2v2h-2zm2-2h2v2h-2z",
            "M16 6h2v2h-2zm-2 6h4v2h-4zm4 2h4v2h-4zm-6-2h2v6h-2zm2 6h2v4h-2z",
        ),
        "diamond" to listOf(
            "M7 1h10v2H7zM5 3h2v2H5zm12 0h2v2h-2zm2 2h2v2h-2zm0 8h2v2h-2zm-2 2h2v2h-2zm-2 2h2v2h-2zm-2 2h2v2h-2zm-2 2h2v2h-2zm-2-2h2v2H9zm-2-2h2v2H7zm-2-2h2v2H5zm-2-2h2v2H3zm0-8h2v2H3zM1 7h2v6H1zm20 0h2v6h-2zM3 9h18v2H3zm6-6h2v3H9zM7 6h2v3H7zm8 0h2v3h-2zm-8 5h2v2H7zm2 2h2v3H9zm2 3h2v3h-2zm2-3h2v3h-2zm2-2h2v2h-2zm-2-8h2v3h-2z",
        ),
        "direct-select" to listOf(
            "M12 10h2v12h-2zm2 0h2v2h-2zm2 2h2v2h-2zm2 2h2v2h-2zm2 2h2v2h-2zm-6 4h2v2h-2zm2-2h6v2h-6zM2 16h2v4H2zm2 4h2v2H4zm4 0h2v2H8zM2 10h2v4H2zm0-6h2v4H2zm2-2h2v2H4zm4 0h4v2H8zm6 0h4v2h-4zm6 2h2v4h-2zm0 6h2v2h-2z",
        ),
        "distribute-h" to listOf(
            "M5 8h4V6H5zm10 2h4V8h-4zm-6 6h2V8H9zm10-2h2v-4h-2zM5 18h4v-2H5zm10-2h4v-2h-4zM3 16h2V8H3zm10-2h2v-4h-2zM6 2h2v4H6zm0 16h2v4H6zm10-2h2v6h-2zm0-14h2v6h-2z",
        ),
        "distribute-v" to listOf(
            "M8 19v-4H6v4zm2-10V5H8v4zm6 6v-2H8v2zM14 5V3h-4v2zm4 14v-4h-2v4zM16 9V5h-2v4zm0 12v-2H8v2zm-2-10V9h-4v2zM2 18v-2h4v2zm16 0v-2h4v2zM16 8V6h6v2zM2 8V6h6v2z",
        ),
        "download" to listOf(
            "M21 15v4h-2v-4zm-2 4v2H5v-2zM5 15v4H3v-4zm8-12v14h-2V3z",
            "M7 11v2h10v-2zm2 2v2h2v-2zm4 0v2h2v-2z",
            "M15 11v2h2v-2z",
        ),
        "ellipse" to listOf(
            "M6 2h12v2H6zm0 18h12v2H6zM2 6h2v12H2zm18 0h2v12h-2zm-2-2h2v2h-2zm0 14h2v2h-2zM4 4h2v2H4zm0 14h2v2H4z",
        ),
        "expand" to listOf(
            "M4 13h16v-2H4zm7-8h2V3h-2zM9 7h4V5H9zm4 0h2V5h-2zm2 2h2V7h-2zM7 9h8V7H7zm4 10h2v2h-2zm-2-2h4v2H9zm4 0h2v2h-2zm2-2h2v2h-2zm-8 0h8v2H7z",
        ),
        "eye" to listOf(
            "M16 20H8v-2h8zm-8-2H4v-2h4zm12 0h-4v-2h4zM4 16H2v-2h2zm10-6h-2v2h2zh2v4h-2v2h-4v-2H8v-4h2V8h4zm8 6h-2v-2h2zM2 14H0v-4h2zm22 0h-2v-4h2zM4 10H2V8h2zm18 0h-2V8h2zM8 8H4V6h4zm12 0h-4V6h4zm-4-2H8V4h8z",
        ),
        "eye-off" to listOf(
            "M0 10h2v4H0zm24 0h-2v4h2zm-8 0h-2v2h2zm-6 0H8v4h2zM2 8h2v2H2zm0 8h2v-2H2zm20-8h-2v2h2zm0 8h-2v-2h2zM4 6h4v2H4zm0 12h4v-2H4zM20 6h-4v2h4zM10 4h6v2h-6zM8 20h8v-2H8zm4-12h2v2h-2zm-2 6h4v2h-4zM8 8h2v2H8zm2 2h2v4h-2zm2 2h2v2h-2z",
            "M6 6h2v2H6zM4 4h2v2H4zM2 2h2v2H2zm12 12h2v2h-2zm2 2h2v2h-2zm2 2h2v2h-2zm2 2h2v2h-2z",
        ),
        "fit" to listOf(
            "M13 9h2v2h-2zm2-2h2v2h-2zm2-2h2v2h-2zm2-2h2v8h-2z",
            "M13 3h8v2h-8zm-2 12H9v-2h2zm-2 2H7v-2h2zm-2 2H5v-2h2zm-2 2H3v-8h2z",
            "M11 21H3v-2h8z",
        ),
        "focus" to listOf(
            "M5 1h14v2H5zM3 3h2v2H3zm0 16h2v2H3zm16 0h2v2h-2zm0-16h2v2h-2zm2 2h2v14h-2zM5 21h14v2H5zM1 5h2v14H1zm8 0h6v2H9zM5 9h2v6H5zm4 8h6v2H9zm8-8h2v6h-2zm-6 0h2v2h-2zM7 7h2v2H7zm0 8h2v2H7zm8 0h2v2h-2zm0-8h2v2h-2zm-6 4h2v2H9zm2 2h2v2h-2zm2-2h2v2h-2z",
        ),
        "folder" to listOf(
            "M4 4h6v2H4zm0 14h16v2H4zM20 8h2v10h-2zM2 6h2v12H2zm8 0h10v2H10z",
        ),
        "folder-open" to listOf(
            "M4 4h6v2H4zm0 14h16v2H4zM20 8h2v10h-2zM2 6h2v12H2zm8 0h10v2H10z",
        ),
        "frame" to listOf(
            "M7 5h10V2h2v3h3v2h-3v10h3v2h-3v3h-2v-3H7v3H5v-3H2v-2h3V7H2V5h3V2h2zm0 12h10V7H7z",
        ),
        "gear" to listOf(
            "M18 22h-5v2h-2v-2H6v-2h12zM4 22H2v-2h2zm18 0h-2v-2h2zM6 20H4v-2h2zm14 0h-2v-2h2zM4 18H2v-5H0v-2h2V6h2zm4 0H6v-2h2zm14-7h2v2h-2v5h-2v-5h-4v3H8V8h8v3h4V6h2zm-12-1v4h4v-4zM8 8H6V6h2zM6 6H4V4h2zm14 0h-2V4h2zM4 4H2V2h2zm9-2h5v2H6V2h5V0h2zm9 2h-2V2h2z",
        ),
        "gradient" to listOf(
            "M9 2h2v2H9zm4 4V4h-2v2H9v2H7v2H5v2H3v2h2v2h2v2h2v2h2v2h2v-2h2v-2h2v-2h2v6h2V12h-2v-2h-2V8h-2V6zm0 0v2h2v2h2v2h2v2H5v-2h2v-2h2V8h2V6z",
        ),
        "grid" to listOf(
            "M2 2h20v20H2zm2 2v4h4V4zm6 0v4h4V4zm6 0v4h4V4zm4 6h-4v4h4zm0 6h-4v4h4zm-6 4v-4h-4v4zm-6 0v-4H4v4zm-4-6h4v-4H4zm6-4v4h4v-4z",
        ),
        "grip" to listOf(
            "M11 21H9v-2h2zm10 0h-2v-2h2zM9 19H7V9h2zm10-4h-2v2h-2v2h-2v-6h6zm0 4h-2v-2h2zM5 17H3v-2h2zm0-4H3v-2h2zm16-2h-2V9h2zM5 9H3V7h2zm14 0H9V7h10zM5 5H3V3h2zm4 0H7V3h2zm4 0h-2V3h2zm4 0h-2V3h2z",
        ),
        "group" to listOf(
            "M3 3h18v18H3zm2 2v14h14V5zm2 2h4v4H7zm6 0h4v4h-4zm-6 6h4v4H7zm6 0h4v4h-4z",
        ),
        "heart" to listOf(
            "M13 22h-2v-2h2zm-2-2H9v-2h2zm4 0h-2v-2h2zm-6-2H7v-2h2zm8 0h-2v-2h2zM7 16H5v-2h2zm12 0h-2v-2h2zM5 14H3v-2h2zm16 0h-2v-2h2zM3 12H1V6h2zm20 0h-2V6h2zM13 8h-2V6h2zM5 6H3V4h2zm6 0H9V4h2zm4 0h-2V4h2zm6 0h-2V4h2zM9 4H5V2h4zm10 0h-4V2h4z",
        ),
        "image" to listOf(
            "M4 2h16v2H4zm0 18h16v2H4zM2 4h2v16H2zm18 0h2v16h-2zm-4 8h2v2h-2zm-2 2h2v2h-2zm4 0h2v2h-2zm-8 0h2v2h-2zm2 2h2v2h-2zm2 2h2v2h-2z",
            "M20 16h2v2h-2zM8 16h2v2H8zm-2 2h2v2H6zM8 6h2v2H8zM6 8h2v2H6zm2 2h2v2H8zm2-2h2v2h-2z",
        ),
        "lasso" to listOf(
            "M4 12h2v2H4zm-2 2h2v2H2zm2 2h2v4H4zm2-2h4v2H6zm0 6h2v2H6zm4-4h4v2h-4zm0-14h4v2h-4zm4 12h4v2h-4zm4-2h2v2h-2zm0-6h2v2h-2zM6 4h4v2H6zM4 6h2v2H4zm10-2h4v2h-4zm6 4h2v4h-2zM2 8h2v4H2z",
        ),
        "layers" to listOf(
            "M4 4h18v12H2V4zm16 10V6H4v8zm2 4H2v2h20z",
        ),
        "line" to listOf(
            "M4 11h16v2H4z",
        ),
        "link" to listOf(
            "M4 6h7v2H4zm0 10h7v2H4zM2 8h2v8H2zm18-2h-7v2h7zm0 10h-7v2h7zm2-8h-2v8h2zM7 11h10v2H7z",
        ),
        "lock" to listOf(
            "M5 8h14v2H5zm0 12h14v2H5zM3 10h2v10H3zm16 0h2v10h-2zM7 4h2v4H7zm2-2h6v2H9zm6 2h2v4h-2z",
        ),
        "logout" to listOf(
            "M8 11h12v2H8zm8-2h2v2h-2z",
            "M14 7h2v10h-2zm2 6h2v2h-2zM6 2h12v2H6zm0 18h12v2H6zM4 4h2v16H4zm14 0h2v3h-2zm0 13h2v3h-2z",
        ),
        "magic-wand" to listOf(
            "M14 22h-2v-2h2zm6 0h-2v-2h2zM5 19h4v2H3v-6h2zm13 1h-2v-2h2zm4 0h-2v-2h2zm-11-1H9v-3h2zm9-1h-2v-2h2zm-7-2h-2v-3h2zm-5-1H5v-2h3zm3-2H8v-2h3zm4 0h-2v-2h2zm6 0h-2v-2h2zM4 12H2v-2h2zm9-1h-2V9h2zm4 0h-2V9h2zm-2-2h-2V7h2zm4 0h-2V7h2zM6 8H4V6h2zm11-1h-2V5h2zm4 0h-2V5h-2V3h4zM4 6H2V4h2zm4 0H6V4h2zm5-1h-2V3h2zM6 4H4V2h2z",
        ),
        "minus" to listOf(
            "M4 11h16v2H4z",
        ),
        "moon" to listOf(
            "M18 22H8v-2h10zM8 20H6v-2h2zm12 0h-2v-2h2zM6 18H4v-2h2zm16 0h-2v-4h-2v-2h2v-2h2zM4 16H2V6h2zm14 0h-6v-2h6zm-6-2h-2v-2h2zm-2-2H8V6h2zM6 6H4V4h2zm8-2h-2v2h-2V4H6V2h8z",
        ),
        "more" to listOf(
            "M3 9h2v2H3zm8 0h2v2h-2zm8 0h2v2h-2zM1 11h2v2H1zm8 0h2v2H9zm8 0h2v2h-2zM3 13h2v2H3zm8 0h2v2h-2zm8 0h2v2h-2zM5 11h2v2H5zm8 0h2v2h-2zm8 0h2v2h-2z",
        ),
        "motion" to listOf(
            "M4 2H2v12h2V4h10V2zm2 4h12v2H8v10H6zm4 4h12v12H10zm10 10v-8h-8v8z",
        ),
        "move" to listOf(
            "M13 2h2v2h2v2h-4v5h5V7h2v2h2v2h2v2h-2v2h-2v2h-2v-4h-5v5h4v2h-2v2h-2v2h-2v-2H9v-2H7v-2h4v-5H6v4H4v-2H2v-2H0v-2h2V9h2V7h2v4h5V6H7V4h2V2h2V0h2z",
        ),
        "nav" to listOf(
            "M18 22H6v-2h12zM6 20H4v-2h2zm14 0h-2v-2h2zm-10-4h2v2h-2v1H8v-9h2zm-6 2H2V6h2zm18 0h-2V6h2zm-8-2h-2v-2h2zm2-2h-2V8h-2V6h2V5h2zm-3-1h-2v-2h2zm-1-3h-2V8h2zM6 6H4V4h2zm14 0h-2V4h2zm-2-2H6V2h12z",
        ),
        "paste" to listOf(
            "M4 6h2v14H4zm2 14h12v2H6zM18 6h2v14h-2zM6 4h2v2H6zm10 0h2v2h-2zm-6-2h4v2h-4zm0 4h4v2h-4zM8 2h2v6H8zm6 0h2v6h-2z",
        ),
        "path" to listOf(
            "M12 10h2v12h-2zm2 0h2v2h-2zm2 2h2v2h-2zm2 2h2v2h-2zm2 2h2v2h-2zm-6 4h2v2h-2zm2-2h6v2h-6zM4 15h3v2H4zM17 2h3v2h-3zM7 17h2v3H7zM20 4h2v3h-2zM2 17h2v3H2zM15 4h2v3h-2zM4 20h3v2H4zM17 7h3v2h-3zM4 8h2v5H4zm2-2h2v2H6zm2-2h5v2H8z",
        ),
        "pause" to listOf(
            "M10 20H4V4h6zm8-16v16h-6V4zm-4 2v12h2V6zM6 18h2V6H6z",
        ),
        "pen" to listOf(
            "M18 2h-2v2h-2v2h-2v2h-2v2H8v2H6v2H4v2H2v6h6v-2h2v-2h2v-2h2v-2h2v-2h2v-2h2V8h2V6h-2V4h-2zm0 8h-2v2h-2v2h-2v2h-2v2H8v-2H6v-2h2v-2h2v-2h2V8h2V6h2v2h2zM6 16H4v4h4v-2H6z",
        ),
        "pencil" to listOf(
            "M4 16h2v2h2v2h2v2H2v-8h2zm8 4h-2v-2h2zm2-2h-2v-2h2zm-4-2H8v-2h2zm6 0h-2v-2h2zM6 14H4v-2h2zm6 0h-2v-2h2zm6 0h-2v-2h2zM8 12H6v-2h2zm6 0h-2v-2h2zm6 0h-2v-2h2zm-10-2H8V8h2zm8 0h-2V8h2zm4 0h-2V8h2zM12 8h-2V6h2zm4 0h-2V6h2zm4 0h-2V6h2zm-6-2h-2V4h2zm4 0h-2V4h2zm-2-2h-2V2h2z",
        ),
        "picker" to listOf(
            "M3 15h2v4H3zm2 4h4v2H5zm0-6h2v2H5zm4 4h2v2H9zm-2-6h2v2H7zm4 4h2v2h-2zM9 9h2v2H9zm4 4h2v2h-2zm-2-6h2v2h-2zM9 5h2v2H9zm2-2h2v2h-2zm2 2h2v2h-2zm2-2h2v2h-2zm2-2h2v2h-2zm2 2h2v2h-2zm2 2h2v2h-2zm-2 2h2v2h-2zm-2 2h2v2h-2zm2 2h2v2h-2zm-2 2h2v2h-2zm-4-4h2v2h-2zm2 2h2v2h-2zM1 19h2v4H1z",
            "M1 21h4v2H1z",
        ),
        "pin" to listOf(
            "M7 2h10v2H7zM5 6V4h2v2zm0 8H3V6h2zm2 2H5v-2h2zm2 2H7v-2h2zm2 2H9v-2h2zm2 0v2h-2v-2zm2-2v2h-2v-2zm2-2v2h-2v-2zm2-2v2h-2v-2zm0-8h2v8h-2zm0 0V4h-2v2zm-5 2h-4v4h4z",
        ),
        "play" to listOf(
            "M15 11h-2V9h2zm0 4h-2v-2h2zm-2 2h-2v-2h2zm0-8h-2V7h2zm-2-2H9V5h2zM9 21H7V3h2zm6-8h2v-2h-2zm-6 4h2v2H9z",
        ),
        "plus" to listOf(
            "M13 11h7v2h-7v7h-2v-7H4v-2h7V4h2z",
        ),
        "polygon" to listOf(
            "M2 13h9v2H2zm0 2h2v5H2zm0 5h9v2H2zm7-5h2v5H9zm6-2h5v2h-5zm-2 2h2v5h-2zm2 5h5v2h-5zm5-5h2v5h-2zM7 9h10v2H7zm0-2h2v2H7zm2-3h2v3H9zm2-2h2v2h-2zm2 2h2v3h-2zm2 3h2v2h-2z",
        ),
        "redo" to listOf(
            "M20 8H6v2h14zM4 10h2v8H4zm2 8h6v2H6z",
            "M18 6h-2v6h2zm-2-2h-2v8h2zm0 8h-2v2h2z",
        ),
        "refresh" to listOf(
            "M13 20H9v-2h4zm6-4h2v2h-2v2h-2v-2h-2v-2h2V8h2zM9 18H7v-2h2zM7 6h2v2H7v8H5V8H3V6h2V4h2zm8 10h-2v-2h2zm8 0h-2v-2h2zM3 10H1V8h2zm8 0H9V8h2zm6-2h-2V6h2zm-2-2h-4V4h4z",
        ),
        "repeat" to listOf(
            "M17 5h2v2h-2zM5 17h2v2H5zm6-14h2v6h-2zM9 1h2v8H9zm0 8h2v2H9zm10 8H9v2h10zM5 7H3v10h2z",
            "M13 15h-2v6h2zm2-2h-2v8h2zm0 8h-2v2h2zM5 5h10v2H5zm14 12h2V7h-2z",
        ),
        "review" to listOf(
            "M6 4H4v16h2zm10-2H6v2h10zm4 4h-2v14h2zm-2 14H6v2h12zM16 4h2v2h-2zm-4 0h2v6h-2z",
            "M12 8h6v2h-6zm-4 8h8v2H8zm0-4h8v2H8zm0-4h2v2H8z",
        ),
        "save" to listOf(
            "M20 22H4v-2h2v-6h2v6h8v-6h2v6h2zM4 20H2V4h2zm18 0h-2V6h2zm-6-6H8v-2h8zm-4-4H6V6h6zm8-4h-2V4h2zm-2-2H4V2h14z",
        ),
        "save-as" to listOf(
            "M5 3h12v4h4v14H7v-4H3V3zm10 4V5H5v10h2V7zM9 17v2h10V9H9z",
        ),
        "search" to listOf(
            "M22 22h-2v-2h2zm-2-2h-2v-2h2zm-6-2H6v-2h8zm4 0h-2v-2h2zM6 16H4v-2h2zm10 0h-2v-2h2zM4 14H2V6h2zm14 0h-2V6h2zM6 6H4V4h2zm10 0h-2V4h2zm-2-2H6V2h8z",
        ),
        "select" to listOf(
            "M6 4h2v16H6zm2 0h2v2H8zm2 2h2v2h-2zm2 2h2v2h-2zm2 2h2v2h-2zm2 2h2v2h-2zm-8 6h2v2H8zm2-2h2v2h-2zm2-2h6v2h-6z",
        ),
        "share" to listOf(
            "M20 22H4v-2h16zM4 20H2v-6h2zm18 0h-2v-6h2zM13 4h2v2h2v2h-4v10h-2V8H7V6h2V4h2V2h2zM9 14H4v-2h5zm11 0h-5v-2h5z",
        ),
        "space" to listOf(
            "M5 4h3v2H5zM3 2h2v20H3zm2 16h3v2H5zM8 6h2v12H8zm8 1h3v2h-3zm-2 2h2v6h-2zm2 6h3v2h-3zm3-13h2v20h-2z",
        ),
        "spark" to listOf(
            "M11 1h2v4h-2zm0 22h2v-4h-2zM9 5h2v4H9zm0 14h2v-4H9zm4-14h2v4h-2zm0 14h2v-4h-2zM5 9h4v2H5zm14 0h-4v2h4zM1 11h4v2H1zm22 0h-4v2h4zM5 13h4v2H5zm14 0h-4v2h4z",
        ),
        "star" to listOf(
            "M5 20h3v2H3v-6h2zm16 2h-5v-2h3v-4h2zm-11-2H8v-2h2zm6 0h-2v-2h2zm-2-2h-4v-2h4zm-7-2H5v-3h2zm12 0h-2v-3h2zM5 13H3v-2h2zm16 0h-2v-2h2zM9 9H3v2H1V7h8zm14 2h-2V9h-6V7h8zM11 7H9V3h2zm4 0h-2V3h2zm-2-4h-2V1h2z",
        ),
        "straighten" to listOf(
            "M4 4h16v2H4zM2 6h2v12H2zm2 12h16v2H4zM20 6h2v12h-2zM4 10h12v2H4zm12 2h2v6h-2zm-5 0h2v6h-2z",
        ),
        "sun" to listOf(
            "M13 22h-2v-3h2zm-6-3H5v-2h2zm12 0h-2v-2h2zm-4-2H9v-2h6zm-6-2H7V9h2zm8 0h-2V9h2zM5 13H2v-2h3zm17 0h-3v-2h3zm-7-4H9V7h6zM7 7H5V5h2zm12 0h-2V5h2zm-6-2h-2V2h2z",
        ),
        "swap" to listOf(
            "M13 13v-2h10v2zm6 2v-2h2v2zm-2 2v-2h2v2zm2-6V9h2v2z",
            "M17 15V7h2v8zm-6-2v-2H1v2zm-6 2v-2H3v2zm2 2v-2H5v2zm-2-6V9H3v2z",
            "M7 15V7H5v8z",
        ),
        "swap-v" to listOf(
            "M13 11h-2V1h2zm2-6h-2V3h2zm2 2h-2V5h2zm-6-2H9V3h2z",
            "M15 7H7V5h8zm-2 6h-2v10h2zm2 6h-2v2h2zm2-2h-2v2h2zm-6 2H9v2h2z",
            "M15 17H7v2h8z",
        ),
        "text" to listOf(
            "M2 7h10v10H2zm8 8V9H4v6zm12-8h-8v2h8zm-8 4h8v2h-8zm8 4h-8v2h8z",
        ),
        "trace" to listOf(
            "M16 2h4v2h-4zm2 2h2v2h-2zm-2 2h2v2h-2zm-2 2h2v2h-2zm-2 2h2v2h-2zm-2 2h2v2h-2zm-2 2h2v2H8zm-2 2h2v2H6zm-2 2h2v2H4zm-2-2h2v4H2zm2-2h2v2H4zm2-2h2v2H6zm2-2h2v2H8zm2-2h2v2h-2zm2-2h2v2h-2zm2-2h2v2h-2zm0 2h2v2h-2zm2-2h2v2h-2zm0 8h2v2h-2zm0 8h2v2h-2zm-4-4h2v2h-2zm8 0h2v2h-2zm-6-2h2v2h-2zm4 0h2v2h-2zm0 4h2v2h-2zm-4 0h2v2h-2zM4 2h2v2H4zM2 4h2v2H2zm2 2h2v2H4zm2-2h2v2H6zm14 6h2v2h-2zM8 20h2v2H8z",
        ),
        "trash" to listOf(
            "M18 22H6v-2h12zM9 6h6V4h2v2h5v2h-2v12h-2V8H6v12H4V8H2V6h5V4h2zm6-2H9V2h6z",
        ),
        "undo" to listOf(
            "M18 20h-6v-2h6zm2-2h-2v-8h2zm-10-4H8v-2H6v-2H4V8h2V6h2V4h2v4h8v2h-8z",
        ),
        "unlock" to listOf(
            "M5 8h14v2H5zm0 12h14v2H5zM3 10h2v10H3zm16 0h2v10h-2zM7 4h2v4H7zm2-2h6v2H9zm6 2h2v2h-2z",
        ),
        "upload" to listOf(
            "M19 21H5v-2h14zM5 19H3v-4h2zm16 0h-2v-4h2zM13 5h2v2h2v2h-4v8h-2V9H7V7h2V5h2V3h2z",
        ),
        "wrap" to listOf(
            "M3 5h16v2H3zm0 8h4v2H3zm0 4h6v2H3zm0-8h6v2H3zm16-2h2v6h-2zM9 13h10v2H9z",
            "M11 11h2v6h-2zm2-2h2v8h-2zm0 8h2v2h-2z",
        ),
        "zoom-in" to listOf(
            "M22 22h-2v-2h2zm-2-2h-2v-2h2zm-6-2H6v-2h8zm4 0h-2v-2h2zM6 16H4v-2h2zm10 0h-2v-2h2zM4 14H2V6h2zm7-5h3v2h-3v3H9v-3H6V9h3V6h2zm7 5h-2V6h2zM6 6H4V4h2zm10 0h-2V4h2zm-2-2H6V2h8z",
        ),
        "zoom-out" to listOf(
            "M22 22h-2v-2h2zm-2-2h-2v-2h2zm-6-2H6v-2h8zm4 0h-2v-2h2zM6 16H4v-2h2zm10 0h-2v-2h2zM4 14H2V6h2zm14 0h-2V6h2zm-4-5v2H6V9zM6 6H4V4h2zm10 0h-2V4h2zm-2-2H6V2h8z",
        ),
        "circle" to listOf(
            "M6 2h12v2H6zm0 18h12v2H6zM2 6h2v12H2zm18 0h2v12h-2zm-2-2h2v2h-2zm0 14h2v2h-2zM4 4h2v2H4zm0 14h2v2H4z",
        ),
    )

    val names: Set<String> get() = paths.keys

    fun has(name: String): Boolean = paths.containsKey(name)

    /** Path data for [name]; unknown names get the fallback circle. */
    fun pathData(name: String): List<String> = paths[name] ?: paths.getValue(FALLBACK)

    private val cache = ConcurrentHashMap<String, ImageVector>()

    /** Cached 24 x 24 vector for [name]. Paths are black; Compose Icon tints them. */
    fun vector(name: String): ImageVector {
        val key = if (paths.containsKey(name)) name else FALLBACK
        return cache.getOrPut(key) { build(key) }
    }

    private fun build(name: String): ImageVector {
        val builder = ImageVector.Builder(
            name = "PixelIcon.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        for (d in pathData(name)) {
            builder.addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = SolidColor(Color.Black)
            )
        }
        return builder.build()
    }
}

/** Draws the Pixelarticons vector for [name] in a 24 dp box (scaled by [modifier]). */
@Composable
fun PixelartIcon(
    name: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    contentDescription: String? = null
) {
    val color = if (tint == Color.Unspecified) MaterialTheme.colorScheme.onSurface else tint
    Icon(
        imageVector = PixelIcons.vector(name),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = color
    )
}
