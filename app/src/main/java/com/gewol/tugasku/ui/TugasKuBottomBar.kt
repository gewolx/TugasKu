package com.gewol.tugasku.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gewol.tugasku.R

enum class TugasKuTab(
    val labelRes: Int,
    val iconOff: ImageVector,
    val iconOn: ImageVector,
) {
    TUGAS(R.string.nav_tasks, Icons.AutoMirrored.Outlined.Assignment, Icons.AutoMirrored.Filled.Assignment),
    KALENDER(R.string.calendar, Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    AI(R.string.nav_ai, Icons.Outlined.AutoAwesome, Icons.Filled.AutoAwesome),
    STATS(R.string.stats_title, Icons.Outlined.BarChart, Icons.Filled.BarChart),
    PENGATURAN(R.string.settings_title, Icons.Outlined.Settings, Icons.Filled.Settings),
}

/**
 * Bottom bar melayang berbentuk kapsul kaca: ikon + label ringkas dengan sorotan pill lembut
 * untuk tab aktif. Letakkan di dalam Box dengan Modifier.align(BottomCenter).
 */
@Composable
fun TugasKuBottomBar(
    selected: TugasKuTab,
    onSelect: (TugasKuTab) -> Unit,
    modifier: Modifier = Modifier,
    badges: Map<TugasKuTab, Int> = emptyMap(),
) {
    val (ambient, spot) = softShadowColors()
    val shape = RoundedCornerShape(32.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 12.dp)
            .shadow(elevation = 14.dp, shape = shape, ambientColor = ambient, spotColor = spot),
        shape = shape,
        color = glassSurfaceColor(0.94f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = glassBorder(),
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TugasKuTab.entries.forEach { tab ->
                TabItem(
                    tab = tab,
                    isSelected = tab == selected,
                    badgeCount = badges[tab] ?: 0,
                    onClick = { onSelect(tab) },
                )
            }
        }
    }
}

@Composable
private fun RowScope.TabItem(
    tab: TugasKuTab,
    isSelected: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val sel = selectedAccent()
    val bg by animateColorAsState(
        targetValue = if (isSelected) sel.copy(alpha = 0.16f) else Color.Transparent,
        animationSpec = tween(220),
        label = "tabBg",
    )
    val tint by animateColorAsState(
        targetValue = if (isSelected) sel else scheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "tabTint",
    )
    val label = stringResource(tab.labelRes)
    val pillShape = RoundedCornerShape(26.dp)

    Column(
        modifier = Modifier
            .weight(1f)
            .clip(pillShape)
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics {
                this.selected = isSelected
                contentDescription = label
            }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        BadgedBox(
            badge = {
                if (badgeCount > 0) {
                    Badge(
                        containerColor = scheme.error,
                        contentColor = scheme.onError,
                    ) {
                        Text(
                            if (badgeCount > 99) "99+" else "$badgeCount",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        ) {
            Icon(
                imageVector = if (isSelected) tab.iconOn else tab.iconOff,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(21.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
