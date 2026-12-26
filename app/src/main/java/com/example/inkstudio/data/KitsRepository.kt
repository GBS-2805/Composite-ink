package com.example.inkstudio.data

import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.EasingType
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.GradientStop
import com.example.inkstudio.model.Keyframe
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.RadialGradientFill
import com.example.inkstudio.model.SceneNode
import kotlin.math.min
import kotlin.math.roundToInt

enum class KitCategory(val label: String) {
    ALL("All"),
    HERO("Hero"),
    METRICS("Metrics"),
    PRICING("Pricing"),
    CONTROLS("Controls"),
    SHAPES("Shapes")
}

data class KitDefinition(
    val id: String,
    val category: KitCategory,
    val tag: String,
    val name: String,
    val subtitle: String,
    val buildNodes: (tokens: DesignTokens, centerX: Float, centerY: Float) -> List<SceneNode>
)

enum class BoardTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val width: Float,
    val height: Float,
    val group: String,
    val tags: List<String>,
    val accentHex: String
) {
    BLANK(
        id = "blank",
        title = "Blank canvas",
        subtitle = "1080 × 1080 empty square",
        width = 1080f,
        height = 1080f,
        group = "Canvas & Print",
        tags = listOf("canvas", "blank"),
        accentHex = "#A1A1AA"
    ),
    STARTER(
        id = "starter",
        title = "First board",
        subtitle = "390 × 700 welcome board with orb, card & motion blob",
        width = 390f,
        height = 700f,
        group = "Mobile",
        tags = listOf("starter", "motion"),
        accentHex = "#E2B6F6"
    ),
    MOBILE_APP(
        id = "mobile_app",
        title = "Mobile screen",
        subtitle = "393 × 852 app hero & CTA layout",
        width = 393f,
        height = 852f,
        group = "Mobile",
        tags = listOf("mobile", "app"),
        accentHex = "#638BFF"
    ),
    SOCIAL_POSTER(
        id = "social_poster",
        title = "Social poster",
        subtitle = "1080 × 1350 bold editorial card",
        width = 1080f,
        height = 1350f,
        group = "Social",
        tags = listOf("poster", "social"),
        accentHex = "#F59E0B"
    ),
    DASHBOARD_CARD(
        id = "dashboard_card",
        title = "Dashboard card",
        subtitle = "800 × 520 metric header & summary grid",
        width = 800f,
        height = 520f,
        group = "Web",
        tags = listOf("dashboard", "metrics"),
        accentHex = "#3DBCAA"
    )
}

object KitsRepository {

    /** Web's default board token set (StudioSheet Styles shows Industrial Steel). */
    val STARTER_TOKENS = DesignTokens(
        name = "Industrial Steel",
        primaryHex = "#F59E0B",
        accentHex = "#EB631B",
        surfaceHex = "#18181B",
        inkHex = "#F4F4F5",
        mutedHex = "#71717A",
        radius = 4f,
        spacing = 8f,
        gridSize = 8f,
        displayFont = "Space Grotesk",
        bodyFont = "Inter",
        monoFont = "JetBrains Mono",
        strokeWidth = 1.5f,
        paperBgHex = "#0F1115"
    )

    /** One-tap grid step chips in the snap and grid toolbar. */
    val GRID_STEPS = listOf(4f, 8f, 12f, 16f, 24f, 32f)

    /** Curated 2-ink and 3-ink poster swatch sets for overprint work. */
    data class PosterInkSet(val name: String, val hexes: List<String>)

    val POSTER_INK_SETS = listOf(
        PosterInkSet("Fluoro", listOf("#FF3B1F", "#7CFF00")),
        PosterInkSet("Riso", listOf("#00A6DE", "#FFE800", "#FF4A1C")),
        PosterInkSet("Mint", listOf("#4CC9A6", "#141618")),
        PosterInkSet("Terminal", listOf("#5EEAD4", "#D7F2EE")),
        PosterInkSet("Archival", listOf("#121211", "#EFECE4"))
    )

    /** Quick overprint blend chips shown next to the fill colour. */
    val QUICK_BLEND_MODES = listOf(
        BlendModeType.NORMAL,
        BlendModeType.MULTIPLY,
        BlendModeType.SCREEN,
        BlendModeType.OVERLAY,
        BlendModeType.DIFFERENCE
    )

    val COLOR_SYSTEMS = listOf(
        STARTER_TOKENS,
        DesignTokens(
            name = "Hazard Amber",
            primaryHex = "#EB631B",
            accentHex = "#F59E0B",
            surfaceHex = "#F4F4F5",
            inkHex = "#111214",
            mutedHex = "#52525B",
            radius = 4f,
            spacing = 8f,
            gridSize = 8f,
            displayFont = "Bebas Neue",
            bodyFont = "DM Sans",
            monoFont = "Roboto Mono",
            strokeWidth = 1.5f,
            paperBgHex = "#F7F5EF"
        ),
        DesignTokens(
            name = "Blueprint Mono",
            primaryHex = "#3B82F6",
            accentHex = "#0EA5E9",
            surfaceHex = "#0F172A",
            inkHex = "#F8FAFC",
            mutedHex = "#64748B",
            radius = 4f,
            spacing = 12f,
            gridSize = 12f,
            displayFont = "Space Grotesk",
            bodyFont = "Inter",
            monoFont = "IBM Plex Mono",
            strokeWidth = 1.25f,
            paperBgHex = "#0F172A"
        ),
        DesignTokens(
            name = "Obsidian Cream",
            primaryHex = "#EB631B",
            accentHex = "#2563EB",
            surfaceHex = "#F4EFE6",
            inkHex = "#18181B",
            mutedHex = "#71717A",
            radius = 16f,
            spacing = 16f,
            gridSize = 16f,
            displayFont = "Fraunces",
            bodyFont = "Plus Jakarta Sans",
            monoFont = "IBM Plex Mono",
            strokeWidth = 1.5f,
            paperBgHex = "#EFECE4"
        ),
        DesignTokens(
            name = "Riso Zine",
            primaryHex = "#FF3B1F",
            accentHex = "#7CFF00",
            surfaceHex = "#EFECE4",
            inkHex = "#141210",
            mutedHex = "#665E55",
            radius = 0f,
            spacing = 12f,
            gridSize = 12f,
            displayFont = "Syne",
            bodyFont = "DM Sans",
            monoFont = "Roboto Mono",
            strokeWidth = 2f,
            paperBgHex = "#EFECE4"
        ),
        DesignTokens(
            name = "Hardware Radio",
            primaryHex = "#4CC9A6",
            accentHex = "#F59E0B",
            surfaceHex = "#141618",
            inkHex = "#F4F4F5",
            mutedHex = "#8E9299",
            radius = 12f,
            spacing = 8f,
            gridSize = 8f,
            displayFont = "Space Grotesk",
            bodyFont = "Inter",
            monoFont = "JetBrains Mono",
            strokeWidth = 1.25f,
            paperBgHex = "#141618"
        ),
        DesignTokens(
            name = "Terminal Teal",
            primaryHex = "#5EEAD4",
            accentHex = "#2DD4BF",
            surfaceHex = "#0B1D1B",
            inkHex = "#D7F2EE",
            mutedHex = "#6DA6A0",
            radius = 6f,
            spacing = 8f,
            gridSize = 8f,
            displayFont = "JetBrains Mono",
            bodyFont = "JetBrains Mono",
            monoFont = "IBM Plex Mono",
            strokeWidth = 1f,
            paperBgHex = "#0B1D1B"
        )
    )

    /**
     * Board (1), Phone (11), Tablet (4), Laptop (2), Canvas & Print (8) — 26 presets.
     * Device presets use real models and their true logical screen size: pt on iOS,
     * dp on Android, default scaled points on macOS. Their frame comes from DeviceFrames.
     * Plain boards and print presets carry explicit surface/paper colors instead of transparent.
     */
    private fun devicePreset(id: String, name: String, device: String, group: String, tags: List<String>): Artboard {
        val frame = DeviceFrames.find(device) ?: error("Unknown device frame: $device")
        return Artboard(id, name, 0f, 0f, frame.screenWidth, frame.screenHeight, "transparent", group, tags, device = device)
    }

    val ARTBOARD_PRESETS = listOf(
        Artboard("ab-first", "My first board", 0f, 0f, 390f, 700f, "#0F1115", "Board", listOf("board", "ui")),
        devicePreset("ab-iphone-15-pro", "iPhone 15 Pro", "iphone-15-pro", "Phone", listOf("phone", "iphone")),
        devicePreset("ab-iphone-15-pro-max", "iPhone 15 Pro Max", "iphone-15-pro-max", "Phone", listOf("phone", "iphone")),
        devicePreset("ab-iphone-16", "iPhone 16", "iphone-16", "Phone", listOf("phone", "iphone")),
        devicePreset("ab-iphone-16-pro", "iPhone 16 Pro", "iphone-16-pro", "Phone", listOf("phone", "iphone")),
        devicePreset("ab-iphone-16-pro-max", "iPhone 16 Pro Max", "iphone-16-pro-max", "Phone", listOf("phone", "iphone")),
        devicePreset("ab-pixel-8", "Google Pixel 8", "pixel-8", "Phone", listOf("phone", "pixel")),
        devicePreset("ab-pixel-9", "Google Pixel 9", "pixel-9", "Phone", listOf("phone", "pixel")),
        devicePreset("ab-galaxy-s24", "Samsung Galaxy S24", "galaxy-s24", "Phone", listOf("phone", "samsung")),
        devicePreset("ab-galaxy-s25", "Samsung Galaxy S25", "galaxy-s25", "Phone", listOf("phone", "samsung")),
        devicePreset("ab-galaxy-z-flip7", "Samsung Galaxy Z Flip7", "galaxy-z-flip7", "Phone", listOf("phone", "samsung", "flip")),
        devicePreset("ab-galaxy-z-flip7-cover", "Samsung Galaxy Z Flip7 Cover", "galaxy-z-flip7-cover", "Phone", listOf("phone", "samsung", "flip")),
        devicePreset("ab-ipad-pro-11", "iPad Pro 11-inch (M4)", "ipad-pro-11-m4", "Tablet", listOf("tablet", "ipad")),
        devicePreset("ab-ipad-pro-11-landscape", "iPad Pro 11-inch (M4) Landscape", "ipad-pro-11-m4-landscape", "Tablet", listOf("tablet", "ipad")),
        devicePreset("ab-galaxy-tab-s9", "Samsung Galaxy Tab S9", "galaxy-tab-s9", "Tablet", listOf("tablet", "samsung")),
        devicePreset("ab-galaxy-tab-s9-landscape", "Samsung Galaxy Tab S9 Landscape", "galaxy-tab-s9-landscape", "Tablet", listOf("tablet", "samsung")),
        devicePreset("ab-macbook-air-13", "MacBook Air 13-inch (M3)", "macbook-air-13-m3", "Laptop", listOf("laptop", "macbook")),
        devicePreset("ab-macbook-pro-14", "MacBook Pro 14-inch (M3)", "macbook-pro-14-m3", "Laptop", listOf("laptop", "macbook")),
        Artboard("ab-square", "Square", 0f, 0f, 1080f, 1080f, "#F7F5EF", "Canvas & Print", listOf("canvas", "square", "social")),
        Artboard("ab-poster", "Poster 2:3", 0f, 0f, 800f, 1200f, "#EFECE4", "Canvas & Print", listOf("print", "poster")),
        Artboard("ab-a4", "A4 print", 0f, 0f, 595f, 842f, "#EFECE4", "Canvas & Print", listOf("print", "a4", "poster")),
        Artboard("ab-a3", "A3 poster", 0f, 0f, 842f, 1191f, "#EFECE4", "Canvas & Print", listOf("print", "a3", "poster")),
        Artboard("ab-feed", "Feed post 4:5", 0f, 0f, 1080f, 1350f, "#F7F5EF", "Canvas & Print", listOf("social", "feed")),
        Artboard("ab-story", "Story 9:16", 0f, 0f, 1080f, 1920f, "#0F1115", "Canvas & Print", listOf("social", "story")),
        Artboard("ab-slide", "Slide 16:9", 0f, 0f, 1280f, 720f, "#0F1115", "Canvas & Print", listOf("web", "slide", "presentation")),
        Artboard("ab-banner", "Banner", 0f, 0f, 1500f, 500f, "#0F1115", "Canvas & Print", listOf("web", "banner"))
    )

    /** The preset that owns a device frame, used for the board's model name, group and tags. */
    fun devicePresetFor(deviceId: String): Artboard? =
        ARTBOARD_PRESETS.firstOrNull { it.device == deviceId }

    val ARTBOARD_GROUPS: List<Pair<String, List<Artboard>>> = listOf(
        "Board" to ARTBOARD_PRESETS.filter { it.group == "Board" },
        "Phone" to ARTBOARD_PRESETS.filter { it.group == "Phone" },
        "Tablet" to ARTBOARD_PRESETS.filter { it.group == "Tablet" },
        "Laptop" to ARTBOARD_PRESETS.filter { it.group == "Laptop" },
        "Canvas & Print" to ARTBOARD_PRESETS.filter { it.group == "Canvas & Print" }
    )

    private fun isDarkSurface(hex: String): Boolean {
        val h = hex.removePrefix("#")
        if (h.length != 6) return false
        return try {
            val r = h.substring(0, 2).toInt(16)
            val g = h.substring(2, 4).toInt(16)
            val b = h.substring(4, 6).toInt(16)
            0.299 * r + 0.587 * g + 0.114 * b < 130
        } catch (_: Throwable) {
            false
        }
    }

    val KIT_CATALOG: List<KitDefinition> = listOf(
        KitDefinition("ind-hero", KitCategory.HERO, "HERO // 01", "Industrial Hero Section", "Telemetry eyebrow, heavy headline & primary CTA") { tokens, cx, cy ->
            val dark = isDarkSurface(tokens.surfaceHex)
            val border = if (dark) "#3F3F46" else "#D4D4D8"
            val r = min(tokens.radius, 6f)
            listOf(
                SceneNode(
                    id = VectorMath.uid("ind"), name = "Industrial Hero Frame", type = NodeType.CARD,
                    kitId = "ind-card-surface", tokenBound = true,
                    x = (cx - 168f).roundToInt().toFloat(), y = (cy - 108f).roundToInt().toFloat(),
                    width = 336f, height = 172f, fill = FillValue(tokens.surfaceHex), strokeHex = border, strokeWidth = 1.5f,
                    cornerRadius = r, cardEyebrow = "ACME PLATFORM // REV 04.2",
                    cardTitle = "Built for heavy-duty ops",
                    cardSubtitle = "Centralize deployment pipelines, telemetry, and system automation with enterprise uptime.",
                    cardAction = "INSPECT SPEC ->", cardMeta = "SLA 99.99%"
                ),
                SceneNode(
                    id = VectorMath.uid("ind"), name = "Hero Primary CTA", type = NodeType.CARD,
                    kitId = "ind-cta-primary", tokenBound = true,
                    x = (cx - 168f).roundToInt().toFloat(), y = (cy + 74f).roundToInt().toFloat(),
                    width = 162f, height = 44f, fill = FillValue(tokens.primaryHex),
                    cornerRadius = r, cardTitle = "START TRIAL", cardAction = "->", staggerMs = 40L
                ),
                SceneNode(
                    id = VectorMath.uid("ind"), name = "Hero Secondary CTA", type = NodeType.CARD,
                    kitId = "ind-cta-ghost", tokenBound = true,
                    x = (cx + 4f).roundToInt().toFloat(), y = (cy + 74f).roundToInt().toFloat(),
                    width = 164f, height = 44f, fill = FillValue(if (dark) "#27272A" else "#E4E4E7"),
                    strokeHex = border, strokeWidth = 1.5f, cornerRadius = r, cardTitle = "WATCH DEMO", staggerMs = 80L
                )
            )
        },
        KitDefinition("ind-split", KitCategory.HERO, "SPLIT // 02", "Feature Split Block", "Spec card paired with wireframe node schematic") { tokens, cx, cy ->
            val dark = isDarkSurface(tokens.surfaceHex)
            val border = if (dark) "#3F3F46" else "#D4D4D8"
            val r = min(tokens.radius, 6f)
            listOf(
                SceneNode(
                    id = VectorMath.uid("ind"), name = "Split Spec Card", type = NodeType.CARD,
                    kitId = "ind-card-surface", tokenBound = true,
                    x = (cx - 168f).roundToInt().toFloat(), y = (cy - 84f).roundToInt().toFloat(),
                    width = 184f, height = 168f, fill = FillValue(tokens.surfaceHex), strokeHex = border, strokeWidth = 1.5f,
                    cornerRadius = r, cardEyebrow = "MODULE // 01", cardTitle = "Zero-latency sync",
                    cardSubtitle = "Deterministic vector graphs with sub-frame state recovery.", cardAction = "READ DOCS ->"
                ),
                SceneNode(
                    id = VectorMath.uid("ind"), name = "Schematic Frame", type = NodeType.RECT,
                    kitId = "ind-panel-muted", tokenBound = true,
                    x = (cx + 26f).roundToInt().toFloat(), y = (cy - 84f).roundToInt().toFloat(),
                    width = 142f, height = 168f, fill = FillValue(if (dark) "#111214" else "#E4E4E7"),
                    strokeHex = border, strokeWidth = 1.5f, cornerRadius = r, staggerMs = 30L
                ),
                SceneNode(
                    id = VectorMath.uid("ind"), name = "Schematic Signal Node", type = NodeType.RECT,
                    kitId = "ind-cta-primary", tokenBound = true,
                    x = (cx + 44f).roundToInt().toFloat(), y = (cy - 54f).roundToInt().toFloat(),
                    width = 106f, height = 44f, fill = FillValue(tokens.primaryHex), cornerRadius = r, staggerMs = 60L
                ),
                SceneNode(
                    id = VectorMath.uid("ind"), name = "Schematic Status Bar", type = NodeType.RECT,
                    kitId = "ind-bar-muted", tokenBound = true,
                    x = (cx + 44f).roundToInt().toFloat(), y = (cy + 8f).roundToInt().toFloat(),
                    width = 106f, height = 52f, fill = FillValue(if (dark) "#27272A" else "#FFFFFF"),
                    strokeHex = border, strokeWidth = 1f, cornerRadius = r, staggerMs = 90L
                )
            )
        },
        KitDefinition("ind-metrics", KitCategory.METRICS, "KPI // 03", "Telemetry Metric Grid", "3-up operational counters (500K+, 99.99%, 24/7)") { tokens, cx, cy ->
            val dark = isDarkSurface(tokens.surfaceHex)
            val border = if (dark) "#3F3F46" else "#D4D4D8"
            val r = min(tokens.radius, 6f)
            val cols = listOf(
                Triple("01 · USERS", "500K+", "Active nodes (+12%)"),
                Triple("02 · SLA", "99.99%", "Enterprise uptime"),
                Triple("03 · OPS", "24/7", "Global coverage")
            )
            cols.mapIndexed { i, col ->
                SceneNode(
                    id = VectorMath.uid("ind"), name = "Metric · ${col.second}", type = NodeType.CARD,
                    kitId = "ind-card-surface", tokenBound = true,
                    x = (cx - 168f + i * 114f).roundToInt().toFloat(), y = (cy - 68f).roundToInt().toFloat(),
                    width = 108f, height = 136f, fill = FillValue(tokens.surfaceHex),
                    strokeHex = if (i == 1) tokens.primaryHex else border, strokeWidth = if (i == 1) 1.5f else 1.25f,
                    cornerRadius = r, cardEyebrow = col.first, cardTitle = col.second,
                    cardSubtitle = col.third, cardAction = "LIVE", staggerMs = i * 40L
                )
            }
        },
        KitDefinition("ind-pricing", KitCategory.PRICING, "TIERS // 04", "Industrial Pricing Ladder", "Starter $29/mo + highlighted Pro $79/mo tier") { tokens, cx, cy ->
            val dark = isDarkSurface(tokens.surfaceHex)
            val border = if (dark) "#3F3F46" else "#D4D4D8"
            val r = min(tokens.radius, 6f)
            listOf(
                SceneNode(
                    id = VectorMath.uid("ind"), name = "Starter Tier", type = NodeType.CARD,
                    kitId = "ind-card-surface", tokenBound = true,
                    x = (cx - 168f).roundToInt().toFloat(), y = (cy - 88f).roundToInt().toFloat(),
                    width = 162f, height = 176f, fill = FillValue(tokens.surfaceHex), strokeHex = border, strokeWidth = 1.5f,
                    cornerRadius = r, cardEyebrow = "01 // STARTER", cardTitle = "$29 / mo",
                    cardSubtitle = "5 team seats · 50GB telemetry · Webhook API", cardAction = "SELECT TIER ->"
                ),
                SceneNode(
                    id = VectorMath.uid("ind"), name = "Pro Tier", type = NodeType.CARD,
                    kitId = "ind-card-highlight", tokenBound = true,
                    x = (cx + 6f).roundToInt().toFloat(), y = (cy - 88f).roundToInt().toFloat(),
                    width = 162f, height = 176f, fill = FillValue(tokens.surfaceHex), strokeHex = tokens.primaryHex, strokeWidth = 2f,
                    cornerRadius = r, cardEyebrow = "02 // PRO", cardTitle = "$79 / mo",
                    cardSubtitle = "Unlimited seats · 99.99% SLA · Dedicated runners", cardAction = "DEPLOY PRO ->",
                    cardMeta = "POPULAR", staggerMs = 50L
                )
            )
        },
        KitDefinition("ind-command", KitCategory.CONTROLS, "INPUT // 05", "Command Input & Trigger", "Monospace work email field + safety trigger") { tokens, cx, cy ->
            val dark = isDarkSurface(tokens.surfaceHex)
            val border = if (dark) "#3F3F46" else "#D4D4D8"
            val r = min(tokens.radius, 6f)
            listOf(
                SceneNode(
                    id = VectorMath.uid("ind"), name = "Telemetry Email Field", type = NodeType.CARD,
                    kitId = "ind-card-surface", tokenBound = true,
                    x = (cx - 164f).roundToInt().toFloat(), y = (cy - 24f).roundToInt().toFloat(),
                    width = 212f, height = 48f, fill = FillValue(tokens.surfaceHex), strokeHex = border, strokeWidth = 1.5f,
                    cornerRadius = r, cardTitle = "ops@acme-sys.io"
                ),
                SceneNode(
                    id = VectorMath.uid("ind"), name = "Deploy CTA", type = NodeType.CARD,
                    kitId = "ind-cta-primary", tokenBound = true,
                    x = (cx + 56f).roundToInt().toFloat(), y = (cy - 24f).roundToInt().toFloat(),
                    width = 108f, height = 48f, fill = FillValue(tokens.primaryHex), cornerRadius = r,
                    cardTitle = "DEPLOY", cardAction = "->", staggerMs = 40L
                )
            )
        },
        KitDefinition("ind-tabs", KitCategory.CONTROLS, "TABS // 06", "Telemetry Tab Switcher", "Sharp 4px mode selector rail") { tokens, cx, cy ->
            val dark = isDarkSurface(tokens.surfaceHex)
            val border = if (dark) "#3F3F46" else "#D4D4D8"
            val r = min(tokens.radius, 6f)
            listOf(
                SceneNode(
                    id = VectorMath.uid("ind"), name = "Tab Rail", type = NodeType.RECT,
                    kitId = "ind-panel-muted", tokenBound = true,
                    x = (cx - 140f).roundToInt().toFloat(), y = (cy - 24f).roundToInt().toFloat(),
                    width = 280f, height = 48f, fill = FillValue(if (dark) "#111214" else "#E4E4E7"),
                    strokeHex = border, strokeWidth = 1.5f, cornerRadius = r
                ),
                SceneNode(
                    id = VectorMath.uid("ind"), name = "Active Spec Tab", type = NodeType.CARD,
                    kitId = "ind-cta-primary", tokenBound = true,
                    x = (cx - 134f).roundToInt().toFloat(), y = (cy - 18f).roundToInt().toFloat(),
                    width = 96f, height = 36f, fill = FillValue(tokens.primaryHex),
                    cornerRadius = maxOf(2f, r - 1f), cardTitle = "SPEC // 01"
                )
            )
        },
        KitDefinition("shape-starburst", KitCategory.SHAPES, "MARK // 07", "12-Tooth Calibration Seal", "Precision stamped gear/badge vector") { tokens, cx, cy ->
            listOf(
                SceneNode(
                    id = VectorMath.uid("star"), name = "12-Tooth Seal", type = NodeType.STAR,
                    kitId = "ind-cta-primary", tokenBound = true,
                    x = (cx - 56f).roundToInt().toFloat(), y = (cy - 56f).roundToInt().toFloat(),
                    width = 112f, height = 112f, fill = FillValue(tokens.primaryHex),
                    pointsCount = 12, innerRadius = 0.68f
                )
            )
        },
        KitDefinition("shape-blob", KitCategory.SHAPES, "FLUID // 08", "Machined Organic Blob", "7-lobe Bezier metaball accent") { _, cx, cy ->
            listOf(
                SceneNode(
                    id = VectorMath.uid("blob"), name = "Organic Blob", type = NodeType.BLOB,
                    tokenBound = false, x = (cx - 64f).roundToInt().toFloat(), y = (cy - 64f).roundToInt().toFloat(),
                    width = 128f, height = 128f, fill = FillValue("#8E9299"), opacity = 0.92f,
                    anchors = VectorMath.generateBlobAnchors(128f, 128f, 7, 2.1f), closed = true
                )
            )
        }
    )

    fun applyTokensToScene(nodes: List<SceneNode>, tokens: DesignTokens): List<SceneNode> {
        val dark = isDarkSurface(tokens.surfaceHex)
        val border = if (dark) "#3F3F46" else "#D4D4D8"
        return nodes.map { node ->
            if (!node.tokenBound) return@map node
            when (node.kitId) {
                "ind-cta-primary", "kit-button", "kit-toggle-track" ->
                    node.copy(fill = FillValue(tokens.primaryHex), cornerRadius = tokens.radius)
                "ind-card-highlight" ->
                    node.copy(fill = FillValue(tokens.surfaceHex), strokeHex = tokens.primaryHex, cornerRadius = tokens.radius)
                "ind-card-surface", "kit-card", "kit-input" ->
                    node.copy(
                        fill = FillValue(tokens.surfaceHex),
                        strokeHex = if (node.strokeHex != "transparent") border else "transparent",
                        cornerRadius = tokens.radius
                    )
                "ind-cta-ghost", "ind-bar-muted" ->
                    node.copy(fill = FillValue(if (dark) "#27272A" else "#E4E4E7"), strokeHex = border, cornerRadius = tokens.radius)
                "ind-panel-muted" ->
                    node.copy(fill = FillValue(if (dark) "#111214" else "#E4E4E7"), strokeHex = border, cornerRadius = tokens.radius)
                else -> if (node.type == NodeType.STAR) node.copy(fill = FillValue(tokens.primaryHex)) else node
            }
        }
    }

    /**
     * Default welcome board: 390 x 700 portrait on the dark paper, composed like a small
     * poster. Warm gradient orb top right, two-line headline with the second word in amber,
     * a one-line how-to, then the sample card beside the pulsing lilac pebble and a small
     * spark. All content stays above world y 540 so the bottom chrome never covers it
     * on landing. Three layers carry motion keyframes (both headline lines slide in, the pebble
     * pulses) so Play shows motion straight away.
     */
    fun createInitialScene(tokens: DesignTokens): List<SceneNode> = listOf(
        SceneNode(
            id = VectorMath.uid("orb"), name = "Amber Orb", type = NodeType.ELLIPSE,
            x = 248f, y = 36f, width = 136f, height = 136f,
            fill = FillValue(
                solidHex = "#F59E0B",
                radial = RadialGradientFill(
                    stops = listOf(
                        GradientStop(0f, "#FDE68A"),
                        GradientStop(0.48f, "#F59E0B"),
                        GradientStop(1f, "#C2410C")
                    ),
                    cx = 0.36f, cy = 0.3f, radius = 0.78f
                )
            ),
            staggerMs = 0L
        ),
        SceneNode(
            id = VectorMath.uid("blob"), name = "Lilac Pebble", type = NodeType.BLOB,
            x = 262f, y = 370f, width = 106f, height = 150f, fill = FillValue("#E2B6F6"),
            opacity = 0.95f, anchors = VectorMath.generateBlobAnchors(106f, 150f, 6, 2.4f),
            closed = true,
            keyframes = mapOf(
                KeyframeProperty.SCALE to listOf(
                    Keyframe(VectorMath.uid("kf"), 0L, 0.97f, EasingType.SPRING),
                    Keyframe(VectorMath.uid("kf"), 1100L, 1.05f, EasingType.SPRING),
                    Keyframe(VectorMath.uid("kf"), 2200L, 0.97f, EasingType.SPRING)
                )
            ),
            staggerMs = 0L
        ),
        SceneNode(
            id = VectorMath.uid("kicker"), name = "Studio Kicker", type = NodeType.TEXT,
            x = 30f, y = 54f, width = 210f, height = 20f, fill = FillValue(tokens.primaryHex),
            text = "INK STUDIO", fontSize = 11.5f, fontWeight = 700, letterSpacingEm = 0.24f
        ),
        SceneNode(
            id = VectorMath.uid("heading"), name = "Headline Ink", type = NodeType.TEXT,
            x = 30f, y = 106f, width = 260f, height = 66f, fill = FillValue(tokens.inkHex),
            text = "Make it", fontSize = 54f, fontWeight = 700, lineHeightMultiplier = 1.05f,
            keyframes = mapOf(
                KeyframeProperty.Y to listOf(
                    Keyframe(VectorMath.uid("kf"), 0L, 120f, EasingType.EXPO_OUT),
                    Keyframe(VectorMath.uid("kf"), 650L, 106f, EasingType.EXPO_OUT)
                )
            ),
            staggerMs = 40L
        ),
        SceneNode(
            id = VectorMath.uid("heading_accent"), name = "Headline Amber", type = NodeType.TEXT,
            x = 30f, y = 164f, width = 220f, height = 66f, fill = FillValue(tokens.primaryHex),
            text = "move.", fontSize = 54f, fontWeight = 700, lineHeightMultiplier = 1.05f,
            keyframes = mapOf(
                KeyframeProperty.Y to listOf(
                    Keyframe(VectorMath.uid("kf"), 0L, 178f, EasingType.EXPO_OUT),
                    Keyframe(VectorMath.uid("kf"), 650L, 164f, EasingType.EXPO_OUT)
                )
            ),
            staggerMs = 90L
        ),
        SceneNode(
            id = VectorMath.uid("subtitle"), name = "Starter Subtitle", type = NodeType.TEXT,
            x = 30f, y = 248f, width = 292f, height = 44f, fill = FillValue("#A1A1AA"),
            text = "Tap a layer to edit it. Press Play to preview the motion.",
            fontSize = 13f, fontWeight = 400, lineHeightMultiplier = 1.45f, staggerMs = 50L
        ),
        SceneNode(
            id = VectorMath.uid("card"), name = "Weekly report", type = NodeType.CARD,
            x = 24f, y = 340f, width = 220f, height = 180f, fill = FillValue(tokens.surfaceHex),
            strokeHex = "#3F3F46", strokeWidth = 1.25f, cornerRadius = 16f,
            cardEyebrow = "STARTER CARD", cardTitle = "Weekly report",
            cardSubtitle = "Your highlights, summarised every Monday morning.",
            cardAction = "View report ->", staggerMs = 60L
        ),
        SceneNode(
            id = VectorMath.uid("spark"), name = "Amber Spark", type = NodeType.STAR,
            x = 346f, y = 332f, width = 26f, height = 26f, fill = FillValue(tokens.primaryHex),
            sides = 5, pointsCount = 5, innerRadius = 0.45f
        )
    )

    fun createTemplateScene(template: BoardTemplate, tokens: DesignTokens, artboardId: String): List<SceneNode> {
        val raw = when (template) {
            BoardTemplate.BLANK -> emptyList()
            BoardTemplate.STARTER -> createInitialScene(tokens)
            BoardTemplate.MOBILE_APP -> listOf(
                SceneNode(
                    id = VectorMath.uid("badge"), name = "App Eyebrow", type = NodeType.TEXT,
                    x = 28f, y = 84f, width = 220f, height = 22f, fill = FillValue("#638BFF"),
                    text = "N E W   R E L E A S E", fontSize = 11f, fontWeight = 600
                ),
                SceneNode(
                    id = VectorMath.uid("hero"), name = "Hero Title", type = NodeType.TEXT,
                    x = 28f, y = 116f, width = 336f, height = 96f, fill = FillValue(tokens.inkHex),
                    text = "Ship fluid\ninterfaces.", fontSize = 40f, fontWeight = 700,
                    keyframes = mapOf(
                        KeyframeProperty.Y to listOf(
                            Keyframe(VectorMath.uid("kf"), 0L, 134f, EasingType.EXPO_OUT),
                            Keyframe(VectorMath.uid("kf"), 600L, 116f, EasingType.EXPO_OUT)
                        )
                    )
                ),
                SceneNode(
                    id = VectorMath.uid("copy"), name = "Hero Subtitle", type = NodeType.TEXT,
                    x = 28f, y = 224f, width = 330f, height = 46f, fill = FillValue("#A1A1AA"),
                    text = "Compose real motion, typography, and interactive cards in one place.",
                    fontSize = 14f, fontWeight = 400
                ),
                SceneNode(
                    id = VectorMath.uid("panel"), name = "Feature Card", type = NodeType.CARD,
                    kitId = "kit-card", tokenBound = true,
                    x = 28f, y = 304f, width = 337f, height = 190f, fill = FillValue(tokens.surfaceHex),
                    strokeHex = "#3F3F46", strokeWidth = 1.25f,
                    cornerRadius = 16f, cardTitle = "Design tokens",
                    cardSubtitle = "Update colors and radius once to restyle every card on the board.",
                    cardAction = "Explore kits ->", staggerMs = 60L
                ),
                SceneNode(
                    id = VectorMath.uid("cta"), name = "Primary CTA", type = NodeType.RECT,
                    x = 28f, y = 524f, width = 337f, height = 54f, fill = FillValue("#638BFF"),
                    cornerRadius = 14f
                ),
                SceneNode(
                    id = VectorMath.uid("cta_label"), name = "CTA Label", type = NodeType.TEXT,
                    x = 28f, y = 540f, width = 337f, height = 24f, fill = FillValue("#FFFFFF"),
                    text = "Get started", fontSize = 15f, fontWeight = 700
                )
            )
            BoardTemplate.SOCIAL_POSTER -> listOf(
                SceneNode(
                    id = VectorMath.uid("poster_bg"), name = "Poster Backdrop", type = NodeType.RECT,
                    x = 64f, y = 64f, width = 952f, height = 1222f, fill = FillValue(tokens.surfaceHex),
                    strokeHex = "#3F3F46", strokeWidth = 3f, cornerRadius = 36f
                ),
                SceneNode(
                    id = VectorMath.uid("poster_orb"), name = "Accent Orb", type = NodeType.BLOB,
                    x = 560f, y = 160f, width = 400f, height = 400f, fill = FillValue(tokens.primaryHex),
                    opacity = 0.88f, anchors = VectorMath.generateBlobAnchors(400f, 400f, 7, 2.2f),
                    closed = true,
                    keyframes = mapOf(
                        KeyframeProperty.SCALE to listOf(
                            Keyframe(VectorMath.uid("kf"), 0L, 0.94f, EasingType.SPRING),
                            Keyframe(VectorMath.uid("kf"), 1200L, 1.06f, EasingType.SPRING),
                            Keyframe(VectorMath.uid("kf"), 2400L, 0.94f, EasingType.SPRING)
                        )
                    )
                ),
                SceneNode(
                    id = VectorMath.uid("poster_tag"), name = "Poster Kicker", type = NodeType.TEXT,
                    x = 124f, y = 150f, width = 460f, height = 40f, fill = FillValue(tokens.primaryHex),
                    text = "I N K   S T U D I O   ·   2 0 2 6", fontSize = 24f, fontWeight = 600
                ),
                SceneNode(
                    id = VectorMath.uid("poster_title"), name = "Poster Headline", type = NodeType.TEXT,
                    x = 124f, y = 740f, width = 820f, height = 260f, fill = FillValue(tokens.inkHex),
                    text = "Design that\nmoves with\nintent.", fontSize = 84f, fontWeight = 700
                ),
                SceneNode(
                    id = VectorMath.uid("poster_sub"), name = "Poster Footer", type = NodeType.TEXT,
                    x = 124f, y = 1140f, width = 760f, height = 60f, fill = FillValue("#A1A1AA"),
                    text = "Crafted locally on Android · Export PNG, SVG & motion.", fontSize = 28f, fontWeight = 400
                )
            )
            BoardTemplate.DASHBOARD_CARD -> listOf(
                SceneNode(
                    id = VectorMath.uid("dash_title"), name = "Dashboard Heading", type = NodeType.TEXT,
                    x = 44f, y = 40f, width = 420f, height = 44f, fill = FillValue(tokens.inkHex),
                    text = "Studio Overview", fontSize = 30f, fontWeight = 700
                ),
                SceneNode(
                    id = VectorMath.uid("dash_sub"), name = "Dashboard Date", type = NodeType.TEXT,
                    x = 44f, y = 84f, width = 420f, height = 24f, fill = FillValue("#A1A1AA"),
                    text = "Updated just now · Local workspace", fontSize = 14f, fontWeight = 400
                ),
                SceneNode(
                    id = VectorMath.uid("dash_c1"), name = "Metric Card 1", type = NodeType.CARD,
                    kitId = "kit-card", tokenBound = true,
                    x = 44f, y = 136f, width = 344f, height = 160f, fill = FillValue(tokens.surfaceHex),
                    strokeHex = "#3F3F46", strokeWidth = 1.25f, cornerRadius = 14f,
                    cardTitle = "12,480", cardSubtitle = "Monthly active frames rendered", cardAction = "+18.4% ->"
                ),
                SceneNode(
                    id = VectorMath.uid("dash_c2"), name = "Metric Card 2", type = NodeType.CARD,
                    kitId = "kit-card", tokenBound = true,
                    x = 412f, y = 136f, width = 344f, height = 160f, fill = FillValue(tokens.surfaceHex),
                    strokeHex = "#3F3F46", strokeWidth = 1.25f, cornerRadius = 14f,
                    cardTitle = "98.6%", cardSubtitle = "On-target 60fps playback", cardAction = "Inspect ->"
                ),
                SceneNode(
                    id = VectorMath.uid("dash_bar"), name = "Summary Banner", type = NodeType.RECT,
                    x = 44f, y = 324f, width = 712f, height = 144f, fill = FillValue(tokens.surfaceHex),
                    strokeHex = "#3DBCAA", strokeWidth = 1.5f, cornerRadius = 14f
                ),
                SceneNode(
                    id = VectorMath.uid("dash_bar_label"), name = "Banner Text", type = NodeType.TEXT,
                    x = 72f, y = 376f, width = 620f, height = 36f, fill = FillValue(tokens.inkHex),
                    text = "Drop any chart or table block here from Kits.", fontSize = 18f, fontWeight = 600
                )
            )
        }
        return raw.map { it.copy(artboardId = artboardId) }
    }
}
