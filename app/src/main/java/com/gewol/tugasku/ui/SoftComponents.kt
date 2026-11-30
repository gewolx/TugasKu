package com.gewol.tugasku.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** Tombol timbul dengan sudut 10.dp dan kilau teal lembut. */
@Composable
fun SoftButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val (ambient, spot) = softShadowColors()
    val shape = RoundedCornerShape(10.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 500f),
        label = "softButtonScale"
    )
    val shadowDp by animateDpAsState(
        targetValue = if (pressed) 2.dp else 6.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "softButtonShadow"
    )
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(shadowDp, shape, ambientColor = ambient, spotColor = spot),
        enabled = enabled,
        shape = shape,
        border = BorderStroke(1.dp, glassBorderColor()),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = glassSurfaceColor(),
            contentColor = scheme.onPrimaryContainer
        ),
        interactionSource = interactionSource,
        content = content
    )
}

/** Chip pilihan berbentuk pill dengan kedalaman lembut. */
@Composable
fun ChoiceChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val (ambient, spot) = softShadowColors()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 500f),
        label = "choiceChipScale"
    )
    val elevation by animateDpAsState(
        targetValue = when {
            pressed -> 1.dp
            selected -> 2.dp
            else -> 6.dp
        },
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "choiceChipShadow"
    )
    androidx.compose.material3.FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier
            .heightIn(min = 42.dp)
            .widthIn(min = 92.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = elevation,
                shape = RoundedCornerShape(50),
                ambientColor = ambient,
                spotColor = spot
            ),
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(50),
        interactionSource = interactionSource,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = glassSurfaceColor(),
            labelColor = scheme.onSurface,
            selectedContainerColor = scheme.primaryContainer,
            selectedLabelColor = scheme.onPrimaryContainer,
            disabledContainerColor = scheme.surfaceContainerLow,
            disabledLabelColor = scheme.onSurfaceVariant
        ),
        border = null
    )
}

/** Chip aksi (bukan pilihan) dengan gaya soft yang sama. */
@Composable
fun SoftAssistChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val (ambient, spot) = softShadowColors()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 500f),
        label = "assistChipScale"
    )
    val elevation by animateDpAsState(
        targetValue = if (pressed) 2.dp else 6.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "assistChipShadow"
    )
    AssistChip(
        onClick = onClick,
        label = label,
        modifier = modifier
            .heightIn(min = 42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(elevation, RoundedCornerShape(50), ambientColor = ambient, spotColor = spot),
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(50),
        interactionSource = interactionSource,
        colors = AssistChipDefaults.assistChipColors(
            containerColor = glassSurfaceColor(),
            labelColor = scheme.onSurface,
            leadingIconContentColor = scheme.primary,
            trailingIconContentColor = scheme.primary,
            disabledContainerColor = scheme.surfaceContainerLow,
            disabledLabelColor = scheme.onSurfaceVariant
        ),
        border = null
    )
}
