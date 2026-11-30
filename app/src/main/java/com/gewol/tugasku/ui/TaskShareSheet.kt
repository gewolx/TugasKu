package com.gewol.tugasku.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gewol.tugasku.R
import com.gewol.tugasku.Task
import com.gewol.tugasku.isLinkAttachment
import java.io.File

/**
 * Share sheet modern: memilih lampiran yang ikut dikirim, mengunggah berkas yang
 * belum tersedia di perangkat, lalu membagikan teks + file sekaligus.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskShareSheet(
    task: Task,
    use24Hour: Boolean,
    onDismiss: () -> Unit,
    onUpdateTask: (Task) -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary

    var currentTask by remember(task) { mutableStateOf(task) }
    var included by remember(task) {
        mutableStateOf(task.attachments.filterNot(::isLinkAttachment).filter { File(it).isFile }.toSet())
    }
    var pendingReplacement by remember { mutableStateOf<String?>(null) }

    fun applyUploaded(paths: List<String>) {
        val replacement = pendingReplacement
        if (paths.isEmpty() && replacement == null) return
        val next = currentTask.attachments.toMutableList()
        if (replacement != null) next.remove(replacement)
        paths.forEach { path -> if (path !in next) next.add(path) }
        val updated = currentTask.copy(attachments = next)
        currentTask = updated
        included = included + paths.filter { File(it).isFile }
        pendingReplacement = null
        onUpdateTask(updated)
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        applyUploaded(uris.mapNotNull { importFile(context, it) })
    }

    val links = currentTask.attachments.filter(::isLinkAttachment)
    val files = currentTask.attachments.filterNot(::isLinkAttachment)
    val message = buildShareText(context, currentTask, use24Hour, included)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.Transparent,
        contentColor = scheme.onSurface,
        dragHandle = null
    ) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            alpha = 0.98f,
            shadow = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(38.dp, 4.dp)
                        .clip(CircleShape)
                        .background(scheme.onSurfaceVariant.copy(alpha = 0.32f))
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.share_chooser),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            stringResource(R.string.share_sheet_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onDismiss() }
                    )
                }

                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    alpha = 0.55f,
                    shadow = 2.dp
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            currentTask.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            formatDeadline(currentTask.deadline, use24Hour),
                            style = MaterialTheme.typography.bodySmall,
                            color = accent
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.share_attachments),
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )

                    if (links.isEmpty() && files.isEmpty()) {
                        Text(
                            stringResource(R.string.share_no_attachments),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }

                    links.forEach { link ->
                        GlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            alpha = 0.5f,
                            shadow = 2.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Link,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    getDisplayName(link),
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    files.forEach { path ->
                        val ready = File(path).isFile
                        val selected = path in included
                        GlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = ready) {
                                    included = if (selected) included - path else included + path
                                },
                            shape = RoundedCornerShape(14.dp),
                            alpha = 0.5f,
                            shadow = 2.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FileTypeBadge(extension = File(path).extension)
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        getDisplayName(path),
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        if (ready) getFileSizeString(path)
                                        else stringResource(R.string.share_missing_file),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (ready) scheme.onSurfaceVariant else scheme.error
                                    )
                                }
                                if (ready) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, if (selected) accent else scheme.outline, CircleShape)
                                            .background(if (selected) accent else Color.Transparent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = scheme.onPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(accent.copy(alpha = 0.14f))
                                            .clickable {
                                                pendingReplacement = path
                                                picker.launch(arrayOf("*/*"))
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            stringResource(R.string.share_upload),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = accent
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SoftButton(
                        onClick = {
                            pendingReplacement = null
                            picker.launch(arrayOf("*/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.share_add_file))
                    }
                }

                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    alpha = 0.45f,
                    shadow = 2.dp
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 170.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                    ) {
                        Text(
                            stringResource(R.string.share_preview),
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                        Spacer(Modifier.height(8.dp))
                        SelectionContainer {
                            Text(
                                message,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SoftButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("tugasku", message))
                            Toast.makeText(context, R.string.share_copied, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            stringResource(R.string.share_copy),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val shareShape = RoundedCornerShape(28.dp)
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .shadow(
                                10.dp,
                                shareShape,
                                ambientColor = accent.copy(alpha = 0.30f),
                                spotColor = accent.copy(alpha = 0.45f)
                            )
                            .clip(shareShape)
                            .background(Brush.horizontalGradient(LocalHeroGradient.current))
                            .clickable {
                                launchTaskShare(context, message, included.toList().filter { File(it).isFile })
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                tint = scheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                stringResource(R.string.share),
                                color = scheme.onPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
