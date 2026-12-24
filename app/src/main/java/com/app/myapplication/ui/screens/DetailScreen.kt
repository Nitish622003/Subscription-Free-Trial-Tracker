package com.app.myapplication.ui.screens

import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat as AndroidDateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.myapplication.R
import com.app.myapplication.data.PaymentRecord
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.CancellationSavings
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.PriceChange
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.ReminderPlan
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.AppButton
import com.app.myapplication.ui.components.AppButtonStyle
import com.app.myapplication.ui.components.AppCard
import com.app.myapplication.ui.components.AppDialog
import com.app.myapplication.ui.components.AppFilterChip
import com.app.myapplication.ui.components.AppIcons
import com.app.myapplication.ui.components.AppTopBar
import com.app.myapplication.ui.components.CategoryBadge
import com.app.myapplication.ui.components.ListRow
import com.app.myapplication.ui.components.PriceSparkline
import com.app.myapplication.ui.components.SkeletonList
import com.app.myapplication.ui.components.SwitchRow
import com.app.myapplication.ui.components.UrgencyPill
import com.app.myapplication.ui.components.formatDate
import com.app.myapplication.ui.components.recurrenceLabel
import com.app.myapplication.ui.components.relativeLabel
import com.app.myapplication.ui.theme.HapticSemantic
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.toColor
import com.app.myapplication.ui.theme.withTnum
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    vm: AppViewModel,
    itemId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenDuplicate: (Long) -> Unit,
    inPane: Boolean = false
) {
    val itemFlow = remember(itemId) { vm.repo.itemById(itemId) }
    val item by itemFlow.collectAsStateWithLifecycle(initialValue = null)
    val payments by remember(itemId) { vm.paymentHistoryFor(itemId) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val haptics = RenewalTheme.haptics
    val loadingDesc = stringResource(R.string.a11y_detail_loading)
    val backLabel = stringResource(R.string.back_label)
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { ConfigurationCompat.getLocales(configuration).get(0) ?: Locale.ROOT }
    val is24Hour = remember { AndroidDateFormat.is24HourFormat(context) }

    var confirmDelete by rememberSaveable(itemId) { mutableStateOf(false) }
    var showCancelDialog by rememberSaveable(itemId) { mutableStateOf(false) }
    var selectedReason by rememberSaveable(itemId) { mutableStateOf<String?>(null) }
    var priceSummary by remember(itemId) { mutableStateOf<PriceChange.Summary?>(null) }
    LaunchedEffect(itemId) {
        priceSummary = runCatching { vm.loadPriceSummary(itemId) }.getOrNull()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (inPane) Modifier else Modifier.navigationBarsPadding())
    ) {
        val current = item
        if (current == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Layout.edge)
                    .semantics { contentDescription = loadingDesc }
            ) {
                AppTopBar(
                    title = stringResource(R.string.details_title),
                    onBack = onBack,
                    backContentDescription = backLabel
                )
                Spacer(Modifier.height(Spacing.md))
                SkeletonList(count = 3)
            }
            return@Box
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = if (inPane) Spacing.md else Layout.edge,
                end = if (inPane) Spacing.md else Layout.edge,
                top = Spacing.xs,
                bottom = Spacing.xxl
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            item(key = "topbar", contentType = "topbar") {
                AppTopBar(
                    title = stringResource(R.string.details_title),
                    onBack = onBack,
                    backContentDescription = backLabel,
                    actions = { CategoryBadge(current.category) }
                )
            }
            item(key = "hero", contentType = "hero") {
                DetailHero(current)
            }
            val summary = priceSummary
            if (summary != null && summary.previousMinor != null && summary.hasChanged && current.costMinor > 0) {
                item(key = "price", contentType = "card") {
                    PriceSummaryCard(current.currencyCode, summary)
                }
            }
            item(key = "details", contentType = "card") {
                val rows = buildList {
                    add(
                        DetailInfoRow(
                            label = stringResource(R.string.cost_label),
                            value = if (current.costMinor > 0) {
                                MoneyUtils.format(current.costMinor, current.currencyCode)
                            } else {
                                stringResource(R.string.free_label)
                            },
                            emphasize = true
                        )
                    )
                    add(
                        DetailInfoRow(
                            label = stringResource(R.string.next_date_label),
                            value = stringResource(
                                R.string.meta_pair,
                                formatDate(current.nextRenewalEpochDay),
                                relativeLabel(DateUtils.daysUntil(current.nextRenewalDate))
                            )
                        )
                    )
                    add(DetailInfoRow(stringResource(R.string.started_label), formatDate(current.startEpochDay)))
                    val leadLabels = current.reminderLeads.sorted().map { days ->
                        if (days == 0) {
                            stringResource(R.string.lead_on_day)
                        } else {
                            pluralStringResource(R.plurals.days_count, days, days)
                        }
                    }
                    add(
                        DetailInfoRow(
                            label = stringResource(R.string.reminder_section_label),
                            value = stringResource(
                                R.string.meta_pair,
                                ReminderPlan.formatTime(current.reminderTimeMinutes, is24Hour, locale),
                                leadLabels.joinToString(", ")
                            )
                        )
                    )
                    add(
                        DetailInfoRow(
                            label = stringResource(R.string.status_label),
                            value = when {
                                current.isCancelled -> stringResource(R.string.cancelled_label)
                                current.isActive -> stringResource(R.string.active_label)
                                else -> stringResource(R.string.paused_label)
                            }
                        )
                    )
                    current.cancelledAtEpochDay?.let { day ->
                        add(DetailInfoRow(stringResource(R.string.cancelled_on_label), formatDate(day)))
                    }
                    current.cancelReason?.let { key ->
                        add(DetailInfoRow(stringResource(R.string.cancel_reason_label), cancelReasonLabel(key)))
                    }
                    if (!current.notes.isNullOrBlank()) {
                        add(DetailInfoRow(stringResource(R.string.notes_label), current.notes ?: ""))
                    }
                    if (current.templateKey != null) {
                        add(DetailInfoRow(stringResource(R.string.template_label), current.templateKey ?: ""))
                    }
                }
                DetailInfoCard(rows)
            }
            item(key = "payments", contentType = "card") {
                PaymentHistoryCard(payments)
            }
            item(key = "switch", contentType = "card") {
                val activeSwitchDesc = stringResource(R.string.a11y_active_switch)
                AppCard(
                    modifier = Modifier.semantics { contentDescription = activeSwitchDesc },
                    contentPadding = PaddingValues(horizontal = Spacing.xs, vertical = Spacing.xxs)
                ) {
                    SwitchRow(
                        title = stringResource(R.string.active_switch_title),
                        subtitle = if (current.isActive) {
                            stringResource(R.string.reminders_on_body)
                        } else {
                            stringResource(R.string.paused_no_reminders_body)
                        },
                        checked = current.isActive,
                        onCheckedChange = { checked ->
                            haptics.toggle(checked)
                            vm.toggleActive(current)
                        },
                        icon = AppIcons.Bell
                    )
                }
            }
            item(key = "actions", contentType = "card") {
                ActionsCard(
                    item = current,
                    onMarkPaid = {
                        haptics.perform(HapticSemantic.Confirm)
                        vm.markPaid(current)
                    },
                    onSnooze = { days ->
                        haptics.perform(HapticSemantic.Selection)
                        vm.snooze(current, days)
                    },
                    onCancel = {
                        selectedReason = null
                        showCancelDialog = true
                    },
                    onEdit = { onEdit(current.id) },
                    onDuplicate = { vm.duplicate(current, onOpenDuplicate) },
                    onDelete = { confirmDelete = true }
                )
            }
        }
    }

    if (showCancelDialog) {
        AppDialog(
            title = stringResource(R.string.cancel_dialog_title),
            body = stringResource(R.string.cancel_dialog_body),
            confirmLabel = stringResource(R.string.cancel_confirm_action),
            onConfirm = {
                val current = item
                showCancelDialog = false
                if (current != null) {
                    haptics.perform(HapticSemantic.Destructive)
                    vm.cancel(current, selectedReason)
                }
            },
            onDismiss = { showCancelDialog = false },
            dismissLabel = stringResource(R.string.keep_label),
            destructive = true,
            icon = AppIcons.Close,
            extraContent = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    CancellationSavings.ALL_REASONS.forEach { reasonKey ->
                        AppFilterChip(
                            label = cancelReasonLabel(reasonKey),
                            selected = selectedReason == reasonKey,
                            onClick = {
                                selectedReason = if (selectedReason == reasonKey) null else reasonKey
                            }
                        )
                    }
                }
            }
        )
    }
    if (confirmDelete) {
        AppDialog(
            title = stringResource(R.string.delete_title),
            body = stringResource(R.string.delete_body),
            confirmLabel = stringResource(R.string.delete_label),
            onConfirm = {
                val current = item
                confirmDelete = false
                if (current != null) {
                    haptics.perform(HapticSemantic.Destructive)
                    vm.delete(current)
                    onBack()
                }
            },
            onDismiss = { confirmDelete = false },
            dismissLabel = stringResource(R.string.cancel_label),
            destructive = true,
            icon = AppIcons.Trash
        )
    }
}

@Composable
private fun DetailHero(item: RenewalItem) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.padding(top = Spacing.xs)) {
        val recurrenceText = if (item.recurrence == Recurrence.CUSTOM_DAYS) {
            stringResource(
                R.string.meta_pair,
                recurrenceLabel(item.recurrence),
                stringResource(R.string.custom_days_suffix, item.customDays ?: 0)
            )
        } else {
            recurrenceLabel(item.recurrence)
        }
        Text(
            text = recurrenceText,
            style = RenewalTheme.typography.overline,
            color = colors.primary
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = item.name,
            style = RenewalTheme.typography.displaySmall,
            color = colors.onBackground
        )
        if (item.costMinor > 0) {
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = MoneyUtils.format(item.costMinor, item.currencyCode),
                style = RenewalTheme.typography.moneyLarge,
                color = colors.primary,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 16.sp,
                    maxFontSize = 24.sp,
                    stepSize = 0.5.sp
                )
            )
        }
        Spacer(Modifier.height(Spacing.sm))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            UrgencyPill(item)
            Text(
                text = formatDate(item.nextRenewalEpochDay),
                style = RenewalTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
    }
}

private data class DetailInfoRow(
    val label: String,
    val value: String,
    val emphasize: Boolean = false
)

@Composable
private fun DetailInfoCard(rows: List<DetailInfoRow>) {
    val colors = MaterialTheme.colorScheme
    val stackRows = LocalDensity.current.fontScale >= 1.5f
    AppCard(contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.xxs)) {
        rows.forEachIndexed { index, row ->
            val valueStyle: TextStyle = if (row.emphasize) {
                RenewalTheme.typography.money
            } else {
                RenewalTheme.typography.bodyMedium
            }
            if (stackRows) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Spacing.sm)
                ) {
                    Text(
                        text = row.label,
                        style = RenewalTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = row.value,
                        style = valueStyle.withTnum(),
                        color = colors.onSurface
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = row.label,
                        modifier = Modifier.weight(0.38f),
                        style = RenewalTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(Modifier.width(Spacing.md))
                    Text(
                        text = row.value,
                        modifier = Modifier.weight(0.62f),
                        style = valueStyle.withTnum(),
                        color = colors.onSurface,
                        textAlign = TextAlign.End
                    )
                }
            }
            if (index != rows.lastIndex) {
                HorizontalDivider(color = colors.outlineVariant)
            }
        }
    }
}

/** Locale-aware paid-at timestamp formatter shared by Detail and Insights. */
@Composable
internal fun rememberPaymentTimestampFormatter(): (Long) -> String {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { ConfigurationCompat.getLocales(configuration).get(0) ?: Locale.ROOT }
    val template = stringResource(R.string.meta_pair)
    return remember(locale, template) {
        val dateFormat = AndroidDateFormat.getMediumDateFormat(context)
        val timeFormat = AndroidDateFormat.getTimeFormat(context)
        val formatter: (Long) -> String = { epochMs ->
            val date = java.util.Date(epochMs)
            String.format(locale, template, dateFormat.format(date), timeFormat.format(date))
        }
        formatter
    }
}

@Composable
private fun PaymentHistoryCard(payments: List<PaymentRecord>) {
    val colors = MaterialTheme.colorScheme
    val formatTimestamp = rememberPaymentTimestampFormatter()
    AppCard(contentPadding = PaddingValues(horizontal = Spacing.xxs, vertical = Spacing.xs)) {
        Text(
            text = stringResource(R.string.payment_history_title),
            style = RenewalTheme.typography.titleSmall,
            color = colors.onSurface,
            modifier = Modifier.padding(horizontal = Spacing.md)
        )
        Spacer(Modifier.height(Spacing.xs))
        if (payments.isEmpty()) {
            Text(
                text = stringResource(R.string.payment_history_empty),
                style = RenewalTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
            )
        } else {
            payments.forEachIndexed { index, record ->
                ListRow(
                    title = MoneyUtils.format(record.amountMinor, record.currencyCode),
                    titleStyle = RenewalTheme.typography.money,
                    subtitle = formatTimestamp(record.paidAtEpochMs),
                    trailingContent = {
                        Text(
                            text = stringResource(R.string.payment_due_on, formatDate(record.dueEpochDay)),
                            style = RenewalTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.End
                        )
                    }
                )
                if (index != payments.lastIndex) {
                    HorizontalDivider(color = colors.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun PriceSummaryCard(currencyCode: String, summary: PriceChange.Summary) {
    val colors = MaterialTheme.colorScheme
    val previous = summary.previousMinor ?: return
    val pct = summary.percentChangeFromPrevious
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { ConfigurationCompat.getLocales(configuration).get(0) ?: Locale.ROOT }
    val pctText = if (pct != null) {
        " (" + String.format(locale, "%+.0f%%", pct) + ")"
    } else {
        ""
    }
    val label = if (summary.hasIncreased) stringResource(R.string.price_up_label) else stringResource(R.string.price_down_label)
    val color = if (summary.hasIncreased) colors.error else RenewalTheme.colors.success.toColor()
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = RenewalTheme.typography.titleSmall, color = color)
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(
                        R.string.price_was_now,
                        MoneyUtils.format(previous, currencyCode),
                        MoneyUtils.format(summary.currentMinor, currencyCode),
                        pctText
                    ),
                    style = RenewalTheme.typography.bodySmall.withTnum(),
                    color = colors.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(Spacing.md))
            PriceSparkline(
                points = listOfNotNull(summary.firstMinor, summary.previousMinor, summary.currentMinor),
                modifier = Modifier.size(width = 96.dp, height = 40.dp),
                lineColor = color,
                contentDescription = stringResource(R.string.price_sparkline_desc)
            )
        }
    }
}

@Composable
private fun ActionsCard(
    item: RenewalItem,
    onMarkPaid: () -> Unit,
    onSnooze: (Int) -> Unit,
    onCancel: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    AppCard {
        Text(
            text = stringResource(R.string.detail_actions),
            style = RenewalTheme.typography.titleSmall,
            color = colors.onSurfaceVariant
        )
        Spacer(Modifier.height(Spacing.sm))
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            if (item.isActive && item.category in setOf(RenewalCategory.SUBSCRIPTION, RenewalCategory.TRIAL)) {
                AppButton(
                    label = stringResource(R.string.manage_subscription_action),
                    onClick = {
                        // Opens the user's own subscription list - where they can actually cancel.
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://play.google.com/store/account/subscriptions")
                                )
                            )
                        }
                    },
                    style = AppButtonStyle.OUTLINE,
                    icon = AppIcons.Forward,
                    compact = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (item.isActive) {
                AppButton(
                    label = if (item.category == RenewalCategory.TRIAL) {
                        stringResource(R.string.mark_trial_ended)
                    } else {
                        stringResource(R.string.mark_paid)
                    },
                    onClick = onMarkPaid,
                    icon = AppIcons.Check,
                    compact = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    AppButton(
                        label = stringResource(R.string.snooze_1d),
                        onClick = { onSnooze(1) },
                        style = AppButtonStyle.TONAL,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    AppButton(
                        label = stringResource(R.string.snooze_3d),
                        onClick = { onSnooze(3) },
                        style = AppButtonStyle.TONAL,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = stringResource(R.string.snooze_hint),
                    style = RenewalTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            if (!item.isCancelled) {
                AppButton(
                    label = stringResource(R.string.cancel_subscription_action),
                    onClick = onCancel,
                    style = AppButtonStyle.OUTLINE,
                    compact = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            AppButton(
                label = stringResource(R.string.edit_label),
                onClick = onEdit,
                style = AppButtonStyle.TONAL,
                icon = AppIcons.Edit,
                compact = true,
                modifier = Modifier.fillMaxWidth()
            )
            AppButton(
                label = stringResource(R.string.duplicate_action),
                onClick = onDuplicate,
                style = AppButtonStyle.TEXT,
                icon = AppIcons.Copy,
                compact = true,
                modifier = Modifier.fillMaxWidth()
            )
            AppButton(
                label = stringResource(R.string.delete_label),
                onClick = onDelete,
                style = AppButtonStyle.DANGER,
                icon = AppIcons.Trash,
                compact = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
