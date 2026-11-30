package com.gewol.tugasku.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.gewol.tugasku.PRIORITY_MEDIUM
import com.gewol.tugasku.R
import com.gewol.tugasku.Task
import com.gewol.tugasku.isLinkAttachment
import com.gewol.tugasku.priorityLabelRes
import java.io.File

/**
 * Template pesan share yang rapi dan mudah dibaca di aplikasi chat.
 * [includedFiles] berisi path lampiran lokal yang benar-benar ikut dikirim.
 */
fun buildShareText(
    context: Context,
    task: Task,
    use24Hour: Boolean,
    includedFiles: Set<String> = task.attachments.filterNot(::isLinkAttachment).toSet()
): String = buildString {
    append("📌 *").append(task.title).append("*\n\n")

    if (task.subject.isNotBlank()) {
        append("📚 ").append(context.getString(R.string.share_subject, task.subject)).append('\n')
    }
    if (task.lecturer.isNotBlank()) {
        append("🧑‍🏫 ").append(context.getString(R.string.share_lecturer, task.lecturer)).append('\n')
    }
    append("⏰ ").append(context.getString(R.string.share_deadline, formatDeadline(task.deadline, use24Hour))).append('\n')

    if (task.priority != PRIORITY_MEDIUM) {
        append("🔥 ").append(
            context.getString(R.string.share_priority, context.getString(priorityLabelRes(task.priority)))
        ).append('\n')
    }
    if (task.tags.isNotEmpty()) {
        append("🏷️ ").append(
            context.getString(R.string.share_tags, task.tags.joinToString(" ") { "#" + it.replace(' ', '_') })
        ).append('\n')
    }

    if (task.note.isNotBlank()) {
        append('\n').append("📝 *").append(context.getString(R.string.share_note)).append("*\n")
        append(task.note).append('\n')
    }

    if (task.members.isNotEmpty()) {
        append('\n').append("👥 ").append(
            context.getString(R.string.share_members, task.members.joinToString(", "))
        ).append('\n')
        if (task.splitNote.isNotBlank()) {
            append("🧩 ").append(context.getString(R.string.share_split)).append('\n')
            append(task.splitNote).append('\n')
        }
    }

    if (task.subtasks.isNotEmpty()) {
        append('\n').append("✅ *").append(context.getString(R.string.share_subtasks)).append("*\n")
        task.subtasks.forEach {
            append(if (it.done) "☑ " else "☐ ").append(it.title).append('\n')
        }
    }

    val links = task.attachments.filter(::isLinkAttachment)
    val files = includedFiles.filterNot(::isLinkAttachment).toSet()
    if (links.isNotEmpty() || files.isNotEmpty()) {
        append('\n').append("📎 *").append(
            context.getString(R.string.share_attachments_count, links.size + files.size)
        ).append("*\n")
        links.forEach { append("🔗 ").append(it).append('\n') }
        files.forEach { append("• ").append(getDisplayName(it)).append('\n') }
    }

    append('\n').append(context.getString(R.string.share_footer))
}

/** Kirim teks beserta file lampiran asli memakai FileProvider. */
fun launchTaskShare(context: Context, text: String, files: List<String>) {
    val uris = files.mapNotNull { path ->
        val file = File(path)
        if (!file.isFile) {
            null
        } else {
            runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
            }.getOrNull()
        }
    }

    val send = if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).apply {
            type = getMimeType(files.first())
            putExtra(Intent.EXTRA_STREAM, uris.first())
        }
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        }
    }

    send.apply {
        putExtra(Intent.EXTRA_TEXT, text)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    try {
        context.startActivity(
            Intent.createChooser(send, context.getString(R.string.share_chooser))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: ActivityNotFoundException) {
        context.startActivity(send)
    }
}
