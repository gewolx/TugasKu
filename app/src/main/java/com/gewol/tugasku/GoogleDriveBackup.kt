package com.gewol.tugasku

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

/**
 * Cadangan privat di Google Drive menggunakan REST API v3.
 *
 * File disimpan di `appDataFolder`: tersembunyi dari My Drive dan hanya bisa
 * diakses oleh aplikasi ini untuk akun Google yang sedang login. Token OAuth
 * tidak disimpan; dipakai sekali untuk satu operasi lalu dibuang.
 */
object GoogleDriveBackup {

    const val FILE_NAME = "tugasku-backup.tkbin"

    private const val API = "https://www.googleapis.com/drive/v3"
    private const val UPLOAD = "https://www.googleapis.com/upload/drive/v3"
    private const val MIME = "application/octet-stream"
    private const val APP_DATA = "appDataFolder"

    private const val CONNECT_TIMEOUT = 20_000
    private const val READ_TIMEOUT = 90_000
    private const val CHUNK_BYTES = 32 * 1024
    private const val MAX_BACKUP_BYTES = 64 * 1024 * 1024
    private const val MAX_LIST_BYTES = 256 * 1024
    private const val MAX_ERROR_BYTES = 16 * 1024

    enum class Problem { AUTH, API, NETWORK, NOT_FOUND }

    enum class Phase { AUTHENTICATING, PREPARING, UPLOADING, DOWNLOADING, APPLYING }

    data class Progress(
        val phase: Phase,
        val percent: Int,
        val bytes: Long,
        val totalBytes: Long = 0L,
        val indeterminate: Boolean = false
    )

    class DriveException(val problem: Problem) : Exception(problem.name)

    data class DriveFileMeta(
        val id: String,
        val modifiedTime: String?,
        val sizeBytes: Long
    )

    /** Hasil unduh cadangan yang belum diterapkan ke data lokal. */
    data class BackupPreview(
        val payload: BackupManager.Payload,
        val modifiedTime: String?,
        val sizeBytes: Long
    )

    /** Unggah cadangan biner terbaru. File lama dengan nama sama ditimpa. */
    suspend fun backup(
        context: Context,
        accessToken: String,
        onProgress: suspend (Progress) -> Unit = {}
    ) {
        val bytes = BackupManager.encode(context)
        onProgress(Progress(Phase.PREPARING, 0, 0L, bytes.size.toLong()))
        val existingId = findFile(accessToken)?.id

        val metadata = JSONObject()
            .put("name", FILE_NAME)
            .put("parents", JSONArray().put(APP_DATA))
            .put("mimeType", MIME)
            .toString()

        if (existingId != null) {
            request(
                url = "$UPLOAD/files/$existingId?uploadType=media&fields=id,size,modifiedTime",
                token = accessToken,
                method = "PUT",
                contentType = MIME,
                body = bytes,
                maxBytes = MAX_LIST_BYTES,
                onWrite = { sent, total -> reportUpload(sent, total, bytes.size, onProgress) }
            )
        } else {
            val boundary = "tugasku-${UUID.randomUUID()}"
            val head = (
                "--$boundary\r\n" +
                    "Content-Type: application/json; charset=UTF-8\r\n\r\n" +
                    metadata + "\r\n" +
                    "--$boundary\r\n" +
                    "Content-Type: $MIME\r\n\r\n"
                ).toByteArray(Charsets.UTF_8)
            val tail = "\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8)
            val multipart = ByteArrayOutputStream(head.size + bytes.size + tail.size)
            multipart.write(head)
            multipart.write(bytes)
            multipart.write(tail)

            request(
                url = "$UPLOAD/files?uploadType=multipart&fields=id,size,modifiedTime",
                token = accessToken,
                method = "POST",
                contentType = "multipart/related; boundary=$boundary",
                body = multipart.toByteArray(),
                maxBytes = MAX_LIST_BYTES,
                onWrite = { sent, total -> reportUpload(sent, total, multipart.size(), onProgress) }
            )
        }
        onProgress(Progress(Phase.UPLOADING, 100, bytes.size.toLong(), bytes.size.toLong()))
    }

    /**
     * Unduh dan verifikasi cadangan tanpa mengubah data lokal. Dipakai untuk
     * menampilkan pratinjau sebelum pengguna memilih “Ganti dengan cadangan”.
     */
    suspend fun preview(
        context: Context,
        accessToken: String,
        onProgress: suspend (Progress) -> Unit = {}
    ): BackupPreview {
        onProgress(Progress(Phase.DOWNLOADING, 0, 0L, 0L))
        val file = findFile(accessToken) ?: throw DriveException(Problem.NOT_FOUND)
        val bytes = request(
            url = "$API/files/${encode(file.id)}?alt=media",
            token = accessToken,
            maxBytes = MAX_BACKUP_BYTES,
            onRead = { read, total ->
                val percent = if (total > 0) ((read * 100) / total).toInt().coerceIn(0, 100) else 0
                onProgress(
                    Progress(
                        phase = Phase.DOWNLOADING,
                        percent = percent,
                        bytes = read,
                        totalBytes = if (total > 0) total else 0L,
                        indeterminate = total <= 0
                    )
                )
            }
        )
        onProgress(Progress(Phase.DOWNLOADING, 100, bytes.size.toLong(), bytes.size.toLong()))
        return BackupPreview(
            payload = BackupManager.decode(bytes),
            modifiedTime = file.modifiedTime,
            sizeBytes = if (file.sizeBytes >= 0L) file.sizeBytes else bytes.size.toLong()
        )
    }

    /** Terapkan isi pratinjau ke perangkat. Tidak mengunduh ulang cadangan. */
    suspend fun apply(
        context: Context,
        payload: BackupManager.Payload,
        onProgress: suspend (Progress) -> Unit = {}
    ): Int {
        onProgress(Progress(Phase.APPLYING, 100, 0L, 0L, indeterminate = true))
        return withContext(Dispatchers.IO) { BackupManager.apply(context, payload) }
    }

    /** Unduh cadangan terbaru lalu timpa data lokal. */
    suspend fun restore(
        context: Context,
        accessToken: String,
        onProgress: suspend (Progress) -> Unit = {}
    ): Int {
        val result = preview(context, accessToken, onProgress)
        return apply(context, result.payload, onProgress)
    }

    private suspend fun reportUpload(
        sent: Long,
        total: Long,
        logicalTotal: Int,
        onProgress: suspend (Progress) -> Unit
    ) {
        val percent = if (total > 0) ((sent * 100) / total).toInt().coerceIn(0, 100) else 0
        onProgress(
            Progress(
                phase = Phase.UPLOADING,
                percent = percent,
                bytes = minOf(sent, logicalTotal.toLong()),
                totalBytes = logicalTotal.toLong()
            )
        )
    }

    private suspend fun findFile(token: String): DriveFileMeta? {
        val query = "name = '$FILE_NAME' and trashed = false"
        val url = "$API/files" +
            "?spaces=$APP_DATA" +
            "&q=${encode(query)}" +
            "&fields=files(id,name,modifiedTime,size)" +
            "&orderBy=${encode("modifiedTime desc")}" +
            "&pageSize=20"

        val response = request(url, token, maxBytes = MAX_LIST_BYTES)
        val files = JSONObject(String(response, Charsets.UTF_8)).optJSONArray("files")
            ?: return null
        for (index in 0 until files.length()) {
            val item = files.optJSONObject(index) ?: continue
            val id = item.optString("id").orEmpty()
            if (id.isBlank()) continue
            val modified = item.optString("modifiedTime").orEmpty().ifBlank { null }
            val size = runCatching { item.optLong("size") }.getOrDefault(-1L)
            return DriveFileMeta(id, modified, size)
        }
        return null
    }

    private suspend fun request(
        url: String,
        token: String,
        method: String = "GET",
        contentType: String? = null,
        body: ByteArray? = null,
        maxBytes: Int = MAX_LIST_BYTES,
        onWrite: (suspend (Long, Long) -> Unit)? = null,
        onRead: (suspend (Long, Long) -> Unit)? = null
    ): ByteArray {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = CONNECT_TIMEOUT
            connection.readTimeout = READ_TIMEOUT
            connection.setRequestProperty("Authorization", "Bearer $token")
            if (contentType != null) {
                connection.setRequestProperty("Content-Type", contentType)
            }
            if (body != null) {
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(body.size)
                connection.outputStream.use { out ->
                    var offset = 0
                    while (offset < body.size) {
                        val length = minOf(CHUNK_BYTES, body.size - offset)
                        out.write(body, offset, length)
                        out.flush()
                        offset += length
                        onWrite?.invoke(offset.toLong(), body.size.toLong())
                    }
                }
            }

            val code = connection.responseCode
            if (code in 200..299) {
                val stream: InputStream? = connection.inputStream
                if (stream == null) return ByteArray(0)
                val total = connection.contentLengthLong.takeIf { it > 0 } ?: -1L
                return readLimited(stream, maxBytes) { transferred ->
                    onRead?.invoke(transferred, total)
                }
            }

            val errorBody = runCatching {
                connection.errorStream?.let { readLimited(it, MAX_ERROR_BYTES) {} }
                    ?.toString(Charsets.UTF_8)
            }.getOrNull()
            throw mapError(code, errorBody)
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun readLimited(
        stream: InputStream,
        maxBytes: Int,
        onChunk: suspend (Long) -> Unit
    ): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(CHUNK_BYTES)
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) throw DriveException(Problem.NETWORK)
            out.write(buffer, 0, read)
            onChunk(total.toLong())
        }
        return out.toByteArray()
    }

    private fun mapError(code: Int, body: String?): DriveException {
        val text = body.orEmpty()
        return when {
            text.contains("accessNotConfigured", ignoreCase = true) ||
                text.contains("apiNotEnabled", ignoreCase = true) ||
                text.contains("SERVICE_DISABLED", ignoreCase = true) ->
                DriveException(Problem.API)
            code == 401 || code == 403 -> DriveException(Problem.AUTH)
            code == 404 -> DriveException(Problem.NOT_FOUND)
            code == 429 || code >= 500 -> DriveException(Problem.NETWORK)
            else -> DriveException(Problem.API)
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
