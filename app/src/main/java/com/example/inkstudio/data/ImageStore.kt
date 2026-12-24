package com.example.inkstudio.data

import android.content.Context
import android.net.Uri
import java.io.File

/** Copies a picked photo into app storage so its URI stays readable after a restart. */
object ImageStore {
    fun copyToAppStorage(context: Context, uriString: String): String? {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file") return uriString

        val resolver = context.contentResolver
        val mime = runCatching { resolver.getType(uri) }.getOrNull()
        val extension = when (mime?.lowercase()) {
            "image/jpeg" -> "jpg"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            else -> "png"
        }
        val dir = File(context.filesDir, "images").apply { mkdirs() }
        val file = File(dir, "image-${System.currentTimeMillis()}.$extension")
        return try {
            val input = resolver.openInputStream(uri) ?: return null
            input.use { source ->
                file.outputStream().use { target ->
                    ImportLimits.copyWithLimit(source, target, ImportLimits.MAX_IMAGE_BYTES)
                }
            }
            Uri.fromFile(file).toString()
        } catch (_: Throwable) {
            file.delete()
            null
        }
    }
}
