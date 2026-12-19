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
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.app.myapplication.R
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.HomeAgenda
import com.app.myapplication.domain.HomeQuery
import com.app.myapplication.domain.HomeSort
import com.app.myapplication.domain.HomeStatusFilter
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.premium.FreePremiumManager
import com.app.myapplication.ui.theme.AppCardShapes
import com.app.myapplication.ui.theme.AppSpacing
import com.app.myapplication.ui.theme.HeroMoneyTextStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(vm: AppViewModel, onAdd: () -> Unit, onOpen: (Long) -> Unit, onOnboarding: () -> Unit, onOpenDrafts: () -> Unit = {}, onOpenInsights: () -> Unit = {}) {
    val items by vm.items.collectAsState()
    val totals by vm.totals.collectAsState()
    val draftCount by vm.pendingDraftCount.collectAsState()
    var queryText by rememberSaveable { mutableStateOf("") }
    var statusName by rememberSaveable { mutableStateOf(HomeStatusFilter.ALL.name) }
    val statusFilter = runCatching { HomeStatusFilter.valueOf(statusName) }.getOrDefault(HomeStatusFilter.ALL)
    var categoryName by rememberSaveable { mutableStateOf("") }
    val categoryFilter = categoryName.takeIf { it.isNotEmpty() }?.let { runCatching { RenewalCategory.valueOf(it) }.getOrNull() }
    var sortName by rememberSaveable { mutableStateOf(HomeSort.DATE.name) }
    val sort = runCatching { HomeSort.valueOf(sortName) }.getOrDefault(HomeSort.DATE)
    var agendaMode by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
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
    val shareSubject = stringResource(R.string.share_report_title)
    val shareChooserTitle = stringResource(R.string.share_chooser_title)
    val quickActionsLabel = stringResource(R.string.home_quick_actions)
    val next = items.filter { it.isActive }.minByOrNull { it.nextRenewalEpochDay }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = AppSpacing.screen, end = AppSpacing.screen, top = AppSpacing.screen, bottom = 96.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.home_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (items.isNotEmpty()) {
                    androidx.compose.material3.IconButton(onClick = {
                        val report = com.app.myapplication.domain.ShareReport.build(items)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                            putExtra(Intent.EXTRA_TEXT, report)
                        }
                        context.startActivity(Intent.createChooser(intent, shareChooserTitle))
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
                            androidx.compose.ui.res.pluralStringResource(R.plurals.subscriptions_detected_count, draftCount, draftCount),
                            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            val trialWarnings = com.app.myapplication.domain.TrialGuard.trialsEndingSoon(items, withinDays = 7)
            if (trialWarnings.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Surface(onClick = onOpenInsights, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                androidx.compose.ui.res.pluralStringResource(R.plurals.home_trials_ending_count, trialWarnings.size, trialWarnings.size),
                                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                stringResource(R.string.home_trials_ending_cta),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
            if (items.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    queryText, { queryText = it },
                    placeholder = { Text(stringResource(R.string.search_subscriptions_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(14.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary, unfocusedBorderColor = MaterialTheme.colorScheme.outline)
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    listOf(
                        HomeStatusFilter.ALL to R.string.filter_all,
                        HomeStatusFilter.ACTIVE to R.string.filter_active,
                        HomeStatusFilter.PAUSED to R.string.filter_paused,
                        HomeStatusFilter.CANCELLED to R.string.filter_cancelled
                    ).forEach { (value, labelRes) ->
                        androidx.compose.material3.FilterChip(
                            selected = statusFilter == value, onClick = { statusName = value.name }, label = { Text(stringResource(labelRes)) },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(quickActionsLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                val sortOptions = listOf(
                    HomeSort.DATE to R.string.home_sort_date,
                    HomeSort.NAME to R.string.home_sort_name,
                    HomeSort.COST_HIGH_TO_LOW to R.string.home_sort_cost_high,
                    HomeSort.COST_LOW_TO_HIGH to R.string.home_sort_cost_low
                )
                FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    sortOptions.forEach { (value, labelRes) ->
                        androidx.compose.material3.FilterChip(
                            selected = sort == value,
                            onClick = { sortName = value.name; if (value != HomeSort.DATE) agendaMode = false },
                            label = { Text(stringResource(labelRes)) },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer)
                        )
                    }
                    androidx.compose.material3.FilterChip(
                        selected = agendaMode,
                        enabled = sort == HomeSort.DATE,
                        onClick = { agendaMode = !agendaMode },
                        label = { Text(stringResource(R.string.home_agenda)) },
                        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer)
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.FilterChip(
                        selected = categoryFilter == null,
                        onClick = { categoryName = "" },
                        label = { Text(stringResource(R.string.home_all_categories)) },
                        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer)
                    )
                    RenewalCategory.entries.forEach { cat ->
                        androidx.compose.material3.FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryName = if (categoryFilter == cat) "" else cat.name },
                            label = { Text(cat.localizedLabel()) },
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
                            Text(stringResource(R.string.reminders_off_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(R.string.reminders_off_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalButton(onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text(stringResource(R.string.allow_action), maxLines = 1) }
                            Spacer(Modifier.size(4.dp))
                            TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))) }) { Text(stringResource(R.string.settings_action), maxLines = 1) }
                        }
                    }
                }
            }
        }
        item {
            SectionHeader(stringResource(R.string.monthly_spend_label))
            Spacer(Modifier.height(10.dp))
            if (totals.isEmpty()) {
                Surface(
                    Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, AppCardShapes.card),
                    shape = AppCardShapes.card,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Text(stringResource(R.string.totals_empty_hint), Modifier.padding(AppSpacing.lg), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                val primary = totals.first()
                val scheme = MaterialTheme.colorScheme
                Surface(
                    Modifier.fillMaxWidth().clayHero(),
                    shape = AppCardShapes.hero,
                    color = androidx.compose.ui.graphics.Color.Transparent
                ) {
                    Column(Modifier.padding(horizontal = AppSpacing.screen, vertical = AppSpacing.screen)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(width = 32.dp, height = 4.dp).clip(AppCardShapes.pill).background(scheme.primary))
                            Spacer(Modifier.weight(1f))
                            Surface(shape = AppCardShapes.pill, color = scheme.surface.copy(alpha = 0.65f)) {
                                Text(
                                    primary.currencyCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            MoneyUtils.format(primary.monthlyMinor, primary.currencyCode),
                            style = HeroMoneyTextStyle,
                            color = scheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(AppSpacing.sm)
                        ) {
                            Surface(
                                Modifier.weight(1f),
                                shape = AppCardShapes.compact,
                                color = scheme.surface.copy(alpha = 0.58f)
                            ) {
                                Text(
                                    stringResource(R.string.stats_per_year, MoneyUtils.format(primary.yearlyMinor, primary.currencyCode)),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                            Surface(
                                Modifier.weight(1f),
                                shape = AppCardShapes.compact,
                                color = scheme.surface.copy(alpha = 0.58f)
                            ) {
                                Text(
                                    stringResource(R.string.stats_next30, MoneyUtils.format(primary.next30DaysMinor, primary.currencyCode)),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            localizedItemsLabel(primary.activeCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onPrimaryContainer.copy(alpha = 0.78f)
                        )
                    }
                }
                totals.drop(1).forEach { t ->
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Text(t.currencyCode, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(stringResource(R.string.stats_per_month, MoneyUtils.format(t.monthlyMinor, t.currencyCode)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(stringResource(R.string.other_currency_summary, MoneyUtils.format(t.yearlyMinor, t.currencyCode), MoneyUtils.format(t.next30DaysMinor, t.currencyCode), t.activeCount), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (next != null) {
                val nextDays = DateUtils.daysUntil(next.nextRenewalDate)
                val dotColor = if (nextDays in 0..2) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface, AppCardShapes.card)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f), AppCardShapes.card)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(8.dp).clip(AppCardShapes.pill).background(dotColor))
                    Spacer(Modifier.size(10.dp))
                    Text(stringResource(R.string.next_prefix), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(next.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val amt = if (next.costMinor > 0) MoneyUtils.format(next.costMinor, next.currencyCode) else stringResource(R.string.free_label)
                    Text(" — ${localizedRelativeLabel(nextDays)}, ${next.nextRenewalDate.format(DateFmt)} · $amt", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (items.isNotEmpty()) {
            item { StatsSection(vm) }
        }
        if (items.isEmpty()) {
            item { EmptyState(stringResource(R.string.empty_home_title), stringResource(R.string.empty_home_body), stringResource(R.string.empty_home_action), onAdd) }
        } else if (filteredItems.isEmpty()) {
            item { Text(stringResource(R.string.no_matching_items), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else if (showAgenda) {
            agendaGroups.forEach { group ->
                item(key = "agenda-${group.section.name}") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionHeader(agendaSectionTitle(group.section))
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
                    SectionHeader(stringResource(R.string.upcoming_label))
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
            item { Text(stringResource(R.string.free_limit_home, FreePremiumManager.FREE_ITEM_LIMIT), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun agendaSectionTitle(section: com.app.myapplication.domain.AgendaSection): String = stringResource(
    when (section) {
        com.app.myapplication.domain.AgendaSection.OVERDUE -> R.string.agenda_overdue
        com.app.myapplication.domain.AgendaSection.TODAY -> R.string.agenda_today
        com.app.myapplication.domain.AgendaSection.NEXT_7_DAYS -> R.string.agenda_next7
        com.app.myapplication.domain.AgendaSection.NEXT_30_DAYS -> R.string.agenda_next30
        com.app.myapplication.domain.AgendaSection.LATER -> R.string.agenda_later
        com.app.myapplication.domain.AgendaSection.PAUSED -> R.string.agenda_paused
        com.app.myapplication.domain.AgendaSection.CANCELLED -> R.string.agenda_cancelled
    }
)
