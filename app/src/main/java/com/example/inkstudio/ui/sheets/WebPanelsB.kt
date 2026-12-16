package com.example.inkstudio.ui.sheets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.OpenableColumns
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.inkstudio.data.BoardLink
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.data.WheelPalette
import com.example.inkstudio.engine.FigmaBridge
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.GridMode
import com.example.inkstudio.model.InstalledPlugin
import com.example.inkstudio.model.LayerTarget
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val DEFAULT_FIGMA_IMPORT = """
{
  "name": "Figma Hero Card",
  "type": "FRAME",
  "width": 390,
  "height": 700,
  "children": [
    {
      "name": "Hero Button",
      "type": "RECTANGLE",
      "x": 75,
      "y": 120,
      "width": 240,
      "height": 64,
      "cornerRadius": 8,
      "fills": [
        {
          "type": "SOLID",
          "color": {
            "r": 0.92,
            "g": 0.39,
            "b": 0.11
          }
        }
      ]
    },
    {
      "name": "Imported Heading",
      "type": "TEXT",
      "x": 75,
      "y": 210,
      "width": 240,
      "height": 40,
      "characters": "From Figma JSON",
      "style": {
        "fontSize": 24,
        "fontWeight": 700
      },
      "fills": [
        {
          "type": "SOLID",
          "color": {
            "r": 0.96,
            "g": 0.94,
            "b": 0.9
          }
        }
      ]
    }
  ]
}
""".trimIndent()

@Composable
internal fun layerTypeLabel(node: SceneNode): String =
    if (node.benchoBlock != null) "card" else node.type.name.lowercase(Locale.US)

internal fun webCardModifier(pal: WebSheetPalette, shape: Int = 10, top: Int = 7): Modifier =
    Modifier
        .fillMaxWidth()
        .padding(top = top.dp)
        .clip(RoundedCornerShape(shape.dp))
        .background(pal.card)
        .border(1.dp, pal.line, RoundedCornerShape(shape.dp))

/* ================================ IMPORT ================================ */

@Composable
internal fun WebImportTab(
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var figmaInput by remember { mutableStateOf(DEFAULT_FIGMA_IMPORT) }

    fun importUri(uri: android.net.Uri) {
        scope.launch {
            val resolver = context.contentResolver
            val name = runCatching {
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull() ?: uri.lastPathSegment.orEmpty()
            val lower = name.lowercase(Locale.US)
            val mime = runCatching { resolver.getType(uri) }.getOrNull().orEmpty().lowercase(Locale.US)
            when {
                lower.endsWith(".ai") || lower.endsWith(".psd") || lower.endsWith(".pdf") ||
                    mime == "application/pdf" || mime == "application/postscript" || mime == "image/vnd.adobe.photoshop" -> {
                    vm.importDocumentUri(uri.toString())
                }
                lower.endsWith(".svg") || mime == "image/svg+xml" -> {
                    vm.importSvgUri(uri.toString())
                }
                else -> {
                    val text = withContext(Dispatchers.IO) {
                        runCatching { resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
                    }
                    if (text.isNullOrBlank()) {
                        vm.announce("Could not read that file")
                    } else {
                        figmaInput = text
                        val count = vm.importFigmaOrSvg(text)
                        if (count > 0) vm.openSheet(null)
                    }
                }
            }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importUri(uri)
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(bottom = 32.dp)
    ) {
        WebPanelTitle("Bring a file in.", pal, "JSON, SVG, PDF, AI or PSD. It lands on this board.")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .height(156.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(pal.card),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .drawBehind {
                            // web .im-up box-shadow: 0 0 26px rgba(181,131,206,.3)
                            val r = 45.dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    0f to Color(0x29B583CE),
                                    0.422f to Color(0x26B583CE),
                                    0.756f to Color(0x0AB583CE),
                                    1f to Color(0x00B583CE),
                                    center = center,
                                    radius = r
                                ),
                                radius = r,
                                center = center
                            )
                        }
                        .clip(CircleShape)
                        .background(Color(0xFFE2B6F6)),
                    contentAlignment = Alignment.Center
                ) {
                    WebGlyph("upload", 18.dp, Color(0xFF24152E), stroke = 2f)
                }
                Text(
                    text = "Drop a file here",
                    fontFamily = Jakarta,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight(750),
                    letterSpacing = (-0.115).sp,
                    color = pal.ink
                )
                Text(
                    text = "or choose from your device",
                    fontFamily = Jakarta,
                    fontSize = 8.sp,
                    color = pal.muted
                )
                Row(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .height(30.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .border(1.dp, pal.line, RoundedCornerShape(99.dp))
                        .background(pal.card)
                        .clickable { picker.launch(arrayOf("*/*")) }
                        .padding(horizontal = 13.dp)
                        .testTag("import_upload"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WebGlyph("upload", 12.dp, pal.ink)
                    Text(
                        text = "Upload File",
                        fontFamily = Jakarta,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = pal.ink
                    )
                }
            }
        }

        WebSecRow("SUPPORTED", "MAX 50 MB", pal, top = 16.dp)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val formats = listOf("json" to "JSON", "svg" to "SVG", "pdf" to "PDF", "ai" to "AI", "psd" to "PSD")
            formats.forEach { (kind, label) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(pal.card)
                        .border(1.dp, pal.line, RoundedCornerShape(11.dp)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x1A7F7F7F)),
                        contentAlignment = Alignment.Center
                    ) { WebGlyph(kind, 11.dp, pal.ink) }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = label,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 6.4.sp,
                        letterSpacing = 0.512.sp,
                        color = pal.muted
                    )
                }
            }
        }

        WebSecRow("OR MAP DIRECTLY", "JSON / SVG", pal, top = 16.dp)
        val codeShape = RoundedCornerShape(12.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp)
                .height(96.dp)
                .clip(codeShape)
                .background(if (pal.bg == Color(0xFF0A0A0C)) Color(0xFF121216) else Color(0xFFFBF8F1))
                .border(1.dp, pal.line, codeShape)
                .padding(horizontal = 11.dp, vertical = 10.dp)
        ) {
            BasicTextField(
                value = figmaInput,
                onValueChange = { figmaInput = it },
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 7.4.sp,
                    lineHeight = 12.21.sp,
                    color = if (pal.bg == Color(0xFF0A0A0C)) Color(0xFFDCD8D0) else Color(0xFF3E3A35)
                ),
                cursorBrush = SolidColor(pal.lav),
                modifier = Modifier.fillMaxSize().testTag("import_code")
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 9.dp)
                .height(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(pal.card)
                .border(1.dp, pal.line, RoundedCornerShape(11.dp))
                .clickable {
                    val trimmed = figmaInput.trim()
                    if (trimmed.isEmpty()) {
                        vm.announce("Invalid JSON or SVG format")
                    } else {
                        val count = vm.importFigmaOrSvg(figmaInput)
                        if (count > 0) vm.announce("Imported $count layers")
                    }
                }
                .testTag("import_map"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            WebGlyph("json", 13.dp, pal.ink)
            Spacer(Modifier.width(7.dp))
            Text(
                text = "Map JSON / SVG to Board",
                fontFamily = Jakarta,
                fontSize = 8.5.sp,
                fontWeight = FontWeight(750),
                letterSpacing = (-0.085).sp,
                color = pal.ink
            )
        }
    }
}

/* ================================ PLUG-INS ================================ */

@Composable
private fun TwH3(text: String, tw: WebTwPalette, mono: Boolean = false) {
    Text(
        text = if (mono) text.uppercase(Locale.US) else text,
        fontFamily = if (mono) FontFamily.Monospace else Jakarta,
        fontSize = 15.sp,
        lineHeight = 19.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = if (mono) 0.35.sp else 0.sp,
        color = tw.muted,
        maxLines = 1
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WebPluginsTab(
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val tw = webTwPalette(state.themeDark)
    var pluginUrl by remember { mutableStateOf("") }
    var fetchRequested by remember { mutableStateOf(false) }
    var sawFetching by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf<WebCodeOutput?>(null) }
    var uiPreview by remember { mutableStateOf<InstalledPlugin?>(null) }

    LaunchedEffect(state.isFetchingPlugin, state.pluginError) {
        if (state.isFetchingPlugin) {
            sawFetching = true
        } else if (fetchRequested && sawFetching) {
            if (state.pluginError == null) pluginUrl = ""
            fetchRequested = false
            sawFetching = false
        }
    }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Fetch Plugin from Link
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TwH3("Fetch Plugin from Link", tw, mono = true)
                    Text(
                        text = "GITHUB · FIGMA · RAW",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 15.sp,
                        color = tw.ink,
                        maxLines = 1
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val fieldShape = RoundedCornerShape(12.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(fieldShape)
                            .background(tw.surface)
                            .border(0.8.dp, tw.lineStrong, fieldShape)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(start = 12.dp)
                                .size(14.dp)
                                .align(Alignment.CenterStart)
                        ) { WebGlyph("link", 14.dp, tw.muted, stroke = 2f) }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 32.dp, end = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (pluginUrl.isEmpty()) {
                                Text(
                                    text = "https://github.com/owner/figma-plugin or figma.com/community/plugin/...",
                                    fontFamily = Jakarta,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    color = tw.muted,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip
                                )
                            }
                            BasicTextField(
                                value = pluginUrl,
                                onValueChange = { pluginUrl = it },
                                singleLine = true,
                                textStyle = TextStyle(fontFamily = Jakarta, fontSize = 12.sp, lineHeight = 16.sp, color = tw.ink),
                                cursorBrush = SolidColor(tw.accent),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                modifier = Modifier.fillMaxWidth().testTag("plugin_url_input")
                            )
                        }
                    }
                    val fetchDisabled = state.isFetchingPlugin || pluginUrl.trim().isEmpty()
                    Row(
                        modifier = Modifier
                            .alpha(if (fetchDisabled) 0.4f else 1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tw.accent)
                            .clickable(enabled = !fetchDisabled) {
                                fetchRequested = true
                                vm.fetchPluginFromUrl(pluginUrl.trim())
                            }
                            .padding(horizontal = 16.dp)
                            .testTag("plugin_fetch"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (state.isFetchingPlugin) {
                            Canvas(Modifier.size(15.dp)) {
                                val sw = 2.dp.toPx()
                                drawArc(
                                    color = tw.accentInk, startAngle = -90f, sweepAngle = 270f, useCenter = false,
                                    style = Stroke(sw), topLeft = Offset(sw / 2, sw / 2),
                                    size = Size(size.width - sw, size.height - sw)
                                )
                            }
                        } else {
                            WebGlyph("download", 15.dp, tw.accentInk)
                        }
                        Text(
                            text = "Fetch",
                            fontFamily = Jakarta,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = tw.accentInk,
                            maxLines = 1
                        )
                    }
                }
                if (state.pluginError != null) {
                    Text(
                        text = state.pluginError,
                        fontFamily = Jakarta,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = tw.rose,
                        modifier = Modifier.testTag("plugin_error")
                    )
                }
            }

            // Installed Plug-ins
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TwH3("Installed Plug-ins (${state.installedPlugins.size})", tw)
                }
                if (state.installedPlugins.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .webDashedBorder(tw.lineStrong, 12.dp, 0.8.dp)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Paste a GitHub plug-in repo (or a raw manifest.json / JSON / SVG URL) above to pull it into this shelf.",
                            fontFamily = Jakarta,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = tw.muted
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.installedPlugins.forEach { plug ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tw.surface)
                                    .border(0.8.dp, tw.line, RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(Modifier.weight(1f).widthIn(min = 0.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = plug.name,
                                                fontFamily = Jakarta,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = tw.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(tw.surface2)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = plug.kind.uppercase(Locale.US),
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 10.sp,
                                                    lineHeight = 15.sp,
                                                    color = tw.ink,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        if (plug.description.isNotBlank()) {
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = plug.description,
                                                fontFamily = Jakarta,
                                                fontSize = 11.sp,
                                                lineHeight = 16.sp,
                                                color = tw.muted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { vm.removeInstalledPlugin(plug.id) }
                                            .testTag("plugin_remove_${plug.id}"),
                                        contentAlignment = Alignment.Center
                                    ) { WebGlyph("trash", 14.dp, tw.muted) }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (!plug.codeJs.isNullOrBlank() || !plug.rawPayload.isNullOrBlank()) {
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 36.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(tw.accent)
                                                .clickable {
                                                    val raw = plug.rawPayload
                                                    if (!raw.isNullOrBlank()) {
                                                        vm.importFigmaOrSvg(raw)
                                                    } else {
                                                        vm.runInstalledPlugin(plug)
                                                    }
                                                }
                                                .padding(horizontal = 12.dp)
                                                .testTag("plugin_run_${plug.id}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            WebGlyph("play", 13.dp, tw.accentInk, stroke = 2f)
                                            Text("Run on Board", fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tw.accentInk)
                                        }
                                    }
                                    if (!plug.uiHtml.isNullOrBlank()) {
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 36.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(0.8.dp, tw.lineStrong, RoundedCornerShape(8.dp))
                                                .clickable { uiPreview = plug }
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            WebGlyph("external", 13.dp, tw.ink)
                                            Text("Open UI", fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tw.ink)
                                        }
                                    }
                                    if (!plug.codeJs.isNullOrBlank() || !plug.manifestJson.isNullOrBlank()) {
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 36.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(0.8.dp, tw.lineStrong, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    output = WebCodeOutput(
                                                        title = "${plug.name} Source",
                                                        code = plug.codeJs ?: plug.manifestJson.orEmpty(),
                                                        filename = if (!plug.codeJs.isNullOrBlank()) "code.js" else "manifest.json"
                                                    )
                                                }
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            WebGlyph("code", 13.dp, tw.ink)
                                            Text("Code", fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tw.ink)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Export Figma Plugin Package
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().height(0.8.dp).background(tw.line))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TwH3("Export Figma Plugin Package", tw)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(0.8.dp, tw.lineStrong, RoundedCornerShape(12.dp))
                                .clickable {
                                    val pkg = FigmaBridge.exportFigmaPluginPackage(state.nodes, state.artboard, state.tokens)
                                    output = WebCodeOutput("Figma Plugin code.ts", pkg.codeTs, "code.ts")
                                }
                                .testTag("plugins_view_code"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            WebGlyph("code", 15.dp, tw.ink)
                            Text("View code.ts", fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tw.ink, maxLines = 1)
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(0.8.dp, tw.lineStrong, RoundedCornerShape(12.dp))
                                .clickable {
                                    val pkg = FigmaBridge.exportFigmaPluginPackage(state.nodes, state.artboard, state.tokens)
                                    output = WebCodeOutput("Figma manifest.json", pkg.manifestJson, "manifest.json")
                                }
                                .testTag("plugins_view_manifest"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            WebGlyph("sliders", 15.dp, tw.ink)
                            Text("View manifest", fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tw.ink, maxLines = 1)
                        }
                    }
                }
            }
        }

        output?.let { out ->
            WebCodeDialog(out, pal, tw, onDismiss = { output = null }, onAnnounce = vm::announce)
        }
        uiPreview?.let { plug ->
            Dialog(onDismissRequest = { uiPreview = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color(0xA6000000)).padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 620.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(tw.surface)
                            .border(0.8.dp, tw.line, RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${plug.name} · UI Preview",
                                fontFamily = Jakarta, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                color = tw.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).clickable { uiPreview = null },
                                contentAlignment = Alignment.Center
                            ) { WebGlyph("x", 18.dp, tw.muted) }
                        }
                        Box(Modifier.fillMaxWidth().height(0.8.dp).background(tw.line))
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                    loadDataWithBaseURL(null, plug.uiHtml.orEmpty(), "text/html", "utf-8", null)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(384.dp)
                        )
                    }
                }
            }
        }
    }
}

/* ================================ LAYERS ================================ */

private fun webPresetForId(id: String): Artboard? {
    val presets = KitsRepository.ARTBOARD_PRESETS
    return when (id) {
        "ab-first" -> presets.firstOrNull { it.width == 390f && it.height == 700f }
        "ab-iphone" -> presets.firstOrNull { it.width == 393f && it.height == 852f }
        "ab-flip7" -> presets.firstOrNull { it.width == 412f && it.height == 915f }
        "ab-ipad" -> presets.firstOrNull { it.width == 820f && it.height == 1180f }
        "ab-desktop" -> presets.firstOrNull { it.width == 1440f && it.height == 900f }
        "ab-laptop" -> presets.firstOrNull { it.width == 1280f && it.height == 800f }
        "ab-square" -> presets.firstOrNull { it.width == 512f && it.height == 512f }
        "ab-poster" -> presets.firstOrNull { it.width == 1080f && it.height == 1080f }
        "ab-story" -> presets.firstOrNull { it.width == 1080f && it.height == 1920f }
        "ab-feed" -> presets.firstOrNull { it.width == 1080f && it.height == 1350f }
        "ab-a4" -> presets.firstOrNull { it.width == 595f && it.height == 842f }
        "ab-banner" -> presets.firstOrNull { it.width == 1500f && it.height == 500f }
        else -> null
    }
}

@Composable
internal fun WebLayersTab(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val tw = webTwPalette(state.themeDark)
    val groups = listOf(
        "Phone" to listOf("ab-first", "ab-iphone", "ab-flip7"),
        "Tablet" to listOf("ab-ipad"),
        "Desktop" to listOf("ab-desktop", "ab-laptop"),
        "Canvas and print" to listOf("ab-square", "ab-poster", "ab-story", "ab-feed", "ab-a4", "ab-banner")
    )
    Column(
        modifier = modifier.offset(y = (-1.33).dp).verticalScroll(rememberScrollState()).padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Artboard Frame
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TwH3("Artboard Frame", tw)
            Column(verticalArrangement = Arrangement.spacedBy(9.2.dp)) {
                groups.forEach { (label, ids) ->
                    val items = ids.mapNotNull { webPresetForId(it) }
                    if (items.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = label.uppercase(Locale.US),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                lineHeight = 13.5.sp,
                                letterSpacing = 1.44.sp,
                                color = tw.muted
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items.chunked(2).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowItems.forEach { ab ->
                                            val active = state.artboard.width == ab.width && state.artboard.height == ab.height
                                            val shape = RoundedCornerShape(8.dp)
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 40.dp)
                                                    .clip(shape)
                                                    .background(if (active) tw.accent.copy(alpha = 0.15f) else tw.surface2)
                                                    .border(
                                                        0.8.dp,
                                                        if (active) tw.accent else tw.line,
                                                        shape
                                                    )
                                                    .clickable { vm.setArtboard(ab) }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                                    .testTag("layer_preset_${ab.id}"),
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = ab.name.replace(Regex("\\s+\\d.*$"), ""),
                                                    fontFamily = Jakarta,
                                                    fontSize = 11.sp,
                                                    lineHeight = 16.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = tw.ink,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${Math.round(ab.width)}×${Math.round(ab.height)}",
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 9.sp,
                                                    lineHeight = 13.5.sp,
                                                    color = if (active) tw.ink2 else tw.muted,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Scene Stack
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TwH3("Scene Stack (${state.nodes.size})", tw)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val reversed = state.nodes.asReversed()
                reversed.forEachIndexed { revIdx, node ->
                    val actualIdx = state.nodes.size - 1 - revIdx
                    val isSel = state.selectedIds.contains(node.id)
                    val rowShape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(rowShape)
                            .background(if (isSel) tw.surface2 else tw.surface)
                            .border(0.8.dp, if (isSel) tw.accent else tw.line, rowShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("layer_row_${node.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(min = 0.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable {
                                    vm.selectOnlyLayer(LayerTarget(nodeId = node.id))
                                    vm.openSheet(SheetTab.INSPECTOR)
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = node.name,
                                fontFamily = Jakarta,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tw.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${layerTypeLabel(node)} · ${Math.round(node.opacity * 100)}% · ${node.blendMode.name.lowercase(Locale.US)}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 16.5.sp,
                                color = tw.muted,
                                maxLines = 1
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val upDisabled = actualIdx >= state.nodes.size - 1
                            val downDisabled = actualIdx <= 0
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .alpha(if (upDisabled) 0.25f else 1f)
                                    .clickable(enabled = !upDisabled) { vm.moveLayerBy(node.id, -1) }
                                    .testTag("layer_up_${node.id}"),
                                contentAlignment = Alignment.Center
                            ) { WebGlyph("arrowUp", 15.dp, tw.ink2) }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .alpha(if (downDisabled) 0.25f else 1f)
                                    .clickable(enabled = !downDisabled) { vm.moveLayerBy(node.id, 1) }
                                    .testTag("layer_down_${node.id}"),
                                contentAlignment = Alignment.Center
                            ) { WebGlyph("arrowDown", 15.dp, tw.ink2) }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { vm.toggleLayerVisibility(LayerTarget(nodeId = node.id)) }
                                    .testTag("layer_eye_${node.id}"),
                                contentAlignment = Alignment.Center
                            ) { WebGlyph(if (node.visible) "eye" else "eyeOff", 15.dp, tw.ink2) }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { vm.toggleLayerLocked(LayerTarget(nodeId = node.id)) }
                                    .testTag("layer_lock_${node.id}"),
                                contentAlignment = Alignment.Center
                            ) { WebGlyph(if (node.locked) "lock" else "unlock", 15.dp, tw.ink2) }
                        }
                    }
                }
            }
        }
    }
}

/* ================================ SHARE ================================ */

@Composable
private fun webBreakAll(s: String): String {
    val sb = StringBuilder(s.length * 2)
    s.forEach { ch -> sb.append(ch); sb.append('\u200B') }
    return sb.toString()
}

@Composable
internal fun WebShareTab(
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tw = webTwPalette(state.themeDark)
    val artboard = state.artboard
    val snapshot = currentSnapshot(state)
    val encoded = BoardLink.encode(snapshot).substringAfter("board=")
    val link = "https://motionlab.studio/studio#board=$encoded"
    val embed = "<iframe src=\"$link\" width=\"100%\" height=\"640\" style=\"border:0\" title=\"${artboard.name} — Ink Studio board\"></iframe>"

    val fontResolver = androidx.compose.ui.platform.LocalFontFamilyResolver.current
    val textMeasurer = remember(fontResolver) {
        androidx.compose.ui.text.TextMeasurer(
            fontResolver,
            androidx.compose.ui.unit.Density(1f, 1f),
            androidx.compose.ui.unit.LayoutDirection.Ltr
        )
    }
    fun doPosterShare(shareTitle: String, announceText: String) {
        scope.launch {
            val file = runCatching {
                com.example.inkstudio.data.ExportFiles.posterFile(
                    context = context,
                    artboard = artboard,
                    nodes = state.nodes,
                    themeDark = state.themeDark,
                    timeMs = state.motion.currentTimeMs,
                    textMeasurer = textMeasurer
                )
            }.getOrNull()
            if (file != null) {
                val shared = com.example.inkstudio.data.ExportFiles.share(context, listOf(file), "image/png", shareTitle)
                vm.announce(if (shared) announceText else "Saved ${file.name}")
            } else {
                vm.announce("Could not render poster")
            }
        }
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(bottom = 32.dp)
    ) {
        WebPanelTitle("Send the board.", pal, "Poster sharing is live. The board link carries a copy of this board.", uppercaseTitle = true)

        // Board card
        val boardShape = RoundedCornerShape(13.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 9.dp)
                .clip(boardShape)
                .background(pal.card)
                .border(1.dp, pal.line, boardShape)
                .padding(9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(pal.bg)
                    .border(1.dp, pal.line, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                // Web's Share card renders its thumbnail from the Export tab's posterUrl,
                // which is null until Export renders one; the card shows the size label.
                Text(
                    text = "${Math.round(artboard.width)}×${Math.round(artboard.height)}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 5.sp,
                    color = pal.muted
                )
            }
            Column(Modifier.weight(1f).widthIn(min = 0.dp)) {
                Text(
                    text = artboard.name,
                    fontFamily = Jakarta,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight(750),
                    color = pal.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${Math.round(artboard.width)} × ${Math.round(artboard.height)} · ${state.nodes.size} LAYERS",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 5.7.sp,
                    letterSpacing = 0.456.sp,
                    color = pal.muted,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .padding(horizontal = 5.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "POSTER",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 5.3.sp,
                    letterSpacing = 0.53.sp,
                    color = pal.ink
                )
            }
        }

        WebLiSec("LINK", "SHARED COPY", pal)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(pal.bg)
                .border(1.dp, pal.line, RoundedCornerShape(8.dp))
                .padding(7.dp)
        ) {
            Text(
                text = webBreakAll(link),
                fontFamily = FontFamily.Monospace,
                fontSize = 5.6.sp,
                lineHeight = 8.4.sp,
                color = pal.muted,
                maxLines = 6,
                overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth().heightIn(max = 52.dp).clipToBounds().testTag("share_link_code")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.card)
                    .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                    .clickable {
                        clipboard.setText(AnnotatedString(link))
                        vm.announce("Board link copied")
                    }
                    .testTag("share_copy_link"),
                contentAlignment = Alignment.Center
            ) {
                Text("Copy link", fontFamily = Jakarta, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, color = pal.ink)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.ink)
                    .clickable {
                        clipboard.setText(AnnotatedString(embed))
                        vm.announce("Embed code copied")
                    }
                    .testTag("share_copy_embed"),
                contentAlignment = Alignment.Center
            ) {
                Text("Copy embed", fontFamily = Jakarta, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, color = pal.bg)
            }
        }
        WebNote("Opens a copy of this board — edits stay on your device.", pal, Modifier.padding(top = 8.dp))
        WebLiSec("EMBED", "IFRAME · 100% × 640", pal)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(pal.bg)
                .border(1.dp, pal.line, RoundedCornerShape(8.dp))
                .padding(7.dp)
        ) {
            Text(
                text = webBreakAll(embed),
                fontFamily = FontFamily.Monospace,
                fontSize = 5.6.sp,
                lineHeight = 8.4.sp,
                color = pal.muted,
                maxLines = 6,
                overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth().heightIn(max = 52.dp).clipToBounds()
            )
        }

        // WHAT IS REAL
        WebLiSec("WHAT IS REAL", "POSTER", pal)
        Column(
            modifier = webCardModifier(pal, 10, 7).padding(horizontal = 9.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 28.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("FILE", fontFamily = FontFamily.Monospace, fontSize = 5.4.sp, letterSpacing = 0.54.sp, color = pal.muted)
                Text(
                    "PNG poster · ${Math.round(artboard.width)} × ${Math.round(artboard.height)}",
                    fontFamily = FontFamily.Monospace, fontSize = 6.6.sp, color = pal.ink, maxLines = 1
                )
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 28.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SHARE", fontFamily = FontFamily.Monospace, fontSize = 5.4.sp, letterSpacing = 0.54.sp, color = pal.muted)
                Text("System share sheet", fontFamily = FontFamily.Monospace, fontSize = 6.6.sp, color = pal.ink, maxLines = 1)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.card)
                    .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                    .clickable {
                        doPosterShare("Export poster", "Exported poster")
                    }
                    .testTag("share_export_poster"),
                contentAlignment = Alignment.Center
            ) {
                Text("Export poster", fontFamily = Jakarta, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, color = pal.ink)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(pal.ink)
                    .clickable {
                        doPosterShare("Share poster", "Shared poster")
                    }
                    .testTag("share_share_poster"),
                contentAlignment = Alignment.Center
            ) {
                Text("Share poster", fontFamily = Jakarta, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, color = pal.bg)
            }
        }
    }
}

/* ================================ STATES ================================ */

private fun isNetworkOnline(context: Context): Boolean {
    return try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (e: Exception) {
        // navigator.onLine equivalent when the platform blocks the query.
        true
    }
}

@Composable
private fun rememberOnline(context: Context): androidx.compose.runtime.MutableState<Boolean> {
    val online = remember { mutableStateOf(isNetworkOnline(context)) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                online.value = isNetworkOnline(context)
            }
        }
        runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
        online.value = isNetworkOnline(context)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    return online
}

@Composable
private fun StateCard(
    tag: String,
    art: @Composable () -> Unit,
    artModifier: Modifier,
    title: String,
    body: String,
    buttonLabel: String,
    primary: Boolean,
    pal: WebSheetPalette,
    onClick: () -> Unit,
    buttonTag: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(13.dp)
    Column(
        modifier = modifier
            .height(206.dp)
            .clip(shape)
            .background(pal.card)
            .border(1.dp, pal.line, shape)
            .padding(8.dp)
    ) {
        Text(
            text = tag,
            fontFamily = FontFamily.Monospace,
            fontSize = 5.1.sp,
            letterSpacing = 0.714.sp,
            color = pal.muted
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .height(86.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(pal.bg)
                .then(artModifier),
            contentAlignment = Alignment.Center
        ) { art() }
        Text(
            text = title,
            fontFamily = Jakarta,
            fontSize = 8.8.sp,
            lineHeight = 9.68.sp,
            fontWeight = FontWeight(750),
            color = pal.ink,
            modifier = Modifier.padding(top = 7.dp)
        )
        Text(
            text = body,
            fontFamily = Jakarta,
            fontSize = 6.8.sp,
            lineHeight = 9.52.sp,
            color = pal.muted,
            modifier = Modifier.padding(top = 3.dp)
        )
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (primary) pal.ink else pal.bg)
                .then(if (primary) Modifier else Modifier.border(1.dp, pal.line, RoundedCornerShape(7.dp)))
                .clickable { onClick() }
                .testTag(buttonTag),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = buttonLabel,
                fontFamily = Jakarta,
                fontSize = 6.6.sp,
                fontWeight = FontWeight.Bold,
                color = if (primary) pal.bg else pal.ink
            )
        }
    }
}

@Composable
internal fun WebStatesTab(
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val online = rememberOnline(context)
    var readState by remember { mutableStateOf("idle") }
    var readCount by remember { mutableStateOf(0) }
    var readJob by remember { mutableStateOf<Job?>(null) }
    val latestNodeCount by rememberUpdatedState(state.nodes.size)
    val latestArtboard by rememberUpdatedState(state.artboard)

    fun stopRead() {
        readJob?.cancel()
        readJob = null
        readState = "stopped"
        readCount = 0
    }
    fun startRead() {
        readJob?.cancel()
        readState = "loading"
        readCount = 0
        readJob = scope.launch {
            delay(900)
            readCount = latestNodeCount
            readState = "ready"
        }
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(bottom = 32.dp)
    ) {
        WebPanelTitle(
            "Four states, one voice.",
            pal,
            "Every panel uses these. Same frame, same copy, same weight.",
            uppercaseTitle = true
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StateCard(
                    tag = "EMPTY",
                    art = {
                        if (state.nodes.isEmpty()) {
                            Box(
                                modifier = Modifier.size(26.dp),
                                contentAlignment = Alignment.Center
                            ) { Text("+", fontSize = 16.sp, color = pal.muted) }
                        } else {
                            Text("${state.nodes.size}", fontSize = 22.sp, fontWeight = FontWeight(750), color = pal.ink)
                        }
                    },
                    artModifier = if (state.nodes.isEmpty()) {
                        Modifier.webDashedBorder(pal.line, 9.dp, 1.dp)
                    } else Modifier.border(1.dp, pal.line, RoundedCornerShape(9.dp)),
                    title = if (state.nodes.isEmpty()) "No layers yet" else "Board has layers",
                    body = if (state.nodes.isEmpty()) "Draw a shape or drop a block to start the board." else "This board has ${state.nodes.size} layers.",
                    buttonLabel = if (state.nodes.isEmpty()) "Draw a shape" else "Open shapes",
                    primary = true,
                    pal = pal,
                    onClick = { vm.openSheet(SheetTab.SHAPES) },
                    buttonTag = "state_open_shapes",
                    modifier = Modifier.weight(1f)
                )
                StateCard(
                    tag = "LOADING",
                    art = {
                        if (readState == "loading") {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    listOf(1f, 0.82f, 0.64f, 0.44f).forEach { f ->
                                        Box(
                                            Modifier
                                                .fillMaxWidth(f)
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(pal.muted.copy(alpha = 0.45f))
                                        )
                                    }
                                }
                            }
                        } else if (readState == "ready") {
                            Box(
                                modifier = Modifier.size(26.dp),
                                contentAlignment = Alignment.Center
                            ) { Text("✓", fontSize = 12.sp, color = pal.ink) }
                        } else {
                            Text(
                                text = if (readState == "stopped") "STOPPED" else "NOT READ",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 6.sp,
                                letterSpacing = 0.72.sp,
                                color = pal.muted
                            )
                        }
                    },
                    artModifier = Modifier.border(1.dp, pal.line, RoundedCornerShape(9.dp)),
                    title = when (readState) {
                        "loading" -> "Loading board"
                        "ready" -> "Board is ready"
                        "stopped" -> "Read stopped"
                        else -> "Board not read yet"
                    },
                    body = when (readState) {
                        "loading" -> "Reading ${state.nodes.size} layers and the ${Math.round(state.artboard.width)} × ${Math.round(state.artboard.height)} square."
                        "ready" -> "$readCount layers read from the saved copy."
                        "stopped" -> "The read stopped. The canvas is unchanged."
                        else -> "Read the saved board from this device."
                    },
                    buttonLabel = when (readState) {
                        "loading" -> "Cancel"
                        "ready" -> "Read again"
                        else -> "Read board"
                    },
                    primary = readState != "loading",
                    pal = pal,
                    onClick = { if (readState == "loading") stopRead() else startRead() },
                    buttonTag = "state_read_board",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StateCard(
                    tag = "OFFLINE",
                    art = {
                        Text(
                            text = if (online.value) "ONLINE" else "OFFLINE",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 6.sp,
                            letterSpacing = 0.72.sp,
                            color = if (online.value) pal.muted else Color(0xFFFB4F8F)
                        )
                    },
                    artModifier = Modifier.border(
                        1.dp,
                        if (online.value) pal.line else Color(0xFFFB4F8F),
                        RoundedCornerShape(9.dp)
                    ),
                    title = if (online.value) "You are online" else "You are offline",
                    body = if (online.value) "The board can save and share." else "Changes stay on this phone and save when you reconnect.",
                    buttonLabel = "Check now",
                    primary = false,
                    pal = pal,
                    onClick = { online.value = isNetworkOnline(context) },
                    buttonTag = "state_check_now",
                    modifier = Modifier.weight(1f)
                )
                StateCard(
                    tag = "ERROR",
                    art = {
                        Box(
                            modifier = Modifier.size(26.dp),
                            contentAlignment = Alignment.Center
                        ) { Text("✓", fontSize = 12.sp, color = pal.ink) }
                    },
                    artModifier = Modifier.border(1.dp, pal.line, RoundedCornerShape(9.dp)),
                    title = "No board link error",
                    body = "A broken board link shows this card. The last one opened cleanly.",
                    buttonLabel = "Open share",
                    primary = false,
                    pal = pal,
                    onClick = { vm.openSheet(SheetTab.SHARE) },
                    buttonTag = "state_open_share",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .padding(horizontal = 9.dp, vertical = 7.dp)
        ) {
            Text(
                text = "COPY · SHORT TITLE, ONE LINE OF HELP, NEVER BLAME THE PERSON.",
                fontFamily = FontFamily.Monospace,
                fontSize = 5.8.sp,
                lineHeight = 9.28.sp,
                letterSpacing = 0.29.sp,
                color = pal.muted
            )
        }
    }
}

/* ================================ SETTINGS ================================ */

@Composable
private fun TogglePill(label: String, pressed: Boolean, pal: WebSheetPalette, onClick: () -> Unit, tag: String) {
    Box(
        modifier = Modifier
            .height(20.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (pressed) pal.ink else Color.Transparent)
            .border(1.dp, if (pressed) Color.Transparent else pal.line, RoundedCornerShape(5.dp))
            .clickable { onClick() }
            .padding(horizontal = 7.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 5.8.sp,
            color = if (pressed) pal.bg else pal.muted
        )
    }
}

@Composable
private fun SettingRow(
    key: String,
    pal: WebSheetPalette,
    first: Boolean,
    trailing: @Composable () -> Unit
) {
    if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 28.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = key,
            fontFamily = FontFamily.Monospace,
            fontSize = 5.4.sp,
            letterSpacing = 0.54.sp,
            color = pal.muted
        )
        trailing()
    }
}

@Composable
internal fun WebSettingsTab(
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(bottom = 32.dp)
    ) {
        WebLiSec("THEME", "REAL", pal)
        Column(
            modifier = webCardModifier(pal, 10, 7).padding(horizontal = 9.dp, vertical = 8.dp)
        ) {
            SettingRow("MODE", pal, true) {
                TogglePill(if (state.themeDark) "Dark" else "Light", state.themeDark, pal, { vm.toggleTheme() }, "settings_theme")
            }
        }

        WebLiSec("WHEELS", "PALETTE", pal)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple(WheelPalette.GOO, "Goo", "PINK TO VIOLET"),
                Triple(WheelPalette.THERMAL, "Thermal", "FLIR RAMP")
            ).forEach { (p, title, sub) ->
                val on = state.wheelPalette == p
                val shape = RoundedCornerShape(12.dp)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(if (on) Color(0x1F638BFF) else pal.card)
                        .border(1.dp, if (on) Color(0xFF638BFF) else pal.line, shape)
                        .clickable { vm.setWheelPalette(p) }
                        .padding(8.dp)
                        .testTag("settings_wheel_${p.name.lowercase(Locale.US)}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Canvas(Modifier.size(32.dp)) {
                        val r = size.width / 2f
                        val stops = if (p == WheelPalette.GOO) {
                            arrayOf(
                                0f to Color(0xFFFFC4C8),
                                0.45f to Color(0xFFF6B3D4),
                                0.72f to Color(0xFFC98FE0),
                                1f to Color(0xFF638BFF)
                            )
                        } else {
                            arrayOf(
                                0f to Color(0xFFFFF2B0),
                                0.42f to Color(0xFFFF8A3D),
                                0.76f to Color(0xFFFB4F8F),
                                1f to Color(0xFF3A2A55)
                            )
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colorStops = stops,
                                center = Offset(size.width * 0.36f, size.height * 0.32f),
                                radius = size.width * 0.95f
                            ),
                            radius = r
                        )
                        drawCircle(pal.line, radius = r, style = Stroke(1.dp.toPx()))
                    }
                    Column(Modifier.weight(1f).widthIn(min = 0.dp)) {
                        Text(
                            text = title,
                            fontFamily = Jakarta,
                            fontSize = 8.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = pal.ink,
                            maxLines = 1
                        )
                        Text(
                            text = sub,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 5.sp,
                            lineHeight = 7.5.sp,
                            letterSpacing = 0.2.sp,
                            color = pal.muted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        WebLiSec("GRID", "BOARD", pal)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf(
                GridMode.DOTS to "Dots",
                GridMode.LINES to "Lines",
                GridMode.ISOMETRIC to "Iso",
                GridMode.NONE to "None"
            ).forEach { (mode, label) ->
                val on = state.gridMode == mode
                val shape = RoundedCornerShape(8.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 30.dp)
                        .clip(shape)
                        .background(if (on) pal.ink else pal.card)
                        .border(1.dp, if (on) Color.Transparent else pal.line, shape)
                        .clickable { vm.setGridMode(mode) }
                        .testTag("settings_grid_${mode.name.lowercase(Locale.US)}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = Jakarta,
                        fontSize = 6.6.sp,
                        color = if (on) pal.bg else pal.muted
                    )
                }
            }
        }

        WebLiSec("SNAP", "3 RULES", pal)
        Column(
            modifier = webCardModifier(pal, 10, 7).padding(horizontal = 9.dp, vertical = 8.dp)
        ) {
            SettingRow("SNAP TO GRID", pal, true) {
                TogglePill(if (state.snapToGrid) "On" else "Off", state.snapToGrid, pal, { vm.setSnapToGrid(!state.snapToGrid) }, "settings_snap_grid")
            }
            SettingRow("SNAP TO PIXEL", pal, false) {
                TogglePill(if (state.snapToPixel) "On" else "Off", state.snapToPixel, pal, { vm.setSnapToPixel(!state.snapToPixel) }, "settings_snap_pixel")
            }
            SettingRow("SMART GUIDES", pal, false) {
                TogglePill(if (state.smartGuidesEnabled) "On" else "Off", state.smartGuidesEnabled, pal, { vm.setSmartGuidesEnabled(!state.smartGuidesEnabled) }, "settings_snap_guides")
            }
        }

        WebLiSec("SHORTCUTS", "KEYBOARD", pal)
        Column(
            modifier = webCardModifier(pal, 10, 7).padding(horizontal = 9.dp, vertical = 8.dp)
        ) {
            listOf("Undo" to "⌘ Z", "Redo" to "⇧ ⌘ Z", "Duplicate" to "⌘ D", "Deselect" to "ESC").forEachIndexed { i, (k, v) ->
                SettingRow(k, pal, i == 0) {
                    Text(
                        text = v,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 6.6.sp,
                        color = pal.ink
                    )
                }
            }
        }
    }
}
