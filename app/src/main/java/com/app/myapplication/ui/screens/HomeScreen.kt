package com.app.myapplication.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.app.myapplication.ui.design.charts.BudgetGauge
import com.app.myapplication.ui.design.charts.CategoryDonutChart
import com.app.myapplication.ui.design.charts.CategorySpendRow
import com.app.myapplication.ui.design.charts.DonutSlice
import com.app.myapplication.ui.design.components.AppButton
import com.app.myapplication.ui.design.components.AppButtonStyle
import com.app.myapplication.ui.design.components.AppDropdown
import com.app.myapplication.ui.design.components.AppIconButton
import com.app.myapplication.ui.design.components.AppIconButtonStyle
import com.app.myapplication.ui.design.components.AppSearchField
import com.app.myapplication.ui.design.components.AppToggleTile
import com.app.myapplication.ui.design.components.EmptyState
import com.app.myapplication.ui.design.components.Overline
import com.app.myapplication.ui.design.components.SectionTitle
import com.app.myapplication.ui.design.components.categoryLabel
import com.app.myapplication.ui.design.components.itemsLabel
import com.app.myapplication.ui.design.components.relativeLabel
import com.app.myapplication.ui.design.effects.AnimatedAmount
import com.app.myapplication.ui.design.effects.GlassCard
import com.app.myapplication.ui.design.effects.HeroSurface
import com.app.myapplication.ui.design.effects.glassSurface
import com.app.myapplication.ui.design.icons.AppIcons
import com.app.myapplication.ui.design.theme.AppTheme
import com.app.myapplication.ui.design.theme.AppThemeFamily
import com.app.myapplication.ui.design.theme.DenseCardPadding
import com.app.myapplication.ui.design.theme.Layout
import com.app.myapplication.ui.design.theme.dockClearanceWithInsets
import com.app.myapplication.ui.design.theme.ScreenMetrics
import com.app.myapplication.ui.design.theme.Spacing
import com.app.myapplication.ui.design.theme.WindowWidthClass
import com.app.myapplication.ui.design.theme.screenMetrics
import com.app.myapplication.ui.design.theme.toColor
import dev.chrisbanes.haze.HazeState
import java.time.LocalDate

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onOpenDrafts: () -> Unit,
    onOpenInsights: () -> Unit,
    hazeState: HazeState? = null
) {
    val items by vm.items.collectAsState()
    val totals by vm.totals.collectAsState()
    val draftCount by vm.pendingDraftCount.collectAsState()
    val budgetMinor by vm.settings.monthlyBudgetMinor.collectAsState(initial = 0L)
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val metrics = remember(maxWidth) {
            screenMetrics(
                when {
                    maxWidth < 600.dp -> WindowWidthClass.COMPACT
                    maxWidth < 840.dp -> WindowWidthClass.MEDIUM
                    else -> WindowWidthClass.EXPANDED
                }
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = metrics.horizontal,
                end = metrics.horizontal,
                top = metrics.top,
                bottom = dockClearanceWithInsets()
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            item(key = "header") {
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
                item(key = "drafts") {
                    GlassCard(
                        hazeState = hazeState,
                        onClick = onOpenDrafts,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        shape = AppTheme.shapes.lgShape
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(percent = 34))
                                    .background(AppTheme.tokens.primaryContainer.toColor()),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AppIcons.Bell,
                                    contentDescription = null,
                                    tint = AppTheme.tokens.onPrimaryContainer.toColor(),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = pluralStringResource(R.plurals.subscriptions_detected_count, draftCount, draftCount),
                                style = AppTheme.type.titleSmall,
                                color = AppTheme.tokens.onSurface.toColor(),
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = AppIcons.ChevronRight,
                                contentDescription = null,
                                tint = AppTheme.tokens.muted.toColor(),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            if (trialWarnings.isNotEmpty()) {
                item(key = "trials") {
                    GlassCard(
                        hazeState = hazeState,
                        onClick = onOpenInsights,
                        contentPadding = DenseCardPadding,
                        shape = AppTheme.shapes.lgShape
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(percent = 34))
                                    .background(AppTheme.tokens.tertiaryContainer.toColor()),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AppIcons.Hourglass,
                                    contentDescription = null,
                                    tint = AppTheme.tokens.onTertiaryContainer.toColor(),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pluralStringResource(R.plurals.home_trials_ending_count, trialWarnings.size, trialWarnings.size),
                                    style = AppTheme.type.titleSmall,
                                    color = AppTheme.tokens.onSurface.toColor()
                                )
                                Spacer(Modifier.height(Spacing.xxs))
                                Text(
                                    text = stringResource(R.string.home_trials_ending_cta),
                                    style = AppTheme.type.bodySmall,
                                    color = AppTheme.tokens.muted.toColor()
                                )
                            }
                            Icon(
                                imageVector = AppIcons.ChevronRight,
                                contentDescription = null,
                                tint = AppTheme.tokens.muted.toColor(),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            item(key = "hero") {
                SpendHero(totals, budgetMinor)
            }
            if (next != null) {
                item(key = "next") {
                    NextRenewalStrip(next)
                }
            }
            if (items.isNotEmpty()) {
                item(key = "filters") {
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
                        AppSearchField(
                            value = queryText,
                            onValueChange = { queryText = it },
                            placeholder = stringResource(R.string.search_subscriptions_hint),
                            clearDescription = stringResource(R.string.filter_clear_action),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            AppDropdown(
                                label = stringResource(R.string.filter_status_label),
                                value = statusLabels[statusIndex],
                                options = statusLabels,
                                selectedIndex = statusIndex,
                                onSelect = { index -> statusName = statusOptions[index].name },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                            AppDropdown(
                                label = stringResource(R.string.filter_sort_label),
                                value = sortLabels[sortIndex],
                                options = sortLabels,
                                selectedIndex = sortIndex,
                                onSelect = { index ->
                                    val chosen = sortOptions[index]
                                    sortName = chosen.name
                                    if (chosen != HomeSort.DATE) agendaMode = false
                                },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            AppDropdown(
                                label = stringResource(R.string.filter_categories_label),
                                value = categoryLabels[categoryIndex],
                                options = categoryLabels,
                                selectedIndex = categoryIndex,
                                onSelect = { index -> categoryName = categoryKeys[index]?.name ?: "" },
                                modifier = Modifier.weight(1f).fillMaxHeight()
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
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    }
                }
            }
            if (!notifGranted) {
                item(key = "notif") {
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
            if (items.isNotEmpty()) {
                item(key = "stats") {
                    SpendGlance(items, hazeState)
                }
            }
            when {
                items.isEmpty() -> item(key = "empty") {
                    EmptyState(
                        title = stringResource(R.string.empty_home_title),
                        body = stringResource(R.string.empty_home_body),
                        icon = AppIcons.Sparkles,
                        actionLabel = stringResource(R.string.empty_home_action),
                        onAction = onAdd
                    )
                }
                filteredItems.isEmpty() -> item(key = "no-match") {
                    Text(
                        text = stringResource(R.string.no_matching_items),
                        style = AppTheme.type.bodyMedium,
                        color = AppTheme.tokens.muted.toColor(),
                        modifier = Modifier.padding(vertical = Spacing.md)
                    )
                }
                showAgenda -> {
                    agendaGroups.forEach { group ->
                        item(key = "agenda-" + group.section.name) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SectionTitle(title = agendaSectionTitle(group.section), modifier = Modifier.weight(1f))
                                CountPill(group.items.size)
                            }
                        }
                        items(group.items, key = { it.id }) { item ->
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
                    item(key = "upcoming-head") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionTitle(title = stringResource(R.string.upcoming_label), modifier = Modifier.weight(1f))
                            CountPill(filteredItems.size)
                        }
                    }
                    items(filteredItems, key = { it.id }) { item ->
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
                item(key = "free-limit") {
                    Text(
                        text = stringResource(R.string.free_limit_home, FreePremiumManager.FREE_ITEM_LIMIT),
                        style = AppTheme.type.bodySmall,
                        color = AppTheme.tokens.muted.toColor()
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
                .statusBarsPadding()
                .padding(horizontal = Spacing.md, vertical = Spacing.xs)
        )
    }
}

@Composable
private fun HomeHeader(hasItems: Boolean, onShare: () -> Unit) {
    val tokens = AppTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.home_title),
                style = AppTheme.type.displaySmall,
                color = tokens.onBackground.toColor(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                text = stringResource(R.string.home_subtitle),
                style = AppTheme.type.bodySmall,
                color = tokens.muted.toColor()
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

@Composable
private fun SpendHero(
    totals: List<SpendCalculator.CurrencyTotals>,
    budgetMinor: Long
) {
    val tokens = AppTheme.tokens
    if (totals.isEmpty()) {
        GlassCard(hazeState = null, modifier = Modifier.fillMaxWidth(), shape = AppTheme.shapes.xlShape) {
            Overline(stringResource(R.string.monthly_spend_label), color = tokens.muted.toColor())
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(R.string.totals_empty_hint),
                style = AppTheme.type.bodyMedium,
                color = tokens.muted.toColor()
            )
        }
        return
    }
    val primary = totals.first()
    HeroSurface(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Overline(stringResource(R.string.monthly_spend_label), color = tokens.onHeroMuted.toColor())
                Spacer(Modifier.weight(1f))
                Text(
                    text = primary.currencyCode,
                    style = AppTheme.type.labelMedium,
                    color = tokens.onHeroMuted.toColor()
                )
            }
            Spacer(Modifier.height(Spacing.sm))
            AnimatedAmount(minor = primary.monthlyMinor, currencyCode = primary.currencyCode)
            Spacer(Modifier.height(Spacing.xs))
            Text(
                text = stringResource(
                    R.string.home_summary_line,
                    primary.currencyCode,
                    MoneyUtils.format(primary.yearlyMinor, primary.currencyCode),
                    MoneyUtils.format(primary.next30DaysMinor, primary.currencyCode),
                    primary.activeCount
                ),
                style = AppTheme.type.bodySmall,
                color = tokens.onHeroMuted.toColor()
            )
            if (totals.size > 1) {
                Spacer(Modifier.height(Spacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    totals.drop(1).take(2).forEach { t ->
                        Box(
                            modifier = Modifier
                                .clip(AppTheme.shapes.pill)
                                .background(tokens.onHero.toColor().copy(alpha = 0.12f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = t.currencyCode + " " + MoneyUtils.format(t.monthlyMinor, t.currencyCode),
                                style = AppTheme.type.labelSmall,
                                color = tokens.onHero.toColor()
                            )
                        }
                    }
                }
            }
            if (budgetMinor > 0L) {
                val progress = primary.monthlyMinor.toFloat() / budgetMinor.toFloat()
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BudgetGauge(
                        progress = progress,
                        modifier = Modifier.size(54.dp),
                        strokeWidth = 6.dp,
                        progressColor = tokens.onHero.toColor(),
                        progressColorEnd = tokens.auroraA.toColor(),
                        trackColor = tokens.onHero.toColor().copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = (progress * 100).toInt().coerceAtLeast(0).toString() + "%",
                            style = AppTheme.type.labelSmall,
                            color = tokens.onHero.toColor()
                        )
                    }
                    Spacer(Modifier.width(12.dp))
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
                        style = AppTheme.type.bodySmall,
                        color = tokens.onHeroMuted.toColor(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NextRenewalStrip(item: RenewalItem) {
    val tokens = AppTheme.tokens
    val days = DateUtils.daysUntil(item.nextRenewalDate)
    val amount = if (item.costMinor > 0) {
        MoneyUtils.format(item.costMinor, item.currencyCode)
    } else {
        stringResource(R.string.free_label)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(
                hazeState = null,
                shape = AppTheme.shapes.mdShape,
                elevation = 0.dp
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.next_prefix),
            style = AppTheme.type.labelMedium,
            color = tokens.muted.toColor()
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = item.name,
            style = AppTheme.type.titleSmall,
            color = tokens.onSurface.toColor(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = " \u00B7 " + relativeLabel(days) + " \u00B7 " + amount,
            style = AppTheme.type.bodySmall,
            color = tokens.muted.toColor(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SpendGlance(items: List<RenewalItem>, hazeState: HazeState?) {
    val tokens = AppTheme.tokens
    val currency = items.firstOrNull { it.isActive }?.currencyCode ?: items.firstOrNull()?.currencyCode ?: "USD"
    val report = remember(items, currency) { AnnualReport.build(items, currency) }
    if (report.slices.isEmpty()) return
    val total = report.yearlyTotalMinor.coerceAtLeast(1L)
    SectionTitle(title = stringResource(R.string.stats_by_category))
    Spacer(Modifier.height(Spacing.sm))
    GlassCard(hazeState = hazeState, shape = AppTheme.shapes.xlShape) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryDonutChart(
                slices = report.slices.map { DonutSlice(it.category.name, it.yearlyMinor, tokens.categoryColor(it.category.name).toColor()) },
                modifier = Modifier.size(100.dp),
                strokeWidth = 11.dp,
                contentDescription = stringResource(R.string.stats_yearly_by_category)
            ) {
                // The center slot is bounded to the ring's inner chord and the total auto-sizes
                // so long amounts (e.g. "£1,907.76") never spill over the coloured arc.
                Column(
                    modifier = Modifier.width(62.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = MoneyUtils.format(report.yearlyTotalMinor, report.currencyCode),
                        style = AppTheme.type.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = tokens.onSurface.toColor(),
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 7.5.sp,
                            maxFontSize = 12.sp,
                            stepSize = 0.5.sp
                        )
                    )
                    Text(
                        text = itemsLabel(report.activeCount),
                        style = AppTheme.type.labelSmall,
                        color = tokens.muted.toColor(),
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 7.5.sp,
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
                        color = tokens.categoryColor(slice.category.name).toColor()
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationPermissionBanner(onAllow: () -> Unit, onOpenSettings: () -> Unit) {
    val tokens = AppTheme.tokens
    val system = AppTheme.theme.family == AppThemeFamily.SYSTEM_GLASS
    val shape = if (system) AppTheme.shapes.smShape else AppTheme.shapes.lgShape
    val container = if (system) tokens.surface.toColor() else tokens.errorContainer.toColor()
    val content = if (system) tokens.onSurface.toColor() else tokens.onErrorContainer.toColor()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (system) {
                    Modifier.glassSurface(
                        hazeState = null,
                        shape = shape,
                        tintAlpha = AppTheme.tokens.glassAlpha
                    )
                } else {
                    Modifier
                        .clip(shape)
                        .background(container)
                }
            )
            .padding(Spacing.md)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = AppIcons.BellOff,
                contentDescription = null,
                tint = if (system) tokens.error.toColor() else content,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(Spacing.sm))
            Text(
                text = stringResource(R.string.reminders_off_title),
                style = AppTheme.type.titleSmall,
                color = content
            )
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = stringResource(R.string.reminders_off_body),
            style = AppTheme.type.bodySmall,
            color = if (system) tokens.muted.toColor() else content
        )
        Spacer(Modifier.height(Spacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            AppButton(
                label = stringResource(R.string.allow_action),
                onClick = onAllow,
                style = if (system) AppButtonStyle.TEXT else AppButtonStyle.TONAL,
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
