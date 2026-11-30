package com.gewol.tugasku

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.gewol.tugasku.ui.importFile
import java.io.File

data class SharedTask(
    val title: String,
    val note: String,
    val raw: String,
    val seq: Long,
    val file: AiFile? = null
)

object ShareIntake {

    private const val MAX_TITLE = 100

    fun parse(intent: Intent?, context: Context? = null): SharedTask? {
        val action = intent?.action ?: return null
        val raw = intent.rawText

        when (action) {
            Intent.ACTION_SEND -> {
                val uri = streamUri(intent)
                if (uri != null) return fileTask(intent, uri, context, raw)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                @Suppress("DEPRECATION")
                val uris = intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                val uri = uris?.firstOrNull()
                if (uri != null) return fileTask(intent, uri, context, raw)
            }
            else -> return null
        }

        if (raw.isEmpty()) return null
        return textTask(raw)
    }

    private val Intent.rawText: String
        get() = (getCharSequenceExtra(Intent.EXTRA_TEXT)
            ?: getCharSequenceExtra(Intent.EXTRA_SUBJECT))?.toString()?.trim().orEmpty()

    private fun textFields(raw: String): Pair<String, String> {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val first = lines.firstOrNull().orEmpty()
        return if (first.length <= MAX_TITLE) {
            first to lines.drop(1).joinToString("\n")
        } else {
            (first.take(MAX_TITLE).trimEnd() + "…") to raw
        }
    }

    private fun textTask(raw: String): SharedTask {
        val (title, note) = textFields(raw)
        return SharedTask(title, note, raw, System.currentTimeMillis())
    }

    @Suppress("DEPRECATION")
    private fun streamUri(intent: Intent): Uri? =
        intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM) ?: intent.data

    private fun fileTask(intent: Intent, uri: Uri, context: Context?, raw: String): SharedTask {
        val name = context?.let { AiDocumentReader.displayName(it, uri) }
            ?: uri.lastPathSegment?.substringAfterLast('/').orEmpty()
        val declared = intent.type?.takeIf { it.isNotBlank() && it != "*/*" }
            ?: context?.contentResolver?.getType(uri)
        val sourceSize = context?.let { AiDocumentReader.sizeOf(it, uri) } ?: -1L
        val (stableUri, size) = persistForLater(context, uri, sourceSize)
        val seq = System.currentTimeMillis()
        val (title, note) = textFields(raw)

        return SharedTask(
            title = title,
            note = note,
            raw = raw,
            seq = seq,
            file = AiFile(
                uri = stableUri,
                name = name.ifBlank { "berkas" },
                mime = declared,
                seq = seq,
                sizeBytes = size
            )
        )
    }

    /** Salin URI sementara ke storage aplikasi agar izin baca tidak hilang saat proses mati. */
    private fun persistForLater(context: Context?, uri: Uri, size: Long): Pair<Uri, Long> {
        if (context == null || size < 0L || size > AiDocumentReader.MAX_BYTES) return uri to size
        // Berkas yang sudah disalin sebelumnya memakai Uri FileProvider milik sendiri.
        if (uri.authority == "${context.packageName}.updates") return uri to size
        val path = importFile(context, uri) ?: return uri to size
        val file = File(path)
        val stableUri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
        }.getOrNull() ?: return uri to size
        return stableUri to file.length()
    }
}
