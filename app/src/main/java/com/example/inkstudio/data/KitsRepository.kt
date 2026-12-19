package com.example.inkstudio.data

import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.EasingType
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.Keyframe
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.NodeType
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
        spacing = 12f
    )

    val COLOR_SYSTEMS = listOf(
        STARTER_TOKENS,
        DesignTokens("Hazard Amber", "#EB631B", "#F59E0B", "#F4F4F5", "#111214", "#52525B", 4f, 12f),
        DesignTokens("Blueprint Mono", "#3B82F6", "#0EA5E9", "#0F172A", "#F8FAFC", "#64748B", 4f, 12f),
        DesignTokens("Obsidian Cream", "#EB631B", "#2563EB", "#F4EFE6", "#18181B", "#71717A", 16f, 16f)
    )

    /**
     * Board (1), Phone (11), Tablet (4), Laptop (2), Canvas & Print (6) — 24 presets.
     * Device presets use real models and their true logical screen size: pt on iOS,
     * dp on Android, default scaled points on macOS. Their frame comes from DeviceFrames.
     */
    val ARTBOARD_PRESETS = listOf(
        Artboard("ab-first", "My first board", 0f, 0f, 390f, 700f, "transparent", "Board", listOf("board")),
        Artboard("ab-iphone-15-pro", "iPhone 15 Pro", 0f, 0f, 393f, 852f, "transparent", "Phone", listOf("phone", "iphone"), device = "iphone-15-pro"),
        Artboard("ab-iphone-15-pro-max", "iPhone 15 Pro Max", 0f, 0f, 430f, 932f, "transparent", "Phone", listOf("phone", "iphone"), device = "iphone-15-pro-max"),
        Artboard("ab-iphone-16", "iPhone 16", 0f, 0f, 393f, 852f, "transparent", "Phone", listOf("phone", "iphone"), device = "iphone-16"),
        Artboard("ab-iphone-16-pro", "iPhone 16 Pro", 0f, 0f, 402f, 874f, "transparent", "Phone", listOf("phone", "iphone"), device = "iphone-16-pro"),
        Artboard("ab-iphone-16-pro-max", "iPhone 16 Pro Max", 0f, 0f, 440f, 956f, "transparent", "Phone", listOf("phone", "iphone"), device = "iphone-16-pro-max"),
        Artboard("ab-pixel-8", "Google Pixel 8", 0f, 0f, 412f, 915f, "transparent", "Phone", listOf("phone", "pixel"), device = "pixel-8"),
        Artboard("ab-pixel-9", "Google Pixel 9", 0f, 0f, 412f, 923f, "transparent", "Phone", listOf("phone", "pixel"), device = "pixel-9"),
        Artboard("ab-galaxy-s24", "Samsung Galaxy S24", 0f, 0f, 360f, 780f, "transparent", "Phone", listOf("phone", "samsung"), device = "galaxy-s24"),
        Artboard("ab-galaxy-s25", "Samsung Galaxy S25", 0f, 0f, 360f, 780f, "transparent", "Phone", listOf("phone", "samsung"), device = "galaxy-s25"),
        Artboard("ab-galaxy-z-flip7", "Samsung Galaxy Z Flip7", 0f, 0f, 360f, 840f, "transparent", "Phone", listOf("phone", "samsung", "flip"), device = "galaxy-z-flip7"),
        Artboard("ab-galaxy-z-flip7-cover", "Samsung Galaxy Z Flip7 Cover", 0f, 0f, 361f, 399f, "transparent", "Phone", listOf("phone", "samsung", "flip"), device = "galaxy-z-flip7-cover"),
        Artboard("ab-ipad-pro-11", "iPad Pro 11-inch (M4)", 0f, 0f, 834f, 1210f, "transparent", "Tablet", listOf("tablet", "ipad"), device = "ipad-pro-11-m4"),
        Artboard("ab-ipad-pro-11-landscape", "iPad Pro 11-inch (M4) Landscape", 0f, 0f, 1210f, 834f, "transparent", "Tablet", listOf("tablet", "ipad"), device = "ipad-pro-11-m4-landscape"),
        Artboard("ab-galaxy-tab-s9", "Samsung Galaxy Tab S9", 0f, 0f, 800f, 1280f, "transparent", "Tablet", listOf("tablet", "samsung"), device = "galaxy-tab-s9"),
        Artboard("ab-galaxy-tab-s9-landscape", "Samsung Galaxy Tab S9 Landscape", 0f, 0f, 1280f, 800f, "transparent", "Tablet", listOf("tablet", "samsung"), device = "galaxy-tab-s9-landscape"),
        Artboard("ab-macbook-air-13", "MacBook Air 13-inch (M3)", 0f, 0f, 1470f, 956f, "transparent", "Laptop", listOf("laptop", "macbook"), device = "macbook-air-13-m3"),
        Artboard("ab-macbook-pro-14", "MacBook Pro 14-inch (M3)", 0f, 0f, 1512f, 982f, "transparent", "Laptop", listOf("laptop", "macbook"), device = "macbook-pro-14-m3"),
        Artboard("ab-square", "Square", 0f, 0f, 512f, 512f, "transparent", "Canvas & Print", listOf("canvas", "square")),
        Artboard("ab-poster", "Poster", 0f, 0f, 1080f, 1080f, "transparent", "Canvas & Print", listOf("print", "poster")),
        Artboard("ab-story", "Story", 0f, 0f, 1080f, 1920f, "transparent", "Canvas & Print", listOf("social", "story")),
        Artboard("ab-feed", "Feed post", 0f, 0f, 1080f, 1350f, "transparent", "Canvas & Print", listOf("social", "feed")),
        Artboard("ab-a4", "A4 print", 0f, 0f, 595f, 842f, "transparent", "Canvas & Print", listOf("print", "a4")),
        Artboard("ab-banner", "Banner", 0f, 0f, 1500f, 500f, "transparent", "Canvas & Print", listOf("web", "banner"))
    )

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

    fun createInitialScene(tokens: DesignTokens): List<SceneNode> = listOf(
        SceneNode(
            id = VectorMath.uid("kicker"), name = "System Kicker", type = NodeType.TEXT,
            x = 44f, y = 112f, width = 260f, height = 24f, fill = FillValue(tokens.primaryHex),
            text = "M Y   D E S I G N   S Y S T E M", fontSize = 13f, fontWeight = 600
        ),
        SceneNode(
            id = VectorMath.uid("heading"), name = "First board", type = NodeType.TEXT,
            x = 44f, y = 148f, width = 280f, height = 54f, fill = FillValue(tokens.surfaceHex),
            text = "First board", fontSize = 42f, fontWeight = 700,
            keyframes = mapOf(
                KeyframeProperty.Y to listOf(
                    Keyframe(VectorMath.uid("kf"), 0L, 160f, EasingType.EXPO_OUT),
                    Keyframe(VectorMath.uid("kf"), 650L, 148f, EasingType.EXPO_OUT)
                )
            ),
            staggerMs = 40L
        ),
        SceneNode(
            id = VectorMath.uid("card"), name = "Weekly report", type = NodeType.CARD,
            kitId = "kit-card", tokenBound = true,
            x = 24f, y = 344f, width = 204f, height = 158f, fill = FillValue(tokens.surfaceHex),
            cornerRadius = tokens.radius, cardTitle = "Weekly report",
            cardSubtitle = "Your highlights, summarised every Monday morning.",
            cardAction = "View report ->", staggerMs = 60L
        ),
        SceneNode(
            id = VectorMath.uid("blob"), name = "Muted Pebble Blob", type = NodeType.BLOB,
            x = 256f, y = 332f, width = 150f, height = 164f, fill = FillValue("#8E9196"),
            opacity = 0.94f, anchors = VectorMath.generateBlobAnchors(150f, 164f, 6, 2.4f),
            closed = true,
            keyframes = mapOf(
                KeyframeProperty.SCALE to listOf(
                    Keyframe(VectorMath.uid("kf"), 0L, 0.97f, EasingType.SPRING),
                    Keyframe(VectorMath.uid("kf"), 1100L, 1.05f, EasingType.SPRING),
                    Keyframe(VectorMath.uid("kf"), 2200L, 0.97f, EasingType.SPRING)
                )
            )
        )
    )
}
