package com.app.myapplication.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.ui.design.components.AppButton
import com.app.myapplication.ui.design.components.AppButtonStyle
import com.app.myapplication.ui.design.components.IconTile
import com.app.myapplication.ui.design.components.UrgencyPill
import com.app.myapplication.ui.design.components.categoryColorPair
import com.app.myapplication.ui.design.components.recurrenceLabel
import com.app.myapplication.ui.design.components.relativeLabel
import com.app.myapplication.ui.design.effects.glassSurface
import com.app.myapplication.ui.design.effects.pressScale
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.icons.categoryIcon
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.AppThemeFamily
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.blendArgb
import com.app.myapplication.ui.design.theme.toColor

/**
 * The single renewal row used by Home, Calendar day lists and Search-style results.
 * Solid (non blurred) surface so long lists stay cheap; the glass treatment is
 * reserved for chrome and hero moments.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RenewalListCard(
    item: RenewalItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMarkPaid: (() -> Unit)? = null,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    if (AppTheme.theme.family == AppThemeFamily.SYSTEM_GLASS) {
        IosRenewalRow(
            item = item,
            onClick = onClick,
            modifier = modifier,
            onMarkPaid = onMarkPaid,
            selected = selected,
            selectionMode = selectionMode,
            onLongClick = onLongClick
        )
        return
    }
    val tokens = AppTheme.tokens
    val shapes = AppTheme.shapes
    val days = DateUtils.daysUntil(item.nextRenewalDate)
    val (container, content) = categoryColorPair(item.category)
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val shape = shapes.lgShape
    val urgent = item.isActive && days in 0..2
    val customFill = selected || urgent || !item.isActive
    val nameColor = if (item.isActive || selected) tokens.onSurface.toColor() else tokens.muted.toColor()
    val amountText = if (item.costMinor > 0) {
        MoneyUtils.format(item.costMinor, item.currencyCode)
    } else {
        stringResource(R.string.free_label)
    }
    val cardDescription = stringResource(
        R.string.a11y_card_summary,
        item.name,
        relativeLabel(days),
        amountText
    )
    val base = modifier
        .fillMaxWidth()
        .pressScale(interaction)
        .then(
            if (customFill) {
                val borderColor = when {
                    selected -> tokens.primary.toColor()
                    urgent -> tokens.error.toColor()
                    else -> tokens.outlineSoft.toColor()
                }
                val background = when {
                    selected -> tokens.primaryContainer.toColor()
                    !item.isActive -> tokens.inset.toColor()
                    else -> blendArgb(tokens.surface, tokens.error, 0.07f).toColor()
                }
                Modifier
                    .clip(shape)
                    .background(background)
                    .border(if (selected || urgent) 1.5.dp else 1.dp, borderColor, shape)
            } else {
                // Effect-aware list surface (cheap, unblurred) so the selected effect
                // still reads on long lists without per-row haze cost.
                Modifier.glassSurface(
                    hazeState = null,
                    shape = shape,
                    elevation = 0.dp
                )
            }
        )
        .combinedClickable(
            interactionSource = interaction,
            indication = ripple(color = tokens.primary.toColor()),
            role = Role.Button,
            onClickLabel = cardDescription,
            onLongClick = onLongClick?.let { action ->
                {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    action()
                }
            }
        ) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        }
        .padding(horizontal = 16.dp, vertical = 14.dp)
    Row(
        modifier = base,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            Icon(
                imageVector = if (selected) AppIcons.CheckCircle else AppIcons.Circle,
                contentDescription = null,
                tint = if (selected) tokens.primary.toColor() else tokens.muted.toColor(),
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
        }
        IconTile(icon = categoryIcon(item.category), container = container, content = content, size = 46)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = AppTheme.type.titleSmall,
                color = nameColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(Spacing.xxs))
            // One wrapping line ("Monthly · £11.99") instead of adjacent fixed-width cells so a
            // wide trailing action ("Mark paid") can never clip the amount ("Fre").
            Text(
                text = recurrenceLabel(item.recurrence) + " \u00B7 " + amountText,
                style = AppTheme.type.bodySmall,
                color = tokens.muted.toColor(),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(Spacing.sm))
        Column(horizontalAlignment = Alignment.End) {
            UrgencyPill(item)
            if (onMarkPaid != null && item.isActive && !selectionMode) {
                Spacer(Modifier.height(8.dp))
                AppButton(
                    label = stringResource(R.string.mark_paid),
                    onClick = onMarkPaid,
                    style = AppButtonStyle.TEXT,
                    compact = true
                )
            }
        }
    }
}

/** Localized label for a stored cancellation reason key. */
@Composable
fun cancelReasonLabel(reasonKey: String): String = stringResource(
    when (reasonKey) {
        com.app.myapplication.domain.CancellationSavings.REASON_TOO_EXPENSIVE -> R.string.cancel_reason_too_expensive
        com.app.myapplication.domain.CancellationSavings.REASON_NOT_USED -> R.string.cancel_reason_not_used
        com.app.myapplication.domain.CancellationSavings.REASON_TRIAL_ENDED -> R.string.cancel_reason_trial_ended
        com.app.myapplication.domain.CancellationSavings.REASON_SWITCHED -> R.string.cancel_reason_switched
        else -> R.string.cancel_reason_other
    }
)

/** Small count capsule used beside section headings. */
@Composable
fun CountPill(count: Int, modifier: Modifier = Modifier) {
    val tokens = AppTheme.tokens
    Box(
        modifier = modifier
            .clip(AppTheme.shapes.pill)
            .background(tokens.surfaceHigh.toColor())
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = count.toString(),
            style = AppTheme.type.labelSmall,
            color = tokens.muted.toColor()
        )
    }
}


/**
 * Native-style grouped list row for the SYSTEM_GLASS family: 44dp+ cell, compact rounded
 * leading glyph, title + secondary line, trailing status/action and a chevron.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IosRenewalRow(
    item: RenewalItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMarkPaid: (() -> Unit)? = null,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    val tokens = AppTheme.tokens
    val days = DateUtils.daysUntil(item.nextRenewalDate)
    val (container, content) = categoryColorPair(item.category)
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val shape = AppTheme.shapes.smShape
    val amountText = if (item.costMinor > 0) {
        MoneyUtils.format(item.costMinor, item.currencyCode)
    } else {
        stringResource(R.string.free_label)
    }
    val description = stringResource(R.string.a11y_card_summary, item.name, relativeLabel(days), amountText)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (selected) {
                    Modifier
                        .clip(shape)
                        .background(tokens.primaryContainer.toColor())
                        .border(1.dp, tokens.primary.toColor(), shape)
                } else {
                    Modifier.glassSurface(hazeState = null, shape = shape, elevation = 0.dp)
                }
            )
            .combinedClickable(
                interactionSource = interaction,
                indication = ripple(color = tokens.primary.toColor()),
                role = Role.Button,
                onClickLabel = description,
                onLongClick = onLongClick?.let { action ->
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        action()
                    }
                }
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .heightIn(min = 48.dp)
            .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            androidx.compose.material3.Icon(
                imageVector = if (selected) AppIcons.CheckCircle else AppIcons.Circle,
                contentDescription = null,
                tint = if (selected) tokens.primary.toColor() else tokens.muted.toColor(),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(container),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Icon(
                imageVector = categoryIcon(item.category),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = AppTheme.type.bodyLarge,
                color = if (item.isActive) tokens.onSurface.toColor() else tokens.muted.toColor(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                text = recurrenceLabel(item.recurrence) + " \u00B7 " + amountText,
                style = AppTheme.type.bodySmall,
                color = tokens.muted.toColor(),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (!item.isActive) {
                    stringResource(if (item.isCancelled) R.string.cancelled_label else R.string.paused_label)
                } else {
                    relativeLabel(days)
                },
                style = AppTheme.type.bodySmall,
                color = when {
                    !item.isActive -> tokens.muted.toColor()
                    days in 0..2 -> tokens.error.toColor()
                    else -> tokens.muted.toColor()
                },
                maxLines = 1
            )
            if (onMarkPaid != null && item.isActive && !selectionMode) {
                val checkInteraction = remember { MutableInteractionSource() }
                Text(
                    text = stringResource(R.string.mark_paid),
                    style = AppTheme.type.labelMedium,
                    color = tokens.primary.toColor(),
                    modifier = Modifier
                        .clip(shape)
                        .clickable(
                            interactionSource = checkInteraction,
                            indication = ripple(bounded = false, color = tokens.primary.toColor()),
                            onClick = onMarkPaid
                        )
                        .padding(vertical = 4.dp, horizontal = 6.dp)
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        androidx.compose.material3.Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            tint = tokens.muted.toColor().copy(alpha = 0.55f),
            modifier = Modifier.size(14.dp)
        )
    }
}

