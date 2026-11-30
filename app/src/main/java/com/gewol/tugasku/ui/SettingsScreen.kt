package com.gewol.tugasku.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gewol.tugasku.LocaleHelper
import com.gewol.tugasku.PROVIDER_GITHUB
import com.gewol.tugasku.PROVIDER_GOOGLE
import com.gewol.tugasku.R
import com.gewol.tugasku.REMIND_OPTIONS
import com.gewol.tugasku.SNOOZE_OPTIONS
import com.gewol.tugasku.snoozeLabelRes
import com.gewol.tugasku.TaskTemplate
import kotlinx.coroutines.delay
import java.text.Collator
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val ARCHIVE_OPTIONS = listOf(3, 7, 14, 0)

private val LANGUAGE_OPTIONS = listOf(
    LocaleHelper.SYSTEM,
    LocaleHelper.INDONESIAN,
    LocaleHelper.ENGLISH,
    LocaleHelper.SPANISH,
    LocaleHelper.FRENCH,
    LocaleHelper.GERMAN,
    LocaleHelper.PORTUGUESE,
    LocaleHelper.JAPANESE,
    LocaleHelper.KOREAN,
    LocaleHelper.CHINESE,
    LocaleHelper.ARABIC,
    LocaleHelper.HINDI,
    LocaleHelper.JAVANESE,
    LocaleHelper.SUNDANESE
)

private fun languageLabelRes(code: String): Int = when (code) {
    LocaleHelper.SYSTEM -> R.string.lang_system
    LocaleHelper.INDONESIAN -> R.string.lang_indonesian
    LocaleHelper.ENGLISH -> R.string.lang_english
    LocaleHelper.SPANISH -> R.string.lang_spanish
    LocaleHelper.FRENCH -> R.string.lang_french
    LocaleHelper.GERMAN -> R.string.lang_german
    LocaleHelper.PORTUGUESE -> R.string.lang_portuguese
    LocaleHelper.JAPANESE -> R.string.lang_japanese
    LocaleHelper.KOREAN -> R.string.lang_korean
    LocaleHelper.CHINESE -> R.string.lang_chinese
    LocaleHelper.ARABIC -> R.string.lang_arabic
    LocaleHelper.HINDI -> R.string.lang_hindi
    LocaleHelper.JAVANESE -> R.string.lang_javanese
    LocaleHelper.SUNDANESE -> R.string.lang_sundanese
    else -> R.string.lang_system
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    scrollState: ScrollState = rememberScrollState(),
    accountName: String,
    accountEmail: String,
    profilePhotoPath: String?,
    googlePhotoUrl: String? = null,
    onPickProfilePhoto: () -> Unit,
    onTakeProfilePhoto: () -> Unit,
    onRemoveProfilePhoto: () -> Unit,
    isGoogleAccount: Boolean,
    isEmailAccount: Boolean,
    isFirebaseAccount: Boolean,
    linkedProviders: Set<String>,
    lastLoginAt: Long,
    loginCount: Int,
    busy: Boolean,
    onLinkGoogle: () -> Unit,
    onLinkGitHub: () -> Unit,
    onUnlink: (String) -> Unit,
    onChangeAccount: () -> Unit,
    currentLanguage: String,
    onSelectLanguage: (String) -> Unit,
    themeMode: Int,
    onThemeMode: (Int) -> Unit,
    themeColor: Int,
    onThemeColor: (Int) -> Unit,
    fontId: Int,
    onFontId: (Int) -> Unit,
    use24Hour: Boolean,
    onUse24Hour: (Boolean) -> Unit,
    snoozeMinutes: Int,
    onSnoozeMinutes: (Int) -> Unit,
    defaultReminders: List<Int>,
    onDefaultReminders: (List<Int>) -> Unit,
    archiveDays: Int,
    onArchiveDays: (Int) -> Unit,
    weekStartsSunday: Boolean,
    onWeekStartsSunday: (Boolean) -> Unit,
    digestEnabled: Boolean,
    onDigestEnabled: (Boolean) -> Unit,
    digestMinutes: Int,
    onDigestMinutes: (Int) -> Unit,
    templates: List<TaskTemplate>,
    onDeleteTemplate: (Long) -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onAbout: () -> Unit,
    onBack: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    val context = LocalContext.current
    var confirmRestore by remember { mutableStateOf(false) }
    var confirmChangeAccount by remember { mutableStateOf(false) }
    var showDigestTime by remember { mutableStateOf(false) }
    var languageDialog by remember { mutableStateOf(false) }
    var themeDialog by remember { mutableStateOf(false) }
    var colorDialog by remember { mutableStateOf(false) }
    var fontDialog by remember { mutableStateOf(false) }
    var snoozeDialog by remember { mutableStateOf(false) }
    var reminderDialog by remember { mutableStateOf(false) }
    var archiveDialog by remember { mutableStateOf(false) }
    var timeFormatDialog by remember { mutableStateOf(false) }
    var weekStartDialog by remember { mutableStateOf(false) }
    var photoSourceDialog by remember { mutableStateOf(false) }

    val softDialogOpen = languageDialog || themeDialog || colorDialog || fontDialog ||
        snoozeDialog || reminderDialog || archiveDialog || timeFormatDialog || weekStartDialog || photoSourceDialog
    var templateToDelete by remember { mutableStateOf<TaskTemplate?>(null) }

    templateToDelete?.let { tpl ->
        AlertDialog(
            onDismissRequest = { templateToDelete = null },
            title = { Text(stringResource(R.string.template_delete_title)) },
            text = { Text(stringResource(R.string.template_delete_text, tpl.name)) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteTemplate(tpl.id)
                    templateToDelete = null
                }) { Text(stringResource(R.string.delete), color = scheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { templateToDelete = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (languageDialog) {
        // "Ikuti sistem" tetap di atas; sisanya diurutkan abjad sesuai bahasa UI aktif.
        val collator = Collator.getInstance(context.resources.configuration.locales[0])
        val languageOptions = LANGUAGE_OPTIONS
            .map { it to stringResource(languageLabelRes(it)) }
            .sortedWith { a, b ->
                when {
                    a.first == LocaleHelper.SYSTEM -> -1
                    b.first == LocaleHelper.SYSTEM -> 1
                    else -> collator.compare(a.second, b.second)
                }
            }
        SelectionDialog(
            title = stringResource(R.string.language),
            options = languageOptions,
            selected = currentLanguage,
            onSelect = { if (it != currentLanguage) onSelectLanguage(it) },
            onDismiss = { languageDialog = false }
        )
    }

    if (themeDialog) {
        SelectionDialog(
            title = stringResource(R.string.settings_theme),
            options = listOf(
                0 to stringResource(R.string.theme_system),
                1 to stringResource(R.string.theme_light),
                2 to stringResource(R.string.theme_dark)
            ),
            selected = themeMode,
            onSelect = onThemeMode,
            onDismiss = { themeDialog = false }
        )
    }

    if (colorDialog) {
        SelectionDialog(
            title = stringResource(R.string.settings_theme_color),
            options = PALETTE_DISPLAY_ORDER.map { i -> i to stringResource(APP_PALETTES[i].nameRes) },
            selected = themeColor,
            onSelect = onThemeColor,
            onDismiss = { colorDialog = false },
            itemLeading = { i ->
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(APP_PALETTES[i].swatch)
                )
            }
        )
    }

    if (fontDialog) {
        SelectionDialog(
            title = stringResource(R.string.settings_font),
            options = APP_FONTS.map { it.id to stringResource(it.labelRes) },
            selected = fontId,
            onSelect = onFontId,
            onDismiss = { fontDialog = false },
            labelStyle = { id ->
                MaterialTheme.typography.bodyLarge.copy(fontFamily = appFont(id).family)
            }
        )
    }

    if (snoozeDialog) {
        SelectionDialog(
            title = stringResource(R.string.settings_snooze),
            options = SNOOZE_OPTIONS.map { (minutes, labelRes) -> minutes to stringResource(labelRes) },
            selected = snoozeMinutes,
            onSelect = onSnoozeMinutes,
            onDismiss = { snoozeDialog = false }
        )
    }

    if (reminderDialog) {
        val options = buildList {
            REMIND_OPTIONS.forEach { (minutes, labelRes) -> add(minutes to stringResource(labelRes)) }
            defaultReminders.filter { minutes -> REMIND_OPTIONS.none { it.first == minutes } }
                .forEach { minutes -> add(minutes to reminderLabel(context, minutes)) }
        }
        MultiSelectionDialog(
            title = stringResource(R.string.settings_default_reminders),
            options = options,
            selected = defaultReminders.toSet(),
            onToggle = { minutes ->
                onDefaultReminders(
                    if (minutes in defaultReminders) defaultReminders - minutes
                    else (defaultReminders + minutes).sorted()
                )
            },
            onDismiss = { reminderDialog = false }
        )
    }

    if (archiveDialog) {
        SelectionDialog(
            title = stringResource(R.string.settings_archive_after),
            options = ARCHIVE_OPTIONS.map { days ->
                days to if (days == 0) {
                    stringResource(R.string.settings_never)
                } else {
                    context.resources.getQuantityString(R.plurals.days_count, days, days)
                }
            },
            selected = archiveDays,
            onSelect = onArchiveDays,
            onDismiss = { archiveDialog = false }
        )
    }

    if (timeFormatDialog) {
        SelectionDialog(
            title = stringResource(R.string.settings_time_format),
            options = listOf(
                true to stringResource(R.string.time_24h),
                false to stringResource(R.string.time_12h)
            ),
            selected = use24Hour,
            onSelect = onUse24Hour,
            onDismiss = { timeFormatDialog = false }
        )
    }

    if (weekStartDialog) {
        SelectionDialog(
            title = stringResource(R.string.settings_week_start),
            options = listOf(
                false to stringResource(R.string.week_monday),
                true to stringResource(R.string.week_sunday)
            ),
            selected = weekStartsSunday,
            onSelect = onWeekStartsSunday,
            onDismiss = { weekStartDialog = false }
        )
    }

    if (showDigestTime) {
        val state = rememberTimePickerState(
            initialHour = digestMinutes / 60,
            initialMinute = digestMinutes % 60,
            is24Hour = use24Hour
        )
        AlertDialog(
            onDismissRequest = { showDigestTime = false },
            confirmButton = {
                TextButton(onClick = {
                    onDigestMinutes(state.hour * 60 + state.minute)
                    showDigestTime = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDigestTime = false }) { Text(stringResource(R.string.cancel)) }
            },
            text = { TimePicker(state = state) }
        )
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text(stringResource(R.string.restore_dialog_title)) },
            text = { Text(stringResource(R.string.restore_dialog_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestore = false
                    onRestore()
                }) { Text(stringResource(R.string.restore_confirm), color = scheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (photoSourceDialog) {
        AlertDialog(
            onDismissRequest = { photoSourceDialog = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = scheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.profile_photo_source_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftButton(
                        onClick = {
                            photoSourceDialog = false
                            onPickProfilePhoto()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.profile_photo_pick_gallery)) }
                    SoftButton(
                        onClick = {
                            photoSourceDialog = false
                            onTakeProfilePhoto()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.profile_photo_take_camera)) }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { photoSourceDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (confirmChangeAccount) {
        AlertDialog(
            onDismissRequest = { confirmChangeAccount = false },
            title = { Text(stringResource(R.string.settings_change_account)) },
            text = { Text(stringResource(R.string.settings_change_account_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmChangeAccount = false
                    onChangeAccount()
                }) { Text(stringResource(R.string.settings_change_account)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmChangeAccount = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier.then(if (softDialogOpen) Modifier.blur(10.dp) else Modifier),
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge) },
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
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SettingsSection(Icons.Outlined.AccountCircle, stringResource(R.string.settings_account)) {
                val displayName = accountName.ifBlank { accountEmail }
                val accountType = stringResource(
                    when {
                        !isFirebaseAccount -> R.string.settings_account_email
                        isGoogleAccount -> R.string.settings_account_google
                        isEmailAccount -> R.string.settings_account_email
                        else -> R.string.settings_account_github
                    }
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Badge kamera sengaja berada di Box luar yang tidak di-clip,
                    // supaya tidak terpotong oleh bentuk lingkaran avatar.
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clickable(enabled = !busy) { photoSourceDialog = true },
                        contentAlignment = Alignment.TopStart
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .align(Alignment.Center)
                                .shadow(
                                    12.dp,
                                    CircleShape,
                                    ambientColor = accent.copy(alpha = 0.30f),
                                    spotColor = accent.copy(alpha = 0.48f)
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            scheme.primaryContainer,
                                            accent.copy(alpha = 0.28f)
                                        )
                                    )
                                )
                                .border(2.dp, accent.copy(alpha = 0.88f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (profilePhotoPath != null || !googlePhotoUrl.isNullOrBlank()) {
                                ProfileAvatarImage(
                                    path = profilePhotoPath,
                                    url = googlePhotoUrl,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = displayName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = scheme.onPrimaryContainer
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .shadow(4.dp, CircleShape)
                                .clip(CircleShape)
                                .background(scheme.primary)
                                .border(2.dp, scheme.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = stringResource(R.string.settings_change_photo),
                                tint = scheme.onPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Column(Modifier.weight(1f)) {
                        Text(
                            displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            accountEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            accountType,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }

                    if (profilePhotoPath != null) {
                        IconButton(onClick = onRemoveProfilePhoto, enabled = !busy) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.settings_remove_photo)
                            )
                        }
                    }
                }

                if (isFirebaseAccount) {
                    val googleLinked = PROVIDER_GOOGLE in linkedProviders
                    val githubLinked = PROVIDER_GITHUB in linkedProviders
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccountProviderChip(
                            label = stringResource(R.string.provider_google),
                            linked = googleLinked,
                            enabled = !busy && (!googleLinked || linkedProviders.size > 1),
                            onClick = {
                                if (googleLinked) onUnlink(PROVIDER_GOOGLE) else onLinkGoogle()
                            },
                            leading = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_google),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = Color.Unspecified
                                )
                            }
                        )
                        AccountProviderChip(
                            label = stringResource(R.string.provider_github),
                            linked = githubLinked,
                            enabled = !busy && (!githubLinked || linkedProviders.size > 1),
                            onClick = {
                                if (githubLinked) onUnlink(PROVIDER_GITHUB) else onLinkGitHub()
                            },
                            leading = { GitHubMark(size = 16.dp) }
                        )
                    }
                }

                SoftButton(
                    onClick = { confirmChangeAccount = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.settings_change_account))
                }
            }
            SettingsSection(Icons.Outlined.Language, stringResource(R.string.language)) {
                SettingsValueRow(
                    label = stringResource(R.string.language),
                    value = stringResource(languageLabelRes(currentLanguage)),
                    onClick = { languageDialog = true }
                )
            }

            SettingsSection(Icons.Outlined.Palette, stringResource(R.string.settings_appearance)) {
                SettingsValueRow(
                    label = stringResource(R.string.settings_theme),
                    value = stringResource(
                        when (themeMode) {
                            1 -> R.string.theme_light
                            2 -> R.string.theme_dark
                            else -> R.string.theme_system
                        }
                    ),
                    onClick = { themeDialog = true }
                )
                SettingsValueRow(
                    label = stringResource(R.string.settings_theme_color),
                    value = stringResource(
                        APP_PALETTES.getOrElse(themeColor) { APP_PALETTES[0] }.nameRes
                    ),
                    onClick = { colorDialog = true },
                    leading = {
                        Box(
                            Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    APP_PALETTES.getOrElse(themeColor) { APP_PALETTES[0] }.swatch
                                )
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                )
                SettingsValueRow(
                    label = stringResource(R.string.settings_font),
                    value = stringResource(appFont(fontId).labelRes),
                    onClick = { fontDialog = true },
                    valueStyle = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = appFont(fontId).family
                    )
                )
                SettingsValueRow(
                    label = stringResource(R.string.settings_time_format),
                    value = stringResource(if (use24Hour) R.string.time_24h else R.string.time_12h),
                    onClick = { timeFormatDialog = true }
                )
            }

            SettingsSection(Icons.Outlined.Notifications, stringResource(R.string.settings_notifications)) {
                AppPermissionRow(
                    title = stringResource(R.string.settings_notification_permission),
                    description = stringResource(R.string.settings_notification_permission_desc),
                    permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.POST_NOTIFICATIONS else null,
                    alwaysGranted = Build.VERSION.SDK_INT < 33
                )
                AppPermissionRow(
                    title = stringResource(R.string.permission_camera_title),
                    description = stringResource(R.string.permission_camera_desc),
                    permission = Manifest.permission.CAMERA
                )
                SettingsInfoRow(
                    label = stringResource(R.string.permission_media_title),
                    value = stringResource(R.string.permission_media_system_picker)
                )
                SettingsValueRow(
                    label = stringResource(R.string.settings_snooze),
                    value = stringResource(snoozeLabelRes(snoozeMinutes)),
                    onClick = { snoozeDialog = true }
                )
                SettingsValueRow(
                    label = stringResource(R.string.settings_default_reminders),
                    value = defaultReminders.joinToString(", ") { reminderLabel(context, it) }
                        .ifBlank { stringResource(R.string.settings_never) },
                    onClick = { reminderDialog = true }
                )
            }

            SettingsSection(Icons.Outlined.Schedule, stringResource(R.string.digest_setting_title)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.digest_setting_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = digestEnabled, onCheckedChange = onDigestEnabled)
                }
                if (digestEnabled) {
                    val timeText = LocalTime.of(digestMinutes / 60, digestMinutes % 60)
                        .format(DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm a"))
                    SettingsValueRow(
                        label = stringResource(R.string.digest_setting_time),
                        value = timeText,
                        onClick = { showDigestTime = true }
                    )
                }
            }

            SettingsSection(Icons.Outlined.Inventory2, stringResource(R.string.settings_tasks)) {
                SettingsValueRow(
                    label = stringResource(R.string.settings_archive_after),
                    value = if (archiveDays == 0) {
                        stringResource(R.string.settings_never)
                    } else {
                        context.resources.getQuantityString(
                            R.plurals.days_count, archiveDays, archiveDays
                        )
                    },
                    onClick = { archiveDialog = true }
                )
            }

            SettingsSection(Icons.Outlined.CalendarMonth, stringResource(R.string.calendar)) {
                SettingsValueRow(
                    label = stringResource(R.string.settings_week_start),
                    value = stringResource(if (weekStartsSunday) R.string.week_sunday else R.string.week_monday),
                    onClick = { weekStartDialog = true }
                )
            }

            SettingsSection(Icons.Outlined.ContentCopy, stringResource(R.string.settings_templates)) {
                if (templates.isEmpty()) {
                    Text(
                        text = stringResource(R.string.template_none),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                } else {
                    templates.forEach { tpl ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = scheme.surfaceContainerLow.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, glassBorderColor())
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        tpl.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (tpl.subtasks.isNotEmpty()) {
                                        Text(
                                            context.resources.getQuantityString(
                                                R.plurals.template_subtasks, tpl.subtasks.size, tpl.subtasks.size
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { templateToDelete = tpl }) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.delete),
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SettingsSection(Icons.Outlined.Backup, stringResource(R.string.settings_data)) {
                Text(
                    text = stringResource(R.string.settings_backup_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SoftButton(onClick = onBackup, modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.backup_export),
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SoftButton(onClick = { confirmRestore = true }, modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.backup_import),
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            SettingsSection(Icons.Outlined.Info, stringResource(R.string.settings_about)) {
                Text(
                    text = stringResource(R.string.settings_about_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
                SoftButton(onClick = onAbout, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.settings_about_open),
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AppPermissionRow(
    title: String,
    description: String,
    permission: String?,
    alwaysGranted: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    fun isGranted(): Boolean = alwaysGranted || permission == null || ContextCompat.checkSelfPermission(
        context, permission
    ) == PackageManager.PERMISSION_GRANTED

    var granted by remember(permission, alwaysGranted) { mutableStateOf(isGranted()) }
    DisposableEffect(lifecycleOwner, permission, alwaysGranted) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) granted = isGranted()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = if (granted) accent.copy(alpha = 0.14f) else scheme.error.copy(alpha = 0.12f),
            contentColor = if (granted) accent else scheme.error
        ) {
            Text(
                stringResource(
                    if (granted) R.string.permission_status_allowed
                    else R.string.permission_status_denied
                ),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
        IconButton(
            onClick = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(android.net.Uri.fromParts("package", context.packageName, null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }
            }
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = stringResource(R.string.permission_open_settings),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SettingsInfoRow(label: String, value: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
    }
}

/** Pil kecil untuk status akun tertaut: centang = aktif, plus = bisa ditautkan. */
@Composable
private fun AccountProviderChip(
    label: String,
    linked: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    leading: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        color = if (linked) {
            accent.copy(alpha = 0.14f)
        } else {
            scheme.surfaceContainerLow.copy(alpha = 0.6f)
        },
        contentColor = if (linked) accent else scheme.onSurfaceVariant,
        border = BorderStroke(
            1.dp,
            if (linked) accent.copy(alpha = 0.35f) else scheme.outline.copy(alpha = 0.25f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            leading()
            Text(label, style = MaterialTheme.typography.labelLarge)
            Icon(
                imageVector = if (linked) Icons.Filled.Check else Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun SettingsSection(icon: ImageVector, title: String, content: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    GlassCard(
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SoftIconWell(
                    icon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
            content()
        }
    }
}

/**
 * Dialog pengaturan dengan animasi masuk melayang dari bawah dan keluar halus.
 * Penutupan sengaja ditunda sampai animasi selesai supaya tidak terpotong.
 */
@Composable
private fun AnimatedSettingsDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    val density = LocalDensity.current
    var visible by remember { mutableStateOf(true) }
    val close: () -> Unit = { if (visible) visible = false }

    LaunchedEffect(visible) {
        if (!visible) {
            delay(180)
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    onClick = close,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn() + slideInVertically { with(density) { 48.dp.toPx().toInt() } },
                exit = fadeOut() + slideOutVertically { with(density) { 32.dp.toPx().toInt() } }
            ) {
                val (ambient, spot) = softShadowColors()
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = scheme.surfaceContainerHigh,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .widthIn(max = 440.dp)
                        .shadow(
                            24.dp,
                            RoundedCornerShape(28.dp),
                            ambientColor = ambient,
                            spotColor = spot
                        )
                        .border(1.dp, glassBorderColor(), RoundedCornerShape(28.dp))
                        .clickable(
                            onClick = {},
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        )
                ) {
                    Column {
                        // Garis aksen tipis di kepala dialog supaya tidak terasa flat.
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .background(
                                    Brush.linearGradient(
                                        listOf(accent, accent.copy(alpha = 0.25f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.padding(
                                horizontal = 20.dp,
                                vertical = 18.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(12.dp)
                                        .shadow(
                                            6.dp,
                                            CircleShape,
                                            ambientColor = ambient,
                                            spotColor = spot
                                        )
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(LocalHeroGradient.current)
                                        )
                                        .border(
                                            1.dp,
                                            Color.White.copy(alpha = 0.35f),
                                            CircleShape
                                        )
                                )
                                Text(
                                    title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            HorizontalDivider(color = glassBorderColor())
                            content(close)
                            FilledTonalButton(
                                onClick = close,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = accent.copy(alpha = 0.16f),
                                    contentColor = accent
                                ),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text(confirmLabel, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Baris pengaturan ringkas: label di kiri, nilai saat ini + panah di kanan. */
@Composable
private fun SettingsValueRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    leading: (@Composable () -> Unit)? = null,
    valueStyle: TextStyle = MaterialTheme.typography.labelLarge
) {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = scheme.surfaceContainerLow.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, glassBorderColor())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            leading?.invoke()
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                value,
                style = valueStyle,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 150.dp)
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** Satu opsi dialog: kartu lembut dengan indikator bulat saat dipilih. */
@Composable
private fun OptionCard(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    leading: (@Composable () -> Unit)? = null,
    labelStyle: TextStyle = MaterialTheme.typography.bodyLarge
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            accent.copy(alpha = 0.14f)
        } else scheme.surfaceContainerLow.copy(alpha = 0.45f),
        border = BorderStroke(
            1.dp,
            if (selected) accent.copy(alpha = 0.55f) else glassBorderColor()
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .border(
                        1.dp,
                        if (selected) Color.Transparent else accent.copy(alpha = 0.45f),
                        CircleShape
                    )
                    .background(if (selected) accent else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = readableOn(accent),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            leading?.invoke()
            Text(
                label,
                style = labelStyle,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) accent else scheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Dialog pilihan ganda: pilihan langsung tersimpan, dialog tetap terbuka. */
@Composable
private fun MultiSelectionDialog(
    title: String,
    options: List<Pair<Int, String>>,
    selected: Set<Int>,
    onToggle: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalHeroGradient.current.lastOrNull() ?: MaterialTheme.colorScheme.primary
    AnimatedSettingsDialog(
        title = title,
        onDismiss = onDismiss,
        confirmLabel = stringResource(R.string.ok)
    ) { _ ->
        Column(
            modifier = Modifier
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (value, label) ->
                OptionCard(
                    label = label,
                    selected = value in selected,
                    accent = accent,
                    onClick = { onToggle(value) }
                )
            }
        }
    }
}

/** Dialog pilihan tunggal: daftar muncul hanya saat dipanggil, bukan dijabarkan di halaman. */
@Composable
private fun <T> SelectionDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    itemLeading: (@Composable (T) -> Unit)? = null,
    labelStyle: @Composable (T) -> TextStyle = { MaterialTheme.typography.bodyLarge }
) {
    val accent = LocalHeroGradient.current.lastOrNull() ?: MaterialTheme.colorScheme.primary
    AnimatedSettingsDialog(
        title = title,
        onDismiss = onDismiss,
        confirmLabel = stringResource(R.string.cancel)
    ) { close ->
        Column(
            modifier = Modifier
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (value, label) ->
                OptionCard(
                    label = label,
                    selected = value == selected,
                    accent = accent,
                    onClick = {
                        close()
                        if (value != selected) onSelect(value)
                    },
                    leading = { itemLeading?.invoke(value) },
                    labelStyle = labelStyle(value)
                )
            }
        }
    }
}
