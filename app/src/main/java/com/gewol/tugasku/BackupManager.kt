package com.gewol.tugasku

import android.content.Context
import com.gewol.tugasku.ui.DEFAULT_FONT_ID
import com.gewol.tugasku.ui.MAX_FONT_ID
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.util.zip.CRC32

/**
 * Cadangan TugasKu dalam format biner milik aplikasi (bukan JSON).
 *
 * Format: magic "TKBK" | version | payload | CRC32(version + payload).
 * Payload ditulis dengan panjang field eksplisit UTF-8, bukan JSON, supaya
 * teks tugas bebas berisi karakter apa pun dan isi file tidak mudah dibaca
 * sebagai dokumen JSON.
 */
object BackupManager {

    const val FORMAT_VERSION = 3

    private const val APP_ID = "tugasku"
    private const val PHOTO_PREFIX = "photo:"
    private val MAGIC = byteArrayOf(0x54, 0x4B, 0x42, 0x4B) // TKBK

    private const val MAX_TEXT_BYTES = 2 * 1024 * 1024
    private const val MAX_BLOB_BYTES = 16 * 1024 * 1024
    private const val MAX_TASKS = 50_000
    private const val MAX_ITEMS = 50_000
    private const val MAX_PHOTOS = 2_000

    enum class Problem { INVALID, TOO_NEW, SAVE_FAILED }

    class BackupException(val problem: Problem) : Exception(problem.name)

    data class Payload(
        val exportedAt: Long,
        val themeMode: Int,
        val themeColor: Int,
        val fontId: Int,
        val use24Hour: Boolean,
        val snoozeMinutes: Int,
        val defaultReminders: List<Int>,
        val archiveDays: Int,
        val weekStartsSunday: Boolean,
        val sortByPriority: Boolean,
        val digestEnabled: Boolean,
        val digestMinutes: Int,
        val subjectColors: Map<String, Int>,
        val templates: List<TaskTemplate>,
        val tasks: List<Task>,
        val photos: Map<String, ByteArray>
    )

    /** Kumpulkan data aplikasi menjadi satu blob biner untuk diunggah ke Drive. */
    fun encode(context: Context): ByteArray {
        val store = TaskStore(context)
        val photos = linkedMapOf<String, ByteArray>()

        val tasks = store.load().map { task ->
            val attachments = task.attachments.mapNotNull { value ->
                if (isLinkAttachment(value)) {
                    value
                } else {
                    val file = File(value)
                    if (!file.isFile) return@mapNotNull null
                    val bytes = file.readBytes()
                    if (bytes.size > MAX_BLOB_BYTES) return@mapNotNull null
                    val name = file.name
                    if (!photos.containsKey(name)) photos[name] = bytes
                    PHOTO_PREFIX + name
                }
            }
            task.copy(attachments = attachments)
        }

        return encodePayload(
            Payload(
                exportedAt = System.currentTimeMillis(),
                themeMode = store.themeMode,
                themeColor = store.themeColor,
                fontId = store.fontId,
                use24Hour = store.use24Hour,
                snoozeMinutes = store.snoozeMinutes,
                defaultReminders = store.defaultReminders,
                archiveDays = store.archiveDays,
                weekStartsSunday = store.weekStartsSunday,
                sortByPriority = store.sortByPriority,
                digestEnabled = store.digestEnabled,
                digestMinutes = store.digestMinutes,
                subjectColors = store.subjectColors,
                templates = store.templates,
                tasks = tasks,
                photos = photos
            )
        )
    }

    /**
     * Encode murni tanpa Context. Dipakai encode(context) dan unit test untuk
     * format v2/v3, CRC, serta batas nilai font.
     */
    fun encodePayload(payload: Payload, version: Int = FORMAT_VERSION): ByteArray {
        require(version in 2..FORMAT_VERSION) { "Unsupported backup version: $version" }

        val body = ByteArrayOutputStream()
        DataOutputStream(body).use { out ->
            writeText(out, APP_ID)
            out.writeLong(payload.exportedAt)

            out.writeInt(payload.themeMode)
            out.writeInt(payload.themeColor)
            if (version >= 3) {
                out.writeInt(payload.fontId.coerceIn(0, MAX_FONT_ID))
            }
            writeBool(out, payload.use24Hour)
            out.writeInt(payload.snoozeMinutes)
            writeIntList(out, payload.defaultReminders)
            out.writeInt(payload.archiveDays)
            writeBool(out, payload.weekStartsSunday)
            writeBool(out, payload.sortByPriority)
            writeBool(out, payload.digestEnabled)
            out.writeInt(payload.digestMinutes)

            writeCount(out, payload.subjectColors.size, MAX_ITEMS)
            payload.subjectColors.toSortedMap().forEach { (key, color) ->
                writeText(out, key)
                out.writeInt(color)
            }

            writeCount(out, payload.templates.size, MAX_TASKS)
            payload.templates.forEach { template -> writeTemplate(out, template) }

            writeCount(out, payload.tasks.size, MAX_TASKS)
            payload.tasks.forEach { task -> writeTask(out, task) }

            writeCount(out, payload.photos.size, MAX_PHOTOS)
            payload.photos.forEach { (name, bytes) ->
                writeText(out, name)
                out.writeInt(bytes.size)
                out.write(bytes)
            }
            out.flush()
        }

        val signed = ByteArrayOutputStream(4 + body.size())
        DataOutputStream(signed).use { out ->
            out.writeInt(version)
            out.write(body.toByteArray())
            out.flush()
        }
        val signedBytes = signed.toByteArray()
        val checksum = CRC32().apply { update(signedBytes) }.value

        val final = ByteArrayOutputStream(MAGIC.size + signedBytes.size + 8)
        final.write(MAGIC)
        final.write(signedBytes)
        DataOutputStream(final).use { out ->
            out.writeLong(checksum)
            out.flush()
        }
        return final.toByteArray()
    }

    /** Validasi checksum lalu ubah blob biner menjadi data aplikasi. */
    fun decode(bytes: ByteArray): Payload = try {
        decodePayload(bytes)
    } catch (e: BackupException) {
        throw e
    } catch (_: Exception) {
        throw BackupException(Problem.INVALID)
    }

    /** Timpa data lokal dengan isi cadangan. Mengembalikan jumlah tugas aktif. */
    fun apply(context: Context, payload: Payload): Int {
        val store = TaskStore(context)
        val dir = File(context.filesDir, "attachments").apply { mkdirs() }
        val stamp = System.currentTimeMillis()
        val restoredPhotos = mutableMapOf<String, String>()

        try {
            payload.photos.forEach { (name, bytes) ->
                val safeName = File(name).name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val target = File(dir, "r${stamp}_$safeName")
                target.writeBytes(bytes)
                restoredPhotos[name] = target.absolutePath
            }

            val tasks = payload.tasks.map { task ->
                task.copy(
                    attachments = task.attachments.mapNotNull { value ->
                        when {
                            isLinkAttachment(value) -> value
                            value.startsWith(PHOTO_PREFIX) ->
                                restoredPhotos[value.removePrefix(PHOTO_PREFIX)]
                            else -> null
                        }
                    }
                )
            }

            val old = store.load()
            store.save(tasks)
            store.themeMode = payload.themeMode
            store.themeColor = payload.themeColor
            store.fontId = payload.fontId
            store.use24Hour = payload.use24Hour
            store.snoozeMinutes = payload.snoozeMinutes
            store.defaultReminders = payload.defaultReminders
            store.archiveDays = payload.archiveDays
            store.weekStartsSunday = payload.weekStartsSunday
            store.sortByPriority = payload.sortByPriority
            store.digestEnabled = payload.digestEnabled
            store.digestMinutes = payload.digestMinutes
            store.subjectColors = payload.subjectColors
            store.templates = payload.templates

            old.forEach { ReminderScheduler.cancel(context, it.id) }
            tasks.forEach { ReminderScheduler.schedule(context, it) }

            val inUse = tasks.flatMap { it.attachments }.toSet()
            old.flatMap { it.attachments }
                .filter { !isLinkAttachment(it) && it !in inUse }
                .forEach { runCatching { File(it).delete() } }

            return tasks.count { it.deletedAt == 0L }
        } catch (e: Exception) {
            restoredPhotos.values.forEach { runCatching { File(it).delete() } }
            if (e is BackupException) throw e
            throw BackupException(Problem.SAVE_FAILED)
        }
    }

    /** Decode murni tanpa Context; mengembalikan data yang terverifikasi CRC-nya. */
    fun decodePayload(bytes: ByteArray): Payload {
        if (bytes.size < MAGIC.size + 4 + 8) throw BackupException(Problem.INVALID)

        val version = DataInputStream(ByteArrayInputStream(bytes)).use { header ->
            val magic = ByteArray(MAGIC.size)
            header.readFully(magic)
            if (!magic.contentEquals(MAGIC)) throw BackupException(Problem.INVALID)

            val found = header.readInt()
            if (found > FORMAT_VERSION) throw BackupException(Problem.TOO_NEW)
            if (found !in 2..FORMAT_VERSION) throw BackupException(Problem.INVALID)
            found
        }

        val signedLength = bytes.size - MAGIC.size - 8
        if (signedLength < 4) throw BackupException(Problem.INVALID)
        val signed = bytes.copyOfRange(MAGIC.size, MAGIC.size + signedLength)
        val actual = CRC32().apply { update(signed) }.value
        val expected = DataInputStream(
            ByteArrayInputStream(bytes, MAGIC.size + signedLength, 8)
        ).use { it.readLong() }
        if (actual != expected) throw BackupException(Problem.INVALID)

        val body = bytes.copyOfRange(MAGIC.size + 4, MAGIC.size + signedLength)
        DataInputStream(ByteArrayInputStream(body)).use { input ->
            if (readText(input) != APP_ID) throw BackupException(Problem.INVALID)

            val exportedAt = input.readLong()
            val themeMode = input.readInt()
            val themeColor = input.readInt()
            val fontId = if (version >= 3) input.readInt().coerceIn(0, MAX_FONT_ID) else DEFAULT_FONT_ID
            val use24Hour = readBool(input)
            val snoozeMinutes = input.readInt()
            val defaultReminders = readIntList(input, MAX_ITEMS)
            val archiveDays = input.readInt()
            val weekStartsSunday = readBool(input)
            val sortByPriority = readBool(input)
            val digestEnabled = readBool(input)
            val digestMinutes = input.readInt()

            val colors = linkedMapOf<String, Int>()
            repeat(readCount(input, MAX_ITEMS)) {
                colors[readText(input)] = input.readInt()
            }

            val templates = List(readCount(input, MAX_TASKS)) { readTemplate(input) }
            val tasks = List(readCount(input, MAX_TASKS)) { readTask(input) }

            val photos = linkedMapOf<String, ByteArray>()
            repeat(readCount(input, MAX_PHOTOS)) {
                val name = readText(input)
                photos[name] = readBlob(input)
            }

            return Payload(
                exportedAt = exportedAt,
                themeMode = themeMode,
                themeColor = themeColor,
                fontId = fontId,
                use24Hour = use24Hour,
                snoozeMinutes = snoozeMinutes,
                defaultReminders = defaultReminders,
                archiveDays = archiveDays,
                weekStartsSunday = weekStartsSunday,
                sortByPriority = sortByPriority,
                digestEnabled = digestEnabled,
                digestMinutes = digestMinutes,
                subjectColors = colors,
                templates = templates,
                tasks = tasks,
                photos = photos
            )
        }
    }

    private fun writeTemplate(out: DataOutputStream, t: TaskTemplate) {
        out.writeLong(t.id)
        writeText(out, t.name)
        writeText(out, t.title)
        writeText(out, t.subject)
        writeText(out, t.lecturer)
        writeText(out, t.note)
        out.writeInt(t.priority)
        writeIntList(out, t.reminders)
        writeStrings(out, t.tags)
        writeStrings(out, t.subtasks)
    }

    private fun readTemplate(input: DataInputStream): TaskTemplate = TaskTemplate(
        id = input.readLong(),
        name = readText(input),
        title = readText(input),
        subject = readText(input),
        lecturer = readText(input),
        note = readText(input),
        priority = input.readInt().coerceIn(PRIORITY_LOW, PRIORITY_HIGH),
        reminders = readIntList(input, MAX_ITEMS),
        tags = readStrings(input, MAX_ITEMS),
        subtasks = readStrings(input, MAX_ITEMS)
    )

    private fun writeTask(out: DataOutputStream, t: Task) {
        out.writeLong(t.id)
        writeText(out, t.title)
        writeText(out, t.note)
        writeText(out, t.subject)
        writeText(out, t.lecturer)
        out.writeLong(t.deadline)
        writeIntList(out, t.reminders)
        writeBool(out, t.done)
        writeBool(out, t.repeatWeekly)
        writeStrings(out, t.attachments)
        out.writeLong(t.doneAt)
        writeBool(out, t.archived)
        out.writeLong(t.deletedAt)
        out.writeInt(t.priority)

        writeCount(out, t.subtasks.size, MAX_ITEMS)
        t.subtasks.forEach { sub ->
            out.writeLong(sub.id)
            writeText(out, sub.title)
            writeBool(out, sub.done)
        }

        writeStrings(out, t.tags)
        writeStrings(out, t.members)
        writeText(out, t.splitNote)
    }

    private fun readTask(input: DataInputStream): Task {
        val id = input.readLong()
        val title = readText(input)
        val note = readText(input)
        val subject = readText(input)
        val lecturer = readText(input)
        val deadline = input.readLong()
        val reminders = readIntList(input, MAX_ITEMS)
        val done = readBool(input)
        val repeatWeekly = readBool(input)
        val attachments = readStrings(input, MAX_ITEMS)
        val doneAt = input.readLong()
        val archived = readBool(input)
        val deletedAt = input.readLong()
        val priority = input.readInt().coerceIn(PRIORITY_LOW, PRIORITY_HIGH)

        val subtasks = List(readCount(input, MAX_ITEMS)) {
            Subtask(
                id = input.readLong(),
                title = readText(input),
                done = readBool(input)
            )
        }
        val tags = readStrings(input, MAX_ITEMS)
        val members = readStrings(input, MAX_ITEMS)
        val splitNote = readText(input)

        return Task(
            id = id,
            title = title,
            note = note,
            subject = subject,
            lecturer = lecturer,
            deadline = deadline,
            reminders = reminders,
            done = done,
            repeatWeekly = repeatWeekly,
            attachments = attachments,
            doneAt = doneAt,
            archived = archived,
            deletedAt = deletedAt,
            priority = priority,
            subtasks = subtasks,
            tags = tags,
            members = members,
            splitNote = splitNote
        )
    }

    private fun writeText(out: DataOutputStream, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        if (bytes.size > MAX_TEXT_BYTES) throw BackupException(Problem.INVALID)
        out.writeInt(bytes.size)
        out.write(bytes)
    }

    private fun readText(input: DataInputStream): String {
        val length = input.readInt()
        if (length < 0 || length > MAX_TEXT_BYTES) throw BackupException(Problem.INVALID)
        val bytes = ByteArray(length)
        input.readFully(bytes)
        return String(bytes, Charsets.UTF_8)
    }

    private fun writeBool(out: DataOutputStream, value: Boolean) {
        out.writeByte(if (value) 1 else 0)
    }

    private fun readBool(input: DataInputStream): Boolean = when (input.readByte().toInt()) {
        1 -> true
        0 -> false
        else -> throw BackupException(Problem.INVALID)
    }

    private fun writeCount(out: DataOutputStream, count: Int, max: Int) {
        if (count < 0 || count > max) throw BackupException(Problem.INVALID)
        out.writeInt(count)
    }

    private fun readCount(input: DataInputStream, max: Int): Int {
        val count = input.readInt()
        if (count < 0 || count > max) throw BackupException(Problem.INVALID)
        return count
    }

    private fun writeIntList(out: DataOutputStream, values: List<Int>) {
        writeCount(out, values.size, MAX_ITEMS)
        values.forEach { out.writeInt(it) }
    }

    private fun readIntList(input: DataInputStream, max: Int): List<Int> =
        List(readCount(input, max)) { input.readInt() }

    private fun writeStrings(out: DataOutputStream, values: List<String>) {
        writeCount(out, values.size, MAX_ITEMS)
        values.forEach { writeText(out, it) }
    }

    private fun readStrings(input: DataInputStream, max: Int): List<String> =
        List(readCount(input, max)) { readText(input) }

    private fun readBlob(input: DataInputStream): ByteArray {
        val length = input.readInt()
        if (length < 0 || length > MAX_BLOB_BYTES) throw BackupException(Problem.INVALID)
        val bytes = ByteArray(length)
        input.readFully(bytes)
        return bytes
    }
}
