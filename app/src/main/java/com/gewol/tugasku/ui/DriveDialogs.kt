package com.gewol.tugasku.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gewol.tugasku.GoogleDriveBackup
import com.gewol.tugasku.R
import java.util.Locale

enum class DriveOperation { BACKUP, RESTORE }

data class DriveProgressState(
    val operation: DriveOperation,
    val phase: GoogleDriveBackup.Phase,
    val percent: Int,
    val bytes: Long,
    val totalBytes: Long,
    val indeterminate: Boolean
)

@Composable
fun DrivePermissionDialog(
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.drive_permission_title)) },
        text = { Text(stringResource(R.string.drive_permission_text)) },
        confirmButton = {
            TextButton(onClick = onAllow) {
                Text(stringResource(R.string.drive_permission_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun DriveProgressDialog(
    state: DriveProgressState,
    onCancel: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val canCancel = state.phase != GoogleDriveBackup.Phase.AUTHENTICATING
    val animatedProgress by animateFloatAsState(
        targetValue = if (state.indeterminate) 0f else (state.percent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(220),
        label = "drive-progress"
    )
    val labelRes = when (state.phase) {
        GoogleDriveBackup.Phase.AUTHENTICATING -> R.string.drive_auth_waiting
        GoogleDriveBackup.Phase.PREPARING -> R.string.drive_preparing
        GoogleDriveBackup.Phase.UPLOADING -> R.string.drive_uploading
        GoogleDriveBackup.Phase.DOWNLOADING -> R.string.drive_downloading
        GoogleDriveBackup.Phase.APPLYING -> R.string.drive_applying
    }
    val titleRes = when (state.operation) {
        DriveOperation.BACKUP -> R.string.backup_export
        DriveOperation.RESTORE -> R.string.backup_import
    }
    val showSize = state.phase != GoogleDriveBackup.Phase.AUTHENTICATING
    val sizeText = if (state.totalBytes > 0) {
        stringResource(
            R.string.drive_progress_size,
            formatBytes(state.bytes),
            formatBytes(state.totalBytes)
        )
    } else {
        stringResource(R.string.drive_progress_bytes, formatBytes(state.bytes))
    }

    AlertDialog(
        onDismissRequest = { if (canCancel) onCancel() },
        title = { Text(stringResource(titleRes)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (state.indeterminate) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!state.indeterminate) {
                        Text(
                            text = stringResource(R.string.drive_progress_percent, state.percent),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary
                        )
                    }
                }
                if (showSize) {
                    Text(
                        text = sizeText,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            if (canCancel) {
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    )
}

private fun formatBytes(value: Long): String {
    if (value <= 0L) return "0 KB"
    val kilo = value / 1024.0
    if (kilo < 1024.0) return String.format(Locale.getDefault(), "%.0f KB", kilo)
    val mega = kilo / 1024.0
    if (mega < 1024.0) return String.format(Locale.getDefault(), "%.1f MB", mega)
    return String.format(Locale.getDefault(), "%.1f GB", mega / 1024.0)
}
