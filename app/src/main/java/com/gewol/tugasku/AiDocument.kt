package com.gewol.tugasku

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipInputStream
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

/** Berkas yang sengaja dipilih pengguna untuk dibaca AI. Uri tidak pernah ditulis ke log. */
data class AiFile(
    val uri: Uri,
    val name: String,
    val mime: String?,
    val seq: Long = System.currentTimeMillis(),
    /** Ukuran dari OpenableColumns; -1 bila penyedia berkas tidak melaporkan. */
    val sizeBytes: Long = -1L
)

enum class AiFileKind { PDF, DOCX, XLSX, PPTX, TEXT }

data class AiDocument(
    val kind: AiFileKind,
    val bytes: ByteArray,
    val mimeType: String,
    /** Teks hasil ekstraksi lokal. Null untuk PDF karena PDF dikirim apa adanya. */
    val text: String? = null
)

/**
 * Membaca berkas yang didukung. DOCX/XLSX/PPTX dibuka sebagai ZIP Office Open XML
 * dan teksnya diekstrak di perangkat; PDF diteruskan ke Gemini sebagai berkas PDF.
 */
object AiDocumentReader {

    const val MAX_BYTES = 10 * 1024 * 1024
    private const val MAX_TEXT = 8000
    private const val MAX_ENTRY_BYTES = 1_000_000

    const val PDF_MIME = "application/pdf"
    const val DOCX_MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    const val PPTX_MIME = "application/vnd.openxmlformats-officedocument.presentationml.presentation"

    /** MIME yang dipakai SAF saat pengguna mengetuk “Pilih berkas”. */
    val pickerMimeTypes = arrayOf(
        PDF_MIME,
        DOCX_MIME,
        XLSX_MIME,
        PPTX_MIME,
        "text/plain",
        "text/markdown",
        "text/csv",
        "application/json",
        "application/xml"
    )

    fun kindOf(name: String, mime: String?): AiFileKind? {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val declared = mime?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return when {
            declared == PDF_MIME || ext == "pdf" -> AiFileKind.PDF
            declared == DOCX_MIME || ext == "docx" -> AiFileKind.DOCX
            declared == XLSX_MIME || ext == "xlsx" -> AiFileKind.XLSX
            declared == PPTX_MIME || ext == "pptx" -> AiFileKind.PPTX
            declared.startsWith("text/") || ext in TEXT_EXTENSIONS -> AiFileKind.TEXT
            else -> null
        }
    }

    fun displayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0 && !cursor.isNull(index)) {
                        return cursor.getString(index).ifBlank { fallbackName(uri) }
                    }
                }
            }
        }
        return fallbackName(uri)
    }

    fun read(context: Context, file: AiFile): AiDocument {
        val kind = kindOf(file.name, file.mime) ?: throw AiException(AiParseError.FILE_TYPE)
        val declaredSize = sizeOf(context, file.uri)
        if (declaredSize > MAX_BYTES) throw AiException(AiParseError.FILE_SIZE)

        val bytes = try {
            context.contentResolver.openInputStream(file.uri)?.use { stream ->
                readUpTo(stream, MAX_BYTES + 1)
            }
        } catch (e: IOException) {
            throw AiException(AiParseError.FILE_READ)
        } ?: throw AiException(AiParseError.FILE_READ)

        if (bytes.size > MAX_BYTES) throw AiException(AiParseError.FILE_SIZE)

        return when (kind) {
            AiFileKind.PDF -> AiDocument(kind, bytes, PDF_MIME)
            AiFileKind.TEXT -> textDocument(String(bytes, Charsets.UTF_8))
            AiFileKind.DOCX -> textDocument(
                readZipEntries(bytes) { it == "word/document.xml" }
                    .values.firstOrNull()?.let(::extractWordText).orEmpty()
            )
            AiFileKind.XLSX -> textDocument(extractXlsxText(bytes))
            AiFileKind.PPTX -> textDocument(extractPptxText(bytes))
        }
    }

    private fun textDocument(raw: String): AiDocument {
        val clean = normalize(raw)
        if (clean.isBlank()) throw AiException(AiParseError.FILE_READ)
        return AiDocument(AiFileKind.TEXT, ByteArray(0), "text/plain", clean.take(MAX_TEXT))
    }

    /** Dipakai UI untuk indikator ukuran sebelum berkas dikirim ke AI. */
    fun sizeOf(context: Context, uri: Uri): Long {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (index >= 0 && !cursor.isNull(index)) return cursor.getLong(index)
                    }
                }
        }
        return -1L
    }

    private fun fallbackName(uri: Uri): String =
        uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "file_${System.currentTimeMillis()}"

    private fun normalize(value: String): String = value
        .replace("\uFEFF", "")
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .trim()

    private fun readZipEntries(
        bytes: ByteArray,
        accept: (String) -> Boolean
    ): Map<String, ByteArray> {
        val result = LinkedHashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && accept(entry.name)) {
                    result[entry.name] = readUpTo(zip, MAX_ENTRY_BYTES)
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return result
    }

    private fun newParser(bytes: ByteArray): XmlPullParser =
        XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
            .newPullParser().apply { setInput(ByteArrayInputStream(bytes), null) }

    private fun localName(parser: XmlPullParser): String =
        parser.name.substringAfterLast(':')

    private fun extractWordText(bytes: ByteArray): String {
        val parser = newParser(bytes)
        val out = StringBuilder()
        var inText = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (localName(parser)) {
                    "t" -> inText = true
                    "tab" -> out.append(' ')
                    "br", "cr" -> out.append('\n')
                }
                XmlPullParser.TEXT -> if (inText) out.append(parser.text)
                XmlPullParser.END_TAG -> when (localName(parser)) {
                    "t" -> inText = false
                    "p" -> out.append('\n')
                }
            }
            event = parser.next()
        }
        return out.toString()
    }

    private fun extractPptxText(bytes: ByteArray): String {
        val slides = readZipEntries(bytes) {
            it.startsWith("ppt/slides/slide") && it.endsWith(".xml")
        }
        val out = StringBuilder()
        sortedNames(slides.keys).forEach { name ->
            val parser = newParser(slides.getValue(name))
            var inText = false
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> if (localName(parser) == "t") inText = true
                    XmlPullParser.TEXT -> if (inText) out.append(parser.text)
                    XmlPullParser.END_TAG -> when (localName(parser)) {
                        "t" -> inText = false
                        "p", "sp" -> out.append('\n')
                    }
                }
                event = parser.next()
            }
        }
        return out.toString()
    }

    private fun extractXlsxText(bytes: ByteArray): String {
        val entries = readZipEntries(bytes) {
            it == "xl/sharedStrings.xml" ||
                (it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml"))
        }
        val shared = entries["xl/sharedStrings.xml"]?.let(::extractSharedStrings).orEmpty()
        val sheets = entries.filterKeys { it != "xl/sharedStrings.xml" }
        val out = StringBuilder()
        sortedNames(sheets.keys).forEach { name ->
            out.append(extractSheet(sheets.getValue(name), shared)).append('\n')
        }
        return out.toString()
    }

    private fun extractSharedStrings(bytes: ByteArray): List<String> {
        val parser = newParser(bytes)
        val result = ArrayList<String>()
        val current = StringBuilder()
        var inItem = false
        var inText = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (localName(parser)) {
                    "si" -> {
                        inItem = true
                        current.setLength(0)
                    }
                    "t" -> inText = true
                }
                XmlPullParser.TEXT -> if (inText) current.append(parser.text)
                XmlPullParser.END_TAG -> when (localName(parser)) {
                    "t" -> inText = false
                    "si" -> {
                        if (inItem) result.add(current.toString().replace('\n', ' '))
                        inItem = false
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun extractSheet(bytes: ByteArray, shared: List<String>): String {
        val parser = newParser(bytes)
        val out = StringBuilder()
        val cell = StringBuilder()
        var cellType = ""
        var inValue = false
        var inInlineText = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (localName(parser)) {
                    "c" -> {
                        cellType = parser.getAttributeValue(null, "t").orEmpty()
                        cell.setLength(0)
                    }
                    "v" -> inValue = true
                    "t" -> if (cellType == "inlineStr") inInlineText = true
                }
                XmlPullParser.TEXT -> if (inValue || inInlineText) cell.append(parser.text)
                XmlPullParser.END_TAG -> when (localName(parser)) {
                    "v" -> inValue = false
                    "t" -> inInlineText = false
                    "c" -> {
                        val raw = cell.toString()
                        val value = if (cellType == "s") {
                            raw.trim().toIntOrNull()?.let { shared.getOrNull(it) }.orEmpty()
                        } else {
                            raw
                        }
                        out.append(value.replace('\n', ' ')).append('\t')
                    }
                    "row" -> out.append('\n')
                }
            }
            event = parser.next()
        }
        return out.toString()
    }

    private fun sortedNames(names: Set<String>): List<String> {
        fun number(name: String): Int =
            Regex("\\d+").find(name)?.value?.toIntOrNull() ?: Int.MAX_VALUE

        return names.sortedWith { a, b ->
            val byNumber = number(a).compareTo(number(b))
            if (byNumber != 0) byNumber else a.compareTo(b)
        }
    }

    private fun readUpTo(stream: InputStream, limit: Int): ByteArray {
        val out = ByteArrayOutputStream(minOf(limit, 8192))
        val buffer = ByteArray(8192)
        var total = 0
        while (total <= limit) {
            val read = stream.read(buffer)
            if (read < 0) break
            val allowed = minOf(read, limit + 1 - total)
            if (allowed > 0) {
                out.write(buffer, 0, allowed)
                total += allowed
            }
            if (total > limit) break
        }
        return out.toByteArray()
    }

    private val TEXT_EXTENSIONS = setOf(
        "txt", "md", "markdown", "csv", "json", "xml", "html", "htm", "log"
    )
}
