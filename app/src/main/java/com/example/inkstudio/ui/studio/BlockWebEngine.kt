package com.example.inkstudio.ui.studio

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.View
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

/** Inspector edits that the JS bridge applies to a live block page. */
data class HtmlBlockEdits(
    val title: String? = null,
    val text: String? = null,
    val primaryHex: String? = null,
    val accentHex: String? = null
)

/** Serves the bundled real block pages and their JS/CSS/image files over an https app-assets origin. */
class BlockAssetClient(private val appContext: Context) : WebViewClient() {
    var onFinished: (() -> Unit)? = null

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        val uri = request?.url ?: return true
        return uri.host != ASSET_HOST
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        onFinished?.invoke()
    }

    override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
        val uri = request?.url ?: return null
        if (uri.host != ASSET_HOST) return null
        val path = uri.path ?: return notFound()
        if (path == "/ink-studio/ink-atom-agent.js") {
            return textResponse("application/javascript", "")
        }
        if (!path.startsWith("/assets/blocks/")) return notFound()
        val rel = path.removePrefix("/assets/blocks/")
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
    if (softwareLayer) webView.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
    webView.webViewClient = BlockAssetClient(context.applicationContext)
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

    fun attach(context: Context, view: WebView) {
        appContext = context.applicationContext
        webView = view
        val client = BlockAssetClient(context.applicationContext)
        client.onFinished = { if (current != null) poll(generation) }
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
            handler.removeCallbacksAndMessages(null)
        }
    }

    fun request(context: Context, record: HtmlBlockRecord) {
        if (BlockPreviewStore.hasMemory(record.id)) return
        if (current?.id == record.id || queue.any { it.id == record.id }) return
        queue.addLast(record)
        drain()
    }

    private fun drain() {
        val view = webView ?: return
        if (current != null) return
        val record = queue.removeFirstOrNull() ?: return
        val ctx = appContext ?: return
        current = record
        generation++
        captureScheduled = false
        retries = 0
        polls = 0
        val gen = generation
        view.stopLoading()
        view.loadUrl(HtmlBlockCatalogue.assetUrl(record))
        handler.postDelayed({ if (gen == generation && current != null && !captureScheduled) poll(gen) }, 100)
        handler.postDelayed({ if (gen == generation && current?.id == record.id && !BlockPreviewStore.hasMemory(record.id)) capture(gen) }, 8000)
    }

    private fun poll(gen: Int) {
        if (gen != generation || current == null) return
        val view = webView ?: return
        polls++
        val js = "(function(){try{var r=document.getElementById('root');var b=document.body;var txt=b?(b.innerText||'').trim():'';return document.readyState==='complete' && !!r && (r.children.length>0 || txt.length>0);}catch(e){return false;}})()"
        view.evaluateJavascript(js) { value ->
            if (gen != generation || current == null) return@evaluateJavascript
            if (value == "true") {
                if (!captureScheduled) {
                    captureScheduled = true
                    handler.postDelayed({ capture(gen) }, 380)
                }
            } else if (polls < 45) {
                handler.postDelayed({ poll(gen) }, 140)
            } else if (!captureScheduled) {
                captureScheduled = true
                handler.postDelayed({ capture(gen) }, 120)
            }
        }
    }

    private fun capture(gen: Int) {
        if (gen != generation) return
        val record = current ?: return
        val ctx = appContext ?: return
        val view = webView ?: return
        val density = ctx.resources.displayMetrics.density
        val w = (520f * density).roundToInt().coerceAtLeast(520)
        val h = (325f * density).roundToInt().coerceAtLeast(325)
        val bitmap = try {
            view.measure(
                View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
            )
            view.layout(0, 0, w, h)
            view.scrollTo(0, 0)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(AndroidColor.WHITE)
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
                val r = AndroidColor.red(p)
                val g = AndroidColor.green(p)
                val b = AndroidColor.blue(p)
                if (r < 242 || g < 242 || b < 242) count++
                x += stepX
            }
            y += stepY
        }
        return count
    }
}

@Composable
fun BlockPreviewHost() {
    val context = LocalContext.current
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                configureBlockWebView(ctx, this, softwareLayer = true)
                BlockPreviewEngine.attach(ctx, this)
            }
        },
        update = {},
        onRelease = { view ->
            BlockPreviewEngine.detach(view)
            runCatching { view.destroy() }
        },
        modifier = Modifier
            .requiredSize(520.dp, 325.dp)
            .offset(x = (-1500).dp, y = (-1100).dp)
    )
}

/** Small JS bridge: applies title, text, primary colour and accent colour to the block's own DOM. */
private const val BLOCK_BRIDGE_JS = """
(function(){
  if (window.__inkBlockApplyEdits) return;
  var st = window.__inkBlockState = { edits:{}, titleEl:null, textEl:null, primaryEl:null, accentEl:null };
  function isVisible(el){
    if(!el || !el.isConnected) return false;
    var r = el.getBoundingClientRect();
    if(r.width < 2 || r.height < 2) return false;
    var cs = getComputedStyle(el);
    return cs.display !== 'none' && cs.visibility !== 'hidden' && parseFloat(cs.opacity||'1') > 0.05;
  }
  function txt(el){ return ((el && el.textContent) || '').replace(/\s+/g,' ').trim(); }
  var colorCanvas=null, colorCtx=null;
  function resolveColorWithCanvas(color){
    try{
      if(!colorCanvas){
        colorCanvas=document.createElement('canvas'); colorCanvas.width=1; colorCanvas.height=1;
        colorCtx=colorCanvas.getContext('2d',{willReadFrequently:true});
      }
      colorCtx.clearRect(0,0,1,1);
      colorCtx.fillStyle='#000000';
      colorCtx.fillStyle=color;
      colorCtx.fillRect(0,0,1,1);
      var d=colorCtx.getImageData(0,0,1,1).data;
      if(d[3]<13) return '';
      function h(v){ var s=Math.max(0,Math.min(255,Math.round(v))).toString(16); return s.length<2?'0'+s:s; }
      return '#'+h(d[0])+h(d[1])+h(d[2]);
    }catch(e){ return ''; }
  }
  function toHex(color){
    if(!color) return '';
    if(color.charAt(0)==='#') return color.length>=7 ? color.slice(0,7).toLowerCase() : '';
    var m = color.match(/^rgba?\(([^)]+)\)/);
    if(m){
      var p = m[1].split(',').map(function(x){return parseFloat(x.trim());});
      if(p.length<3 || isNaN(p[0])) return '';
      if(p.length>3 && p[3] < 0.05) return '';
      function h(v){ var s=Math.max(0,Math.min(255,Math.round(v))).toString(16); return s.length<2?'0'+s:s; }
      return '#'+h(p[0])+h(p[1])+h(p[2]);
    }
    return resolveColorWithCanvas(color);
  }
  function directText(el){
    var s='';
    for(var k=0;k<el.childNodes.length;k++){ if(el.childNodes[k].nodeType===3) s+=el.childNodes[k].nodeValue; }
    return s.replace(/\s+/g,' ').trim();
  }
  function skipTag(tag){ return ['script','style','svg','path','img','input','textarea','select','option','html','body','noscript'].indexOf(tag)>=0; }
  function rankTitle(el){
    var tag=el.tagName.toLowerCase();
    if(tag==='h1') return 1; if(tag==='h2') return 2; if(tag==='h3') return 3; if(tag==='h4') return 4;
    if(el.getAttribute('role')==='heading') return 5;
    var fs=parseFloat(getComputedStyle(el).fontSize)||0;
    return 10 - fs/8;
  }
  function pickTitle(){
    var all=document.querySelectorAll('#root *, body *');
    var cands=[];
    for(var i=0;i<all.length;i++){
      var el=all[i]; var tag=el.tagName.toLowerCase();
      if(skipTag(tag)) continue;
      if(!isVisible(el)) continue;
      var d=directText(el);
      if(!d || d.length>140) continue;
      var isHead=/^h[1-6]$/.test(tag) || el.getAttribute('role')==='heading';
      var cls=(el.className && typeof el.className==='string'?el.className:'').toLowerCase();
      if(!isHead && !/(title|heading|headline)/.test(cls)) continue;
      cands.push({el:el,rank:rankTitle(el),len:d.length});
    }
    if(!cands.length){
      var best=null,bestScore=0;
      for(var j=0;j<all.length;j++){
        var e=all[j]; var t=e.tagName.toLowerCase();
        if(skipTag(t)) continue;
        if(!isVisible(e)) continue;
        var de=directText(e);
        if(!de || de.length>120) continue;
        var fs=parseFloat(getComputedStyle(e).fontSize)||0;
        var score=fs*100-de.length;
        if(score>bestScore){bestScore=score;best=e;}
      }
      return best;
    }
    cands.sort(function(a,b){return a.rank-b.rank || a.len-b.len;});
    return cands[0].el;
  }
  function pickText(titleEl){
    var all=document.querySelectorAll('#root p, #root li, #root [data-slot="description"], #root [class*="description"], #root [class*="subtitle"], #root [class*="muted"]');
    var best=null,bestLen=0;
    for(var i=0;i<all.length;i++){
      var el=all[i];
      if(el===titleEl || (titleEl && (titleEl.contains(el) || el.contains(titleEl)))) continue;
      if(!isVisible(el)) continue;
      var t=txt(el);
      if(t.length>=8 && t.length<=400 && t.length>bestLen){ best=el; bestLen=t.length; }
    }
    if(best) return best;
    var nodes=document.querySelectorAll('#root *');
    for(var j=0;j<nodes.length;j++){
      var e=nodes[j]; var tag=e.tagName.toLowerCase();
      if(skipTag(tag) || tag==='button' || tag==='a') continue;
      if(e===titleEl || (titleEl && (titleEl.contains(e) || e.contains(titleEl)))) continue;
      if(!isVisible(e)) continue;
      var d=directText(e);
      if(d.length>=8 && d.length<=260) return e;
    }
    return null;
  }
  function actions(){
    var nodes=document.querySelectorAll('#root button, #root [role="button"], #root a');
    var arr=[];
    for(var i=0;i<nodes.length;i++){ if(isVisible(nodes[i])) arr.push(nodes[i]); }
    return arr;
  }
  function pickPrimary(){
    var a=actions();
    for(var i=0;i<a.length;i++){
      var bg=toHex(getComputedStyle(a[i]).backgroundColor);
      if(bg && bg!=='#ffffff' && bg!=='#000000') return a[i];
    }
    if(a.length) return a[0];
    var all=document.querySelectorAll('#root *');
    var best=null,bestArea=0;
    for(var j=0;j<all.length;j++){
      var el=all[j]; var tag=el.tagName.toLowerCase();
      if(skipTag(tag)) continue;
      if(!isVisible(el)) continue;
      var bg2=toHex(getComputedStyle(el).backgroundColor);
      if(!bg2 || bg2==='#ffffff' || bg2==='#000000') continue;
      var r=el.getBoundingClientRect(); var area=r.width*r.height;
      if(area>bestArea && area < window.innerWidth*window.innerHeight*0.8){bestArea=area;best=el;}
    }
    if(best) return best;
    return pickTitle();
  }
  function pickAccent(primary){
    var a=actions();
    for(var i=0;i<a.length;i++){ if(a[i]!==primary) return a[i]; }
    var heads=document.querySelectorAll('#root h1,#root h2,#root h3,#root [role="heading"],#root p');
    for(var j=0;j<heads.length;j++){
      if(!isVisible(heads[j])) continue;
      if(heads[j]===primary || heads[j].contains(primary) || primary.contains(heads[j])) continue;
      return heads[j];
    }
    return null;
  }
  function setStyle(el, prop, val){
    if(!el) return;
    if(el.style.getPropertyValue(prop) !== val) el.style.setProperty(prop, val, 'important');
  }
  function valueOf(el){
    if(!el) return '';
    var cs=getComputedStyle(el); var bg=toHex(cs.backgroundColor);
    if(bg && bg!=='#ffffff' && bg!=='#000000') return bg;
    return toHex(cs.color);
  }
  function desc(el){
    if(!el) return '';
    var cls=el.className && typeof el.className==='string' ? '.'+el.className.trim().split(/\s+/).slice(0,2).join('.') : '';
    return el.tagName.toLowerCase()+cls;
  }
  function snapshot(){
    var t=st.titleEl && st.titleEl.isConnected ? st.titleEl : null;
    var b=st.textEl && st.textEl.isConnected ? st.textEl : null;
    var p=st.primaryEl && st.primaryEl.isConnected ? st.primaryEl : null;
    var a=st.accentEl && st.accentEl.isConnected ? st.accentEl : null;
    return {
      title: t?txt(t):'', text: b?txt(b):'',
      primaryHex: p?valueOf(p):'', accentHex: a?valueOf(a):'',
      titleTag: desc(t), textTag: desc(b), primaryTag: desc(p), accentTag: desc(a),
      rootChildren: document.querySelector('#root') ? document.querySelector('#root').children.length : 0,
      bodyChars: document.body ? (document.body.innerText||'').length : 0
    };
  }
  window.__inkBlockApplyEdits = function(edits){
    edits=edits||{}; st.edits=edits;
    if(!st.titleEl || !st.titleEl.isConnected) st.titleEl=pickTitle();
    if(!st.textEl || !st.textEl.isConnected) st.textEl=pickText(st.titleEl);
    if(!st.primaryEl || !st.primaryEl.isConnected) st.primaryEl=pickPrimary();
    if(!st.accentEl || !st.accentEl.isConnected) st.accentEl=pickAccent(st.primaryEl);
    if(edits.title && st.titleEl && txt(st.titleEl)!==edits.title) st.titleEl.textContent=edits.title;
    if(edits.text && st.textEl && txt(st.textEl)!==edits.text) st.textEl.textContent=edits.text;
    if(edits.primaryHex && st.primaryEl){
      var p=st.primaryEl; var cs=getComputedStyle(p);
      var hasFill=/^(button|a)$/i.test(p.tagName) || p.getAttribute('role')==='button' || (toHex(cs.backgroundColor) && toHex(cs.backgroundColor)!=='#ffffff');
      if(hasFill){
        setStyle(p,'background-color',edits.primaryHex);
        if(parseFloat(cs.borderTopWidth)>0) setStyle(p,'border-color',edits.primaryHex);
      } else {
        setStyle(p,'color',edits.primaryHex);
        setStyle(p,'border-color',edits.primaryHex);
      }
    }
    if(edits.accentHex && st.accentEl){
      var a=st.accentEl; var csa=getComputedStyle(a);
      var abg=toHex(csa.backgroundColor);
      var afill=/^(button|a)$/i.test(a.tagName) || a.getAttribute('role')==='button';
      if(afill && abg && abg!=='#ffffff' && abg!=='#000000') setStyle(a,'background-color',edits.accentHex);
      else setStyle(a,'color',edits.accentHex);
    }
    return snapshot();
  };
  window.__inkBlockSnapshot = snapshot;
})();
"""

fun parseBlockSnapshot(raw: String?): BlockDomSnapshot? {
    if (raw.isNullOrBlank() || raw == "null") return null
    return runCatching {
        val o = JSONObject(raw)
        BlockDomSnapshot(
            title = o.optString("title", ""),
            text = o.optString("text", ""),
            primaryHex = o.optString("primaryHex", ""),
            accentHex = o.optString("accentHex", ""),
            titleTag = o.optString("titleTag", ""),
            textTag = o.optString("textTag", ""),
            primaryTag = o.optString("primaryTag", ""),
            accentTag = o.optString("accentTag", ""),
            rootChildren = o.optInt("rootChildren", 0),
            bodyChars = o.optInt("bodyChars", 0)
        )
    }.getOrNull()
}

fun applyBlockEdits(webView: WebView, edits: HtmlBlockEdits, onSnapshot: (BlockDomSnapshot) -> Unit) {
    val json = JSONObject()
        .put("title", edits.title.orEmpty())
        .put("text", edits.text.orEmpty())
        .put("primaryHex", edits.primaryHex.orEmpty())
        .put("accentHex", edits.accentHex.orEmpty())
        .toString()
    val script = "$BLOCK_BRIDGE_JS\nwindow.__inkBlockApplyEdits($json);"
    webView.evaluateJavascript(script) { raw ->
        parseBlockSnapshot(raw)?.let(onSnapshot)
    }
}

/**
 * Live block surface: a real WebView showing the bundled block page, with the JS bridge
 * applying saved Inspector edits. The caller keeps at most one of these composed.
 */
@Composable
fun LiveBlockWebSurface(
    record: HtmlBlockRecord,
    edits: HtmlBlockEdits,
    onDomState: (BlockDomSnapshot) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val latestOnDomState by rememberUpdatedState(onDomState)
    val webView = remember(record.id) {
        WebView(context).apply {
            configureBlockWebView(context, this, softwareLayer = true)
            setBackgroundColor(AndroidColor.WHITE)
        }
    }
    var ready by remember(record.id) { mutableStateOf(false) }

    DisposableEffect(record.id) {
        val client = BlockAssetClient(appContext)
        client.onFinished = { ready = true }
        webView.webViewClient = client
        webView.loadUrl(HtmlBlockCatalogue.assetUrl(record))
        onDispose {
            runCatching {
                webView.stopLoading()
                webView.destroy()
            }
        }
    }

    LaunchedEffect(ready, edits.title, edits.text, edits.primaryHex, edits.accentHex) {
        if (!ready) return@LaunchedEffect
        var first = true
        while (true) {
            delay(if (first) 160L else 500L)
            first = false
            applyBlockEdits(webView, edits) { snapshot -> latestOnDomState(snapshot) }
        }
    }

    AndroidView(
        factory = { ctx -> ScaledBlockContainer(ctx, webView) },
        update = {},
        modifier = modifier
    )
}

/**
 * Hosts the live WebView at the web iframe's natural 520 x 325 dp CSS viewport and scales
 * it down as one Android view to the canvas node's zoomed box. The parent Compose box
 * clips and rotates it, so the page keeps the exact web viewport the preview was drawn at.
 */
private class ScaledBlockContainer(context: Context, private val child: WebView) : android.widget.FrameLayout(context) {
    private val density = resources.displayMetrics.density
    private val targetW = (520f * density).roundToInt().coerceAtLeast(520)
    private val targetH = (325f * density).roundToInt().coerceAtLeast(325)

    init {
        clipChildren = true
        clipToPadding = true
        addView(child, LayoutParams(targetW, targetH))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(w, h)
        child.measure(
            MeasureSpec.makeMeasureSpec(targetW, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(targetH, MeasureSpec.EXACTLY)
        )
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val w = right - left
        val h = bottom - top
        child.layout(0, 0, targetW, targetH)
        child.pivotX = 0f
        child.pivotY = 0f
        child.translationX = 0f
        child.translationY = 0f
        child.scaleX = w / targetW.toFloat()
        child.scaleY = h / targetH.toFloat()
    }
}
