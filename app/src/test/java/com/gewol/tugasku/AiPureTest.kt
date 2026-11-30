package com.gewol.tugasku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class AiPureTest {

    @Test
    fun stripFenceRemovesJsonWrapper() {
        assertEquals(
            "{\"title\":\"Tugas\"}",
            stripAiFence("```json\n{\"title\":\"Tugas\"}\n```")
        )
        assertEquals("{\"title\":\"Tugas\"}", stripAiFence("  {\"title\":\"Tugas\"}  "))
    }

    @Test
    fun parseIsoSupportsZuluAndOffset() {
        val expected = Instant.parse("2026-12-01T15:59:00Z").toEpochMilli()
        assertEquals(expected, parseAiIso("2026-12-01T15:59:00Z"))
        assertEquals(expected, parseAiIso("2026-12-01T22:59:00+07:00"))
        assertNull(parseAiIso(""))
        assertNull(parseAiIso("besok"))
    }

    @Test
    fun defaultDeadlineIsTomorrowAt2359() {
        val now = Instant.parse("2026-11-27T10:15:00Z").toEpochMilli()
        val expected = Instant.parse("2026-11-28T23:59:00Z").toEpochMilli()
        assertEquals(expected, defaultAiDeadline(now, ZoneOffset.UTC))
    }

    @Test
    fun promptIncludesNotesButNeverExceedsLimit() {
        val shortPrompt = aiPrompt("Kumpulkan tugas")
        assertTrue(shortPrompt.contains("Kumpulkan tugas"))
        assertTrue(shortPrompt.contains("Kembalikan hanya JSON"))

        val longPrompt = aiPrompt("z".repeat(9_000))
        assertTrue(longPrompt.length < 9_000)
        assertEquals(8_000, longPrompt.count { it == 'z' })
    }

    @Test
    fun draftUsesFallbacksWhenAiFieldsAreBlank() {
        val now = Instant.parse("2026-11-27T10:00:00Z").toEpochMilli()
        val draft = draftFromAiValues(
            title = "  ",
            subject = "Matematika",
            lecturer = "Pak A",
            note = "",
            deadlineText = "Jumat",
            deadlineIso = "2026-12-01T15:59:00Z",
            fallbackText = "Kumpulkan tugas\nBesok",
            nowMillis = now,
            zone = ZoneOffset.UTC
        )

        assertEquals("Kumpulkan tugas", draft.title)
        assertEquals("Matematika", draft.subject)
        assertEquals("Pak A", draft.lecturer)
        assertEquals("Kumpulkan tugas\nBesok", draft.note)
        assertEquals("Jumat", draft.deadlineText)
        assertEquals(Instant.parse("2026-12-01T15:59:00Z").toEpochMilli(), draft.deadline)
    }

    @Test
    fun draftFallsBackToTomorrowWhenDeadlineIsMissing() {
        val now = Instant.parse("2026-11-27T10:00:00Z").toEpochMilli()
        val draft = draftFromAiValues(
            title = "Tugas",
            subject = null,
            lecturer = null,
            note = "Catatan",
            deadlineText = null,
            deadlineIso = null,
            fallbackText = "Tugas",
            nowMillis = now,
            zone = ZoneOffset.UTC
        )

        assertEquals(Instant.parse("2026-11-28T23:59:00Z").toEpochMilli(), draft.deadline)
    }

    @Test
    fun draftValidationAcceptsCompleteDraft() {
        val now = Instant.parse("2026-11-27T10:00:00Z").toEpochMilli()
        val future = Instant.parse("2026-11-28T23:59:00Z").toEpochMilli()
        val validation = validateAiDraft("Tugas", "Catatan", future, now)

        assertTrue(validation.valid)
        assertTrue(validation.issues.isEmpty())
    }

    @Test
    fun draftValidationReportsAllProblems() {
        val now = Instant.parse("2026-11-27T10:00:00Z").toEpochMilli()
        val past = Instant.parse("2026-11-26T23:59:00Z").toEpochMilli()
        val validation = validateAiDraft(
            title = "x".repeat(121),
            note = "n".repeat(2001),
            deadline = past,
            nowMillis = now
        )

        assertEquals(
            listOf(
                AiDraftIssue.TITLE_TOO_LONG,
                AiDraftIssue.NOTE_TOO_LONG,
                AiDraftIssue.DEADLINE_PAST
            ),
            validation.issues
        )
    }

    @Test
    fun draftValidationRejectsBlankTitle() {
        val now = Instant.parse("2026-11-27T10:00:00Z").toEpochMilli()
        val validation = validateAiDraft("  ", "", 0L, now)

        assertEquals(listOf(AiDraftIssue.TITLE_REQUIRED), validation.issues)
    }
}
