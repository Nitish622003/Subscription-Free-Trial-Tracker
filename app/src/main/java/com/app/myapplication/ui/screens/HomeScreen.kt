package com.app.myapplication.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.myapplication.R
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.AgendaSection
import com.app.myapplication.domain.AnnualReport
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.HomeAgenda
import com.app.myapplication.domain.HomeQuery
import com.app.myapplication.domain.HomeSort
import com.app.myapplication.domain.HomeStatusFilter
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.SpendCalculator
import com.app.myapplication.domain.TrialGuard
import com.app.myapplication.premium.FreePremiumManager
import com.app.myapplication.ui.AppViewModel
import com.app.myapplication.ui.components.AppButton
import com.app.myapplication.ui.components.AppButtonStyle
import com.app.myapplication.ui.components.AppCard
import com.app.myapplication.ui.components.HeroRingDecoration
import com.app.myapplication.ui.components.AppDropdownField
import com.app.myapplication.ui.components.AppIconButton
import com.app.myapplication.ui.components.AppIconButtonStyle
import com.app.myapplication.ui.components.AppIcons
import com.app.myapplication.ui.components.AppToggleTile
import com.app.myapplication.ui.components.BudgetGauge
import com.app.myapplication.ui.components.CategoryDonutChart
import com.app.myapplication.ui.components.CategorySpendRow
import com.app.myapplication.ui.components.DonutSlice
import com.app.myapplication.ui.components.EmptyState
import com.app.myapplication.ui.components.IconTile
import com.app.myapplication.ui.components.Overline
import com.app.myapplication.ui.components.SectionTitle
import com.app.myapplication.ui.components.SearchField
import com.app.myapplication.ui.components.SkeletonList
import com.app.myapplication.ui.components.categoryLabel
import com.app.myapplication.ui.components.itemsLabel
import com.app.myapplication.ui.components.relativeLabel
import com.app.myapplication.ui.theme.DenseCardPadding
import com.app.myapplication.ui.theme.Layout
import com.app.myapplication.ui.theme.Motion
import com.app.myapplication.ui.theme.RenewalTheme
import com.app.myapplication.ui.theme.Spacing
import com.app.myapplication.ui.theme.toColor
import kotlin.math.roundToLong

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onOpenDrafts: () -> Unit,
    onOpenInsights: () -> Unit,
) {
    // Room's own flow has no placeholder value, so the first emission is authoritative:
    // cold start renders Loading, then Content or Empty - never a false empty state.
    val itemsState by vm.repo.items.collectAsStateWithLifecycle<List<RenewalItem>?>(initialValue = null)
    val items = itemsState.orEmpty()
    val itemsLoaded = itemsState != null
    val totals by vm.totals.collectAsStateWithLifecycle()
    val draftCount by vm.pendingDraftCount.collectAsStateWithLifecycle()
    val budgetMinor by vm.settings.monthlyBudgetMinor.collectAsStateWithLifecycle(initialValue = 0L)
    val currencyCode by vm.settings.currencyCode.collectAsStateWithLifecycle(
        initialValue = MoneyUtils.defaultCurrencyCode()
    )
    var queryText by rememberSaveable { mutableStateOf("") }
    var statusName by rememberSaveable { mutableStateOf(HomeStatusFilter.ALL.name) }
    val statusFilter = runCatching { HomeStatusFilter.valueOf(statusName) }.getOrDefault(HomeStatusFilter.ALL)
    var categoryName by rememberSaveable { mutableStateOf("") }
    val categoryFilter = categoryName.takeIf { it.isNotEmpty() }
        ?.let { runCatching { RenewalCategory.valueOf(it) }.getOrNull() }
    var sortName by rememberSaveable { mutableStateOf(HomeSort.DATE.name) }
    val sort = runCatching { HomeSort.valueOf(sortName) }.getOrDefault(HomeSort.DATE)
    var agendaMode by rememberSaveable { mutableStateOf(false) }
    val query = HomeQuery(
        text = queryText,
        status = statusFilter,
        categories = categoryFilter?.let { setOf(it) } ?: emptySet(),
        sort = sort
    )
    val filteredItems = HomeAgenda.apply(items, query)
    val agendaGroups = if (agendaMode && sort == HomeSort.DATE) HomeAgenda.group(filteredItems) else emptyList()
    val showAgenda = agendaMode && sort == HomeSort.DATE
    val next = items.filter { it.isActive }.minByOrNull { it.nextRenewalEpochDay }
    val trialWarnings = TrialGuard.trialsEndingSoon(items, withinDays = 7)
    val bulk = rememberBulkSelectionState()
    val bulkSelectableIds = remember(filteredItems) { filteredItems.map { it.id }.toSet() }
    LaunchedEffect(items) { bulk.prune(items.map { it.id }.toSet()) }

    val context = LocalContext.current
    var notifGranted by remember { mutableStateOf(true) }
    fun refreshPermission() {
        notifGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted
    }
    // Permission can change in system settings while we are backgrounded: re-check on every resume.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        refreshPermission()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshPermission()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val shareSubject = stringResource(R.string.share_report_title)
    val shareChooserTitle = stringResource(R.string.share_chooser_title)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Layout.edge,
                end = Layout.edge,
                top = Spacing.md,
                bottom = Spacing.lg
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            item(key = "header", contentType = "home_header") {
                HomeHeader(
                    hasItems = items.isNotEmpty(),
                    onShare = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                            putExtra(Intent.EXTRA_TEXT, com.app.myapplication.domain.ShareReport.build(items))
                        }
                        context.startActivity(Intent.createChooser(intent, shareChooserTitle))
                    }
                )
            }
            if (draftCount > 0) {
                item(key = "drafts", contentType = "banner") {
                    HomeBanner(
                        icon = AppIcons.Bell,
                        title = pluralStringResource(R.plurals.subscriptions_detected_count, draftCount, draftCount),
                        onClick = onOpenDrafts
                    )
                }
            }
            if (trialWarnings.isNotEmpty()) {
                item(key = "trials", contentType = "banner") {
                    HomeBanner(
                        icon = AppIcons.Hourglass,
                        title = pluralStringResource(R.plurals.home_trials_ending_count, trialWarnings.size, trialWarnings.size),
                        body = stringResource(R.string.home_trials_ending_cta),
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = onOpenInsights
                    )
                }
            }
            if (itemsLoaded) {
                item(key = "hero", contentType = "hero") {
                    SpendHero(totals, budgetMinor)
                }
                if (next != null) {
                    item(key = "next", contentType = "strip") {
                        NextRenewalStrip(next)
                    }
                }
            }
            if (itemsLoaded && items.isNotEmpty()) {
                item(key = "filters", contentType = "filters") {
                    val statusOptions = listOf(
                        HomeStatusFilter.ALL,
                        HomeStatusFilter.ACTIVE,
                        HomeStatusFilter.PAUSED,
                        HomeStatusFilter.CANCELLED
                    )
                    val statusLabels = listOf(
                        stringResource(R.string.filter_all),
                        stringResource(R.string.filter_active),
                        stringResource(R.string.filter_paused),
                        stringResource(R.string.filter_cancelled)
                    )
                    val sortOptions = listOf(
                        HomeSort.DATE,
                        HomeSort.NAME,
                        HomeSort.COST_HIGH_TO_LOW,
                        HomeSort.COST_LOW_TO_HIGH
                    )
                    val sortLabels = listOf(
                        stringResource(R.string.home_sort_date),
                        stringResource(R.string.home_sort_name),
                        stringResource(R.string.home_sort_cost_high),
                        stringResource(R.string.home_sort_cost_low)
                    )
                    val categoryKeys: List<RenewalCategory?> =
                        listOf<RenewalCategory?>(null) + RenewalCategory.entries
                    val categoryLabels = listOf(stringResource(R.string.home_all_categories)) +
                        RenewalCategory.entries.map { categoryLabel(it) }
                    val statusIndex = statusOptions.indexOf(statusFilter).coerceAtLeast(0)
                    val sortIndex = sortOptions.indexOf(sort).coerceAtLeast(0)
                    val categoryIndex = categoryKeys.indexOf(categoryFilter).coerceAtLeast(0)
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        SearchField(
                            value = queryText,
                            onValueChange = { queryText = it },
                            placeholder = stringResource(R.string.search_subscriptions_hint),
                            clearDescription = stringResource(R.string.filter_clear_action),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            AppDropdownField(
                                label = stringResource(R.string.filter_status_label),
                                value = statusLabels[statusIndex],
                                options = statusLabels,
                                selectedIndex = statusIndex,
                                onSelect = { index -> statusName = statusOptions[index].name },
                                modifier = Modifier.weight(1f)
                            )
                            AppDropdownField(
                                label = stringResource(R.string.filter_sort_label),
                                value = sortLabels[sortIndex],
                                options = sortLabels,
                                selectedIndex = sortIndex,
                                onSelect = { index ->
                                    val chosen = sortOptions[index]
                                    sortName = chosen.name
                                    if (chosen != HomeSort.DATE) agendaMode = false
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            AppDropdownField(
                                label = stringResource(R.string.filter_categories_label),
                                value = categoryLabels[categoryIndex],
                                options = categoryLabels,
                                selectedIndex = categoryIndex,
                                onSelect = { index -> categoryName = categoryKeys[index]?.name ?: "" },
                                modifier = Modifier.weight(1f)
                            )
                            AppToggleTile(
                                label = stringResource(R.string.filter_view_label),
                                value = stringResource(R.string.home_agenda),
                                selected = agendaMode && sort == HomeSort.DATE,
                                leadingIcon = AppIcons.Calendar,
                                onClick = {
                                    if (sort != HomeSort.DATE) {
                                        sortName = HomeSort.DATE.name
                                        agendaMode = true
                                    } else {
                                        agendaMode = !agendaMode
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            if (!notifGranted) {
                item(key = "notif", contentType = "banner") {
                    NotificationPermissionBanner(
                        onAllow = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        onOpenSettings = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                            )
                        }
                    )
                }
            }
            if (itemsLoaded && items.isNotEmpty()) {
                item(key = "stats", contentType = "stats") {
                    SpendGlance(items, defaultCurrency = currencyCode)
                }
            }
            when {
                !itemsLoaded -> item(key = "loading", contentType = "skeleton") {
                    SkeletonList(
                        count = 3,
                        modifier = Modifier.padding(top = Spacing.xs)
                    )
                }
                items.isEmpty() -> item(key = "empty", contentType = "empty") {
                    EmptyState(
                        title = stringResource(R.string.empty_home_title),
                        body = stringResource(R.string.empty_home_body),
                        icon = AppIcons.Sparkles,
                        actionLabel = stringResource(R.string.empty_home_action),
                        onAction = onAdd
                    )
                }
                filteredItems.isEmpty() -> item(key = "no-match", contentType = "no_match") {
                    Text(
                        text = stringResource(R.string.no_matching_items),
                        style = RenewalTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = Spacing.md)
                    )
                }
                showAgenda -> {
                    agendaGroups.forEach { group ->
                        item(key = "agenda-" + group.section.name, contentType = "section_header") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SectionTitle(title = agendaSectionTitle(group.section), modifier = Modifier.weight(1f))
                                CountPill(group.items.size)
                            }
                        }
                        items(group.items, key = { it.id }, contentType = { "renewal_card" }) { item ->
                            RenewalListCard(
                                item = item,
                                onClick = {
                                    if (bulk.active) bulk.toggle(item.id) else onOpen(item.id)
                                },
                                onMarkPaid = if (bulk.active) null else {
                                    { vm.markPaid(item) }
                                },
                                selected = item.id in bulk.selectedIds,
                                selectionMode = bulk.active,
                                onLongClick = { bulk.start(item.id) }
                            )
                        }
                    }
                }
                else -> {
                    item(key = "upcoming-head", contentType = "section_header") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionTitle(title = stringResource(R.string.upcoming_label), modifier = Modifier.weight(1f))
                            CountPill(filteredItems.size)
                        }
                    }
                    items(filteredItems, key = { it.id }, contentType = { "renewal_card" }) { item ->
                        RenewalListCard(
                            item = item,
                            onClick = {
                                if (bulk.active) bulk.toggle(item.id) else onOpen(item.id)
                            },
                            onMarkPaid = if (bulk.active) null else {
                                { vm.markPaid(item) }
                            },
                            selected = item.id in bulk.selectedIds,
                            selectionMode = bulk.active,
                            onLongClick = { bulk.start(item.id) }
                        )
                    }
                }
            }
            if (items.isNotEmpty() && items.count { it.isActive && !it.isCancelled } >= FreePremiumManager.FREE_ITEM_LIMIT) {
                item(key = "free-limit", contentType = "footnote") {
                    Text(
                        text = stringResource(R.string.free_limit_home, FreePremiumManager.FREE_ITEM_LIMIT),
                        style = RenewalTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        BulkSelectionBar(
            vm = vm,
            items = items,
            selectableIds = bulkSelectableIds,
            state = bulk,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = Spacing.md, vertical = Spacing.xs)
        )
    }
}

@Composable
private fun HomeHeader(hasItems: Boolean, onShare: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.home_title),
                style = RenewalTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2
            )
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                text = stringResource(R.string.home_subtitle),
                style = RenewalTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (hasItems) {
            AppIconButton(
                icon = AppIcons.Share,
                contentDescription = stringResource(R.string.share_action),
                onClick = onShare,
                style = AppIconButtonStyle.SOFT
            )
        }
    }
}

/** Home banner card (drafts detected / trials ending): opaque tonal surface, no glass. */
@Composable
private fun HomeBanner(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    body: String? = null,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    content: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    AppCard(
        onClick = onClick,
        contentPadding = DenseCardPadding
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon = icon, container = container, content = content, size = 40.dp)
            Spacer(Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = RenewalTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (body != null) {
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(
                        text = body,
                        style = RenewalTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = AppIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SpendHero(
    totals: List<SpendCalculator.CurrencyTotals>,
    budgetMinor: Long
) {
    if (totals.isEmpty()) {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Overline(
                text = stringResource(R.string.monthly_spend_label),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.totals_empty_hint),
                style = RenewalTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    val primary = totals.first()
    val hero = RenewalTheme.colors
    val reduced = RenewalTheme.reducedMotion
    val shape = RenewalTheme.shapes.shape
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(listOf(hero.heroStart.toColor(), hero.heroEnd.toColor()))
            )
    ) {
        HeroRingDecoration(Modifier.matchParentSize())
        Column(modifier = Modifier.padding(Spacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Overline(
                    text = stringResource(R.string.monthly_spend_label),
                    color = hero.onHeroMuted.toColor()
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = primary.currencyCode,
                    style = RenewalTheme.typography.labelMedium,
                    color = hero.onHeroMuted.toColor()
                )
            }
            Spacer(Modifier.height(Spacing.sm))
            HeroAmount(minor = primary.monthlyMinor, currency = primary.currencyCode, reduced = reduced)
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(
                    R.string.home_summary_line,
                    primary.currencyCode,
                    MoneyUtils.format(primary.yearlyMinor, primary.currencyCode),
                    MoneyUtils.format(primary.next30DaysMinor, primary.currencyCode),
                    primary.activeCount
                ),
                style = RenewalTheme.typography.bodySmall,
                color = hero.onHeroMuted.toColor()
            )
            if (totals.size > 1) {
                Spacer(Modifier.height(Spacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    totals.drop(1).take(2).forEach { other ->
                        Box(
                            modifier = Modifier
                                .clip(RenewalTheme.shapes.pillShape)
                                .background(hero.onHero.toColor().copy(alpha = 0.12f))
                                .padding(horizontal = Spacing.sm, vertical = 6.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.currency_amount_pair,
                                    other.currencyCode,
                                    MoneyUtils.format(other.monthlyMinor, other.currencyCode)
                                ),
                                style = RenewalTheme.typography.labelSmall,
                                color = hero.onHero.toColor(),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            if (budgetMinor > 0L) {
                val progress = primary.monthlyMinor.toFloat() / budgetMinor.toFloat()
                Spacer(Modifier.height(Spacing.md))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BudgetGauge(
                        progress = progress,
                        modifier = Modifier.size(54.dp),
                        strokeWidth = 6.dp,
                        progressColor = hero.onHero.toColor(),
                        progressColorEnd = hero.auroraA.toColor(),
                        trackColor = hero.onHero.toColor().copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = (progress * 100).toInt().coerceAtLeast(0).toString() + "%",
                            style = RenewalTheme.typography.labelSmall,
                            color = hero.onHero.toColor()
                        )
                    }
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        text = if (primary.monthlyMinor > budgetMinor) {
                            stringResource(
                                R.string.budget_status_over_plain,
                                MoneyUtils.format(primary.monthlyMinor - budgetMinor, primary.currencyCode)
                            )
                        } else {
                            stringResource(
                                R.string.budget_remaining,
                                MoneyUtils.format(budgetMinor - primary.monthlyMinor, primary.currencyCode)
                            )
                        },
                        style = RenewalTheme.typography.bodySmall,
                        color = hero.onHeroMuted.toColor(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** Hero amount that never truncates: tabular money style plus step-based auto-size. */
@Composable
private fun HeroAmount(minor: Long, currency: String, reduced: Boolean) {
    val animated by animateFloatAsState(
        targetValue = minor.toFloat(),
        animationSpec = Motion.standard(),
        label = "heroAmount"
    )
    val shown = if (reduced) minor else animated.roundToLong()
    Text(
        text = MoneyUtils.format(shown, currency),
        style = RenewalTheme.typography.moneyHero,
        color = RenewalTheme.colors.onHero.toColor(),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(
            minFontSize = 22.sp,
            maxFontSize = 38.sp,
            stepSize = 0.5.sp
        )
    )
}

@Composable
private fun NextRenewalStrip(item: RenewalItem) {
    val colors = MaterialTheme.colorScheme
    val days = DateUtils.daysUntil(item.nextRenewalDate)
    val amount = if (item.costMinor > 0) {
        MoneyUtils.format(item.costMinor, item.currencyCode)
    } else {
        stringResource(R.string.free_label)
    }
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = DenseCardPadding
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(
                icon = AppIcons.Calendar,
                container = colors.secondaryContainer,
                content = colors.onSecondaryContainer,
                size = 40.dp
            )
            Spacer(Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Overline(text = stringResource(R.string.next_prefix), color = colors.onSurfaceVariant)
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    text = item.name,
                    style = RenewalTheme.typography.titleSmall,
                    color = colors.onSurface
                )
                Spacer(Modifier.height(Spacing.xxs))
                Text(
                    text = stringResource(R.string.meta_pair, relativeLabel(days), amount),
                    style = RenewalTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SpendGlance(items: List<RenewalItem>, defaultCurrency: String) {
    val colors = MaterialTheme.colorScheme
    val currency = items.firstOrNull { it.isActive }?.currencyCode
        ?: items.firstOrNull()?.currencyCode
        ?: defaultCurrency
    val report = remember(items, currency) { AnnualReport.build(items, currency) }
    if (report.slices.isEmpty()) return
    val total = report.yearlyTotalMinor.coerceAtLeast(1L)
    SectionTitle(title = stringResource(R.string.stats_by_category))
    Spacer(Modifier.height(Spacing.sm))
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryDonutChart(
                slices = report.slices.map {
                    DonutSlice(it.category.name, it.yearlyMinor, categorySliceColor(it.category))
                },
                modifier = Modifier.size(100.dp),
                strokeWidth = 11.dp,
                contentDescription = stringResource(R.string.stats_yearly_by_category)
            ) {
                Column(
                    modifier = Modifier.width(62.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = MoneyUtils.format(report.yearlyTotalMinor, report.currencyCode),
                        style = RenewalTheme.typography.labelMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 11.sp,
                            maxFontSize = 13.sp,
                            stepSize = 0.5.sp
                        )
                    )
                    Text(
                        text = itemsLabel(report.activeCount),
                        style = RenewalTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 11.sp,
                            maxFontSize = 12.sp,
                            stepSize = 0.5.sp
                        )
                    )
                }
            }
            Spacer(Modifier.width(Spacing.sm))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                report.slices.take(3).forEach { slice ->
                    CategorySpendRow(
                        label = categoryLabel(slice.category),
                        amountText = MoneyUtils.format(slice.yearlyMinor, report.currencyCode),
                        fraction = slice.yearlyMinor.toFloat() / total.toFloat(),
                        color = categorySliceColor(slice.category)
                    )
                }
            }
        }
    }
}

/** Category identity color for charts, straight from the Layer 1 category tokens. */
@Composable
private fun categorySliceColor(category: RenewalCategory) = when (category) {
    RenewalCategory.SUBSCRIPTION -> RenewalTheme.colors.catSubscription
    RenewalCategory.TRIAL -> RenewalTheme.colors.catTrial
    RenewalCategory.WARRANTY -> RenewalTheme.colors.catWarranty
    RenewalCategory.INSURANCE -> RenewalTheme.colors.catInsurance
    RenewalCategory.OTHER -> RenewalTheme.colors.catOther
}.toColor()

@Composable
private fun NotificationPermissionBanner(onAllow: () -> Unit, onOpenSettings: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = colors.errorContainer,
        contentColor = colors.onErrorContainer
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = AppIcons.BellOff,
                contentDescription = null,
                tint = colors.onErrorContainer,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(Spacing.sm))
            Text(
                text = stringResource(R.string.reminders_off_title),
                style = RenewalTheme.typography.titleSmall,
                color = colors.onErrorContainer
            )
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = stringResource(R.string.reminders_off_body),
            style = RenewalTheme.typography.bodySmall,
            color = colors.onErrorContainer
        )
        Spacer(Modifier.height(Spacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            AppButton(
                label = stringResource(R.string.allow_action),
                onClick = onAllow,
                style = AppButtonStyle.TONAL,
                compact = true
            )
            AppButton(
                label = stringResource(R.string.settings_action),
                onClick = onOpenSettings,
                style = AppButtonStyle.TEXT,
                compact = true
            )
        }
    }
}

@Composable
private fun agendaSectionTitle(section: AgendaSection): String = stringResource(
    when (section) {
        AgendaSection.OVERDUE -> R.string.agenda_overdue
        AgendaSection.TODAY -> R.string.agenda_today
        AgendaSection.NEXT_7_DAYS -> R.string.agenda_next7
        AgendaSection.NEXT_30_DAYS -> R.string.agenda_next30
        AgendaSection.LATER -> R.string.agenda_later
        AgendaSection.PAUSED -> R.string.agenda_paused
        AgendaSection.CANCELLED -> R.string.agenda_cancelled
    }
)
