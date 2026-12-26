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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.ui.theme.HapticSemantic
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.StitchType

/**
 * Stitch list row: 40dp monogram/icon tile, Manrope 14sp bold title, Inter 12sp
 * slate subtitle, optional tabular trailing value and chevron. Enforces a 48dp
 * minimum target, supports long-press multi-select with haptics and exposes the
 * selected state to accessibility services.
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
    titleStyle: TextStyle = StitchType.display(14.sp, FontWeight.Bold, lineHeight = 18.sp, tracking = (-0.1).sp),
    subtitleStyle: TextStyle = StitchType.sans(12.sp, FontWeight.Normal, lineHeight = 16.sp),
    titleMaxLines: Int = 2,
    subtitleMaxLines: Int = 2,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val isSelected = selected
    val haptics = RenewalTheme.haptics
    val interaction = remember { MutableInteractionSource() }
    val clickable = if (onClick != null || onLongClick != null) {
        Modifier
            .renewalPressScale(interaction, enabled = enabled, pressedScale = 0.985f)
            .clip(RenewalTheme.shapes.shape)
            .combinedClickable(
                interactionSource = interaction,
                indication = ripple(color = Stitch.emerald),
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
        !enabled -> Stitch.slate
        isSelected -> Stitch.emeraldInk
        else -> Stitch.ink
    }
    val subtitleColor = if (isSelected) Stitch.emeraldInk else Stitch.slate
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .then(clickable)
            .semantics { if (isSelected) this.selected = true }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when {
            leadingContent != null -> leadingContent()
            leadingIcon != null -> IconMonogram(
                icon = leadingIcon,
                size = 36.dp,
                container = if (isSelected) Stitch.emeraldPill else Stitch.track,
                content = if (isSelected) Stitch.emeraldInk else Stitch.ink,
                iconSize = 19.dp
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = titleStyle,
                color = titleColor,
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrEmpty()) {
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
                style = StitchType.sans(13.sp, FontWeight.SemiBold, lineHeight = 17.sp, tabular = true),
                color = if (isSelected) Stitch.emeraldInk else Stitch.ink,
                maxLines = 1
            )
        }
        trailingContent?.invoke()
        if (showChevron) {
            Icon(
                imageVector = Ms.ChevronRight,
                contentDescription = null,
                tint = Stitch.slate,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
