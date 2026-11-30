package com.gewol.tugasku.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalContext
import com.gewol.tugasku.isLinkAttachment
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import com.gewol.tugasku.TRASH_DAYS
import com.gewol.tugasku.DoneUndo
import com.gewol.tugasku.R
import com.gewol.tugasku.PRIORITY_MEDIUM
import com.gewol.tugasku.Task
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private fun brighten(color: Color, amount: Float): Color = Color(
    red = color.red + (1f - color.red) * amount,
    green = color.green + (1f - color.green) * amount,
    blue = color.blue + (1f - color.blue) * amount,
    alpha = color.alpha
)

@Composable
private fun TypewriterGreeting(text: String, style: androidx.compose.ui.text.TextStyle) {
    var visible by remember(text) { mutableIntStateOf(0) }
    LaunchedEffect(text) {
        visible = 0
        for (i in text.indices) {
            delay(32)
            visible = i + 1
        }
    }
    Text(
        text = text.take(visible.coerceIn(0, text.length)),
        style = style,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskListScreen(
    tasks: List<Task>,
    use24Hour: Boolean,
    now: Long,
    accountName: String = "",
    profilePhotoPath: String? = null,
    googlePhotoUrl: String? = null,
    onOpenCalendar: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenTrash: () -> Unit,
    unreadNotifCount: Int,
    onOpenNotifications: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Task) -> Unit,
    onToggleDone: (Long) -> DoneUndo?,
    onUndoDone: (DoneUndo) -> Unit,
    onDelete: (Long) -> Unit,
    onArchive: (Long) -> Unit,
    onRestore: (Task) -> Unit,
    onUpdateTask: (Task) -> Unit,
    subjectColors: Map<String, Int>,
    sortByPriority: Boolean,
    onSortByPriority: (Boolean) -> Unit
) {
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var grouped by rememberSaveable { mutableStateOf(false) }
    var tagFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var searchFocused by remember { mutableStateOf(false) }
    var viewMenu by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var toDelete by remember { mutableStateOf<Task?>(null) }
    var taskToShare by remember { mutableStateOf<Task?>(null) }

    val active = tasks.filter { !it.done }
    val overdue = active.filter { it.deadline < now }
    val soon = active.filter { it.deadline >= now && it.deadline - now < 24 * 60 * 60_000L }

    // Sapaan mengikuti jam perangkat dan bahasa UI yang aktif.
    val hourNow = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).hour
    val greetingRes = when (hourNow) {
        in 5..10 -> R.string.home_greeting_morning
        in 11..14 -> R.string.home_greeting_afternoon
        in 15..17 -> R.string.home_greeting_evening
        else -> R.string.home_greeting_night
    }
    val greetingBase = stringResource(greetingRes)
    val firstName = accountName.trim().substringBefore(' ')
    val greetingText = if (firstName.isBlank()) {
        greetingBase
    } else "$greetingBase, $firstName"

    val allTags = tasks.flatMap { it.tags }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() }
    val activeTag = tagFilter?.takeIf { f -> allTags.any { it.equals(f, ignoreCase = true) } }

    val shown = when (filter) {
        0 -> active
        1 -> overdue
        2 -> tasks.filter { it.done }
        4 -> soon
        else -> tasks
    }.filter { t ->
        activeTag == null || t.tags.any { it.equals(activeTag, ignoreCase = true) }
    }.filter { t ->
        query.isBlank() || (listOf(t.title, t.subject, t.lecturer, t.note) + t.tags + t.members)
            .any { it.contains(query.trim(), ignoreCase = true) }
    }.sortedWith(
        if (sortByPriority) {
            compareBy<Task> { it.done }.thenByDescending { it.priority }.thenBy { it.deadline }
        } else {
            compareBy<Task> { it.done }.thenBy { it.deadline }
        }
    )

    val context = LocalContext.current
    val trashMessage = stringResource(R.string.snackbar_trash)
    val doneMessage = stringResource(R.string.snackbar_done)
    val archivedMessage = stringResource(R.string.snackbar_archived)
    val undoLabel = stringResource(R.string.undo)

    val deleteWithUndo: (Task) -> Unit = { task ->
        onDelete(task.id)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar(
                message = trashMessage,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Long
            )
            if (r == SnackbarResult.ActionPerformed) onRestore(task)
        }
    }

    val completeWithUndo: (Task) -> Unit = { task ->
        val undo = onToggleDone(task.id)
        if (undo != null) {
            scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val r = snackbar.showSnackbar(
                    message = doneMessage,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Long
                )
                if (r == SnackbarResult.ActionPerformed) onUndoDone(undo)
            }
        }
    }

    val archiveWithUndo: (Task) -> Unit = { task ->
        onArchive(task.id)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar(
                message = archivedMessage,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Long
            )
            if (r == SnackbarResult.ActionPerformed) onRestore(task.copy(archived = false))
        }
    }

    val renderCard: @Composable (Task) -> Unit = { task ->
        SwipeableTask(
            task = task,
            onDone = { completeWithUndo(task) },
            onDeleteSwiped = { deleteWithUndo(task) }
        ) {
            TaskCard(
                task = task,
                now = now,
                use24Hour = use24Hour,
                onToggle = { completeWithUndo(task) },
                onEdit = { onEdit(task) },
                onShare = { taskToShare = task },
                onArchive = { archiveWithUndo(task) },
                onDelete = { toDelete = task },
                subjectColors = subjectColors
            )
        }
    }

    val scheme = MaterialTheme.colorScheme
    val scrimColor = scheme.surface.copy(alpha = 0.94f)
    val glowColor = brighten(
        LocalHeroGradient.current.lastOrNull() ?: scheme.primary,
        0.35f
    ).copy(alpha = 0.40f)
    val fabSpot = softShadowColors().second
    val fabAccent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary

    Scaffold(
        containerColor = scheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                modifier = Modifier
                    .padding(bottom = 78.dp)
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(50),
                        ambientColor = glowColor,
                        spotColor = fabSpot
                    ),
                shape = RoundedCornerShape(50),
                containerColor = fabAccent,
                contentColor = readableOn(fabAccent),
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.new_task), fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .bottomEdgeFade(scrimColor),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 10.dp,
                bottom = padding.calculateBottomPadding() + 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val avatarAccent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(
                                    10.dp,
                                    CircleShape,
                                    ambientColor = avatarAccent.copy(alpha = 0.30f),
                                    spotColor = avatarAccent.copy(alpha = 0.45f)
                                )
                                .clip(CircleShape)
                                .background(Brush.linearGradient(LocalHeroGradient.current))
                                .border(2.dp, avatarAccent.copy(alpha = 0.90f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (profilePhotoPath != null || !googlePhotoUrl.isNullOrBlank()) {
                                ProfileAvatarImage(
                                    path = profilePhotoPath,
                                    url = googlePhotoUrl,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    Icons.Outlined.Person,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column {
                            AppTitle(
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            TypewriterGreeting(
                                text = greetingText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                    GlassSurface(
                        shape = RoundedCornerShape(50),
                        alpha = 0.80f,
                        shadow = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HeaderButton(
                                Icons.Outlined.Notifications,
                                stringResource(R.string.nh_title),
                                onOpenNotifications,
                                badgeCount = unreadNotifCount
                            )
                        }
                    }
                }
            }

            item {
                val heroStart = LocalHeroGradient.current.getOrElse(0) { scheme.primary }
                val heroEnd = lerp(heroStart, LocalHeroGradient.current.getOrElse(1) { heroStart }, 0.35f)
                val heroColors = listOf(heroStart, heroEnd)
                val heroShape = RoundedCornerShape(24.dp)
                val (ambient, spot) = softShadowColors()
                val nearestDeadline = active.minOfOrNull { it.deadline }
                val nextTask = active.minByOrNull { it.deadline }
                val accentText = brighten(heroEnd, 0.72f)

                // Progres tugas dengan tenggat 7 hari ke depan (termasuk hari ini).
                val today = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate()
                val windowStart = today.atStartOfDay(ZoneId.systemDefault())
                    .toInstant().toEpochMilli()
                val windowEnd = today.plusDays(7).atStartOfDay(ZoneId.systemDefault())
                    .toInstant().toEpochMilli()
                val windowTasks = tasks.filter { it.deadline in windowStart until windowEnd }
                val progressTotal = windowTasks.size
                val progressDone = windowTasks.count { it.done }
                val progress = if (progressTotal == 0) 0f else progressDone / progressTotal.toFloat()
                val progressAnim by animateFloatAsState(
                    targetValue = progress,
                    animationSpec = tween(600),
                    label = "hero_progress"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 10.dp,
                            shape = heroShape,
                            ambientColor = ambient,
                            spotColor = spot
                        )
                        .clip(heroShape)
                        .background(Brush.linearGradient(heroColors))
                        .drawBehind {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.07f),
                                radius = size.width * 0.42f,
                                center = Offset(size.width * 0.92f, -size.height * 0.05f)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.04f),
                                radius = size.width * 0.30f,
                                center = Offset(size.width * 0.06f, size.height * 1.10f)
                            )
                        }
                        .border(1.dp, Color.White.copy(alpha = 0.24f), heroShape)
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val countLabel = context.resources.getQuantityString(
                                    R.plurals.active_tasks_count, active.size, active.size
                                )
                                val numberText = active.size.toString()
                                val numberAt = countLabel.indexOf(numberText)
                                val trailingLabel = if (numberAt >= 0) {
                                    countLabel.substring(numberAt + numberText.length)
                                        .trim()
                                        .replaceFirstChar { c ->
                                            if (c.isLowerCase()) c.titlecase() else c.toString()
                                        }
                                } else countLabel
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = numberText,
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontSize = 34.sp,
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = 36.sp
                                        ),
                                        color = accentText,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = trailingLabel,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 22.sp
                                        ),
                                        color = Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                if (nextTask != null) {
                                    Text(
                                        text = stringResource(R.string.hero_next_task) +
                                            ": " + nextTask.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (nearestDeadline != null) {
                                Surface(
                                    modifier = Modifier.widthIn(max = 190.dp),
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.Schedule,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = accentText
                                        )
                                        Text(
                                            relativeLabel(context, nearestDeadline, now),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Informasi progres: satu baris teks + bar tipis, tanpa kartu tambahan.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.hero_progress_title),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 1
                            )
                            Text(
                                stringResource(
                                    R.string.hero_progress_count,
                                    progressDone,
                                    progressTotal
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = accentText,
                                maxLines = 1
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressAnim },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = accentText,
                            trackColor = Color.White.copy(alpha = 0.22f)
                        )

                        // Kotak ringkas: jumlah cepat sekaligus jadi pintasan filter.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickStatBox(
                                icon = Icons.Outlined.HourglassTop,
                                label = stringResource(R.string.stat_urgent),
                                count = soon.size,
                                tint = Color(0xFFFFD08A),
                                accent = accentText,
                                selected = filter == 4,
                                modifier = Modifier.weight(1f),
                                onClick = { filter = if (filter == 4) 0 else 4 }
                            )
                            QuickStatBox(
                                icon = Icons.Outlined.WarningAmber,
                                label = stringResource(R.string.stat_overdue),
                                count = overdue.size,
                                tint = Color(0xFFFFAFA8),
                                accent = accentText,
                                selected = filter == 1,
                                modifier = Modifier.weight(1f),
                                onClick = { filter = if (filter == 1) 0 else 1 }
                            )
                            QuickStatBox(
                                icon = Icons.Outlined.CheckCircle,
                                label = stringResource(R.string.stat_done),
                                count = tasks.count { it.done },
                                tint = Color(0xFFB7F5D0),
                                accent = accentText,
                                selected = filter == 2,
                                modifier = Modifier.weight(1f),
                                onClick = { filter = if (filter == 2) 0 else 2 }
                            )
                        }
                    }
                }
            }

            item {
                val (ambient, spot) = softShadowColors()
                val searchShape = RoundedCornerShape(50)
                val borderColor = if (searchFocused) scheme.primary.copy(alpha = 0.45f) else glassBorderColor()
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            stringResource(R.string.search_hint),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = null,
                            tint = if (searchFocused) scheme.primary else scheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = if (query.isNotEmpty()) ({
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.clear))
                        }
                    }) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { searchFocused = it.isFocused }
                        .shadow(
                            elevation = if (searchFocused) 10.dp else 4.dp,
                            shape = searchShape,
                            ambientColor = if (searchFocused) glowColor else ambient,
                            spotColor = spot
                        )
                        .border(1.dp, borderColor, searchShape),
                    shape = searchShape,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = glassSurfaceColor(0.92f),
                        unfocusedContainerColor = glassSurfaceColor(0.86f),
                        disabledContainerColor = glassSurfaceColor(0.86f),
                        errorContainerColor = glassSurfaceColor(0.86f),
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        errorIndicatorColor = Color.Transparent
                    )
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Saat filter statistik aktif, pill "Aktif" digantikan pill filter
                        // tersebut supaya jumlah pill tetap lima dan tidak turun baris.
                        FilterPill(
                            label = stringResource(
                                when (filter) {
                                    1 -> R.string.stat_overdue
                                    2 -> R.string.stat_done
                                    4 -> R.string.stat_urgent
                                    else -> R.string.filter_active
                                }
                            ),
                            icon = if (filter !in listOf(1, 2, 4)) {
                                Icons.AutoMirrored.Outlined.Assignment
                            } else Icons.Outlined.Close,
                            selected = true,
                            onClick = { filter = 0 },
                            dense = true
                        )
                        FilterPill(
                            label = stringResource(R.string.filter_all),
                            icon = Icons.Outlined.DoneAll,
                            selected = filter == 3,
                            onClick = { filter = 3 },
                            dense = true
                        )
                        Box {
                            FilterPill(
                                label = stringResource(R.string.view_options),
                                icon = Icons.Outlined.Tune,
                                selected = grouped || sortByPriority,
                                onClick = { viewMenu = true },
                                dense = true
                            )
                            val menuAccent = selectedAccent()
                            DropdownMenu(
                                expanded = viewMenu,
                                onDismissRequest = { viewMenu = false },
                                modifier = Modifier.widthIn(min = 240.dp),
                                offset = DpOffset(0.dp, 8.dp),
                                properties = PopupProperties(
                                    focusable = true,
                                    clippingEnabled = false
                                )
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(R.string.chip_by_subject),
                                            color = if (grouped) menuAccent else scheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.AutoMirrored.Outlined.MenuBook,
                                            contentDescription = null,
                                            tint = if (grouped) menuAccent else scheme.onSurfaceVariant
                                        )
                                    },
                                    trailingIcon = {
                                        if (grouped) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = menuAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    onClick = {
                                        grouped = !grouped
                                        viewMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(R.string.sort_by_deadline),
                                            color = if (!sortByPriority) menuAccent else scheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.Schedule,
                                            contentDescription = null,
                                            tint = if (!sortByPriority) menuAccent else scheme.onSurfaceVariant
                                        )
                                    },
                                    trailingIcon = {
                                        if (!sortByPriority) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = menuAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    onClick = {
                                        onSortByPriority(false)
                                        viewMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(R.string.sort_by_priority),
                                            color = if (sortByPriority) menuAccent else scheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.Flag,
                                            contentDescription = null,
                                            tint = if (sortByPriority) menuAccent else scheme.onSurfaceVariant
                                        )
                                    },
                                    trailingIcon = {
                                        if (sortByPriority) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = menuAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    onClick = {
                                        onSortByPriority(true)
                                        viewMenu = false
                                    }
                                )
                            }
                        }
                        FilterPill(
                            label = stringResource(R.string.nav_archive),
                            icon = Icons.Outlined.Archive,
                            selected = false,
                            onClick = onOpenArchive,
                            dense = true
                        )
                        FilterPill(
                            label = stringResource(R.string.trash_title),
                            icon = Icons.Outlined.Delete,
                            selected = false,
                            onClick = onOpenTrash,
                            dense = true
                        )
                    }
                    if (allTags.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(allTags, key = { it.lowercase() }) { tag ->
                                FilterPill(
                                    label = "#$tag",
                                    selected = activeTag.equals(tag, ignoreCase = true),
                                    onClick = {
                                        tagFilter = if (activeTag.equals(tag, ignoreCase = true)) null else tag
                                    },
                                    compact = true
                                )
                            }
                        }
                    }
                }
            }

            if (shown.isEmpty()) {
                item { EmptyState(filter = filter, noTasksAtAll = tasks.isEmpty(), onAdd = onAdd) }
            } else if (grouped) {
                val groups = shown
                    .groupBy { it.subject }
                    .toSortedMap(compareBy<String> { it.isEmpty() }.thenBy { it.lowercase() })
                groups.forEach { (subject, list) ->
                    item(key = "header_$subject") {
                        GroupHeader(
                            title = subject.ifEmpty { stringResource(R.string.no_subject) },
                            count = list.size,
                            color = if (subject.isEmpty()) scheme.onSurfaceVariant else subjectColor(subject, subjectColors)
                        )
                    }
                    items(list, key = { it.id }) { task -> renderCard(task) }
                }
            } else {
                items(shown, key = { it.id }) { task -> renderCard(task) }
            }
        }
    }

    toDelete?.let { task ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.dialog_trash_title)) },
            text = { Text(stringResource(R.string.dialog_trash_text, task.title, TRASH_DAYS)) },
            confirmButton = {
                TextButton(onClick = {
                    deleteWithUndo(task)
                    toDelete = null
                }) {
                    Text(stringResource(R.string.delete), color = scheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    taskToShare?.let { task ->
        TaskShareSheet(
            task = task,
            use24Hour = use24Hour,
            onDismiss = { taskToShare = null },
            onUpdateTask = onUpdateTask
        )
    }
}

@Composable
private fun QuickStatBox(
    icon: ImageVector,
    label: String,
    count: Int,
    tint: Color,
    accent: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = if (selected) 0.26f else 0.13f),
        border = BorderStroke(
            1.dp,
            Color.White.copy(alpha = if (selected) 0.50f else 0.20f)
        ),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) accent else Color.White
            )
        }
    }
}

@Composable
private fun HeaderButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    badgeCount: Int = 0
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = scheme.onSurface,
            modifier = Modifier.size(20.dp)
        )
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .defaultMinSize(minWidth = 15.dp, minHeight = 15.dp)
                    .clip(CircleShape)
                    .background(scheme.error)
                    .padding(horizontal = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (badgeCount > 9) "9+" else badgeCount.toString(),
                    color = scheme.onError,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    compact: Boolean = false,
    dense: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val sel = selectedAccent()
    val bg by animateColorAsState(
        targetValue = if (selected) lerp(scheme.surface, sel, 0.20f) else glassSurfaceColor(0.86f),
        animationSpec = tween(180),
        label = "pillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) sel else scheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "pillFg"
    )
    val borderColor = if (selected) sel.copy(alpha = 0.50f) else glassBorderColor()
    Surface(
        onClick = onClick,
        modifier = Modifier.heightIn(min = if (compact || dense) 44.dp else 48.dp),
        shape = RoundedCornerShape(50),
        color = bg,
        contentColor = fg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = when {
                    dense -> 8.dp
                    compact -> 12.dp
                    else -> 14.dp
                },
                vertical = if (compact || dense) 6.dp else 8.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (dense) 4.dp else 6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(if (dense) 13.dp else 15.dp),
                    tint = if (selected) sel else scheme.primary
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTask(
    task: Task,
    onDone: () -> Unit,
    onDeleteSwiped: () -> Unit,
    content: @Composable () -> Unit
) {
    val currentOnDone by rememberUpdatedState(onDone)
    val currentOnDelete by rememberUpdatedState(onDeleteSwiped)

    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> currentOnDone()
                SwipeToDismissBoxValue.EndToStart -> currentOnDelete()
                else -> {}
            }
            false
        }
    )

    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            val dir = state.dismissDirection
            val bg = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.secondary
                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.error
                else -> Color.Transparent
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(MaterialTheme.shapes.large)
                    .background(bg)
                    .padding(horizontal = 24.dp),
                contentAlignment =
                    if (dir == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart
                    else Alignment.CenterEnd
            ) {
                when (dir) {
                    SwipeToDismissBoxValue.StartToEnd -> SwipeHint(
                        icon = if (task.done) Icons.Outlined.Replay else Icons.Outlined.CheckCircle,
                        label = if (task.done) stringResource(R.string.swipe_reactivate) else stringResource(R.string.swipe_done)
                    )
                    SwipeToDismissBoxValue.EndToStart -> SwipeHint(
                        icon = Icons.Outlined.Delete,
                        label = stringResource(R.string.swipe_delete)
                    )
                    else -> {}
                }
            }
        }
    ) { content() }
}

@Composable
private fun SwipeHint(icon: ImageVector, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GroupHeader(title: String, count: Int, color: Color) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                context.resources.getQuantityString(R.plurals.tasks_count, count, count),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun EmptyState(filter: Int, noTasksAtAll: Boolean, onAdd: () -> Unit) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        shape = MaterialTheme.shapes.large,
        alpha = 0.85f,
        shadow = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SoftIconWell(
                icon = {
                    Icon(
                        imageVector = if (filter == 1) Icons.Outlined.CheckCircle
                        else Icons.AutoMirrored.Outlined.Assignment,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            )
            Spacer(Modifier.height(12.dp))
            Text(
                when (filter) {
                    1 -> stringResource(R.string.empty_overdue)
                    2 -> stringResource(R.string.empty_done)
                    4 -> stringResource(R.string.empty_urgent)
                    else -> stringResource(R.string.empty_default)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (noTasksAtAll && (filter == 0 || filter == 3)) {
                Spacer(Modifier.height(16.dp))
                val cta = LocalHeroGradient.current.lastOrNull() ?: MaterialTheme.colorScheme.primary
                Button(
                    onClick = onAdd,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cta,
                        contentColor = readableOn(cta)
                    )
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.empty_cta_first_task), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TaskCard(
    task: Task,
    now: Long,
    use24Hour: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    subjectColors: Map<String, Int>
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    var previewPhoto by remember { mutableStateOf<String?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    val links = task.attachments.filter { isLinkAttachment(it) }
    val photos = task.attachments.filter { isImageAttachment(it) }
    val documents = task.attachments.filter { !isLinkAttachment(it) && !isImageAttachment(it) }
    val isOverdue = !task.done && task.deadline < now
    val isSoon = !task.done && !isOverdue && task.deadline - now < 24 * 60 * 60_000L
    val accent = when {
        task.done -> scheme.onSurfaceVariant
        isOverdue -> scheme.error
        isSoon -> themedSoonAccent()
        else -> scheme.primary
    }
    val checkBg by animateColorAsState(
        targetValue = if (task.done) accent else Color.Transparent,
        animationSpec = tween(180),
        label = "checkBg"
    )
    val checkBorder by animateColorAsState(
        targetValue = if (task.done) accent else scheme.outline,
        animationSpec = tween(180),
        label = "checkBorder"
    )

    GlassCard(
        modifier = Modifier.clickable(role = Role.Button, onClick = onEdit),
        shape = RoundedCornerShape(20.dp),
        alpha = 0.94f
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.65f), accent)
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp, top = 12.dp, bottom = 14.dp, end = 12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clickable(role = Role.Checkbox, onClick = onToggle),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(checkBg)
                            .border(1.5.dp, checkBorder, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (task.done) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = readableOn(accent),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.width(4.dp))

                Column(Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            task.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (task.done) scheme.onSurfaceVariant else scheme.onSurface,
                            textDecoration = if (task.done) TextDecoration.LineThrough else null,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 8.dp)
                        )
                        Box {
                            IconButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant.copy(alpha = 0.75f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.share)) },
                                    leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onShare()
                                    }
                                )
                                if (task.done && !task.archived) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.archive_title)) },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.Archive, contentDescription = null)
                                        },
                                        onClick = {
                                            menuOpen = false
                                            onArchive()
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.delete), color = scheme.error) },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Delete, contentDescription = null, tint = scheme.error)
                                    },
                                    onClick = {
                                        menuOpen = false
                                        onDelete()
                                    }
                                )
                            }
                        }
                    }

                    val showPriority = !task.done && task.priority != PRIORITY_MEDIUM
                    if (task.subject.isNotBlank() || showPriority) {
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (task.subject.isNotBlank()) SubjectChip(task.subject, subjectColors)
                            if (showPriority) PriorityPill(task.priority)
                        }
                    }
                    if (task.tags.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            task.tags.forEach { tag ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocalOffer,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = scheme.primary
                                    )
                                    Text(tag, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (task.members.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Groups,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = scheme.onSurfaceVariant
                            )
                            Text(
                                task.members.joinToString(", "),
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (task.splitNote.isNotBlank()) {
                            Text(
                                task.splitNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 20.dp)
                            )
                        }
                    }
                    if (task.lecturer.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = scheme.onSurfaceVariant
                            )
                            Text(
                                task.lecturer,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (task.note.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            task.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (links.isNotEmpty() || documents.isNotEmpty() || photos.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        links.take(2).forEach { link ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.clickable { openLink(context, link) }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Link,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = scheme.primary
                                )
                                Text(
                                    getDisplayName(link),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (links.size > 2) {
                            Text(
                                context.resources.getQuantityString(R.plurals.more_links, links.size - 2, links.size - 2),
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        documents.take(2).forEach { filePath ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.clickable { openFile(context, filePath) }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Description,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = scheme.primary
                                )
                                Text(
                                    getDisplayName(filePath),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (documents.size > 2) {
                            Text(
                                context.resources.getQuantityString(R.plurals.file_count, documents.size - 2, documents.size - 2),
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        if (photos.isNotEmpty()) {
                            Text(
                                context.resources.getQuantityString(R.plurals.photo_count, photos.size, photos.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.primary,
                                modifier = Modifier.clickable { previewPhoto = photos.first() }
                            )
                        }
                    }

                    if (task.subtasks.isNotEmpty()) {
                        val doneCount = task.subtasks.count { it.done }
                        val allDone = doneCount == task.subtasks.size
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (allDone) scheme.secondary else scheme.onSurfaceVariant
                            )
                            Text(
                                stringResource(R.string.subtask_progress, doneCount, task.subtasks.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant
                            )
                            LinearProgressIndicator(
                                progress = { doneCount / task.subtasks.size.toFloat() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (allDone) scheme.secondary else scheme.primary,
                                trackColor = scheme.surfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = accent
                            )
                            Text(
                                formatDeadline(task.deadline, use24Hour),
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (task.repeatWeekly) {
                                Icon(
                                    imageVector = Icons.Outlined.Repeat,
                                    contentDescription = stringResource(R.string.cd_repeat_weekly),
                                    modifier = Modifier.size(14.dp),
                                    tint = accent
                                )
                            }
                        }
                        if (!task.done) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
                            ) {
                                Text(
                                    relativeLabel(context, task.deadline, now),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    previewPhoto?.let { PhotoDialog(it, onDismiss = { previewPhoto = null }) }
}
