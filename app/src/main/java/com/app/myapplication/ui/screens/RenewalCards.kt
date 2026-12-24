package com.app.myapplication.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.ui.components.AppButton
import com.app.myapplication.ui.components.AppButtonStyle
import com.app.myapplication.ui.components.IconTile
import com.app.myapplication.ui.components.RenewalCardSurface
import com.app.myapplication.ui.components.UrgencyPill
import com.app.myapplication.ui.components.categoryColorPair
import com.app.myapplication.ui.components.categoryIcon
import com.app.myapplication.ui.components.recurrenceLabel
import com.app.myapplication.ui.components.relativeLabel
import com.app.myapplication.ui.theme.HapticSemantic
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing

/** Peek floor for a collapsed renewal card in the Home stack. */
private val RenewalCardPeek = 80.dp

/**
 * The single renewal row used by Home, Calendar day lists and Search-style results.
 * Opaque tonal Material surface (never glass), 10dp shape, 80dp minimum peek height,
 * wrapping name/amount text and an explicit 48dp Mark paid action.
 */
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
    val colors = MaterialTheme.colorScheme
    val days = DateUtils.daysUntil(item.nextRenewalDate)
    val (container, content) = categoryColorPair(item.category)
    val haptics = RenewalTheme.haptics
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
    RenewalCardSurface(
        modifier = modifier.heightIn(min = RenewalCardPeek),
        selected = selected,
        urgent = item.isActive && days in 0..2,
        inactive = !item.isActive,
        onClickLabel = cardDescription,
        onClick = {
            haptics.perform(HapticSemantic.Selection)
            onClick()
        },
        onLongClick = onLongClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selectionMode) {
                Checkbox(checked = selected, onCheckedChange = null)
                Spacer(Modifier.width(Spacing.xxs))
            }
            IconTile(
                icon = categoryIcon(item.category),
                container = container,
                content = content,
                size = 44.dp
            )
            Spacer(Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.name,
                        style = RenewalTheme.typography.titleSmall,
                        color = if (item.isActive || selected) colors.onSurface else colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(Spacing.xs))
                    UrgencyPill(item)
                }
                Spacer(Modifier.height(Spacing.xxs))
                // Formatted pair resource, never a raw separator concatenation.
                Text(
                    text = stringResource(
                        R.string.meta_pair,
                        recurrenceLabel(item.recurrence),
                        amountText
                    ),
                    style = RenewalTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
        if (onMarkPaid != null && item.isActive && !selectionMode) {
            Spacer(Modifier.height(Spacing.xxs))
            AppButton(
                label = stringResource(R.string.mark_paid),
                onClick = onMarkPaid,
                style = AppButtonStyle.TEXT,
                compact = true,
                modifier = Modifier.align(Alignment.End)
            )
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
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(RenewalTheme.shapes.pillShape)
            .background(colors.surfaceContainerHigh)
            .padding(horizontal = Spacing.xs, vertical = 2.dp)
    ) {
        Text(
            text = count.toString(),
            style = RenewalTheme.typography.labelSmall,
            color = colors.onSurfaceVariant
        )
    }
}
