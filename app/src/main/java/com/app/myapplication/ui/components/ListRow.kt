package com.app.myapplication.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.app.myapplication.ui.theme.HapticSemantic
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing

/**
 * Generic tappable row: optional leading visual, title/subtitle, trailing slot and
 * chevron. Enforces the 48dp minimum target and the flat 4dp rhythm. Optional
 * `onLongClick` enters multi-select with long-press haptics, and `selected` exposes
 * the selection state to accessibility services. Callers can lift the default
 * 2-line limits with [titleMaxLines]/[subtitleMaxLines] when rows must wrap freely.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingText: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    showChevron: Boolean = false,
    enabled: Boolean = true,
    selected: Boolean = false,
    minHeight: Dp = Layout.touchTarget,
    titleStyle: TextStyle = RenewalTheme.typography.titleSmall,
    subtitleStyle: TextStyle = RenewalTheme.typography.bodySmall,
    titleMaxLines: Int = 2,
    subtitleMaxLines: Int = 2,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val isSelected = selected
    val haptics = RenewalTheme.haptics
    val interaction = remember { MutableInteractionSource() }
    val clickable = if (onClick != null || onLongClick != null) {
        Modifier
            .renewalPressScale(interaction, enabled = enabled, pressedScale = 0.985f)
            .clip(RenewalTheme.shapes.shape)
            .combinedClickable(
                interactionSource = interaction,
                indication = ripple(color = colors.primary),
                enabled = enabled,
                role = Role.Button,
                onClick = { onClick?.invoke() },
                onLongClick = onLongClick?.let { action ->
                    {
                        haptics.perform(HapticSemantic.LongPress)
                        action()
                    }
                }
            )
    } else {
        Modifier
    }
    val titleColor = when {
        !enabled -> colors.onSurfaceVariant
        isSelected -> colors.onPrimaryContainer
        else -> colors.onSurface
    }
    val subtitleColor = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .then(clickable)
            .semantics { if (isSelected) this.selected = true }
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        when {
            leadingContent != null -> leadingContent()
            leadingIcon != null -> IconTile(icon = leadingIcon)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = titleStyle,
                color = titleColor,
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrEmpty()) {
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    text = subtitle,
                    style = subtitleStyle,
                    color = subtitleColor,
                    maxLines = subtitleMaxLines,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = RenewalTheme.typography.labelMedium,
                color = colors.primary,
                maxLines = 1
            )
        }
        trailingContent?.invoke()
        if (showChevron) {
            Icon(
                imageVector = AppIcons.ChevronRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
