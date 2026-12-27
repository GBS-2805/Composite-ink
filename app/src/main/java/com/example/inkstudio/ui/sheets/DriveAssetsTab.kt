package com.example.inkstudio.ui.sheets

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.DriveAssetKind
import com.example.inkstudio.data.DriveAssets
import com.example.inkstudio.data.DriveItem
import com.example.inkstudio.data.DriveSamples
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.auth.api.identity.Identity

private val DRIVE_FILTERS = listOf(
    "all" to "All",
    "svg" to "SVG",
    "image" to "Images",
    "doc" to "Vectors"
)

/**
 * Small caption size that grows with the font scale but stops at 1.3x, so a caption
 * stays readable without pushing the Drive content off the sheet.
 */
@Composable
private fun captionSp(base: Float): androidx.compose.ui.unit.TextUnit {
    val scale = LocalDensity.current.fontScale
    return (base * scale.coerceIn(1f, 1.3f) / scale.coerceAtLeast(0.01f)).sp
}

/**
 * Asset Yard — Google Drive.
 *
 * Shows folders, recent assets, and search results from the user's Drive
 * (drive.readonly). Tap a tile to add it to the canvas; hold a tile and drag
 * it onto the canvas to drop it at that point.
 */
@Composable
internal fun WebDriveTab(
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    var authBusy by remember { mutableStateOf(false) }

    fun friendlyAuthError(error: Throwable): String {
        val api = error as? ApiException
        return when {
            api != null && api.statusCode == 12501 ->
                "Connection cancelled. Tap Retry."
            api != null && api.statusCode == CommonStatusCodes.DEVELOPER_ERROR ->
                "Not set up for this build. The signing key must be registered in Google Cloud."
            api != null && !api.message.isNullOrBlank() ->
                "Sign-in failed: ${api.message}"
            !error.message.isNullOrBlank() -> "Sign-in failed: ${error.message}"
            else -> "Sign-in failed. Check Google Play services and try again."
        }
    }

    // The account picker returns here once per attempt. This callback only reads the
    // result and never starts another request, so the picker cannot reopen by itself.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { activityResult ->
        authBusy = false
        if (activityResult.resultCode == android.app.Activity.RESULT_CANCELED) {
            // Cancelling the account picker is not an error: clear any stale message
            // and leave the sheet in its normal connect state.
            vm.driveClearError()
            return@rememberLauncherForActivityResult
        }
        val parsed = runCatching {
            Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(activityResult.data)
        }
        val token = parsed.getOrNull()?.accessToken
        when {
            !token.isNullOrBlank() -> vm.setDriveToken(token)
            parsed.isFailure -> vm.driveAuthError(
                friendlyAuthError(parsed.exceptionOrNull() ?: RuntimeException("Google sign-in failed"))
            )
            else -> vm.driveAuthError("No Drive token returned. Tap Retry.")
        }
    }

    fun connectDrive() {
        if (authBusy) return
        vm.driveClearError()
        val account = runCatching { GoogleSignIn.getLastSignedInAccount(context)?.account }.getOrNull()
        val request = runCatching {
            AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DriveAssets.SCOPE)))
                .also { builder -> if (account != null) builder.setAccount(account) }
                .build()
        }.getOrNull()
        if (request == null) {
            vm.driveAuthError("Google Drive sign-in is not available on this device. Tap Retry to try again.")
            return
        }
        authBusy = true
        Identity.getAuthorizationClient(context).authorize(request)
            .addOnSuccessListener { result ->
                val token = result.accessToken
                if (result.hasResolution() && result.pendingIntent != null) {
                    try {
                        launcher.launch(
                            IntentSenderRequest.Builder(result.pendingIntent!!.intentSender).build()
                        )
                    } catch (_: Throwable) {
                        authBusy = false
                        vm.driveAuthError("Could not open Google sign-in on this device. Tap Retry to try again.")
                    }
                } else if (!token.isNullOrBlank()) {
                    authBusy = false
                    vm.setDriveToken(token)
                } else {
                    authBusy = false
                    vm.driveAuthError("No Drive token returned. Tap Retry.")
                }
            }
            .addOnFailureListener { error ->
                authBusy = false
                vm.driveAuthError(friendlyAuthError(error))
            }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pal.bg)
            .testTag("web_drive_tab")
    ) {
        if (state.driveToken == null) {
            DriveDemoGrid(state, vm, pal, density, authBusy, onConnect = { connectDrive() }, modifier = Modifier.fillMaxSize())
            return@Column
        }

        // Search row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(pal.card)
                .border(0.8.dp, pal.line, RoundedCornerShape(9.dp))
                .padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.weight(1f)) {
                if (state.driveQuery.isEmpty()) {
                    Text("Search Drive assets", color = pal.muted, fontSize = 12.sp)
                }
                BasicTextField(
                    value = state.driveQuery,
                    onValueChange = vm::driveSetQuery,
                    singleLine = true,
                    textStyle = TextStyle(color = pal.ink, fontSize = 12.sp),
                    cursorBrush = SolidColor(pal.ink),
                    modifier = Modifier.fillMaxWidth().testTag("drive_search")
                )
            }
            if (state.driveQuery.isNotEmpty()) {
                Text(
                    text = "✕",
                    color = pal.muted,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { vm.driveClearSearch() }
                        .padding(horizontal = 3.dp)
                        .testTag("drive_search_clear")
                )
            }
            Text(
                text = if (state.driveLoading) "…" else "↻",
                color = pal.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(enabled = !state.driveLoading) { vm.driveRefresh() }
                    .padding(horizontal = 3.dp)
                    .testTag("drive_refresh")
            )
        }
        Spacer(Modifier.height(8.dp))

        // Filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DRIVE_FILTERS.forEach { (id, label) ->
                val on = state.driveFilter == id
                Text(
                    text = label,
                    color = if (on) pal.lavInk else pal.muted,
                    fontSize = 11.5.sp,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (on) pal.lav else pal.card)
                        .border(0.8.dp, if (on) pal.lav else pal.line, RoundedCornerShape(999.dp))
                        .clickable { vm.driveSetFilter(id) }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("drive_filter_$id")
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "Disconnect",
                color = pal.muted,
                fontSize = 10.5.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { vm.driveDisconnect() }
                    .padding(horizontal = 4.dp, vertical = 3.dp)
                    .testTag("drive_disconnect")
            )
        }

        // Breadcrumb when browsing inside a folder
        if (state.driveQuery.isBlank() && state.drivePath.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BreadcrumbChip("My Drive", pal) { vm.driveNavigateTo(-1) }
                state.drivePath.forEachIndexed { index, folder ->
                    Text(" › ", color = pal.muted, fontSize = 11.sp)
                    BreadcrumbChip(
                        name = folder.name,
                        pal = pal,
                        active = index == state.drivePath.lastIndex,
                        onClick = { vm.driveNavigateTo(index) }
                    )
                }
            }
        } else {
            Spacer(Modifier.height(6.dp))
        }

        val error = state.driveError
        if (error != null) {
            DriveErrorCard(
                title = "Could not load Drive assets",
                message = error,
                pal = pal,
                busy = state.driveLoading,
                onRetry = { vm.driveRefresh() },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        if (state.driveLoading && state.driveItems.isEmpty() && state.driveFolders.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(top = 28.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = pal.lav, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            }
        } else {
            val searching = state.driveQuery.isNotBlank()
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f).fillMaxWidth().testTag("drive_grid"),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 12.dp, end = 12.dp, top = 2.dp, bottom = 16.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                if (!searching) {
                    if (state.driveFolders.isNotEmpty()) {
                        item(key = "folders-h", span = { GridItemSpan(maxLineSpan) }) {
                            DriveSection("FOLDERS · ${state.driveFolders.size}", pal)
                        }
                        items(state.driveFolders, key = { "folder-${it.id}" }) { folder ->
                            DriveFolderTile(folder, pal) { vm.driveOpenFolder(folder) }
                        }
                    }
                    if (state.driveItems.isNotEmpty()) {
                        item(key = "assets-h", span = { GridItemSpan(maxLineSpan) }) {
                            DriveSection(
                                if (state.drivePath.isEmpty()) "RECENT ASSETS · ${state.driveItems.size}"
                                else "ASSETS · ${state.driveItems.size}",
                                pal
                            )
                        }
                    }
                } else if (state.driveItems.isNotEmpty()) {
                    item(key = "search-h", span = { GridItemSpan(maxLineSpan) }) {
                        DriveSection("SEARCH RESULTS · ${state.driveItems.size}", pal)
                    }
                }
                items(state.driveItems, key = { "asset-${it.id}" }) { item ->
                    DriveAssetTile(
                        item = item,
                        token = state.driveToken.orEmpty(),
                        busy = state.drivePlacingId == item.id,
                        pal = pal,
                        density = density,
                        onTap = { vm.addDriveAsset(item) },
                        onDragStart = { x, y -> vm.beginDriveDrag(item, x, y) },
                        onDragMove = { x, y -> vm.moveDriveDrag(x, y) },
                        onDragEnd = { vm.dropDriveDrag() },
                        onDragCancel = { vm.cancelDriveDrag() }
                    )
                }
                if (state.driveLoading && (state.driveItems.isNotEmpty() || state.driveFolders.isNotEmpty())) {
                    item(key = "loading", span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(6.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = pal.lav, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (!state.driveLoading && state.driveNextPageToken != null) {
                    item(key = "more", span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(pal.card)
                                .border(0.8.dp, pal.line, RoundedCornerShape(9.dp))
                                .clickable { vm.driveLoadMore() }
                                .padding(vertical = 9.dp)
                                .testTag("drive_load_more"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Load more", color = pal.ink, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (!state.driveLoading && state.driveItems.isEmpty() && state.driveFolders.isEmpty()) {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = if (searching) "No Drive assets match that search."
                            else "No SVG, image, PDF or AI files in this folder.",
                            color = pal.muted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 18.dp)
                        )
                    }
                }
                item(key = "hint", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = "Tap a tile to add it. Hold a tile and drag up onto the canvas to place it there. Drive is read-only.",
                        color = pal.muted,
                        fontSize = 10.5.sp,
                        lineHeight = 14.5.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

/** Sign-in or load error card: shows the reason and one Retry button. */
@Composable
private fun DriveErrorCard(
    title: String,
    message: String,
    pal: WebSheetPalette,
    busy: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    val titleSize = captionSp(12.5f)
    val bodySize = captionSp(11.5f)
    // One compact row: reason on the left, Retry on the right, so the whole card
    // fits in the Drive pane even at a large font scale.
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.card)
            .border(1.dp, Color(0x99E0766E), shape)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("drive_error_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color(0xFFF08A82),
                fontSize = titleSize,
                lineHeight = titleSize * 1.3f,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = message,
                color = pal.ink,
                fontSize = bodySize,
                lineHeight = bodySize * 1.35f,
                modifier = Modifier.fillMaxWidth().testTag("drive_error")
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(pal.lav)
                .clickable(enabled = !busy, onClick = onRetry)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("drive_retry"),
            contentAlignment = Alignment.Center
        ) {
            Text("Retry", color = pal.lavInk, fontSize = titleSize, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Local demo assets shown without a Google account; tap or hold-and-drag to place. */
@Composable
private fun DriveDemoGrid(
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    density: Float,
    authBusy: Boolean,
    onConnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    // One scrollable column: the error card, the hint and the Connect button come first
    // so no text is ever cut off at an edge of the sheet.
    val scrollState = rememberScrollState()
    // A new sign-in error always scrolls the card fully into view.
    LaunchedEffect(state.driveError) {
        if (state.driveError != null) scrollState.scrollTo(0)
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("drive_demo_grid")
            .verticalScroll(scrollState)
            .padding(horizontal = 12.dp)
    ) {
        Spacer(Modifier.height(2.dp))
        state.driveError?.let { error ->
            DriveErrorCard(
                title = "Drive sign-in failed",
                message = error,
                pal = pal,
                busy = authBusy,
                onRetry = onConnect
            )
            Spacer(Modifier.height(8.dp))
        }
        val hintSize = captionSp(10.5f)
        Text(
            text = "Demo files in the app. Tap a tile to add it, or hold a tile and drag it up onto the canvas.",
            color = pal.muted,
            fontSize = hintSize,
            lineHeight = hintSize * 1.38f,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        DriveSamples.items.chunked(4).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                rowItems.forEach { item ->
                    Box(Modifier.weight(1f)) {
                        DriveAssetTile(
                            item = item,
                            token = "",
                            busy = state.drivePlacingId == item.id,
                            pal = pal,
                            density = density,
                            compact = true,
                            onTap = { vm.addDriveAsset(item) },
                            onDragStart = { x, y -> vm.beginDriveDrag(item, x, y) },
                            onDragMove = { x, y -> vm.moveDriveDrag(x, y) },
                            onDragEnd = { vm.dropDriveDrag() },
                            onDragCancel = { vm.cancelDriveDrag() }
                        )
                    }
                }
                repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(9.dp))
        }
        if (state.driveError == null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(if (authBusy) pal.muted else pal.lav)
                .clickable(enabled = !authBusy, onClick = onConnect)
                .testTag("drive_connect"),
            contentAlignment = Alignment.Center
        ) {
            val buttonSize = captionSp(12.5f)
            if (authBusy) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(color = pal.lavInk, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Text("Connecting…", color = pal.lavInk, fontSize = buttonSize, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Text("Connect Google Drive", color = pal.lavInk, fontSize = buttonSize, fontWeight = FontWeight.SemiBold)
            }
        }
        }
        Spacer(Modifier.height(4.dp))
        val noteSize = captionSp(10f)
        Text(
            text = "Read-only. Connect Drive to use your own SVGs, vectors, images and fun assets.",
            color = pal.muted,
            fontSize = noteSize,
            lineHeight = noteSize * 1.35f
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun DriveSection(label: String, pal: WebSheetPalette) {
    Text(
        text = label,
        color = pal.muted,
        fontSize = 9.5.sp,
        letterSpacing = 1.1.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
private fun BreadcrumbChip(
    name: String,
    pal: WebSheetPalette,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Text(
        text = name,
        color = if (active) pal.ink else pal.muted,
        fontSize = 11.sp,
        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(enabled = !active, onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 2.dp)
    )
}

@Composable
private fun DriveFolderTile(folder: DriveItem, pal: WebSheetPalette, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = Modifier
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("drive_folder_${folder.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .background(pal.card)
                .border(0.8.dp, pal.line, shape),
            contentAlignment = Alignment.Center
        ) {
            Text("📁", fontSize = 22.sp)
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = folder.title,
            color = pal.ink,
            fontSize = 10.5.sp,
            lineHeight = 13.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@Composable
private fun DriveAssetTile(
    item: DriveItem,
    token: String,
    busy: Boolean,
    pal: WebSheetPalette,
    density: Float,
    compact: Boolean = false,
    onTap: () -> Unit,
    onDragStart: (Float, Float) -> Unit,
    onDragMove: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    val context = LocalContext.current
    var tileCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val thumb by produceState<ImageBitmap?>(initialValue = null, item.id, token) {
        val bytes = when {
            item.isSample -> DriveSamples.thumbnail(context, item)
            item.thumbnailLink != null -> DriveAssets.thumbnail(token, item)
            else -> null
        }
        if (bytes != null) value = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
    }
    val badgeColor = when (item.kind) {
        DriveAssetKind.SVG -> Color(0xFF2E7D6B)
        DriveAssetKind.IMAGE -> Color(0xFF4A5D8A)
        DriveAssetKind.PDF -> Color(0xFF9C3F3F)
        DriveAssetKind.AI -> Color(0xFF9A5A1F)
        else -> Color(0xFF555555)
    }
    Column(
        modifier = Modifier
            .clip(shape)
            .onGloballyPositioned { tileCoords = it }
            .pointerInput(item.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset ->
                        val root = tileCoords?.localToRoot(offset) ?: offset
                        onDragStart(root.x / density, root.y / density)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val root = tileCoords?.localToRoot(change.position) ?: change.position
                        onDragMove(root.x / density, root.y / density)
                    },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragCancel() }
                )
            }
            .clickable(enabled = !busy, onClick = onTap)
            .testTag("drive_asset_${item.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (compact) 1.8f else 1f)
                .clip(shape)
                .background(pal.card)
                .border(0.8.dp, pal.line, shape),
            contentAlignment = Alignment.Center
        ) {
            if (thumb != null) {
                Image(
                    bitmap = thumb!!,
                    contentDescription = item.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(4.dp)
                )
            } else {
                Text(item.kind.badge, color = pal.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(
                text = item.kind.badge,
                color = Color.White,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(badgeColor)
                    .padding(horizontal = 4.dp, vertical = 1.5.dp)
            )
            if (busy) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color(0x88000000)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = item.title,
            color = pal.ink,
            fontSize = if (compact) 9.5.sp else 10.5.sp,
            lineHeight = if (compact) 12.sp else 13.5.sp,
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}
