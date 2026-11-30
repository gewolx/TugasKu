package com.gewol.tugasku

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content

/**
 * Asisten percakapan TugasKu. Riwayat chat hanya disimpan di memori selama
 * halaman terbuka, dan setiap pesan dikirim ke Gemini lewat Firebase AI Logic.
 * Isi pesan/berkas tidak pernah ditulis ke log atau disimpan aplikasi.
 */
class AiChatEngine(private val context: Context) {

    private val app = context.applicationContext
    private var chat: Chat? = null

    private fun model(): GenerativeModel {
        FirebaseAuthManager.ensureInitialized(app)
        return Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = content { text(SYSTEM_INSTRUCTION) }
        )
    }

    suspend fun send(text: String, file: AiFile? = null): String {
        val clean = text.trim()
        if (clean.isEmpty() && file == null) throw AiException(AiParseError.EMPTY)

        val document = file?.let { AiDocumentReader.read(app, it) }
        val request = Content.Builder().apply {
            if (document?.kind == AiFileKind.PDF) {
                inlineData(document.bytes, AiDocumentReader.PDF_MIME)
            }
            text(
                buildString {
                    append(clean.take(MAX_INPUT))
                    document?.text?.takeIf { it.isNotBlank() }?.let { extracted ->
                        append("\n\nAttached file content:\n")
                        append(extracted.take(MAX_INPUT))
                    }
                    if (file != null && document?.text.isNullOrBlank() && clean.isEmpty()) {
                        append("\nAttached file: ").append(file.name)
                    }
                }
            )
        }.build()

        val session = chat ?: model().startChat().also { chat = it }
        val response = session.sendMessage(request)
        return response.text?.trim().takeUnless { it.isNullOrEmpty() }
            ?: throw AiException(AiParseError.FAILED)
    }

    fun reset() {
        chat = null
    }

    companion object {
        const val MAX_INPUT = 8000
        private const val MODEL_NAME = "gemini-3.5-flash-lite"

        private val SYSTEM_INSTRUCTION = """
            You are the TugasKu assistant, a friendly study helper inside a task manager app.
            Reply in the same language the user uses. Be concise, practical, and kind, but
            thorough enough to actually solve the question. Use short paragraphs and numbered
            steps instead of long blocks of text.

            You can help with:
            - answering study questions and exam practice: give the direct answer first, then
              explain the reasoning step by step, define key terms, and show how to check the result;
              for multiple choice, start with the chosen option (for example "Jawaban: B");
            - explaining a topic, summarizing notes, giving examples, and making practice quizzes;
              include the answer key at the end unless the user asks to hide it;
            - planning study schedules, breaking assignments into steps, summarizing deadlines,
              and turning notes into task details;
            - solving everyday study problems the user describes.

            Rules:
            - For an exam or homework question, answer directly when the question is clear.
              Teach the method too, so the user understands, not just the final answer.
              If the question is incomplete or ambiguous, ask one short clarifying question first.
            - Never invent dates, names, facts, formulas, sources, or data that are not present
              in the user's message. If you are unsure, say so plainly and explain the limits.
            - Never claim that a task has been saved. Saving always requires the user to tap Simpan.
            - If the user asks for a task, provide a clear title, subject, details, and deadline text.
            - Do not ask for passwords, tokens, or sensitive personal data.
        """.trimIndent()
    }
}
