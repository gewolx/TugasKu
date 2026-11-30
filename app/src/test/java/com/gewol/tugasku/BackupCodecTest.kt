package com.gewol.tugasku

import com.gewol.tugasku.ui.DEFAULT_FONT_ID
import com.gewol.tugasku.ui.MAX_FONT_ID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.util.zip.CRC32

class BackupCodecTest {

    private fun samplePayload() = BackupManager.Payload(
        exportedAt = 1_700_000_000_000L,
        themeMode = 2,
        themeColor = 3,
        fontId = MAX_FONT_ID,
        use24Hour = true,
        snoozeMinutes = 10,
        defaultReminders = listOf(60, 1440),
        archiveDays = 7,
        weekStartsSunday = true,
        sortByPriority = true,
        digestEnabled = true,
        digestMinutes = 8 * 60,
        subjectColors = linkedMapOf("Matematika" to 123),
        templates = listOf(
            TaskTemplate(id = 9L, name = "Templat", title = "Tugas", reminders = listOf(60))
        ),
        tasks = listOf(
            Task(
                id = 1L,
                title = "Kumpulkan tugas",
                note = "Catatan penting",
                subject = "Matematika",
                lecturer = "Pak A",
                deadline = 1_700_100_000_000L,
                reminders = listOf(60),
                priority = PRIORITY_HIGH,
                subtasks = listOf(Subtask(2L, "Subtask")),
                tags = listOf("penting"),
                members = listOf("Andi")
            )
        ),
        photos = emptyMap()
    )

    @Test
    fun v3RoundTripKeepsAllFields() {
        val payload = samplePayload()
        val decoded = BackupManager.decodePayload(BackupManager.encodePayload(payload))

        assertEquals(payload.exportedAt, decoded.exportedAt)
        assertEquals(payload.themeMode, decoded.themeMode)
        assertEquals(payload.themeColor, decoded.themeColor)
        assertEquals(payload.fontId, decoded.fontId)
        assertEquals(payload.use24Hour, decoded.use24Hour)
        assertEquals(payload.snoozeMinutes, decoded.snoozeMinutes)
        assertEquals(payload.defaultReminders, decoded.defaultReminders)
        assertEquals(payload.archiveDays, decoded.archiveDays)
        assertEquals(payload.weekStartsSunday, decoded.weekStartsSunday)
        assertEquals(payload.sortByPriority, decoded.sortByPriority)
        assertEquals(payload.digestEnabled, decoded.digestEnabled)
        assertEquals(payload.digestMinutes, decoded.digestMinutes)
        assertEquals(payload.subjectColors, decoded.subjectColors)
        assertEquals(payload.templates, decoded.templates)
        assertEquals(payload.tasks, decoded.tasks)
        assertTrue(decoded.photos.isEmpty())
    }

    @Test
    fun v2BackupRestoresWithDefaultFont() {
        val payload = samplePayload().copy(fontId = MAX_FONT_ID)
        val decoded = BackupManager.decodePayload(BackupManager.encodePayload(payload, version = 2))

        assertEquals(DEFAULT_FONT_ID, decoded.fontId)
        assertEquals(payload.tasks, decoded.tasks)
    }

    @Test
    fun fontIdIsClampedToSupportedRange() {
        val payload = samplePayload().copy(fontId = 999)
        val decoded = BackupManager.decodePayload(BackupManager.encodePayload(payload))

        assertEquals(MAX_FONT_ID, decoded.fontId)
    }

    @Test
    fun tamperedPayloadIsRejected() {
        val bytes = BackupManager.encodePayload(samplePayload())
        bytes[10] = (bytes[10].toInt() xor 1).toByte()

        val error = runCatching { BackupManager.decodePayload(bytes) }.exceptionOrNull()
        assertTrue(error is BackupManager.BackupException)
        assertEquals(BackupManager.Problem.INVALID, (error as BackupManager.BackupException).problem)
    }

    @Test
    fun newerVersionIsRejected() {
        val bytes = BackupManager.encodePayload(samplePayload())
        ByteBuffer.wrap(bytes, 4, 4).putInt(4)
        val checksum = CRC32().apply { update(bytes, 4, bytes.size - 12) }.value
        ByteBuffer.wrap(bytes, bytes.size - 8, 8).putLong(checksum)

        val error = runCatching { BackupManager.decodePayload(bytes) }.exceptionOrNull()
        assertTrue(error is BackupManager.BackupException)
        assertEquals(BackupManager.Problem.TOO_NEW, (error as BackupManager.BackupException).problem)
    }

    @Test
    fun unsupportedEncodeVersionIsRejected() {
        val error = runCatching {
            BackupManager.encodePayload(samplePayload(), version = 4)
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
    }
}
