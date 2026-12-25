package com.example.inkstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.Preflight
import com.example.inkstudio.ui.theme.Jakarta

/**
 * Phase G7: preflight sheet. Lists every unresolved item with Fix and Ignore; export continues
 * on its own as soon as nothing is left unresolved and not ignored.
 */
@Composable
fun PreflightSheet(
    kind: String,
    items: List<Preflight.Item>,
    ignored: Set<String>,
    themeDark: Boolean,
    onFix: (Preflight.Item) -> Unit,
    onIgnore: (Preflight.Item) -> Unit,
    onCancel: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val card = if (themeDark) Color(0xFF18181C) else Color(0xFFFFFFFF)
    val line = if (themeDark) Color(0x33F2EEE6) else Color(0x2B121211)
    val ink = if (themeDark) Color(0xFFF4F4F5) else Color(0xFF121211)
    val muted = if (themeDark) Color(0xFFA1A1AA) else Color(0xFF5A5651)
    val btnBg = if (themeDark) Color(0xFF232329) else Color(0xFFF4F2EE)
    val accent = if (themeDark) Color(0xFFD8B4FE) else Color(0xFF7C3AED)
    val blocking = remember(items, ignored) { Preflight.blocking(items, ignored) }

    // Export continues automatically when nothing unresolved is left.
    LaunchedEffect(blocking.size) {
        if (blocking.isEmpty()) onContinue()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onCancel() }
                .testTag("preflight_scrim")
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 120.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(card)
                .border(1.dp, line, RoundedCornerShape(20.dp))
                .testTag("preflight_sheet")
                .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "PREFLIGHT · ${kind.ifBlank { "EXPORT" }}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = muted,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${blocking.size} TO RESOLVE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = muted,
                    modifier = Modifier.testTag("preflight_count")
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                blocking.forEach { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(btnBg)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("preflight_item_${item.id}"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            item.title,
                            fontFamily = Jakarta,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            item.detail,
                            fontFamily = Jakarta,
                            fontSize = 11.5.sp,
                            color = muted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            if (item.fixLabel != null) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accent)
                                        .clickable { onFix(item) }
                                        .testTag("preflight_fix_${item.id}")
                                        .semantics { contentDescription = "Fix ${item.title} on page ${item.pageNumber}" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(item.fixLabel, fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (themeDark) Color(0xFF18181C) else Color.White)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(card)
                                    .border(1.dp, line, RoundedCornerShape(10.dp))
                                    .clickable { onIgnore(item) }
                                    .testTag("preflight_ignore_${item.id}")
                                    .semantics { contentDescription = "Ignore ${item.title} on page ${item.pageNumber}" },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Ignore", fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ink)
                            }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(btnBg)
                    .border(1.dp, line, RoundedCornerShape(12.dp))
                    .clickable { onCancel() }
                    .testTag("preflight_cancel")
                    .semantics { contentDescription = "Cancel export" },
                contentAlignment = Alignment.Center
            ) {
                Text("Cancel export", fontFamily = Jakarta, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = ink)
            }
            Text(
                "Export starts by itself when no item is left to resolve. Ignored items are skipped for this export.",
                fontFamily = Jakarta,
                fontSize = 10.5.sp,
                color = muted
            )
        }
    }
}
