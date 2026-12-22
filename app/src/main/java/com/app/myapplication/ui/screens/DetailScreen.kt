package com.app.myapplication.ui.screens

import android.text.format.DateFormat as AndroidDateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import com.app.myapplication.R
import com.app.myapplication.data.PaymentRecord
import com.app.myapplication.domain.CancellationSavings
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.ReminderPlan
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.PriceChange
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.design.charts.PriceSparkline
import com.app.myapplication.ui.design.components.AppButton
import com.app.myapplication.ui.design.components.AppButtonStyle
import com.app.myapplication.ui.design.components.AppChip
import com.app.myapplication.ui.design.components.AppDialog
import com.app.myapplication.ui.design.components.CategoryBadge
import com.app.myapplication.ui.design.components.SkeletonList
import com.app.myapplication.ui.design.components.SwitchRow
import com.app.myapplication.ui.design.components.UrgencyPill
import com.app.myapplication.ui.design.components.formatDate
import com.app.myapplication.ui.design.components.recurrenceLabel
import com.app.myapplication.ui.design.effects.AnimatedAmount
import com.app.myapplication.ui.design.effects.GlassCard
import com.app.myapplication.ui.design.effects.GlassTopBar
import com.app.myapplication.ui.design.effects.SuccessBurst
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.Layout
import com.app.myapplication.ui.design.theme.dockClearanceWithInsets
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.toColor
import dev.chrisbanes.haze.HazeState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    vm: AppViewModel,
    itemId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenDuplicate: (Long) -> Unit,
    hazeState: HazeState? = null,
    inPane: Boolean = false
) {
    val itemFlow = remember(itemId) { vm.repo.itemById(itemId) }
    val item by itemFlow.collectAsState(initial = null)
    val payments by remember(itemId) { vm.paymentHistoryFor(itemId) }.collectAsState(initial = emptyList())
    val tokens = AppTheme.tokens
    val haptics = LocalHapticFeedback.current
    val loadingDesc = stringResource(R.string.a11y_detail_loading)
    val backLabel = stringResource(R.string.back_label)
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { ConfigurationCompat.getLocales(configuration).get(0) ?: Locale.ROOT }
    val is24Hour = remember { AndroidDateFormat.is24HourFormat(context) }

    var confirmDelete by rememberSaveable(itemId) { mutableStateOf(false) }
    var showCancelDialog by rememberSaveable(itemId) { mutableStateOf(false) }
    var selectedReason by rememberSaveable(itemId) { mutableStateOf<String?>(null) }
    var burst by remember { mutableStateOf(false) }
    var priceSummary by remember(itemId) { mutableStateOf<PriceChange.Summary?>(null) }
    LaunchedEffect(itemId) {
        priceSummary = runCatching { vm.loadPriceSummary(itemId) }.getOrNull()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val current = item
        if (current == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = Spacing.md)
                    .semantics { contentDescription = loadingDesc }
            ) {
                GlassTopBar(
                    hazeState = hazeState,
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
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = if (inPane) Spacing.md else Spacing.lg,
                end = if (inPane) Spacing.md else Spacing.lg,
                top = Spacing.xs,
                bottom = if (inPane) Spacing.xxl else dockClearanceWithInsets()
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            item(key = "topbar") {
                GlassTopBar(
                    hazeState = hazeState,
                    title = stringResource(R.string.details_title),
                    onBack = onBack,
                    backContentDescription = backLabel
                ) {
                    CategoryBadge(current.category)
                }
            }
            item(key = "hero") {
                Column(modifier = Modifier.padding(top = Spacing.xs)) {
                    Text(
                        text = recurrenceLabel(current.recurrence) +
                            if (current.recurrence.name == "CUSTOM_DAYS") {
                                " " + stringResource(R.string.custom_days_suffix, current.customDays ?: 0)
                            } else "",
                        style = AppTheme.type.overline,
                        color = tokens.primary.toColor()
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    Text(
                        text = current.name,
                        style = AppTheme.type.displaySmall,
                        color = tokens.onBackground.toColor()
                    )
                    if (current.costMinor > 0) {
                        Spacer(Modifier.height(Spacing.xs))
                        AnimatedAmount(
                            minor = current.costMinor,
                            currencyCode = current.currencyCode,
                            style = AppTheme.type.moneyLarge,
                            color = tokens.primary.toColor()
                        )
                    }
                    Spacer(Modifier.height(Spacing.sm))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        UrgencyPill(current)
                        Text(
                            text = formatDate(current.nextRenewalEpochDay),
                            style = AppTheme.type.bodyMedium,
                            color = tokens.muted.toColor()
                        )
                    }
                }
            }
            val summary = priceSummary
            if (summary != null && summary.previousMinor != null && summary.hasChanged && current.costMinor > 0) {
                item(key = "price") {
                    PriceSummaryCard(current.currencyCode, summary)
                }
            }
            item(key = "details") {
                val rows = buildList {
                    add(
                        stringResource(R.string.cost_label) to
                            if (current.costMinor > 0) MoneyUtils.format(current.costMinor, current.currencyCode) else stringResource(R.string.free_label)
                    )
                    add(
                        stringResource(R.string.next_date_label) to
                            formatDate(current.nextRenewalEpochDay) + " \u00B7 " + relativeText(DateUtils.daysUntil(current.nextRenewalDate))
                    )
                    add(stringResource(R.string.started_label) to formatDate(current.startEpochDay))
                    val leadLabels = current.reminderLeads.sorted().map { days ->
                        if (days == 0) {
                            stringResource(R.string.lead_on_day)
                        } else {
                            pluralStringResource(R.plurals.days_count, days, days)
                        }
                    }
                    add(
                        stringResource(R.string.reminder_section_label) to
                            ReminderPlan.formatTime(current.reminderTimeMinutes, is24Hour, locale) +
                            " \u00B7 " + leadLabels.joinToString(", ")
                    )
                    add(
                        stringResource(R.string.status_label) to when {
                            current.isCancelled -> stringResource(R.string.cancelled_label)
                            current.isActive -> stringResource(R.string.active_label)
                            else -> stringResource(R.string.paused_label)
                        }
                    )
                    current.cancelledAtEpochDay?.let { day ->
                        add(stringResource(R.string.cancelled_on_label) to formatDate(day))
                    }
                    current.cancelReason?.let { key ->
                        add(stringResource(R.string.cancel_reason_label) to cancelReasonLabel(key))
                    }
                    if (!current.notes.isNullOrBlank()) {
                        add(stringResource(R.string.notes_label) to (current.notes ?: ""))
                    }
                    if (current.templateKey != null) {
                        add(stringResource(R.string.template_label) to (current.templateKey ?: ""))
                    }
                }
                DetailInfoCard(rows)
            }
            item(key = "payments") {
                PaymentHistoryCard(payments)
            }
            item(key = "switch") {
                val activeSwitchDesc = stringResource(R.string.a11y_active_switch)
                GlassCard(hazeState = null, shape = AppTheme.shapes.lgShape) {
                    SwitchRow(
                        title = stringResource(R.string.active_switch_title),
                        subtitle = if (current.isActive) {
                            stringResource(R.string.reminders_on_body)
                        } else {
                            stringResource(R.string.paused_no_reminders_body)
                        },
                        checked = current.isActive,
                        onCheckedChange = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            vm.toggleActive(current)
                        },
                        icon = AppIcons.Bell,
                        modifier = Modifier.semantics { contentDescription = activeSwitchDesc }
                    )
                }
            }
            item(key = "actions") {
                ActionsCard(
                    item = current,
                    onMarkPaid = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        vm.markPaid(current)
                        burst = true
                    },
                    onSnooze = { days ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        vm.snooze(current, days)
                    },
                    onCancel = { selectedReason = null; showCancelDialog = true },
                    onEdit = { onEdit(current.id) },
                    onDuplicate = { vm.duplicate(current, onOpenDuplicate) },
                    onDelete = { confirmDelete = true }
                )
            }
        }
        SuccessBurst(
            visible = burst,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 96.dp),
            onFinished = { burst = false }
        )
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
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    vm.cancel(current, selectedReason)
                }
            },
            onDismiss = { showCancelDialog = false },
            dismissLabel = stringResource(R.string.keep_label),
            destructive = true,
            icon = AppIcons.Close,
            extraContent = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CancellationSavings.ALL_REASONS.forEach { reasonKey ->
                        AppChip(
                            label = cancelReasonLabel(reasonKey),
                            selected = selectedReason == reasonKey,
                            onClick = { selectedReason = if (selectedReason == reasonKey) null else reasonKey }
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
private fun relativeText(days: Long): String =
    com.app.myapplication.ui.design.components.relativeLabel(days)

@Composable
private fun DetailInfoCard(rows: List<Pair<String, String>>) {
    val tokens = AppTheme.tokens
    val stackRows = LocalDensity.current.fontScale >= 1.5f
    GlassCard(
        hazeState = null,
        shape = AppTheme.shapes.xlShape,
        contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.xxs)
    ) {
        rows.forEachIndexed { index, (label, value) ->
            if (stackRows) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp)
                ) {
                    Text(
                        text = label,
                        style = AppTheme.type.bodyMedium,
                        color = tokens.muted.toColor()
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = value,
                        style = AppTheme.type.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.onSurface.toColor()
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.weight(0.4f),
                        style = AppTheme.type.bodyMedium,
                        color = tokens.muted.toColor()
                    )
                    Spacer(Modifier.width(Spacing.md))
                    Text(
                        text = value,
                        modifier = Modifier.weight(0.6f),
                        style = AppTheme.type.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.onSurface.toColor(),
                        textAlign = TextAlign.End
                    )
                }
            }
            if (index != rows.lastIndex) {
                HorizontalDivider(color = tokens.outlineSoft.toColor())
            }
        }
    }
}

/** Locale-aware paid-at timestamp formatter shared by Detail and Insights payment history. */
@Composable
internal fun rememberPaymentTimestampFormatter(): (Long) -> String {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { ConfigurationCompat.getLocales(configuration).get(0) ?: Locale.ROOT }
    return remember(locale) {
        val dateFormat = AndroidDateFormat.getMediumDateFormat(context)
        val timeFormat = AndroidDateFormat.getTimeFormat(context)
        val formatter: (Long) -> String = { epochMs ->
            val date = java.util.Date(epochMs)
            dateFormat.format(date) + " \u00B7 " + timeFormat.format(date)
        }
        formatter
    }
}

@Composable
private fun PaymentHistoryCard(payments: List<PaymentRecord>) {
    val tokens = AppTheme.tokens
    val formatTimestamp = rememberPaymentTimestampFormatter()
    GlassCard(
        hazeState = null,
        shape = AppTheme.shapes.lgShape,
        contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.md)
    ) {
        Text(
            text = stringResource(R.string.payment_history_title),
            style = AppTheme.type.titleSmall,
            color = tokens.onSurface.toColor()
        )
        Spacer(Modifier.height(Spacing.xs))
        if (payments.isEmpty()) {
            Text(
                text = stringResource(R.string.payment_history_empty),
                style = AppTheme.type.bodySmall,
                color = tokens.muted.toColor()
            )
        } else {
            payments.forEachIndexed { index, record ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = MoneyUtils.format(record.amountMinor, record.currencyCode),
                            style = AppTheme.type.money,
                            color = tokens.onSurface.toColor(),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(Spacing.sm))
                        Text(
                            text = stringResource(R.string.payment_due_on, formatDate(record.dueEpochDay)),
                            style = AppTheme.type.bodySmall,
                            color = tokens.muted.toColor(),
                            textAlign = TextAlign.End
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = formatTimestamp(record.paidAtEpochMs),
                        style = AppTheme.type.bodySmall,
                        color = tokens.muted.toColor()
                    )
                }
                if (index != payments.lastIndex) {
                    HorizontalDivider(color = tokens.outlineSoft.toColor())
                }
            }
        }
    }
}

@Composable
private fun PriceSummaryCard(currencyCode: String, summary: PriceChange.Summary) {
    val tokens = AppTheme.tokens
    val previous = summary.previousMinor ?: return
    val pct = summary.percentChangeFromPrevious
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val locale = androidx.core.os.ConfigurationCompat.getLocales(configuration).get(0) ?: Locale.ROOT
    val pctText = if (pct != null) {
        " (" + String.format(locale, "%+.0f%%", pct) + ")"
    } else {
        ""
    }
    val label = if (summary.hasIncreased) stringResource(R.string.price_up_label) else stringResource(R.string.price_down_label)
    val color = if (summary.hasIncreased) tokens.error.toColor() else tokens.success.toColor()
    GlassCard(hazeState = null, shape = AppTheme.shapes.lgShape) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = AppTheme.type.titleSmall, color = color)
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(
                        R.string.price_was_now,
                        MoneyUtils.format(previous, currencyCode),
                        MoneyUtils.format(summary.currentMinor, currencyCode),
                        pctText
                    ),
                    style = AppTheme.type.bodySmall,
                    color = tokens.muted.toColor()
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
    item: com.app.myapplication.data.RenewalItem,
    onMarkPaid: () -> Unit,
    onSnooze: (Int) -> Unit,
    onCancel: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = AppTheme.tokens
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text = stringResource(R.string.detail_actions),
            style = AppTheme.type.titleSmall,
            color = tokens.muted.toColor()
        )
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
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (item.isActive) {
            AppButton(
                label = if (item.category.name == "TRIAL") {
                    stringResource(R.string.mark_trial_ended)
                } else {
                    stringResource(R.string.mark_paid)
                },
                onClick = onMarkPaid,
                icon = AppIcons.Check,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                AppButton(
                    label = stringResource(R.string.snooze_1d),
                    onClick = { onSnooze(1) },
                    style = AppButtonStyle.TONAL,
                    modifier = Modifier.weight(1f)
                )
                AppButton(
                    label = stringResource(R.string.snooze_3d),
                    onClick = { onSnooze(3) },
                    style = AppButtonStyle.TONAL,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = stringResource(R.string.snooze_hint),
                style = AppTheme.type.bodySmall,
                color = tokens.muted.toColor()
            )
        }
        if (!item.isCancelled) {
            AppButton(
                label = stringResource(R.string.cancel_subscription_action),
                onClick = onCancel,
                style = AppButtonStyle.OUTLINE,
                modifier = Modifier.fillMaxWidth()
            )
        }
        AppButton(
            label = stringResource(R.string.edit_label),
            onClick = onEdit,
            style = AppButtonStyle.TONAL,
            icon = AppIcons.Edit,
            modifier = Modifier.fillMaxWidth()
        )
        AppButton(
            label = stringResource(R.string.duplicate_action),
            onClick = onDuplicate,
            style = AppButtonStyle.TEXT,
            icon = AppIcons.Copy,
            modifier = Modifier.fillMaxWidth()
        )
        AppButton(
            label = stringResource(R.string.delete_label),
            onClick = onDelete,
            style = AppButtonStyle.DANGER,
            icon = AppIcons.Trash,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
