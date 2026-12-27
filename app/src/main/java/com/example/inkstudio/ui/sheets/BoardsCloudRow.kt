package com.example.inkstudio.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.R
import com.example.inkstudio.data.CloudSyncStatus
import com.example.inkstudio.data.CloudUiState
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.MockupMono

/**
 * Compact cloud save and Google Sign-In row shown at the top of the Boards sheet.
 * Matches the sheet's Material icons, Jakarta/MockupMono typography, and 48 dp touch targets.
 */
@Composable
fun BoardsCloudRow(
    cloudState: CloudUiState,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onRetrySyncClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    if (!cloudState.account.isSignedIn) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .background(MaterialTheme.colorScheme.surface, shape)
                .border(1.dp, MaterialTheme.colorScheme.outline, shape)
                .clickable(enabled = !cloudState.busy, onClick = onSignInClick)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("cloud_sign_in_button"),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (cloudState.busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CloudQueue,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = if (cloudState.busy) {
                    stringResource(R.string.cloud_signing_in)
                } else {
                    stringResource(R.string.cloud_sign_in_google)
                },
                fontFamily = Jakarta,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        return
    }

    val statusText = when (cloudState.status) {
        CloudSyncStatus.SYNCING -> stringResource(R.string.cloud_status_syncing)
        CloudSyncStatus.SYNCED -> stringResource(R.string.cloud_status_synced)
        CloudSyncStatus.OFFLINE -> stringResource(R.string.cloud_status_offline)
        CloudSyncStatus.SIGNED_OUT -> stringResource(R.string.cloud_status_offline)
    }
    val statusIcon = when (cloudState.status) {
        CloudSyncStatus.SYNCING -> Icons.Rounded.CloudSync
        CloudSyncStatus.SYNCED -> Icons.Rounded.CloudDone
        CloudSyncStatus.OFFLINE, CloudSyncStatus.SIGNED_OUT -> Icons.Rounded.CloudOff
    }
    val statusTint = when (cloudState.status) {
        CloudSyncStatus.SYNCING, CloudSyncStatus.SYNCED -> MaterialTheme.colorScheme.primary
        CloudSyncStatus.OFFLINE, CloudSyncStatus.SIGNED_OUT -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(MaterialTheme.colorScheme.surface, shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp)
            .testTag("cloud_account_row"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(statusTint.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = statusIcon,
                contentDescription = null,
                tint = statusTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clickable(
                    enabled = cloudState.status == CloudSyncStatus.OFFLINE,
                    onClick = onRetrySyncClick
                )
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = cloudState.account.displayLabel.ifBlank {
                    stringResource(R.string.cloud_account_fallback)
                },
                fontFamily = Jakarta,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            MockupMono(
                text = statusText,
                size = 11.sp,
                tracking = 0.4.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        IconButton(
            onClick = onSignOutClick,
            enabled = !cloudState.busy,
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("cloud_sign_out_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = stringResource(R.string.cloud_sign_out_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
