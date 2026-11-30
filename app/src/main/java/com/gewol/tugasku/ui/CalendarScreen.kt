package com.gewol.tugasku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gewol.tugasku.R
import com.gewol.tugasku.Task
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private const val BUSY_WEEK = 3
private const val VERY_BUSY_WEEK = 5
private const val MAX_DOTS = 4

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    tasks: List<Task>,
    use24Hour: Boolean,
    weekStartsSunday: Boolean,
    now: Long,
    subjectColors: Map<String, Int>,
    onBack: () -> Unit,
    onEdit: (Task) -> Unit
) {
    val zone = ZoneId.systemDefault()
    val context = LocalContext.current
    val locale = Locale.getDefault()
    val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    val dayFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)
    val weekDays = DayOfWeek.values().toList()
    val orderedDays = if (weekStartsSunday) {
        listOf(DayOfWeek.SUNDAY) + weekDays.dropLast(1)
    } else {
        weekDays
    }
    val dayNames = orderedDays.map { it.getDisplayName(TextStyle.SHORT, locale) }
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

    var monthIndex by rememberSaveable { mutableIntStateOf(today.year * 12 + today.monthValue - 1) }
    var selectedDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }

    val month = YearMonth.of(monthIndex / 12, monthIndex % 12 + 1)
    val selected = LocalDate.ofEpochDay(selectedDay)

    val byDay = remember(tasks) {
        tasks.groupBy { Instant.ofEpochMilli(it.deadline).atZone(zone).toLocalDate() }
    }

    val firstDay = month.atDay(1).dayOfWeek.value
    val offset = if (weekStartsSunday) firstDay % 7 else firstDay - 1
    val weeks = (offset + month.lengthOfMonth() + 6) / 7
    val monthActive = byDay
        .filterKeys { YearMonth.from(it) == month }
        .values.sumOf { list -> list.count { !it.done } }

    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    val soonAccent = themedSoonAccent()
    val cellShape = RoundedCornerShape(14.dp)

    Scaffold(
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.calendar), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = glassTopBarColors()
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                alpha = 0.95f,
                shadow = 10.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonthArrow(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        description = stringResource(R.string.cal_prev_month),
                        onClick = { monthIndex -= 1 }
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            month.format(monthFormat).replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            context.resources.getQuantityString(
                                R.plurals.cal_month_active, monthActive, monthActive
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    MonthArrow(
                        icon = Icons.AutoMirrored.Outlined.ArrowForward,
                        description = stringResource(R.string.cal_next_month),
                        onClick = { monthIndex += 1 }
                    )
                }
            }

            if (month != YearMonth.from(today)) {
                SoftButton(
                    onClick = {
                        monthIndex = today.year * 12 + today.monthValue - 1
                        selectedDay = today.toEpochDay()
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.cal_this_month))
                }
            }

            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                alpha = 0.92f,
                shadow = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(Modifier.fillMaxWidth()) {
                        dayNames.forEach { name ->
                            Text(
                                name,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 4.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (w in 0 until weeks) {
                            val days = List(7) { c ->
                                val d = w * 7 + c - offset + 1
                                if (d in 1..month.lengthOfMonth()) month.atDay(d) else null
                            }
                            val weekActive = days.sumOf { d ->
                                d?.let { byDay[it]?.count { t -> !t.done } } ?: 0
                            }
                            val rowTint = when {
                                weekActive >= VERY_BUSY_WEEK -> scheme.error.copy(alpha = 0.10f)
                                weekActive >= BUSY_WEEK -> soonAccent.copy(alpha = 0.12f)
                                else -> Color.Transparent
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(rowTint)
                                    .padding(vertical = 2.dp)
                            ) {
                                days.forEach { date ->
                                    if (date == null) {
                                        Spacer(Modifier.weight(1f))
                                    } else {
                                        DayCell(
                                            date = date,
                                            dayTasks = byDay[date].orEmpty(),
                                            isToday = date == today,
                                            isSelected = date == selected,
                                            now = now,
                                            subjectColors = subjectColors,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 2.dp),
                                            onClick = { selectedDay = date.toEpochDay() }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LegendDot(
                    color = soonAccent.copy(alpha = 0.75f),
                    label = stringResource(R.string.cal_legend_busy, BUSY_WEEK),
                    modifier = Modifier.weight(1f)
                )
                LegendDot(
                    color = scheme.error.copy(alpha = 0.75f),
                    label = stringResource(R.string.cal_legend_very_busy, VERY_BUSY_WEEK),
                    modifier = Modifier.weight(1f)
                )
            }

            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                alpha = 0.95f,
                shadow = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val dayTasks = byDay[selected].orEmpty()
                        .sortedWith(compareBy<Task> { it.done }.thenBy { it.deadline })

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                selected.format(dayFormat).replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                context.resources.getQuantityString(
                                    R.plurals.tasks_count, dayTasks.size, dayTasks.size
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                "${dayTasks.size}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (dayTasks.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.10f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                stringResource(R.string.cal_no_deadlines),
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            dayTasks.forEach { task ->
                                DayTaskCard(
                                    task = task,
                                    use24Hour = use24Hour,
                                    now = now,
                                    subjectColors = subjectColors,
                                    onClick = { onEdit(task) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(104.dp))
        }
    }
}

@Composable
private fun MonthArrow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    Box(
        modifier = Modifier
            .size(40.dp)
            .shadow(6.dp, CircleShape, ambientColor = accent.copy(alpha = 0.18f))
            .clip(CircleShape)
            .background(scheme.surfaceContainerHigh)
            .border(1.dp, accent.copy(alpha = 0.35f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    dayTasks: List<Task>,
    isToday: Boolean,
    isSelected: Boolean,
    now: Long,
    subjectColors: Map<String, Int>,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    val active = dayTasks.filter { !it.done }.sortedBy { it.deadline }
    val hasOverdue = active.any { it.deadline < now }
    val shape = RoundedCornerShape(14.dp)
    val gradient = LocalHeroGradient.current
    val selectedBrush = if (gradient.size >= 2) {
        Brush.linearGradient(gradient)
    } else {
        Brush.linearGradient(listOf(accent, accent))
    }

    val backgroundModifier = if (isSelected) {
        Modifier
            .shadow(8.dp, shape, ambientColor = accent.copy(alpha = 0.28f), spotColor = accent.copy(alpha = 0.38f))
            .background(selectedBrush)
    } else {
        Modifier.background(if (isToday) accent.copy(alpha = 0.10f) else Color.Transparent)
    }

    Column(
        modifier = modifier
            .height(56.dp)
            .clip(shape)
            .then(backgroundModifier)
            .border(
                width = if (isSelected || isToday) 1.dp else 0.dp,
                color = when {
                    isSelected -> Color.Transparent
                    isToday -> accent.copy(alpha = 0.55f)
                    else -> Color.Transparent
                },
                shape = shape
            )
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (isToday && !isSelected) accent.copy(alpha = 0.16f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "${date.dayOfMonth}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isToday || isSelected || hasOverdue) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    isSelected -> scheme.onPrimary
                    isToday -> accent
                    hasOverdue -> scheme.error
                    else -> scheme.onSurface
                }
            )
        }
        Spacer(Modifier.height(3.dp))
        when {
            active.isNotEmpty() -> Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                active.take(MAX_DOTS).forEach { task ->
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) scheme.onPrimary.copy(alpha = 0.85f)
                                else if (task.subject.isBlank()) scheme.onSurfaceVariant
                                else subjectColor(task.subject, subjectColors)
                            )
                    )
                }
            }
            dayTasks.isNotEmpty() -> Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant
            )
            else -> Spacer(Modifier.height(13.dp))
        }
    }
}

@Composable
private fun DayTaskCard(
    task: Task,
    use24Hour: Boolean,
    now: Long,
    subjectColors: Map<String, Int>,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    val subjectTint = if (task.subject.isBlank()) accent else subjectColor(task.subject, subjectColors)
    val timeColor = if (!task.done && task.deadline < now) scheme.error else accent

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        alpha = 0.55f,
        shadow = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(width = 4.dp, height = 38.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(subjectTint)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (task.done) scheme.onSurfaceVariant else scheme.onSurface,
                    textDecoration = if (task.done) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.subject.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = subjectTint
                        )
                        Text(
                            task.subject,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = timeColor.copy(alpha = 0.12f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = timeColor
                    )
                    Text(
                        formatTime(task.deadline, use24Hour),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = timeColor
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String, modifier: Modifier = Modifier) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        alpha = 0.6f,
        shadow = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
