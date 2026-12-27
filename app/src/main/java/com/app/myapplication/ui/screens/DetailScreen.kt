package com.app.myapplication.ui.screens

import android.text.format.DateFormat as AndroidDateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.myapplication.R
import com.app.myapplication.data.PaymentRecord
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.CancellationSavings
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.SpendCalculator
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.AppCard
import com.app.myapplication.ui.components.AppDialog
import com.app.myapplication.ui.components.AppTopBar
import com.app.myapplication.ui.components.CircleIconButton
import com.app.myapplication.ui.components.CrimsonPill
import com.app.myapplication.ui.components.EmeraldPill
import com.app.myapplication.ui.components.ListRow
import com.app.myapplication.ui.components.Ms
import com.app.myapplication.ui.components.PriceSparkline
import com.app.myapplication.ui.components.ServiceMonogram
import com.app.myapplication.ui.components.SkeletonList
import com.app.myapplication.ui.components.Stitch
import com.app.myapplication.ui.components.TrackPill
import com.app.myapplication.ui.components.categoryLabel
import com.app.myapplication.ui.components.recurrenceLabel
import com.app.myapplication.ui.components.rememberDateFormatter
import com.app.myapplication.ui.components.rowShape
import com.app.myapplication.ui.theme.AutoSizePresets
import com.app.myapplication.ui.theme.HapticSemantic
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.withTnum
import java.time.LocalDate
import java.util.Locale

private val ENTERTAINMENT_HINTS = listOf(
    "netflix", "spotify", "disney", "hulu", "youtube", "hbo", "apple tv", "paramount", "peacock"
)
private val PRODUCTIVITY_HINTS = listOf(
    "chatgpt", "claude", "notion", "figma", "adobe", "1password", "grammarly"
)
private val CLOUD_HINTS = listOf("icloud", "google one", "dropbox", "onedrive")

/**
 * Stitch Subscription Detail: hero summary card with billing amount and
 * annualized figure, segmented plan-detail rows, optional cancelled-savings
 * banner, sticky bottom action bar and the cancel-with-reason modal.
 */
@Composable
fun DetailScreen(
    vm: AppViewModel,
    itemId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenDuplicate: (Long) -> Unit,
    inPane: Boolean = false,
    onOpenCancelled: () -> Unit = {}
) {
    val itemFlow = remember(itemId) { vm.repo.itemById(itemId) }
    val item by itemFlow.collectAsStateWithLifecycle(initialValue = null)
    val payments by remember(itemId) { vm.paymentHistoryFor(itemId) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val haptics = RenewalTheme.haptics
    val backLabel = stringResource(R.string.back_label)
    val loadingDesc = stringResource(R.string.a11y_detail_loading)
    val edge = if (inPane) Spacing.md else Layout.edge

    var confirmDelete by rememberSaveable(itemId) { mutableStateOf(false) }
    var showCancelDialog by rememberSaveable(itemId) { mutableStateOf(false) }
    var selectedReason by rememberSaveable(itemId) { mutableStateOf<String?>(null) }
    var cancelNote by rememberSaveable(itemId) { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Stitch.canvas)
            .then(if (inPane) Modifier else Modifier.navigationBarsPadding())
    ) {
        val current = item
        if (current == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (inPane) Modifier else Modifier.statusBarsPadding()),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 412.dp)
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .semantics { contentDescription = loadingDesc }
                ) {
                    AppTopBar(
                        title = stringResource(R.string.details_title),
                        onBack = onBack,
                        backContentDescription = backLabel
                    )
                    Spacer(Modifier.height(Spacing.md))
                    Box(modifier = Modifier.padding(horizontal = edge)) {
                        SkeletonList(count = 3)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 412.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .align(Alignment.TopCenter)
                    .then(if (inPane) Modifier else Modifier.statusBarsPadding())
            ) {
                DetailHeader(
                    item = current,
                    backLabel = backLabel,
                    edge = edge,
                    onBack = onBack,
                    onEdit = { onEdit(current.id) },
                    onDuplicate = { vm.duplicate(current, onOpenDuplicate) },
                    onTogglePause = { vm.toggleActive(current) },
                    onDelete = { confirmDelete = true }
                )
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = edge,
                        end = edge,
                        top = 0.dp,
                        bottom = if (inPane) Spacing.xxl else 112.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    item(key = "summary", contentType = "summary") {
                        SummaryCard(
                            item = current,
                            onMarkPaid = {
                                haptics.perform(HapticSemantic.Confirm)
                                vm.markPaid(current)
                            },
                            onDuplicate = { vm.duplicate(current, onOpenDuplicate) },
                            onDelete = { confirmDelete = true }
                        )
                    }
                    item(key = "plan-details", contentType = "details") {
                        PlanDetailsSection(
                            item = current,
                            payments = payments,
                            onEdit = { onEdit(current.id) }
                        )
                    }
                    if (current.isCancelled) {
                        item(key = "cancelled-banner", contentType = "banner") {
                            CancelledBanner(item = current, onOpenCancelled = onOpenCancelled)
                        }
                    }
                }
            }
            if (!inPane) {
                DetailBottomBar(
                    item = current,
                    onBack = onBack,
                    onCancel = {
                        selectedReason = null
                        cancelNote = ""
                        showCancelDialog = true
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 412.dp)
                        .fillMaxWidth()
                )
            }
        }
    }

    if (showCancelDialog) {
        val dialogItem = item
        if (dialogItem != null) {
            CancelDialog(
                item = dialogItem,
                selectedReason = selectedReason,
                onSelectReason = { key ->
                    selectedReason = if (selectedReason == key) null else key
                },
                note = cancelNote,
                onNoteChange = { cancelNote = it },
                onDismiss = { showCancelDialog = false },
                onConfirm = {
                    showCancelDialog = false
                    haptics.perform(HapticSemantic.Destructive)
                    vm.cancel(dialogItem, selectedReason, cancelNote)
                }
            )
        }
    }
    if (confirmDelete) {
        val current = item
        AppDialog(
            title = stringResource(R.string.delete_title),
            body = stringResource(R.string.delete_body),
            confirmLabel = stringResource(R.string.delete_label),
            onConfirm = {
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
            icon = Ms.Delete
        )
    }
}

@Composable
private fun DetailHeader(
    item: RenewalItem,
    backLabel: String,
    edge: Dp,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onTogglePause: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = edge)
            .padding(top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircleIconButton(
                icon = Ms.ArrowBack,
                contentDescription = backLabel,
                onClick = onBack
            )
            Text(
                text = item.name,
                style = RenewalTheme.typography.subScreenTitle,
                color = Stitch.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = AutoSizePresets.subScreenTitle,
                modifier = Modifier.weight(1f)
            )
        }
        when {
            item.isCancelled -> CrimsonPill(
                text = stringResource(R.string.cancelled_label),
                icon = Ms.Close
            )
            item.isActive -> EmeraldPill(text = stringResource(R.string.active_label))
            else -> TrackPill(text = stringResource(R.string.paused_label))
        }
        Box {
            CircleIconButton(
                icon = Ms.MoreHoriz,
                contentDescription = stringResource(R.string.more_options),
                onClick = { menuOpen = true }
            )
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.edit_label)) },
                    onClick = {
                        menuOpen = false
                        onEdit()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.duplicate_action)) },
                    onClick = {
                        menuOpen = false
                        onDuplicate()
                    }
                )
                if (!item.isCancelled) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (item.isActive) R.string.pause_action else R.string.resume_action
                                )
                            )
                        },
                        onClick = {
                            menuOpen = false
                            onTogglePause()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.delete_label), color = Stitch.crimsonInk) },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(
    item: RenewalItem,
    onMarkPaid: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val currencyCode = item.currencyCode.ifBlank { MoneyUtils.defaultCurrencyCode() }
    val categoryText = categoryDisplayName(item.name, item.category)
    val planText = item.notes?.trim()?.takeIf { it.isNotEmpty() } ?: recurrenceLabel(item.recurrence)
    val subtitle = stringResource(R.string.meta_pair, categoryText, planText)
    val cycleSuffix = stringResource(
        when (item.recurrence) {
            Recurrence.YEARLY -> R.string.home_spend_yearly
            else -> R.string.home_spend_per_month
        },
        ""
    ).trim()
    val annualizedText = stringResource(
        R.string.home_spend_yearly,
        MoneyUtils.format(
            SpendCalculator.yearlyEquivalent(item.copy(isActive = true)),
            currencyCode
        )
    )
    val duplicateLabel = stringResource(R.string.duplicate_action)
    val deleteLabel = stringResource(R.string.delete_label)

    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(duplicateLabel) {
                        onDuplicate()
                        true
                    },
                    CustomAccessibilityAction(deleteLabel) {
                        onDelete()
                        true
                    }
                )
            },
        containerColor = Stitch.card,
        contentColor = Stitch.ink,
        contentPadding = PaddingValues(20.dp),
        shape = RenewalTheme.shapes.shape,
        border = BorderStroke(1.dp, Stitch.hairline)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ServiceMonogram(name = item.name, size = 48.dp, category = item.category)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = RenewalTheme.typography.modalTitle,
                        color = Stitch.ink,
                        maxLines = 2
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = RenewalTheme.typography.rowSubtitle,
                        color = Stitch.slate,
                        maxLines = 3
                    )
                }
            }
            if (item.isActive) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Stitch.canvas)
                        .clickable(role = Role.Button, onClick = onMarkPaid)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (item.category == RenewalCategory.TRIAL) {
                            stringResource(R.string.mark_trial_ended)
                        } else {
                            stringResource(R.string.detail_mark_used)
                        },
                        style = RenewalTheme.typography.pillText,
                        color = Stitch.ink,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(Layout.hairline)
                .background(Stitch.track)
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.detail_billing_amount),
                    style = RenewalTheme.typography.rowMetaBadge,
                    color = Stitch.slate
                )
                Spacer(Modifier.height(2.dp))
                if (item.costMinor > 0L) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = MoneyUtils.format(item.costMinor, currencyCode),
                            style = RenewalTheme.typography.amountInput,
                            color = Stitch.ink,
                            maxLines = 1
                        )
                        if (cycleSuffix.isNotEmpty()) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = cycleSuffix,
                                style = RenewalTheme.typography.modalBody.copy(fontWeight = FontWeight.Medium),
                                color = Stitch.slate,
                                maxLines = 1,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.free_label),
                        style = RenewalTheme.typography.amountInput,
                        color = Stitch.ink,
                        maxLines = 1
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(R.string.detail_annualized),
                    style = RenewalTheme.typography.rowMetaBadge,
                    color = Stitch.slate
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = annualizedText,
                    style = RenewalTheme.typography.rowAmount,
                    color = Stitch.ink,
                    maxLines = 1
                )
            }
        }
    }
}

private data class DetailRowSpec(
    val label: String,
    val value: String,
    val money: Boolean = false,
    val accent: Boolean = false
)

@Composable
private fun PlanDetailsSection(
    item: RenewalItem,
    payments: List<PaymentRecord>,
    onEdit: () -> Unit
) {
    val currencyCode = item.currencyCode.ifBlank { MoneyUtils.defaultCurrencyCode() }
    val dateFormatter = rememberDateFormatter("MMM d, yyyy")
    val totalSpentMinor = payments.sumOf { it.amountMinor }
    val alertLeadDays = item.reminderLeads.minOrNull() ?: item.reminderLeadDays
    val rows = listOf(
        DetailRowSpec(
            label = stringResource(R.string.detail_next_billing_date),
            value = LocalDate.ofEpochDay(item.nextRenewalEpochDay).format(dateFormatter)
        ),
        DetailRowSpec(
            label = stringResource(R.string.detail_billing_cycle_label),
            value = stringResource(
                R.string.meta_pair,
                recurrenceLabel(item.recurrence),
                stringResource(R.string.home_auto_pay)
            )
        ),
        DetailRowSpec(
            label = stringResource(R.string.detail_payment_method),
            value = item.paymentMethod.ifBlank { stringResource(R.string.detail_payment_not_set) }
        ),
        DetailRowSpec(
            label = stringResource(R.string.detail_started_on),
            value = LocalDate.ofEpochDay(item.startEpochDay).format(dateFormatter)
        ),
        DetailRowSpec(
            label = stringResource(R.string.detail_total_spent),
            value = MoneyUtils.format(totalSpentMinor, currencyCode),
            money = true
        ),
        DetailRowSpec(
            label = stringResource(R.string.detail_renewal_alert),
            value = renewalAlertText(alertLeadDays),
            accent = true
        )
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.detail_plan_details),
                style = RenewalTheme.typography.sectionHeading,
                color = Stitch.ink,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Text(
                text = stringResource(R.string.detail_edit_details),
                style = RenewalTheme.typography.pillText,
                color = Stitch.emeraldInk,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onEdit)
                    .padding(horizontal = 4.dp)
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            rows.forEachIndexed { index, row ->
                val shape = RenewalTheme.shapes.rowShape(index, rows.size)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Stitch.card)
                        .border(1.dp, Stitch.hairline, shape)
                ) {
                    ListRow(
                        title = row.label,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = false,
                        minHeight = 44.dp,
                        titleMaxLines = 2,
                        titleStyle = RenewalTheme.typography.rowSubtitle,
                        trailingContent = {
                            Text(
                                text = row.value,
                                style = RenewalTheme.typography.money.withTnum().copy(
                                    fontWeight = if (row.money) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (row.accent) Stitch.emeraldInk else Stitch.ink,
                                maxLines = 2,
                                textAlign = TextAlign.End
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CancelledBanner(item: RenewalItem, onOpenCancelled: () -> Unit) {
    val currencyCode = item.currencyCode.ifBlank { MoneyUtils.defaultCurrencyCode() }
    val monthly = MoneyUtils.format(
        SpendCalculator.monthlyEquivalent(item.copy(isActive = true)),
        currencyCode
    )
    val yearly = MoneyUtils.format(
        SpendCalculator.yearlyEquivalent(item.copy(isActive = true)),
        currencyCode
    )
    val shape = RenewalTheme.shapes.shape
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Stitch.card)
            .border(1.dp, Stitch.emerald.copy(alpha = 0.25f), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Stitch.emeraldPill),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Ms.Savings,
                    contentDescription = null,
                    tint = Stitch.emeraldInk,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.detail_cancelled_banner_title),
                    style = RenewalTheme.typography.buttonLabel,
                    color = Stitch.ink
                )
                Text(
                    text = stringResource(R.string.detail_cancelled_saving_note, monthly, yearly),
                    style = RenewalTheme.typography.rowMetaBadge,
                    color = Stitch.slate
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(Stitch.emeraldPill)
                .clickable(role = Role.Button, onClick = onOpenCancelled)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.detail_view_cancelled_saved),
                style = RenewalTheme.typography.pillText,
                color = Stitch.emeraldInk
            )
        }
    }
}

@Composable
private fun DetailBottomBar(
    item: RenewalItem,
    onBack: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Stitch.card)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(Layout.hairline)
                .background(Stitch.hairline)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Layout.edge, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Stitch.canvas)
                    .clickable(role = Role.Button, onClick = onBack)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.back_label),
                    style = RenewalTheme.typography.buttonLabel,
                    color = Stitch.ink,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = AutoSizePresets.button
                )
            }
            if (!item.isCancelled) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(Stitch.crimsonPill)
                        .clickable(role = Role.Button, onClick = onCancel)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Ms.Cancel,
                        contentDescription = null,
                        tint = Stitch.crimsonInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.detail_cancel_subscription),
                        style = RenewalTheme.typography.buttonLabel,
                        color = Stitch.crimsonInk,
                        modifier = Modifier.padding(start = 6.dp),
                        maxLines = 1,
                        softWrap = false,
                        autoSize = AutoSizePresets.button
                    )
                }
            }
        }
    }
}

private data class CancelReasonOption(
    val labelRes: Int,
    val key: String
)

private val CANCEL_REASON_OPTIONS = listOf(
    CancelReasonOption(R.string.detail_reason_too_expensive, CancellationSavings.REASON_TOO_EXPENSIVE),
    CancelReasonOption(R.string.detail_reason_not_used, CancellationSavings.REASON_NOT_USED),
    CancelReasonOption(R.string.detail_reason_switched, CancellationSavings.REASON_SWITCHED),
    CancelReasonOption(R.string.detail_reason_temporary_pause, CancellationSavings.REASON_OTHER)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CancelDialog(
    item: RenewalItem,
    selectedReason: String?,
    onSelectReason: (String) -> Unit,
    note: String,
    onNoteChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val currencyCode = item.currencyCode.ifBlank { MoneyUtils.defaultCurrencyCode() }
    val savingsText = stringResource(
        R.string.detail_cancel_savings_body,
        MoneyUtils.format(
            SpendCalculator.monthlyEquivalent(item.copy(isActive = true)),
            currencyCode
        ),
        MoneyUtils.format(
            SpendCalculator.yearlyEquivalent(item.copy(isActive = true)),
            currencyCode
        )
    )
    val modalShape = RenewalTheme.shapes.shape

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Stitch.scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 368.dp)
                    .fillMaxWidth()
                    .shadow(
                        elevation = 20.dp,
                        shape = modalShape,
                        ambientColor = Stitch.ink.copy(alpha = 0.26f),
                        spotColor = Stitch.ink.copy(alpha = 0.26f)
                    )
                    .clip(modalShape)
                    .background(Stitch.card)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Stitch.crimsonPill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Ms.Cancel,
                            contentDescription = null,
                            tint = Stitch.crimsonInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.detail_cancel_title_format,
                                item.name
                            ),
                            style = RenewalTheme.typography.modalTitle,
                            color = Stitch.ink
                        )
                        Text(
                            text = savingsText,
                            style = RenewalTheme.typography.rowSubtitle.copy(fontWeight = FontWeight.Medium),
                            color = Stitch.emeraldInk
                        )
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.detail_reason_to_cancel),
                            style = RenewalTheme.typography.fieldLabel,
                            color = Stitch.ink
                        )
                        Text(
                            text = stringResource(R.string.detail_optional),
                            style = RenewalTheme.typography.caption,
                            color = Stitch.slate
                        )
                    }
                    // Reason chips intentionally use the compact canvas pill from the Stitch mock rather
                    // than AppFilterChip( which enforces a 48dp Material chip target.
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CANCEL_REASON_OPTIONS.forEach { option ->
                            ReasonChip(
                                label = stringResource(option.labelRes),
                                selected = selectedReason == option.key,
                                onClick = { onSelectReason(option.key) }
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Stitch.canvas)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        BasicTextField(
                            value = note,
                            onValueChange = onNoteChange,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            textStyle = RenewalTheme.typography.rowSubtitle.copy(color = Stitch.ink),
                            cursorBrush = SolidColor(Stitch.emerald),
                            decorationBox = { innerTextField ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (note.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.detail_cancel_note_hint),
                                            style = RenewalTheme.typography.rowSubtitle,
                                            color = Stitch.slate,
                                            maxLines = 1
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(Stitch.canvas)
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.detail_keep_plan),
                            style = RenewalTheme.typography.pillText,
                            color = Stitch.ink
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(Stitch.crimsonSolid)
                            .clickable(role = Role.Button, onClick = onConfirm)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.detail_confirm_cancel),
                            style = RenewalTheme.typography.pillText,
                            color = Stitch.onCrimsonSolid
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReasonChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Text(
        text = label,
        style = RenewalTheme.typography.pillText.copy(fontWeight = FontWeight.Medium),
        color = if (selected) Stitch.card else Stitch.ink,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Stitch.ink else Stitch.canvas)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        maxLines = 1
    )
}

@Composable
private fun categoryDisplayName(name: String, category: RenewalCategory): String {
    if (category != RenewalCategory.SUBSCRIPTION && category != RenewalCategory.OTHER) {
        return categoryLabel(category)
    }
    val lower = name.lowercase()
    return when {
        ENTERTAINMENT_HINTS.any { lower.contains(it) } -> categoryLabel(RenewalCategory.ENTERTAINMENT)
        PRODUCTIVITY_HINTS.any { lower.contains(it) } -> categoryLabel(RenewalCategory.PRODUCTIVITY_AI)
        CLOUD_HINTS.any { lower.contains(it) } -> categoryLabel(RenewalCategory.CLOUD_STORAGE)
        else -> categoryLabel(category)
    }
}

@Composable
private fun renewalAlertText(days: Int): String = when {
    days <= 0 -> stringResource(R.string.detail_alert_on_day)
    days == 1 -> stringResource(R.string.detail_alert_one_day)
    else -> stringResource(R.string.detail_alert_days_before, days)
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
