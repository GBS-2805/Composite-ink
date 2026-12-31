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
import androidx.compose.foundation.layout.sizeIn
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.inkstudio.data.DeviceKind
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.example.inkstudio.data.AppSettingsStore
import com.example.inkstudio.data.BoardLink
import com.example.inkstudio.data.DeviceFrames
import com.example.inkstudio.data.GuidePrefs
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.data.LayerTree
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
    val scrollState = rememberScrollState()
    LaunchedEffect(state.lastImportReport) {
        if (state.lastImportReport != null) scrollState.animateScrollTo(0)
    }

    Column(
        modifier = modifier.verticalScroll(scrollState).padding(bottom = 32.dp)
    ) {
        WebPanelTitle("Bring a file in.", pal, "JSON, SVG, PDF, AI or PSD. It lands on this board.")

        state.lastImportReport?.let { report ->
            Box(modifier = Modifier.padding(top = 12.dp)) {
                ImportReportCard(report)
            }
        }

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
                    fontSize = 14.sp,
                    fontWeight = FontWeight(750),
                    letterSpacing = (-0.115).sp,
                    color = pal.ink
                )
                Text(
                    text = "or choose from your device",
                    fontFamily = Jakarta,
                    fontSize = 12.sp,
                    color = pal.muted
                )
                Row(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .height(30.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .border(1.dp, pal.line, RoundedCornerShape(99.dp))
                        .background(pal.card)
                        .clickable {
                            vm.clearSvgError()
                            picker.launch(arrayOf("*/*"))
                        }
                        .padding(horizontal = 13.dp)
                        .testTag("import_upload"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WebGlyph("upload", 12.dp, pal.ink)
                    Text(
                        text = "Upload File",
                        fontFamily = Jakarta,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = pal.ink
                    )
                }
            }
        }

        WebSecRow("SUPPORTED", "MAX 64 MB", pal, top = 16.dp)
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
                        fontSize = 11.sp,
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
                    fontSize = 11.5.sp,
                    lineHeight = 19.sp,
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
                fontSize = 12.5.sp,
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
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    TwH3("Fetch Plugin from Link", tw, mono = true)
                    Text(
                        text = "GITHUB · FIGMA · RAW",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        letterSpacing = 0.5.sp,
                        color = tw.muted,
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
                            .heightIn(min = 48.dp)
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
                                    text = "Paste a plug-in URL",
                                    fontFamily = Jakarta,
                                    fontSize = 14.sp,
                                    lineHeight = 18.7.sp,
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
                                textStyle = TextStyle(fontFamily = Jakarta, fontSize = 14.sp, lineHeight = 18.7.sp, color = tw.ink),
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
                            fontSize = 14.sp,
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
                        fontSize = 14.sp,
                        lineHeight = 18.7.sp,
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
                            fontSize = 14.sp,
                            lineHeight = 18.7.sp,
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
                                                fontSize = 14.sp,
                                                lineHeight = 18.7.sp,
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
                                                    fontSize = 13.5.sp,
                                                    lineHeight = 20.2.sp,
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
                                                fontSize = 14.sp,
                                                lineHeight = 20.4.sp,
                                                color = tw.muted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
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
                                                .heightIn(min = 48.dp)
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
                                            Text("Run on Board", fontFamily = Jakarta, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = tw.accentInk)
                                        }
                                    }
                                    if (!plug.uiHtml.isNullOrBlank()) {
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(0.8.dp, tw.lineStrong, RoundedCornerShape(8.dp))
                                                .clickable { uiPreview = plug }
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            WebGlyph("external", 13.dp, tw.ink)
                                            Text("Open UI", fontFamily = Jakarta, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tw.ink)
                                        }
                                    }
                                    if (!plug.codeJs.isNullOrBlank() || !plug.manifestJson.isNullOrBlank()) {
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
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
                                            Text("Code", fontFamily = Jakarta, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tw.ink)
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
                            Text("View code.ts", fontFamily = Jakarta, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tw.ink, maxLines = 1)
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
                            Text("View manifest", fontFamily = Jakarta, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tw.ink, maxLines = 1)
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
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { uiPreview = null }
                                    .semantics { contentDescription = "Close preview" },
                                contentAlignment = Alignment.Center
                            ) { WebGlyph("x", 18.dp, tw.muted) }
                        }
                        Box(Modifier.fillMaxWidth().height(0.8.dp).background(tw.line))
                        var previewUnavailable by remember(plug.id) { mutableStateOf(false) }
                        if (previewUnavailable) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(384.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Preview unavailable on this device.",
                                    fontFamily = Jakarta,
                                    fontSize = 15.sp,
                                    color = tw.muted
                                )
                            }
                        } else {
                            AndroidView(
                                factory = { ctx ->
                                    try {
                                        WebView(ctx).apply {
                                            setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                            setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_BOUND, true)
                                            webViewClient = object : android.webkit.WebViewClient() {
                                                override fun onRenderProcessGone(
                                                    view: WebView?,
                                                    detail: android.webkit.RenderProcessGoneDetail?
                                                ): Boolean {
                                                    view?.let { com.example.inkstudio.ui.studio.safeDestroyBlockWebView(it) }
                                                    previewUnavailable = true
                                                    return true
                                                }
                                            }
                                            loadDataWithBaseURL(null, plug.uiHtml.orEmpty(), "text/html", "utf-8", null)
                                        }
                                    } catch (_: Throwable) {
                                        previewUnavailable = true
                                        android.view.View(ctx)
                                    }
                                },
                                onRelease = { view ->
                                    if (view is WebView) {
                                        com.example.inkstudio.ui.studio.safeDestroyBlockWebView(view)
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
}

private val FRAME_DEVICE_GROUPS = listOf(
    DeviceKind.PHONE to "Phone",
    DeviceKind.TABLET to "Tablet",
    DeviceKind.LAPTOP to "Laptop"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WebFrameTab(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val tw = webTwPalette(state.themeDark)
    val artboard = state.artboard
    val curDevice = artboard.device
    val currentFrame = DeviceFrames.find(curDevice)
    val recentFrames = state.recentDeviceIds.mapNotNull { DeviceFrames.find(it) }
    val groups = KitsRepository.ARTBOARD_GROUPS
    val headShape = RoundedCornerShape(12.dp)
    val focusManager = LocalFocusManager.current
    val nameFocusRequester = remember { FocusRequester() }
    var nameDraft by remember(artboard.id, artboard.name) {
        mutableStateOf(TextFieldValue(artboard.name.take(60), selection = TextRange(0, artboard.name.take(60).length)))
    }
    val trimmedName = nameDraft.text.trim().take(60)
    val canSaveName = trimmedName.isNotEmpty() && trimmedName != artboard.name
    val cancelName = {
        nameDraft = TextFieldValue(artboard.name.take(60))
        focusManager.clearFocus()
    }
    val saveName = {
        val next = nameDraft.text.trim().take(60)
        if (next.isNotEmpty() && next != artboard.name) {
            vm.renameArtboard(next)
            focusManager.clearFocus()
            vm.openSheet(null)
        }
    }
    LaunchedEffect(state.focusArtboardName, artboard.id) {
        if (state.focusArtboardName) {
            delay(60)
            val current = artboard.name.take(60)
            nameDraft = TextFieldValue(current, selection = TextRange(0, current.length))
            nameFocusRequester.requestFocus()
            vm.clearFrameNameFocus()
        }
    }
    Column(
        modifier = modifier.offset(y = (-1.33).dp).verticalScroll(rememberScrollState()).padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "BOARD NAME",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.5.sp,
                lineHeight = 18.8.sp,
                letterSpacing = 1.44.sp,
                color = tw.muted
            )
            BasicTextField(
                value = nameDraft,
                onValueChange = { next ->
                    nameDraft = if (next.text.length <= 60) next else next.copy(text = next.text.take(60), selection = TextRange(60))
                },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = Jakarta,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tw.ink
                ),
                cursorBrush = SolidColor(tw.ink),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { saveName() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tw.surface2)
                    .border(0.8.dp, tw.line, RoundedCornerShape(10.dp))
                    .focusRequester(nameFocusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                            cancelName()
                            true
                        } else false
                    }
                    .testTag("frame_name_field"),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (nameDraft.text.isEmpty()) {
                            Text(
                                text = "Board name",
                                fontFamily = Jakarta,
                                fontSize = 14.sp,
                                color = tw.muted
                            )
                        }
                        inner()
                    }
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(tw.surface2)
                        .border(0.8.dp, tw.line, RoundedCornerShape(10.dp))
                        .clickable(onClick = cancelName)
                        .testTag("frame_name_cancel"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cancel", fontFamily = Jakarta, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = tw.ink)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (canSaveName) tw.accent else tw.surface3)
                        .clickable(enabled = canSaveName, onClick = saveName)
                        .testTag("frame_name_save"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Save",
                        fontFamily = Jakarta,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (canSaveName) tw.accentInk else tw.muted
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(headShape)
                .background(tw.surface2)
                .border(0.8.dp, tw.line, headShape)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("frame_current_head"),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = artboard.name,
                    fontFamily = Jakarta,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tw.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).widthIn(min = 0.dp)
                )
                Text(
                    text = "${Math.round(artboard.width)}×${Math.round(artboard.height)}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    lineHeight = 19.1.sp,
                    color = tw.ink2,
                    maxLines = 1
                )
            }
            Text(
                text = if (currentFrame == null) "No frame" else "Frame · ${currentFrame.name}",
                fontFamily = FontFamily.Monospace,
                fontSize = 13.5.sp,
                lineHeight = 18.9.sp,
                letterSpacing = 0.6.sp,
                color = tw.muted,
                maxLines = 1
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TwH3("Board presets", tw)
            Column(verticalArrangement = Arrangement.spacedBy(9.2.dp)) {
                groups.forEach { (label, items) ->
                    if (items.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = label.uppercase(Locale.US),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.5.sp,
                                lineHeight = 18.8.sp,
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
                                            val active = artboard.width == ab.width && artboard.height == ab.height && artboard.device == ab.device
                                            val shape = RoundedCornerShape(8.dp)
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(shape)
                                                    .background(if (active) tw.accent.copy(alpha = 0.15f) else tw.surface2)
                                                    .border(
                                                        0.8.dp,
                                                        if (active) tw.accent else tw.line,
                                                        shape
                                                    )
                                                    .clickable {
                                                        vm.setArtboard(ab)
                                                        vm.openSheet(null)
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                                    .testTag("layer_preset_${ab.id}"),
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = ab.name,
                                                    fontFamily = Jakarta,
                                                    fontSize = 14.sp,
                                                    lineHeight = 21.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = tw.ink,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${Math.round(ab.width)}×${Math.round(ab.height)}",
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 12.5.sp,
                                                    lineHeight = 18.8.sp,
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

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TwH3("Device frame", tw)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FrameChip("No frame", curDevice.isBlank(), "device_frame_none", tw) {
                    vm.setDevice("")
                    vm.openSheet(null)
                }
            }
            if (recentFrames.isNotEmpty()) {
                Text(
                    text = "Recent",
                    fontFamily = Jakarta,
                    fontSize = 14.sp,
                    lineHeight = 18.7.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tw.muted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    recentFrames.forEach { f ->
                        FrameChip(f.name, curDevice == f.id, "frame_recent_${f.id}", tw) {
                            vm.setDevice(f.id)
                            vm.openSheet(null)
                        }
                    }
                }
            }
            FRAME_DEVICE_GROUPS.forEach { (kind, label) ->
                val frames = DeviceFrames.ALL.values.filter { it.kind == kind }
                if (frames.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = label.uppercase(Locale.US),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.5.sp,
                            lineHeight = 18.8.sp,
                            letterSpacing = 1.44.sp,
                            color = tw.muted
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            frames.forEach { f ->
                                FrameChip(f.name, curDevice == f.id, "device_frame_${f.id}", tw) {
                                    vm.setDevice(f.id)
                                    vm.openSheet(null)
                                }
                            }
                        }
                    }
                }
            }
            if (curDevice.isNotBlank()) {
                Text(
                    text = "Finish",
                    fontFamily = Jakarta,
                    fontSize = 14.sp,
                    lineHeight = 18.7.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tw.muted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FrameChip("Model colour", artboard.deviceFinish == "", "device_finish_auto", tw) {
                        vm.setDeviceFinish("")
                    }
                    DeviceFrames.FINISHES.forEach { f ->
                        FrameChip(f.name, artboard.deviceFinish == f.id, "device_finish_${f.id}", tw) {
                            vm.setDeviceFinish(f.id)
                        }
                    }
                }
            }
        }
    }
}


/* ================================ LAYERS ================================ */

@Composable
private fun FrameChip(
    label: String,
    selected: Boolean,
    testTag: String,
    tw: WebTwPalette,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) tw.accent.copy(alpha = 0.15f) else tw.surface2)
            .border(0.8.dp, if (selected) tw.accent else tw.line, shape)
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = Jakarta,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = tw.ink,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WebLayersTab(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val tw = webTwPalette(state.themeDark)
    val groups = KitsRepository.ARTBOARD_GROUPS
    Column(
        modifier = modifier.offset(y = (-1.33).dp).verticalScroll(rememberScrollState()).padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Artboard Frame
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TwH3("Artboard Frame", tw)
            Column(verticalArrangement = Arrangement.spacedBy(9.2.dp)) {
                groups.forEach { (label, items) ->
                    if (items.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = label.uppercase(Locale.US),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.5.sp,
                                lineHeight = 18.8.sp,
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
                                            val active = state.artboard.width == ab.width && state.artboard.height == ab.height && state.artboard.device == ab.device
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
                                                    text = ab.name,
                                                    fontFamily = Jakarta,
                                                    fontSize = 14.sp,
                                                    lineHeight = 21.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = tw.ink,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${Math.round(ab.width)}×${Math.round(ab.height)}",
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 12.5.sp,
                                                    lineHeight = 18.8.sp,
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

        // Device Frame: put any model's frame around this board, or remove it.
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TwH3("Device Frame", tw)
            val curDevice = state.artboard.device
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FrameChip("None", curDevice == "", "device_frame_none", tw) { vm.setDevice("") }
                DeviceFrames.ALL.values.forEach { f ->
                    FrameChip(f.name, curDevice == f.id, "device_frame_${f.id}", tw) { vm.setDevice(f.id) }
                }
            }
            if (curDevice.isNotBlank()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FrameChip("Model colour", state.artboard.deviceFinish == "", "device_finish_auto", tw) {
                        vm.setDeviceFinish("")
                    }
                    DeviceFrames.FINISHES.forEach { f ->
                        FrameChip(f.name, state.artboard.deviceFinish == f.id, "device_finish_${f.id}", tw) {
                            vm.setDeviceFinish(f.id)
                        }
                    }
                }
            }
        }

        // Scene Stack with search, type filters, batch actions, and drag reorder
        com.example.inkstudio.ui.components.SceneStackSection(
            state = state,
            vm = vm,
            surfaceColor = tw.surface,
            surface2Color = tw.surface2,
            inkColor = tw.ink,
            ink2Color = tw.ink2,
            mutedColor = tw.muted,
            lineColor = tw.line,
            accentColor = tw.accent,
            typeLabelFor = { n -> LayerTree.typeTag(n) }
        )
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
    val artboard = state.artboard
    val snapshot = currentSnapshot(state)
    val encoded = BoardLink.encode(snapshot).substringAfter("board=")
    val link = "https://motionlab.studio/studio#board=$encoded"
    val embed = "<iframe src=\"$link\" width=\"100%\" height=\"640\" style=\"border:0\" title=\"${artboard.name} — Ink Studio board\"></iframe>"

    val fontResolver = androidx.compose.ui.platform.LocalFontFamilyResolver.current
    fun doPosterShare(shareTitle: String, announceText: String) {
        scope.launch {
            val file = runCatching {
                com.example.inkstudio.data.ExportFiles.posterFile(
                    context = context,
                    artboard = artboard,
                    nodes = state.nodes,
                    themeDark = state.themeDark,
                    timeMs = state.motion.currentTimeMs,
                    fontResolver = fontResolver,
                    outputs = state.outputs,
                    sceneDurationMs = state.motion.durationMs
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
        MockTitle(
            text = "Send the board.",
            sub = "One link, view-only by default. Turn on comments when you want notes.",
            pal = pal
        )

        // .board: 56dp gradient thumb, live name/size, chip.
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
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFFFC4C8), Color(0xFFF6B3D4), Color(0xFF638BFF)),
                            start = Offset(0f, 0f), end = Offset(56f, 56f)
                        )
                    )
                    .border(1.dp, pal.line, RoundedCornerShape(9.dp))
            )
            Column(Modifier.weight(1f).widthIn(min = 0.dp)) {
                Text(
                    text = artboard.name,
                    fontFamily = Jakarta,
                    fontSize = 13.sp,
                    fontWeight = FontWeight(750),
                    letterSpacing = (-0.14).sp,
                    color = pal.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${Math.round(artboard.width)} × ${Math.round(artboard.height)} · ${state.nodes.size} LAYERS",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.456.sp,
                    color = pal.muted,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .border(1.dp, mockLine2(pal), RoundedCornerShape(5.dp))
                    .padding(horizontal = 5.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "LIVE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.53.sp,
                    color = pal.ink
                )
            }
        }

        // .linkbox: real board link on one ellipsised line + cobalt Copy button.
        WebLiSec("LINK", "PUBLIC URL", pal)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(pal.card)
                .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                .padding(start = 9.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = link,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                letterSpacing = 0.128.sp,
                color = pal.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).widthIn(min = 0.dp).testTag("share_link_code")
            )
            Box(
                modifier = Modifier
                    .height(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(mockCobalt(pal))
                    .clickable {
                        clipboard.setText(AnnotatedString(link))
                        vm.announce("Board link copied")
                    }
                    .padding(horizontal = 10.dp)
                    .testTag("share_copy_link"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Copy",
                    fontFamily = Jakarta,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = mockCobaltInk(),
                    maxLines = 1
                )
            }
        }
        WebNote("Opens a copy of this board — edits stay on your device.", pal, Modifier.padding(top = 8.dp))

        // EMBED: mockup .code box + web's Copy embed control.
        WebLiSec("EMBED", "IFRAME · 100% × 640", pal)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (mockIsDark(pal)) Color(0x33000000) else Color(0x0B121211))
                .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                .padding(horizontal = 9.dp, vertical = 8.dp)
        ) {
            Text(
                text = webBreakAll(embed),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp,
                lineHeight = 16.8.sp,
                color = pal.muted,
                maxLines = 6,
                overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth().heightIn(max = 52.dp).clipToBounds()
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.End
        ) {
            MockBtn(
                label = "Copy embed",
                style = MockBtnStyle.CARD,
                pal = pal,
                onClick = {
                    clipboard.setText(AnnotatedString(embed))
                    vm.announce("Embed code copied")
                },
                modifier = Modifier.width(124.dp),
                tag = "share_copy_embed"
            )
        }

        // WHAT IS REAL (web capability, kept in the mockup row language).
        WebLiSec("WHAT IS REAL", "POSTER", pal)
        Column(
            modifier = webCardModifier(pal, 13, 7).padding(horizontal = 11.dp, vertical = 4.dp)
        ) {
            ShareRow("File", "PNG poster · ${Math.round(artboard.width)} × ${Math.round(artboard.height)}", pal, first = true)
            ShareRow("Share", "System share sheet", pal, first = false)
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            MockBtn(
                label = "Export poster",
                style = MockBtnStyle.CARD,
                pal = pal,
                onClick = { doPosterShare("Export poster", "Exported poster") },
                modifier = Modifier.weight(1f),
                tag = "share_export_poster"
            )
            MockBtn(
                label = "Share poster",
                style = MockBtnStyle.PRI,
                pal = pal,
                onClick = { doPosterShare("Share poster", "Shared poster") },
                modifier = Modifier.weight(1.3f),
                tag = "share_share_poster"
            )
        }
    }
}

@Composable
private fun ShareRow(label: String, value: String, pal: WebSheetPalette, first: Boolean) {
    if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 29.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontFamily = Jakarta, fontSize = 12.sp, color = pal.muted)
        Text(
            value,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            letterSpacing = 0.372.sp,
            color = pal.ink,
            maxLines = 1
        )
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
            .height(212.dp)
            .clip(shape)
            .background(pal.card)
            .border(1.dp, pal.line, shape)
            .padding(8.dp)
    ) {
        Text(
            text = tag,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.5.sp,
            letterSpacing = 0.714.sp,
            color = pal.muted
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .height(86.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(mockCard2(pal))
                .border(1.dp, pal.line, RoundedCornerShape(9.dp))
                .then(artModifier),
            contentAlignment = Alignment.Center
        ) { art() }
        Text(
            text = title,
            fontFamily = Jakarta,
            fontSize = 12.5.sp,
            lineHeight = 14.5.sp,
            fontWeight = FontWeight(750),
            letterSpacing = (-0.088).sp,
            color = pal.ink,
            modifier = Modifier.padding(top = 7.dp)
        )
        Text(
            text = body,
            fontFamily = Jakarta,
            fontSize = 11.5.sp,
            lineHeight = 16.1.sp,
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
                fontSize = 11.sp,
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
        MockTitle(
            text = "Four states, one voice.",
            sub = "Every panel uses these. Same frame, same copy, same weight.",
            pal = pal
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 11.dp),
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
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .webDashedBorder(mockLine2(pal), 999.dp, 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(Modifier.size(11.dp)) {
                                    val sw = 1.4.dp.toPx()
                                    drawLine(pal.muted, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), sw, StrokeCap.Round)
                                    drawLine(pal.muted, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), sw, StrokeCap.Round)
                                }
                            }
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
                            Box(Modifier.fillMaxSize()) {
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    listOf(1f to 0.75f, 0.70f to 0.55f, 0.48f to 0.4f).forEach { (f, a) ->
                                        Box(
                                            Modifier
                                                .fillMaxWidth(f)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(mockLine2(pal).copy(alpha = a))
                                        )
                                    }
                                }
                                Canvas(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 9.dp, bottom = 8.dp)
                                        .size(14.dp)
                                ) {
                                    val sw = 1.5.dp.toPx()
                                    drawCircle(mockLine2(pal), radius = size.width / 2f - sw / 2f, style = Stroke(sw))
                                    drawArc(
                                        mockCobalt(pal), startAngle = -90f, sweepAngle = 100f, useCenter = false,
                                        topLeft = Offset(sw / 2f, sw / 2f),
                                        size = Size(size.width - sw, size.height - sw),
                                        style = Stroke(sw, cap = StrokeCap.Round)
                                    )
                                }
                            }
                        } else if (readState == "ready") {
                            Box(
                                modifier = Modifier.size(26.dp),
                                contentAlignment = Alignment.Center
                            ) { Text("✓", fontSize = 14.sp, color = pal.ink) }
                        } else {
                            Text(
                                text = if (readState == "stopped") "STOPPED" else "NOT READ",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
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
                            fontSize = 11.sp,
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
                        ) { Text("✓", fontSize = 14.sp, color = pal.ink) }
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
                .clip(RoundedCornerShape(10.dp))
                .webDashedBorder(mockLine2(pal), 10.dp, 1.dp)
                .padding(horizontal = 9.dp, vertical = 7.dp)
        ) {
            Text(
                text = "COPY: SHORT TITLE, ONE LINE OF HELP. NEVER BLAME THE PERSON.",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp,
                lineHeight = 16.8.sp,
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
            fontSize = 10.5.sp,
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
        modifier = Modifier.fillMaxWidth().heightIn(min = 29.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = key,
            fontFamily = Jakarta,
            fontSize = 12.sp,
            color = pal.muted
        )
        trailing()
    }
}

/** Stage 1e: corner wheels are off the canvas, so their settings rows are hidden. */
internal const val WHEELS_ENABLED = false

@Composable
private fun SettingsSwitchRow(
    title: String,
    sub: String,
    checked: Boolean,
    pal: WebSheetPalette,
    tag: String,
    onChange: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).widthIn(min = 0.dp).padding(end = 8.dp)) {
            Text(
                text = title,
                fontFamily = Jakarta,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = pal.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = sub,
                fontFamily = Jakarta,
                fontSize = 11.sp,
                lineHeight = 14.5.sp,
                color = pal.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        MockSwitch(checked, pal, onChange, tag)
    }
}

@Composable
internal fun WebSettingsTab(
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // Settings > Editing > Haptics lives in StudioUiState and persists through the view model.
    val haptics = state.hapticsEnabled

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(bottom = 32.dp)
    ) {
        // Mockup 24: Appearance (theme Dark / Light, dot grid on gridMode).
        WebLiSec("APPEARANCE", if (state.themeDark) "DARK" else "LIGHT", pal, top = 0.dp)
        Column(
            modifier = webCardModifier(pal, 13, 7).padding(horizontal = 11.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).widthIn(min = 0.dp).padding(end = 8.dp)) {
                    Text(
                        text = "Theme",
                        fontFamily = Jakarta,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = pal.ink
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = "Dark or light app colours",
                        fontFamily = Jakarta,
                        fontSize = 11.sp,
                        color = pal.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // Web has Dark / Light only (no System).
                Row(
                    modifier = Modifier
                        .width(104.dp)
                        .height(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(pal.bg.copy(alpha = 0.4f))
                        .border(1.dp, pal.line, RoundedCornerShape(9.dp))
                        .padding(2.5.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf("Dark" to true, "Light" to false).forEach { (label, wantDark) ->
                        val on = state.themeDark == wantDark
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(25.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (on) pal.ink else Color.Transparent)
                                .clickable { if (state.themeDark != wantDark) vm.toggleTheme() }
                                .testTag(if (wantDark) "settings_theme_dark" else "settings_theme_light"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = Jakarta,
                                fontSize = 11.sp,
                                fontWeight = FontWeight(650),
                                color = if (on) pal.bg else pal.muted
                            )
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
            SettingsSwitchRow(
                title = "Dot grid",
                sub = "Canvas background dots",
                checked = state.gridMode != GridMode.NONE,
                pal = pal,
                tag = "settings_dot_grid"
            ) { vm.setGridMode(if (state.gridMode == GridMode.NONE) GridMode.DOTS else GridMode.NONE) }
        }

        // Stage 1e: wheel-only rows stay behind WHEELS_ENABLED. The stored pref is kept.
        if (WHEELS_ENABLED) {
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
                            fontSize = 12.sp,
                            lineHeight = 16.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = pal.ink,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = sub,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp,
                            lineHeight = 15.8.sp,
                            letterSpacing = 0.2.sp,
                            color = pal.muted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Web WheelSettingsSheet: wheel feel toggles, size and corner inset.
        WebLiSec("WHEEL FEEL", "SETTINGS", pal)
        Column(
            modifier = webCardModifier(pal, 13, 7).padding(horizontal = 11.dp, vertical = 4.dp)
        ) {
            SettingRow("Magnetic dock", pal, false) {
                MockSwitch(state.magneticDock, pal, { vm.setWheelSetting(magneticDock = !state.magneticDock) }, "wheel_magnetic_dock")
            }
            SettingRow("Fling inertia", pal, false) {
                MockSwitch(state.flingInertia, pal, { vm.setWheelSetting(flingInertia = !state.flingInertia) }, "wheel_fling_inertia")
            }
            SettingRow("Fade unused orbs", pal, false) {
                MockSwitch(state.fadeUnused, pal, { vm.setWheelSetting(fadeUnused = !state.fadeUnused) }, "wheel_fade_unused")
            }
            SettingRow("Show icons", pal, false) {
                MockSwitch(state.showIcons, pal, { vm.setWheelSetting(showIcons = !state.showIcons) }, "wheel_show_icons")
            }
        }
        WheelSettingSlider(
            label = "Wheel size",
            valueText = "${Math.round(state.wheelSize * 100)}%",
            value = state.wheelSize,
            range = 0.7f..1.3f,
            steps = 11,
            pal = pal,
            tag = "wheel_size_slider",
            onChange = { vm.setWheelSetting(wheelSize = it) }
        )
        WheelSettingSlider(
            label = "Corner distance",
            valueText = "${Math.round(state.cornerDistance)} px",
            value = state.cornerDistance,
            range = 2f..24f,
            steps = 21,
            pal = pal,
            tag = "wheel_corner_slider",
            onChange = { vm.setWheelSetting(cornerDistance = it) }
        )
        }

        // GRID keeps the live grid mode controls and preview below Appearance.
        WebLiSec("GRID", "BOARD", pal)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp)
                .height(33.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(pal.card)
                .border(1.dp, pal.line, RoundedCornerShape(9.dp))
                .padding(2.5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf(
                GridMode.DOTS to "Dots",
                GridMode.LINES to "Lines",
                GridMode.ISOMETRIC to "Iso",
                GridMode.NONE to "Off"
            ).forEach { (mode, label) ->
                val on = state.gridMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(25.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (on) pal.ink else Color.Transparent)
                        .clickable { vm.setGridMode(mode) }
                        .testTag("settings_grid_${mode.name.lowercase(Locale.US)}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = Jakarta,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight(650),
                        color = if (on) pal.bg else pal.muted
                    )
                }
            }
        }
        // Mockup .gridprev: 34dp board grid preview with 8 PX label; reflects real gridMode.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(pal.card)
                .border(1.dp, pal.line, RoundedCornerShape(9.dp))
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val c = mockLine2(pal)
                when (state.gridMode) {
                    GridMode.DOTS -> {
                        val step = 9.dp.toPx()
                        var y = step / 2f
                        while (y < size.height) {
                            var x = step / 2f
                            while (x < size.width) {
                                drawCircle(c, 0.8.dp.toPx(), Offset(x, y)); x += step
                            }
                            y += step
                        }
                    }
                    GridMode.LINES -> {
                        val step = 9.dp.toPx()
                        var x = step
                        while (x < size.width) { drawLine(c, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
                        var y = step
                        while (y < size.height) { drawLine(c, Offset(0f, y), Offset(size.width, y), 1f); y += step }
                    }
                    GridMode.ISOMETRIC -> {
                        val step = 9.dp.toPx()
                        var x = -size.height
                        while (x < size.width) {
                            drawLine(c, Offset(x, size.height), Offset(x + size.height, 0f), 1f)
                            drawLine(c, Offset(x + size.height, size.height), Offset(x, 0f), 1f)
                            x += step
                        }
                    }
                    GridMode.NONE -> Unit
                }
            }
            Text(
                text = "8 PX",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp,
                letterSpacing = 0.4.sp,
                color = pal.muted,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 4.dp)
            )
        }

        // B9: controls side (left / right hand).
        var controlsSide by com.example.inkstudio.ui.components.rememberControlsSide()
        WebLiSec("CONTROLS SIDE", controlsSide.name, pal)
        Column(
            modifier = webCardModifier(pal, 13, 7).padding(horizontal = 11.dp, vertical = 10.dp)
        ) {
            Text(
                text = "Put the Edit pill on the side of your thumb.",
                fontFamily = Jakarta,
                fontSize = 11.sp,
                color = pal.muted
            )
            Spacer(Modifier.height(8.dp))
            com.example.inkstudio.ui.components.ControlsSideToggle(
                dark = state.themeDark,
                side = controlsSide,
                onChange = {
                    controlsSide = it
                    vm.announce("Controls on the ${it.name.lowercase()} side")
                }
            )
        }

        // Mockup 24: Editing (Snap to guides, Haptics).
        WebLiSec("EDITING", if (haptics) "HAPTICS ON" else "HAPTICS OFF", pal)
        Column(
            modifier = webCardModifier(pal, 13, 7).padding(horizontal = 11.dp, vertical = 4.dp)
        ) {
            SettingsSwitchRow(
                title = "Snap to guides",
                sub = "Align drags to edges and centres",
                checked = state.smartGuidesEnabled,
                pal = pal,
                tag = "settings_snap_guides"
            ) { vm.setSmartGuidesEnabled(!state.smartGuidesEnabled) }
            Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
            SettingsSwitchRow(
                title = "Haptics",
                sub = "Short tick on pick and step",
                checked = haptics,
                pal = pal,
                tag = "settings_haptics"
            ) { vm.setHapticsEnabled(!haptics) }
        }

        WebLiSec("ACCESSIBILITY", if (state.colorBlindMode || state.reduceMotion || state.highContrast) "ON" else "OFF", pal)
        Column(
            modifier = webCardModifier(pal, 13, 7).padding(horizontal = 11.dp, vertical = 4.dp)
        ) {
            SettingsSwitchRow(
                title = "Colour-blind safe palette",
                sub = "Use blue and orange instead of red and green",
                checked = state.colorBlindMode,
                pal = pal,
                tag = "settings_color_blind"
            ) { vm.setColorBlindMode(!state.colorBlindMode) }
            Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
            SettingsSwitchRow(
                title = "Reduce motion",
                sub = "Turn off animated transitions",
                checked = state.reduceMotion,
                pal = pal,
                tag = "settings_reduce_motion"
            ) { vm.setReduceMotion(!state.reduceMotion) }
            Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
            SettingsSwitchRow(
                title = "High contrast",
                sub = "Stronger borders and text contrast",
                checked = state.highContrast,
                pal = pal,
                tag = "settings_high_contrast"
            ) { vm.setHighContrast(!state.highContrast) }
        }

        WebLiSec("SNAP", "RULES", pal)
        Column(
            modifier = webCardModifier(pal, 13, 7).padding(horizontal = 11.dp, vertical = 4.dp)
        ) {
            SettingRow("Snap to grid", pal, true) {
                MockSwitch(state.snapToGrid, pal, { vm.setSnapToGrid(!state.snapToGrid) }, "settings_snap_grid")
            }
            SettingRow("Snap to pixel", pal, false) {
                MockSwitch(state.snapToPixel, pal, { vm.setSnapToPixel(!state.snapToPixel) }, "settings_snap_pixel")
            }
        }

        WebLiSec("SHORTCUTS", "KEYBOARD", pal)
        Column(
            modifier = webCardModifier(pal, 13, 7).padding(horizontal = 11.dp, vertical = 4.dp)
        ) {
            listOf("Undo" to "⌘ Z", "Redo" to "⇧ ⌘ Z", "Duplicate" to "⌘ D", "Deselect" to "ESC").forEachIndexed { i, (k, v) ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 28.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = k,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        letterSpacing = 0.31.sp,
                        fontWeight = FontWeight.Medium,
                        color = pal.muted
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(pal.card)
                            .border(1.dp, pal.line, RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = v,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp,
                            color = pal.muted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        // Mockup 24: Help (replay the first-run guide).
        WebLiSec("HELP", "SHOWS ONCE", pal)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp)
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(pal.card)
                .border(1.dp, pal.line, RoundedCornerShape(13.dp))
                .clickable {
                    GuidePrefs.reset(context)
                    vm.showOnboardingTips()
                }
                .padding(horizontal = 12.dp)
                .testTag("settings_show_tips"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.weight(1f).widthIn(min = 0.dp)) {
                Text(
                    text = "First-run guide",
                    fontFamily = Jakarta,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pal.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = "Tips on the Tools pill and pop-up",
                    fontFamily = Jakarta,
                    fontSize = 11.sp,
                    color = pal.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .border(1.dp, mockLine2(pal), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "Show",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pal.ink
                )
            }
        }
        if (!WHEELS_ENABLED) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .webDashedBorder(mockLine2(pal), 11.dp)
                    .padding(horizontal = 11.dp, vertical = 9.dp)
                    .testTag("settings_wheels_note")
            ) {
                Text(
                    text = "Wheel palette (Goo · Thermal) is hidden while the corner wheels are off. The saved choice stays.",
                    fontFamily = Jakarta,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = pal.muted
                )
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun WheelSettingSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    pal: WebSheetPalette,
    tag: String,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = pal.ink)
            Text(valueText, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = pal.muted)
        }
        SheetSlider(
            value = value,
            min = range.start,
            max = range.endInclusive,
            onValueChange = onChange,
            steps = steps,
            trackColor = pal.line,
            accent = pal.ink,
            thumbRadius = 10.dp,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag)
        )
    }
}
