package com.app.myapplication.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils

@Composable
fun DetailScreen(vm: AppViewModel, itemId: Long, onBack: () -> Unit, onEdit: (Long) -> Unit, onOpenDuplicate: ((Long) -> Unit)? = null) {
    val itemFlow = remember(itemId) { vm.repo.itemById(itemId) }
    val item by itemFlow.collectAsState(initial = null)
    if (item == null) {
        Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(80.dp))
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onBack) { Text("Back") }
        }
        return
    }
    val it = item!!
    var confirmDelete by remember { mutableStateOf(false) }
    var priceSummary by androidx.compose.runtime.remember(itemId) { androidx.compose.runtime.mutableStateOf<com.app.myapplication.domain.PriceChange.Summary?>(null) }
    androidx.compose.runtime.LaunchedEffect(itemId) { priceSummary = runCatching { vm.loadPriceSummary(itemId) }.getOrNull() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text("Details", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(it.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryPill(it.category)
            Spacer(Modifier.size(8.dp))
            Text(it.recurrence.label + if (it.recurrence.name == "CUSTOM_DAYS") " (${it.customDays} days)" else "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(20.dp))
        val rows = mutableListOf(
            "Cost" to if (it.costMinor > 0) MoneyUtils.format(it.costMinor, it.currencyCode) else "Free",
            "Next date" to "${it.nextRenewalDate.format(DateFmt)} · ${DateUtils.relativeLabel(DateUtils.daysUntil(it.nextRenewalDate))}",
            "Started" to it.startDate.format(DateFmt),
            "Reminder" to "${it.reminderLeadDays} days before at 9:00 AM",
            "Status" to if (it.isActive) "Active" else "Paused"
        )
        if (!it.notes.isNullOrBlank()) rows.add("Notes" to it.notes!!)
        if (it.templateKey != null) rows.add("Template" to (it.templateKey ?: ""))
        val ps = priceSummary
        if (ps != null && ps.previousMinor != null && ps.hasChanged && it.costMinor > 0) {
            val pct = ps.percentChangeFromPrevious
            val pctText = if (pct != null) " (" + (if (pct > 0) "+" else "") + String.format(java.util.Locale.US, "%.0f", pct) + "%)" else ""
            val label = if (ps.hasIncreased) "Price up" else "Price down"
            rows.add(label to ("Was " + MoneyUtils.format(ps.previousMinor, it.currencyCode) + ", now " + MoneyUtils.format(it.costMinor, it.currencyCode) + pctText))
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
                Text("Active", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(if (it.isActive) "Reminders are on for this item." else "Paused. No reminders.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = it.isActive, onCheckedChange = { selected -> vm.toggleActive(it.copy(isActive = !selected)) }, colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary, checkedThumbColor = MaterialTheme.colorScheme.onPrimary))
        }
        Spacer(Modifier.height(12.dp))
        if (it.isActive) {
            Button(onClick = { vm.markPaid(it) }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) {
                Text(if (it.category.name == "TRIAL") "Mark trial ended" else "Mark paid", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.FilledTonalButton(onClick = { vm.snooze(it, 1) }, modifier = Modifier.weight(1f).height(44.dp), shape = RoundedCornerShape(12.dp)) { Text("Snooze 1 day", style = MaterialTheme.typography.labelLarge) }
                androidx.compose.material3.FilledTonalButton(onClick = { vm.snooze(it, 3) }, modifier = Modifier.weight(1f).height(44.dp), shape = RoundedCornerShape(12.dp)) { Text("Snooze 3 days", style = MaterialTheme.typography.labelLarge) }
            }
            Spacer(Modifier.height(6.dp))
            Text("Snoozing moves the next reminder (and recorded date) by that many days.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
        }
        OutlinedButton(onClick = { onEdit(it.id) }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) { Text("Edit", style = MaterialTheme.typography.labelLarge) }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(
            onClick = { vm.duplicate(it, onOpenDuplicate) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) { Text("Duplicate item", style = MaterialTheme.typography.labelLarge) }
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Delete", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this item?") },
            text = { Text("This cannot be undone. The reminder will be removed.") },
            confirmButton = {
                Button(onClick = { vm.delete(it); confirmDelete = false; onBack() }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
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
