package com.gewol.tugasku.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gewol.tugasku.R

private data class ReleaseNoteSection(
    val heading: String?,
    val items: List<String>,
    val previous: Boolean,
    val version: String?
)

private fun String.isBullet(): Boolean {
    val trimmed = trimStart()
    return trimmed.startsWith("•") || trimmed.startsWith("-") ||
        trimmed.startsWith("*") || trimmed.startsWith("–")
}

private fun cleanHeading(raw: String): String = raw
    .trim()
    .trimStart('#', '_', ' ')
    .dropWhile { !it.isLetterOrDigit() }
    .trim()

private fun extractVersion(raw: String): String? {
    val match = Regex("""v?\d+(?:\.\d+){1,3}""").find(raw) ?: return null
    val version = match.value
    return "v" + if (version.startsWith("v", ignoreCase = true)) version.drop(1) else version
}

/** Mengubah teks catatan rilis menjadi bagian-bagian rapi, bukan daftar bullet mentah. */
private fun parseReleaseNotes(raw: String): List<ReleaseNoteSection> {
    if (raw.isBlank()) return emptyList()

    val sections = mutableListOf<ReleaseNoteSection>()
    val items = mutableListOf<String>()
    var pendingHeading: String? = null
    var currentHeading: String? = null

    fun flush() {
        if (items.isEmpty()) return
        val heading = currentHeading ?: pendingHeading
        sections.add(
            ReleaseNoteSection(
                heading = heading,
                items = items.toList(),
                previous = heading?.let {
                    it.contains("sebelum", ignoreCase = true) ||
                        it.contains("previous", ignoreCase = true)
                } == true,
                version = heading?.let(::extractVersion)
            )
        )
        items.clear()
        currentHeading = null
        pendingHeading = null
    }

    raw.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .forEach { line ->
            if (line.isBullet()) {
                if (items.isEmpty()) currentHeading = pendingHeading
                val item = line.drop(1).trim()
                if (item.isNotEmpty()) items.add(item)
            } else {
                flush()
                pendingHeading = cleanHeading(line)
            }
        }
    flush()

    // Catatan tanpa bullet tetap tampil sebagai satu blok sederhana.
    if (sections.isEmpty()) {
        val plain = raw.lines().map(::cleanHeading).filter { it.isNotEmpty() }
        if (plain.isNotEmpty()) {
            sections.add(
                ReleaseNoteSection(
                    heading = null,
                    items = plain,
                    previous = false,
                    version = null
                )
            )
        }
    }
    return sections
}

/**
 * Catatan rilis versi ringkas: ringkasan poin utama + expand untuk detail.
 * Dipakai di About dan UpdateDialog agar tidak panjang sejak awal.
 */
@Composable
fun ReleaseNotesContent(
    raw: String,
    modifier: Modifier = Modifier,
    compact: Boolean = true
) {
    val sections = remember(raw) { parseReleaseNotes(raw) }
    val scheme = MaterialTheme.colorScheme

    if (sections.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = scheme.surfaceContainerLow.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, glassBorderColor()),
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Outlined.History,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.about_release_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            }
        }
        return
    }

    if (compact) {
        CompactReleaseNotes(sections = sections, modifier = modifier)
    } else {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            sections.forEach { section ->
                ReleaseSectionCard(section)
            }
        }
    }
}

@Composable
private fun CompactReleaseNotes(
    sections: List<ReleaseNoteSection>,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    val primary = sections.firstOrNull { !it.previous } ?: sections.first()
    val allItems = sections.flatMap { it.items }
    val preview = primary.items.take(3)
    val hiddenCount = (allItems.size - preview.size).coerceAtLeast(0)
    var expanded by remember(sections) { mutableStateOf(false) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        preview.forEach { item ->
            CompactReleaseRow(item = item, accent = accent, muted = false)
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                primary.items.drop(preview.size).forEach { item ->
                    CompactReleaseRow(item = item, accent = accent, muted = false)
                }
                sections.drop(1).forEach { section ->
                    section.heading?.takeIf { it.isNotBlank() }?.let { heading ->
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    section.items.forEach { item ->
                        CompactReleaseRow(item = item, accent = accent, muted = section.previous)
                    }
                }
            }
        }

        if (hiddenCount > 0 || sections.size > 1) {
            SoftButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(
                        if (expanded) R.string.about_release_show_less
                        else R.string.about_release_show_more,
                        hiddenCount.coerceAtLeast(1)
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(if (expanded) 180f else 0f)
                )
            }
        }
    }
}

@Composable
private fun CompactReleaseRow(item: String, accent: Color, muted: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            Modifier
                .padding(top = 7.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(if (muted) scheme.outlineVariant else accent.copy(alpha = 0.9f))
        )
        Text(
            text = item,
            style = MaterialTheme.typography.bodyMedium,
            color = if (muted) scheme.onSurfaceVariant else scheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ReleaseSectionCard(section: ReleaseNoteSection) {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHeroGradient.current.lastOrNull() ?: scheme.primary
    val previous = section.previous
    val tint = if (previous) scheme.outlineVariant else accent
    val (ambient, spot) = softShadowColors()
    var expanded by remember(section.heading) { mutableStateOf(!previous) }
    val shape = RoundedCornerShape(18.dp)

    Surface(
        shape = shape,
        color = if (previous) {
            scheme.surfaceContainerLow.copy(alpha = 0.55f)
        } else {
            scheme.surfaceContainerLow.copy(alpha = 0.90f)
        },
        border = BorderStroke(1.dp, glassBorderColor()),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (previous) 4.dp else 8.dp,
                shape = shape,
                ambientColor = ambient,
                spotColor = spot
            )
    ) {
        Column {
            // Garis aksen tipis di kepala kartu.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(tint, tint.copy(alpha = 0.12f))
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (previous) Modifier.clickable { expanded = !expanded } else Modifier)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            if (previous) {
                                scheme.surfaceContainerHigh
                            } else {
                                accent.copy(alpha = 0.16f)
                            }
                        )
                        .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (previous) Icons.Outlined.History else Icons.Outlined.SystemUpdate,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(Modifier.weight(1f)) {
                    Text(
                        text = section.heading ?: stringResource(R.string.about_release_notes),
                        style = if (previous) {
                            MaterialTheme.typography.labelLarge
                        } else {
                            MaterialTheme.typography.titleSmall
                        },
                        fontWeight = if (previous) FontWeight.Medium else FontWeight.Bold,
                        color = if (previous) scheme.onSurfaceVariant else scheme.onSurface
                    )
                }

                section.version?.let { version ->
                    Surface(
                        shape = CircleShape,
                        color = if (previous) {
                            scheme.surfaceContainerHigh
                        } else {
                            accent.copy(alpha = 0.14f)
                        },
                        contentColor = tint
                    ) {
                        Text(
                            text = version,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (previous) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(if (expanded) 180f else 0f)
                    )
                }
            }

            if (expanded) {
                HorizontalDivider(color = glassBorderColor())
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    section.items.forEachIndexed { index, item ->
                        ReleaseNoteRow(
                            item = item,
                            previous = previous,
                            accent = tint,
                            showLine = index != section.items.lastIndex
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReleaseNoteRow(
    item: String,
    previous: Boolean,
    accent: Color,
    showLine: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .width(12.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (showLine) {
                Box(
                    Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .padding(top = 10.dp)
                        .background(accent.copy(alpha = 0.22f))
                )
            }
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (previous) Color.Transparent else accent)
                    .border(
                        1.dp,
                        accent.copy(alpha = if (previous) 0.55f else 0.35f),
                        CircleShape
                    )
            )
        }
        Text(
            text = item,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (previous) FontWeight.Normal else FontWeight.Medium,
            color = if (previous) scheme.onSurfaceVariant else scheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
