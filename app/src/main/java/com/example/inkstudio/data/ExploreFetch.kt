package com.example.inkstudio.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.UnknownHostException

/** Fetch a CC0 image by URL at pick time. No bundled image pack; no partial files saved. */
object ExploreFetch {
    sealed class Result {
        class Ok(val bytes: ByteArray, val contentType: String) : Result()
        object Offline : Result()
        class Failed(val reason: String) : Result()
    }

    const val MAX_BYTES = 12 * 1024 * 1024

    // In-memory cache (bytes only, no bundled pack): a card preview and the Trace sheet ask for
    // the same URL, so the sheet preview is ready at once and the server is asked only once.
    private const val MAX_CACHE_BYTES = 48 * 1024 * 1024
    private var cacheBytes = 0
    private val cache = object : LinkedHashMap<String, Result.Ok>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Result.Ok>?): Boolean {
            if (size > 8 || cacheBytes > MAX_CACHE_BYTES) {
                cacheBytes -= eldest?.value?.bytes?.size ?: 0
                return eldest != null
            }
            return false
        }
    }

    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** GET [url] and return the bytes. Met image URLs redirect to images2.metmuseum.org. */
    fun fetch(url: String): Result {
        synchronized(cache) { cache[url] }?.let { return it }
        val result = fetchFromNetwork(url)
        if (result is Result.Ok) {
            synchronized(cache) {
                cacheBytes += result.bytes.size
                cache[url] = result
            }
        }
        return result
    }

    private fun fetchFromNetwork(url: String): Result {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "InkStudio/1.1 (Android; Motion Lab CC0 image pick)")
                setRequestProperty("Accept", "image/*")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return if (code == 404) Result.Failed("Image not found (404)") else Result.Failed("Image server error ($code)")
            }
            val ct = conn.contentType ?: ""
            if (!ct.startsWith("image/")) return Result.Failed("The link did not return an image")
            val out = ByteArrayOutputStream(256 * 1024)
            conn.inputStream.use { input ->
                val buf = ByteArray(32 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    if (out.size() + n > MAX_BYTES) return Result.Failed("Image is too large")
                    out.write(buf, 0, n)
                }
            }
            val bytes = out.toByteArray()
            if (bytes.isEmpty()) Result.Failed("Empty image reply") else Result.Ok(bytes, ct)
        } catch (e: UnknownHostException) {
            Result.Offline
        } catch (e: IOException) {
            Result.Failed(e.message ?: "Network error")
        } catch (t: Throwable) {
            Result.Failed("Could not load the image")
        } finally {
            conn?.disconnect()
        }
    }
}
