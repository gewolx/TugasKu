package com.gewol.tugasku

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Pengirim email reset lewat Cloud Function.
 *
 * Firebase Auth SDK hanya bisa mengirim email ke alamat yang sudah terdaftar.
 * Cloud Function memeriksa akun dan mengirim email yang sesuai: tautan reset
 * untuk akun terdaftar, atau pemberitahuan profesional untuk alamat yang belum
 * terdaftar. Respons sengaja seragam agar keberadaan akun tidak bocor.
 * Tidak ada kunci/rahasia SMTP yang disimpan di APK.
 */
object PasswordResetNotifier {

    enum class Status { ACCEPTED, UNAVAILABLE }

    private const val CONNECT_TIMEOUT = 15_000
    private const val READ_TIMEOUT = 20_000
    private const val MAX_RESPONSE_BYTES = 8 * 1024

    suspend fun send(email: String, languageCode: String?): Status =
        withContext(Dispatchers.IO) {
            val body = JSONObject()
                .put("email", email.trim())
                .put("language", languageCode.orEmpty())
                .toString()
                .toByteArray(Charsets.UTF_8)

            val connection = URL(BuildConfig.PASSWORD_RESET_ENDPOINT).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = CONNECT_TIMEOUT
                connection.readTimeout = READ_TIMEOUT
                connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("X-TugasKu-App", "1")
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(body.size)
                connection.outputStream.use { it.write(body) }

                val code = connection.responseCode
                if (code !in 200..299) return@withContext Status.UNAVAILABLE

                val bytes = readLimited(connection.inputStream)
                val status = runCatching {
                    JSONObject(String(bytes, Charsets.UTF_8)).optString("status")
                }.getOrDefault("").lowercase()

                if (status == "accepted") Status.ACCEPTED else Status.UNAVAILABLE
            } catch (_: Exception) {
                // Jangan mencatat email, alamat, atau isi respons ke log.
                Status.UNAVAILABLE
            } finally {
                connection.disconnect()
            }
        }

    private fun readLimited(stream: java.io.InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(2 * 1024)
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read < 0) break
            total += read
            if (total > MAX_RESPONSE_BYTES) throw IllegalStateException("response too large")
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }
}
