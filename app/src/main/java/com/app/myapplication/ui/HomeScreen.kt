package com.app.myapplication.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.HomeAgenda
import com.app.myapplication.domain.HomeQuery
import com.app.myapplication.domain.HomeSort
import com.app.myapplication.domain.HomeStatusFilter
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.premium.FreePremiumManager

@Composable
fun HomeScreen(vm: AppViewModel, onAdd: () -> Unit, onOpen: (Long) -> Unit, onOnboarding: () -> Unit, onOpenDrafts: () -> Unit = {}) {
    val items by vm.items.collectAsState()
    val totals by vm.totals.collectAsState()
    val draftCount by vm.pendingDraftCount.collectAsState()
    var queryText by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(HomeStatusFilter.ALL) }
    var categoryFilter by remember { mutableStateOf<RenewalCategory?>(null) }
    var sort by remember { mutableStateOf(HomeSort.DATE) }
    var agendaMode by remember { mutableStateOf(false) }
    val homeQuery = HomeQuery(text = queryText, status = statusFilter, categories = categoryFilter?.let { setOf(it) } ?: emptySet(), sort = sort)
    val filteredItems = HomeAgenda.apply(items, homeQuery)
    val agendaGroups = if (agendaMode) HomeAgenda.group(filteredItems) else emptyList()
    val showAgenda = agendaMode && sort == HomeSort.DATE
    val onboarded by vm.settings.onboardingDone.collectAsState(initial = true)
    val context = LocalContext.current
    var notifGranted by remember { mutableStateOf(true) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { g -> notifGranted = g }
    LaunchedEffect(Unit) {
        notifGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }
    if (!onboarded) LaunchedEffect(Unit) { onOnboarding() }
    val next = items.filter { it.isActive }.minByOrNull { it.nextRenewalEpochDay }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 96.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Renewals", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("Trials & subscriptions, under control", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (items.isNotEmpty()) {
                    androidx.compose.material3.IconButton(onClick = {
                        val report = com.app.myapplication.domain.ShareReport.build(items)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, context.getString(com.app.myapplication.R.string.share_report_title))
                            putExtra(Intent.EXTRA_TEXT, report)
                        }
                        context.startActivity(Intent.createChooser(intent, context.getString(com.app.myapplication.R.string.share_chooser_title)))
                    }) {
                        Text(androidx.compose.ui.res.stringResource(com.app.myapplication.R.string.share_action), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (draftCount > 0) {
                Spacer(Modifier.height(12.dp))
                Surface(onClick = onOpenDrafts, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(10.dp))
                        Text(
                            if (draftCount == 1) "1 detected subscription — review" else "$draftCount detected subscriptions — review",
                            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            if (items.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    queryText, { queryText = it },
                    placeholder = { Text("Search subscriptions") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(14.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary, unfocusedBorderColor = MaterialTheme.colorScheme.outline)
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    listOf(HomeStatusFilter.ALL to "All", HomeStatusFilter.ACTIVE to "Active", HomeStatusFilter.PAUSED to "Paused").forEach { (value, label) ->
                        androidx.compose.material3.FilterChip(
                            selected = statusFilter == value, onClick = { statusFilter = value }, label = { Text(label) },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                val sortOptions = listOf(
                    HomeSort.DATE to "Date",
                    HomeSort.NAME to "Name",
                    HomeSort.COST_HIGH_TO_LOW to "Cost ↓",
                    HomeSort.COST_LOW_TO_HIGH to "Cost ↑"
                )
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    sortOptions.forEach { (value, label) ->
                        androidx.compose.material3.FilterChip(
                            selected = sort == value,
                            onClick = { sort = value; if (value != HomeSort.DATE) agendaMode = false },
                            label = { Text(label) },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer)
                        )
                    }
                    androidx.compose.material3.FilterChip(
                        selected = agendaMode,
                        enabled = sort == HomeSort.DATE,
                        onClick = { agendaMode = !agendaMode },
                        label = { Text("Agenda") },
                        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.FilterChip(
                        selected = categoryFilter == null,
                        onClick = { categoryFilter = null },
                        label = { Text("All categories") },
                        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer)
                    )
                    RenewalCategory.entries.forEach { cat ->
                        androidx.compose.material3.FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                            label = { Text(cat.label) },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer)
                        )
                    }
                }
            }
        }
        if (!notifGranted) {
            item {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.errorContainer) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("Reminders are off", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Without notifications you may miss a trial ending. Enable alerts to stay ahead.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalButton(onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Allow", maxLines = 1) }
                            Spacer(Modifier.size(4.dp))
                            TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))) }) { Text("Settings", maxLines = 1) }
                        }
                    }
                }
            }
        }
        item {
            SectionHeader("Monthly spend")
            Spacer(Modifier.height(8.dp))
            if (totals.isEmpty()) {
                Text("Add a subscription or trial to see monthly and yearly totals.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                val primary = totals.first()
                Text(MoneyUtils.format(primary.monthlyMinor, primary.currencyCode), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text("${primary.currencyCode} · ${MoneyUtils.format(primary.yearlyMinor, primary.currencyCode)}/year · ${MoneyUtils.format(primary.next30DaysMinor, primary.currencyCode)} due in next 30 days · ${primary.activeCount} active", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                totals.drop(1).forEach { t ->
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Text(t.currencyCode, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(MoneyUtils.format(t.monthlyMinor, t.currencyCode) + "/month", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text("${MoneyUtils.format(t.yearlyMinor, t.currencyCode)}/year · ${MoneyUtils.format(t.next30DaysMinor, t.currencyCode)} due in next 30 days · ${t.activeCount} active", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (next != null) {
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Next: ", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(next.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val amt = if (next.costMinor > 0) MoneyUtils.format(next.costMinor, next.currencyCode) else "Free"
                    Text(" — ${DateUtils.relativeLabel(DateUtils.daysUntil(next.nextRenewalDate))}, ${next.nextRenewalDate.format(DateFmt)} · $amt", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (items.isNotEmpty()) {
            item { StatsSection(vm) }
        }
        if (items.isEmpty()) {
            item { EmptyState("No reminders yet", "Add your first subscription or free trial and we will warn you before you are charged.", "Add your first item", onAdd) }
        } else if (filteredItems.isEmpty()) {
            item { Text("No matching items.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else if (showAgenda) {
            agendaGroups.forEach { group ->
                item(key = "agenda-${group.section.name}") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionHeader(group.section.title)
                        Spacer(Modifier.size(8.dp))
                        Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text(group.items.size.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                        }
                    }
                }
                items(group.items, key = { it.id }) { item ->
                    RenewalCard(item, onClick = { onOpen(item.id) }, onMarkPaid = { vm.markPaid(item) })
                }
            }
        } else {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionHeader("Upcoming")
                    Spacer(Modifier.size(8.dp))
                    Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(filteredItems.size.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                }
            }
            items(filteredItems, key = { it.id }) { item ->
                RenewalCard(item, onClick = { onOpen(item.id) }, onMarkPaid = { vm.markPaid(item) })
            }
        }
        if (items.isNotEmpty() && items.count { it.isActive } >= FreePremiumManager.FREE_ITEM_LIMIT) {
            item { Text("Free plan limit reached (${FreePremiumManager.FREE_ITEM_LIMIT} active items). Premium will unlock unlimited items.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}
