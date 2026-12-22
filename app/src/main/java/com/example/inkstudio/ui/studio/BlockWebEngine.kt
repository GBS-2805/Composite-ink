package com.example.inkstudio.ui.studio

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Handler
import android.util.Log
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.inkstudio.data.HtmlBlockCatalogue
import com.example.inkstudio.model.BlockDomSnapshot
import com.example.inkstudio.model.HtmlBlockRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/** Serves the bundled real block pages and their JS/CSS/image files over an https app-assets origin. */
class BlockAssetClient(private val appContext: Context) : WebViewClient() {
    var onFinished: (() -> Unit)? = null
    var onRenderGone: ((RenderProcessGoneDetail?) -> Unit)? = null

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        val uri = request?.url ?: return true
        return uri.host != ASSET_HOST
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        onFinished?.invoke()
    }

    override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
        val crashed = detail?.didCrash() == true
        Log.w("BlockWeb", "WebView render process gone (didCrash=$crashed); tearing down safely")
        if (view != null) {
            safeDestroyBlockWebView(view)
        }
        onRenderGone?.invoke(detail)
        return true
    }

    override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
        val uri = request?.url ?: return null
        if (uri.host != ASSET_HOST) return null
        val path = uri.path ?: return notFound()
        if (path == "/ink-studio/ink-atom-agent.js") {
            return textResponse("application/javascript", "")
        }
        if (path == "/ink-studio/blockAtoms.js") {
            return try {
                val js = appContext.assets.open("blocks/blockAtoms.js")
                WebResourceResponse("application/javascript", "utf-8", 200, "OK", responseHeaders(), js)
            } catch (_: Throwable) {
                notFound()
            }
        }
        val rel = when {
            path.startsWith("/assets/blocks/") -> path.removePrefix("/assets/blocks/")
            // The bundled React page keeps the web build's root URLs for
            // fonts, images, models and mockups. Map them into blocks/web/.
            path.startsWith("/fonts/") || path.startsWith("/images/") ||
                path.startsWith("/models/") || path.startsWith("/crowd/") ||
                path.startsWith("/mockups/") -> "web" + path
            else -> return notFound()
        }
        if (rel.contains("..")) return notFound()
        return try {
            val stream = appContext.assets.open("blocks/$rel")
            val mime = mimeOf(rel)
            val encoding = if (mime.startsWith("text/") || mime.contains("javascript") || mime.contains("json")) "utf-8" else null
            WebResourceResponse(mime, encoding, 200, "OK", responseHeaders(), stream)
        } catch (_: Throwable) {
            notFound()
        }
    }

    private fun responseHeaders(): Map<String, String> = mapOf(
        "Access-Control-Allow-Origin" to "*",
        "Cache-Control" to "no-cache"
    )

    private fun textResponse(mime: String, body: String): WebResourceResponse =
        WebResourceResponse(mime, "utf-8", 200, "OK", responseHeaders(), ByteArrayInputStream(body.toByteArray()))

    private fun notFound(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", 404, "Not Found", responseHeaders(), ByteArrayInputStream(ByteArray(0)))

    private fun mimeOf(rel: String): String = when (rel.substringAfterLast('.', "").lowercase()) {
        "html", "htm" -> "text/html"
        "js", "mjs" -> "text/javascript"
        "css" -> "text/css"
        "json" -> "application/json"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "svg" -> "image/svg+xml"
        "woff" -> "font/woff"
        "woff2" -> "font/woff2"
        "ttf" -> "font/ttf"
        else -> "application/octet-stream"
    }

    companion object {
        const val ASSET_HOST = "appassets.androidplatform.net"
    }
}

fun safeDestroyBlockWebView(view: WebView) {
    runCatching {
        (view.parent as? ViewGroup)?.removeView(view)
        view.stopLoading()
        view.removeJavascriptInterface("InkAndroid")
        view.destroy()
    }
}

@SuppressLint("SetJavaScriptEnabled")
fun configureBlockWebView(context: Context, webView: WebView, softwareLayer: Boolean) {
    webView.settings.javaScriptEnabled = true
    webView.settings.domStorageEnabled = true
    webView.settings.allowFileAccess = false
    webView.settings.allowContentAccess = false
    webView.settings.mediaPlaybackRequiresUserGesture = true
    webView.settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
    webView.settings.builtInZoomControls = false
    webView.settings.displayZoomControls = false
    webView.setBackgroundColor(AndroidColor.WHITE)
    webView.isVerticalScrollBarEnabled = false
    webView.isHorizontalScrollBarEnabled = false
    if (softwareLayer) {
        webView.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_BOUND, true)
    } else {
        webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
    }
    webView.webViewClient = BlockAssetClient(context.applicationContext)
    webView.webChromeClient = object : WebChromeClient() {
        override fun onConsoleMessage(message: ConsoleMessage): Boolean {
            Log.d("BlockWeb", "${message.message()} @${message.sourceId()}:${message.lineNumber()}")
            return true
        }
    }
}

/** In-memory Compose snapshot map plus a disk cache under files/block_previews. */
object BlockPreviewStore {
    val images = mutableStateMapOf<String, ImageBitmap>()
    private val loading = mutableSetOf<String>()
    private val saver = Executors.newSingleThreadExecutor()

    fun hasMemory(id: String): Boolean = images.containsKey(id)

    suspend fun ensure(context: Context, record: HtmlBlockRecord): ImageBitmap? {
        images[record.id]?.let { return it }
        if (loading.add(record.id)) {
            try {
                val disk = withContext(Dispatchers.IO) { readDisk(context, record.id) }
                if (disk != null) {
                    val image = disk.asImageBitmap()
                    images[record.id] = image
                    return image
                }
            } finally {
                loading.remove(record.id)
            }
            BlockPreviewEngine.request(context, record)
        }
        return images[record.id]
    }

    fun save(context: Context, record: HtmlBlockRecord, bitmap: Bitmap) {
        val scaled = if (bitmap.width == PREVIEW_W && bitmap.height == PREVIEW_H) bitmap
        else Bitmap.createScaledBitmap(bitmap, PREVIEW_W, PREVIEW_H, true)
        images[record.id] = scaled.asImageBitmap()
        val appContext = context.applicationContext
        saver.execute {
            runCatching {
                val file = HtmlBlockCatalogue.previewFile(appContext, record.id)
                file.parentFile?.mkdirs()
                val tmp = File(file.parentFile, "${file.name}.tmp")
                tmp.outputStream().use { out -> scaled.compress(Bitmap.CompressFormat.PNG, 92, out) }
                if (file.exists()) file.delete()
                tmp.renameTo(file)
            }
        }
    }

    private fun readDisk(context: Context, id: String): Bitmap? {
        val file = HtmlBlockCatalogue.previewFile(context, id)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    const val PREVIEW_W = 1040
    const val PREVIEW_H = 650
}

/**
 * One offscreen WebView that draws real block pages for catalogue previews and captures
 * a picture after the page mounts. Captures are cached to disk and memory.
 */
object BlockPreviewEngine {
    private val handler = Handler(Looper.getMainLooper())
    private val queue = ArrayDeque<HtmlBlockRecord>()
    private var appContext: Context? = null
    private var webView: WebView? = null
    private var current: HtmlBlockRecord? = null
    private var generation = 0
    private var captureScheduled = false
    private var retries = 0
    private var polls = 0
    var hasPending by mutableStateOf(false)
        private set
    private var webViewFailed = false

    fun attach(context: Context, view: WebView) {
        appContext = context.applicationContext
        webView = view
        val client = BlockAssetClient(context.applicationContext)
        client.onFinished = {
            if (current != null) {
                runCatching {
                    view.evaluateJavascript(
                        "(function(){var s=document.createElement('style');s.textContent='html,body{background:transparent!important}';document.head&&document.head.appendChild(s);})()",
                        null
                    )
                }
                poll(generation)
            }
        }
        client.onRenderGone = {
            if (webView === view) {
                webView = null
            }
            markUnavailable()
        }
        view.webViewClient = client
        drain()
    }

    fun detach(view: WebView) {
        if (webView === view) {
            webView = null
            current = null
            generation++
            captureScheduled = false
            queue.clear()
            hasPending = false
            handler.removeCallbacksAndMessages(null)
        }
    }

    fun markUnavailable() {
        webViewFailed = true
        hasPending = false
        queue.clear()
        current = null
        handler.removeCallbacksAndMessages(null)
    }

    fun request(context: Context, record: HtmlBlockRecord) {
        if (webViewFailed) return
        if (BlockPreviewStore.hasMemory(record.id)) return
        if (current?.id == record.id || queue.any { it.id == record.id }) return
        queue.addLast(record)
        hasPending = true
        drain()
    }

    private fun drain() {
        val view = webView ?: return
        if (current != null) return
        val record = queue.removeFirstOrNull()
        if (record == null) {
            hasPending = false
            return
        }
        appContext ?: return
        current = record
        hasPending = true
        generation++
        captureScheduled = false
        retries = 0
        polls = 0
        val gen = generation
        runCatching {
            view.stopLoading()
            view.loadUrl(HtmlBlockCatalogue.assetUrl(record))
        }.onFailure {
            Log.w("BlockWeb", "Failed to load preview URL", it)
            current = null
            handler.post { drain() }
            return
        }
        handler.postDelayed({ if (gen == generation && current != null && !captureScheduled) poll(gen) }, 100)
        // Safety net: if the first poll round stalled, poll again instead of capturing
        // whatever is on screen (that is how a "Loading…" frame got saved as a preview).
        handler.postDelayed({ if (gen == generation && current?.id == record.id && !captureScheduled) poll(gen) }, 8000)
    }

    private fun poll(gen: Int) {
        if (gen != generation || current == null) return
        val view = webView ?: return
        polls++
        // "ready": real block content is painted. "pending": the page is up but its
        // block chunk is still loading (React Suspense fallback, data-preview-pending),
        // keep waiting so a loading frame is never saved as the block preview.
        val js = "(function(){try{var r=document.getElementById('root');if(!r)return 'wait';" +
            "if(document.querySelector('[data-preview-pending]'))return 'pending';" +
            "if(document.readyState!=='complete')return 'wait';" +
            "return r.children.length>0?'ready':'wait';}catch(e){return 'wait';}})()"
        runCatching {
            view.evaluateJavascript(js) { value ->
                if (gen != generation || current == null) return@evaluateJavascript
                val stateValue = value?.trim()?.trim('"') ?: "wait"
                val limit = if (stateValue == "pending") 130 else 45
                if (stateValue == "ready") {
                    if (!captureScheduled) {
                        captureScheduled = true
                        handler.postDelayed({ capture(gen) }, 380)
                    }
                } else if (polls < limit) {
                    handler.postDelayed({ poll(gen) }, 140)
                } else if (!captureScheduled) {
                    captureScheduled = true
                    handler.postDelayed({ capture(gen) }, 120)
                }
            }
        }.onFailure {
            Log.w("BlockWeb", "Preview poll failed", it)
            current = null
            handler.post { drain() }
        }
    }

    private fun capture(gen: Int) {
        if (gen != generation) return
        val record = current ?: return
        val ctx = appContext ?: return
        val view = webView ?: return
        val density = ctx.resources.displayMetrics.density
        val w = (520f * density).roundToInt().coerceIn(520, BlockPreviewStore.PREVIEW_W)
        val h = (325f * density).roundToInt().coerceIn(325, BlockPreviewStore.PREVIEW_H)
        val bitmap = try {
            view.measure(
                View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
            )
            view.layout(0, 0, w, h)
            view.scrollTo(0, 0)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            view.draw(canvas)
            bmp
        } catch (_: Throwable) {
            null
        }
        val nonWhite = if (bitmap != null) countNonWhite(bitmap) else 0
        if (bitmap == null || (nonWhite < 2 && retries < 1)) {
            retries++
            captureScheduled = false
            handler.postDelayed({ if (gen == generation) { captureScheduled = true; capture(gen) } }, 500)
            return
        }
        BlockPreviewStore.save(ctx, record, bitmap)
        current = null
        captureScheduled = false
        handler.post { drain() }
    }

    private fun countNonWhite(bmp: Bitmap): Int {
        var count = 0
        val stepX = (bmp.width / 64).coerceAtLeast(1)
        val stepY = (bmp.height / 40).coerceAtLeast(1)
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                val p = bmp.getPixel(x, y)
                if (AndroidColor.alpha(p) > 16) {
                    val r = AndroidColor.red(p)
                    val g = AndroidColor.green(p)
                    val b = AndroidColor.blue(p)
                    if (r < 242 || g < 242 || b < 242) count++
                }
                x += stepX
            }
            y += stepY
        }
        return count
    }
}

@Composable
fun BlockPreviewHost() {
    if (!BlockPreviewEngine.hasPending) return
    var hostReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        androidx.compose.runtime.withFrameNanos { }
        kotlinx.coroutines.delay(500L)
        hostReady = true
    }
    if (!hostReady) return
    var unavailable by remember { mutableStateOf(false) }
    if (unavailable) return
    AndroidView(
        factory = { ctx ->
            try {
                WebView(ctx).apply {
                    configureBlockWebView(ctx, this, softwareLayer = true)
                    setBackgroundColor(AndroidColor.TRANSPARENT)
                    BlockPreviewEngine.attach(ctx, this)
                }
            } catch (t: Throwable) {
                Log.w("BlockWeb", "WebView unavailable for offscreen previews", t)
                BlockPreviewEngine.markUnavailable()
                unavailable = true
                View(ctx)
            }
        },
        update = {},
        onRelease = { view ->
            if (view is WebView) {
                BlockPreviewEngine.detach(view)
                safeDestroyBlockWebView(view)
            }
        },
        modifier = Modifier
            .requiredSize(520.dp, 325.dp)
            .offset(x = (-1500).dp, y = (-1100).dp)
    )
}
