package com.example.inkstudio.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Local demo assets for the Asset Yard Drive tab. They need no Google account
 * and no network: files live in assets/drive-samples and go through the same
 * placement path as Drive files (tap to add, hold and drag to the canvas).
 */
object DriveSamples {
    const val PREFIX = "local-demo-"
    const val ASSET_DIR = "drive-samples"

    val items: List<DriveItem> = listOf(
        DriveItem(PREFIX + "star", "Demo Star.svg", "image/svg+xml", sizeBytes = 320L),
        DriveItem(PREFIX + "badge", "Demo Badge.svg", "image/svg+xml", sizeBytes = 420L),
        DriveItem(PREFIX + "heart", "Demo Heart.svg", "image/svg+xml", sizeBytes = 380L),
        DriveItem(PREFIX + "smiley", "Demo Smiley.png", "image/png", sizeBytes = 4096L)
    )

    internal fun fileName(item: DriveItem): String =
        "${item.id}.${item.extension.ifBlank { "svg" }}"

    /** Reads the sample file bytes from the APK assets. */
    suspend fun bytes(context: Context, item: DriveItem): ByteArray = withContext(Dispatchers.IO) {
        context.assets.open("$ASSET_DIR/${fileName(item)}").use { it.readBytes() }
    }

    /** Only raster samples have a thumbnail; SVG tiles show their badge. */
    suspend fun thumbnail(context: Context, item: DriveItem): ByteArray? =
        if (item.kind == DriveAssetKind.IMAGE) runCatching { bytes(context, item) }.getOrNull() else null
}
