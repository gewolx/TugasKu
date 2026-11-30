package com.gewol.tugasku

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.FirebaseAIException
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.InvalidStateException
import com.google.firebase.ai.type.PermissionMissingException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServiceDisabledException
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException

/** Draf hasil pengenalan AI. Masih diedit user sebelum disimpan. */
data class TaskDraft(
    val title: String,
    val subject: String,
    val lecturer: String,
    val note: String,
    /** Teks tenggat asli dari pesan, mis. "Jumat, 4 Desember". */
    val deadlineText: String,
    /** Militime yang dipakai aplikasi; fallback besok 23.59 bila tidak jelas. */
    val deadline: Long
)

enum class AiParseError {
    EMPTY, OFFLINE, FAILED, NOT_READY, SETUP, QUOTA,
    FILE_TYPE, FILE_SIZE, FILE_READ
}

class AiException(val error: AiParseError) : Exception(error.name)

/**
 * Mengubah teks dan/atau berkas tugas menjadi draf memakai Gemini lewat Firebase AI Logic.
 * Isi teks, isi berkas, dan token tidak pernah ditulis ke log.
 */
class AiTaskParser(private val context: Context) {

    private val schema = Schema.obj(
        mapOf(
            "title" to Schema.string(),
            "subject" to Schema.string(),
            "lecturer" to Schema.string(),
            "note" to Schema.string(),
            "deadlineText" to Schema.string(),
            "deadlineIso" to Schema.string()
        ),
        optionalProperties = listOf("subject", "lecturer", "note", "deadlineText", "deadlineIso")
    )

    private fun model(): GenerativeModel {
        FirebaseAuthManager.ensureInitialized(context.applicationContext)
        return Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = content {
                text(
                    """
                    Kamu membantu menyalin tugas kuliah atau sekolah dari pesan dosen/guru
                    atau dari berkas yang diberikan pengguna.
                    Ekstrak hanya informasi yang benar-benar tertulis. Jangan mengarang judul,
                    mata pelajaran, nama pengajar, atau tenggat.
                    Jika tenggat tidak disebut, kosongkan deadlineText dan deadlineIso.
                    deadlineIso hanya boleh diisi bila tanggal dan waktu jelas, dalam ISO 8601
                    dengan zona waktu, misalnya 2026-12-04T23:59:00+07:00.
                    Jawab HANYA dengan JSON sesuai skema. Gunakan Bahasa Indonesia.
                    """.trimIndent()
                )
            },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    suspend fun parse(text: String, file: AiFile? = null): TaskDraft {
        val cleanText = text.trim()
        if (cleanText.isEmpty() && file == null) throw AiException(AiParseError.EMPTY)

        val document = file?.let { AiDocumentReader.read(context.applicationContext, it) }
        val fallback = when {
            cleanText.isNotEmpty() -> cleanText
            document?.text?.isNotBlank() == true -> document.text.orEmpty()
            else -> file?.name.orEmpty()
        }

        val request = buildRequest(aiPrompt(cleanText), document)
        val json = try {
            val response = model().generateContent(request)
            JSONObject(stripAiFence(response.text.orEmpty()))
        } catch (e: AiException) {
            throw e
        } catch (e: IOException) {
            throw AiException(AiParseError.OFFLINE)
        } catch (e: FirebaseAIException) {
            // Hanya nama kelas error yang dicatat. Prompt, teks, berkas, dan token tidak dilog.
            Log.d(TAG, "AI request failed: ${e.javaClass.simpleName}")
            throw AiException(
                when (e) {
                    is APINotConfiguredException,
                    is ServiceDisabledException,
                    is InvalidAPIKeyException,
                    is PermissionMissingException,
                    is InvalidStateException -> AiParseError.SETUP
                    is QuotaExceededException -> AiParseError.QUOTA
                    is RequestTimeoutException -> AiParseError.OFFLINE
                    else -> AiParseError.FAILED
                }
            )
        } catch (e: IllegalStateException) {
            throw AiException(AiParseError.NOT_READY)
        } catch (e: JSONException) {
            Log.d(TAG, "AI response failed: ${e.javaClass.simpleName}")
            throw AiException(AiParseError.FAILED)
        } catch (e: Exception) {
            throw AiException(map(e))
        }

        return draftFromAiJson(json, fallback, System.currentTimeMillis())
    }

    private fun buildRequest(prompt: String, document: AiDocument?): Content {
        val builder = Content.Builder()
        if (document?.kind == AiFileKind.PDF) {
            builder.inlineData(document.bytes, AiDocumentReader.PDF_MIME)
        }
        val body = buildString {
            append(prompt)
            document?.text?.let { extracted ->
                append("\n\nIsi berkas:\n")
                append(extracted.take(MAX_INPUT))
            }
        }
        builder.text(body)
        return builder.build()
    }

    companion object {
        private const val TAG = "AiTaskParser"
        private const val MAX_INPUT = 8000
        // Model yang sama mendukung teks dan PDF di Firebase AI Logic.
        private const val MODEL_NAME = "gemini-3.5-flash-lite"

        /**
         * Pemetaan error AI dipakai bersama oleh pengenalan tugas dan asisten chat.
         * Hanya nama kelas/pesan error umum yang diperiksa; isi prompt tidak pernah dicatat.
         */
        fun map(e: Exception): AiParseError {
            val text = e.message.orEmpty().lowercase()
            val setupHint = listOf(
                "app check", "api key", "not configured", "service disabled",
                "permission", "model not found", "not found", "403", "404"
            ).any { text.contains(it) }
            return when (e) {
                is IOException -> AiParseError.OFFLINE
                is APINotConfiguredException,
                is ServiceDisabledException,
                is InvalidAPIKeyException,
                is PermissionMissingException,
                is InvalidStateException -> AiParseError.SETUP
                is QuotaExceededException -> AiParseError.QUOTA
                is RequestTimeoutException -> AiParseError.OFFLINE
                is FirebaseAIException -> if (setupHint) AiParseError.SETUP else AiParseError.FAILED
                else -> if (setupHint) AiParseError.SETUP else AiParseError.FAILED
            }
        }
    }
}
