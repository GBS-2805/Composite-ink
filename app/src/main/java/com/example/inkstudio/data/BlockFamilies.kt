package com.example.inkstudio.data

import com.example.inkstudio.model.BrandId
import com.example.inkstudio.model.CatalogueItem

/**
 * The visual family a catalogue block renders as on the native canvas.
 *
 * The web bench has a long switch with special cases plus brand previews.
 * Native groups those branches into renderer families, so every catalogue
 * item has exactly one real renderer and none reaches the generic card.
 */
enum class BlockFamily {
    TEXT,
    CONTROL,
    NAVIGATION,
    DATA,
    FORM,
    OVERLAY,
    SECTION,
    MEDIA,
    AGENT,
    TIMELINE,
    NOT_FOUND,
    UNKNOWN
}

private val EXACT_FAMILIES: Map<String, BlockFamily> = mapOf(
    "reactbits-split-text" to BlockFamily.TEXT,
    "reactbits-blur-text" to BlockFamily.TEXT,
    "reactbits-shiny-text" to BlockFamily.TEXT,
    "beui-button-base" to BlockFamily.CONTROL,
    "bencho-heat-word" to BlockFamily.CONTROL,
    "bencho-like" to BlockFamily.CONTROL,
    "bencho-signature" to BlockFamily.CONTROL,
    "bencho-liq-toggle" to BlockFamily.CONTROL,
    "bencho-drag-ball" to BlockFamily.CONTROL,
    "bencho-wake-slider" to BlockFamily.CONTROL,
    "beui-tabs" to BlockFamily.NAVIGATION,
    "beui-command-palette" to BlockFamily.NAVIGATION,
    "beui-project-folder" to BlockFamily.NAVIGATION,
    "reactbits-dock" to BlockFamily.NAVIGATION,
    "blocksso-command-menu-04" to BlockFamily.NAVIGATION,
    "blocksso-stats-01" to BlockFamily.DATA,
    "blocksso-table-01" to BlockFamily.DATA,
    "blocksso-login-01" to BlockFamily.FORM,
    "blocksso-file-upload-01" to BlockFamily.FORM,
    "blocksso-dialog-01" to BlockFamily.OVERLAY,
    "beui-timeline" to BlockFamily.TIMELINE
)

/**
 * Maps a catalogue item to its native renderer family.
 *
 * The order is deliberate. A specific word such as "table" must win before a
 * broad word such as "block", and an exact id must win over every word.
 */
fun blockFamilyFor(item: CatalogueItem): BlockFamily {
    val id = item.id.lowercase()
    val category = item.category.lowercase()

    EXACT_FAMILIES[id]?.let { return it }

    fun hasAny(vararg words: String): Boolean =
        words.any { word -> id.contains(word) || category.contains(word) }

    return when {
        hasAny("not-found", "404") -> BlockFamily.NOT_FOUND
        hasAny("agent", "chat", "ai-", "assistant") -> BlockFamily.AGENT
        hasAny("timeline") -> BlockFamily.TIMELINE
        hasAny("dialog", "modal", "popover", "sheet", "drawer", "tooltip", "overlay") ->
            BlockFamily.OVERLAY
        hasAny("login", "upload", "form", "input", "select", "picker", "onboarding", "password", "auth") ->
            BlockFamily.FORM
        hasAny(
            "table", "grid-list", "dashboard", "stats", "chart", "data", "metric",
            "analytics", "order-book", "heatmap", "sparkline"
        ) -> BlockFamily.DATA
        hasAny("tab", "dock", "sidebar", "command", "menu", "folder", "nav", "breadcrumb", "pagination") ->
            BlockFamily.NAVIGATION
        hasAny(
            "text", "type", "heading", "word", "split", "blur", "shiny", "marquee",
            "scramble", "decrypt", "glitch", "gradient-text"
        ) -> BlockFamily.TEXT
        hasAny(
            "background", "gradient", "particle", "shader", "3d", "image", "video",
            "audio", "sound", "cursor", "trail", "wave", "orb", "sphere", "grid",
            "noise", "aurora", "metaball", "liquid", "starfield", "galaxy"
        ) -> BlockFamily.MEDIA
        hasAny("hero", "pricing", "card", "section", "page", "block", "landing", "footer", "header", "cta", "feature", "testimonial", "banner") ->
            BlockFamily.SECTION
        hasAny("button", "toggle", "slider", "like", "press", "hover", "drag", "swipe", "slide", "ripple", "switch", "check", "radio", "knob") ->
            BlockFamily.CONTROL
        else -> when (item.brand) {
            BrandId.bencho -> BlockFamily.CONTROL
            BrandId.beui -> BlockFamily.SECTION
            BrandId.reactbits -> BlockFamily.TEXT
            BrandId.blocksso -> BlockFamily.SECTION
        }
    }
}
