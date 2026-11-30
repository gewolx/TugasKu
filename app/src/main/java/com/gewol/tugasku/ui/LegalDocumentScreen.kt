package com.gewol.tugasku.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gewol.tugasku.R
import com.gewol.tugasku.UpdateChecker
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

enum class LegalDocument { TERMS, PRIVACY }

private data class LegalContent(
    val titleRes: Int,
    val introRes: Int,
    val headingsRes: Int,
    val bodiesRes: Int,
    val summaryRes: Int
)

private fun formatReleaseDate(context: Context, info: UpdateChecker.ReleaseInfo): String {
    return try {
        val locale = context.resources.configuration.locales[0]
        val date = Instant.parse(info.publishedAt)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))
        if (info.tagName.isBlank()) date else "$date (${info.tagName})"
    } catch (_: Exception) {
        info.publishedAt
    }
}

/**
 * Halaman dokumen internal TugasKu. Tidak membuka URL eksternal dan tidak
 * mengubah status login; dipakai sebagai overlay di atas Welcome.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentScreen(document: LegalDocument, onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme

    var releaseInfo by remember { mutableStateOf<UpdateChecker.ReleaseInfo?>(null) }
    LaunchedEffect(Unit) {
        releaseInfo = UpdateChecker.latestRelease()
    }

    val content = when (document) {
        LegalDocument.TERMS -> LegalContent(
            titleRes = R.string.legal_terms_title,
            introRes = R.string.legal_terms_intro,
            headingsRes = R.array.legal_terms_headings,
            bodiesRes = R.array.legal_terms_bodies,
            summaryRes = R.array.legal_terms_summary_items
        )
        LegalDocument.PRIVACY -> LegalContent(
            titleRes = R.string.legal_privacy_title,
            introRes = R.string.legal_privacy_intro,
            headingsRes = R.array.legal_privacy_headings,
            bodiesRes = R.array.legal_privacy_bodies,
            summaryRes = R.array.legal_privacy_summary_items
        )
    }

    val headings = stringArrayResource(content.headingsRes)
    val bodies = stringArrayResource(content.bodiesRes)
    val summary = stringArrayResource(content.summaryRes)
    val fallbackDate = stringResource(R.string.legal_update_date)
    val updated = stringResource(
        R.string.legal_last_updated,
        releaseInfo?.let { formatReleaseDate(context, it) } ?: fallbackDate
    )

    val openEmail = {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${context.getString(R.string.legal_contact_email)}")
        }
        try {
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.legal_contact_action)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, context.getString(R.string.legal_no_email_app), Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        containerColor = glassSurfaceColor(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(content.titleRes)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = glassTopBarColors()
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Kop dokumen: label, judul besar, metadata, dan pengantar.
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.legal_document_label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary
                    )
                    Text(
                        text = stringResource(content.titleRes),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = updated,
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant
                    )
                    HorizontalDivider(color = scheme.outlineVariant)
                    Text(
                        text = stringResource(content.introRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurface
                    )
                }
            }

            // Ringkasan agar pembaca langsung melihat poin penting.
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.legal_summary_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    summary.forEach { item ->
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Catatan khusus untuk asisten AI agar pemakaiannya transparan.
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = stringResource(R.string.legal_ai_chat_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurface,
                    modifier = Modifier.padding(18.dp)
                )
            }

            // Bagian-bagian dokumen diberi nomor supaya hierarkinya jelas.
            headings.zip(bodies).forEachIndexed { index, (heading, body) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(scheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (index + 1).toString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onPrimary
                        )
                    }
                    GlassCard(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = heading,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurface
                            )
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurface
                            )
                        }
                    }
                }
            }

            // Kartu kontak standar aplikasi.
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.legal_contact_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.legal_contact_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.legal_contact_email),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = scheme.primary
                    )
                    OutlinedButton(
                        onClick = openEmail,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Email,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.legal_contact_action))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
