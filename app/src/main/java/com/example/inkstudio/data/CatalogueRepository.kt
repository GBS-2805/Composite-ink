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
                showIcon = true
            )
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
