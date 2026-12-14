package com.app.myapplication.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.myapplication.R
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils

@Composable
fun DetailScreen(vm: AppViewModel, itemId: Long, onBack: () -> Unit, onEdit: (Long) -> Unit, onOpenDuplicate: ((Long) -> Unit)? = null) {
    val itemFlow = remember(itemId) { vm.repo.itemById(itemId) }
    val item by itemFlow.collectAsState(initial = null)
    val detailLoadingDesc = stringResource(R.string.a11y_detail_loading)
    val activeSwitchDesc = stringResource(R.string.a11y_active_switch)
    if (item == null) {
        Column(Modifier.fillMaxSize().padding(20.dp).semantics { contentDescription = detailLoadingDesc }, horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(80.dp))
            // Skeleton-style placeholders while the item loads (avoids a bare spinner flash).
            repeat(3) {
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxWidth().height(56.dp).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                )
                Spacer(Modifier.height(12.dp))
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onBack, modifier = Modifier.height(48.dp)) { Text(stringResource(R.string.back_label)) }
        }
        return
    }
    val it = item!!
    var confirmDelete by rememberSaveable(itemId) { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    var priceSummary by androidx.compose.runtime.remember(itemId) { androidx.compose.runtime.mutableStateOf<com.app.myapplication.domain.PriceChange.Summary?>(null) }
    androidx.compose.runtime.LaunchedEffect(itemId) { priceSummary = runCatching { vm.loadPriceSummary(itemId) }.getOrNull() }
    Column(Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back_label)) }
            Text(stringResource(R.string.details_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            CategoryPill(it.category)
        }
        Spacer(Modifier.height(18.dp))
        Text(it.recurrence.localizedLabel(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(it.name, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (it.costMinor > 0) {
            Text(MoneyUtils.format(it.costMinor, it.currencyCode), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryPill(it.category)
            Spacer(Modifier.size(8.dp))
            Text(it.recurrence.localizedLabel() + if (it.recurrence.name == "CUSTOM_DAYS") " " + stringResource(R.string.custom_days_suffix, it.customDays ?: 0) else "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(20.dp))
        val rows = mutableListOf(
            stringResource(R.string.cost_label) to if (it.costMinor > 0) MoneyUtils.format(it.costMinor, it.currencyCode) else stringResource(R.string.free_label),
            stringResource(R.string.next_date_label) to "${it.nextRenewalDate.format(DateFmt)} · ${localizedRelativeLabel(DateUtils.daysUntil(it.nextRenewalDate))}",
            stringResource(R.string.started_label) to it.startDate.format(DateFmt),
            stringResource(R.string.reminder_at_label, stringResource(R.string.reminder_lead_value, it.reminderLeadDays)) to "9:00 AM",
            stringResource(R.string.status_label) to if (it.isActive) stringResource(R.string.active_label) else stringResource(R.string.paused_label)
        )
        if (!it.notes.isNullOrBlank()) rows.add(stringResource(R.string.notes_label) to it.notes!!)
        if (it.templateKey != null) rows.add(stringResource(R.string.template_label) to (it.templateKey ?: ""))
        val ps = priceSummary
        if (ps != null && ps.previousMinor != null && ps.hasChanged && it.costMinor > 0) {
            val pct = ps.percentChangeFromPrevious
            val pctText = if (pct != null) " (" + (if (pct > 0) "+" else "") + String.format(java.util.Locale.US, "%.0f", pct) + "%)" else ""
            val label = if (ps.hasIncreased) stringResource(R.string.price_up_label) else stringResource(R.string.price_down_label)
            rows.add(label to stringResource(R.string.price_was_now, MoneyUtils.format(ps.previousMinor, it.currencyCode), MoneyUtils.format(it.costMinor, it.currencyCode), pctText))
        }
        Card(
            Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                rows.forEachIndexed { idx, pair ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(pair.first, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(pair.second, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                    if (idx != rows.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.active_switch_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(if (it.isActive) stringResource(R.string.reminders_on_body) else stringResource(R.string.paused_no_reminders_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = it.isActive, onCheckedChange = { selected -> haptics.performHapticFeedback(HapticFeedbackType.LongPress); vm.toggleActive(it.copy(isActive = !selected)) }, modifier = Modifier.semantics { contentDescription = activeSwitchDesc }, colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary, checkedThumbColor = MaterialTheme.colorScheme.onPrimary))
        }
        Spacer(Modifier.height(12.dp))
        SectionHeader(stringResource(R.string.detail_actions))
        Spacer(Modifier.height(8.dp))
        if (it.isActive) {
            Button(onClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); vm.markPaid(it) }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) {
                Text(if (it.category.name == "TRIAL") stringResource(R.string.mark_trial_ended) else stringResource(R.string.mark_paid), style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.FilledTonalButton(onClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); vm.snooze(it, 1) }, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(12.dp)) { Text(stringResource(R.string.snooze_1d), style = MaterialTheme.typography.labelLarge) }
                androidx.compose.material3.FilledTonalButton(onClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); vm.snooze(it, 3) }, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(12.dp)) { Text(stringResource(R.string.snooze_3d), style = MaterialTheme.typography.labelLarge) }
            }
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.snooze_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
        }
        OutlinedButton(onClick = { onEdit(it.id) }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) { Text(stringResource(R.string.edit_label), style = MaterialTheme.typography.labelLarge) }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(
            onClick = { vm.duplicate(it, onOpenDuplicate) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) { Text(stringResource(R.string.duplicate_action), style = MaterialTheme.typography.labelLarge) }
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.delete_label), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_body)) },
            confirmButton = {
                Button(onClick = { vm.delete(it); confirmDelete = false; onBack() }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)) { Text(stringResource(R.string.delete_label)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel_label)) } }
        )
    }
}

@Composable
fun RowItem(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
