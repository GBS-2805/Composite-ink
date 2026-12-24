package com.example.inkstudio.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

enum class DriveAssetKind(val badge: String) {
    SVG("SVG"),
    IMAGE("IMG"),
    PDF("PDF"),
    AI("AI"),
    FOLDER("DIR"),
    OTHER("FILE")
}

/** One Google Drive file or folder row returned by [DriveAssets]. */
data class DriveItem(
    val id: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long = 0L,
    val modifiedTime: String = "",
    val thumbnailLink: String? = null
) {
    val isFolder: Boolean get() = mimeType == DriveAssets.MIME_FOLDER
    val kind: DriveAssetKind get() = if (isFolder) DriveAssetKind.FOLDER else DriveAssets.kindOf(name, mimeType)
    val placeable: Boolean get() = kind == DriveAssetKind.SVG || kind == DriveAssetKind.IMAGE ||
        kind == DriveAssetKind.PDF || kind == DriveAssetKind.AI
    val title: String get() = name.substringBeforeLast('.').ifBlank { name }
    val extension: String get() = name.substringAfterLast('.', "").lowercase(Locale.US)
    /** True for the built-in demo assets from [DriveSamples]. */
    val isSample: Boolean get() = id.startsWith(DriveSamples.PREFIX)
}

/** A page of Drive items plus the token for the next page, if any. */
data class DrivePage(
    val items: List<DriveItem>,
    val nextPageToken: String? = null
)

/** A folder the user opened, kept for the breadcrumb trail. */
data class DriveFolder(val id: String, val name: String)

/** Active drag from a Drive tile toward the canvas (root dp coordinates). */
data class DriveDragState(val item: DriveItem, val x: Float, val y: Float)

class DriveAuthException(message: String) : Exception(message)
class DriveFetchException(message: String) : Exception(message)

/**
 * Read-only Google Drive REST client for the Asset Yard drive tab.
 *
 * Uses plain HTTPS with an OAuth bearer token from Google Identity
 * (drive.readonly scope). All calls run off the main thread.
 */
object DriveAssets {
    const val SCOPE = "https://www.googleapis.com/auth/drive.readonly"
    const val MIME_FOLDER = "application/vnd.google-apps.folder"
    const val ROOT_ID = "root"
    const val MAX_THUMB_BYTES = 2_000_000L

    /** Overridable in tests so the request/parse path can run against a local server. */
    internal var apiBase: String = "https://www.googleapis.com/drive/v3/files"

    private const val FIELDS = "nextPageToken,files(id,name,mimeType,size,modifiedTime,thumbnailLink)"
    private const val LIST_PARAMS = "supportsAllDrives=true&includeItemsFromAllDrives=true&pageSize=100"
    private const val PLACEABLE =
        "(mimeType contains 'image/' or mimeType = 'application/pdf' or mimeType = 'application/postscript' " +
            "or mimeType = 'application/illustrator' or name contains '.svg' or name contains '.ai')"

    private const val TIMEOUT_MS = 20_000

    private val thumbLock = Any()
    private val thumbCache = LinkedHashMap<String, ByteArray>()

    fun kindOf(name: String, mimeType: String): DriveAssetKind {
        val mime = mimeType.lowercase(Locale.US)
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        return when {
            ext == "svg" || mime == "image/svg+xml" -> DriveAssetKind.SVG
            // Illustrator files that are PDF compatible are often reported as application/pdf,
            // so the extension decides between PDF and AI.
            ext == "ai" || mime == "application/postscript" || mime == "application/illustrator" -> DriveAssetKind.AI
            ext == "pdf" || mime == "application/pdf" -> DriveAssetKind.PDF
            mime.startsWith("image/") || ext in setOf("png", "jpg", "jpeg", "webp", "gif", "bmp") -> DriveAssetKind.IMAGE
            else -> DriveAssetKind.OTHER
        }
    }

    /** Places a value safely inside a single-quoted Drive query string. */
    internal fun escapeQuery(value: String): String =
        value.replace("\\", "\\\\").replace("'", "\\'")

    internal fun filterClause(filter: String): String = when (filter) {
        "svg" -> "mimeType = 'image/svg+xml'"
        "image" -> "(mimeType = 'image/png' or mimeType = 'image/jpeg' or mimeType = 'image/webp' or " +
            "mimeType = 'image/gif' or mimeType = 'image/bmp')"
        "doc" -> "(mimeType = 'application/pdf' or mimeType = 'application/postscript' or " +
            "mimeType = 'application/illustrator' or name contains '.pdf' or name contains '.ai')"
        else -> PLACEABLE
    }

    internal fun buildFolderQuery(folderId: String): String =
        "'${escapeQuery(folderId)}' in parents and mimeType = '$MIME_FOLDER' and trashed = false"

    internal fun buildFolderFilesQuery(folderId: String, filter: String): String =
        "'${escapeQuery(folderId)}' in parents and trashed = false and ${filterClause(filter)}"

    internal fun buildSearchQuery(query: String, filter: String): String =
        "trashed = false and ${filterClause(filter)} and name contains '${escapeQuery(query)}'"

    internal fun buildRecentQuery(filter: String): String =
        "trashed = false and ${filterClause(filter)}"

    internal fun parsePage(json: String): DrivePage {
        val root = JSONObject(json)
        val arr = root.optJSONArray("files")
        val items = ArrayList<DriveItem>(arr?.length() ?: 0)
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                val name = o.optString("name").ifBlank { "Untitled" }
                items += DriveItem(
                    id = id,
                    name = name,
                    mimeType = o.optString("mimeType"),
                    sizeBytes = o.optString("size").toLongOrNull() ?: 0L,
                    modifiedTime = o.optString("modifiedTime"),
                    thumbnailLink = o.optString("thumbnailLink").takeIf { it.isNotBlank() && it != "null" }
                )
            }
        }
        val next = root.optString("nextPageToken").takeIf { it.isNotBlank() && it != "null" }
        return DrivePage(items = items, nextPageToken = next)
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    internal fun filesUrl(query: String, orderBy: String? = null, pageToken: String? = null): String {
        val sb = StringBuilder(apiBase)
        sb.append("?q=").append(encode(query))
        sb.append("&fields=").append(encode(FIELDS))
        sb.append("&").append(LIST_PARAMS)
        if (!orderBy.isNullOrBlank()) sb.append("&orderBy=").append(encode(orderBy))
        if (!pageToken.isNullOrBlank()) sb.append("&pageToken=").append(encode(pageToken))
        return sb.toString()
    }

    /** Lists folders directly inside [folderId]. */
    suspend fun listFolders(token: String, folderId: String): List<DriveItem> = withContext(Dispatchers.IO) {
        val url = filesUrl(buildFolderQuery(folderId), orderBy = "name_natural")
        parsePage(getText(token, url)).items.filter { it.isFolder }
    }

    /** Lists placeable files inside [folderId]. */
    suspend fun listFolderFiles(
        token: String,
        folderId: String,
        filter: String,
        pageToken: String? = null
    ): DrivePage = withContext(Dispatchers.IO) {
        val url = filesUrl(buildFolderFilesQuery(folderId, filter), orderBy = "name_natural", pageToken = pageToken)
        parsePage(getText(token, url))
    }

    /** Searches all of Drive for placeable files whose name contains [query]. */
    suspend fun search(
        token: String,
        query: String,
        filter: String,
        pageToken: String? = null
    ): DrivePage = withContext(Dispatchers.IO) {
        val url = filesUrl(buildSearchQuery(query, filter), orderBy = "modifiedTime desc", pageToken = pageToken)
        parsePage(getText(token, url))
    }

    /** Lists recently modified placeable files across Drive. */
    suspend fun recent(token: String, filter: String, pageToken: String? = null): DrivePage =
        withContext(Dispatchers.IO) {
            val url = filesUrl(buildRecentQuery(filter), orderBy = "modifiedTime desc", pageToken = pageToken)
            parsePage(getText(token, url))
        }

    suspend fun download(token: String, fileId: String, maxBytes: Long): ByteArray = withContext(Dispatchers.IO) {
        val url = "$apiBase/${encode(fileId)}?alt=media&supportsAllDrives=true"
        val conn = open(token, url)
        try {
            val code = conn.responseCode
            if (code == 401) throw DriveAuthException("Drive sign-in expired. Tap Connect Drive again.")
            if (code !in 200..299) throw DriveFetchException(httpError(code, conn))
            if (maxBytes > 0 && conn.contentLengthLong > maxBytes) {
                throw DriveFetchException("That file is larger than ${maxBytes / (1024 * 1024)} MB.")
            }
            conn.inputStream.use { readLimited(it, maxBytes, "That file is too large to place.") }
        } catch (e: DriveAuthException) {
            throw e
        } catch (e: DriveFetchException) {
            throw e
        } catch (e: Exception) {
            throw DriveFetchException("Could not download that file from Drive.")
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Fetches a Drive thumbnail and caches it by file id.
     *
     * thumbnailLink points at lh3.googleusercontent.com and is already
     * authorized, so it is fetched without the bearer token first. If Google
     * asks for credentials (401/403), the request is retried with the token.
     */
    suspend fun thumbnail(token: String, item: DriveItem): ByteArray? {
        val link = item.thumbnailLink ?: return null
        synchronized(thumbLock) { thumbCache[item.id]?.let { return it } }
        return withContext(Dispatchers.IO) {
            runCatching {
                val bytes = fetchThumb(token, link, withAuth = false)
                    ?: fetchThumb(token, link, withAuth = true)
                    ?: return@runCatching null
                synchronized(thumbLock) {
                    if (thumbCache.size > 180) thumbCache.clear()
                    thumbCache[item.id] = bytes
                }
                bytes
            }.getOrNull()
        }
    }

    private fun fetchThumb(token: String, link: String, withAuth: Boolean): ByteArray? {
        val conn = try {
            open(token, link, withAuth)
        } catch (_: Throwable) {
            return null
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.use { readLimited(it, MAX_THUMB_BYTES, "thumb") }
        } catch (_: Throwable) {
            null
        } finally {
            conn.disconnect()
        }
    }

    /** Saves downloaded image bytes into app storage and returns a file URI. */
    fun saveImage(context: Context, item: DriveItem, bytes: ByteArray): String? {
        val ext = when (item.extension) {
            "jpg", "jpeg" -> "jpg"
            "webp" -> "webp"
            "gif" -> "gif"
            "bmp" -> "bmp"
            "png" -> "png"
            else -> when {
                item.mimeType.contains("jpeg") -> "jpg"
                item.mimeType.contains("webp") -> "webp"
                item.mimeType.contains("gif") -> "gif"
                else -> "png"
            }
        }
        val dir = File(context.filesDir, "images").apply { mkdirs() }
        val file = File(dir, "drive-${item.id.take(24).replace(Regex("[^A-Za-z0-9_-]"), "_")}-${System.currentTimeMillis()}.$ext")
        return try {
            file.outputStream().use { it.write(bytes) }
            Uri.fromFile(file).toString()
        } catch (_: Throwable) {
            file.delete()
            null
        }
    }

    /** Saves any placeable Drive file into app cache for the document importers. */
    fun saveImportFile(context: Context, item: DriveItem, bytes: ByteArray): File? {
        val safeName = item.name.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "drive-${item.id}" }
        val withExt = if (safeName.contains('.')) safeName else "$safeName.${defaultExt(item)}"
        val dir = File(context.cacheDir, "drive-import").apply { mkdirs() }
        val file = File(dir, withExt)
        return try {
            file.outputStream().use { it.write(bytes) }
            file
        } catch (_: Throwable) {
            file.delete()
            null
        }
    }

    private fun defaultExt(item: DriveItem): String = when (item.kind) {
        DriveAssetKind.SVG -> "svg"
        DriveAssetKind.PDF -> "pdf"
        DriveAssetKind.AI -> "ai"
        else -> item.extension.ifBlank { "png" }
    }

    private fun open(token: String, url: String, withAuth: Boolean = true): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = TIMEOUT_MS
        conn.readTimeout = TIMEOUT_MS
        conn.instanceFollowRedirects = true
        if (withAuth) conn.setRequestProperty("Authorization", "Bearer $token")
        conn.setRequestProperty("Accept", "application/json, image/*, */*")
        return conn
    }

    private fun getText(token: String, url: String): String {
        val conn = open(token, url)
        try {
            val code = conn.responseCode
            if (code == 401) throw DriveAuthException("Drive sign-in expired. Tap Connect Drive again.")
            if (code !in 200..299) throw DriveFetchException(httpError(code, conn))
            return conn.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
        } catch (e: DriveAuthException) {
            throw e
        } catch (e: DriveFetchException) {
            throw e
        } catch (e: Exception) {
            throw DriveFetchException("Could not reach Google Drive. Check the connection.")
        } finally {
            conn.disconnect()
        }
    }

    private fun httpError(code: Int, conn: HttpURLConnection): String {
        val body = runCatching { conn.errorStream?.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull().orEmpty()
        val googleMessage = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message")
        }.getOrNull()?.takeIf { it.isNotBlank() }
        return when {
            code == 403 -> googleMessage ?: "Google Drive refused this request (403)."
            code == 404 -> "That Drive item was not found."
            code == 429 -> "Drive is busy. Try again in a moment."
            else -> googleMessage ?: "Google Drive returned an error ($code)."
        }
    }

    private fun readLimited(input: InputStream, maxBytes: Long, tooLarge: String): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            total += n
            if (maxBytes > 0 && total > maxBytes) throw DriveFetchException(tooLarge)
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }
}
