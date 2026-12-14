package com.example.inkstudio.data

import android.content.Context
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.BlockFont
import com.example.inkstudio.model.BlockIconName
import com.example.inkstudio.model.BlockShadow
import com.example.inkstudio.model.BlockStyle
import com.example.inkstudio.model.BrandId
import com.example.inkstudio.model.BrandInfo
import com.example.inkstudio.model.CatalogueItem
import com.example.inkstudio.model.StudioBlock
import kotlinx.serialization.json.Json

object CatalogueRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun loadBrands(context: Context): List<BrandInfo> {
        return try {
            val raw = context.assets.open("catalogue_brands.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<BrandInfo>>(raw)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun loadItems(context: Context): List<CatalogueItem> {
        return try {
            val raw = context.assets.open("catalogue_items.json").bufferedReader().use { it.readText() }
            json.decodeFromString<List<CatalogueItem>>(raw)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun defaultStyleFor(item: CatalogueItem): BlockStyle {
        val shortBody = item.description.trim().let {
            if (it.length > 96) it.take(93).trimEnd() + "..." else it
        }
        val iconId = webIconIdFor(item)
        return when (item.brand) {
            BrandId.beui -> BlockStyle(
                title = item.name,
                body = shortBody,
                bgHex = "#18181B",
                surfaceHex = "#27272A",
                inkHex = "#FAFAFA",
                accentHex = "#4F46E5",
                font = BlockFont.SANS,
                size = 15,
                weight = 600,
                tracking = -2,
                radius = 12,
                border = 1,
                shadow = BlockShadow.SOFT,
                icon = BlockIconName.SPARKLES,
                iconId = iconId,
                showIcon = true
            )
            BrandId.reactbits -> BlockStyle(
                title = item.name,
                body = shortBody,
                bgHex = "#050510",
                surfaceHex = "#111126",
                inkHex = "#F5F3FF",
                accentHex = "#8B5CF6",
                font = BlockFont.SANS,
                size = 20,
                weight = 700,
                tracking = -2,
                radius = 16,
                border = 1,
                shadow = BlockShadow.LIFT,
                icon = BlockIconName.ZAP,
                iconId = iconId,
                showIcon = true
            )
            BrandId.blocksso -> BlockStyle(
                title = item.name,
                body = shortBody,
                bgHex = "#F4F4F5",
                surfaceHex = "#FFFFFF",
                inkHex = "#0A0A0A",
                accentHex = "#2563EB",
                font = BlockFont.SANS,
                size = 16,
                weight = 500,
                tracking = -1,
                radius = 12,
                border = 1,
                shadow = BlockShadow.SOFT,
                icon = BlockIconName.LAYERS,
                iconId = iconId,
                showIcon = true
            )
            BrandId.bencho -> BlockStyle(
                title = item.name,
                body = shortBody,
                bgHex = "#1C1B19",
                surfaceHex = "#26241F",
                inkHex = "#F4F0E8",
                accentHex = "#FF5C39",
                font = BlockFont.SANS,
                size = 18,
                weight = 600,
                tracking = -1,
                radius = 16,
                border = 1,
                shadow = BlockShadow.LIFT,
                icon = BlockIconName.POINTER,
                iconId = iconId,
                showIcon = true
            )
        }
    }

    /** A web mark that fits the block, with a safe brand fallback. */
    private fun webIconIdFor(item: CatalogueItem): String {
        val id = item.id.lowercase()
        val category = item.category.lowercase()
        return when {
            id == "beui-button-base" -> "arrow-right"
            id == "beui-tabs" -> "layout-grid"
            id == "beui-timeline" -> "calendar"
            id == "beui-command-palette" -> "search"
            id == "beui-project-folder" -> "folder"
            id == "reactbits-split-text" || id == "reactbits-blur-text" || id == "reactbits-shiny-text" -> "file-text"
            id == "reactbits-dock" -> "layout-grid"
            id == "blocksso-stats-01" -> "trending-up"
            id == "blocksso-login-01" -> "user"
            id == "blocksso-command-menu-04" -> "search"
            id == "blocksso-dialog-01" -> "message-square"
            id == "blocksso-file-upload-01" -> "upload"
            id == "blocksso-table-01" -> "list"
            id == "bencho-like" -> "heart"
            id == "bencho-signature" -> "pencil"
            id == "bencho-liq-toggle" -> "circle-check"
            id == "bencho-drag-ball" -> "circle"
            id == "bencho-heat-word" -> "zap"
            id == "bencho-wake-slider" -> "settings"
            "not-found" in id -> "search"
            "table" in id || "table" in category -> "list"
            "chart" in id || "chart" in category || "stats" in id -> "trending-up"
            "calendar" in id || "date" in id || "timeline" in id -> "calendar"
            "command" in id || "search" in id -> "search"
            "folder" in id -> "folder"
            "upload" in id -> "upload"
            "download" in id -> "download"
            "login" in id || "user" in id || "auth" in id -> "user"
            "dialog" in id || "message" in id || "chat" in id -> "message-square"
            "like" in id || "heart" in id -> "heart"
            "signature" in id || "pencil" in id -> "pencil"
            "toggle" in id -> "circle-check"
            "slider" in id || "settings" in id -> "settings"
            "drag" in id || "ball" in id -> "circle"
            "sound" in id || "audio" in id || "volume" in id -> "volume-2"
            "image" in id || "photo" in id -> "image"
            "video" in id || "film" in id -> "video"
            "play" in id -> "play"
            "code" in id || "terminal" in id -> "code"
            "mail" in id || "inbox" in id -> "mail"
            "lock" in id || "key" in id -> "lock"
            "star" in id -> "star"
            "arrow" in id -> "arrow-right"
            "grid" in id || "layout" in id || "sidebar" in id || "dock" in id || "tab" in id -> "layout-grid"
            "list" in id -> "list"
            "database" in id -> "database"
            "trending" in id -> "trending-up"
            "text" in id || "type" in id || "heading" in id -> "file-text"
            "bell" in id || "notification" in id -> "bell"
            "clock" in id || "time" in id -> "clock"
            "check" in id -> "check"
            else -> when (item.brand) {
                BrandId.beui -> "sparkles"
                BrandId.reactbits -> "zap"
                BrandId.blocksso -> "layers"
                BrandId.bencho -> "mouse-pointer-2"
            }
        }
    }

    fun createStarterBenchBlocks(items: List<CatalogueItem>): List<StudioBlock> {
        val preferredIds = listOf(
            "bencho-heat-word",
            "beui-button-base",
            "reactbits-split-text",
            "bencho-drag-ball"
        )
        val picked = preferredIds.mapNotNull { id -> items.find { it.id == id } }.toMutableList()
        if (picked.isEmpty() && items.isNotEmpty()) {
            picked.addAll(items.take(4))
        }
        return picked.map { item ->
            StudioBlock(
                id = VectorMath.uid("blk"),
                itemId = item.id,
                style = defaultStyleFor(item)
            )
        }
    }
}
