package com.gewol.tugasku.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gewol.tugasku.AiChatEngine
import com.gewol.tugasku.AiDocumentReader
import com.gewol.tugasku.AiDraftIssue
import com.gewol.tugasku.AiException
import com.gewol.tugasku.AiFile
import com.gewol.tugasku.AiParseError
import com.gewol.tugasku.AiTaskParser
import com.gewol.tugasku.PRIORITY_MEDIUM
import com.gewol.tugasku.R
import com.gewol.tugasku.Task
import com.gewol.tugasku.TaskDraft
import com.gewol.tugasku.validateAiDraft
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

private data class ChatMessage(
    val id: Long,
    val fromUser: Boolean,
    val text: String,
    val file: AiFile? = null
)

private data class AiSuggestion(
    val labelRes: Int,
    val icon: ImageVector
)

private fun formatAiBytes(value: Long): String = when {
    value < 1024L -> "$value B"
    value < 1024L * 1024L -> "${value / 1024L} KB"
    else -> "${value / (1024L * 1024L)} MB"
}

@Composable
private fun heroBrush(): Brush {
    val gradient = LocalHeroGradient.current
    val accent = gradient.lastOrNull() ?: MaterialTheme.colorScheme.primary
    return Brush.linearGradient(if (gradient.size >= 2) gradient else listOf(accent, accent))
}

/**
 * Asisten AI percakapan untuk tanya-jawab belajar, bantuan soal/ujian, dan perencanaan tugas.
 * Chat hanya disimpan di memori; untuk membuat tugas, AI menyiapkan draf dan pengguna
 * tetap harus mengoreksi lalu menekan Simpan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatScreen(
    initialText: String = "",
    initialFile: AiFile? = null,
    use24Hour: Boolean,
    defaultReminders: List<Int>,
    onSave: (Task) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { AiChatEngine(context.applicationContext) }
    val parser = remember { AiTaskParser(context.applicationContext) }
    val listState = rememberLazyListState()

    var messages by remember {
        mutableStateOf(
            listOf(
                ChatMessage(
                    id = System.nanoTime(),
                    fromUser = false,
                    text = context.getString(R.string.ai_chat_greeting)
                )
            )
        )
    }
    var input by rememberSaveable { mutableStateOf(initialText) }
    var selectedFile by remember { mutableStateOf(initialFile) }
    var busy by remember { mutableStateOf(false) }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    var lastFailedSend by remember { mutableStateOf<ChatMessage?>(null) }
    var lastFailedParse by remember { mutableStateOf<Pair<String, AiFile?>?>(null) }
    var draft by remember { mutableStateOf<TaskDraft?>(null) }

    var title by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("") }
    var lecturer by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var deadlineText by rememberSaveable { mutableStateOf("") }
    var deadline by rememberSaveable { mutableLongStateOf(0L) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val size = runCatching { AiDocumentReader.sizeOf(context, uri) }.getOrDefault(-1L)
            if (size > AiDocumentReader.MAX_BYTES) {
                errorRes = R.string.ai_error_file_size
                lastFailedSend = null
            } else {
                selectedFile = AiFile(
                    uri = uri,
                    name = getFileName(context, uri),
                    mime = context.contentResolver.getType(uri),
                    sizeBytes = size
                )
                errorRes = null
                lastFailedSend = null
            }
        }
    }

    val zone = ZoneId.systemDefault()
    val local = Instant.ofEpochMilli(
        if (deadline > 0L) deadline else System.currentTimeMillis() + 86_400_000L
    ).atZone(zone).toLocalDateTime()

    LaunchedEffect(messages.size, busy) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    fun errorOf(error: AiParseError): Int = when (error) {
        AiParseError.EMPTY -> R.string.ai_error_empty
        AiParseError.OFFLINE -> R.string.ai_error_offline
        AiParseError.NOT_READY -> R.string.ai_error_not_ready
        AiParseError.SETUP -> R.string.ai_error_setup
        AiParseError.QUOTA -> R.string.ai_error_quota
        AiParseError.FILE_TYPE -> R.string.ai_error_file_type
        AiParseError.FILE_SIZE -> R.string.ai_error_file_size
        AiParseError.FILE_READ -> R.string.ai_error_file_read
        AiParseError.FAILED -> R.string.ai_error_failed
    }

    fun validationOf(issue: AiDraftIssue): Int = when (issue) {
        AiDraftIssue.TITLE_REQUIRED -> R.string.ai_validation_title_required
        AiDraftIssue.TITLE_TOO_LONG -> R.string.ai_validation_title_long
        AiDraftIssue.NOTE_TOO_LONG -> R.string.ai_validation_note_long
        AiDraftIssue.DEADLINE_PAST -> R.string.ai_validation_deadline_past
    }

    fun performSend(message: ChatMessage) {
        errorRes = null
        busy = true
        scope.launch {
            try {
                val reply = engine.send(message.text, message.file)
                messages = messages + ChatMessage(
                    id = System.nanoTime(),
                    fromUser = false,
                    text = reply
                )
                lastFailedSend = null
            } catch (e: AiException) {
                errorRes = errorOf(e.error)
                lastFailedSend = message
            } catch (e: Exception) {
                errorRes = errorOf(AiTaskParser.map(e))
                lastFailedSend = message
            } finally {
                busy = false
            }
        }
    }

    fun send() {
        val text = input.trim()
        if (text.isEmpty() && selectedFile == null) {
            errorRes = R.string.ai_error_empty
            return
        }
        if (text.length > AiChatEngine.MAX_INPUT) {
            errorRes = R.string.ai_error_input_limit
            return
        }
        val userMessage = ChatMessage(
            id = System.nanoTime(),
            fromUser = true,
            text = text,
            file = selectedFile
        )
        messages = messages + userMessage
        input = ""
        selectedFile = null
        lastFailedSend = null
        lastFailedParse = null
        performSend(userMessage)
    }

    fun retrySend() {
        val message = lastFailedSend ?: return
        if (busy) return
        performSend(message)
    }

    fun performParse(source: String, file: AiFile?) {
        errorRes = null
        busy = true
        scope.launch {
            try {
                val result = parser.parse(source, file)
                title = result.title
                subject = result.subject
                lecturer = result.lecturer
                note = result.note
                deadlineText = result.deadlineText
                deadline = result.deadline
                draft = result
                lastFailedParse = null
            } catch (e: AiException) {
                errorRes = errorOf(e.error)
                lastFailedParse = source to file
            } catch (e: Exception) {
                errorRes = errorOf(AiTaskParser.map(e))
                lastFailedParse = source to file
            } finally {
                busy = false
            }
        }
    }

    fun makeTask() {
        val source = messages.filter { it.fromUser && it.text.isNotBlank() }
            .takeLast(6)
            .joinToString("\n") { it.text }
        val file = messages.lastOrNull { it.file != null }?.file
        if (source.isBlank() && file == null) {
            errorRes = R.string.ai_error_empty
            return
        }
        lastFailedParse = source to file
        performParse(source, file)
    }

    fun retryParse() {
        val pending = lastFailedParse ?: return
        if (busy) return
        performParse(pending.first, pending.second)
    }

    fun copyReply(text: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        if (clipboard == null) {
            errorRes = R.string.ai_error_failed
            return
        }
        clipboard.setPrimaryClip(ClipData.newPlainText("TugasKu AI", text))
        Toast.makeText(context, R.string.ai_quick_copy_done, Toast.LENGTH_SHORT).show()
    }

    fun saveReplyAsTask(text: String) {
        if (busy || text.isBlank()) return
        lastFailedParse = text to null
        performParse(text, null)
    }

    fun saveReplyAsNote(text: String) {
        if (busy || text.isBlank()) return
        val clean = text.trim()
        val firstLine = clean.lineSequence().first { it.isNotBlank() }.trim()
        val prefix = context.getString(R.string.ai_quick_note_title)
        val noteTitle = if (firstLine.isBlank()) prefix else "$prefix: ${firstLine.take(70)}"
        title = noteTitle.take(120)
        subject = ""
        lecturer = ""
        note = clean.take(2000)
        deadlineText = ""
        deadline = System.currentTimeMillis() + 86_400_000L
        draft = TaskDraft(title, subject, lecturer, note, deadlineText, deadline)
        errorRes = null
        lastFailedParse = null
    }

    fun improveReply(message: ChatMessage) {
        if (busy) return
        val question = messages.takeWhile { it.id != message.id }
            .lastOrNull { it.fromUser }?.text.orEmpty()
        val prompt = if (question.isNotBlank()) {
            context.getString(R.string.ai_quick_improve_with, question.take(300))
        } else {
            context.getString(R.string.ai_quick_improve)
        }
        val followUp = ChatMessage(
            id = System.nanoTime(),
            fromUser = true,
            text = prompt
        )
        messages = messages + followUp
        lastFailedSend = null
        lastFailedParse = null
        performSend(followUp)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    val accent = LocalHeroGradient.current.lastOrNull()
                        ?: MaterialTheme.colorScheme.primary
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(heroBrush()),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = readableOn(accent),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            stringResource(R.string.ai_chat_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    if (draft == null) {
                        SoftButton(
                            onClick = {
                                engine.reset()
                                messages = listOf(
                                    ChatMessage(
                                        id = System.nanoTime(),
                                        fromUser = false,
                                        text = context.getString(R.string.ai_chat_greeting)
                                    )
                                )
                                input = ""
                                selectedFile = null
                                errorRes = null
                                lastFailedSend = null
                                lastFailedParse = null
                            },
                            enabled = !busy,
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Icon(
                                Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.ai_chat_new),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                },
                colors = glassTopBarColors()
            )
        }
    ) { padding ->
        if (draft == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .padding(bottom = 78.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(messages, key = { it.id }) { message ->
                        ChatBubble(
                            message = message,
                            enabled = !busy,
                            onCopy = { copyReply(message.text) },
                            onSaveTask = { saveReplyAsTask(message.text) },
                            onSaveNote = { saveReplyAsNote(message.text) },
                            onImprove = { improveReply(message) }
                        )
                    }
                    if (busy) {
                        item { TypingIndicator() }
                    }
                }

                if (messages.size == 1) {
                    val accent = LocalHeroGradient.current.lastOrNull()
                        ?: MaterialTheme.colorScheme.primary
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = accent
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.ai_chat_placeholder),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(
                                listOf(
                                    AiSuggestion(R.string.ai_chat_suggest_answer, Icons.Outlined.AutoAwesome),
                                    AiSuggestion(R.string.ai_chat_suggest_explain, Icons.AutoMirrored.Outlined.MenuBook),
                                    AiSuggestion(R.string.ai_chat_suggest_quiz, Icons.Outlined.AutoAwesome),
                                    AiSuggestion(R.string.ai_chat_suggest_plan, Icons.Outlined.CalendarMonth),
                                    AiSuggestion(R.string.ai_chat_suggest_task, Icons.Outlined.Add),
                                    AiSuggestion(R.string.ai_chat_suggest_deadline, Icons.Outlined.Schedule)
                                )
                            ) { suggestion ->
                                SuggestionCard(
                                    label = stringResource(suggestion.labelRes),
                                    icon = suggestion.icon,
                                    enabled = !busy,
                                    onClick = { input = context.getString(suggestion.labelRes) }
                                )
                            }
                        }
                    }
                }

                selectedFile?.let { file ->
                    GlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                        shadow = 6.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                        ) {
                            FileTypeBadge(extension = file.name.substringAfterLast('.', ""))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.ai_file_selected, file.name),
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2
                                )
                                Text(
                                    stringResource(
                                        R.string.ai_file_size_label,
                                        if (file.sizeBytes >= 0L) {
                                            formatAiBytes(file.sizeBytes)
                                        } else {
                                            stringResource(R.string.ai_size_unknown)
                                        }
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            IconButton(onClick = { selectedFile = null }) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.ai_file_remove)
                                )
                            }
                        }
                    }
                }

                errorRes?.let { error ->
                    GlassSurface(
                        shape = RoundedCornerShape(14.dp),
                        alpha = 0.85f,
                        shadow = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(error),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            if (lastFailedSend != null) {
                                TextButton(onClick = { retrySend() }, enabled = !busy) {
                                    Text(stringResource(R.string.ai_retry))
                                }
                            } else if (lastFailedParse != null) {
                                TextButton(onClick = { retryParse() }, enabled = !busy) {
                                    Text(stringResource(R.string.ai_retry))
                                }
                            }
                        }
                    }
                }

                val accent = LocalHeroGradient.current.lastOrNull()
                    ?: MaterialTheme.colorScheme.primary
                GlassSurface(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                    shadow = 12.dp
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = {
                                input = it
                                lastFailedSend = null
                            },
                            placeholder = {
                                Text(
                                    stringResource(R.string.ai_chat_placeholder),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            minLines = 2,
                            maxLines = 5,
                            isError = input.length > AiChatEngine.MAX_INPUT,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.35f),
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.2f),
                                focusedBorderColor = accent,
                                unfocusedBorderColor = Color.Transparent,
                                disabledBorderColor = Color.Transparent,
                                errorBorderColor = MaterialTheme.colorScheme.error,
                                focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SoftButton(
                                onClick = { filePicker.launch(AiDocumentReader.pickerMimeTypes) },
                                enabled = !busy
                            ) {
                                Icon(
                                    Icons.Outlined.AttachFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.ai_file_pick),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Text(
                                stringResource(
                                    R.string.ai_input_counter,
                                    input.length,
                                    AiChatEngine.MAX_INPUT
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (input.length > AiChatEngine.MAX_INPUT) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f),
                                maxLines = 1
                            )
                            Button(
                                onClick = { send() },
                                enabled = !busy &&
                                    input.length <= AiChatEngine.MAX_INPUT &&
                                    (input.isNotBlank() || selectedFile != null),
                                shape = CircleShape,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = readableOn(accent)
                                )
                            ) {
                                if (busy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.dp,
                                        color = readableOn(accent),
                                        trackColor = readableOn(accent).copy(alpha = 0.2f)
                                    )
                                } else {
                                    Icon(
                                        Icons.Outlined.AutoAwesome,
                                        contentDescription = stringResource(R.string.ai_chat_send)
                                    )
                                }
                            }
                        }
                    }
                }

                GlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    alpha = 0.92f,
                    shadow = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !busy && messages.any { it.fromUser }) { makeTask() }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.ai_chat_make_task),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                stringResource(R.string.ai_result_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    stringResource(R.string.ai_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        } else {
            val validation = validateAiDraft(title, note, deadline, System.currentTimeMillis())
            val accent = LocalHeroGradient.current.lastOrNull()
                ?: MaterialTheme.colorScheme.primary
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(16.dp)
                    .padding(bottom = 78.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth(),
                    shadow = 10.dp
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(heroBrush()),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = readableOn(accent),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.ai_result),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                stringResource(R.string.ai_result_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                GlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                    alpha = 0.9f,
                    shadow = 6.dp
                ) {
                    Column(
                        Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DraftField(R.string.ai_title_field, title, { title = it })
                        DraftField(R.string.ai_subject_field, subject, { subject = it })
                        DraftField(R.string.ai_lecturer_field, lecturer, { lecturer = it })
                        DraftField(R.string.ai_note_field, note, { note = it }, minLines = 3)
                    }
                }

                GlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                    alpha = 0.9f,
                    shadow = 6.dp
                ) {
                    Column(
                        Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            stringResource(R.string.ai_deadline_field),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SoftButton(
                                onClick = { showDate = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (deadline == 0L) {
                                        stringResource(R.string.ai_deadline_unset)
                                    } else {
                                        formatDate(deadline)
                                    },
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            SoftButton(
                                onClick = { showTime = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (deadline == 0L) {
                                        stringResource(R.string.ai_deadline_unset)
                                    } else {
                                        formatTime(deadline, use24Hour)
                                    },
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        Text(
                            if (deadlineText.isNotBlank()) {
                                stringResource(R.string.ai_deadline_hint, deadlineText)
                            } else {
                                stringResource(R.string.ai_deadline_unknown)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!validation.valid) {
                    GlassSurface(
                        shape = RoundedCornerShape(14.dp),
                        alpha = 0.8f,
                        shadow = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            validation.issues.forEach { issue ->
                                Text(
                                    stringResource(validationOf(issue)),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        onSave(
                            Task(
                                id = System.currentTimeMillis(),
                                title = title.trim(),
                                note = note.trim(),
                                subject = subject.trim(),
                                lecturer = lecturer.trim(),
                                deadline = deadline,
                                reminders = defaultReminders,
                                priority = PRIORITY_MEDIUM
                            )
                        )
                    },
                    enabled = validation.valid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = readableOn(accent)
                    )
                ) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ai_save))
                }

                SoftButton(
                    onClick = { draft = null },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.back))
                }

                Text(
                    stringResource(R.string.ai_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }

    if (showDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = local.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { picked ->
                        val pickedDate = Instant.ofEpochMilli(picked).atZone(ZoneOffset.UTC).toLocalDate()
                        deadline = LocalDateTime.of(pickedDate, local.toLocalTime())
                            .atZone(zone).toInstant().toEpochMilli()
                    }
                    showDate = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDate = false }) { Text(stringResource(R.string.cancel)) }
            }
        ) { DatePicker(state = state) }
    }

    if (showTime) {
        val state = rememberTimePickerState(
            initialHour = local.hour,
            initialMinute = local.minute,
            is24Hour = use24Hour
        )
        AlertDialog(
            onDismissRequest = { showTime = false },
            confirmButton = {
                TextButton(onClick = {
                    deadline = LocalDateTime.of(local.toLocalDate(), LocalTime.of(state.hour, state.minute))
                        .atZone(zone).toInstant().toEpochMilli()
                    showTime = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showTime = false }) { Text(stringResource(R.string.cancel)) }
            },
            text = { TimePicker(state = state) }
        )
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    enabled: Boolean = true,
    onCopy: () -> Unit = {},
    onSaveTask: () -> Unit = {},
    onSaveNote: () -> Unit = {},
    onImprove: () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    val isUser = message.fromUser
    val shape = if (isUser) {
        RoundedCornerShape(20.dp, 20.dp, 4.dp, 20.dp)
    } else {
        RoundedCornerShape(20.dp, 20.dp, 20.dp, 4.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (!isUser) {
            Row(
                modifier = Modifier.padding(start = 4.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(heroBrush()),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = readableOn(accent),
                        modifier = Modifier.size(13.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.ai_chat_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant
                )
            }
        }

        GlassSurface(
            shape = shape,
            modifier = Modifier.fillMaxWidth(0.9f),
            alpha = if (isUser) 1f else 0.94f,
            shadow = 8.dp
        ) {
            if (isUser) {
                Box(Modifier.background(heroBrush())) {
                    Column(Modifier.padding(14.dp)) {
                        if (message.file != null) {
                            MessageFileChip(message.file.name, onAccent = true)
                            Spacer(Modifier.height(8.dp))
                        }
                        Text(
                            message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = readableOn(accent)
                        )
                    }
                }
            } else {
                Column(Modifier.padding(14.dp)) {
                    if (message.file != null) {
                        MessageFileChip(message.file.name, onAccent = false)
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(
                        message.text,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        if (!isUser && message.text.isNotBlank()) {
            Row(
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AiQuickAction(
                    icon = Icons.Outlined.ContentCopy,
                    label = stringResource(R.string.ai_quick_copy),
                    enabled = enabled,
                    onClick = onCopy
                )
                AiQuickAction(
                    icon = Icons.Outlined.Add,
                    label = stringResource(R.string.ai_quick_task),
                    enabled = enabled,
                    onClick = onSaveTask
                )
                AiQuickAction(
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    label = stringResource(R.string.ai_quick_note),
                    enabled = enabled,
                    onClick = onSaveNote
                )
                AiQuickAction(
                    icon = Icons.Outlined.Refresh,
                    label = stringResource(R.string.ai_quick_improve),
                    enabled = enabled,
                    onClick = onImprove
                )
            }
        }
    }
}

@Composable
private fun AiQuickAction(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val accent = LocalHeroGradient.current.lastOrNull()
        ?: MaterialTheme.colorScheme.primary
    TextButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
        modifier = Modifier.heightIn(min = 32.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
    }
}

@Composable
private fun MessageFileChip(name: String, onAccent: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    Surface(
        shape = RoundedCornerShape(50),
        color = if (onAccent) {
            Color.White.copy(alpha = 0.18f)
        } else {
            accent.copy(alpha = 0.10f)
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Outlined.AttachFile,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = if (onAccent) Color.White else accent
            )
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.ai_file_selected, name),
                style = MaterialTheme.typography.labelSmall,
                color = if (onAccent) Color.White else accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TypingIndicator() {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    val transition = rememberInfiniteTransition(label = "aiTyping")
    Row(
        modifier = Modifier.padding(start = 30.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassSurface(
            shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
            alpha = 0.94f,
            shadow = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    stringResource(R.string.ai_chat_thinking),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant
                )
                repeat(3) { index ->
                    val alpha by transition.animateFloat(
                        initialValue = 0.3f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(650, delayMillis = index * 130),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "dot$index"
                    )
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = alpha))
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestionCard(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    GlassSurface(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .widthIn(min = 164.dp)
            .clickable(enabled = enabled, onClick = onClick),
        alpha = 0.9f,
        shadow = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DraftField(
    labelRes: Int,
    value: String,
    onValueChange: (String) -> Unit,
    minLines: Int = 1
) {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(labelRes)) },
        modifier = Modifier.fillMaxWidth(),
        minLines = minLines,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = scheme.surfaceContainerLow.copy(alpha = 0.55f),
            unfocusedContainerColor = scheme.surfaceContainerLow.copy(alpha = 0.32f),
            focusedBorderColor = accent,
            unfocusedBorderColor = glassBorderColor(),
            focusedLabelColor = accent,
            cursorColor = accent
        )
    )
}
