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
import com.example.inkstudio.engine.ImageEvictionCache
import com.example.inkstudio.engine.ImageTrimResult
import com.example.inkstudio.engine.MemoryPressure
import com.example.inkstudio.model.BlockDomSnapshot
import com.example.inkstudio.model.HtmlBlockRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/** Serves the bundled real block pages and their JS/CSS/image files over an https app-assets origin. */
class BlockAssetClient(private val appContext: Context) : WebViewClient() {
    var onFinished: (() -> Unit)? = null
    var onRenderGone: ((RenderProcessGoneDetail?) -> Unit)? = null

    /** Non-zero: HTML pages are served with a viewport meta of this CSS width (export capture). */
    var viewportWidthCss: Int = 0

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
            val mime = mimeOf(rel)
            if (mime == "text/html" && viewportWidthCss > 0) {
                val html = appContext.assets.open("blocks/$rel").bufferedReader().use { it.readText() }
                return WebResourceResponse(mime, "utf-8", 200, "OK", responseHeaders(), ByteArrayInputStream(withViewportMeta(html, viewportWidthCss)))
            }
            val stream = appContext.assets.open("blocks/$rel")
            val encoding = if (mime.startsWith("text/") || mime.contains("javascript") || mime.contains("json")) "utf-8" else null
            WebResourceResponse(mime, encoding, 200, "OK", responseHeaders(), stream)
        } catch (_: Throwable) {
            notFound()
        }
    }

    /** Replaces any viewport meta so the page lays out in a fixed CSS-px wide viewport. */
    private fun withViewportMeta(html: String, widthCss: Int): ByteArray {
        val meta = "<meta name=\"viewport\" content=\"width=$widthCss,initial-scale=1\">"
        val cleaned = Regex("<meta[^>]*name=[\"']viewport[\"'][^>]*>", RegexOption.IGNORE_CASE).replace(html, "")
        val head = Regex("<head[^>]*>", RegexOption.IGNORE_CASE).find(cleaned)
        val out = if (head != null) cleaned.substring(0, head.range.last + 1) + meta + cleaned.substring(head.range.last + 1) else meta + cleaned
        return out.toByteArray(Charsets.UTF_8)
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
    // Job 110: a preview image is held once, a last-access history orders the
    // items, and a memory shortage drops the oldest unreferenced ones.
    private val cache = ImageEvictionCache<ImageBitmap>(
        onDrop = { id, image -> if (images[id] === image) images.remove(id) }
    )

    fun hasMemory(id: String): Boolean = images.containsKey(id) || cache.contains(id)

    /** Image for [id] when it is in memory, marked as just used by the access history. */
    fun image(id: String): ImageBitmap? {
        val mem = images[id]
        if (mem != null) {
            cache.touch(id)
            return mem
        }
        val cached = cache.get(id) ?: return null
        images[id] = cached
        return cached
    }

    /** Marks the previews of blocks in use (on the active board, exporting) as referenced. */
    fun setPinned(ids: Collection<String>) {
        cache.setPinned(ids.distinct())
    }

    /** Number of preview images held in memory. */
    fun cachedCount(): Int = cache.size

    /** Primary ids in last-access order, oldest first. */
    fun idsByLastAccess(): List<String> = cache.idsByLastAccess()

    /** Maps an Android ComponentCallbacks2 trim level to a cache pressure level. */
    @Suppress("DEPRECATION")
    fun memoryPressureFor(level: Int): MemoryPressure = when {
        level >= android.content.ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> MemoryPressure.COMPLETE
        level >= android.content.ComponentCallbacks2.TRIM_MEMORY_MODERATE -> MemoryPressure.RUNNING_CRITICAL
        level >= android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> MemoryPressure.RUNNING_LOW
        level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> MemoryPressure.RUNNING_CRITICAL
        level == android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> MemoryPressure.RUNNING_LOW
        // TRIM_MEMORY_UI_HIDDEN and lower are not a memory shortage.
        else -> MemoryPressure.NORMAL
    }

    /**
     * Android memory callback: drops the oldest unreferenced preview images
     * until the cache is down to the share the pressure level allows.
     */
    fun onTrimMemory(level: Int): ImageTrimResult = cache.trim(memoryPressureFor(level))

    private fun putImage(id: String, image: ImageBitmap) {
        cache.put(id, image, bytes = image.width.toLong() * image.height * 4L)
        images[id] = image
    }

    suspend fun ensure(context: Context, record: HtmlBlockRecord): ImageBitmap? {
        image(record.id)?.let { return it }
        if (loading.add(record.id)) {
            try {
                val disk = withContext(Dispatchers.IO) { readDisk(context, record.id) }
                if (disk != null) {
                    val image = disk.asImageBitmap()
                    putImage(record.id, image)
                    return image
                }
            } finally {
                loading.remove(record.id)
            }
            BlockPreviewEngine.request(context, record)
        }
        return image(record.id)
    }

    fun save(context: Context, record: HtmlBlockRecord, bitmap: Bitmap) {
        val scaled = if (bitmap.width == PREVIEW_W && bitmap.height == PREVIEW_H) bitmap
        else Bitmap.createScaledBitmap(bitmap, PREVIEW_W, PREVIEW_H, true)
        putImage(record.id, scaled.asImageBitmap())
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
    private var assetClient: BlockAssetClient? = null

    /** One offline export capture: the block page laid out like the live surface, cropped to its content box. */
    class ExportRequest(
        val record: HtmlBlockRecord,
        val configJson: String,
        val widthPx: Int,
        val heightPx: Int,
        val cssHeight: Float,
        val onDone: (Bitmap?) -> Unit
    )

    private val exportQueue = ArrayDeque<ExportRequest>()
    @Volatile
    private var currentExport: ExportRequest? = null
    @Volatile
    private var exportState: BlockAtomsState? = null

    /** Viewport size in dp for the offscreen WebView while an export capture runs (null otherwise). */
    var requestSize by mutableStateOf<Pair<Float, Float>?>(null)
        private set

    fun attach(context: Context, view: WebView) {
        appContext = context.applicationContext
        webView = view
        runCatching {
            view.addJavascriptInterface(
                BlockAtomsBridge(
                    onJson = { json ->
                        if (currentExport != null) {
                            val parsed = parseBlockAtomsState(json)
                            if (parsed != null) handler.post {
                                if (currentExport != null) exportState = parsed
                            }
                        }
                    }
                ),
                "InkAndroid"
            )
        }
        val client = BlockAssetClient(context.applicationContext)
        assetClient = client
        client.onFinished = {
            val exp = currentExport
            if (exp != null) {
                // Same layout as LiveBlockWebSurface: the page was served with a 520 CSS-px
                // wide viewport meta, and gets the block atoms engine with the node's saved config.
                val gen = generation
                handler.postDelayed({
                    if (gen == generation && currentExport === exp) {
                        runCatching {
                            view.evaluateJavascript(
                                "(function(){var s=document.createElement('style');s.textContent='html,body{background:transparent!important}';document.head&&document.head.appendChild(s);})()",
                                null
                            )
                        }
                        runCatching { view.evaluateJavascript(BLOCK_ATOMS_ENGINE_JS, null) }
                        runCatching {
                            view.evaluateJavascript(
                                "window.__inkEngineSetConfig && window.__inkEngineSetConfig(${JSONObject.quote(exp.configJson)});",
                                null
                            )
                        }
                        poll(gen)
                    }
                }, 180)
            } else if (current != null) {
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
            assetClient = null
            failExports()
            current = null
            generation++
            captureScheduled = false
            queue.clear()
            hasPending = false
            // Pending handler messages are not removed here: a queued export request may be
            // posted after the host unmounts, and stale poll/capture callbacks are ignored
            // by the generation check.
        }
    }

    fun markUnavailable() {
        webViewFailed = true
        assetClient = null
        failExports()
        hasPending = false
        queue.clear()
        current = null
    }

    private fun failExports() {
        val pending = ArrayList<ExportRequest>()
        currentExport?.let { pending.add(it) }
        pending.addAll(exportQueue)
        currentExport = null
        exportState = null
        requestSize = null
        exportQueue.clear()
        pending.forEach { req -> runCatching { req.onDone(null) } }
    }

    fun request(context: Context, record: HtmlBlockRecord) {
        if (webViewFailed) return
        if (BlockPreviewStore.hasMemory(record.id)) return
        if (current?.id == record.id || queue.any { it.id == record.id }) return
        queue.addLast(record)
        hasPending = true
        drain()
    }

    /** Adds a live-layout export capture to the queue; [ExportRequest.onDone] gets the picture or null. */
    fun requestExport(context: Context, req: ExportRequest) {
        if (webViewFailed) {
            runCatching { req.onDone(null) }
            return
        }
        exportQueue.addLast(req)
        hasPending = true
        drain()
    }

    private fun finishExport(req: ExportRequest, bitmap: Bitmap?) {
        if (currentExport === req) {
            currentExport = null
            exportState = null
            requestSize = null
            current = null
            captureScheduled = false
            generation++
            handler.post { drain() }
        }
        runCatching { req.onDone(bitmap) }
    }

    private fun cancelExport(req: ExportRequest) {
        if (exportQueue.remove(req)) return
        if (currentExport === req) finishExport(req, null)
    }

    /**
     * Draws the live block page into a picture the size of the node: the page is laid out in a
     * 520 CSS-px viewport, its content box is fitted to the node width, and the result is cropped
     * to the node height. This matches what LiveBlockWebSurface shows on the canvas.
     */
    suspend fun captureForExport(
        context: Context,
        record: HtmlBlockRecord,
        configJson: String,
        nodeWidth: Float,
        nodeHeight: Float
    ): Bitmap? = suspendCancellableCoroutine { cont ->
        val appCtx = context.applicationContext
        val density = appCtx.resources.displayMetrics.density
        val outW = (nodeWidth * density).roundToInt().coerceIn(8, 4096)
        val outH = (nodeHeight * density).roundToInt().coerceIn(8, 4096)
        val cssHeight = nodeHeight * 520f / maxOf(1f, nodeWidth)
        val req = ExportRequest(record, configJson, outW, outH, cssHeight) { bitmap ->
            if (cont.isActive) cont.resume(bitmap)
        }
        handler.post { requestExport(appCtx, req) }
        // Bounded wait: the export keeps going with the stored preview if the page never settles.
        handler.postDelayed({
            if (cont.isActive) {
                handler.post { cancelExport(req) }
                cont.resume(null)
            }
        }, 12_000)
    }

    private fun drain() {
        val view = webView ?: return
        if (current != null) return
        val exp = exportQueue.removeFirstOrNull()
        val record = exp?.record ?: queue.removeFirstOrNull()
        if (record == null) {
            hasPending = false
            return
        }
        val ctx = appContext ?: return
        current = record
        currentExport = exp
        exportState = null
        hasPending = true
        generation++
        captureScheduled = false
        retries = 0
        polls = 0
        val gen = generation
        assetClient?.viewportWidthCss = if (exp != null) 520 else 0
        // Export pages get the 520 CSS-px wide viewport from their viewport meta and are
        // zoomed out to fit the smaller physical WebView (the renderer tile budget is limited
        // on software GPUs). Catalogue captures keep the default viewport.
        runCatching {
            view.settings.useWideViewPort = exp != null
            view.settings.loadWithOverviewMode = exp != null
        }
        if (exp != null) {
            // Lay the page out in a 520 CSS-px wide viewport before load, like the live surface.
            // The view stays under ~650k pixels so the software WebView renderer keeps its tiles.
            val density = ctx.resources.displayMetrics.density
            val cssH = maxOf(325f, exp.cssHeight + 24f)
            val pxPerCss = kotlin.math.sqrt(650_000f / (520f * cssH)).coerceIn(1f, 2f)
            val vpW = (520f * pxPerCss).roundToInt()
            val vpH = (cssH * pxPerCss).roundToInt()
            requestSize = (vpW / density) to (vpH / density)
            // Zoom the 520 CSS-px page out to fit the physical WebView width.
            runCatching { view.setInitialScale((100f * vpW / (520f * density)).roundToInt().coerceIn(10, 400)) }
            runCatching {
                view.measure(
                    View.MeasureSpec.makeMeasureSpec(vpW, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(vpH, View.MeasureSpec.EXACTLY)
                )
                view.layout(0, 0, vpW, vpH)
                view.scrollTo(0, 0)
            }
            handler.postDelayed({
                if (gen == generation && currentExport === exp) finishExport(exp, null)
            }, 9000)
        }
        runCatching {
            view.stopLoading()
            view.loadUrl(HtmlBlockCatalogue.assetUrl(record))
        }.onFailure {
            Log.w("BlockWeb", "Failed to load preview URL", it)
            if (exp != null) finishExport(exp, null) else {
                current = null
                handler.post { drain() }
            }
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
                        // Export captures wait a little longer so block entry animations and
                        // image-load handlers (slider split, counters) settle before the draw.
                        val settleMs = if (currentExport != null) 1500L else 380L
                        handler.postDelayed({ capture(gen) }, settleMs)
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
        currentExport?.let { exp ->
            captureExport(gen, exp)
            return
        }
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

    private fun captureExport(gen: Int, req: ExportRequest) {
        if (gen != generation) return
        val view = webView ?: return
        val box = exportState?.contentBox
        if (box == null && retries < 10) {
            retries++
            captureScheduled = true
            handler.postDelayed({ if (gen == generation) capture(gen) }, 350)
            return
        }
        val outW = req.widthPx.coerceIn(8, 4096)
        val outH = req.heightPx.coerceIn(8, 4096)
        // The page lays out in a 520 CSS-px wide viewport; the visible viewport width in CSS px
        // gives the physical px per CSS px (the page is zoomed out to fit the view).
        runCatching {
            view.evaluateJavascript("(function(){try{var v=window.visualViewport;return JSON.stringify({iw:window.innerWidth,ww:v?Math.round(v.width):0});}catch(e){return 'err';}})()") { value ->
                if (gen != generation) return@evaluateJavascript
                val raw = value?.trim()?.trim('"')?.replace("\\\"", "\"")
                val innerWidth = try { JSONObject(raw ?: "").optDouble("iw", 520.0).toFloat() } catch (_: Throwable) { 520f }
                val visibleWidth = try { JSONObject(raw ?: "").optDouble("ww", 0.0).toFloat() } catch (_: Throwable) { 0f }
                val cssWidth = innerWidth.takeIf { it >= 1f } ?: 520f
                val pxPerCss = if (visibleWidth >= 1f) view.width.coerceAtLeast(1) / visibleWidth
                else view.width.coerceAtLeast(1) / cssWidth
                val bitmap = try {
                    val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    val bx = box?.x ?: 0f
                    val by = box?.y ?: 0f
                    val bw = box?.w?.takeIf { it >= 1f } ?: cssWidth
                    val scale = outW / (bw * pxPerCss)
                    canvas.translate(-bx * pxPerCss * scale, -by * pxPerCss * scale)
                    canvas.scale(scale, scale)
                    view.draw(canvas)
                    bmp
                } catch (_: Throwable) {
                    null
                }
                finishExport(req, bitmap)
            }
        }.onFailure {
            finishExport(req, null)
        }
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
    val exportSize = BlockPreviewEngine.requestSize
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
            .requiredSize((exportSize?.first ?: 520f).dp, (exportSize?.second ?: 325f).dp)
            .offset(x = (-1500).dp, y = (-1100).dp)
    )
}
