package com.gewol.tugasku

import org.json.JSONObject
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId

/** Fungsi murni AI yang tidak memakai Context, Firebase, atau jam sistem secara langsung. */

fun stripAiFence(value: String): String = value
    .removePrefix("```json")
    .removePrefix("```")
    .removeSuffix("```")
    .trim()

fun parseAiIso(iso: String): Long? = when {
    iso.isBlank() -> null
    iso.endsWith("Z", ignoreCase = true) ->
        runCatching { Instant.parse(iso).toEpochMilli() }.getOrNull()
    else ->
        runCatching { OffsetDateTime.parse(iso).toInstant().toEpochMilli() }.getOrNull()
}

fun defaultAiDeadline(nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
    Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDateTime()
        .plusDays(1)
        .withHour(23)
        .withMinute(59)
        .withSecond(0)
        .withNano(0)
        .atZone(zone)
        .toInstant()
        .toEpochMilli()

/** Versi murni tanpa JSONObject, dipakai oleh draftFromAiJson dan unit test. */
fun draftFromAiValues(
    title: String?,
    subject: String?,
    lecturer: String?,
    note: String?,
    deadlineText: String?,
    deadlineIso: String?,
    fallbackText: String,
    nowMillis: Long,
    zone: ZoneId = ZoneId.systemDefault()
): TaskDraft = TaskDraft(
    title = title?.takeIf { it.isNotBlank() }
        ?: fallbackText.lineSequence().first().take(80),
    subject = subject.orEmpty(),
    lecturer = lecturer.orEmpty(),
    note = note?.takeIf { it.isNotBlank() } ?: fallbackText.take(500),
    deadlineText = deadlineText.orEmpty(),
    deadline = parseAiIso(deadlineIso.orEmpty()) ?: defaultAiDeadline(nowMillis, zone)
)

fun draftFromAiJson(
    json: JSONObject,
    fallbackText: String,
    nowMillis: Long,
    zone: ZoneId = ZoneId.systemDefault()
): TaskDraft = draftFromAiValues(
    title = json.optString("title"),
    subject = json.optString("subject"),
    lecturer = json.optString("lecturer"),
    note = json.optString("note"),
    deadlineText = json.optString("deadlineText"),
    deadlineIso = json.optString("deadlineIso"),
    fallbackText = fallbackText,
    nowMillis = nowMillis,
    zone = zone
)

fun aiPrompt(extraText: String): String = buildString {
    append("Baca isi tugas pada sumber yang diberikan.")
    if (extraText.isNotBlank()) {
        append("\nCatatan tambahan dari pengguna: ")
        append(extraText.take(8000))
    }
    append("\nKembalikan hanya JSON sesuai skema yang diminta.")
}

enum class AiDraftIssue { TITLE_REQUIRED, TITLE_TOO_LONG, NOTE_TOO_LONG, DEADLINE_PAST }

data class AiDraftValidation(val issues: List<AiDraftIssue>) {
    val valid: Boolean get() = issues.isEmpty()
}

/**
 * Validasi draf sebelum tombol Simpan diaktifkan. Fungsi ini murni agar bisa
 * diuji tanpa Context dan tidak bergantung pada waktu sistem.
 */
fun validateAiDraft(
    title: String,
    note: String,
    deadline: Long,
    nowMillis: Long,
    maxTitle: Int = 120,
    maxNote: Int = 2000
): AiDraftValidation {
    val issues = mutableListOf<AiDraftIssue>()
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) issues += AiDraftIssue.TITLE_REQUIRED
    if (cleanTitle.length > maxTitle) issues += AiDraftIssue.TITLE_TOO_LONG
    if (note.trim().length > maxNote) issues += AiDraftIssue.NOTE_TOO_LONG
    if (deadline > 0L && deadline < nowMillis) issues += AiDraftIssue.DEADLINE_PAST
    return AiDraftValidation(issues)
}
